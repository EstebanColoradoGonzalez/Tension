package com.estebancoloradogonzalez.tension.domain.usecase.plan

import com.estebancoloradogonzalez.tension.domain.model.WeekDay
import com.estebancoloradogonzalez.tension.domain.repository.WeekDayRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlinx.coroutines.test.runTest
import org.junit.Test

class UpdateRoutineWeekDaysUseCaseTest {

    private val repository: WeekDayRepository = mockk()
    private val useCase = UpdateRoutineWeekDaysUseCase(repository)

    @Test
    fun `invoke assigns the selected days to the routine`() = runTest {
        val days = setOf(WeekDay.MONDAY, WeekDay.THURSDAY)
        coEvery { repository.setRoutineWeekDays(4L, days) } just runs

        useCase(4L, days)

        coVerify { repository.setRoutineWeekDays(4L, days) }
    }

    @Test
    fun `invoke with an empty selection leaves the routine without days`() = runTest {
        coEvery { repository.setRoutineWeekDays(4L, emptySet()) } just runs

        useCase(4L, emptySet())

        coVerify { repository.setRoutineWeekDays(4L, emptySet()) }
    }

    @Test
    fun `given two routines that swap days, when the days are reassigned, then both reassignments are saved`() =
        runTest {
            // Given — CA-51.06, QA-09: Lower → jueves, Push Tríceps → miércoles; no deload can block it
            val lowerDays = setOf(WeekDay.THURSDAY)
            val pushDays = setOf(WeekDay.WEDNESDAY)
            coEvery { repository.setRoutineWeekDays(any(), any()) } just runs

            // When
            useCase(3L, lowerDays)
            useCase(4L, pushDays)

            // Then
            coVerify { repository.setRoutineWeekDays(3L, lowerDays) }
            coVerify { repository.setRoutineWeekDays(4L, pushDays) }
        }
}
