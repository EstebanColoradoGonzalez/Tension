package com.estebancoloradogonzalez.tension.domain.usecase.cardio

import com.estebancoloradogonzalez.tension.domain.model.CardioDone
import com.estebancoloradogonzalez.tension.domain.model.CardioStage
import com.estebancoloradogonzalez.tension.domain.model.CardioWeekMinutes
import com.estebancoloradogonzalez.tension.domain.model.CardioWeekPlan
import com.estebancoloradogonzalez.tension.domain.model.CardioWeekRoutine
import com.estebancoloradogonzalez.tension.domain.repository.CardioRepository
import com.estebancoloradogonzalez.tension.domain.util.CurrentDateProvider
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

/** CA-58.01, CA-58.04, CA-58.09 (QA-01, QA-05, QA-10): what the section shows. */
class GetCardioMetricsUseCaseTest {

    private val cardioRepository: CardioRepository = mockk()
    private val currentDateProvider: CurrentDateProvider = mockk()
    private val useCase = GetCardioMetricsUseCase(cardioRepository, currentDateProvider)

    @Before
    fun setUp() {
        every { currentDateProvider.dateFlow() } returns flowOf(MONDAY)
        coEvery { cardioRepository.fixWeek() } just runs
        every { cardioRepository.observeWeekPlans() } returns flowOf(
            listOf(CardioWeekPlan(MONDAY, listOf(CardioWeekRoutine(1L, 1, 1_200)))),
        )
        every { cardioRepository.observeDone() } returns flowOf(listOf(CardioDone(MONDAY, 1L, 1_200, false)))
        every { cardioRepository.observeCompletedCount() } returns flowOf(7)
    }

    @Test
    fun `given seven completed, when reading the section, then it has the week, the count and the stage`() = runTest {
        // Given / When
        val metrics = useCase().first()

        // Then
        assertEquals(CardioWeekMinutes(MONDAY, 20, 20), metrics.currentWeek)
        assertEquals(7, metrics.completedCount)
        assertEquals(CardioStage.FULL_PACE, metrics.stage)
        coVerify(exactly = 1) { cardioRepository.fixWeek() }
    }

    @Test
    fun `given five and six completed, when reading the stage, then it is the one of the increase`() = runTest {
        // Given
        val counts = listOf(5, 6)

        // When
        val stages = counts.map { count ->
            every { cardioRepository.observeCompletedCount() } returns flowOf(count)
            useCase().first().stage
        }

        // Then
        assertEquals(listOf(CardioStage.ADAPTATION, CardioStage.FULL_PACE), stages)
    }

    @Test
    fun `given nothing recorded, when reading the section, then there is no current week`() = runTest {
        // Given
        every { cardioRepository.observeDone() } returns flowOf(emptyList())

        // When
        val metrics = useCase().first()

        // Then
        assertNull(metrics.currentWeek)
    }

    @Test
    fun `given the section open, when Monday arrives, then the new week is fixed and becomes the current`() = runTest {
        // Given
        every { currentDateProvider.dateFlow() } returns flowOf(MONDAY.plusDays(6), MONDAY.plusDays(7))

        // When
        val last = useCase().toList().last()

        // Then
        assertEquals(MONDAY.plusDays(7), last.currentWeek?.weekStart)
        assertEquals(0, last.currentWeek?.performedMinutes)
    }

    private companion object {
        val MONDAY: LocalDate = LocalDate.of(2026, 12, 28)
    }
}
