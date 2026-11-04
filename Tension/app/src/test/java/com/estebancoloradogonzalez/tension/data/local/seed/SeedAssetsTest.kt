package com.estebancoloradogonzalez.tension.data.local.seed

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifica la correspondencia 1:1 entre el `media_resource` de cada ejercicio del catálogo
 * y su archivo PNG en `assets/exercises/`, que es la ruta que compone `ExerciseDetailScreen`.
 */
class SeedAssetsTest {

    private val exercisesDir = File("src/main/assets/exercises")

    @Test
    fun `assets directory exists`() {
        assertTrue("No se encontró ${exercisesDir.absolutePath}", exercisesDir.isDirectory)
    }

    @Test
    fun `every media resource has its png file`() {
        ExerciseCatalog.ALL.forEach { exercise ->
            val file = File(exercisesDir, "${exercise.mediaResource}.png")
            assertTrue("Falta el recurso visual de ${exercise.name}: ${file.name}", file.isFile)
        }
    }

    @Test
    fun `given the assets folder, when counting png files, then there are exactly 39`() {
        val pngFiles = exercisesDir.listFiles { file -> file.extension == "png" }.orEmpty()
        assertEquals(39, pngFiles.size)
    }

    /** CA-50.06: referenced by name, without path or extension, and a real PNG file. */
    @Test
    fun `given sentadilla squat, when resolving its media resource, then it points to a real png`() {
        // Given
        val exercise = ExerciseCatalog.ALL.single { it.name == "Sentadilla Squat" }

        // When
        val file = File(exercisesDir, "${exercise.mediaResource}.png")
        val signature = file.inputStream().use { it.readNBytes(PNG_SIGNATURE.size) }

        // Then
        assertEquals("sentadilla_squat", exercise.mediaResource)
        assertTrue("Falta ${file.name}", file.isFile)
        assertTrue("${file.name} no es un PNG real", signature.contentEquals(PNG_SIGNATURE))
    }

    @Test
    fun `no orphan png without a catalog exercise`() {
        val expected = ExerciseCatalog.ALL.map { "${it.mediaResource}.png" }.toSet()
        val actual = exercisesDir.listFiles { file -> file.extension == "png" }.orEmpty().map { it.name }.toSet()
        assertEquals(emptySet<String>(), actual - expected)
    }

    private companion object {
        val PNG_SIGNATURE = byteArrayOf(
            0x89.toByte(),
            0x50,
            0x4E,
            0x47,
            0x0D,
            0x0A,
            0x1A,
            0x0A,
        )
    }
}
