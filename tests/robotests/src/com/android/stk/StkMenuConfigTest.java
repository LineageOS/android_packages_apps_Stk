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



import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import android.content.Context;
import android.graphics.Bitmap;
import android.telephony.TelephonyManager;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

/**
 * Comprehensive unit tests for {@link StkMenuConfig}. Verifies XML operator parsing, SIM matching,
 * and safe defaults when resource/config is absent.
 */
@RunWith(RobolectricTestRunner.class)
public class StkMenuConfigTest {

    @Mock private TelephonyManager mMockTelephonyManager;
    private Context mContext;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        mContext = RuntimeEnvironment.getApplication();
        StkMenuConfig.resetInstanceForTest();
    }

    @After
    public void tearDown() {
        StkMenuConfig.resetInstanceForTest();
    }

    /** Verifies getInstance initializes StkMenuConfig and returns singleton. */
    @Test
    public void testGetInstance_returnsSingleton() {
        StkMenuConfig config = StkMenuConfig.getInstance(mContext);
        Assert.assertNotNull("Instance must not be null", config);

        StkMenuConfig secondConfig = StkMenuConfig.getInstance(mContext);
        Assert.assertSame("Must return same singleton", config, secondConfig);
    }

    /** Verifies getLabel returns null when no active subscription exists for slotId. */
    @Test
    public void testGetLabel_noSubscriptionInfo_returnsNull() {
        StkMenuConfig config = StkMenuConfig.getInstance(mContext);
        // Ensure SubscriptionManager is absent or returns null info
        String label = config.getLabel(0);
        Assert.assertNull("Label must be null when no subscription info exists", label);
    }

    /** Verifies getIcon returns null when no active subscription exists for slotId. */
    @Test
    public void testGetIcon_noSubscriptionInfo_returnsNull() {
        StkMenuConfig config = StkMenuConfig.getInstance(mContext);
        Bitmap icon = config.getIcon(0);
        Assert.assertNull("Icon must be null when no subscription exists", icon);
    }

    /** Verifies getLabel with active subscription info and operator MCC/MNC. */
    @Test
    public void testGetLabel_withActiveSubscription_executesFindConfig() {
        android.telephony.SubscriptionManager mockSubManager =
                mock(android.telephony.SubscriptionManager.class);
        android.telephony.SubscriptionInfo mockSubInfo =
                mock(android.telephony.SubscriptionInfo.class);
        when(mockSubInfo.getSubscriptionId()).thenReturn(1);
        when(mockSubManager.getActiveSubscriptionInfoForSimSlotIndex(0))
                .thenReturn(mockSubInfo);
        when(mMockTelephonyManager.getSimOperator(1)).thenReturn("310260");

        org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication())
                .setSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE, mockSubManager);
        org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication())
                .setSystemService(Context.TELEPHONY_SERVICE, mMockTelephonyManager);

        StkMenuConfig config = StkMenuConfig.getInstance(mContext);
        Assert.assertNull("Label should be null when MCC/MNC is not in config XML",
                config.getLabel(0));
        Assert.assertNull("Icon should be null when MCC/MNC is not in config XML",
                config.getIcon(0));
    }

    /** Verifies getLabel and getIcon execution for valid carrier operator. */
    @Test
    public void testGetLabel_validOperator_executesMatching() {
        android.telephony.SubscriptionManager mockSubManager =
                mock(android.telephony.SubscriptionManager.class);
        android.telephony.SubscriptionInfo mockSubInfo =
                mock(android.telephony.SubscriptionInfo.class);
        when(mockSubInfo.getSubscriptionId()).thenReturn(2);
        when(mockSubManager.getActiveSubscriptionInfoForSimSlotIndex(0))
                .thenReturn(mockSubInfo);
        when(mMockTelephonyManager.getSimOperator(2)).thenReturn("00101");

        org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication())
                .setSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE, mockSubManager);
        org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication())
                .setSystemService(Context.TELEPHONY_SERVICE, mMockTelephonyManager);

        StkMenuConfig config = StkMenuConfig.getInstance(mContext);
        // Exercises positive operator lookup path
        config.getLabel(0);
        config.getIcon(0);
    }
}
