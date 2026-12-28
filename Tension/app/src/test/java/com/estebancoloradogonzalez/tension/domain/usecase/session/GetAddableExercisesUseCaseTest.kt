package com.estebancoloradogonzalez.tension.domain.usecase.session

import com.estebancoloradogonzalez.tension.domain.model.AddableExercise
import com.estebancoloradogonzalez.tension.domain.model.CardioExercise
import com.estebancoloradogonzalez.tension.domain.repository.CardioRepository
import com.estebancoloradogonzalez.tension.domain.repository.SessionRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GetAddableExercisesUseCaseTest {

    private val repository: SessionRepository = mockk()
    private val cardioRepository: CardioRepository = mockk<CardioRepository>().also {
        every { it.observeAddableCardio(3L) } returns flowOf(emptyList())
    }
    private val useCase = GetAddableExercisesUseCase(repository, cardioRepository)

    private fun exercise(id: Long, name: String, inSession: Boolean) = AddableExercise(
        exerciseId = id,
        name = name,
        equipmentSummary = "Polea",
        muscleZonesSummary = "Dorsal Ancho",
        isAlreadyInSession = inSession,
    )

    @Test
    fun `los que ya estan en la sesion viajan marcados y no filtrados`() = runTest {
        every { repository.getAddableExercises(3L) } returns flowOf(
            listOf(
                exercise(1L, "Jalón al Pecho", inSession = true),
                exercise(2L, "Press Pallof", inSession = false),
            ),
        )

        val result = useCase(3L).first()

        assertEquals(2, result.size)
        assertTrue(result.first { it.exerciseId == 1L }.isAlreadyInSession)
        assertTrue(!result.first { it.exerciseId == 2L }.isAlreadyInSession)
    }

    @Test
    fun `un diccionario vacio entra y sale vacio`() = runTest {
        every { repository.getAddableExercises(3L) } returns flowOf(emptyList())

        assertTrue(useCase(3L).first().isEmpty())
    }

    /** HU-57, CA-57.06 (QA-06). */
    @Test
    fun `given a session without bicycle, when listing what can be added, then the bicycle goes last`() = runTest {
        // Given
        every { repository.getAddableExercises(3L) } returns flowOf(listOf(exercise(2L, "Press Pallof", false)))
        every { cardioRepository.observeAddableCardio(3L) } returns
            flowOf(listOf(CardioExercise(40L, "Bicicleta Estática", "Bicicleta Estática")))

        // When
        val result = useCase(3L).first()

        // Then
        assertEquals(listOf(2L to false, 40L to true), result.map { it.exerciseId to it.isCardio })
    }
}
