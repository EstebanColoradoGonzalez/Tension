package com.estebancoloradogonzalez.tension.domain.usecase.cardio

import com.estebancoloradogonzalez.tension.domain.model.CardioPrescription
import com.estebancoloradogonzalez.tension.domain.model.CardioSettlement
import com.estebancoloradogonzalez.tension.domain.model.CardioType
import com.estebancoloradogonzalez.tension.domain.model.ClockReading
import com.estebancoloradogonzalez.tension.domain.model.SessionCardio
import com.estebancoloradogonzalez.tension.domain.repository.CardioRepository
import com.estebancoloradogonzalez.tension.domain.util.MonotonicClock
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** CA-55.11 (QA-23). */
class GetCardioAtRiskUseCaseTest {

    private val repository: CardioRepository = mockk<CardioRepository>().also {
        coEvery { it.settle() } returns CardioSettlement.NONE
    }
    private val useCase = GetCardioAtRiskUseCase(repository, MonotonicClock { ClockReading(600_000L, 1) })
    private val cardio = SessionCardio(
        sessionId = 7L,
        prescription = CardioPrescription(40L, "Bicicleta Estática", CardioType.ZONE_2, 900, false),
    )

    @Test
    fun `given recorded minutes, when asking what is lost, then they are the recorded ones`() = runTest {
        // Given
        coEvery { repository.getCardioOfActiveSession() } returns cardio.copy(performedSeconds = 600)

        // When
        val seconds = useCase()

        // Then
        assertEquals(600, seconds)
    }

    @Test
    fun `given the countdown running, when asking what is lost, then it is the elapsed time`() = runTest {
        // Given
        coEvery { repository.getCardioOfActiveSession() } returns
            cardio.copy(countdownStart = ClockReading(240_000L, 1))

        // When
        val seconds = useCase()

        // Then
        assertEquals(360, seconds)
    }

    @Test
    fun `given a bicycle not started or no session, when asking what is lost, then there is nothing`() = runTest {
        // Given
        coEvery { repository.getCardioOfActiveSession() } returnsMany listOf(cardio, null)

        // When
        val notStarted = useCase()
        val noSession = useCase()

        // Then
        assertNull(notStarted)
        assertNull(noSession)
    }
}
