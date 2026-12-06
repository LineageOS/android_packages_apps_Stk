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

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import android.content.Context;
import android.content.Intent;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.robolectric.RobolectricTestRunner;

/**
 * Comprehensive unit tests for {@link UserPresentReceiver}. Verifies that keyguard notification
 * cancellation is triggered when user is present.
 */
@RunWith(RobolectricTestRunner.class)
public class UserPresentReceiverTest {

    @Mock private Context mContext;
    @Mock private StkAppService mMockStkAppService;

    private UserPresentReceiver mReceiver;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        mReceiver = new UserPresentReceiver();
    }

    @After
    public void tearDown() {
        StkAppService.setInstanceForTest(null);
    }

    /**
     * Verifies that when ACTION_USER_PRESENT is received and StkAppService instance exists,
     * cancelNotificationOnKeyguard is called.
     */
    @Test
    public void testOnReceive_userPresentAction_serviceRunning_cancelsNotification() {
        StkAppService.setInstanceForTest(mMockStkAppService);

        Intent intent = new Intent(Intent.ACTION_USER_PRESENT);
        mReceiver.onReceive(mContext, intent);

        verify(mMockStkAppService).cancelNotificationOnKeyguard();
    }

    /**
     * Verifies that when ACTION_USER_PRESENT is received but StkAppService instance is null,
     * onReceive safely exits without throwing NullPointerException.
     */
    @Test
    public void testOnReceive_userPresentAction_serviceNull_safelyExits() {
        StkAppService.setInstanceForTest(null);

        Intent intent = new Intent(Intent.ACTION_USER_PRESENT);
        mReceiver.onReceive(mContext, intent);
    }

    /**
     * Verifies that unrelated broadcast actions are ignored without interacting with StkAppService.
     */
    @Test
    public void testOnReceive_otherAction_doesNothing() {
        StkAppService.setInstanceForTest(mMockStkAppService);

        Intent intent = new Intent(Intent.ACTION_SCREEN_ON);
        mReceiver.onReceive(mContext, intent);

        // Verify service was never touched
        verifyNoMoreInteractions(mMockStkAppService);
    }
}
