package com.luxeron.auroracut.domain.project

data class VideoProject(
    val id: String,
    val title: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val projectFilePath: String
)
