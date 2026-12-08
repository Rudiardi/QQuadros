package br.com.qquadros.domain.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class Specification(
    val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val name: String,
    val code: String = "",
    val brand: String = "",
    val model: String = "",
    val quantity: Int = 1,
    val unit: String = "un",
    val iconName: String = "ic_breaker",
    val reference: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val category: DeviceCategory = DeviceCategory.ALL
)
