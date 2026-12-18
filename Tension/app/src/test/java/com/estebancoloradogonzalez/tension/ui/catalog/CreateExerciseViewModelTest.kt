package com.estebancoloradogonzalez.tension.ui.catalog

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import com.estebancoloradogonzalez.tension.data.local.storage.ImageStorageHelper
import com.estebancoloradogonzalez.tension.domain.model.EquipmentType
import com.estebancoloradogonzalez.tension.domain.model.FilterOptions
import com.estebancoloradogonzalez.tension.domain.usecase.catalog.CreateAndAddExerciseToSessionUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.catalog.CreateEquipmentTypeUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.catalog.CreateExerciseUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.catalog.GetAllFilterOptionsUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.catalog.InvalidEquipmentNameException
import com.estebancoloradogonzalez.tension.domain.usecase.session.GetSessionMovementCategoryUseCase
import com.estebancoloradogonzalez.tension.domain.util.EquipmentNameError
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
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

/** HU-52 — the "Nuevo implemento" dialog of the exercise form (CA-52.05 to CA-52.07, CA-52.10). */
@OptIn(ExperimentalCoroutinesApi::class)
class CreateExerciseViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val getAllFilterOptionsUseCase: GetAllFilterOptionsUseCase = mockk()
    private val createExerciseUseCase: CreateExerciseUseCase = mockk()
    private val createAndAddExerciseToSessionUseCase: CreateAndAddExerciseToSessionUseCase = mockk()
    private val getSessionMovementCategoryUseCase: GetSessionMovementCategoryUseCase = mockk()
    private val createEquipmentTypeUseCase: CreateEquipmentTypeUseCase = mockk()
    private val imageStorageHelper: ImageStorageHelper = mockk(relaxed = true)
    private val context: Context = mockk(relaxed = true)

    private val mancuerna = EquipmentType(id = 24L, name = "Mancuerna")
    private val catalog = listOf(
        EquipmentType(id = 7L, name = "Máquina Contractor"),
        EquipmentType(id = 21L, name = "Polea"),
        mancuerna,
    )
    private val created = EquipmentType(id = 34L, name = "Máquina Glúteo Patada")

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { getAllFilterOptionsUseCase() } returns
            flowOf(FilterOptions(equipmentTypes = catalog, muscleZones = emptyList()))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.loadedViewModel(): CreateExerciseViewModel {
        val viewModel = CreateExerciseViewModel(
            getAllFilterOptionsUseCase = getAllFilterOptionsUseCase,
            createExerciseUseCase = createExerciseUseCase,
            createAndAddExerciseToSessionUseCase = createAndAddExerciseToSessionUseCase,
            getSessionMovementCategoryUseCase = getSessionMovementCategoryUseCase,
            createEquipmentTypeUseCase = createEquipmentTypeUseCase,
            imageStorageHelper = imageStorageHelper,
            context = context,
            savedStateHandle = SavedStateHandle(),
        )
        advanceUntilIdle()
        return viewModel
    }

    @Test
    fun `given the form, when pressing new equipment, then an empty dialog opens`() = runTest {
        // Given
        val viewModel = loadedViewModel()

        // When
        viewModel.onNewEquipmentClicked()

        // Then
        assertEquals(NewEquipmentDialogState(), viewModel.uiState.value.newEquipmentDialog)
    }

    @Test
    fun `given a valid name, when creating, then the dialog closes and the equipment is last and checked`() =
        runTest {
            // Given — QA-06: Mancuerna is already checked
            coEvery { createEquipmentTypeUseCase("Máquina Glúteo Patada") } returns Result.success(created)
            val viewModel = loadedViewModel()
            viewModel.onEquipmentTypeToggled(mancuerna.id)
            viewModel.onNewEquipmentClicked()
            viewModel.onNewEquipmentNameChanged("Máquina Glúteo Patada")

            // When
            viewModel.onConfirmNewEquipment()
            advanceUntilIdle()

            // Then
            val state = viewModel.uiState.value
            assertNull(state.newEquipmentDialog)
            assertEquals(catalog + created, state.equipmentTypes)
            assertEquals(setOf(mancuerna.id, created.id), state.selectedEquipmentTypeIds)
        }

    @Test
    fun `given a created equipment, when toggling it, then it can be unchecked and checked again`() = runTest {
        // Given — CA-52.05: the checkboxes keep working as before
        coEvery { createEquipmentTypeUseCase(any()) } returns Result.success(created)
        val viewModel = loadedViewModel()
        viewModel.onNewEquipmentClicked()
        viewModel.onNewEquipmentNameChanged(created.name)
        viewModel.onConfirmNewEquipment()
        advanceUntilIdle()

        // When
        viewModel.onEquipmentTypeToggled(created.id)

        // Then
        assertFalse(created.id in viewModel.uiState.value.selectedEquipmentTypeIds)
        viewModel.onEquipmentTypeToggled(created.id)
        assertTrue(created.id in viewModel.uiState.value.selectedEquipmentTypeIds)
    }

    @Test
    fun `given a creation in flight, when pressing create again, then the use case runs only once`() = runTest {
        // Given — QA-08
        val pending = CompletableDeferred<Result<EquipmentType>>()
        coEvery { createEquipmentTypeUseCase(any()) } coAnswers { pending.await() }
        val viewModel = loadedViewModel()
        viewModel.onNewEquipmentClicked()
        viewModel.onNewEquipmentNameChanged(created.name)

        // When
        viewModel.onConfirmNewEquipment()
        advanceUntilIdle()
        viewModel.onConfirmNewEquipment()
        advanceUntilIdle()
        pending.complete(Result.success(created))
        advanceUntilIdle()

        // Then
        coVerify(exactly = 1) { createEquipmentTypeUseCase(any()) }
        assertEquals(1, viewModel.uiState.value.equipmentTypes.count { it.id == created.id })
    }

    @Test
    fun `given an invalid name, when creating, then the error shows and the dialog stays open`() = runTest {
        // Given — QA-10, QA-12, QA-13
        val errors = listOf(EquipmentNameError.Blank, EquipmentNameError.TooLong, EquipmentNameError.Duplicate)
        val viewModel = loadedViewModel()

        errors.forEach { error ->
            coEvery { createEquipmentTypeUseCase(any()) } returns
                Result.failure(InvalidEquipmentNameException(error))
            viewModel.onNewEquipmentClicked()
            viewModel.onNewEquipmentNameChanged("MÁQUINA CONTRACTOR")

            // When
            viewModel.onConfirmNewEquipment()
            advanceUntilIdle()

            // Then
            val dialog = viewModel.uiState.value.newEquipmentDialog
            assertNotNull(dialog)
            assertEquals(error, dialog!!.error)
            assertFalse(dialog.isCreating)
            assertEquals(catalog, viewModel.uiState.value.equipmentTypes)
        }
    }

    @Test
    fun `given a validation message, when editing the name, then the message disappears`() = runTest {
        // Given — QA-15
        coEvery { createEquipmentTypeUseCase(any()) } returns
            Result.failure(InvalidEquipmentNameException(EquipmentNameError.Duplicate))
        val viewModel = loadedViewModel()
        viewModel.onNewEquipmentClicked()
        viewModel.onNewEquipmentNameChanged("MÁQUINA CONTRACTOR")
        viewModel.onConfirmNewEquipment()
        advanceUntilIdle()

        // When
        viewModel.onNewEquipmentNameChanged("MÁQUINA CONTRACTOR Inclinada")

        // Then
        val dialog = viewModel.uiState.value.newEquipmentDialog!!
        assertNull(dialog.error)
        assertEquals("MÁQUINA CONTRACTOR Inclinada", dialog.name)
    }

    @Test
    fun `given a storage failure, when creating, then the dialog stays open with the name to retry`() = runTest {
        // Given
        coEvery { createEquipmentTypeUseCase(any()) } returns Result.failure(IllegalStateException("disk"))
        val viewModel = loadedViewModel()
        viewModel.onNewEquipmentClicked()
        viewModel.onNewEquipmentNameChanged("Banco Romano")

        // When
        viewModel.onConfirmNewEquipment()
        advanceUntilIdle()

        // Then
        val dialog = viewModel.uiState.value.newEquipmentDialog!!
        assertTrue(dialog.storageFailed)
        assertEquals("Banco Romano", dialog.name)
        assertFalse(dialog.isCreating)
    }

    @Test
    fun `given a typed name, when cancelling the dialog, then nothing is created and the selection is kept`() =
        runTest {
            // Given — QA-21
            val viewModel = loadedViewModel()
            viewModel.onEquipmentTypeToggled(mancuerna.id)
            viewModel.onNewEquipmentClicked()
            viewModel.onNewEquipmentNameChanged("Rueda Abdominal Doble")

            // When
            viewModel.onDismissNewEquipment()
            advanceUntilIdle()

            // Then
            val state = viewModel.uiState.value
            assertNull(state.newEquipmentDialog)
            assertEquals(catalog, state.equipmentTypes)
            assertEquals(setOf(mancuerna.id), state.selectedEquipmentTypeIds)
            coVerify(exactly = 0) { createEquipmentTypeUseCase(any()) }
        }
}
