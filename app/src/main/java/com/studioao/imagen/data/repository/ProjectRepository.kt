package com.studioao.imagen.data.repository

import com.studioao.imagen.data.local.CanvasLayerEntity
import com.studioao.imagen.data.local.ProjectDao
import com.studioao.imagen.data.local.ProjectEntity
import com.studioao.imagen.domain.model.CanvasLayer
import com.studioao.imagen.domain.model.CanvasProject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ProjectRepository(private val projectDao: ProjectDao) {

    fun getAllProjects(): Flow<List<CanvasProject>> {
        return projectDao.getAllProjects().map { entities ->
            entities.map {
                CanvasProject(
                    id = it.id,
                    name = it.name,
                    thumbnailPath = it.thumbnailPath,
                    width = it.width,
                    height = it.height,
                    createdAt = it.createdAt,
                    updatedAt = it.updatedAt
                )
            }
        }
    }

    suspend fun saveProject(project: CanvasProject, layers: List<CanvasLayer>) {
        val projectEntity = ProjectEntity(
            id = project.id,
            name = project.name,
            thumbnailPath = project.thumbnailPath,
            width = project.width,
            height = project.height,
            createdAt = project.createdAt,
            updatedAt = System.currentTimeMillis()
        )
        projectDao.insertProject(projectEntity)

        val layerEntities = layers.mapIndexed { index, layer ->
            CanvasLayerEntity(
                id = layer.id,
                projectId = project.id,
                name = layer.name,
                zIndex = index,
                x = layer.x,
                y = layer.y,
                scale = layer.scale,
                rotation = layer.rotation,
                opacity = layer.opacity,
                isVisible = layer.isVisible,
                isLocked = layer.isLocked,
                imagePath = layer.imagePath
            )
        }
        projectDao.deleteLayersForProject(project.id)
        projectDao.insertLayers(layerEntities)
    }

    fun getLayersForProject(projectId: String): Flow<List<CanvasLayer>> {
        return projectDao.getLayersForProject(projectId).map { entities ->
            entities.map {
                CanvasLayer(
                    id = it.id,
                    name = it.name,
                    x = it.x,
                    y = it.y,
                    scale = it.scale,
                    rotation = it.rotation,
                    opacity = it.opacity,
                    isVisible = it.isVisible,
                    isLocked = it.isLocked,
                    imagePath = it.imagePath
                )
            }
        }
    }

    suspend fun deleteProject(projectId: String) {
        val proj = projectDao.getProjectById(projectId)
        if (proj != null) {
            projectDao.deleteLayersForProject(projectId)
            projectDao.deleteProject(proj)
        }
    }
}
