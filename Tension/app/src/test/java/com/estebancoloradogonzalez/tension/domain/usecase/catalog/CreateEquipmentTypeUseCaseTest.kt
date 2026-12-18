package com.estebancoloradogonzalez.tension.domain.usecase.catalog

import com.estebancoloradogonzalez.tension.domain.model.EquipmentType
import com.estebancoloradogonzalez.tension.domain.repository.ExerciseRepository
import com.estebancoloradogonzalez.tension.domain.util.EquipmentNameError
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** HU-52 — creating equipment from the exercise form (CA-52.05 to CA-52.08). */
class CreateEquipmentTypeUseCaseTest {

    private val repository: ExerciseRepository = mockk()
    private val useCase = CreateEquipmentTypeUseCase(repository)

    private val existing = listOf(
        EquipmentType(id = 7L, name = "Máquina Contractor"),
        EquipmentType(id = 21L, name = "Polea"),
        EquipmentType(id = 24L, name = "Mancuerna"),
    )

    private fun givenExisting(types: List<EquipmentType> = existing) {
        every { repository.getAllEquipmentTypes() } returns flowOf(types)
    }

    @Test
    fun `given a valid new name, when creating, then it is stored and returned with its id`() = runTest {
        // Given — QA-06: «Máquina Glúteo Patada»
        givenExisting()
        coEvery { repository.createEquipmentType("Máquina Glúteo Patada") } returns Result.success(34L)

        // When
        val result = useCase("Máquina Glúteo Patada")

        // Then
        assertEquals(EquipmentType(id = 34L, name = "Máquina Glúteo Patada"), result.getOrNull())
        coVerify(exactly = 1) { repository.createEquipmentType("Máquina Glúteo Patada") }
    }

    @Test
    fun `given a name with extra spaces, when creating, then the normalized name is stored`() = runTest {
        // Given — QA-16
        givenExisting()
        coEvery { repository.createEquipmentType(any()) } returns Result.success(35L)

        // When
        val result = useCase("  Máquina   Glúteo    Patada ")

        // Then
        assertEquals("Máquina Glúteo Patada", result.getOrNull()?.name)
        coVerify(exactly = 1) { repository.createEquipmentType("Máquina Glúteo Patada") }
    }

    @Test
    fun `given an invalid name, when creating, then it fails with the reason and writes nothing`() = runTest {
        // Given — QA-10, QA-12, QA-13
        givenExisting()
        val cases = mapOf(
            "   " to EquipmentNameError.Blank,
            "Máquina de Patada de Glúteo de Pie con Poleas Bajas" to EquipmentNameError.TooLong,
            "maquina  contractor" to EquipmentNameError.Duplicate,
        )

        cases.forEach { (typed, expected) ->
            // When
            val result = useCase(typed)

            // Then
            val error = result.exceptionOrNull()
            assertTrue("«$typed»", error is InvalidEquipmentNameException)
            assertEquals("«$typed»", expected, (error as InvalidEquipmentNameException).error)
        }
        coVerify(exactly = 0) { repository.createEquipmentType(any()) }
    }

    @Test
    fun `given an equipment the trainee already created, when creating it again, then it is a duplicate`() = runTest {
        // Given — CA-52.07: the rule applies to created equipment too
        givenExisting(existing + EquipmentType(id = 34L, name = "Máquina Glúteo Patada"))

        // When
        val result = useCase("MAQUINA GLUTEO PATADA")

        // Then
        assertEquals(
            EquipmentNameError.Duplicate,
            (result.exceptionOrNull() as InvalidEquipmentNameException).error,
        )
        coVerify(exactly = 0) { repository.createEquipmentType(any()) }
    }

    @Test
    fun `given a storage failure, when creating, then the failure is returned as is`() = runTest {
        // Given
        givenExisting()
        val failure = IllegalStateException("disk full")
        coEvery { repository.createEquipmentType(any()) } returns Result.failure(failure)

        // When
        val result = useCase("Banco Romano")

        // Then
        assertEquals(failure, result.exceptionOrNull())
    }
}
