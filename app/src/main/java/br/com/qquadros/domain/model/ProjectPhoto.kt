package br.com.qquadros.domain.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class ProjectPhoto(
    val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val path: String,
    val caption: String = "",
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)
