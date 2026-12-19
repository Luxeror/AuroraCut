package com.luxeron.auroracut.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luxeron.auroracut.R

@Composable
fun GalleryHero(world: AccentWorld, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    // Keep the text on opaque paper, including at the largest accessibility scales.
    Column(modifier.fillMaxWidth().clip(shape).background(colors.surface)) {
        if (LocalDensity.current.fontScale > 1.15f) {
            WorldScene(world, Modifier.fillMaxWidth().aspectRatio(2.4f))
            LibraryTitle(world, Modifier.padding(18.dp))
        } else {
            Box(Modifier.fillMaxWidth().heightIn(min = 148.dp), contentAlignment = Alignment.CenterStart) {
                WorldScene(
                    world = world,
                    modifier = Modifier.matchParentSize(),
                    banner = true
                )
                LibraryTitle(world, Modifier.fillMaxWidth(0.58f).padding(start = 16.dp, top = 14.dp, bottom = 14.dp))
            }
        }
    }
}

@Composable
private fun LibraryTitle(world: AccentWorld, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(
            text = stringResource(R.string.app_name).uppercase(),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.5.sp,
            color = MaterialTheme.colorScheme.primary
        )
        Heading(stringResource(R.string.worlds_library))
        Text(
            text = stringResource(world.label),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 14.sp
        )
    }
}

@Composable
private fun Heading(label: String) {
    Text(
        text = label,
        modifier = Modifier.semantics { heading() },
        fontSize = 26.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.Serif,
        color = MaterialTheme.colorScheme.onBackground
    )
}

@Composable
fun WorldsScreen(
    selectedWorld: AccentWorld,
    onWorldSelected: (AccentWorld) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 148.dp),
        modifier = modifier.fillMaxWidth().selectableGroup(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "heading", span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Heading(stringResource(R.string.worlds_heading))
                Text(
                    text = stringResource(R.string.worlds_current, stringResource(selectedWorld.label)),
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        items(AccentWorld.entries, key = { it.name }) { world ->
            WorldTile(world, selectedWorld == world) { onWorldSelected(world) }
        }
    }
}

@Composable
private fun WorldTile(world: AccentWorld, selected: Boolean, onSelect: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    val line = if (selected) colors.primary else colors.outlineVariant
    Column(
        Modifier
            .testTag("world_" + world.name)
            .clip(shape)
            .background(colors.surface)
            .border(if (selected) 2.dp else 1.dp, line, shape)
            .selectable(selected, role = Role.RadioButton, onClick = onSelect)
    ) {
        WorldScene(world, Modifier.fillMaxWidth().aspectRatio(1.48f))
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(world.label),
                modifier = Modifier.weight(1f),
                color = colors.onSurface,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold
            )
            Canvas(Modifier.size(18.dp)) {
                val ink = Color(world.accentHex)
                val width = 2.dp.toPx()
                drawCircle(ink, style = Stroke(width))
                if (selected) {
                    drawCircle(ink)
                    val joint = Offset(size.width * 0.44f, size.height * 0.65f)
                    drawLine(Color.Black, Offset(size.width * 0.25f, center.y), joint, width, StrokeCap.Round)
                    drawLine(Color.Black, joint, Offset(size.width * 0.73f, size.height * 0.34f), width, StrokeCap.Round)
                }
            }
        }
    }
}
