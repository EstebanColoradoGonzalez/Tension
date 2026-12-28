package com.estebancoloradogonzalez.tension.ui.cardio

import androidx.lifecycle.SavedStateHandle
import com.estebancoloradogonzalez.tension.domain.model.CardioPrescription
import com.estebancoloradogonzalez.tension.domain.model.CardioProgress
import com.estebancoloradogonzalez.tension.domain.model.CardioType
import com.estebancoloradogonzalez.tension.domain.model.ClockReading
import com.estebancoloradogonzalez.tension.domain.model.SessionCardio
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.ConsumeNotificationsOffNoticeUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.GetCardioProgressUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.StartCardioUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.StopCardioUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CardioCountdownViewModelTest {

    private val getCardioProgressUseCase: GetCardioProgressUseCase = mockk()
    private val startCardioUseCase: StartCardioUseCase = mockk()
    private val stopCardioUseCase: StopCardioUseCase = mockk()
    private val consumeNoticeUseCase: ConsumeNotificationsOffNoticeUseCase = mockk()
    private val launcher: CardioCountdownLauncher = mockk()

    private val sessionId = 7L
    private val progress = MutableStateFlow<CardioProgress?>(progressAt(0, isRunning = false))

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        every { getCardioProgressUseCase(sessionId) } returns progress
        coEvery { startCardioUseCase(sessionId) } just runs
        coEvery { stopCardioUseCase(any(), any()) } just runs
        every { launcher.launch() } just runs
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun progressAt(
        elapsedSeconds: Int,
        isRunning: Boolean = true,
        performedSeconds: Int? = null,
    ) =
        CardioProgress(
            cardio = SessionCardio(
                sessionId = sessionId,
                prescription = CardioPrescription(40L, "Bicicleta Estática", CardioType.ZONE_2, 900, false),
                performedSeconds = performedSeconds,
                countdownStart = if (isRunning) ClockReading(0L, 1) else null,
            ),
            elapsedSeconds = elapsedSeconds,
        )

    private fun TestScope.viewModel() = CardioCountdownViewModel(
        getCardioProgressUseCase,
        startCardioUseCase,
        stopCardioUseCase,
        consumeNoticeUseCase,
        launcher,
        SavedStateHandle(mapOf("sessionId" to sessionId)),
    ).also { advanceUntilIdle() }

    // ----- CA-55.04, CA-55.15 (QA-05, QA-20) -----

    @Test
    fun `given the notifications allowed, when starting, then the countdown and its service start`() = runTest {
        // Given
        val viewModel = viewModel()

        // When
        viewModel.onStart(areNotificationsEnabled = true)
        advanceUntilIdle()

        // Then
        coVerify(exactly = 1) { startCardioUseCase(sessionId) }
        verify(exactly = 1) { launcher.launch() }
        assertFalse(viewModel.uiState.value.showNotificationsOffNotice)
        coVerify(exactly = 0) { consumeNoticeUseCase() }
    }

    @Test
    fun `given the notifications denied, when starting twice, then it starts both and tells it once`() = runTest {
        // Given
        coEvery { consumeNoticeUseCase() } returnsMany listOf(true, false)
        val viewModel = viewModel()

        // When
        viewModel.onStart(areNotificationsEnabled = false)
        advanceUntilIdle()

        // Then
        assertTrue(viewModel.uiState.value.showNotificationsOffNotice)

        // When
        viewModel.onNotificationsOffNoticeDismissed()
        viewModel.onStart(areNotificationsEnabled = false)
        advanceUntilIdle()

        // Then
        assertFalse(viewModel.uiState.value.showNotificationsOffNotice)
        verify(exactly = 2) { launcher.launch() }
    }

    @Test
    fun `given a session no longer in progress, when starting, then it says so and no service starts`() = runTest {
        // Given
        coEvery { startCardioUseCase(sessionId) } throws IllegalStateException("closed")
        val viewModel = viewModel()
        val events = eventsOf(viewModel)

        // When
        viewModel.onStart(areNotificationsEnabled = true)
        advanceUntilIdle()

        // Then
        assertEquals(listOf(CardioCountdownEvent.StartFailed), events)
        verify(exactly = 0) { launcher.launch() }
    }

    @Test
    fun `given the storage fails, when saving, then it says so instead of crashing`() = runTest {
        // Given
        coEvery { stopCardioUseCase(sessionId, 600) } throws IllegalArgumentException("disk")
        progress.value = progressAt(600)
        val viewModel = viewModel()
        val events = eventsOf(viewModel)
        viewModel.onStopRequested()

        // When
        viewModel.onSaveConfirmed()
        advanceUntilIdle()

        // Then
        assertEquals(listOf(CardioCountdownEvent.StopFailed), events)
    }

    private fun TestScope.eventsOf(viewModel: CardioCountdownViewModel): List<CardioCountdownEvent> {
        val events = mutableListOf<CardioCountdownEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.toList(events) }
        advanceUntilIdle()
        return events
    }

    // ----- CA-55.06 (QA-08, QA-09, QA-10) -----

    @Test
    fun `given 10 minutes, when stopping and saving later, then the time of the stop is saved`() = runTest {
        // Given
        progress.value = progressAt(600)
        val viewModel = viewModel()

        // When
        viewModel.onStopRequested()
        progress.value = progressAt(620)
        advanceUntilIdle()

        // Then
        assertEquals(600, viewModel.uiState.value.stopElapsedSeconds)
        assertEquals(280, viewModel.uiState.value.progress?.remainingSeconds)

        // When
        viewModel.onSaveConfirmed()
        advanceUntilIdle()

        // Then
        coVerify(exactly = 1) { stopCardioUseCase(sessionId, 600) }
        assertNull(viewModel.uiState.value.stopElapsedSeconds)
    }

    @Test
    fun `given the question open, when choosing to keep pedalling, then nothing stops`() = runTest {
        // Given
        progress.value = progressAt(600)
        val viewModel = viewModel()
        viewModel.onStopRequested()

        // When
        viewModel.onKeepGoing()
        advanceUntilIdle()

        // Then
        assertNull(viewModel.uiState.value.stopElapsedSeconds)
        coVerify(exactly = 0) { stopCardioUseCase(any(), any()) }
    }

    @Test
    fun `given the question open, when the countdown reaches zero, then the question closes by itself`() = runTest {
        // Given
        progress.value = progressAt(890)
        val viewModel = viewModel()
        viewModel.onStopRequested()

        // When
        progress.value = progressAt(900)
        advanceUntilIdle()

        // Then
        assertNull(viewModel.uiState.value.stopElapsedSeconds)

        // When — a late tap on save finds nothing to save
        viewModel.onSaveConfirmed()
        advanceUntilIdle()

        // Then
        coVerify(exactly = 0) { stopCardioUseCase(any(), any()) }
    }

    // ----- CA-55.13 (QA-11) -----

    @Test
    fun `given 59 seconds, when stopping, then it stops without asking`() = runTest {
        // Given
        progress.value = progressAt(59)
        val viewModel = viewModel()

        // When
        viewModel.onStopRequested()
        advanceUntilIdle()

        // Then
        assertNull(viewModel.uiState.value.stopElapsedSeconds)
        coVerify(exactly = 1) { stopCardioUseCase(sessionId, 59) }
    }
}
