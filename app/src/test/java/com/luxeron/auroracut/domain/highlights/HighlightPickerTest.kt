package com.luxeron.auroracut.domain.highlights

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class HighlightPickerTest {
    @Test
    fun samplesStayInsideClipAndDecodeBudget() {
        assertEquals(listOf(0L), HighlightPicker(1).sampleTimesMs)
        val times = HighlightPicker(7_200_000).sampleTimesMs
        assertEquals(24, times.size)
        assertEquals(150_000L, times.first())
        assertEquals(7_050_000L, times.last())
        assertTrue(times.zipWithNext().all { (left, right) -> left < right })
    }

    @Test
    fun rejectsMissingOrOverflowingDurations() {
        assertThrows(IllegalArgumentException::class.java) { HighlightPicker(0) }
        assertThrows(IllegalArgumentException::class.java) { HighlightPicker(Long.MAX_VALUE) }
    }

    @Test
    fun favoursDetailedShotOverFlatFrameEvenWhenFlatComesAfterCut() {
        val picker = HighlightPicker(1_000)
        picker.add(250, 2, intArrayOf(gray(32), gray(190), gray(190), gray(32)))
        picker.add(750, 2, flat(100))
        assertEquals(listOf(250L), picker.select())
    }

    @Test
    fun sceneChangeWinsBetweenEquallyExposedCandidates() {
        val picker = HighlightPicker(1_000)
        picker.add(250, 2, flat(50))
        picker.add(750, 2, flat(170))
        assertEquals(listOf(750L), picker.select())
    }

    @Test
    fun avoidsBlackFramesFlashesAndNearDuplicatesEvenFarApart() {
        val picker = HighlightPicker(10_000)
        picker.add(250, 2, flat(0))
        picker.add(2_250, 2, flat(120))
        picker.add(4_250, 2, flat(255))
        picker.add(8_250, 2, flat(122))
        assertEquals(listOf(2_250L), picker.select())
    }

    @Test
    fun variedFootageGivesUpToFiveSeparatedSortedMarks() {
        val picker = HighlightPicker(24_000)
        picker.sampleTimesMs.forEachIndexed { index, time ->
            picker.add(time, 2, flat(22 + index * 9))
        }
        val picks = picker.select()
        assertEquals(5, picks.size)
        assertTrue(picks.zipWithNext().all { (left, right) -> right - left >= 2_400 })
        assertEquals(picks, picker.select())
    }

    @Test
    fun doesNotInventHighlightsForUnreadableOrBlackFootage() {
        val picker = HighlightPicker(1_000)
        assertThrows(IllegalStateException::class.java) { picker.select() }
        picker.add(250, 2, flat(0))
        assertThrows(IllegalStateException::class.java) { picker.select() }
    }

    private fun flat(value: Int) = IntArray(4) { gray(value) }

    private fun gray(value: Int) = (255 shl 24) or (value * 0x010101)
}
