package com.estebancoloradogonzalez.tension.domain.usecase.cardio

import com.estebancoloradogonzalez.tension.domain.model.CardioPrescription
import com.estebancoloradogonzalez.tension.domain.model.CardioProgress
import com.estebancoloradogonzalez.tension.domain.model.CardioSettlement
import com.estebancoloradogonzalez.tension.domain.model.CardioType
import com.estebancoloradogonzalez.tension.domain.model.ClockReading
import com.estebancoloradogonzalez.tension.domain.model.SessionCardio
import com.estebancoloradogonzalez.tension.domain.repository.CardioRepository
import com.estebancoloradogonzalez.tension.domain.util.MonotonicClock
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** CA-55.04, CA-55.14 (QA-05, QA-18). The clock of the test is the virtual time. */
@OptIn(ExperimentalCoroutinesApi::class)
class GetCardioProgressUseCaseTest {

    private val repository: CardioRepository = mockk()
    private val prescription = CardioPrescription(40L, "Bicicleta Estática", CardioType.ZONE_2, 900, false)
    private val running = SessionCardio(7L, prescription, countdownStart = ClockReading(0L, 1))

    private fun TestScope.useCase() = GetCardioProgressUseCase(
        repository,
        MonotonicClock { ClockReading(testScheduler.currentTime, 1) },
    )

    private fun TestScope.collect(cardio: MutableStateFlow<SessionCardio?>): List<CardioProgress?> {
        every { repository.observeSessionCardio(7L) } returns cardio
        val emissions = mutableListOf<CardioProgress?>()
        backgroundScope.launch { useCase()(7L).toList(emissions) }
        return emissions
    }

    @Test
    fun `given a running countdown, when seconds go by, then the time left goes down one by one`() = runTest {
        // Given
        val emissions = collect(MutableStateFlow(running))

        // When
        advanceTimeBy(3_001L)

        // Then
        assertEquals(listOf(900, 899, 898, 897), emissions.map { it?.remainingSeconds })
    }

    @Test
    fun `given nobody ends the countdown, when it reaches zero, then it is settled after the grace`() = runTest {
        // Given
        coEvery { repository.settle() } returns CardioSettlement.FINISHED
        val emissions = collect(MutableStateFlow(running))

        // When
        advanceTimeBy(901_000L)
        runCurrent()

        // Then
        assertEquals(0, emissions.last()?.remainingSeconds)
        coVerify(exactly = 0) { repository.settle() }

        // When
        advanceTimeBy(1_001L)

        // Then
        coVerify(exactly = 1) { repository.settle() }
    }

    @Test
    fun `given a countdown that stops, when it is saved, then it no longer ticks`() = runTest {
        // Given
        val cardio = MutableStateFlow<SessionCardio?>(running)
        val emissions = collect(cardio)
        advanceTimeBy(2_001L)

        // When
        cardio.value = running.copy(countdownStart = null, performedSeconds = 600)
        runCurrent()
        val count = emissions.size
        advanceTimeBy(10_000L)

        // Then
        assertEquals(count, emissions.size)
        assertEquals(600, emissions.last()?.cardio?.performedSeconds)
    }

    @Test
    fun `given a session without bicycle, when observing it, then there is no progress`() = runTest {
        // When
        val emissions = collect(MutableStateFlow(null))
        runCurrent()

        // Then
        assertNull(emissions.single())
    }
}
