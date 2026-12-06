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

import android.view.inputmethod.EditorInfo;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

/**
 * Comprehensive unit tests for {@link StkDigitsKeyListener}. Verifies accepted character set, input
 * type classification, and singleton lifecycle.
 */
@RunWith(RobolectricTestRunner.class)
public class StkDigitsKeyListenerTest {

    @Before
    public void setUp() {
        StkDigitsKeyListener.resetInstanceForTest();
    }

    @After
    public void tearDown() {
        StkDigitsKeyListener.resetInstanceForTest();
    }

    /**
     * Verifies that getInstance creates a new instance on first invocation and returns the exact
     * same instance on subsequent invocations.
     */
    @Test
    public void testGetInstance_returnsSingletonInstance() {
        StkDigitsKeyListener firstInstance = StkDigitsKeyListener.getInstance();
        Assert.assertNotNull("First instance should not be null", firstInstance);

        StkDigitsKeyListener secondInstance = StkDigitsKeyListener.getInstance();
        Assert.assertSame(
                "Subsequent calls must return the same singleton instance",
                firstInstance,
                secondInstance);
    }

    /** Verifies that getInputType returns EditorInfo.TYPE_CLASS_PHONE to open dialer keyboard. */
    @Test
    public void testGetInputType_returnsTypeClassPhone() {
        StkDigitsKeyListener listener = StkDigitsKeyListener.getInstance();
        int inputType = listener.getInputType();

        Assert.assertEquals(
                "Input type must be TYPE_CLASS_PHONE", EditorInfo.TYPE_CLASS_PHONE, inputType);
    }

    /** Verifies that getAcceptedChars returns the complete set of telephone digits and symbols. */
    @Test
    public void testGetAcceptedChars_containsAllTelephoneCharacters() {
        StkDigitsKeyListener listener = StkDigitsKeyListener.getInstance();
        char[] acceptedChars = listener.getAcceptedChars();

        char[] expectedChars =
                new char[] {'0', '1', '2', '3', '4', '5', '6', '7', '8', '9', '*', '#', '+'};
        Assert.assertArrayEquals(
                "Accepted characters must match standard phone keypad set",
                expectedChars,
                acceptedChars);
    }
}
