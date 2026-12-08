package br.com.qquadros.domain.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class Template(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val sceneJson: String = "",
    val iconName: String = "ic_template",
    val category: String = "Residencial",
    val isBuiltin: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
