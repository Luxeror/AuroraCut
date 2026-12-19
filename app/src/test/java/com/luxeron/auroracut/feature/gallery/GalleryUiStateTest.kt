package com.luxeron.auroracut.feature.gallery

import com.luxeron.auroracut.domain.media.PlaceCell
import com.luxeron.auroracut.domain.media.VideoAsset
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class GalleryUiStateTest {

    private val clips = listOf(
        VideoAsset(
            id = "1",
            uri = "content://media/external/video/media/1",
            displayName = "GoPro_Action.mp4",
            durationMs = 12_500,
            dateAddedMs = 1_700_000_000_000,
            sizeBytes = 12_000_000,
            width = 3840,
            height = 2160,
            relativePath = "Movies/Trips/"
        ),
        VideoAsset(
            id = "2",
            uri = "content://media/external/video/media/2",
            displayName = "Family_Day.mp4",
            durationMs = 45_000,
            dateAddedMs = 1_700_000_100_000,
            sizeBytes = 4_000_000,
            width = 1920,
            height = 1080,
            relativePath = "Movies/Family/"
        )
    )

    @Test
    fun blankSearchReturnsEveryVideo() {
        assertEquals(2, GalleryUiState(videos = clips).filteredVideos.size)
    }

    @Test
    fun searchMatchesFileNameWithoutCaseSensitivity() {
        val result = GalleryUiState(videos = clips, searchQuery = "gopro").filteredVideos
        assertEquals(listOf("1"), result.map { it.id })
    }

    @Test
    fun searchMatchesRelativeFolder() {
        val result = GalleryUiState(videos = clips, searchQuery = "family").filteredVideos
        assertEquals(listOf("2"), result.map { it.id })
    }

    @Test
    fun twoDecembersOnTheSameWeekdayAreNotMerged() {
        val records = listOf("2016-12-19", "2022-12-19").mapIndexed { i, day ->
            clips[i].copy(dateAddedMs = Instant.parse("${day}T08:00:00Z").toEpochMilli())
        }
        val result = GalleryUiState(videos = records).project(ZoneId.of("UTC"))
        assertEquals(
            listOf(Heading.Day(LocalDate.of(2016, 12, 19)), Heading.Day(LocalDate.of(2022, 12, 19))),
            result.sections.keys.toList()
        )
    }

    @Test
    fun datesRespectLocalMidnight() {
        val video = clips.first().copy(dateAddedMs = Instant.parse("2026-03-15T21:15:00Z").toEpochMilli())
        val result = GalleryUiState(videos = listOf(video)).project(ZoneId.of("Europe/Moscow"))
        assertEquals(Heading.Day(LocalDate.of(2026, 3, 16)), result.sections.keys.single())
    }

    @Test
    fun folderSortKeepsTheWholePath() {
        val records = listOf(clips[0], clips[1].copy(relativePath = "Camera/Trips/"))
        val result = GalleryUiState(videos = records, mode = GalleryMode.FOLDER).project()
        assertEquals(
            listOf(Heading.Folder("Camera/Trips"), Heading.Folder("Movies/Trips")),
            result.sections.keys.toList()
        )
    }

    @Test
    fun importsRemainAvailableAndSearchableWithNoPermission() {
        val state = GalleryUiState(imports = clips, searchQuery = "   FaMILy  ")
        assertEquals(listOf(clips.last()), state.project().sections[Heading.Imports])
        assertEquals(0, state.copy(mode = GalleryMode.PLACES).project().nextBatch.size)
    }

    @Test
    fun sharedLocalClipsRetainDurationAndDimensionsWhileAccessIsGranted() {
        val imported = clips.first().copy(durationMs = 0, width = 0, height = 0)
        val state = GalleryUiState(videos = clips, imports = listOf(imported))
        assertEquals(clips.first(), state.project().sections[Heading.Imports]?.single())
        assertEquals(imported, state.copy(videos = emptyList()).project().sections[Heading.Imports]?.single())
    }

    @Test
    fun noModeShowsDuplicateUrisEvenIfBothSourcesContainThem() {
        GalleryMode.entries.forEach { mode ->
            val state = GalleryUiState(videos = clips + clips, imports = listOf(clips[0], clips[0]), mode = mode)
            val shown = state.project().sections.values.flatten()
            assertEquals(2, shown.size)
            assertEquals(clips.toSet(), shown.toSet())
        }
    }

    @Test
    fun sizeAndDurationSortAllClipsIncludingImports() {
        val state = GalleryUiState(videos = clips.take(1), imports = clips.takeLast(1))
        assertEquals(clips.reversed(), state.copy(mode = GalleryMode.DURATION).project().sections[Heading.Longest])
        assertEquals(clips, state.copy(mode = GalleryMode.SIZE).project().sections[Heading.Largest])
    }

    @Test
    fun scansOnlyNextFiftyFilteredClipsAndNeverRetriesMissingTags() {
        val records = (1..52).map { clips[0].copy(uri = "content://media/$it") } + clips[1]
        val state = GalleryUiState(videos = records, mode = GalleryMode.PLACES, searchQuery = "Trips")
        val first = state.project().nextBatch
        assertEquals(records.take(50), first)
        val next = state.copy(places = first.associate { it.uri to null }).project()
        assertEquals(first, next.sections[Heading.Place(null)])
        assertEquals(records.subList(50, 52), next.nextBatch)
        assertEquals(next.nextBatch, next.sections[Heading.Unchecked])
    }

    @Test
    fun nearbyTagsShareASection() {
        val area = PlaceCell.fromMetadata("+55.755+037.617/")
        val result = GalleryUiState(
            videos = clips, mode = GalleryMode.PLACES, places = clips.associate { it.uri to area }
        ).project()
        assertEquals(clips, result.sections[Heading.Place(area)])
        assertEquals(0, result.nextBatch.size)
    }

    @Test
    fun durationShowsHoursAndClampsNegativeTimes() {
        assertEquals("0:00", formatDuration(-1500))
        assertEquals("1:00", formatDuration(60_200))
        assertEquals("2:03:04", formatDuration(7_384_999))
    }
}
