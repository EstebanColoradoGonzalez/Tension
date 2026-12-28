package com.estebancoloradogonzalez.tension.ui.session

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import com.estebancoloradogonzalez.tension.R
import com.estebancoloradogonzalez.tension.domain.model.AddableExercise
import com.estebancoloradogonzalez.tension.domain.model.CardioPrescription
import com.estebancoloradogonzalez.tension.domain.model.CardioProgress
import com.estebancoloradogonzalez.tension.domain.model.CardioType
import com.estebancoloradogonzalez.tension.domain.model.ClockReading
import com.estebancoloradogonzalez.tension.domain.model.ExerciseSessionStatus
import com.estebancoloradogonzalez.tension.domain.model.MovementCategory
import com.estebancoloradogonzalez.tension.domain.model.SessionAdjustment
import com.estebancoloradogonzalez.tension.domain.model.SessionCardio
import com.estebancoloradogonzalez.tension.domain.model.SessionExerciseDetail
import com.estebancoloradogonzalez.tension.domain.model.WithdrawnExercise
import com.estebancoloradogonzalez.tension.domain.repository.PlanRepository
import com.estebancoloradogonzalez.tension.domain.repository.SessionRepository
import com.estebancoloradogonzalez.tension.domain.rules.RangeSignal
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.AddCardioToSessionUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.GetCardioProgressUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.RemoveCardioFromSessionUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.StopCardioUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.session.AddExerciseToSessionUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.session.CloseSessionUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.session.FinalizeExerciseUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.session.GetAddableExercisesUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.session.GetSessionAdjustmentUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.session.GetSessionExercisesUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.session.GetSessionMovementCategoryUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.session.WithdrawFromSessionUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ActiveSessionViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val getSessionExercisesUseCase: GetSessionExercisesUseCase = mockk()
    private val closeSessionUseCase: CloseSessionUseCase = mockk()
    private val finalizeExerciseUseCase: FinalizeExerciseUseCase = mockk()
    private val sessionRepository: SessionRepository = mockk()
    private val planRepository: PlanRepository = mockk()
    private val getSessionAdjustmentUseCase: GetSessionAdjustmentUseCase = mockk()
    private val getAddableExercisesUseCase: GetAddableExercisesUseCase = mockk()
    private val addExerciseToSessionUseCase: AddExerciseToSessionUseCase = mockk()
    private val withdrawFromSessionUseCase: WithdrawFromSessionUseCase = mockk()
    private val getSessionMovementCategoryUseCase: GetSessionMovementCategoryUseCase =
        mockk<GetSessionMovementCategoryUseCase>().also {
            coEvery { it(any()) } returns MovementCategory.PUSH
        }
    private val getCardioProgressUseCase: GetCardioProgressUseCase = mockk()
    private val stopCardioUseCase: StopCardioUseCase = mockk()
    private val addCardioToSessionUseCase: AddCardioToSessionUseCase = mockk()
    private val removeCardioFromSessionUseCase: RemoveCardioFromSessionUseCase = mockk()
    private val cardioFlow = MutableStateFlow<CardioProgress?>(null)
    private val context: Context = mockk()

    private val sessionId = 7L

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { context.getString(R.string.session_withdraw_blocked_budget) } returns
            "Añade un ejercicio primero"
        every { context.getString(R.string.session_withdraw_blocked_budget_more) } returns
            "Añade otro ejercicio primero"
        every { context.getString(R.string.session_withdraw_blocked_sets_one) } returns
            "Ya tiene 1 serie registrada"
        every { context.getString(R.string.session_withdraw_blocked_sets, any()) } answers {
            "Ya tiene ${secondArg<Array<Any>>()[0]} series registradas"
        }
        every { context.getString(R.string.session_withdraw_blocked_invariant, any()) } answers {
            "Repón «${secondArg<Array<Any>>()[0]}» primero"
        }
        every { getCardioProgressUseCase(sessionId) } returns cardioFlow
        every { sessionRepository.getSessionRoutineVersion(sessionId) } returns
            flowOf("Pull — Dorsal Ancho" to 1)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun detail(
        id: Long,
        name: String,
        completedSets: Int = 0,
        isExtra: Boolean = false,
        canCorrectLastSet: Boolean = false,
    ) = SessionExerciseDetail(
        sessionExerciseId = id,
        exerciseId = id * 10,
        name = name,
        equipmentTypes = listOf("Polea"),
        muscleZones = listOf("Dorsal Ancho"),
        sets = if (isExtra) 3 else 4,
        reps = "8-12",
        isBodyweight = false,
        isIsometric = false,
        isToTechnicalFailure = false,
        lastWeightKg = null,
        completedSets = completedSets,
        status = if (completedSets == 0) {
            ExerciseSessionStatus.NOT_STARTED
        } else {
            ExerciseSessionStatus.IN_PROGRESS
        },
        muscleGroup = "Espalda",
        isFinalized = false,
        pendingSelection = false,
        slot = 0,
        hasAlternatives = false,
        isExtra = isExtra,
        canCorrectLastSet = canCorrectLastSet,
    )

    private fun viewModel(
        exercises: List<SessionExerciseDetail>,
        adjustment: SessionAdjustment,
    ): ActiveSessionViewModel {
        every { getSessionExercisesUseCase(sessionId) } returns flowOf(exercises)
        every { getSessionAdjustmentUseCase(sessionId) } returns flowOf(adjustment)
        return ActiveSessionViewModel(
            getSessionExercisesUseCase = getSessionExercisesUseCase,
            closeSessionUseCase = closeSessionUseCase,
            finalizeExerciseUseCase = finalizeExerciseUseCase,
            sessionRepository = sessionRepository,
            planRepository = planRepository,
            getSessionAdjustmentUseCase = getSessionAdjustmentUseCase,
            getAddableExercisesUseCase = getAddableExercisesUseCase,
            addExerciseToSessionUseCase = addExerciseToSessionUseCase,
            withdrawFromSessionUseCase = withdrawFromSessionUseCase,
            getSessionMovementCategoryUseCase = getSessionMovementCategoryUseCase,
            getCardioProgressUseCase = getCardioProgressUseCase,
            stopCardioUseCase = stopCardioUseCase,
            addCardioToSessionUseCase = addCardioToSessionUseCase,
            removeCardioFromSessionUseCase = removeCardioFromSessionUseCase,
            context = context,
            savedStateHandle = SavedStateHandle(mapOf("sessionId" to sessionId)),
        )
    }

    @Test
    fun `sin anadidos ningun ejercicio del plan puede retirarse`() = runTest {
        val vm = viewModel(
            exercises = listOf(detail(1, "Jalón al Pecho"), detail(2, "Curl Bayesian")),
            adjustment = SessionAdjustment(),
        )
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(0, state.withdrawalBudget)
        assertTrue(state.exercises.all { it.withdrawalBlockReason == "Añade un ejercicio primero" })
    }

    @Test
    fun `con un anadido los del plan sin series quedan habilitados`() = runTest {
        val vm = viewModel(
            exercises = listOf(
                detail(1, "Jalón al Pecho", completedSets = 4),
                detail(2, "Curl Bayesian"),
                detail(3, "Press Pallof", isExtra = true),
            ),
            adjustment = SessionAdjustment(addedCount = 1, withdrawnCount = 0),
        )
        advanceUntilIdle()

        val exercises = vm.uiState.value.exercises
        assertEquals(1, vm.uiState.value.withdrawalBudget)
        assertNull(exercises.first { it.sessionExerciseId == 2L }.withdrawalBlockReason)
        // El que tiene series conserva su causa aunque haya presupuesto de sobra.
        assertEquals(
            "Ya tiene 4 series registradas",
            exercises.first { it.sessionExerciseId == 1L }.withdrawalBlockReason,
        )
    }

    @Test
    fun `agotado el presupuesto el mensaje pide anadir otro`() = runTest {
        val vm = viewModel(
            exercises = listOf(detail(2, "Pull-Over"), detail(3, "Press Pallof", isExtra = true)),
            adjustment = SessionAdjustment(
                addedCount = 1,
                withdrawnCount = 1,
                pendingWithdrawals = listOf(WithdrawnExercise(20L, "Curl Bayesian")),
            ),
        )
        advanceUntilIdle()

        assertEquals(
            "Añade otro ejercicio primero",
            vm.uiState.value.exercises.first { it.sessionExerciseId == 2L }.withdrawalBlockReason,
        )
    }

    @Test
    fun `deshacer un anadido con un retiro vigente nombra el ejercicio a reponer`() = runTest {
        val vm = viewModel(
            exercises = listOf(detail(3, "Press Pallof", isExtra = true)),
            adjustment = SessionAdjustment(
                addedCount = 1,
                withdrawnCount = 1,
                pendingWithdrawals = listOf(WithdrawnExercise(20L, "Curl Bayesian")),
            ),
        )
        advanceUntilIdle()

        assertEquals(
            "Repón «Curl Bayesian» primero",
            vm.uiState.value.exercises.first().withdrawalBlockReason,
        )
    }

    @Test
    fun `repuesto el retirado el anadido original ya puede quitarse`() = runTest {
        val vm = viewModel(
            exercises = listOf(
                detail(3, "Press Pallof", isExtra = true),
                detail(4, "Curl Bayesian", isExtra = true),
            ),
            adjustment = SessionAdjustment(
                addedCount = 2,
                withdrawnCount = 1,
                pendingWithdrawals = emptyList(),
            ),
        )
        advanceUntilIdle()

        assertTrue(vm.uiState.value.exercises.all { it.withdrawalBlockReason == null })
    }

    @Test
    fun `una serie registrada bloquea tambien al anadido`() = runTest {
        val vm = viewModel(
            exercises = listOf(detail(3, "Press Pallof", completedSets = 1, isExtra = true)),
            adjustment = SessionAdjustment(addedCount = 1, withdrawnCount = 0),
        )
        advanceUntilIdle()

        assertEquals(
            "Ya tiene 1 serie registrada",
            vm.uiState.value.exercises.first().withdrawalBlockReason,
        )
    }

    @Test
    fun `los anadidos se marcan y llegan al final de la lista`() = runTest {
        // El orden lo fija el SQL; lo que aquí se comprueba es que el ViewModel lo respeta
        // y que la marca viaja hasta el ítem que la pinta.
        val vm = viewModel(
            exercises = listOf(
                detail(1, "Jalón al Pecho"),
                detail(2, "Curl Bayesian"),
                detail(3, "Press Pallof", isExtra = true),
            ),
            adjustment = SessionAdjustment(addedCount = 1, withdrawnCount = 0),
        )
        advanceUntilIdle()

        val exercises = vm.uiState.value.exercises
        assertTrue(exercises.last().isExtra)
        assertEquals(listOf(false, false, true), exercises.map { it.isExtra })
    }

    @Test
    fun `el retiro no se pide cuando la accion esta bloqueada`() = runTest {
        val vm = viewModel(
            exercises = listOf(detail(1, "Jalón al Pecho")),
            adjustment = SessionAdjustment(),
        )
        advanceUntilIdle()

        vm.onWithdrawRequested(vm.uiState.value.exercises.first())
        advanceUntilIdle()

        assertTrue(!vm.withdrawDialogState.value.isVisible)
    }

    @Test
    fun `confirmar el retiro delega en el caso de uso`() = runTest {
        coEvery { withdrawFromSessionUseCase(2L) } just runs
        val vm = viewModel(
            exercises = listOf(detail(2, "Curl Bayesian"), detail(3, "Press Pallof", isExtra = true)),
            adjustment = SessionAdjustment(addedCount = 1, withdrawnCount = 0),
        )
        advanceUntilIdle()

        vm.onWithdrawRequested(vm.uiState.value.exercises.first { it.sessionExerciseId == 2L })
        assertTrue(vm.withdrawDialogState.value.isVisible)
        vm.onWithdrawConfirmed()
        advanceUntilIdle()

        coVerify { withdrawFromSessionUseCase(2L) }
        assertTrue(!vm.withdrawDialogState.value.isVisible)
    }

    @Test
    fun `un retiro rechazado por la guarda de datos llega como error`() = runTest {
        coEvery { withdrawFromSessionUseCase(2L) } throws
            IllegalStateException("Exercise cannot be withdrawn: BudgetExhausted")
        val vm = viewModel(
            exercises = listOf(detail(2, "Curl Bayesian"), detail(3, "Press Pallof", isExtra = true)),
            adjustment = SessionAdjustment(addedCount = 1, withdrawnCount = 0),
        )
        advanceUntilIdle()

        vm.onWithdrawRequested(vm.uiState.value.exercises.first { it.sessionExerciseId == 2L })
        vm.onWithdrawConfirmed()
        advanceUntilIdle()

        assertNotNull(vm.uiState.value.errorMessage)
    }

    @Test
    fun `anadir un duplicado llega como error y no cierra la hoja en silencio`() = runTest {
        every { getAddableExercisesUseCase(sessionId) } returns flowOf(emptyList())
        coEvery { addExerciseToSessionUseCase(sessionId, 10L) } throws
            IllegalStateException("Exercise is already in this session")
        val vm = viewModel(
            exercises = listOf(detail(1, "Jalón al Pecho")),
            adjustment = SessionAdjustment(),
        )
        advanceUntilIdle()

        vm.onAddExerciseRequested()
        advanceUntilIdle()
        vm.onExerciseChosen(10L)
        advanceUntilIdle()

        assertNotNull(vm.uiState.value.errorMessage)
        assertTrue(vm.addExerciseSheetState.value.isVisible)
    }

    // ----- HU-46 -----

    @Test
    fun `la categoria del dia llega al estado y a la hoja de anadir`() = runTest {
        // CA-46.09, CA-46.10
        every { getAddableExercisesUseCase(sessionId) } returns flowOf(emptyList())
        val vm = viewModel(exercises = listOf(detail(1, "Press Militar")), adjustment = SessionAdjustment())
        advanceUntilIdle()

        assertEquals(MovementCategory.PUSH, vm.uiState.value.movementCategory)
        vm.onAddExerciseRequested()
        assertEquals(MovementCategory.PUSH, vm.addExerciseSheetState.value.dayCategory)
    }

    @Test
    fun `la indicacion de rango acompana al peso propuesto`() = runTest {
        // CA-46.02, HU-54 CA-54.01: the pending raise, without a number
        val vm = viewModel(
            exercises = listOf(detail(1, "Press Militar").copy(rangeSignal = RangeSignal.Increase(4))),
            adjustment = SessionAdjustment(),
        )
        advanceUntilIdle()

        assertEquals(RangeSignal.Increase(4), vm.uiState.value.exercises.single().rangeSignal)
    }

    // ----- HU-51: no weight is ever a percentage (CA-51.04, QA-07) -----

    @Test
    fun `given the last working weight, when listing the session, then the load is that weight`() =
        runTest {
            // Given — Sentadilla Hack · Máquina, last working weight 120 kg
            val vm = viewModel(
                exercises = listOf(detail(1, "Sentadilla Hack").copy(lastWeightKg = 120.0)),
                adjustment = SessionAdjustment(),
            )

            // When
            advanceUntilIdle()

            // Then — neither "🔄 72 kg" (60%) nor 108 kg (90%)
            val item = vm.uiState.value.exercises.single()
            assertEquals("%.1f Kg".format(120.0), item.loadDisplayText)
            assertTrue(!item.loadDisplayText.contains("\uD83D\uDD04"))
        }

    @Test
    fun `given a range reading, when listing the session, then the range hint is always shown`() = runTest {
        // Given — CA-51.01: there is no deload session left to hide it
        val vm = viewModel(
            exercises = listOf(detail(1, "Press Militar").copy(rangeSignal = RangeSignal.Increase(4))),
            adjustment = SessionAdjustment(),
        )

        // When
        advanceUntilIdle()

        // Then
        assertEquals(RangeSignal.Increase(4), vm.uiState.value.exercises.single().rangeSignal)
    }

    // ----- HU-47: the correction window -----

    @Test
    fun `given the last set belongs to one exercise, when listing, then only that one can be corrected`() =
        runTest {
            // Given — QA-01: lateral raise has just registered its set 3
            val vm = viewModel(
                exercises = listOf(
                    detail(1, "Press de Banca"),
                    detail(2, "Elevación Lateral", completedSets = 3, canCorrectLastSet = true),
                    detail(3, "Press Inclinado"),
                ),
                adjustment = SessionAdjustment(),
            )

            // When
            advanceUntilIdle()

            // Then — CA-47.01 / CA-47.07: a single action in the whole session
            val exercises = vm.uiState.value.exercises
            assertEquals(listOf(2L), exercises.filter { it.canCorrect }.map { it.sessionExerciseId })
        }

    @Test
    fun `given no set registered, when listing, then no exercise can be corrected`() = runTest {
        val vm = viewModel(
            exercises = listOf(detail(1, "Press de Banca"), detail(2, "Elevación Lateral")),
            adjustment = SessionAdjustment(),
        )
        advanceUntilIdle()

        assertTrue(vm.uiState.value.exercises.none { it.canCorrect })
    }

    // ----- HU-55: the bicycle in the session (QA-04, QA-15, QA-16) -----

    private fun cardio(
        elapsedSeconds: Int = 0,
        isRunning: Boolean = false,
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

    @Test
    fun `given a routine with bicycle, when the session opens, then the progress counts only the weights`() = runTest {
        // Given
        cardioFlow.value = cardio(performedSeconds = 900)

        // When
        val vm = viewModel(listOf(detail(1, "Press"), detail(2, "Aperturas")), SessionAdjustment())
        advanceUntilIdle()

        // Then
        assertNotNull(vm.uiState.value.cardio)
        assertEquals(2, vm.uiState.value.totalCount)
        assertEquals(0, vm.uiState.value.completedCount)
    }

    @Test
    fun `given 6 minutes running, when closing and saving, then 6 minutes are saved before the usual question`() =
        runTest {
            // Given
            coEvery { stopCardioUseCase(sessionId, 360) } just runs
            cardioFlow.value = cardio(elapsedSeconds = 360, isRunning = true)
            val vm = viewModel(listOf(detail(1, "Press", completedSets = 1)), SessionAdjustment())
            advanceUntilIdle()

            // When
            vm.onCloseSessionRequested()

            // Then
            assertEquals(360, vm.uiState.value.cardioSecondsToSave)
            assertFalse(vm.uiState.value.showCloseDialog)

            // When — the countdown goes on while deciding
            cardioFlow.value = cardio(elapsedSeconds = 365, isRunning = true)
            advanceUntilIdle()
            vm.onCardioCloseConfirmed()
            advanceUntilIdle()

            // Then
            coVerify(exactly = 1) { stopCardioUseCase(sessionId, 360) }
            assertNull(vm.uiState.value.cardioSecondsToSave)
            assertTrue(vm.uiState.value.showCloseDialog)
            coVerify(exactly = 0) { closeSessionUseCase(any()) }
        }

    @Test
    fun `given 40 seconds running, when the minute is reached while deciding, then it can be saved`() = runTest {
        // Given
        cardioFlow.value = cardio(elapsedSeconds = 40, isRunning = true)
        val vm = viewModel(listOf(detail(1, "Press", completedSets = 1)), SessionAdjustment())
        advanceUntilIdle()

        // When
        vm.onCloseSessionRequested()

        // Then
        assertEquals(40, vm.uiState.value.cardioSecondsToSave)

        // When
        cardioFlow.value = cardio(elapsedSeconds = 61, isRunning = true)
        advanceUntilIdle()

        // Then
        assertEquals(61, vm.uiState.value.cardioSecondsToSave)
    }

    @Test
    fun `given the closing question open, when choosing to keep pedalling, then nothing stops`() = runTest {
        // Given
        cardioFlow.value = cardio(elapsedSeconds = 360, isRunning = true)
        val vm = viewModel(listOf(detail(1, "Press", completedSets = 1)), SessionAdjustment())
        advanceUntilIdle()
        vm.onCloseSessionRequested()

        // When
        vm.onCardioCloseDismissed()
        advanceUntilIdle()

        // Then
        assertNull(vm.uiState.value.cardioSecondsToSave)
        assertFalse(vm.uiState.value.showCloseDialog)
        coVerify(exactly = 0) { stopCardioUseCase(any(), any()) }
    }

    @Test
    fun `given the closing question open, when the countdown ends, then closing goes on`() = runTest {
        // Given
        cardioFlow.value = cardio(elapsedSeconds = 890, isRunning = true)
        val vm = viewModel(listOf(detail(1, "Press", completedSets = 1)), SessionAdjustment())
        advanceUntilIdle()
        vm.onCloseSessionRequested()

        // When
        cardioFlow.value = cardio(performedSeconds = 900)
        advanceUntilIdle()

        // Then
        assertNull(vm.uiState.value.cardioSecondsToSave)
        assertTrue(vm.uiState.value.showCloseDialog)
    }

    @Test
    fun `given only bicycle, when closing, then the usual question appears with closing disabled`() = runTest {
        // Given
        cardioFlow.value = cardio(elapsedSeconds = 360, isRunning = true)
        val vm = viewModel(listOf(detail(1, "Press")), SessionAdjustment())
        advanceUntilIdle()

        // When
        vm.onCloseSessionRequested()

        // Then
        assertTrue(vm.uiState.value.showCloseDialog)
        assertFalse(vm.uiState.value.hasAnySetRegistered)
        assertNull(vm.uiState.value.cardioSecondsToSave)
    }

    // ----- HU-57, CA-57.06, CA-57.12 (QA-06, QA-07, QA-14) -----

    @Test
    fun `given the bicycle offered, when choosing it, then it is added and no weight can be withdrawn`() = runTest {
        // Given
        every { getAddableExercisesUseCase(sessionId) } returns
            flowOf(listOf(AddableExercise(40L, "Bicicleta Estática", "Bicicleta Estática", "", false, isCardio = true)))
        coEvery { addCardioToSessionUseCase(sessionId, 40L) } just runs
        val vm = viewModel(listOf(detail(1, "Press")), SessionAdjustment())
        advanceUntilIdle()
        vm.onAddExerciseRequested()
        advanceUntilIdle()
        assertTrue(vm.addExerciseSheetState.value.offersCardio)

        // When
        vm.onCardioChosen(40L)
        advanceUntilIdle()

        // Then
        coVerify(exactly = 1) { addCardioToSessionUseCase(sessionId, 40L) }
        coVerify(exactly = 0) { addExerciseToSessionUseCase(any(), any()) }
        assertFalse(vm.addExerciseSheetState.value.isVisible)
        assertNotNull(vm.uiState.value.exercises.single().withdrawalBlockReason)
    }

    @Test
    fun `given each state of the bicycle, when taking it out, then only the untouched one of today goes`() = runTest {
        // Given
        coEvery { removeCardioFromSessionUseCase(sessionId) } just runs
        val ofThePlan = cardio()
        val states = listOf(
            ofThePlan,
            cardio(isRunning = true).ofToday(),
            cardio(performedSeconds = 480).ofToday(),
            cardio().ofToday(),
        )
        val vm = viewModel(listOf(detail(1, "Press")), SessionAdjustment())

        states.forEach { state ->
            // When
            cardioFlow.value = state
            advanceUntilIdle()
            vm.onRemoveCardio()
            advanceUntilIdle()

            // Then
            val times = if (state == states.last()) 1 else 0
            coVerify(exactly = times) { removeCardioFromSessionUseCase(sessionId) }
        }
    }

    private fun CardioProgress.ofToday() = copy(cardio = cardio.copy(isSessionOnly = true))
}
