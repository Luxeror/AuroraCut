package com.luxeron.auroracut.domain.highlights

import kotlin.math.abs

/** Scores a sparse sequence of video thumbnails, without Android or codec dependencies. */
internal class HighlightPicker(private val durationMs: Long) {
    init {
        // The decoder takes timestamps in microseconds.
        require(durationMs in 1..Long.MAX_VALUE / 1_000)
    }

    private val frames = mutableListOf<Frame>()

    // Sample at the centre of each interval to avoid the very first and last frames.
    val sampleTimesMs: List<Long> = run {
        val count = ((durationMs + 499) / 500).coerceAtMost(24).toInt()
        List(count) { index -> durationMs * (2 * index + 1) / (2 * count) }
    }

    /** Takes ownership of a small ARGB buffer. Missing samples (decoder returned null) may be omitted. */
    fun add(timeMs: Long, width: Int, pixels: IntArray) {
        require(timeMs in sampleTimesMs && timeMs > (frames.lastOrNull()?.timeMs ?: -1L))
        require(width > 0 && pixels.isNotEmpty() && pixels.size % width == 0)
        val change = frames.lastOrNull()?.let { difference(it.pixels, pixels) } ?: 0.0
        val quality = quality(width, pixels)
        // Prefer visible edges and good exposure, then reward activity and scene changes.
        // A cut into black or a blown-out flash should not win on change alone.
        val score = quality * (1.0 + 0.6 * (change / 64.0).coerceAtMost(1.0))
        frames += Frame(timeMs, score, pixels)
    }

    fun select(): List<Long> {
        check(frames.isNotEmpty()) { "No decodable video frames" }
        val picks = mutableListOf<Frame>()
        val spacingMs = maxOf(1_000L, durationMs / 10)
        for (frame in frames.sortedByDescending { it.score }) {
            // Suppress both nearby timestamps and near-identical shots at distant timestamps.
            if (frame.score < 0.1) break
            val duplicate = picks.any {
                abs(frame.timeMs - it.timeMs) < spacingMs || difference(frame.pixels, it.pixels) < 6.0
            }
            if (duplicate) continue
            picks += frame
            if (picks.size == 5) break
        }
        check(picks.isNotEmpty()) { "No visible scenes" }
        return picks.map { it.timeMs }.sorted()
    }

    private class Frame(val timeMs: Long, val score: Double, val pixels: IntArray)

    private fun quality(width: Int, pixels: IntArray): Double {
        var exposed = 0
        var edges = 0
        for (i in pixels.indices) {
            val y = luma(pixels[i])
            if (y in 16..239) exposed++
            if (i % width != 0) edges += abs(y - luma(pixels[i - 1]))
            if (i >= width) edges += abs(y - luma(pixels[i - width]))
        }
        val exposure = exposed.toDouble() / pixels.size
        val detail = (edges / (pixels.size * 48.0)).coerceAtMost(1.0)
        return exposure * 0.45 + detail * 0.55
    }

    private fun luma(argb: Int): Int =
        (77 * (argb shr 16 and 255) + 150 * (argb shr 8 and 255) + 29 * (argb and 255)) shr 8

    // Mean absolute RGB difference also detects transitions between similarly bright colours.
    private fun difference(a: IntArray, b: IntArray): Double {
        if (a.size != b.size) return 255.0
        var delta = 0
        for (i in a.indices) {
            delta += abs((a[i] shr 16 and 255) - (b[i] shr 16 and 255))
            delta += abs((a[i] shr 8 and 255) - (b[i] shr 8 and 255))
            delta += abs((a[i] and 255) - (b[i] and 255))
        }
        return delta / (3.0 * a.size)
    }
}
