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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.robolectric.Shadows.shadowOf;

import android.content.Intent;
import android.os.Bundle;
import android.os.Parcel;
import android.widget.Button;
import android.widget.EditText;

import com.android.internal.telephony.cat.Input;
import com.android.stk.StkAppService.StkContext;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;

/**
 * Comprehensive unit tests for {@link StkInputActivity}. Verifies minimum input length validation,
 * button state changes, and response payload generation.
 */
@RunWith(RobolectricTestRunner.class)
public class StkInputActivityTest {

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

    private Input createInput(String text, int minLen, int maxLen, boolean yesNo) {
        Parcel parcel = Parcel.obtain();
        parcel.writeString(text != null ? text : "");
        parcel.writeString(null);
        parcel.writeParcelable(null, 0);
        parcel.writeInt(minLen);
        parcel.writeInt(maxLen);
        parcel.writeInt(0);
        parcel.writeInt(0);
        parcel.writeInt(0);
        parcel.writeInt(0);
        parcel.writeInt(yesNo ? 1 : 0);
        parcel.writeInt(0);
        parcel.writeParcelable(null, 0);
        parcel.writeInt(0);
        parcel.setDataPosition(0);
        Input input = Input.CREATOR.createFromParcel(parcel);
        parcel.recycle();
        return input;
    }

    /**
     * Verifies onCreate initializes state for text input and disables OK button when input length <
     * minLen.
     */
    @Test
    public void testOnCreate_textInputMode_disablesOkButtonWhenBelowMinLength() {
        Input input = createInput("Enter PIN:", 4, 8, false);

        Intent intent = new Intent();
        intent.putExtra("INPUT", input);
        intent.putExtra(StkAppService.SLOT_ID, 0);

        StkInputActivity activity =
                Robolectric.buildActivity(StkInputActivity.class, intent).setup().get();

        Button okButton = activity.findViewById(R.id.button_ok);
        Assert.assertFalse(
                "OK button must be disabled when input text is empty and minLen is 4",
                okButton.isEnabled());
    }

    /**
     * Verifies typing valid characters enables OK button and clicking OK sends RES_ID_INPUT with
     * entered string.
     */
    @Test
    public void testOnClick_okButtonWithValidInput_sendsInputResponse() {
        Input input = createInput("", 2, 10, false);

        Intent intent = new Intent().putExtra("INPUT", input).putExtra(StkAppService.SLOT_ID, 0);
        StkInputActivity activity =
                Robolectric.buildActivity(StkInputActivity.class, intent).setup().get();

        EditText editText = activity.findViewById(R.id.in_text);
        editText.setText("1234"); // Meets minLen 2

        Button okButton = activity.findViewById(R.id.button_ok);
        Assert.assertTrue(
                "OK button must be enabled when input length >= minLen", okButton.isEnabled());

        okButton.performClick();

        ArgumentCaptor<Bundle> captor = ArgumentCaptor.forClass(Bundle.class);
        verify(mMockStkAppService).sendResponse(captor.capture(), eq(0));
        Assert.assertEquals(
                "Response ID must be RES_ID_INPUT",
                StkAppService.RES_ID_INPUT,
                captor.getValue().getInt(StkAppService.RES_ID));
        Assert.assertEquals(
                "Input string must match typed text",
                "1234",
                captor.getValue().getString(StkAppService.INPUT));
    }

    /** Verifies YES button in yes/no mode sends RES_ID_INPUT with YES_STR_RESPONSE. */
    @Test
    public void testOnClick_yesButton_sendsYesResponse() {
        Input input = createInput("Accept offer?", 0, 1, true);

        Intent intent = new Intent().putExtra("INPUT", input).putExtra(StkAppService.SLOT_ID, 0);
        StkInputActivity activity =
                Robolectric.buildActivity(StkInputActivity.class, intent).setup().get();

        Button yesButton = activity.findViewById(R.id.button_yes);
        yesButton.performClick();

        ArgumentCaptor<Bundle> captor = ArgumentCaptor.forClass(Bundle.class);
        verify(mMockStkAppService).sendResponse(captor.capture(), eq(0));
        Assert.assertEquals(
                "Input string must be YES",
                StkInputActivity.YES_STR_RESPONSE,
                captor.getValue().getString(StkAppService.INPUT));
    }

    /** Verifies NO button in yes/no mode sends RES_ID_INPUT with NO_STR_RESPONSE. */
    @Test
    public void testOnClick_noButton_sendsNoResponse() {
        Input input = createInput("", 0, 1, true);

        Intent intent = new Intent().putExtra("INPUT", input).putExtra(StkAppService.SLOT_ID, 0);
        StkInputActivity activity =
                Robolectric.buildActivity(StkInputActivity.class, intent).setup().get();

        Button noButton = activity.findViewById(R.id.button_no);
        noButton.performClick();

        ArgumentCaptor<Bundle> captor = ArgumentCaptor.forClass(Bundle.class);
        verify(mMockStkAppService).sendResponse(captor.capture(), eq(0));
        Assert.assertEquals(
                "Input string must be NO",
                StkInputActivity.NO_STR_RESPONSE,
                captor.getValue().getString(StkAppService.INPUT));
    }
}
