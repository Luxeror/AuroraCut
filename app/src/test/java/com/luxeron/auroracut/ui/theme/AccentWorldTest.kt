package com.luxeron.auroracut.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class AccentWorldTest {
    @Test
    fun allWorldsHaveDistinctPrimaryAccents() {
        val colors = AccentWorld.entries.map { it.primaryHex }
        assertEquals(4, colors.toSet().size)
    }

    @Test
    fun defaultWorldIsMorok() {
        assertEquals(AccentWorld.MOROK, AccentWorld.entries.first())
    }

    @Test
    fun morokUsesBloodPalette() {
        assertEquals(0xFF8B0000, AccentWorld.MOROK.primaryHex)
        assertEquals(0xFFB3121A, AccentWorld.MOROK.secondaryHex)
        assertEquals(0xFFE01B24, AccentWorld.MOROK.highlightHex)
    }
}
