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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import com.android.internal.telephony.cat.AppInterface;
import com.android.internal.telephony.uicc.IccRefreshResponse;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.robolectric.RobolectricTestRunner;

/**
 * Comprehensive unit tests for {@link StkCmdReceiver}. Verifies dispatching of telephony CAT
 * commands to StkAppService.
 */
@RunWith(RobolectricTestRunner.class)
public class StkCmdReceiverTest {

    @Mock private Context mContext;
    @Mock private StkAppService mMockStkAppService;

    private StkCmdReceiver mReceiver;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        mReceiver = new StkCmdReceiver();
    }

    @After
    public void tearDown() {
        StkAppService.setInstanceForTest(null);
    }

    /** Verifies that intent with null action is ignored immediately. */
    @Test
    public void testOnReceive_nullAction_doesNothing() {
        Intent intent = new Intent();
        intent.setAction(null);

        mReceiver.onReceive(mContext, intent);

        verify(mContext, never()).startService(any(Intent.class));
    }

    /**
     * Verifies that CAT_CMD_ACTION triggers StkAppService with OP_CMD opcode and carries slot ID.
     */
    @Test
    public void testOnReceive_catCmdAction_startsServiceWithOpCmdAndSlotId() {
        Intent intent = new Intent(AppInterface.CAT_CMD_ACTION);
        intent.putExtra(StkAppService.SLOT_ID, 1);

        mReceiver.onReceive(mContext, intent);

        // Capture intent passed to startService
        ArgumentCaptor<Intent> captor = ArgumentCaptor.forClass(Intent.class);
        verify(mContext).startService(captor.capture());

        Bundle extras = captor.getValue().getExtras();
        Assert.assertNotNull("Extras must not be null", extras);
        Assert.assertEquals(
                "Opcode must be OP_CMD", StkAppService.OP_CMD, extras.getInt(StkAppService.OPCODE));
        Assert.assertEquals("Slot ID must be preserved", 1, extras.getInt(StkAppService.SLOT_ID));
    }

    /** Verifies that CAT_SESSION_END_ACTION triggers StkAppService with OP_END_SESSION opcode. */
    @Test
    public void testOnReceive_catSessionEndAction_startsServiceWithOpEndSession() {
        Intent intent = new Intent(AppInterface.CAT_SESSION_END_ACTION);
        intent.putExtra(StkAppService.SLOT_ID, 0);

        mReceiver.onReceive(mContext, intent);

        ArgumentCaptor<Intent> captor = ArgumentCaptor.forClass(Intent.class);
        verify(mContext).startService(captor.capture());

        Bundle extras = captor.getValue().getExtras();
        Assert.assertEquals(
                "Opcode must be OP_END_SESSION",
                StkAppService.OP_END_SESSION,
                extras.getInt(StkAppService.OPCODE));
    }

    /**
     * Verifies that CAT_ICC_STATUS_CHANGE when card is absent and service is not running returns
     * early without starting the service.
     */
    @Test
    public void testOnReceive_cardStatusChange_cardAbsentServiceNull_doesNotStartService() {
        StkAppService.setInstanceForTest(null);

        Intent intent = new Intent(AppInterface.CAT_ICC_STATUS_CHANGE);
        intent.putExtra(AppInterface.CARD_STATUS, false);

        mReceiver.onReceive(mContext, intent);

        // Verify service start is avoided when card is absent and no service is active
        verify(mContext, never()).startService(any(Intent.class));
    }

    /**
     * Verifies that CAT_ICC_STATUS_CHANGE starts service when card is present or service is active.
     */
    @Test
    public void testOnReceive_cardStatusChange_cardPresent_startsServiceWithCardStatus() {
        StkAppService.setInstanceForTest(mMockStkAppService);

        Intent intent = new Intent(AppInterface.CAT_ICC_STATUS_CHANGE);
        intent.putExtra(AppInterface.CARD_STATUS, true);
        intent.putExtra(AppInterface.REFRESH_RESULT, IccRefreshResponse.REFRESH_RESULT_RESET);
        intent.putExtra(StkAppService.SLOT_ID, 2);

        mReceiver.onReceive(mContext, intent);

        ArgumentCaptor<Intent> captor = ArgumentCaptor.forClass(Intent.class);
        verify(mContext).startService(captor.capture());

        Bundle extras = captor.getValue().getExtras();
        Assert.assertEquals(
                "Opcode must be OP_CARD_STATUS_CHANGED",
                StkAppService.OP_CARD_STATUS_CHANGED,
                extras.getInt(StkAppService.OPCODE));
        Assert.assertTrue("Card status must be true", extras.getBoolean(AppInterface.CARD_STATUS));
        Assert.assertEquals(
                "Refresh result must be RESET",
                IccRefreshResponse.REFRESH_RESULT_RESET,
                extras.getInt(AppInterface.REFRESH_RESULT));
        Assert.assertEquals("Slot ID must be 2", 2, extras.getInt(StkAppService.SLOT_ID));
    }

    /**
     * Verifies that CAT_ALPHA_NOTIFY_ACTION starts service with OP_ALPHA_NOTIFY opcode and alpha
     * string.
     */
    @Test
    public void testOnReceive_alphaNotifyAction_startsServiceWithAlphaString() {
        Intent intent = new Intent(AppInterface.CAT_ALPHA_NOTIFY_ACTION);
        intent.putExtra(AppInterface.ALPHA_STRING, "Sending USSD...");
        intent.putExtra(StkAppService.SLOT_ID, 0);

        mReceiver.onReceive(mContext, intent);

        ArgumentCaptor<Intent> captor = ArgumentCaptor.forClass(Intent.class);
        verify(mContext).startService(captor.capture());

        Bundle extras = captor.getValue().getExtras();
        Assert.assertEquals(
                "Opcode must be OP_ALPHA_NOTIFY",
                StkAppService.OP_ALPHA_NOTIFY,
                extras.getInt(StkAppService.OPCODE));
        Assert.assertEquals(
                "Alpha string must match",
                "Sending USSD...",
                extras.getString(AppInterface.ALPHA_STRING));
    }
}
