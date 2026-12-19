package com.luxeron.auroracut.feature.player.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackLoopTest {
    @Test
    fun disabledWhenNoStartOrStartPastEndOfFile() {
        assertEquals(PlaybackLoop.Empty, PlaybackLoop.at(-1, 25, 100))
        assertEquals(PlaybackLoop.Empty, PlaybackLoop.at(100, 120, 100))
    }

    @Test
    fun keepsOnlyStartForMissingOrReversedEnd() {
        for (b in listOf(-1L, 10L, 20L)) {
            val loop = PlaybackLoop.at(20, b, 100)
            assertFalse(loop.active)
            assertEquals(20L, loop.start)
            assertEquals(-1L, loop.end)
            assertFalse(loop.shouldRewind(99, playing = true))
        }
    }

    @Test
    fun clampsToKnownDurationAndKeepsBoundariesWhenUnknown() {
        assertEquals(100L, PlaybackLoop.at(0, 110, 100).end)
        assertEquals(110L, PlaybackLoop.at(0, 110, -1).end)
    }

    @Test
    fun seekPastBRewindsOnlyOnPlayback() {
        val loop = PlaybackLoop.at(20, 40, 100)
        assertFalse(loop.shouldRewind(39, playing = true))
        assertTrue(loop.shouldRewind(40, playing = true))
        assertFalse(loop.shouldRewind(70, playing = false))
        assertTrue(loop.shouldRewind(70, playing = true))
    }
}
