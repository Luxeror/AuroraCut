package com.luxeron.auroracut.feature.gallery

import com.luxeron.auroracut.domain.media.PlaceCell
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaceCellTest {
    @Test
    fun signedCoordinatesAreRoundedAndAltitudeIsDiscarded() {
        val cell = requireNotNull(PlaceCell.fromMetadata("-33.871+151.207+10.2/"))
        assertEquals(-3387, cell.latitude)
        assertEquals(15121, cell.longitude)
        assertEquals(cell, PlaceCell.fromMetadata("-33.872+151.209"))
    }

    @Test
    fun invalidOrMissingMetadataDoesNotCreateACell() {
        listOf(null, "", "+91.0-080.0", "57.8,43.2", "+55.0-181.0/", "+12+123junk").forEach {
            assertNull(PlaceCell.fromMetadata(it))
        }
    }
}
