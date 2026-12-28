package com.estebancoloradogonzalez.tension.domain.usecase.session

import com.estebancoloradogonzalez.tension.domain.model.CardioSettlement
import com.estebancoloradogonzalez.tension.domain.model.SessionCardio
import com.estebancoloradogonzalez.tension.domain.repository.CardioRepository
import com.estebancoloradogonzalez.tension.domain.repository.SessionRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ResolveStaleSessionUseCaseTest {

    private val repository: SessionRepository = mockk()
    private val cardioRepository: CardioRepository = mockk<CardioRepository>().also {
        coEvery { it.settle() } returns CardioSettlement.NONE
    }
    private val useCase = ResolveStaleSessionUseCase(repository, cardioRepository)

    @Test
    fun `invoke does nothing when no session was left open`() = runTest {
        coEvery { repository.getStaleActiveSessionId() } returns null

        useCase()

        coVerify(exactly = 0) { repository.closeSession(any()) }
        coVerify(exactly = 0) { repository.discardSession(any()) }
    }

    // Con series registradas hubo entrenamiento: se cierra como lo habría hecho el ejecutante.

    @Test
    fun `invoke closes a session left open with sets`() = runTest {
        coEvery { repository.getStaleActiveSessionId() } returns 7L
        coEvery { repository.hasSetsInActiveSession() } returns true
        coEvery { repository.closeSession(7L) } just runs

        useCase()

        coVerify { repository.closeSession(7L) }
        coVerify(exactly = 0) { repository.discardSession(any()) }
    }

    // Sin ninguna serie no hubo entrenamiento: la sesión no debe llegar al historial.

    @Test
    fun `invoke discards a session left open without sets`() = runTest {
        coEvery { repository.getStaleActiveSessionId() } returns 7L
        coEvery { repository.hasSetsInActiveSession() } returns false
        coEvery { repository.discardSession(7L) } just runs

        useCase()

        coVerify { repository.discardSession(7L) }
        coVerify(exactly = 0) { repository.closeSession(any()) }
    }

    @Test
    fun `invoke only resolves the session it found`() = runTest {
        coEvery { repository.getStaleActiveSessionId() } returns 42L
        coEvery { repository.hasSetsInActiveSession() } returns true
        coEvery { repository.closeSession(42L) } just runs

        useCase()

        coVerify(exactly = 1) { repository.closeSession(42L) }
    }

    // HU-55 — Midnight with the executant still pedalling

    @Test
    fun `given the countdown running, when the day changes, then it waits for it to end before closing`() = runTest {
        // Given
        val running = MutableStateFlow<SessionCardio?>(mockk())
        coEvery { repository.getStaleActiveSessionId() } returns 7L
        coEvery { repository.hasSetsInActiveSession() } returns true
        coEvery { repository.closeSession(7L) } just runs
        coEvery { cardioRepository.settle() } returns CardioSettlement.RUNNING
        every { cardioRepository.observeRunningCardio() } returns running

        // When
        launch { useCase() }
        advanceUntilIdle()

        // Then
        coVerify(exactly = 0) { repository.closeSession(any()) }

        // When
        running.value = null
        advanceUntilIdle()

        // Then
        coVerify(exactly = 1) { repository.closeSession(7L) }
    }

    @Test
    fun `given a session closed by hand while waiting, when the countdown ends, then nothing is resolved`() = runTest {
        // Given
        coEvery { repository.getStaleActiveSessionId() } returnsMany listOf(7L, null)
        coEvery { cardioRepository.settle() } returns CardioSettlement.RUNNING
        every { cardioRepository.observeRunningCardio() } returns MutableStateFlow(null)

        // When
        useCase()

        // Then
        coVerify(exactly = 0) { repository.closeSession(any()) }
        coVerify(exactly = 0) { repository.discardSession(any()) }
    }
}
