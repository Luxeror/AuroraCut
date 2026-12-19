package com.luxeron.auroracut.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.PathParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AccentWorldTest {
    @Test
    fun allWorldsHaveDistinctAccentsAndLabels() {
        val worlds = AccentWorld.entries
        assertTrue(worlds.size >= 16)
        assertEquals(worlds.size, worlds.map { it.label }.toSet().size)
        assertEquals(worlds.size, worlds.map { it.primaryHex }.toSet().size)
        assertEquals(worlds.size, worlds.map { it.colorScheme().primary }.toSet().size)
    }

    @Test
    fun eachWorldHasItsOwnParsableCarving() {
        val shapes = AccentWorld.entries.map { it.seal() }
        assertEquals(shapes.size, shapes.map { it.silhouette }.toSet().size)
        for (shape in shapes) {
            for (layer in listOf(shape.silhouette, shape.engraving, shape.sparks)) {
                assertTrue(PathParser().parsePathString(layer).toNodes().isNotEmpty())
            }
        }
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

    @Test
    fun normalTextAndInteractiveEdgesMeetWcagAA() {
        for (world in AccentWorld.entries) {
            fun check(foreground: Color, background: Color, minimum: Float = 4.5f) {
                val a = foreground.luminance()
                val b = background.luminance()
                val ratio = (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f)
                assertTrue("$world $foreground on $background = $ratio", ratio >= minimum)
            }
            with(world.colorScheme()) {
                check(onPrimary, primary)
                check(onSecondary, secondary)
                check(onPrimaryContainer, primaryContainer)
                check(onSecondaryContainer, secondaryContainer)
                check(onBackground, background)
                for (layer in listOf(background, surface, surfaceVariant, surfaceContainerHighest)) {
                    check(primary, layer)
                    check(secondary, layer)
                    check(onSurface, layer)
                    check(onSurfaceVariant, layer)
                    check(outline, layer, 3f)
                }
            }
        }
    }
}
