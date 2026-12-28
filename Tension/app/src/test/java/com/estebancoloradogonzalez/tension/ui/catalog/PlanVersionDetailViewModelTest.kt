package com.estebancoloradogonzalez.tension.ui.catalog

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import com.estebancoloradogonzalez.tension.domain.model.CardioExercise
import com.estebancoloradogonzalez.tension.domain.model.CardioPrescription
import com.estebancoloradogonzalez.tension.domain.model.CardioType
import com.estebancoloradogonzalez.tension.domain.model.EquipmentType
import com.estebancoloradogonzalez.tension.domain.model.Exercise
import com.estebancoloradogonzalez.tension.domain.model.MovementCategory
import com.estebancoloradogonzalez.tension.domain.model.PlanCardio
import com.estebancoloradogonzalez.tension.domain.model.ProgressionDifficulty
import com.estebancoloradogonzalez.tension.domain.repository.PlanRepository
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.AssignCardioToRoutineUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.GetAssignableCardioUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.GetPlanCardioUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.RemoveCardioFromRoutineUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.ResetCardioTimeUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.SetCustomCardioTimeUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.catalog.GetExerciseEquipmentOptionsUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.plan.AddAlternativeToSlotUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.plan.AssignExerciseToVersionUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.plan.GetPlanVersionDetailUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.plan.SetSuggestedEquipmentUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.plan.UnassignExerciseFromVersionUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.plan.UpdatePlanAssignmentUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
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

/** The bicycle in the plan of a routine (HU-57). */
@OptIn(ExperimentalCoroutinesApi::class)
class PlanVersionDetailViewModelTest {

    private val getPlanVersionDetailUseCase: GetPlanVersionDetailUseCase = mockk()
    private val getPlanCardioUseCase: GetPlanCardioUseCase = mockk()
    private val assignExerciseUseCase: AssignExerciseToVersionUseCase = mockk()
    private val addAlternativeUseCase: AddAlternativeToSlotUseCase = mockk()
    private val unassignExerciseUseCase: UnassignExerciseFromVersionUseCase = mockk()
    private val updatePlanAssignmentUseCase: UpdatePlanAssignmentUseCase = mockk()
    private val setSuggestedEquipmentUseCase: SetSuggestedEquipmentUseCase = mockk()
    private val getEquipmentOptionsUseCase: GetExerciseEquipmentOptionsUseCase = mockk()
    private val getAssignableCardioUseCase: GetAssignableCardioUseCase = mockk()
    private val assignCardioUseCase: AssignCardioToRoutineUseCase = mockk()
    private val removeCardioUseCase: RemoveCardioFromRoutineUseCase = mockk()
    private val setCustomTimeUseCase: SetCustomCardioTimeUseCase = mockk()
    private val resetTimeUseCase: ResetCardioTimeUseCase = mockk()
    private val planRepository: PlanRepository = mockk()
    private val context: Context = mockk()

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        every { getPlanVersionDetailUseCase(ROUTINE) } returns flowOf(null)
        every { getPlanCardioUseCase(ROUTINE) } returns flowOf(null)
        every { planRepository.getAvailableExercisesForVersion(ROUTINE) } returns flowOf(listOf(press()))
        every { getAssignableCardioUseCase(ROUTINE) } returns flowOf(listOf(BICYCLE))
        coEvery { assignExerciseUseCase(any(), any(), any(), any(), any()) } just runs
        coEvery { assignCardioUseCase(any(), any()) } just runs
        coEvery { removeCardioUseCase(any()) } just runs
        coEvery { setCustomTimeUseCase(any(), any()) } just runs
        coEvery { resetTimeUseCase(any()) } just runs
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** CA-57.01 (QA-01). */
    @Test
    fun `given a bicycle of 55, when going past the top and saving, then it stores 60`() = runTest {
        // Given
        val viewModel = viewModel()
        viewModel.onEditCardioTime(planCardio(minutes = 55))

        // When
        repeat(3) { viewModel.onIncreaseCardioTime() }
        val top = viewModel.cardioTimeState.value
        viewModel.onSaveCardioTime()
        advanceUntilIdle()

        // Then
        assertEquals(60, top?.minutes)
        assertEquals(false, top?.canIncrease)
        coVerify(exactly = 1) { setCustomTimeUseCase(ROUTINE, 60) }
        assertNull(viewModel.cardioTimeState.value)
    }

    /** CA-57.01 (QA-01). */
    @Test
    fun `given a bicycle of 10, when going past the bottom, then it stays at 5`() = runTest {
        // Given
        val viewModel = viewModel()
        viewModel.onEditCardioTime(planCardio(minutes = 10))

        // When
        repeat(3) { viewModel.onDecreaseCardioTime() }

        // Then
        assertEquals(5, viewModel.cardioTimeState.value?.minutes)
        assertEquals(false, viewModel.cardioTimeState.value?.canDecrease)
    }

    /** CA-57.04 (QA-04). */
    @Test
    fun `given a custom time, when going back to the automatic one, then it is reset`() = runTest {
        // Given
        val viewModel = viewModel()
        viewModel.onEditCardioTime(planCardio(minutes = 40, canReturnToAutomatic = true))
        assertEquals(true, viewModel.cardioTimeState.value?.canReturnToAutomatic)

        // When
        viewModel.onResetCardioTime()
        advanceUntilIdle()

        // Then
        coVerify(exactly = 1) { resetTimeUseCase(ROUTINE) }
        assertNull(viewModel.cardioTimeState.value)
    }

    /** CA-57.05 (QA-05). */
    @Test
    fun `given the bicycle offered, when choosing it, then it is assigned without asking for sets`() = runTest {
        // Given
        val viewModel = viewModel()
        viewModel.onFabClick()
        advanceUntilIdle()
        assertEquals(listOf(BICYCLE), viewModel.sheetState.value.availableCardio)

        // When
        viewModel.onCardioChosen(BICYCLE.exerciseId)
        advanceUntilIdle()

        // Then
        coVerify(exactly = 1) { assignCardioUseCase(ROUTINE, BICYCLE.exerciseId) }
        assertFalse(viewModel.sheetState.value.isVisible)
    }

    /** CA-57.12 (QA-14). */
    @Test
    fun `given the alternatives of a slot, when opening them, then the bicycle is not among them`() = runTest {
        // Given
        val viewModel = viewModel()

        // When
        viewModel.onAddAlternativeClick(slot())
        advanceUntilIdle()

        // Then
        assertEquals(listOf(PRESS), viewModel.addAlternativeState.value.availableExercises.map { it.id })
    }

    /** QA-14: a new weight exercise can be assigned; its suggested equipment comes preselected. */
    @Test
    fun `given a weight exercise, when choosing it to assign, then it can be confirmed`() = runTest {
        // Given
        val viewModel = viewModel()
        viewModel.onFabClick()
        advanceUntilIdle()

        // When
        viewModel.onExerciseSelected(PRESS)
        val canAssign = viewModel.sheetState.value.canAssign
        viewModel.onConfirmAssign()
        advanceUntilIdle()

        // Then
        assertTrue(canAssign)
        coVerify(exactly = 1) { assignExerciseUseCase(ROUTINE, PRESS, 4, "8-12", DUMBBELL) }
    }

    /** CA-57.07 (QA-08). */
    @Test
    fun `given the removal asked, when confirming it, then the bicycle leaves the routine`() = runTest {
        // Given
        val viewModel = viewModel()
        viewModel.onRemoveCardioRequested()
        coVerify(exactly = 0) { removeCardioUseCase(any()) }

        // When
        viewModel.onRemoveCardioConfirmed()
        advanceUntilIdle()

        // Then
        coVerify(exactly = 1) { removeCardioUseCase(ROUTINE) }
        assertFalse(viewModel.isCardioRemovalAsked.value)
    }

    @Test
    fun `given a change that fails, when saving, then the screen is told`() = runTest {
        // Given
        coEvery { setCustomTimeUseCase(any(), any()) } throws IllegalStateException("gone")
        val viewModel = viewModel()
        val events = mutableListOf<PlanVersionDetailEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.toList(events) }
        advanceUntilIdle()

        // When
        viewModel.onEditCardioTime(planCardio(minutes = 15))
        viewModel.onSaveCardioTime()
        advanceUntilIdle()

        // Then
        assertEquals(listOf(PlanVersionDetailEvent.CardioUpdateFailed), events)
    }

    private fun viewModel() = PlanVersionDetailViewModel(
        savedStateHandle = SavedStateHandle(mapOf("routineVersionId" to ROUTINE)),
        getPlanVersionDetailUseCase = getPlanVersionDetailUseCase,
        getPlanCardioUseCase = getPlanCardioUseCase,
        assignExerciseToVersionUseCase = assignExerciseUseCase,
        addAlternativeToSlotUseCase = addAlternativeUseCase,
        unassignExerciseFromVersionUseCase = unassignExerciseUseCase,
        updatePlanAssignmentUseCase = updatePlanAssignmentUseCase,
        setSuggestedEquipmentUseCase = setSuggestedEquipmentUseCase,
        getExerciseEquipmentOptionsUseCase = getEquipmentOptionsUseCase,
        getAssignableCardioUseCase = getAssignableCardioUseCase,
        assignCardioToRoutineUseCase = assignCardioUseCase,
        removeCardioFromRoutineUseCase = removeCardioUseCase,
        setCustomCardioTimeUseCase = setCustomTimeUseCase,
        resetCardioTimeUseCase = resetTimeUseCase,
        planRepository = planRepository,
        context = context,
    )

    private fun planCardio(minutes: Int, canReturnToAutomatic: Boolean = false) = PlanCardio(
        prescription = CardioPrescription(
            exerciseId = BICYCLE.exerciseId,
            exerciseName = BICYCLE.name,
            type = CardioType.ZONE_2,
            plannedSeconds = minutes * 60,
            isOptional = false,
        ),
        isAvailable = true,
        canReturnToAutomatic = canReturnToAutomatic,
    )

    private fun press() = Exercise(
        id = PRESS,
        name = "Press Francés",
        equipmentOptions = listOf(EquipmentType(DUMBBELL, "Mancuerna")),
        primaryMuscleZones = listOf("Tríceps"),
        secondaryMuscleZones = emptyList(),
        muscleGroup = "Tríceps",
        isBodyweight = false,
        isIsometric = false,
        isToTechnicalFailure = false,
        isCustom = false,
        mediaResource = null,
        progressionDifficulty = ProgressionDifficulty.entries.first(),
        movementCategory = MovementCategory.PUSH,
    )

    private fun slot() = PlanExerciseItem(
        exerciseId = 19L,
        name = "Press de Banca Plano",
        equipmentSummary = "Mancuerna",
        suggestedEquipmentName = "Mancuerna",
        suggestedEquipmentTypeId = DUMBBELL,
        muscleZonesSummary = "Pecho Medio",
        sets = 2,
        repsDisplay = "8-12",
        repsRaw = "8-12",
        isSpecialCondition = false,
        isCustom = false,
        slot = 2,
    )

    private companion object {
        const val ROUTINE = 1L
        const val PRESS = 31L
        const val DUMBBELL = 2L
        val BICYCLE = CardioExercise(40L, "Bicicleta Estática", "Bicicleta Estática")
    }
}
