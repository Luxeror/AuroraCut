package com.luxeron.auroracut.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver

private val Bone = Color(0xFFE8DCC4)
private val Iron = Color(0xFF171516)
private val Coal = Color(0xFF0B0A0A)

internal fun AccentWorld.colorScheme(): ColorScheme {
    val ink = Color(primaryHex)
    val accent = Color(accentHex)
    val paper = Color.White.copy(alpha = 0.3f).compositeOver(Bone)
    val ash = Color(0xFFC2B9BA)
    val panel = ink.copy(alpha = 0.09f).compositeOver(Coal)
    val iron = ink.copy(alpha = 0.08f).compositeOver(Iron)
    val selected = ink.copy(alpha = 0.28f).compositeOver(Iron)
    val edge = accent.copy(alpha = 0.24f).compositeOver(iron)
    return darkColorScheme(
        primary = accent,
        onPrimary = Coal,
        primaryContainer = selected,
        onPrimaryContainer = paper,
        inversePrimary = selected,
        secondary = accent.copy(alpha = 0.74f).compositeOver(paper),
        onSecondary = Coal,
        secondaryContainer = selected,
        onSecondaryContainer = paper,
        tertiary = Bone,
        onTertiary = Coal,
        tertiaryContainer = iron,
        onTertiaryContainer = Bone,
        background = Color.Black,
        onBackground = paper,
        surface = panel,
        onSurface = Bone,
        surfaceVariant = iron,
        onSurfaceVariant = ash,
        surfaceTint = accent,
        surfaceDim = panel,
        surfaceBright = selected,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = panel,
        surfaceContainer = iron,
        surfaceContainerHigh = ink.copy(alpha = 0.14f).compositeOver(Iron),
        surfaceContainerHighest = ink.copy(alpha = 0.2f).compositeOver(Iron),
        outline = ash.copy(alpha = 0.72f).compositeOver(iron),
        outlineVariant = edge,
        inverseSurface = paper,
        inverseOnSurface = panel
    )
}

@Composable
fun AuroraTheme(
    world: AccentWorld = AccentWorld.MOROK,
    content: @Composable () -> Unit
) {
    MaterialTheme(colorScheme = remember(world) { world.colorScheme() }, content = content)
}
