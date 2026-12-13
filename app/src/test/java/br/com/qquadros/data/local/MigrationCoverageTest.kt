package br.com.qquadros.data.local

import androidx.room.Database
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MigrationCoverageTest {

    @Test fun database_version_is_2() {
        val db = QQuadrosDatabase::class.java.getAnnotation(Database::class.java)
        assertNotNull(db)
        assertEquals(2, db!!.version)
    }

    @Test fun migration_1_2_covers_expected_versions() {
        assertEquals(1, QQuadrosDatabase.MIGRATION_1_2.startVersion)
        assertEquals(2, QQuadrosDatabase.MIGRATION_1_2.endVersion)
    }

    @Test fun summary_entity_registered_in_database() {
        val db = QQuadrosDatabase::class.java.getAnnotation(Database::class.java)!!
        assertTrue(
            "ProjectSummaryEntity deve estar registrado; entidades=${db.entities.map { it.simpleName }}",
            db.entities.any { it == ProjectSummaryEntity::class }
        )
    }

    @Test fun schema_export_enabled() {
        val db = QQuadrosDatabase::class.java.getAnnotation(Database::class.java)!!
        assertTrue("exportSchema deve estar true para auditoria de migrações", db.exportSchema)
    }
}
