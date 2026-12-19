package com.luxeron.auroracut.domain.project

import kotlinx.coroutines.flow.Flow

interface ProjectRepository {
    fun observeProjects(): Flow<List<VideoProject>>
    suspend fun save(project: VideoProject)
    suspend fun delete(projectId: String)
}
