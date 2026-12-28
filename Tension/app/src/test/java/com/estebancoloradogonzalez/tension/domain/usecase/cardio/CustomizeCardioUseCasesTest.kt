package com.estebancoloradogonzalez.tension.domain.usecase.cardio

import com.estebancoloradogonzalez.tension.domain.model.Exercise
import com.estebancoloradogonzalez.tension.domain.model.MovementCategory
import com.estebancoloradogonzalez.tension.domain.model.ProgressionDifficulty
import com.estebancoloradogonzalez.tension.domain.repository.CardioRepository
import com.estebancoloradogonzalez.tension.domain.repository.ExerciseRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** What the executant decides about the bicycle (HU-57). */
class CustomizeCardioUseCasesTest {

    private val cardioRepository: CardioRepository = mockk()
    private val exerciseRepository: ExerciseRepository = mockk()

    @Before
    fun setUp() {
        coEvery { cardioRepository.setCustomTime(any(), any()) } just runs
        coEvery { cardioRepository.assignToRoutine(any(), any()) } just runs
        coEvery { cardioRepository.addToSession(any(), any()) } just runs
        every { exerciseRepository.getExerciseById(BICYCLE) } returns flowOf(exercise(MovementCategory.CARDIO))
        every { exerciseRepository.getExerciseById(PRESS) } returns flowOf(exercise(MovementCategory.PUSH))
    }

    /** CA-57.01 (QA-01). */
    @Test
    fun `given one hour, when setting it, then it is stored in seconds`() = runTest {
        // Given
        val useCase = SetCustomCardioTimeUseCase(cardioRepository)

        // When
        useCase(ROUTINE, 60)

        // Then
        coVerify(exactly = 1) { cardioRepository.setCustomTime(ROUTINE, 3_600) }
    }

    /** CA-57.01 (QA-01). */
    @Test
    fun `given values out of the selector, when setting them, then they are rejected`() = runTest {
        // Given
        val useCase = SetCustomCardioTimeUseCase(cardioRepository)

        // When
        val results = listOf(0, 27, 65).map { runCatching { useCase(ROUTINE, it) } }

        // Then
        assertTrue(results.all { it.exceptionOrNull() is IllegalArgumentException })
        coVerify(exactly = 0) { cardioRepository.setCustomTime(any(), any()) }
    }

    /** CA-57.05, CA-57.06 (QA-05, QA-06). */
    @Test
    fun `given the bicycle, when placing it, then it reaches the routine and the session`() = runTest {
        // When
        AssignCardioToRoutineUseCase(cardioRepository, exerciseRepository)(ROUTINE, BICYCLE)
        AddCardioToSessionUseCase(cardioRepository, exerciseRepository)(SESSION, BICYCLE)

        // Then
        coVerify(exactly = 1) { cardioRepository.assignToRoutine(ROUTINE, BICYCLE) }
        coVerify(exactly = 1) { cardioRepository.addToSession(SESSION, BICYCLE) }
    }

    /** CA-57.12 (QA-14). */
    @Test
    fun `given a weight exercise, when placing it as the bicycle, then it is rejected`() = runTest {
        // Given
        val assign = AssignCardioToRoutineUseCase(cardioRepository, exerciseRepository)
        val add = AddCardioToSessionUseCase(cardioRepository, exerciseRepository)

        // When
        val results = listOf(
            runCatching { assign(ROUTINE, PRESS) },
            runCatching { add(SESSION, PRESS) },
        )

        // Then
        assertTrue(results.all { it.exceptionOrNull() is IllegalArgumentException })
    }

    private fun exercise(category: MovementCategory) = Exercise(
        id = 1L,
        name = "",
        equipmentOptions = emptyList(),
        primaryMuscleZones = emptyList(),
        secondaryMuscleZones = emptyList(),
        muscleGroup = null,
        isBodyweight = false,
        isIsometric = false,
        isToTechnicalFailure = false,
        isCustom = false,
        mediaResource = null,
        progressionDifficulty = ProgressionDifficulty.entries.first(),
        movementCategory = category,
    )

    private companion object {
        const val ROUTINE = 1L
        const val SESSION = 7L
        const val BICYCLE = 40L
        const val PRESS = 19L
    }
}
