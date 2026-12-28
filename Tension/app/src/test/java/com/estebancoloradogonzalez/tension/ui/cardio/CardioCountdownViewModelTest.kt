package com.estebancoloradogonzalez.tension.ui.cardio

import androidx.lifecycle.SavedStateHandle
import com.estebancoloradogonzalez.tension.domain.model.AdaptationProgress
import com.estebancoloradogonzalez.tension.domain.model.CardioPrescription
import com.estebancoloradogonzalez.tension.domain.model.CardioProgress
import com.estebancoloradogonzalez.tension.domain.model.CardioType
import com.estebancoloradogonzalez.tension.domain.model.ClockReading
import com.estebancoloradogonzalez.tension.domain.model.SessionCardio
import com.estebancoloradogonzalez.tension.domain.rules.IntervalPhase
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.ConsumeNotificationsOffNoticeUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.GetAdaptationProgressUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.GetCardioProgressUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.StartCardioUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.StopCardioUseCase
import com.estebancoloradogonzalez.tension.domain.util.CardioTimeFormatter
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
    private val getAdaptationProgressUseCase: GetAdaptationProgressUseCase = mockk()
    private val launcher: CardioCountdownLauncher = mockk()

    private val sessionId = 7L
    private val adaptation = MutableStateFlow<AdaptationProgress?>(null)
    private val progress = MutableStateFlow<CardioProgress?>(progressAt(0, isRunning = false))

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        every { getCardioProgressUseCase(sessionId) } returns progress
        coEvery { startCardioUseCase(sessionId, any()) } just runs
        every { getAdaptationProgressUseCase() } returns adaptation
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
        getAdaptationProgressUseCase,
        launcher,
        SavedStateHandle(mapOf("sessionId" to sessionId)),
    ).also { advanceUntilIdle() }

    // ----- CA-57.15 (QA-17) -----

    @Test
    fun `given one hour of custom time, when opening the countdown, then it reads 60 00`() = runTest {
        // Given
        progress.value = CardioProgress(
            SessionCardio(sessionId, CardioPrescription(40L, "Bicicleta Estática", CardioType.ZONE_2, 3_600, false)),
        )

        // When
        val viewModel = viewModel()

        // Then
        assertEquals("60:00", CardioTimeFormatter.remaining(viewModel.uiState.value.shownRemainingSeconds))
    }

    // ----- CA-55.04, CA-55.15 (QA-05, QA-20) -----

    @Test
    fun `given the notifications allowed, when starting, then the countdown and its service start`() = runTest {
        // Given
        val viewModel = viewModel()

        // When
        viewModel.onStart(areNotificationsEnabled = true)
        advanceUntilIdle()

        // Then
        coVerify(exactly = 1) { startCardioUseCase(sessionId, false) }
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
        coEvery { startCardioUseCase(sessionId, any()) } throws IllegalStateException("closed")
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

    // ----- CA-56.01 (QA-02) -----

    @Test
    fun `given the adaptation, when it is over, then its progress is no longer shown`() = runTest {
        // Given
        adaptation.value = AdaptationProgress(completed = 3, required = 6)
        val viewModel = viewModel()
        assertEquals(3, viewModel.uiState.value.adaptation?.completed)

        // When
        adaptation.value = null
        advanceUntilIdle()

        // Then
        assertNull(viewModel.uiState.value.adaptation)
    }

    // ----- CA-56.05, CA-56.06 (QA-08, QA-09) -----

    private fun intervalsAt(
        elapsedSeconds: Int,
        isRunning: Boolean,
        type: CardioType = CardioType.ZONE_2,
    ) = CardioProgress(
        cardio = SessionCardio(
            sessionId = sessionId,
            prescription = CardioPrescription(
                exerciseId = 40L,
                exerciseName = "Bicicleta Estática",
                type = type,
                plannedSeconds = if (type == CardioType.INTERVALS) 1_020 else 1_200,
                isOptional = false,
            ),
            countdownStart = if (isRunning) ClockReading(0L, 1) else null,
            allowsIntervals = true,
        ),
        elapsedSeconds = elapsedSeconds,
    )

    @Test
    fun `given a session that offers intervals, when choosing them, then it starts by intervals`() = runTest {
        // Given
        progress.value = intervalsAt(0, isRunning = false)
        val viewModel = viewModel()
        assertEquals(CardioType.ZONE_2, viewModel.uiState.value.shownPrescription?.type)
        assertEquals(1_200, viewModel.uiState.value.shownPrescription?.plannedSeconds)

        // When
        viewModel.onIntervalsSelected(true)

        // Then
        assertEquals(CardioType.INTERVALS, viewModel.uiState.value.shownPrescription?.type)
        assertEquals(1_020, viewModel.uiState.value.shownPrescription?.plannedSeconds)
        assertEquals(1_020, viewModel.uiState.value.shownRemainingSeconds)

        // When
        viewModel.onStart(areNotificationsEnabled = true)
        advanceUntilIdle()

        // Then
        coVerify(exactly = 1) { startCardioUseCase(sessionId, true) }
    }

    @Test
    fun `given the countdown running, when choosing intervals, then nothing changes`() = runTest {
        // Given
        progress.value = intervalsAt(30, isRunning = true)
        val viewModel = viewModel()

        // When
        viewModel.onIntervalsSelected(true)

        // Then
        assertFalse(viewModel.uiState.value.isIntervalsSelected)
        assertEquals(CardioType.ZONE_2, viewModel.uiState.value.shownPrescription?.type)
        assertNull(viewModel.uiState.value.intervalMoment)
    }

    @Test
    fun `given a session without intervals, when choosing them, then it starts as prescribed`() = runTest {
        // Given
        val viewModel = viewModel()

        // When
        viewModel.onIntervalsSelected(true)
        viewModel.onStart(areNotificationsEnabled = true)
        advanceUntilIdle()

        // Then
        coVerify(exactly = 1) { startCardioUseCase(sessionId, false) }
    }

    @Test
    fun `given the intervals dropped before a minute, when choosing again, then zone 2 comes preselected`() = runTest {
        // Given
        progress.value = intervalsAt(0, isRunning = false)
        val viewModel = viewModel()
        viewModel.onIntervalsSelected(true)

        // When
        progress.value = intervalsAt(20, isRunning = true, type = CardioType.INTERVALS)
        advanceUntilIdle()
        progress.value = intervalsAt(0, isRunning = false)
        advanceUntilIdle()

        // Then
        assertFalse(viewModel.uiState.value.isIntervalsSelected)
        assertEquals(CardioType.ZONE_2, viewModel.uiState.value.shownPrescription?.type)
    }

    @Test
    fun `given the intervals at 6 minutes 10, when reading the screen, then it is fast in the third round`() = runTest {
        // Given
        progress.value = intervalsAt(370, isRunning = true, type = CardioType.INTERVALS)

        // When
        val state = viewModel().uiState.value

        // Then
        assertEquals(IntervalPhase.FAST, state.intervalMoment?.phase)
        assertEquals(3, state.intervalMoment?.round)
        assertEquals(20, state.intervalMoment?.phaseRemainingSeconds)
        assertEquals(650, state.progress?.remainingSeconds)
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
