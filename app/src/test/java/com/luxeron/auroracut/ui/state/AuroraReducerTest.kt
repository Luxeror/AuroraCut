package com.luxeron.auroracut.ui.state

import com.luxeron.auroracut.ui.theme.AccentWorld
import org.junit.Assert.assertEquals
import org.junit.Test

class AuroraReducerTest {
    @Test
    fun navigationChangesOnlyTheCurrentDestination() {
        val initial = AuroraUiState()
        val updated = AuroraReducer.reduce(
            initial,
            AuroraAction.Navigate(AuroraDestination.PROJECTS)
        )

        assertEquals(AuroraDestination.PROJECTS, updated.destination)
        assertEquals(initial.world, updated.world)
        assertEquals(initial.selectedMedia, updated.selectedMedia)
    }

    @Test
    fun worldSelectionChangesTheGlobalAccent() {
        val updated = AuroraReducer.reduce(
            AuroraUiState(),
            AuroraAction.SelectWorld(AccentWorld.NAV)
        )

        assertEquals(AccentWorld.NAV, updated.world)
    }
}
