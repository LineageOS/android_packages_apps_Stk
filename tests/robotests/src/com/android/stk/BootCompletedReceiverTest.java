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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.robolectric.shadows.ShadowProcess;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.robolectric.RobolectricTestRunner;

/**
 * Comprehensive unit tests for {@link BootCompletedReceiver}. Verifies handling of BOOT_COMPLETED,
 * USER_INITIALIZE, and edge cases.
 */
@RunWith(RobolectricTestRunner.class)
public class BootCompletedReceiverTest {

    @Mock private Context mContext;
    @Mock private PackageManager mPackageManager;

    private BootCompletedReceiver mReceiver;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        mReceiver = new BootCompletedReceiver();
        when(mContext.getPackageManager()).thenReturn(mPackageManager);
        when(mContext.getPackageName()).thenReturn("com.android.stk");
    }

    /**
     * Verifies that when an intent with null action is received, onReceive returns immediately
     * without starting services or interacting with PackageManager.
     */
    @Test
    public void testOnReceive_nullAction_doesNothing() {
        // Create intent with null action
        Intent intent = new Intent();
        intent.setAction(null);

        // Execute receiver
        mReceiver.onReceive(mContext, intent);

        // Verify no interactions with context for service starting or package managing
        verify(mContext, never()).startService(any(Intent.class));
        verify(mContext, never()).getPackageManager();
    }

    /**
     * Verifies that when an unknown action is received, onReceive ignores it without side effects.
     */
    @Test
    public void testOnReceive_unknownAction_doesNothing() {
        // Create intent with arbitrary action
        Intent intent = new Intent("com.android.stk.UNKNOWN_ACTION");

        // Execute receiver
        mReceiver.onReceive(mContext, intent);

        // Verify no service started
        verify(mContext, never()).startService(any(Intent.class));
    }

    /** Verifies that ACTION_BOOT_COMPLETED starts StkAppService with OP_BOOT_COMPLETED opcode. */
    @Test
    public void testOnReceive_bootCompletedAction_startsStkAppServiceWithBootOpcode() {
        Intent intent = new Intent(Intent.ACTION_BOOT_COMPLETED);

        // Execute receiver
        mReceiver.onReceive(mContext, intent);

        // Capture the intent passed to startService to inspect its arguments
        ArgumentCaptor<Intent> serviceIntentCaptor = ArgumentCaptor.forClass(Intent.class);
        verify(mContext).startService(serviceIntentCaptor.capture());

        Intent capturedIntent = serviceIntentCaptor.getValue();
        Bundle extras = capturedIntent.getExtras();
        org.junit.Assert.assertNotNull("Service intent should contain extras bundle", extras);
        org.junit.Assert.assertEquals(
                "Opcode must be OP_BOOT_COMPLETED",
                StkAppService.OP_BOOT_COMPLETED,
                extras.getInt(StkAppService.OPCODE));
    }

    /** Verifies that ACTION_USER_INITIALIZE for non-system user disables the package. */
    @Test
    public void testOnReceive_userInitializeAction_nonSystemUser_disablesPackage() {
        // Set UID to a non-system user (e.g., user ID 10)
        ShadowProcess.setUid(10 * 100000);

        Intent intent = new Intent(Intent.ACTION_USER_INITIALIZE);
        mReceiver.onReceive(mContext, intent);

        verify(mPackageManager).setApplicationEnabledSetting(
                "com.android.stk",
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                0);
    }

    /** Verifies that ACTION_USER_INITIALIZE for system user does not disable the package. */
    @Test
    public void testOnReceive_userInitializeAction_systemUser_doesNotDisablePackage() {
        // System user is typically UID 0
        ShadowProcess.setUid(0);

        Intent intent = new Intent(Intent.ACTION_USER_INITIALIZE);
        mReceiver.onReceive(mContext, intent);

        verify(mPackageManager, never()).setApplicationEnabledSetting(
                any(), anyInt(), anyInt());
    }
}
