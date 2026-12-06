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

import android.content.Intent;
import android.os.Bundle;
import android.view.KeyEvent;

import com.android.internal.telephony.cat.Item;
import com.android.internal.telephony.cat.Menu;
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

import java.util.ArrayList;

/**
 * Comprehensive unit tests for {@link StkMenuActivity}. Verifies main and secondary menu state
 * transitions, item selection delivery, and back navigation.
 */
@RunWith(RobolectricTestRunner.class)
public class StkMenuActivityTest {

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
        StkAppService.setInstanceForTest(null);
    }

    /** Verifies onCreate finishes immediately when slot ID is invalid (-1). */
    @Test
    public void testOnCreate_invalidSlotId_finishesActivity() {
        Intent intent = new Intent();
        intent.putExtra("STATE", StkMenuActivity.STATE_MAIN);
        intent.putExtra(StkAppService.SLOT_ID, -1);

        StkMenuActivity activity =
                Robolectric.buildActivity(StkMenuActivity.class, intent).create().get();
        Assert.assertTrue("Must finish when slot ID is -1", activity.isFinishing());
    }

    /** Verifies onResume loads main menu from StkAppService when state is STATE_MAIN. */
    @Test
    public void testOnResume_stateMain_loadsMainMenuAndDisplaysItems() {
        Menu menu = new Menu();
        menu.title = "Main STK Menu";
        menu.items = new ArrayList<>();
        menu.items.add(new Item(10, "Sim Toolkit 1"));
        when(mMockStkAppService.getMainMenu(0)).thenReturn(menu);

        Intent intent = new Intent();
        intent.putExtra("STATE", StkMenuActivity.STATE_MAIN);
        intent.putExtra(StkAppService.SLOT_ID, 0);

        StkMenuActivity activity =
                Robolectric.buildActivity(StkMenuActivity.class, intent).create().resume().get();

        verify(mMockStkAppService).indicateMenuVisibility(true, 0);
        verify(mMockStkAppService).getMainMenu(0);
        Assert.assertFalse("Activity must stay open", activity.isFinishing());
        Assert.assertEquals(
                "List adapter must have 1 item", 1, activity.getListAdapter().getCount());
    }

    /** Verifies onListItemClick sends RES_ID_MENU_SELECTION response with clicked item ID. */
    @Test
    public void testOnListItemClick_validItem_sendsMenuSelectionResponse() {
        Menu menu = new Menu();
        menu.items = new ArrayList<>();
        menu.items.add(new Item(55, "Sub Item"));
        when(mMockStkAppService.getMenu(0)).thenReturn(menu);

        Intent intent = new Intent();
        intent.putExtra("STATE", StkMenuActivity.STATE_SECONDARY);
        intent.putExtra(StkAppService.SLOT_ID, 0);

        StkMenuActivity activity =
                Robolectric.buildActivity(StkMenuActivity.class, intent).create().resume().get();
        activity.onListItemClick(
                activity.getListView(), activity.getListView().getChildAt(0), 0, 0);

        ArgumentCaptor<Bundle> captor = ArgumentCaptor.forClass(Bundle.class);
        verify(mMockStkAppService).sendResponse(captor.capture(), eq(0));

        Bundle responseArgs = captor.getValue();
        Assert.assertEquals(
                "Response ID must be RES_ID_MENU_SELECTION",
                StkAppService.RES_ID_MENU_SELECTION,
                responseArgs.getInt(StkAppService.RES_ID));
        Assert.assertEquals(
                "Selection ID must match item id 55",
                55,
                responseArgs.getInt(StkAppService.MENU_SELECTION));
    }

    /** Verifies pressing KEYCODE_BACK in STATE_SECONDARY sends RES_ID_BACKWARD response. */
    @Test
    public void testOnKeyDown_backKeyInSecondaryState_sendsBackwardResponse() {
        Menu menu = new Menu();
        menu.items = new ArrayList<>();
        when(mMockStkAppService.getMenu(0)).thenReturn(menu);

        Intent intent = new Intent();
        intent.putExtra("STATE", StkMenuActivity.STATE_SECONDARY);
        intent.putExtra(StkAppService.SLOT_ID, 0);

        StkMenuActivity activity =
                Robolectric.buildActivity(StkMenuActivity.class, intent).create().resume().get();
        KeyEvent backEvent = new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK);
        activity.onKeyDown(KeyEvent.KEYCODE_BACK, backEvent);

        ArgumentCaptor<Bundle> captor = ArgumentCaptor.forClass(Bundle.class);
        verify(mMockStkAppService).sendResponse(captor.capture(), eq(0));
        Assert.assertEquals(
                "Response ID must be RES_ID_BACKWARD",
                StkAppService.RES_ID_BACKWARD,
                captor.getValue().getInt(StkAppService.RES_ID));
    }
}
