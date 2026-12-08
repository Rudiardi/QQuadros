package br.com.qquadros.domain.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class ContactPoint(
    val id: String = UUID.randomUUID().toString(),
    val x: Float,
    val y: Float,
    val label: String = "",
    val type: String = "IN"
)

@Serializable
data class CustomDeviceTemplate(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val modules: Int = 1,
    val photoPath: String? = null,
    val contactPoints: List<ContactPoint> = emptyList(),
    val brand: String = "",
    val model: String = "",
    val ratedCurrent: Int = 16,
    val description: String = "",
    val category: DeviceCategory = DeviceCategory.CUSTOM,
    val color: String = "#F3F5F8",
    val createdAt: Long = System.currentTimeMillis()
)
