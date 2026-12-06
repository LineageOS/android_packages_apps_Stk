/*
 * Copyright (C) 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.stk;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.IPackageManager;
import android.content.pm.PackageManager;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.shadows.ShadowServiceManager;

/**
 * Comprehensive unit tests for {@link StkAppInstaller}. Verifies label override, component
 * enabling, and uninstall operations via IPackageManager stubbing.
 */
@RunWith(RobolectricTestRunner.class)
public class StkAppInstallerTest {

    @Mock private Context mContext;
    @Mock private IPackageManager mMockPackageManagerService;

    private static final int TEST_USER_ID = 10;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        when(mContext.getUserId()).thenReturn(TEST_USER_ID);
        when(mContext.getPackageName()).thenReturn("com.android.stk");

        android.os.IBinder mockBinder = mock(android.os.IBinder.class);
        when(mockBinder.queryLocalInterface(any())).thenReturn(mMockPackageManagerService);
        when(mMockPackageManagerService.asBinder()).thenReturn(mockBinder);
        ShadowServiceManager.addBinderService(
                "package", android.content.pm.IPackageManager.class, mMockPackageManagerService);
    }

    @After
    public void tearDown() {
        ShadowServiceManager.reset();
    }

    /**
     * Verifies that installOrUpdate overrides package label when a non-null label is provided and
     * sets StkMain component state to enabled.
     */
    @Test
    public void testInstallOrUpdate_withCustomLabel_overridesLabelAndEnablesComponent()
            throws Exception {
        when(mMockPackageManagerService.getComponentEnabledSetting(
                        any(ComponentName.class), eq(TEST_USER_ID)))
                .thenReturn(PackageManager.COMPONENT_ENABLED_STATE_DISABLED);

        StkAppInstaller.installOrUpdate(mContext, "Carrier Toolkit");

        // Verify label override was invoked
        verify(mMockPackageManagerService)
                .overrideLabelAndIcon(
                        any(ComponentName.class),
                        eq("Carrier Toolkit"),
                        eq(R.drawable.ic_launcher_sim_toolkit),
                        eq(TEST_USER_ID));

        // Verify component state enabled setting was invoked
        verify(mMockPackageManagerService)
                .setComponentEnabledSetting(
                        any(ComponentName.class),
                        eq(PackageManager.COMPONENT_ENABLED_STATE_ENABLED),
                        eq(PackageManager.DONT_KILL_APP),
                        eq(TEST_USER_ID),
                        eq("StkAppInstaller"));
    }

    /** Verifies that installOrUpdate restores original label when null label is provided. */
    @Test
    public void testInstallOrUpdate_withNullLabel_restoresLabelAndEnablesComponent()
            throws Exception {
        when(mMockPackageManagerService.getComponentEnabledSetting(
                        any(ComponentName.class), eq(TEST_USER_ID)))
                .thenReturn(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT);

        StkAppInstaller.installOrUpdate(mContext, null);

        // Verify restoreLabelAndIcon was called instead of override
        verify(mMockPackageManagerService)
                .restoreLabelAndIcon(any(ComponentName.class), eq(TEST_USER_ID));
        verify(mMockPackageManagerService, never())
                .overrideLabelAndIcon(any(), anyString(), anyInt(), anyInt());

        verify(mMockPackageManagerService)
                .setComponentEnabledSetting(
                        any(ComponentName.class),
                        eq(PackageManager.COMPONENT_ENABLED_STATE_ENABLED),
                        anyInt(),
                        eq(TEST_USER_ID),
                        anyString());
    }

    /**
     * Verifies that if SecurityException occurs during label override, component enabling still
     * proceeds.
     */
    @Test
    public void testInstallOrUpdate_securityExceptionOnOverrideLabel_continuesToEnableComponent()
            throws Exception {
        doThrow(new SecurityException("Label override denied"))
                .when(mMockPackageManagerService)
                .overrideLabelAndIcon(any(), anyString(), anyInt(), anyInt());
        when(mMockPackageManagerService.getComponentEnabledSetting(any(), anyInt()))
                .thenReturn(PackageManager.COMPONENT_ENABLED_STATE_DISABLED);

        StkAppInstaller.installOrUpdate(mContext, "New Label");

        // Verify that even if label override threw SecurityException, setComponentEnabledSetting
        // still runs
        verify(mMockPackageManagerService)
                .setComponentEnabledSetting(
                        any(ComponentName.class),
                        eq(PackageManager.COMPONENT_ENABLED_STATE_ENABLED),
                        anyInt(),
                        eq(TEST_USER_ID),
                        anyString());
    }

    /** Verifies that uninstall sets StkMain component state to disabled. */
    @Test
    public void testUninstall_disablesStkMainComponent() throws Exception {
        when(mMockPackageManagerService.getComponentEnabledSetting(
                        any(ComponentName.class), eq(TEST_USER_ID)))
                .thenReturn(PackageManager.COMPONENT_ENABLED_STATE_ENABLED);

        StkAppInstaller.uninstall(mContext);

        verify(mMockPackageManagerService)
                .setComponentEnabledSetting(
                        any(ComponentName.class),
                        eq(PackageManager.COMPONENT_ENABLED_STATE_DISABLED),
                        eq(PackageManager.DONT_KILL_APP),
                        eq(TEST_USER_ID),
                        eq("StkAppInstaller"));
    }

    /**
     * Verifies that if component is already in expected enabled/disabled state, setAppState does
     * not call setComponentEnabledSetting redundantly.
     */
    @Test
    public void testSetAppState_alreadyInExpectedState_skipsSetting() throws Exception {
        ComponentName component = new ComponentName(mContext, StkMain.class);
        when(mMockPackageManagerService.getComponentEnabledSetting(component, TEST_USER_ID))
                .thenReturn(PackageManager.COMPONENT_ENABLED_STATE_ENABLED);

        // Requesting enable when already enabled
        StkAppInstaller.setAppState(mMockPackageManagerService, component, TEST_USER_ID, true);

        // Verify setComponentEnabledSetting was not called
        verify(mMockPackageManagerService, never())
                .setComponentEnabledSetting(any(), anyInt(), anyInt(), anyInt(), anyString());
    }
}
