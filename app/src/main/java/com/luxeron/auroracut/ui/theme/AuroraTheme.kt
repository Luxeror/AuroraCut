package com.luxeron.auroracut.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Void = Color(0xFF000000)
private val Coal = Color(0xFF0B0A0A)
private val Iron = Color(0xFF171516)
private val ForgedIron = Color(0xFF282326)
private val Bone = Color(0xFFE8DCC4)
private val Ash = Color(0xFFAAA2A1)

@Composable
fun AuroraTheme(
    world: AccentWorld = AccentWorld.MOROK,
    content: @Composable () -> Unit
) {
    val scheme = darkColorScheme(
        primary = Color(world.primaryHex),
        onPrimary = Bone,
        primaryContainer = Color(world.secondaryHex),
        onPrimaryContainer = Bone,
        secondary = Color(world.highlightHex),
        onSecondary = Void,
        background = Void,
        onBackground = Bone,
        surface = Coal,
        onSurface = Bone,
        surfaceVariant = Iron,
        onSurfaceVariant = Ash,
        outline = ForgedIron
    )
    MaterialTheme(colorScheme = scheme, content = content)
}
