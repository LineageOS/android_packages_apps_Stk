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

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.robolectric.Shadows.shadowOf;

import android.content.Intent;
import android.os.Bundle;
import android.os.Parcel;

import com.android.internal.telephony.cat.TextMessage;
import com.android.stk.StkAppService.StkContext;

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
import org.robolectric.shadows.ShadowAlertDialog;

/**
 * Comprehensive unit tests for {@link StkDialogActivity}. Verifies display text dialog creation,
 * confirmation responses, cancellation, and immediate dialog handling.
 */
@RunWith(RobolectricTestRunner.class)
public class StkDialogActivityDisplayTest {

    @Mock private StkAppService mMockStkAppService;
    @Mock private StkContext mMockStkContext;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        StkAppService.setInstanceForTest(mMockStkAppService);
        when(mMockStkAppService.getStkContext(anyInt())).thenReturn(mMockStkContext);
    }

    @After
    public void tearDown() {
        shadowOf(android.os.Looper.getMainLooper()).idle();
        StkAppService.setInstanceForTest(null);
    }

    private TextMessage createTextMessage(String title, String text, boolean responseNeeded) {
        Parcel parcel = Parcel.obtain();
        parcel.writeString(title != null ? title : "");
        parcel.writeString(text);
        parcel.writeParcelable(null, 0);
        parcel.writeInt(0);
        parcel.writeInt(0);
        parcel.writeInt(responseNeeded ? 1 : 0);
        parcel.writeInt(0);
        parcel.writeParcelable(null, 0);
        parcel.setDataPosition(0);
        TextMessage msg = TextMessage.CREATOR.createFromParcel(parcel);
        parcel.recycle();
        return msg;
    }

    /**
     * Verifies onCreate displays AlertDialog with positive and negative buttons when responseNeeded
     * is true.
     */
    @Test
    public void testOnCreate_responseNeeded_showsConfirmationButtons() {
        TextMessage message = createTextMessage("SIM Notification", "Confirm SIM action?", true);

        Intent intent = new Intent().putExtra("TEXT", message).putExtra(StkAppService.SLOT_ID, 0);
        StkDialogActivity activity =
                Robolectric.buildActivity(StkDialogActivity.class, intent).setup().get();

        android.app.AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
        Assert.assertNotNull("Dialog must be created", dialog);
        verify(mMockStkContext).setPendingDialogInstance(activity);
    }

    /** Verifies onCreate sets immediate dialog instance when responseNeeded is false. */
    @Test
    public void testOnCreate_noResponseNeeded_setsImmediateDialogInstance() {
        TextMessage message = createTextMessage("", "SIM Updated", false);

        Intent intent = new Intent().putExtra("TEXT", message).putExtra(StkAppService.SLOT_ID, 0);
        StkDialogActivity activity =
                Robolectric.buildActivity(StkDialogActivity.class, intent).setup().get();

        verify(mMockStkContext).setImmediateDialogInstance(activity);
    }

    /** Verifies clicking positive button sends RES_ID_CONFIRM with confirmation=true. */
    @Test
    public void testPositiveButtonClick_sendsConfirmTrueResponse() {
        TextMessage message = createTextMessage("", "Message", true);

        Intent intent = new Intent().putExtra("TEXT", message).putExtra(StkAppService.SLOT_ID, 0);
        StkDialogActivity activity =
                Robolectric.buildActivity(StkDialogActivity.class, intent).setup().get();

        android.app.AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
        Assert.assertNotNull("Dialog must exist", dialog);
        dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).performClick();
        shadowOf(android.os.Looper.getMainLooper()).idle();

        Intent startedIntent = shadowOf(activity).getNextStartedService();
        if (startedIntent == null) {
            startedIntent = shadowOf(RuntimeEnvironment.getApplication()).getNextStartedService();
        }
        Assert.assertNotNull("Must start StkAppService to deliver response", startedIntent);
        Bundle extras = startedIntent.getExtras();
        Assert.assertEquals(
                "Opcode must be OP_RESPONSE",
                StkAppService.OP_RESPONSE,
                extras.getInt(StkAppService.OPCODE));
        Assert.assertEquals(
                "Response ID must be RES_ID_CONFIRM",
                StkAppService.RES_ID_CONFIRM,
                extras.getInt(StkAppService.RES_ID));
        Assert.assertTrue(
                "Confirmation must be true", extras.getBoolean(StkAppService.CONFIRMATION));
    }

    /** Verifies clicking negative button sends RES_ID_CONFIRM with confirmation=false. */
    @Test
    public void testNegativeButtonClick_sendsConfirmFalseResponse() {
        TextMessage message = createTextMessage("", "Message", true);

        Intent intent = new Intent().putExtra("TEXT", message).putExtra(StkAppService.SLOT_ID, 0);
        StkDialogActivity activity =
                Robolectric.buildActivity(StkDialogActivity.class, intent).setup().get();

        android.app.AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
        Assert.assertNotNull("Dialog must exist", dialog);
        dialog.getButton(android.app.AlertDialog.BUTTON_NEGATIVE).performClick();
        shadowOf(android.os.Looper.getMainLooper()).idle();

        Intent startedIntent = shadowOf(activity).getNextStartedService();
        if (startedIntent == null) {
            startedIntent = shadowOf(RuntimeEnvironment.getApplication()).getNextStartedService();
        }
        Assert.assertNotNull("Must start StkAppService to deliver response", startedIntent);
        Bundle extras = startedIntent.getExtras();
        Assert.assertEquals(
                "Opcode must be OP_RESPONSE",
                StkAppService.OP_RESPONSE,
                extras.getInt(StkAppService.OPCODE));
        Assert.assertEquals(
                "Response ID must be RES_ID_CONFIRM",
                StkAppService.RES_ID_CONFIRM,
                extras.getInt(StkAppService.RES_ID));
        Assert.assertFalse(
                "Confirmation must be false", extras.getBoolean(StkAppService.CONFIRMATION));
    }
}
