package com.luxeron.auroracut.data.project

import com.luxeron.auroracut.data.local.ProjectDao
import com.luxeron.auroracut.data.local.ProjectEntity
import com.luxeron.auroracut.domain.project.ProjectRepository
import com.luxeron.auroracut.domain.project.VideoProject
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ProjectRepositoryImpl @Inject constructor(
    private val projectDao: ProjectDao
) : ProjectRepository {
    override fun observeProjects(): Flow<List<VideoProject>> =
        projectDao.observeProjects().map { entities ->
            entities.map { entity -> entity.toDomain() }
        }

    override suspend fun save(project: VideoProject) {
        projectDao.upsert(project.toEntity())
    }

    override suspend fun delete(projectId: String) {
        projectDao.delete(projectId)
    }

    private fun ProjectEntity.toDomain() = VideoProject(
        id = id,
        title = title,
        createdAtEpochMs = createdAtEpochMs,
        updatedAtEpochMs = updatedAtEpochMs,
        projectFilePath = projectFilePath
    )

    private fun VideoProject.toEntity() = ProjectEntity(
        id = id,
        title = title,
        createdAtEpochMs = createdAtEpochMs,
        updatedAtEpochMs = updatedAtEpochMs,
        projectFilePath = projectFilePath
    )
}
