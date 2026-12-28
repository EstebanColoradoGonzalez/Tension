package com.estebancoloradogonzalez.tension.ui.catalog

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.RadioButton
import androidx.compose.ui.semantics.Role
import com.estebancoloradogonzalez.tension.domain.model.EquipmentType
import com.estebancoloradogonzalez.tension.domain.model.MovementCategory
import com.estebancoloradogonzalez.tension.domain.model.PlanCardio
import com.estebancoloradogonzalez.tension.domain.rules.CustomCardioTimeRule
import com.estebancoloradogonzalez.tension.R
import com.estebancoloradogonzalez.tension.ui.components.CardioCard
import com.estebancoloradogonzalez.tension.ui.components.CardioMenuAction
import com.estebancoloradogonzalez.tension.ui.components.EntityNameText
import com.estebancoloradogonzalez.tension.ui.components.MovementCategoryTag
import com.estebancoloradogonzalez.tension.ui.components.planCardioTimeLabelRes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanVersionDetailScreen(
    onNavigateBack: () -> Unit,
    onNavigateToExerciseDetail: (Long) -> Unit,
    viewModel: PlanVersionDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val sheetState by viewModel.sheetState.collectAsStateWithLifecycle()
    val exerciseToDelete by viewModel.deleteDialogState.collectAsStateWithLifecycle()
    val editState by viewModel.editState.collectAsStateWithLifecycle()
    val addAlternativeState by viewModel.addAlternativeState.collectAsStateWithLifecycle()
    val userMessage by viewModel.userMessage.collectAsStateWithLifecycle()
    val cardioTimeState by viewModel.cardioTimeState.collectAsStateWithLifecycle()
    val isCardioRemovalAsked by viewModel.isCardioRemovalAsked.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val cardioUpdateError = stringResource(R.string.cardio_update_error)

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                PlanVersionDetailEvent.CardioUpdateFailed -> snackbarHostState.showSnackbar(cardioUpdateError)
            }
        }
    }

    LaunchedEffect(userMessage) {
        userMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onUserMessageShown()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    EntityNameText(
                        text = if (uiState.routineName.isNotBlank()) {
                            stringResource(
                                R.string.plan_version_title_format,
                                uiState.routineName,
                                uiState.versionNumber,
                            )
                        } else {
                            ""
                        },
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.navigate_back),
                        )
                    }
                },
                actions = {
                    // La categoría de la rutina gobierna qué se puede asignar (CA-46.12).
                    uiState.movementCategory?.let {
                        MovementCategoryTag(category = it, modifier = Modifier.padding(end = 16.dp))
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                ),
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = viewModel::onFabClick,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.fab_assign_exercise),
                    modifier = Modifier.size(24.dp),
                )
            }
        },
    ) { innerPadding ->
        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    Text(
                        text = stringResource(
                            R.string.plan_exercise_count_subtitle,
                            uiState.exercises.size,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(
                            start = 16.dp,
                            top = 8.dp,
                            bottom = 16.dp,
                        ),
                    )

                    if (uiState.exercises.isEmpty() && uiState.cardio == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.no_exercises_assigned),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        PlanExerciseList(
                            exercises = uiState.exercises,
                            cardio = uiState.cardio,
                            onExerciseClick = onNavigateToExerciseDetail,
                            onDeleteClick = viewModel::onDeleteExercise,
                            onEditClick = viewModel::onEditExercise,
                            onEditAlternativeClick = viewModel::onEditAlternative,
                            onAddAlternativeClick = viewModel::onAddAlternativeClick,
                            onEditCardioTime = viewModel::onEditCardioTime,
                            onResetCardioTime = viewModel::onResetCardioTime,
                            onRemoveCardio = viewModel::onRemoveCardioRequested,
                        )
                    }
                }
            }
        }
    }

    // Delete confirmation dialog
    exerciseToDelete?.let { exercise ->
        val displayName = slotDisplayName(exercise)
        AlertDialog(
            onDismissRequest = viewModel::onDismissDeleteDialog,
            title = { Text(stringResource(R.string.unassign_dialog_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.unassign_dialog_message,
                        displayName,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = viewModel::onConfirmDelete,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text(stringResource(R.string.unassign_dialog_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::onDismissDeleteDialog) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    // Assign exercise bottom sheet
    if (sheetState.isVisible) {
        AssignExerciseSheet(
            sheetState = sheetState,
            onDismiss = viewModel::onDismissSheet,
            onExerciseSelected = viewModel::onExerciseSelected,
            onCardioChosen = viewModel::onCardioChosen,
            onSetsChanged = viewModel::onSetsChanged,
            onRepsSelected = viewModel::onRepsSelected,
            onSuggestedEquipmentSelected = viewModel::onSuggestedEquipmentSelected,
            onConfirmAssign = viewModel::onConfirmAssign,
        )
    }

    // Edit plan assignment dialog
    if (editState.isVisible) {
        EditPlanAssignmentDialog(
            state = editState,
            onSetsChanged = viewModel::onEditSetsChanged,
            onRepsSelected = viewModel::onEditRepsSelected,
            onSuggestedEquipmentSelected = viewModel::onEditSuggestedEquipmentSelected,
            onConfirm = viewModel::onConfirmEdit,
            onDismiss = viewModel::onDismissEdit,
        )
    }

    // Add alternative to slot bottom sheet
    if (addAlternativeState.isVisible) {
        AddAlternativeSheet(
            state = addAlternativeState,
            onDismiss = viewModel::onDismissAddAlternative,
            onExerciseSelected = viewModel::onAlternativeExerciseSelected,
            onSuggestedEquipmentSelected = viewModel::onAlternativeSuggestedEquipmentSelected,
            onConfirm = viewModel::onConfirmAddAlternative,
        )
    }

    cardioTimeState?.let { state ->
        CardioTimeDialog(
            state = state,
            onDecrease = viewModel::onDecreaseCardioTime,
            onIncrease = viewModel::onIncreaseCardioTime,
            onReset = viewModel::onResetCardioTime,
            onSave = viewModel::onSaveCardioTime,
            onDismiss = viewModel::onDismissCardioTime,
        )
    }

    if (isCardioRemovalAsked) {
        RemoveCardioDialog(
            onConfirm = viewModel::onRemoveCardioConfirmed,
            onDismiss = viewModel::onRemoveCardioDismissed,
        )
    }
}

/** The time the executant sets, from 5 to 60 minutes in steps of 5 (HU-57, CA-57.01). */
@Composable
private fun CardioTimeDialog(
    state: CardioTimeDialogState,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    onReset: () -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.cardio_time_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDecrease, enabled = state.canDecrease) {
                        Icon(
                            imageVector = Icons.Filled.Remove,
                            contentDescription = stringResource(R.string.cardio_time_decrease),
                        )
                    }
                    Text(
                        text = stringResource(R.string.cardio_minutes, state.minutes),
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    IconButton(onClick = onIncrease, enabled = state.canIncrease) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.cardio_time_increase),
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.cardio_time_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (state.canReturnToAutomatic) {
                    TextButton(onClick = onReset, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.cardio_reset_time))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onSave) { Text(stringResource(R.string.save_button)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

/** Taking it out loses its automatic time for good, so it says so before (HU-57, CA-57.07). */
@Composable
private fun RemoveCardioDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.cardio_remove_title)) },
        text = {
            Text(stringResource(R.string.cardio_remove_message, CustomCardioTimeRule.DEFAULT_MINUTES))
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.error,
                ),
            ) {
                Text(stringResource(R.string.cardio_remove_from_plan))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun PlanExerciseList(
    exercises: List<PlanExerciseItem>,
    cardio: PlanCardio?,
    onExerciseClick: (Long) -> Unit,
    onDeleteClick: (PlanExerciseItem) -> Unit,
    onEditClick: (PlanExerciseItem) -> Unit,
    onEditAlternativeClick: (PlanExerciseItem, PlanAlternativeItem) -> Unit,
    onAddAlternativeClick: (PlanExerciseItem) -> Unit,
    onEditCardioTime: (PlanCardio) -> Unit,
    onResetCardioTime: () -> Unit,
    onRemoveCardio: () -> Unit,
) {
    LazyColumn {
        itemsIndexed(exercises) { index, exercise ->
            val headline = slotDisplayName(exercise)
            ListItem(
                headlineContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = headline,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (exercise.isCustom) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                            ) {
                                Text(
                                    text = stringResource(R.string.badge_custom),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        if (exercise.isBodyweight) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    text = stringResource(R.string.exercise_outside_gym),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                },
                supportingContent = {
                    Column {
                        Text(
                            text = "${exercise.muscleZonesSummary} · ${exercise.equipmentSummary}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(
                                R.string.prescription_format,
                                exercise.sets,
                                exercise.repsDisplay,
                            ),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontStyle = if (exercise.isSpecialCondition) FontStyle.Italic else FontStyle.Normal,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        // Un renglón por sugerencia. En un puesto dual son varios, porque
                        // cada ejercicio lleva la suya (CA-41.05).
                        SuggestedEquipmentLine(
                            exerciseName = exercise.name,
                            equipmentName = exercise.suggestedEquipmentName,
                            showExerciseName = exercise.alternatives.isNotEmpty(),
                            onClick = { onEditClick(exercise) },
                        )
                        exercise.alternatives.forEach { alternative ->
                            SuggestedEquipmentLine(
                                exerciseName = alternative.name,
                                equipmentName = alternative.suggestedEquipmentName,
                                showExerciseName = true,
                                onClick = { onEditAlternativeClick(exercise, alternative) },
                            )
                        }
                    }
                },
                trailingContent = {
                    Row {
                        IconButton(onClick = { onAddAlternativeClick(exercise) }) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = stringResource(R.string.add_alternative_description),
                                tint = MaterialTheme.colorScheme.secondary,
                            )
                        }
                        IconButton(onClick = { onEditClick(exercise) }) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Editar",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        IconButton(onClick = { onDeleteClick(exercise) }) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = stringResource(R.string.unassign_dialog_title),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
                modifier = Modifier.clickable { onExerciseClick(exercise.exerciseId) },
            )
            if (index < exercises.lastIndex) {
                HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
        // Always last: it cannot be moved before the weights (HU-57, CA-57.12). The bottom space
        // keeps it clear of the floating button.
        cardio?.let { planCardio ->
            item {
                CardioCard(
                    prescription = planCardio.prescription,
                    isWaitingForFullPace = !planCardio.isAvailable,
                    note = planCardioTimeLabelRes(planCardio)?.let { stringResource(it) },
                    menuActions = planCardioActions(
                        cardio = planCardio,
                        onEditTime = { onEditCardioTime(planCardio) },
                        onResetTime = onResetCardioTime,
                        onRemove = onRemoveCardio,
                    ),
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 88.dp),
                )
            }
        }
    }
}

/** Going back to the automatic time only shows up when there is one (HU-57, CA-57.04, CA-57.05). */
@Composable
private fun planCardioActions(
    cardio: PlanCardio,
    onEditTime: () -> Unit,
    onResetTime: () -> Unit,
    onRemove: () -> Unit,
): List<CardioMenuAction> = listOfNotNull(
    CardioMenuAction(label = stringResource(R.string.cardio_edit_time), onClick = onEditTime),
    if (cardio.canReturnToAutomatic) {
        CardioMenuAction(label = stringResource(R.string.cardio_reset_time), onClick = onResetTime)
    } else {
        null
    },
    CardioMenuAction(label = stringResource(R.string.cardio_remove_from_plan), onClick = onRemove),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssignExerciseSheet(
    sheetState: AssignExerciseSheetState,
    onDismiss: () -> Unit,
    onExerciseSelected: (Long) -> Unit,
    onCardioChosen: (Long) -> Unit,
    onSetsChanged: (String) -> Unit,
    onRepsSelected: (String) -> Unit,
    onSuggestedEquipmentSelected: (Long) -> Unit,
    onConfirmAssign: () -> Unit,
) {
    val bottomSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = bottomSheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp),
        ) {
            Text(
                text = stringResource(R.string.assign_exercise_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 16.dp),
            )

            if (sheetState.isEmpty) {
                Text(
                    text = stringResource(R.string.assign_exercise_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            } else {
                if (sheetState.selectedExerciseId == null) {
                    // Step 1: Select exercise
                    LazyColumn(
                        modifier = Modifier.height(300.dp),
                    ) {
                        itemsIndexed(sheetState.availableExercises) { index, exercise ->
                            ListItem(
                                headlineContent = {
                                    EntityNameText(
                                        text = exercise.name,
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                },
                                supportingContent = {
                                    Text(
                                        text = "${exercise.muscleZonesSummary} · ${exercise.equipmentSummary}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                modifier = Modifier.clickable {
                                    onExerciseSelected(exercise.id)
                                },
                            )
                            if (index < sheetState.availableExercises.lastIndex) {
                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                )
                            }
                        }
                        // The bicycle, whatever the category of the routine (HU-57, CA-57.05).
                        items(sheetState.availableCardio) { cardio ->
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                            )
                            ListItem(
                                headlineContent = {
                                    EntityNameText(
                                        text = cardio.name,
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                },
                                supportingContent = {
                                    Text(
                                        text = cardio.equipmentSummary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                },
                                trailingContent = { MovementCategoryTag(category = MovementCategory.CARDIO) },
                                modifier = Modifier.clickable(enabled = !sheetState.isAssigning) {
                                    onCardioChosen(cardio.exerciseId)
                                },
                            )
                        }
                    }
                } else {
                    // Step 2: Configure sets & reps
                    val selectedExercise = sheetState.availableExercises.find {
                        it.id == sheetState.selectedExerciseId
                    }

                    selectedExercise?.let { exercise ->
                        EntityNameText(
                            text = exercise.name,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(bottom = 16.dp),
                        )
                    }

                    OutlinedTextField(
                        value = sheetState.sets,
                        onValueChange = onSetsChanged,
                        label = { Text(stringResource(R.string.sets_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = stringResource(R.string.reps_label),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RepsOption(
                            text = "8-12 reps",
                            selected = sheetState.reps == "8-12",
                            onClick = { onRepsSelected("8-12") },
                            modifier = Modifier.weight(1f),
                        )
                        RepsOption(
                            text = "Al fallo",
                            selected = sheetState.reps == "TO_TECHNICAL_FAILURE",
                            onClick = { onRepsSelected("TO_TECHNICAL_FAILURE") },
                            modifier = Modifier.weight(1f),
                        )
                        RepsOption(
                            text = "30\u201345 seg",
                            selected = sheetState.reps == "30-45_SEC",
                            onClick = { onRepsSelected("30-45_SEC") },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    SuggestedEquipmentSelector(
                        options = sheetState.equipmentOptionsForSelection,
                        selectedId = sheetState.selectedSuggestedEquipmentId,
                        onSelected = onSuggestedEquipmentSelected,
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    FilledTonalButton(
                        onClick = onConfirmAssign,
                        // Sin sugerencia no se persiste la asignación (CA-41.08).
                        enabled = sheetState.canAssign &&
                            (sheetState.sets.toIntOrNull() ?: 0) > 0,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.assign_button))
                    }
                }
            }
        }
    }
}

@Composable
private fun EditPlanAssignmentDialog(
    state: EditPlanAssignmentState,
    onSetsChanged: (Int) -> Unit,
    onRepsSelected: (String) -> Unit,
    onSuggestedEquipmentSelected: (Long) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_assignment_title)) },
        text = {
            Column {
                EntityNameText(
                    text = state.exerciseName,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 16.dp),
                )

                Text(
                    text = stringResource(R.string.sets_label),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(bottom = 8.dp),
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (s in 1..10) {
                        val isSelected = s == state.sets
                        Surface(
                            onClick = { onSetsChanged(s) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$s",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(R.string.reps_label),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(bottom = 8.dp),
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RepsOption(
                        text = "8-12 reps",
                        selected = state.reps == "8-12",
                        onClick = { onRepsSelected("8-12") },
                        modifier = Modifier.weight(1f),
                    )
                    RepsOption(
                        text = "Al fallo",
                        selected = state.reps == "TO_TECHNICAL_FAILURE",
                        onClick = { onRepsSelected("TO_TECHNICAL_FAILURE") },
                        modifier = Modifier.weight(1f),
                    )
                    RepsOption(
                        text = "30\u201345 seg",
                        selected = state.reps == "30-45_SEC",
                        onClick = { onRepsSelected("30-45_SEC") },
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                SuggestedEquipmentSelector(
                    options = state.equipmentOptions,
                    selectedId = state.suggestedEquipmentTypeId,
                    onSelected = onSuggestedEquipmentSelected,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = !state.isSaving,
            ) {
                Text(stringResource(R.string.save_button))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
private fun RepsOption(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        modifier = modifier.height(48.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize(),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddAlternativeSheet(
    state: AddAlternativeSheetState,
    onDismiss: () -> Unit,
    onExerciseSelected: (Long) -> Unit,
    onSuggestedEquipmentSelected: (Long) -> Unit,
    onConfirm: () -> Unit,
) {
    val bottomSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = bottomSheetState,
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(
                text = stringResource(R.string.add_alternative_title, state.slotName),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            Text(
                text = stringResource(R.string.add_alternative_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 16.dp),
            )
            if (state.availableExercises.isEmpty()) {
                Text(
                    text = stringResource(R.string.assign_exercise_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            } else {
                LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                    items(state.availableExercises) { exercise ->
                        ListItem(
                            headlineContent = { Text(exercise.name) },
                            supportingContent = {
                                Text("${exercise.muscleZonesSummary} · ${exercise.equipmentSummary}")
                            },
                            modifier = Modifier.clickable { onExerciseSelected(exercise.id) },
                            colors = androidx.compose.material3.ListItemDefaults.colors(
                                containerColor = if (state.selectedExerciseId == exercise.id) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                            ),
                        )
                    }
                }
            }
            SuggestedEquipmentSelector(
                options = state.equipmentOptionsForSelection,
                selectedId = state.selectedSuggestedEquipmentId,
                onSelected = onSuggestedEquipmentSelected,
                modifier = Modifier.padding(vertical = 16.dp),
            )

            FilledTonalButton(
                onClick = onConfirm,
                enabled = state.canAssign,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
            ) {
                Text(stringResource(R.string.add_alternative_button))
            }
        }
    }
}

/**
 * Nombre del puesto: el del ejercicio, o los del puesto dual unidos por «ó».
 *
 * El puesto dual se presenta como una entrada y no como dos porque es **un** puesto de la
 * sesión: el ejecutante hace uno de los dos, no los dos.
 */
private fun slotDisplayName(exercise: PlanExerciseItem): String =
    if (exercise.alternatives.isEmpty()) {
        exercise.name
    } else {
        (listOf(exercise.name) + exercise.alternatives.map { it.name }).joinToString(" ó ")
    }

/**
 * Renglón del implemento sugerido para un ejercicio del puesto.
 *
 * Cuando el puesto es dual el renglón antepone el nombre del ejercicio, porque si no dos
 * implementos distintos quedarían sin dueño visible.
 */
@Composable
private fun SuggestedEquipmentLine(
    exerciseName: String,
    equipmentName: String,
    showExerciseName: Boolean,
    onClick: () -> Unit,
) {
    Text(
        text = if (showExerciseName) {
            "$exerciseName · $equipmentName"
        } else {
            equipmentName
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .heightIn(min = 32.dp)
            .clickable(onClick = onClick)
            .wrapContentHeight(Alignment.CenterVertically),
    )
}

/**
 * Selector del implemento sugerido, acotado a las opciones del ejercicio (CA-41.08).
 *
 * Radio y no desplegable: las listas son de tres o cuatro implementos y el punto de la CA
 * es que se vea **qué se puede elegir y qué no**. Un desplegable esconde justamente eso.
 *
 * Con [options] vacío no se pinta nada: es el estado previo a elegir ejercicio, no un
 * ejercicio sin implementos — eso último no existe desde HU-39.
 */
@Composable
private fun SuggestedEquipmentSelector(
    options: List<EquipmentType>,
    selectedId: Long?,
    onSelected: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (options.isEmpty()) return
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.plan_suggested_equipment_label),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        options.forEach { option ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .selectable(
                        selected = option.id == selectedId,
                        onClick = { onSelected(option.id) },
                        role = Role.RadioButton,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = option.id == selectedId,
                    // La fila entera es el área de toque; el radio no la duplica.
                    onClick = null,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = option.name, style = MaterialTheme.typography.bodyMedium)
            }
        }
        Text(
            text = stringResource(R.string.plan_suggested_equipment_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}
