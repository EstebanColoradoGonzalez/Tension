package com.estebancoloradogonzalez.tension.ui.navigation

import com.estebancoloradogonzalez.tension.domain.model.CardioSettlement
import com.estebancoloradogonzalez.tension.domain.model.SessionCardio
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.FixCardioWeekUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.GetRunningCardioUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.SettleCardioUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.profile.CheckProfileExistsUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.session.ResolveStaleSessionUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.tree.RecalculateTreeStateUseCase
import com.estebancoloradogonzalez.tension.domain.util.CurrentDateProvider
import com.estebancoloradogonzalez.tension.ui.cardio.CardioCountdownLauncher
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

/** CA-55.05, CA-55.14: what happens to the countdown when the application opens. */
@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private val checkProfileExistsUseCase: CheckProfileExistsUseCase = mockk()
    private val resolveStaleSessionUseCase: ResolveStaleSessionUseCase = mockk()
    private val recalculateTreeStateUseCase: RecalculateTreeStateUseCase = mockk()
    private val currentDateProvider: CurrentDateProvider = mockk()
    private val settleCardioUseCase: SettleCardioUseCase = mockk()
    private val getRunningCardioUseCase: GetRunningCardioUseCase = mockk()
    private val launcher: CardioCountdownLauncher = mockk()
    private val fixCardioWeekUseCase: FixCardioWeekUseCase = mockk()

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        every { checkProfileExistsUseCase() } returns flowOf(true)
        every { currentDateProvider.dateFlow() } returns emptyFlow()
        every { launcher.launch() } just runs
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = MainViewModel(
        checkProfileExistsUseCase,
        resolveStaleSessionUseCase,
        recalculateTreeStateUseCase,
        currentDateProvider,
        settleCardioUseCase,
        getRunningCardioUseCase,
        launcher,
        fixCardioWeekUseCase,
    )

    /** CA-58.06 (QA-07): closing yesterday's session may change the stage. */
    @Test
    fun `given a new day, when the application resolves it, then the week is fixed before the sweep`() = runTest {
        // Given
        coEvery { settleCardioUseCase() } returns CardioSettlement.NONE
        every { currentDateProvider.dateFlow() } returns flowOf(LocalDate.of(2026, 12, 28))
        coEvery { fixCardioWeekUseCase() } just runs
        coEvery { resolveStaleSessionUseCase() } just runs
        coEvery { recalculateTreeStateUseCase() } just runs

        // When
        viewModel()
        advanceUntilIdle()

        // Then
        coVerifyOrder {
            fixCardioWeekUseCase()
            resolveStaleSessionUseCase()
        }
    }

    @Test
    fun `given the week cannot be fixed, when the application opens, then the sweep still runs`() = runTest {
        // Given
        coEvery { settleCardioUseCase() } returns CardioSettlement.NONE
        every { currentDateProvider.dateFlow() } returns flowOf(LocalDate.of(2026, 12, 28))
        coEvery { fixCardioWeekUseCase() } throws IllegalStateException("db")
        coEvery { resolveStaleSessionUseCase() } just runs
        coEvery { recalculateTreeStateUseCase() } just runs

        // When
        viewModel()
        advanceUntilIdle()

        // Then
        coVerify(exactly = 1) { resolveStaleSessionUseCase() }
    }

    @Test
    fun `given the countdown still running, when the application opens, then its service comes back`() = runTest {
        // Given
        coEvery { settleCardioUseCase() } returns CardioSettlement.RUNNING

        // When
        viewModel()
        advanceUntilIdle()

        // Then
        verify(exactly = 1) { launcher.launch() }
    }

    @Test
    fun `given a countdown finished, lost or absent, when the application opens, then no service starts`() = runTest {
        // Given
        val settlements = CardioSettlement.entries - CardioSettlement.RUNNING
        coEvery { settleCardioUseCase() } returnsMany settlements

        // When
        repeat(settlements.size) { viewModel() }
        advanceUntilIdle()

        // Then
        verify(exactly = 0) { launcher.launch() }
    }

    @Test
    fun `given the notification tapped, when the countdown runs, then it opens and is asked for once`() = runTest {
        // Given
        coEvery { settleCardioUseCase() } returns CardioSettlement.RUNNING
        val running: SessionCardio = mockk { every { sessionId } returns 7L }
        every { getRunningCardioUseCase() } returns flowOf(running)
        val viewModel = viewModel()

        // When
        viewModel.onCountdownOpened()
        advanceUntilIdle()

        // Then
        assertEquals(7L, viewModel.countdownToOpen.value)

        // When
        viewModel.onCountdownOpenHandled()

        // Then
        assertNull(viewModel.countdownToOpen.value)
    }

    @Test
    fun `given an old tap delivered again, when no countdown runs, then nothing opens`() = runTest {
        // Given
        coEvery { settleCardioUseCase() } returns CardioSettlement.NONE
        every { getRunningCardioUseCase() } returns flowOf(null)
        val viewModel = viewModel()

        // When
        viewModel.onCountdownOpened()
        advanceUntilIdle()

        // Then
        assertNull(viewModel.countdownToOpen.value)
    }
}
