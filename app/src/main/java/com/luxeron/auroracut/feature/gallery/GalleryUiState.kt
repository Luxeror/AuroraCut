package com.luxeron.auroracut.feature.gallery

import com.luxeron.auroracut.domain.media.PlaceCell
import com.luxeron.auroracut.domain.media.VideoAsset
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class GalleryAccess { NONE, SELECTED, FULL }
enum class GalleryMode { DATE, FOLDER, DURATION, SIZE, PLACES }

sealed interface Heading {
    data object Imports : Heading
    data class Day(val date: LocalDate?) : Heading
    data class Folder(val path: String) : Heading
    data object Longest : Heading
    data object Largest : Heading
    data class Place(val area: PlaceCell?) : Heading
    data object Unchecked : Heading
}

// Feed snapshots use identity equality so publishing new results never walks every clip on Main.
class GalleryFeed(
    val sections: Map<Heading, List<VideoAsset>> = emptyMap(),
    val nextBatch: List<VideoAsset> = emptyList()
)

data class GalleryUiState(
    val videos: List<VideoAsset> = emptyList(),
    val imports: List<VideoAsset> = emptyList(),
    val access: GalleryAccess = GalleryAccess.NONE,
    val isLoading: Boolean = false,
    val failed: Boolean = false,
    val searchQuery: String = "",
    val mode: GalleryMode = GalleryMode.DATE,
    val places: Map<String, PlaceCell?> = emptyMap(),
    val isLocating: Boolean = false,
    val feed: GalleryFeed = GalleryFeed()
) {
    val filteredVideos: List<VideoAsset>
        get() = videos.matching(searchQuery)

    /** Called on Dispatchers.Default. Use actual dates (including year), not translated labels, as keys. */
    fun project(zone: ZoneId = ZoneId.systemDefault()): GalleryFeed {
        val sections = linkedMapOf<Heading, List<VideoAsset>>()
        val seen = HashSet<String>()
        val picked = if (imports.isEmpty()) {
            emptyList()
        } else {
            // A shared URI may refer to a local clip. Prefer its full metadata while access lasts.
            val importedUris = imports.mapTo(HashSet()) { it.uri }
            val local = videos.asSequence().filter { it.uri in importedUris }.associateBy { it.uri }
            imports.map { local[it.uri] ?: it }.matching(searchQuery).filter { seen.add(it.uri) }
        }
        val library = filteredVideos.filter { seen.add(it.uri) }
        if (picked.isNotEmpty()) sections[Heading.Imports] = picked
        when (mode) {
            GalleryMode.DATE -> sections.putAll(
                library.groupBy {
                    val date = it.dateAddedMs.takeIf { millis -> millis > 0 }?.let { millis ->
                        Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
                    }
                    Heading.Day(date)
                }
            )
            GalleryMode.FOLDER -> sections.putAll(
                library.groupBy { Heading.Folder(it.relativePath.orEmpty().trim('/')) }
                    .toSortedMap(compareBy { it.path })
            )
            GalleryMode.DURATION, GalleryMode.SIZE -> {
                sections.clear()
                val all = picked + library
                if (all.isNotEmpty()) {
                    if (mode == GalleryMode.DURATION) {
                        sections[Heading.Longest] = all.sortedByDescending { it.durationMs }
                    } else {
                        sections[Heading.Largest] = all.sortedByDescending { it.sizeBytes }
                    }
                }
            }
            GalleryMode.PLACES -> {
                val (checked, pending) = library.partition { it.uri in places }
                sections.putAll(checked.groupBy { Heading.Place(places[it.uri]) })
                if (pending.isNotEmpty()) sections[Heading.Unchecked] = pending
                return GalleryFeed(sections, pending.take(50))
            }
        }
        return GalleryFeed(sections)
    }
}

private fun List<VideoAsset>.matching(query: String): List<VideoAsset> {
    val term = query.trim()
    return if (term.isEmpty()) this else filter {
        it.displayName.contains(term, ignoreCase = true) ||
            it.relativePath.orEmpty().contains(term, ignoreCase = true)
    }
}
