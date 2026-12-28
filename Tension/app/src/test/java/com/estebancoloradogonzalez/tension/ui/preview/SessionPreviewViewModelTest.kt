package com.estebancoloradogonzalez.tension.ui.preview

import androidx.lifecycle.SavedStateHandle
import com.estebancoloradogonzalez.tension.domain.model.CardioPrescription
import com.estebancoloradogonzalez.tension.domain.model.CardioType
import com.estebancoloradogonzalez.tension.domain.model.NextSession
import com.estebancoloradogonzalez.tension.domain.model.PlanCardio
import com.estebancoloradogonzalez.tension.domain.model.TodaySession
import com.estebancoloradogonzalez.tension.domain.model.WeekDay
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.GetPlanCardioUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.session.GetActiveSessionUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.session.GetReassignableRoutinesUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.session.GetSessionPreviewUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.session.GetTodaySessionUseCase
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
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

/** CA-55.02, CA-55.03 (QA-03, QA-04) and CA-56.02 (QA-03). */
@OptIn(ExperimentalCoroutinesApi::class)
class SessionPreviewViewModelTest {

    private val getSessionPreviewUseCase: GetSessionPreviewUseCase = mockk()
    private val getTodaySessionUseCase: GetTodaySessionUseCase = mockk()
    private val getActiveSessionUseCase: GetActiveSessionUseCase = mockk()
    private val getReassignableRoutinesUseCase: GetReassignableRoutinesUseCase = mockk()
    private val getPlanCardioUseCase: GetPlanCardioUseCase = mockk()

    private val bicycle = CardioPrescription(40L, "Bicicleta Estática", CardioType.ZONE_2, 900, false)
    private val secondRoutine = MutableStateFlow<PlanCardio?>(PlanCardio(bicycle, isAvailable = false))
    private val today = MutableStateFlow(todayWith(routineVersionId = 1L))

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        every { getTodaySessionUseCase() } returns today
        every { getActiveSessionUseCase() } returns flowOf(null)
        every { getReassignableRoutinesUseCase() } returns flowOf(emptyList())
        every { getSessionPreviewUseCase(any()) } returns flowOf(emptyList())
        every { getPlanCardioUseCase(1L) } returns flowOf(PlanCardio(bicycle, isAvailable = true))
        every { getPlanCardioUseCase(2L) } returns secondRoutine
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `given the bicycle belongs to the routine, when the routine of the day changes, then it goes with it`() =
        runTest {
            // When
            val viewModel = SessionPreviewViewModel(
                getSessionPreviewUseCase = getSessionPreviewUseCase,
                startSessionUseCase = mockk(),
                getTodaySessionUseCase = getTodaySessionUseCase,
                getActiveSessionUseCase = getActiveSessionUseCase,
                getReassignableRoutinesUseCase = getReassignableRoutinesUseCase,
                setTemporaryRoutineUseCase = mockk(),
                clearTemporaryRoutineUseCase = mockk(),
                getPlanCardioUseCase = getPlanCardioUseCase,
                savedStateHandle = SavedStateHandle(
                    mapOf(
                        "routineVersionId" to 1L,
                        "routineName" to "Push",
                        "versionNumber" to 1,
                    ),
                ),
            )
            advanceUntilIdle()

            // Then
            assertEquals(bicycle, viewModel.uiState.value.cardio)

            // When — the routine that waits for the full pace takes the day
            today.value = todayWith(routineVersionId = 2L)
            advanceUntilIdle()

            // Then
            assertNull(viewModel.uiState.value.cardio)

            // When — the full pace arrives
            secondRoutine.value = PlanCardio(bicycle, isAvailable = true)
            advanceUntilIdle()

            // Then
            assertEquals(bicycle, viewModel.uiState.value.cardio)
        }

    private fun todayWith(routineVersionId: Long) = TodaySession(
        weekDay = WeekDay.TUESDAY,
        session = NextSession(
            routineId = routineVersionId,
            routineName = "Push",
            versionNumber = 1,
            routineVersionId = routineVersionId,
        ),
    )
}
