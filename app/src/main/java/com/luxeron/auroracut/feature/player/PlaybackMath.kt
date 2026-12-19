package com.luxeron.auroracut.feature.player

import java.util.Locale
import kotlin.math.roundToLong

internal fun seekTarget(positionMs: Long, deltaMs: Long, durationMs: Long): Long =
    (positionMs + deltaMs).coerceIn(0, durationMs.takeIf { it > 0 } ?: Long.MAX_VALUE)

// Nominal frame times only. Media3 may seek to a different presentation timestamp on VFR.
internal fun frameTarget(positionMs: Long, fps: Float, forward: Boolean, durationMs: Long): Long {
    require(fps.isFinite() && fps > 0)
    val frame = (positionMs * fps.toDouble() / 1_000).roundToLong()
    val next = frame + if (forward) 1 else -1
    val target = (next * 1_000.0 / fps).roundToLong()
    return target.coerceIn(0, durationMs.takeIf { it > 0 }?.minus(1) ?: Long.MAX_VALUE)
}

internal fun playbackClock(ms: Long): String {
    val total = ms.coerceAtLeast(0) / 1_000
    val seconds = total % 60
    val minutes = total / 60
    return if (minutes >= 60) {
        String.format(Locale.ROOT, "%d:%02d:%02d", minutes / 60, minutes % 60, seconds)
    } else {
        String.format(Locale.ROOT, "%d:%02d", minutes, seconds)
    }
}

internal fun timecode(ms: Long): String =
    playbackClock(ms) + "." + (ms.coerceAtLeast(0) % 1_000).toString().padStart(3, '0')
