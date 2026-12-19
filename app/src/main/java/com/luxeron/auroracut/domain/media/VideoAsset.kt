package com.luxeron.auroracut.domain.media

data class VideoAsset(
    val id: String,
    val uri: String,
    val displayName: String,
    val durationMs: Long,
    val dateAddedMs: Long,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val relativePath: String?,
    val dateModifiedMs: Long = 0
)
