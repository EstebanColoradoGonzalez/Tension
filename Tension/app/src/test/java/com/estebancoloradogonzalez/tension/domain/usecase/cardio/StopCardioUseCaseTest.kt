package com.estebancoloradogonzalez.tension.domain.usecase.cardio

import com.estebancoloradogonzalez.tension.domain.repository.CardioRepository
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** CA-55.06, CA-55.13 (QA-08, QA-11). */
class StopCardioUseCaseTest {

    private val repository: CardioRepository = mockk(relaxUnitFun = true)
    private val useCase = StopCardioUseCase(repository)

    @Test
    fun `given one minute or more, when stopping, then the time is saved`() = runTest {
        // When
        useCase(7L, 60)

        // Then
        coVerify(exactly = 1) { repository.saveElapsed(7L, 60) }
        coVerify(exactly = 0) { repository.discardCountdown(any()) }
    }

    @Test
    fun `given 59 seconds, when stopping, then nothing is saved and it can start again`() = runTest {
        // When
        useCase(7L, 59)

        // Then
        coVerify(exactly = 1) { repository.discardCountdown(7L) }
        coVerify(exactly = 0) { repository.saveElapsed(any(), any()) }
    }
}
