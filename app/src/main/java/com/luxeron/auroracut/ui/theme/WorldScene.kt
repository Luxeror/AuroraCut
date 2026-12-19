package com.luxeron.auroracut.ui.theme

import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser

/**
 * Single woodcut in a 160 × 116 viewport. The moon anchors the composition at
 * (80, 48); wide panels reveal more of the forest without stretching the seal.
 */
@Composable
internal fun WorldScene(world: AccentWorld, modifier: Modifier, banner: Boolean = false) {
    val panel = if (banner) MaterialTheme.colorScheme.surface else Color.Black
    Spacer(
        modifier.drawWithCache {
            val ink = Color(world.primaryHex)
            val ember = Color(world.secondaryHex)
            val shine = Color(world.highlightHex)
            val shadow = Color(0xFF090809)
            val moon = Offset(80f, 48f)
            val unit = minOf(size.height / 116f, size.width / if (banner) 214f else 122f)
            val horizon = size.height - 116f * unit
            val left = size.width * if (banner) 0.78f else 0.5f
            val seal = world.seal()
            val silhouette = seal.silhouette.path()
            val engraving = seal.engraving.path()
            val sparks = seal.sparks.path()
            val halo = Stroke(0.55f)
            val sky = Brush.verticalGradient(
                0f to shadow, 0.54f to ink, 0.74f to ember, 1f to shadow
            )
            val disc = Brush.verticalGradient(listOf(shine, ember), startY = 16f, endY = 80f)
            val haze = Brush.radialGradient(listOf(shine.copy(alpha = 0.32f), Color.Transparent), moon, 65f)
            val veil = if (banner) Brush.horizontalGradient(
                0f to panel, 0.58f to panel, 0.72f to panel.copy(alpha = 0f), 1f to panel.copy(alpha = 0f)
            ) else null

            onDrawBehind {
                drawRect(sky)
                withTransform({
                    clipRect()
                    translate(left - 80f * unit, horizon)
                    scale(unit, unit, pivot = Offset.Zero)
                }) {
                    drawCircle(haze, radius = 65f, center = moon)
                    drawCircle(shine, radius = 36f, center = moon, alpha = 0.55f, style = halo)
                    drawCircle(disc, radius = 31f, center = moon)
                    drawPath(ridge, shadow, alpha = 0.42f)
                    drawPath(mist, shine, alpha = 0.30f)
                    drawPath(thicket, shadow, alpha = 0.64f)
                    drawPath(silhouette, shadow)
                    drawPath(engraving, shine)
                    drawPath(sparks, Color(0xFFFFE7BB))
                }
                if (veil != null) drawRect(veil)
            }
        }
    )
}

private fun String.path(): Path = PathParser().parsePathString(this).toPath()

private const val RIDGE =
    "M-160 62 L-42 33 0 56 14 43 23 51 27 49 40 61 48 56 72 77 91 70 99 72 126 53 131 55 146 38 " +
        "170 53 188 42 310 64 V119 H-160Z"

private const val MIST =
    "M-20 71 Q30 70 47 66 L31 69 70 70 48 72 Z M100 58 L130 56 121 54 180 56 140 60 Z " +
        "M15 82 L116 78 88 81 182 81 117 86 Z M19 45 L50 42 36 42 65 39 61 42 76 43 Z"

// These paths are the same in all 16 panels. They are never mutated after construction.
private val ridge = RIDGE.path()
private val mist = MIST.path()
private val thicket = treeline()

private fun treeline() = Path().apply {
    val heights = intArrayOf(17, 26, 13, 30, 21, 14, 24)
    for (index in -34..34) {
        val x = 80f + 6f * index
        val h = heights[Math.floorMod(index, heights.size)] * if (index in -6..6) 0.42f else 1f
        val y = 96f - h
        moveTo(x, y)
        for (i in 1..3) {
            lineTo(x + i * h * 0.06f, y + i * h * 0.25f)
            lineTo(x + i * h * 0.025f, y + i * h * 0.22f)
        }
        lineTo(x + h * 0.24f, y + h)
        lineTo(x - h * 0.24f, y + h)
        for (i in 3 downTo 1) {
            lineTo(x - i * h * 0.025f, y + i * h * 0.22f)
            lineTo(x - i * h * 0.06f, y + i * h * 0.25f)
        }
        close()
    }
    moveTo(-130f, 90f)
    lineTo(285f, 90f)
    lineTo(285f, 118f)
    lineTo(-130f, 118f)
    close()
}
