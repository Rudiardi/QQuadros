package br.com.qquadros.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Sobrescrita de linha de BOM por projeto. Permite ajustar quantidade/descrição
 * e adicionar notas sem alterar a cena. lineKey identifica a linha unicamente.
 */
@Entity(tableName = "bom_overrides")
data class BomOverrideEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val lineKey: String,
    val overrideQuantity: Double? = null,
    val overrideDescription: String? = null,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
