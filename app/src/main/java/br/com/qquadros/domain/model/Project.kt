package br.com.qquadros.domain.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class Project(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val sceneJson: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val photoPath: String? = null,
    val note: String = "",
    val location: String = "",
    val client: String = "",
    val voltageSystem: VoltageSystem = VoltageSystem.MONOPHASE,
    val lockState: ProjectLockState = ProjectLockState.UNLOCKED,
    val templateId: String? = null,
    val pinned: Boolean = false
) {
    val isLocked: Boolean get() = lockState == ProjectLockState.LOCKED
}
