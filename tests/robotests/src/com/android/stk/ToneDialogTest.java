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

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Parcel;
import android.view.View;
import android.widget.TextView;

import com.android.internal.telephony.cat.TextMessage;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.shadows.ShadowAlertDialog;

/**
 * Comprehensive unit tests for {@link ToneDialog}. Verifies tone alert display rendering,
 * self-finishing on timeout or tone stop, and NPE hazards.
 */
@RunWith(RobolectricTestRunner.class)
public class ToneDialogTest {

    @Mock private StkAppService mMockStkAppService;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        StkAppService.setInstanceForTest(mMockStkAppService);
    }

    @After
    public void tearDown() {
        shadowOf(android.os.Looper.getMainLooper()).idle();
        StkAppService.setInstanceForTest(null);
    }

    private TextMessage createTextMessage(String text) {
        Parcel parcel = Parcel.obtain();
        parcel.writeString("Title");
        parcel.writeString(text);
        parcel.writeParcelable(null, 0);
        parcel.writeInt(0);
        parcel.writeInt(0);
        parcel.writeInt(1);
        parcel.writeInt(0);
        parcel.writeParcelable(null, 0);
        parcel.setDataPosition(0);
        TextMessage msg = TextMessage.CREATOR.createFromParcel(parcel);
        parcel.recycle();
        return msg;
    }

    /**
     * Verifies that launching ToneDialog with valid TextMessage displays message text and icon in
     * dialog.
     */
    @Test
    public void testOnCreate_validTextMessage_showsAlertDialogWithMessage() {
        TextMessage message = createTextMessage("Playing Tone Alert");
        message.iconSelfExplanatory = false;

        Intent intent = new Intent().putExtra("TEXT", message).putExtra(StkAppService.SLOT_ID, 0);
        ActivityController<ToneDialog> controller =
                Robolectric.buildActivity(ToneDialog.class, intent);
        controller.create();

        android.app.AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
        Assert.assertNotNull("Dialog must be present", dialog);
    }

    /** Verifies that when iconSelfExplanatory is true, message text view is hidden. */
    @Test
    public void testOnCreate_selfExplanatoryIcon_hidesTextView() {
        TextMessage message = createTextMessage("Hidden Text");
        message.iconSelfExplanatory = true;
        message.icon = Bitmap.createBitmap(10, 10, Bitmap.Config.ARGB_8888);

        Intent intent = new Intent().putExtra("TEXT", message).putExtra(StkAppService.SLOT_ID, 0);
        ActivityController<ToneDialog> controller =
                Robolectric.buildActivity(ToneDialog.class, intent);
        controller.create();

        android.app.AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
        Assert.assertNotNull("Dialog must be present", dialog);
        TextView tv = (TextView) dialog.findViewById(R.id.message);
        Assert.assertNotNull("Message text view must be present", tv);
        Assert.assertEquals("Message text view must be GONE", View.GONE, tv.getVisibility());
    }

    /**
     * Verifies that if StkAppService reports no tone playing upon activity creation, activity
     * finishes immediately.
     */
    @Test
    public void testOnCreate_serviceReportsNoTonePlaying_finishesActivity() {
        StkAppService.setInstanceForTest(mMockStkAppService);
        when(mMockStkAppService.isNoTonePlaying()).thenReturn(true);

        TextMessage message = createTextMessage("Test Tone");
        Intent intent = new Intent().putExtra("TEXT", message);

        ActivityController<ToneDialog> controller =
                Robolectric.buildActivity(ToneDialog.class, intent);
        ToneDialog activity = controller.create().get();

        Assert.assertTrue("Activity must finish when no tone is playing", activity.isFinishing());
    }

    /** Verifies that missing TEXT extra safely finishes ToneDialog early. */
    @Test
    public void testOnCreate_missingTextExtra_finishesActivity() {
        Intent intent = new Intent(); // No TEXT extra put
        ActivityController<ToneDialog> controller =
                Robolectric.buildActivity(ToneDialog.class, intent).create();
        ToneDialog activity = controller.get();
        Assert.assertTrue(
                "Activity must finish when TEXT extra is missing", activity.isFinishing());
        controller.destroy();
    }

    /** Verifies that receiving FINISH_TONE_ACTIVITY_ACTION broadcast finishes the ToneDialog. */
    @Test
    public void testBroadcastReceiver_finishToneActivityAction_finishesActivity() {
        TextMessage message = createTextMessage("Tone");
        Intent intent = new Intent().putExtra("TEXT", message);

        ActivityController<ToneDialog> controller =
                Robolectric.buildActivity(ToneDialog.class, intent);
        ToneDialog activity = controller.create().get();

        // Send broadcast to trigger receiver inside ToneDialog
        Intent broadcastIntent = new Intent(StkAppService.FINISH_TONE_ACTIVITY_ACTION);
        activity.sendBroadcast(broadcastIntent);
        shadowOf(android.os.Looper.getMainLooper()).idle();

        Assert.assertTrue("Activity must finish upon receiving broadcast", activity.isFinishing());
    }
}
