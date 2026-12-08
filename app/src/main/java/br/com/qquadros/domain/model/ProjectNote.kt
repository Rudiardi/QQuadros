package br.com.qquadros.domain.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class ProjectNote(
    val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val text: String,
    val color: String = "#FFF9C4",
    val createdAt: Long = System.currentTimeMillis()
)
