package com.luxeron.auroracut.feature.player.service

/** An unset end is intentional while the user is still choosing point B. */
@ConsistentCopyVisibility
internal data class PlaybackLoop private constructor(val start: Long, val end: Long) {
    val active: Boolean get() = end >= 0

    fun shouldRewind(position: Long, playing: Boolean): Boolean = active && playing && position >= end

    companion object {
        val Empty = PlaybackLoop(-1L, -1L)

        fun at(a: Long, b: Long, duration: Long): PlaybackLoop {
            if (a < 0 || (duration > 0 && a >= duration)) return Empty
            val end = if (duration > 0) minOf(duration, b) else b
            return PlaybackLoop(a, end.takeIf { it > a } ?: -1L)
        }
    }
}
