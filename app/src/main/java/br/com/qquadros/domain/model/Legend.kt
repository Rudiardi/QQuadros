package br.com.qquadros.domain.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class Legend(
    val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val title: String,
    val symbol: String = "",
    val description: String = "",
    val iconName: String = "ic_legend",
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)
