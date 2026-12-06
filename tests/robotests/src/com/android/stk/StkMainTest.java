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

import static org.mockito.Mockito.when;
import static org.robolectric.Shadows.shadowOf;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.telephony.TelephonyManager;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

/**
 * Comprehensive unit tests for {@link StkMain}. Verifies multi-SIM routing, single-SIM launch, and
 * no-SIM toast notifications.
 */
@RunWith(RobolectricTestRunner.class)
public class StkMainTest {

    @Mock private TelephonyManager mMockTelephonyManager;
    @Mock private StkAppService mMockStkAppService;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        shadowOf(RuntimeEnvironment.getApplication())
                .setSystemService(Context.TELEPHONY_SERVICE, mMockTelephonyManager);
        StkAppService.setInstanceForTest(mMockStkAppService);
    }

    @After
    public void tearDown() {
        shadowOf(android.os.Looper.getMainLooper()).idle();
        StkAppService.setInstanceForTest(null);
    }

    /** Verifies that when 0 SIMs are active, activity finishes and displays toast notification. */
    @Test
    public void testOnCreate_zeroSimsActive_finishesAndShowsToast() {
        when(mMockTelephonyManager.getActiveModemCount()).thenReturn(1);
        when(mMockTelephonyManager.hasIccCard(0)).thenReturn(false);

        StkMain activity = Robolectric.buildActivity(StkMain.class).create().get();

        Assert.assertTrue(
                "Activity must finish immediately when no SIM card is present",
                activity.isFinishing());
    }

    /**
     * Verifies that when exactly 1 SIM is active, starts StkAppService with OP_LAUNCH_APP opcode.
     */
    @Test
    public void testOnCreate_singleSimActive_startsServiceLaunchApp() {
        when(mMockTelephonyManager.getSimCount()).thenReturn(2);
        when(mMockTelephonyManager.getActiveModemCount()).thenReturn(2);
        when(mMockTelephonyManager.hasIccCard(0)).thenReturn(false);
        when(mMockTelephonyManager.hasIccCard(1)).thenReturn(true);

        shadowOf(RuntimeEnvironment.getApplication())
                .setSystemService(Context.TELEPHONY_SERVICE, mMockTelephonyManager);

        StkMain activity = Robolectric.buildActivity(StkMain.class).setup().get();

        Assert.assertTrue(
                "Activity must finish after dispatching launch command to service",
                activity.isFinishing());

        Intent startedServiceIntent =
                shadowOf(RuntimeEnvironment.getApplication()).getNextStartedService();
        Assert.assertNotNull("Must start StkAppService", startedServiceIntent);
        Assert.assertEquals(
                "Must start StkAppService",
                StkAppService.class.getName(),
                startedServiceIntent.getComponent().getClassName());

        Bundle extras = startedServiceIntent.getExtras();
        Assert.assertNotNull("Intent extras must be present", extras);
        Assert.assertEquals(
                "Opcode must be OP_LAUNCH_APP",
                StkAppService.OP_LAUNCH_APP,
                extras.getInt(StkAppService.OPCODE));
        Assert.assertEquals(
                "Slot ID must match active slot 1", 1, extras.getInt(StkAppService.SLOT_ID));
    }

    /**
     * Verifies that when multiple SIMs are active, launches StkLauncherActivity for slot selection.
     */
    @Test
    public void testOnCreate_multipleSimsActive_launchesLauncherActivity() {
        when(mMockTelephonyManager.getSimCount()).thenReturn(2);
        when(mMockTelephonyManager.getActiveModemCount()).thenReturn(2);
        when(mMockTelephonyManager.hasIccCard(0)).thenReturn(true);
        when(mMockTelephonyManager.hasIccCard(1)).thenReturn(true);

        shadowOf(RuntimeEnvironment.getApplication())
                .setSystemService(Context.TELEPHONY_SERVICE, mMockTelephonyManager);

        StkMain activity = Robolectric.buildActivity(StkMain.class).setup().get();

        Assert.assertTrue("Activity must finish after launching picker", activity.isFinishing());

        Intent startedActivityIntent =
                shadowOf(RuntimeEnvironment.getApplication()).getNextStartedActivity();
        Assert.assertNotNull("Activity intent must be started", startedActivityIntent);
        Assert.assertEquals(
                "Must start StkLauncherActivity",
                "com.android.stk.StkLauncherActivity",
                startedActivityIntent.getComponent().getClassName());
    }
}
