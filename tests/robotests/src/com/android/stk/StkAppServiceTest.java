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
import static org.robolectric.Shadows.shadowOf;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.platform.test.annotations.DisableFlags;
import android.platform.test.annotations.EnableFlags;
import android.platform.test.flag.junit.SetFlagsRule;
import android.telephony.TelephonyManager;

import com.android.internal.telephony.cat.AppInterface;
import com.android.internal.telephony.cat.CatCmdMessage;
import com.android.internal.telephony.cat.CatCmdMessage.SetupEventListSettings;
import com.android.internal.telephony.cat.Menu;
import com.android.internal.telephony.flags.Flags;
import com.android.internal.telephony.uicc.IccRefreshResponse;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ServiceController;

/**
 * Comprehensive unit tests for {@link StkAppService}. Verifies multi-SIM context management,
 * pending activity/dialog state tracking, visibility flags, menu retrieval, and multi-SIM dynamic
 * configuration changes.
 */
@RunWith(RobolectricTestRunner.class)
public class StkAppServiceTest {

    @Rule public final SetFlagsRule mSetFlagsRule = new SetFlagsRule();

    @Mock private TelephonyManager mMockTelephonyManager;
    @Mock private AppInterface mMockCatService0;
    @Mock private AppInterface mMockCatService1;

    private ServiceController<StkAppService> mController;
    private StkAppService mService;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        shadowOf(RuntimeEnvironment.getApplication())
                .setSystemService(Context.TELEPHONY_SERVICE, mMockTelephonyManager);
        when(mMockTelephonyManager.getActiveModemCount()).thenReturn(2);
        when(mMockTelephonyManager.getSupportedModemCount()).thenReturn(2);

        mController = Robolectric.buildService(StkAppService.class);
        mService = mController.create().get();
        mService.setStkServiceForTest(0, mMockCatService0);
        mService.setStkServiceForTest(1, mMockCatService1);
        shadowOf(android.os.Looper.getMainLooper()).idle();
    }

    @After
    public void tearDown() {
        shadowOf(android.os.Looper.getMainLooper()).idle();
        StkAppService.setInstanceForTest(null);
        if (mController != null) {
            mController.destroy();
        }
    }

    /** Verifies getInstance returns the created service singleton instance. */
    @Test
    public void testGetInstance_serviceCreated_returnsSingleton() {
        Assert.assertSame(
                "Must return active service singleton", mService, StkAppService.getInstance());
    }

    /**
     * Verifies indicateMenuVisibility updates mMenuIsVisible inside the StkContext for valid slot
     * ID.
     */
    @Test
    public void testIndicateMenuVisibility_validSlotId_updatesMenuVisibilityState() {
        mService.indicateMenuVisibility(true, 0);
        shadowOf(android.os.Looper.getMainLooper()).idle();
        StkAppService.StkContext context = mService.getStkContext(0);
        Assert.assertTrue("Slot 0 menu visibility must be set to true", context.mMenuIsVisible);

        mService.indicateMenuVisibility(false, 0);
        shadowOf(android.os.Looper.getMainLooper()).idle();
        Assert.assertFalse(
                "Slot 0 menu visibility must be updated to false", context.mMenuIsVisible);
    }

    /**
     * Verifies indicateMenuVisibility safely ignores invalid or out-of-bounds slot IDs without
     * throwing exceptions.
     */
    @Test
    public void testIndicateMenuVisibility_invalidSlotId_doesNotThrowException() {
        mService.indicateMenuVisibility(true, -1);
        mService.indicateMenuVisibility(true, 999);
        shadowOf(android.os.Looper.getMainLooper()).idle();
    }

    /** Verifies setDisplayTextDlgVisibility updates mDisplayTextDlgIsVisible inside StkContext. */
    @Test
    public void testSetDisplayTextDlgVisibility_validSlotId_updatesDialogVisibilityState() {
        mService.setDisplayTextDlgVisibility(true, 1);
        shadowOf(android.os.Looper.getMainLooper()).idle();
        StkAppService.StkContext context = mService.getStkContext(1);
        Assert.assertTrue(
                "Slot 1 dialog visibility must be true", context.mDisplayTextDlgIsVisible);
    }

    /**
     * Verifies isInputPending returns the mIsInputPending status of the corresponding slot context.
     */
    @Test
    public void testIsInputPending_validSlotId_returnsCorrectState() {
        mService.getStkContext(0).mIsInputPending = true;
        mService.getStkContext(1).mIsInputPending = false;

        Assert.assertTrue("Slot 0 input pending must be true", mService.isInputPending(0));
        Assert.assertFalse("Slot 1 input pending must be false", mService.isInputPending(1));
        Assert.assertFalse("Out of bounds slot must return false", mService.isInputPending(99));
    }

    /**
     * Verifies isMenuPending returns the mIsMenuPending status of the corresponding slot context.
     */
    @Test
    public void testIsMenuPending_validSlotId_returnsCorrectState() {
        mService.getStkContext(1).mIsMenuPending = true;

        Assert.assertTrue("Slot 1 menu pending must be true", mService.isMenuPending(1));
        Assert.assertFalse("Slot 0 menu pending must be false", mService.isMenuPending(0));
    }

    /**
     * Verifies isDialogPending returns the mIsDialogPending status of the corresponding slot
     * context.
     */
    @Test
    public void testIsDialogPending_validSlotId_returnsCorrectState() {
        mService.getStkContext(0).mIsDialogPending = true;

        Assert.assertTrue("Slot 0 dialog pending must be true", mService.isDialogPending(0));
        Assert.assertFalse("Slot 1 dialog pending must be false", mService.isDialogPending(1));
    }

    /**
     * Verifies isMainMenuAvailable returns true when lastSelectedItem is null and false when
     * non-null.
     */
    @Test
    public void testIsMainMenuAvailable_evaluatesLastSelectedItem() {
        mService.getStkContext(0).lastSelectedItem = null;
        mService.getStkContext(1).lastSelectedItem = "Item 1";

        Assert.assertTrue(
                "Main menu must be available when lastSelectedItem is null",
                mService.isMainMenuAvailable(0));
        Assert.assertFalse(
                "Main menu must not be available when lastSelectedItem is set",
                mService.isMainMenuAvailable(1));
    }

    /** Verifies getMenu returns stored current menu for valid slot and null for invalid slot. */
    @Test
    public void testGetMenu_returnsStoredMenuForSlot() {
        Menu menu = new Menu();
        menu.title = "Test Menu";
        mService.getStkContext(0).mCurrentMenu = menu;

        Assert.assertSame("Must return stored current menu for slot 0", menu, mService.getMenu(0));
        Assert.assertNull("Must return null for slot 1", mService.getMenu(1));
        Assert.assertNull("Must return null for invalid slot", mService.getMenu(-5));
    }

    /** Verifies getMainMenu retrieves menu from mMainCmd in StkContext. */
    @Test
    public void testGetMainMenu_mainCmdPresent_returnsMainMenu() {
        CatCmdMessage mockMainCmd = mock(CatCmdMessage.class);
        Menu menu = new Menu();
        menu.title = "SIM Main Menu";
        when(mockMainCmd.getMenu()).thenReturn(menu);
        mService.getStkContext(1).mMainCmd = mockMainCmd;

        Menu retrievedMenu = mService.getMainMenu(1);
        Assert.assertNotNull("Retrieved main menu must not be null", retrievedMenu);
        Assert.assertEquals("Title must match", "SIM Main Menu", retrievedMenu.title);
    }

    /** Verifies pending activity instance getter and setter inside StkContext. */
    @Test
    public void testStkContext_setAndGetPendingActivityInstance_managesActivityRef() {
        StkAppService.StkContext context = mService.getStkContext(0);
        Activity mockActivity = mock(Activity.class);

        context.setPendingActivityInstance(mockActivity);
        if (mService.mServiceLooper != null) {
            shadowOf(mService.mServiceLooper).idle();
        }
        Assert.assertSame(
                "Pending activity must match set instance",
                mockActivity,
                context.getPendingActivityInstance());
    }

    /** Verifies pending dialog instance getter and setter inside StkContext. */
    @Test
    public void testStkContext_setAndGetPendingDialogInstance_managesDialogRef() {
        StkAppService.StkContext context = mService.getStkContext(0);
        Activity mockDialog = mock(Activity.class);

        context.setPendingDialogInstance(mockDialog);
        if (mService.mServiceLooper != null) {
            shadowOf(mService.mServiceLooper).idle();
        }
        Assert.assertSame(
                "Pending dialog must match set instance",
                mockDialog,
                context.getPendingDialogInstance());
    }

    /** Verifies immediate dialog instance getter and setter inside StkContext. */
    @Test
    public void testStkContext_setAndGetImmediateDialogInstance_managesImmediateDialogRef() {
        StkAppService.StkContext context = mService.getStkContext(0);
        Activity mockImmediateDialog = mock(Activity.class);

        context.setImmediateDialogInstance(mockImmediateDialog);
        if (mService.mServiceLooper != null) {
            shadowOf(mService.mServiceLooper).idle();
        }
        Assert.assertSame(
                "Immediate dialog must match set instance",
                mockImmediateDialog,
                context.getImmediateDialogInstance());
    }

    /** Verifies multi-SIM dynamic configuration change updates active modem contexts. */
    @Test
    @EnableFlags(Flags.FLAG_CLEAN_UP_STK_SETUP_EVENTS)
    public void testHandleMultiSimConfigChanged_updatesModemCount() {
        // Initially, we have 2 modems (set up in setUp())
        Assert.assertNotNull("Slot 0 context must exist initially", mService.getStkContext(0));
        Assert.assertNotNull("Slot 1 context must exist initially", mService.getStkContext(1));

        StkAppService.StkContext context1 = mService.getStkContext(1);
        CatCmdMessage mockCmd = mock(CatCmdMessage.class);
        SetupEventListSettings settings = mockCmd.new SetupEventListSettings();
        settings.eventList = new int[] {5 /* USER_ACTIVITY_EVENT */};
        context1.mSetupEventListSettings = settings;
        context1.mCurrentSetupEventCmd = mockCmd;

        // Mock telephony manager to return 1 modem now
        when(mMockTelephonyManager.getActiveModemCount()).thenReturn(1);

        Handler handler = mService.getServiceHandlerForTest();
        Message msg = handler.obtainMessage(StkAppService.EVENT_MULTI_SIM_CONFIG_CHANGED);
        handler.sendMessage(msg);

        if (mService.mServiceLooper != null) {
            shadowOf(mService.mServiceLooper).idle();
        }

        // Verify that Slot 1 context is now null (removed) and Slot 0 still exists
        Assert.assertNotNull("Slot 0 context must still exist", mService.getStkContext(0));
        Assert.assertNull("Slot 1 context must be cleaned up", mService.getStkContext(1));
    }

    /**
     * Verifies that when flag is disabled, multi-SIM reduction cleans up context without throwing.
     */
    @Test
    @DisableFlags(Flags.FLAG_CLEAN_UP_STK_SETUP_EVENTS)
    public void testHandleMultiSimConfigChanged_flagDisabled_updatesModemCount() {
        Assert.assertNotNull("Slot 0 context must exist initially", mService.getStkContext(0));
        Assert.assertNotNull("Slot 1 context must exist initially", mService.getStkContext(1));

        when(mMockTelephonyManager.getActiveModemCount()).thenReturn(1);

        Handler handler = mService.getServiceHandlerForTest();
        Message msg = handler.obtainMessage(StkAppService.EVENT_MULTI_SIM_CONFIG_CHANGED);
        handler.sendMessage(msg);

        if (mService.mServiceLooper != null) {
            shadowOf(mService.mServiceLooper).idle();
        }

        Assert.assertNotNull("Slot 0 context must still exist", mService.getStkContext(0));
        Assert.assertNull("Slot 1 context must be cleaned up", mService.getStkContext(1));
    }

    /**
     * Verifies that when card is absent, setup event list settings and command are cleared.
     */
    @Test
    @EnableFlags(Flags.FLAG_CLEAN_UP_STK_SETUP_EVENTS)
    public void testHandleCardStatusChange_cardAbsent_clearsSetupEventSettings() {
        StkAppService.StkContext context = mService.getStkContext(0);
        CatCmdMessage mockCmd = mock(CatCmdMessage.class);
        SetupEventListSettings settings = mockCmd.new SetupEventListSettings();
        settings.eventList = new int[] {5 /* USER_ACTIVITY_EVENT */};

        context.mSetupEventListSettings = settings;
        context.mCurrentSetupEventCmd = mockCmd;

        Handler handler = mService.getServiceHandlerForTest();

        Bundle args = new Bundle();
        args.putBoolean(AppInterface.CARD_STATUS, false);

        Message msg = handler.obtainMessage(StkAppService.OP_CARD_STATUS_CHANGED, 0, 0, args);
        handler.sendMessage(msg);

        if (mService.mServiceLooper != null) {
            shadowOf(mService.mServiceLooper).idle();
        }

        Assert.assertNull("mSetupEventListSettings must be cleared on card absent",
                context.mSetupEventListSettings);
        Assert.assertNull("mCurrentSetupEventCmd must be cleared on card absent",
                context.mCurrentSetupEventCmd);
    }

    /**
     * Verifies that when flag is disabled, setup event list settings are preserved on card absent.
     */
    @Test
    @DisableFlags(Flags.FLAG_CLEAN_UP_STK_SETUP_EVENTS)
    public void testHandleCardStatusChange_cardAbsent_flagDisabled_retainsSetupEventSettings() {
        StkAppService.StkContext context = mService.getStkContext(0);
        CatCmdMessage mockCmd = mock(CatCmdMessage.class);
        SetupEventListSettings settings = mockCmd.new SetupEventListSettings();
        settings.eventList = new int[] {5 /* USER_ACTIVITY_EVENT */};

        context.mSetupEventListSettings = settings;
        context.mCurrentSetupEventCmd = mockCmd;

        Handler handler = mService.getServiceHandlerForTest();

        Bundle args = new Bundle();
        args.putBoolean(AppInterface.CARD_STATUS, false);

        Message msg = handler.obtainMessage(StkAppService.OP_CARD_STATUS_CHANGED, 0, 0, args);
        handler.sendMessage(msg);

        if (mService.mServiceLooper != null) {
            shadowOf(mService.mServiceLooper).idle();
        }

        Assert.assertNotNull("mSetupEventListSettings must be retained when flag disabled",
                context.mSetupEventListSettings);
        Assert.assertNotNull("mCurrentSetupEventCmd must be retained when flag disabled",
                context.mCurrentSetupEventCmd);
    }

    /**
     * Verifies that when ICC refresh is INIT or RESET, setup event list settings are cleared.
     */
    @Test
    @EnableFlags(Flags.FLAG_CLEAN_UP_STK_SETUP_EVENTS)
    public void testHandleCardStatusChange_iccRefreshInit_clearsSetupEventSettings() {
        StkAppService.StkContext context = mService.getStkContext(0);
        CatCmdMessage mockCmd = mock(CatCmdMessage.class);
        SetupEventListSettings settings = mockCmd.new SetupEventListSettings();
        settings.eventList = new int[] {5 /* USER_ACTIVITY_EVENT */};

        context.mSetupEventListSettings = settings;
        context.mCurrentSetupEventCmd = mockCmd;

        Handler handler = mService.getServiceHandlerForTest();

        Bundle args = new Bundle();
        args.putBoolean(AppInterface.CARD_STATUS, true);
        args.putInt(AppInterface.REFRESH_RESULT, IccRefreshResponse.REFRESH_RESULT_INIT);

        Message msg = handler.obtainMessage(StkAppService.OP_CARD_STATUS_CHANGED, 0, 0, args);
        handler.sendMessage(msg);

        if (mService.mServiceLooper != null) {
            shadowOf(mService.mServiceLooper).idle();
        }

        Assert.assertNull("mSetupEventListSettings must be cleared on ICC refresh INIT",
                context.mSetupEventListSettings);
        Assert.assertNull("mCurrentSetupEventCmd must be cleared on ICC refresh INIT",
                context.mCurrentSetupEventCmd);
    }

    /**
     * Verifies that when flag is disabled, setup event list settings are preserved on INIT refresh.
     */
    @Test
    @DisableFlags(Flags.FLAG_CLEAN_UP_STK_SETUP_EVENTS)
    public void testHandleCardStatusChange_iccRefreshInit_flagDisabled_retainsSetupEventSettings() {
        StkAppService.StkContext context = mService.getStkContext(0);
        CatCmdMessage mockCmd = mock(CatCmdMessage.class);
        SetupEventListSettings settings = mockCmd.new SetupEventListSettings();
        settings.eventList = new int[] {5 /* USER_ACTIVITY_EVENT */};

        context.mSetupEventListSettings = settings;
        context.mCurrentSetupEventCmd = mockCmd;

        Handler handler = mService.getServiceHandlerForTest();

        Bundle args = new Bundle();
        args.putBoolean(AppInterface.CARD_STATUS, true);
        args.putInt(AppInterface.REFRESH_RESULT, IccRefreshResponse.REFRESH_RESULT_INIT);

        Message msg = handler.obtainMessage(StkAppService.OP_CARD_STATUS_CHANGED, 0, 0, args);
        handler.sendMessage(msg);

        if (mService.mServiceLooper != null) {
            shadowOf(mService.mServiceLooper).idle();
        }

        Assert.assertNotNull("mSetupEventListSettings must be retained when flag disabled",
                context.mSetupEventListSettings);
        Assert.assertNotNull("mCurrentSetupEventCmd must be retained when flag disabled",
                context.mCurrentSetupEventCmd);
    }

    /**
     * Verifies that when ICC refresh is RESET, setup event list settings are cleared.
     */
    @Test
    @EnableFlags(Flags.FLAG_CLEAN_UP_STK_SETUP_EVENTS)
    public void testHandleCardStatusChange_iccRefreshReset_clearsSetupEventSettings() {
        StkAppService.StkContext context = mService.getStkContext(0);
        CatCmdMessage mockCmd = mock(CatCmdMessage.class);
        SetupEventListSettings settings = mockCmd.new SetupEventListSettings();
        settings.eventList = new int[] {5 /* USER_ACTIVITY_EVENT */};

        context.mSetupEventListSettings = settings;
        context.mCurrentSetupEventCmd = mockCmd;

        Handler handler = mService.getServiceHandlerForTest();

        Bundle args = new Bundle();
        args.putBoolean(AppInterface.CARD_STATUS, true);
        args.putInt(AppInterface.REFRESH_RESULT, IccRefreshResponse.REFRESH_RESULT_RESET);

        Message msg = handler.obtainMessage(StkAppService.OP_CARD_STATUS_CHANGED, 0, 0, args);
        handler.sendMessage(msg);

        if (mService.mServiceLooper != null) {
            shadowOf(mService.mServiceLooper).idle();
        }

        Assert.assertNull("mSetupEventListSettings must be cleared on ICC refresh RESET",
                context.mSetupEventListSettings);
        Assert.assertNull("mCurrentSetupEventCmd must be cleared on ICC refresh RESET",
                context.mCurrentSetupEventCmd);
    }

    /**
     * Verifies that when ICC refresh is FILE_UPDATE, setup event list settings are preserved.
     */
    @Test
    @EnableFlags(Flags.FLAG_CLEAN_UP_STK_SETUP_EVENTS)
    public void testHandleCardStatusChange_iccRefreshFileUpdate_retainsSetupEventSettings() {
        StkAppService.StkContext context = mService.getStkContext(0);
        CatCmdMessage mockCmd = mock(CatCmdMessage.class);
        SetupEventListSettings settings = mockCmd.new SetupEventListSettings();
        settings.eventList = new int[] {5 /* USER_ACTIVITY_EVENT */};

        context.mSetupEventListSettings = settings;
        context.mCurrentSetupEventCmd = mockCmd;

        Handler handler = mService.getServiceHandlerForTest();

        Bundle args = new Bundle();
        args.putBoolean(AppInterface.CARD_STATUS, true);
        args.putInt(AppInterface.REFRESH_RESULT, IccRefreshResponse.REFRESH_RESULT_FILE_UPDATE);

        Message msg = handler.obtainMessage(StkAppService.OP_CARD_STATUS_CHANGED, 0, 0, args);
        handler.sendMessage(msg);

        if (mService.mServiceLooper != null) {
            shadowOf(mService.mServiceLooper).idle();
        }

        Assert.assertNotNull("mSetupEventListSettings must be retained on file update",
                context.mSetupEventListSettings);
        Assert.assertNotNull("mCurrentSetupEventCmd must be retained on file update",
                context.mCurrentSetupEventCmd);
        Assert.assertSame(settings, context.mSetupEventListSettings);
    }

    /**
     * Verifies multi-SIM isolation: unregistering an event on slot 0 retains registration
     * if slot 1 continues to require the event.
     */
    @Test
    @EnableFlags(Flags.FLAG_CLEAN_UP_STK_SETUP_EVENTS)
    public void testHandleCardStatusChange_multiSim_retainsEventForOtherSlot() {
        StkAppService.StkContext context0 = mService.getStkContext(0);
        StkAppService.StkContext context1 = mService.getStkContext(1);

        CatCmdMessage mockCmd0 = mock(CatCmdMessage.class);
        SetupEventListSettings settings0 = mockCmd0.new SetupEventListSettings();
        settings0.eventList = new int[] {5 /* USER_ACTIVITY_EVENT */};
        context0.mSetupEventListSettings = settings0;
        context0.mCurrentSetupEventCmd = mockCmd0;

        CatCmdMessage mockCmd1 = mock(CatCmdMessage.class);
        SetupEventListSettings settings1 = mockCmd1.new SetupEventListSettings();
        settings1.eventList = new int[] {5 /* USER_ACTIVITY_EVENT */};
        context1.mSetupEventListSettings = settings1;
        context1.mCurrentSetupEventCmd = mockCmd1;

        Handler handler = mService.getServiceHandlerForTest();

        Bundle args = new Bundle();
        args.putBoolean(AppInterface.CARD_STATUS, false);

        Message msg = handler.obtainMessage(StkAppService.OP_CARD_STATUS_CHANGED, 0, 0, args);
        handler.sendMessage(msg);

        if (mService.mServiceLooper != null) {
            shadowOf(mService.mServiceLooper).idle();
        }

        Assert.assertNull("Slot 0 setup events must be cleared on card absent",
                context0.mSetupEventListSettings);
        Assert.assertNotNull("Slot 1 setup events must remain registered",
                context1.mSetupEventListSettings);
        Assert.assertSame(settings1, context1.mSetupEventListSettings);
    }
}
