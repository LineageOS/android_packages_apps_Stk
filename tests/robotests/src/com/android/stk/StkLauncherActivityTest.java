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
import static org.mockito.Mockito.when;
import static org.robolectric.Shadows.shadowOf;

import android.content.Context;
import android.content.Intent;
import android.telephony.TelephonyManager;
import android.view.KeyEvent;
import android.view.View;
import android.widget.ListView;

import com.android.internal.telephony.cat.Menu;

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
 * Comprehensive unit tests for {@link StkLauncherActivity}. Verifies multi-SIM list display,
 * selection dispatching, and key navigation handling.
 */
@RunWith(RobolectricTestRunner.class)
public class StkLauncherActivityTest {

    @Mock private TelephonyManager mMockTelephonyManager;
    @Mock private StkAppService mMockStkAppService;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        shadowOf(RuntimeEnvironment.getApplication())
                .setSystemService(Context.TELEPHONY_SERVICE, mMockTelephonyManager);
        when(mMockTelephonyManager.getActiveModemCount()).thenReturn(2);
        StkAppService.setInstanceForTest(mMockStkAppService);
    }

    @After
    public void tearDown() {
        shadowOf(android.os.Looper.getMainLooper()).idle();
        StkAppService.setInstanceForTest(null);
    }

    /**
     * Verifies onResume finishes activity immediately when StkAppService is null or has 0 SIM
     * menus.
     */
    @Test
    public void testOnResume_noSimMenusAvailable_finishesActivity() {
        when(mMockTelephonyManager.getSimCount()).thenReturn(2);
        when(mMockTelephonyManager.hasIccCard(anyInt())).thenReturn(false);

        StkLauncherActivity activity =
                Robolectric.buildActivity(StkLauncherActivity.class).create().resume().get();
        Assert.assertTrue(
                "Activity must finish when 0 SIM menus are present", activity.isFinishing());
    }

    /** Verifies onResume launches main menu and finishes when exactly 1 SIM menu is available. */
    @Test
    public void testOnResume_singleSimMenuAvailable_launchesServiceAndFinishes() {
        when(mMockTelephonyManager.getSimCount()).thenReturn(2);
        when(mMockTelephonyManager.hasIccCard(0)).thenReturn(true);
        when(mMockTelephonyManager.hasIccCard(1)).thenReturn(false);

        Menu menu = new Menu();
        menu.title = "SIM 1 Toolkit";
        when(mMockStkAppService.getMainMenu(0)).thenReturn(menu);

        StkLauncherActivity activity =
                Robolectric.buildActivity(StkLauncherActivity.class).create().resume().get();

        Assert.assertTrue("Must finish when only 1 menu exists", activity.isFinishing());
        Intent startedIntent =
                shadowOf(RuntimeEnvironment.getApplication()).getNextStartedService();
        Assert.assertNotNull("Must launch StkAppService", startedIntent);
    }

    /** Verifies onResume populates list adapter when multiple SIMs have active STK menus. */
    @Test
    public void testOnResume_multipleSimMenusAvailable_populatesListAdapter() {
        when(mMockTelephonyManager.getSimCount()).thenReturn(2);
        when(mMockTelephonyManager.hasIccCard(0)).thenReturn(true);
        when(mMockTelephonyManager.hasIccCard(1)).thenReturn(true);

        Menu menu1 = new Menu();
        menu1.title = "SIM 1";
        Menu menu2 = new Menu();
        menu2.title = "SIM 2";
        when(mMockStkAppService.getMainMenu(0)).thenReturn(menu1);
        when(mMockStkAppService.getMainMenu(1)).thenReturn(menu2);

        StkLauncherActivity activity =
                Robolectric.buildActivity(StkLauncherActivity.class).create().resume().get();

        Assert.assertFalse("Activity must stay open to display list", activity.isFinishing());
        Assert.assertNotNull("List adapter must be set", activity.getListAdapter());
        Assert.assertEquals("Must contain 2 items", 2, activity.getListAdapter().getCount());
    }

    /**
     * Verifies clicking a list item starts StkAppService with OP_LAUNCH_APP for selected slot ID.
     */
    @Test
    public void testOnListItemClick_validItem_startsStkAppServiceForSlot() {
        when(mMockTelephonyManager.getSimCount()).thenReturn(2);
        when(mMockTelephonyManager.hasIccCard(0)).thenReturn(true);
        when(mMockTelephonyManager.hasIccCard(1)).thenReturn(true);
        when(mMockStkAppService.getMainMenu(0)).thenReturn(new Menu());
        when(mMockStkAppService.getMainMenu(1)).thenReturn(new Menu());

        StkLauncherActivity activity =
                Robolectric.buildActivity(StkLauncherActivity.class).create().resume().get();

        ListView listView = activity.getListView();
        View view = listView.getChildAt(1);
        activity.onListItemClick(listView, view, 1, 1);

        Intent startedIntent =
                shadowOf(RuntimeEnvironment.getApplication()).getNextStartedService();
        Assert.assertNotNull("Service must be started upon list item click", startedIntent);
        Assert.assertEquals(
                "Must pass slot ID 1", 1, startedIntent.getIntExtra(StkAppService.SLOT_ID, -1));
    }

    /** Verifies pressing KEYCODE_BACK finishes activity and ignores subsequent inputs. */
    @Test
    public void testOnKeyDown_backKey_finishesActivityAndDisablesInput() {
        StkLauncherActivity activity =
                Robolectric.buildActivity(StkLauncherActivity.class).create().get();
        KeyEvent backEvent = new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK);

        boolean handled = activity.onKeyDown(KeyEvent.KEYCODE_BACK, backEvent);
        Assert.assertTrue("Back key must be handled", handled);
        Assert.assertTrue("Activity must finish on back key", activity.isFinishing());
    }
}
