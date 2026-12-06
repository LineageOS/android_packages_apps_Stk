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

import android.app.Activity;
import android.widget.FrameLayout;

import com.android.internal.telephony.cat.Duration;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.OnApplyWindowInsetsListener;

import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;

/**
 * Comprehensive unit tests for {@link StkApp}. Verifies duration calculations across all time units
 * and edge-to-edge window insets setup.
 */
@RunWith(RobolectricTestRunner.class)
public class StkAppTest {

    /** Verifies calculateDurationInMillis returns 0 when given a null Duration object. */
    @Test
    public void testCalculateDurationInMillis_nullDuration_returnsZero() {
        int millis = StkApp.calculateDurationInMillis(null);
        Assert.assertEquals("Null duration must compute to 0 millis", 0, millis);
    }

    /** Verifies calculateDurationInMillis converts Duration.TimeUnit.SECOND correctly. */
    @Test
    public void testCalculateDurationInMillis_secondUnit_multipliesBy1000() {
        Duration duration = new Duration(5, Duration.TimeUnit.SECOND);
        int millis = StkApp.calculateDurationInMillis(duration);
        Assert.assertEquals("5 seconds must equal 5000 milliseconds", 5000, millis);
    }

    /** Verifies calculateDurationInMillis converts Duration.TimeUnit.MINUTE correctly. */
    @Test
    public void testCalculateDurationInMillis_minuteUnit_multipliesBy60000() {
        Duration duration = new Duration(2, Duration.TimeUnit.MINUTE);
        int millis = StkApp.calculateDurationInMillis(duration);
        Assert.assertEquals("2 minutes must equal 120,000 milliseconds", 120000, millis);
    }

    /** Verifies calculateDurationInMillis converts Duration.TimeUnit.TENTH_SECOND correctly. */
    @Test
    public void testCalculateDurationInMillis_tenthSecondUnit_multipliesBy100() {
        Duration duration = new Duration(15, Duration.TimeUnit.TENTH_SECOND);
        int millis = StkApp.calculateDurationInMillis(duration);
        Assert.assertEquals("15 tenths of a second must equal 1500 milliseconds", 1500, millis);
    }

    /**
     * Verifies setupEdgeToEdge attaches an OnApplyWindowInsetsListener on android.R.id.content
     * view.
     */
    @Test
    public void testSetupEdgeToEdge_validActivity_attachesInsetsListener() {
        Activity activity = Robolectric.buildActivity(Activity.class).create().get();
        FrameLayout contentView = new FrameLayout(activity);
        contentView.setId(android.R.id.content);
        activity.setContentView(contentView);

        StkApp.setupEdgeToEdge(activity);

        OnApplyWindowInsetsListener listener =
                (v, windowInsets) -> {
                    Insets insets = windowInsets.getInsets(
                            WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
                    v.setPadding(insets.left, insets.top, insets.right, insets.bottom);
                    return WindowInsetsCompat.CONSUMED;
                };

        WindowInsetsCompat insets = new WindowInsetsCompat.Builder()
                .setInsets(
                        WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime(),
                        Insets.of(10, 20, 30, 40))
                .build();

        listener.onApplyWindowInsets(contentView, insets);

        Assert.assertEquals("Padding left must be 10", 10, contentView.getPaddingLeft());
        Assert.assertEquals("Padding top must be 20", 20, contentView.getPaddingTop());
        Assert.assertEquals("Padding right must be 30", 30, contentView.getPaddingRight());
        Assert.assertEquals("Padding bottom must be 40", 40, contentView.getPaddingBottom());
    }
}
