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

import static org.mockito.Mockito.verify;

import android.media.ToneGenerator;

import com.android.internal.telephony.cat.Tone;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.robolectric.RobolectricTestRunner;

/**
 * Comprehensive unit tests for {@link TonePlayer}. Verifies tone ID mapping, startTone dispatching,
 * stop, and release operations.
 */
@RunWith(RobolectricTestRunner.class)
public class TonePlayerTest {

    @Mock private ToneGenerator mMockToneGenerator;

    private TonePlayer mTonePlayer;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        mTonePlayer = new TonePlayer(mMockToneGenerator);
    }

    /** Verifies playing Tone.DIAL maps to ToneGenerator.TONE_SUP_DIAL. */
    @Test
    public void testPlay_dialTone_startsSupervisorDialTone() {
        mTonePlayer.play(Tone.DIAL);
        verify(mMockToneGenerator).startTone(ToneGenerator.TONE_SUP_DIAL);
    }

    /** Verifies playing Tone.BUSY maps to ToneGenerator.TONE_SUP_BUSY. */
    @Test
    public void testPlay_busyTone_startsSupervisorBusyTone() {
        mTonePlayer.play(Tone.BUSY);
        verify(mMockToneGenerator).startTone(ToneGenerator.TONE_SUP_BUSY);
    }

    /** Verifies playing Tone.CONGESTION maps to ToneGenerator.TONE_SUP_CONGESTION. */
    @Test
    public void testPlay_congestionTone_startsSupervisorCongestionTone() {
        mTonePlayer.play(Tone.CONGESTION);
        verify(mMockToneGenerator).startTone(ToneGenerator.TONE_SUP_CONGESTION);
    }

    /** Verifies playing Tone.RADIO_PATH_ACK maps to ToneGenerator.TONE_SUP_RADIO_ACK. */
    @Test
    public void testPlay_radioPathAckTone_startsSupervisorRadioAckTone() {
        mTonePlayer.play(Tone.RADIO_PATH_ACK);
        verify(mMockToneGenerator).startTone(ToneGenerator.TONE_SUP_RADIO_ACK);
    }

    /** Verifies playing Tone.RADIO_PATH_NOT_AVAILABLE maps to TONE_SUP_RADIO_NOTAVAIL. */
    @Test
    public void testPlay_radioPathNotAvailableTone_startsSupervisorRadioNotAvailTone() {
        mTonePlayer.play(Tone.RADIO_PATH_NOT_AVAILABLE);
        verify(mMockToneGenerator).startTone(ToneGenerator.TONE_SUP_RADIO_NOTAVAIL);
    }

    /** Verifies playing Tone.ERROR_SPECIAL_INFO maps to TONE_SUP_ERROR. */
    @Test
    public void testPlay_errorSpecialInfoTone_startsSupervisorErrorTone() {
        mTonePlayer.play(Tone.ERROR_SPECIAL_INFO);
        verify(mMockToneGenerator).startTone(ToneGenerator.TONE_SUP_ERROR);
    }

    /** Verifies playing Tone.CALL_WAITING maps to TONE_SUP_CALL_WAITING. */
    @Test
    public void testPlay_callWaitingTone_startsSupervisorCallWaitingTone() {
        mTonePlayer.play(Tone.CALL_WAITING);
        verify(mMockToneGenerator).startTone(ToneGenerator.TONE_SUP_CALL_WAITING);
    }

    /** Verifies playing Tone.RINGING maps to TONE_SUP_RINGTONE. */
    @Test
    public void testPlay_ringingTone_startsSupervisorRingtone() {
        mTonePlayer.play(Tone.RINGING);
        verify(mMockToneGenerator).startTone(ToneGenerator.TONE_SUP_RINGTONE);
    }

    /** Verifies playing Tone.GENERAL_BEEP maps to TONE_PROP_BEEP. */
    @Test
    public void testPlay_generalBeepTone_startsPropBeepTone() {
        mTonePlayer.play(Tone.GENERAL_BEEP);
        verify(mMockToneGenerator).startTone(ToneGenerator.TONE_PROP_BEEP);
    }

    /** Verifies playing Tone.POSITIVE_ACK maps to TONE_PROP_ACK. */
    @Test
    public void testPlay_positiveAckTone_startsPropAckTone() {
        mTonePlayer.play(Tone.POSITIVE_ACK);
        verify(mMockToneGenerator).startTone(ToneGenerator.TONE_PROP_ACK);
    }

    /** Verifies playing Tone.NEGATIVE_ACK maps to TONE_PROP_NACK. */
    @Test
    public void testPlay_negativeAckTone_startsPropNackTone() {
        mTonePlayer.play(Tone.NEGATIVE_ACK);
        verify(mMockToneGenerator).startTone(ToneGenerator.TONE_PROP_NACK);
    }

    /** Verifies playing null tone defaults to TONE_PROP_BEEP. */
    @Test
    public void testPlay_nullTone_startsDefaultBeepTone() {
        mTonePlayer.play(null);
        verify(mMockToneGenerator).startTone(ToneGenerator.TONE_PROP_BEEP);
    }

    /** Verifies that if ToneGenerator is null, play does not throw NPE. */
    @Test
    public void testPlay_nullToneGenerator_doesNotThrowException() {
        mTonePlayer = new TonePlayer(null);
        mTonePlayer.play(Tone.DIAL);
    }

    /** Verifies stop stops the currently playing tone on ToneGenerator. */
    @Test
    public void testStop_activeGenerator_callsStopTone() {
        mTonePlayer.stop();
        verify(mMockToneGenerator).stopTone();
    }

    /** Verifies release releases resources on ToneGenerator. */
    @Test
    public void testRelease_activeGenerator_callsRelease() {
        mTonePlayer.release();
        verify(mMockToneGenerator).release();
    }
}
