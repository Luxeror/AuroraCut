package com.luxeron.auroracut.domain.media

import kotlin.math.roundToInt

/** An approximate area, rounded to hundredths of a degree. Never persist raw GPS tags. */
@ConsistentCopyVisibility
data class PlaceCell private constructor(val latitude: Int, val longitude: Int) {
    companion object {
        // MediaMetadataRetriever returns signed ISO 6709 decimal degrees, optionally with altitude.
        private val coordinates = Regex("""([+-]\d{2}(?:\.\d+)?)([+-]\d{3}(?:\.\d+)?)(?:[+-]\d+(?:\.\d+)?)?/?""")

        fun fromMetadata(value: String?): PlaceCell? {
            val match = coordinates.matchEntire(value?.trim() ?: return null) ?: return null
            val lat = match.groupValues[1].toDouble()
            val lon = match.groupValues[2].toDouble()
            if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
            return PlaceCell((lat * 100).roundToInt(), (lon * 100).roundToInt())
        }
    }
}
