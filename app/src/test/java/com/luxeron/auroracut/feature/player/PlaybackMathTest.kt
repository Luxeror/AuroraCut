package com.luxeron.auroracut.feature.player

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackMathTest {
    @Test
    fun seekClampsAtEitherEndAndHandlesUnknownDuration() {
        assertEquals(0L, seekTarget(230, -10_000, 30_000))
        assertEquals(30_000L, seekTarget(29_999, 10_000, 30_000))
        assertEquals(39_999L, seekTarget(29_999, 10_000, -1))
    }

    @Test
    fun fractionalFrameStepsAvoidAccumulatingRoundingError() {
        var position = 0L
        repeat(300) { position = frameTarget(position, 29.97f, true, 20_000) }
        assertEquals(10_010L, position)
        repeat(300) { position = frameTarget(position, 29.97f, false, 20_000) }
        assertEquals(0L, position)
    }

    @Test
    fun frameStepsStayInsideClip() {
        assertEquals(0L, frameTarget(0, 60f, false, 100))
        assertEquals(99L, frameTarget(83, 60f, true, 100))
        assertEquals(8L, frameTarget(0, 120f, true, -1))
    }

    @Test
    fun formatShortAndLongTimes() {
        assertEquals("0:00", playbackClock(-1))
        assertEquals("1:00.015", timecode(60_015))
        assertEquals("1:01:01.001", timecode(3_661_001))
    }
}
