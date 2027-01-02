package com.estebancoloradogonzalez.tension.ui.session

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.estebancoloradogonzalez.tension.R
import com.estebancoloradogonzalez.tension.domain.model.CardioProgress
import com.estebancoloradogonzalez.tension.domain.model.ExerciseSessionStatus
import com.estebancoloradogonzalez.tension.domain.model.MovementCategory
import com.estebancoloradogonzalez.tension.domain.model.SessionCardio
import com.estebancoloradogonzalez.tension.domain.util.CardioTimeFormatter
import com.estebancoloradogonzalez.tension.ui.components.CardioCard
import com.estebancoloradogonzalez.tension.ui.components.CardioMenuAction
import com.estebancoloradogonzalez.tension.ui.components.EntityNameText
import com.estebancoloradogonzalez.tension.ui.components.MovementCategoryTag
import com.estebancoloradogonzalez.tension.ui.components.cardioRemovalBlockRes
import com.estebancoloradogonzalez.tension.ui.components.rangeSignalHint
import com.estebancoloradogonzalez.tension.ui.session.components.AddExerciseSheet
import kotlinx.coroutines.launch

@Composable
fun ActiveSessionScreen(
    onNavigateToRegisterSet: (Long) -> Unit,
    /** Opens the set form in correction mode (HU-47). */
    onNavigateToCorrectSet: (Long) -> Unit,
    onNavigateToExerciseDetail: (Long) -> Unit,
    /** Opens the countdown of the bicycle of this session (HU-55). */
    onNavigateToCardio: (Long) -> Unit,
    onNavigateToSessionSummary: (Long) -> Unit,
    onNavigateToCreateExercise: (Long) -> Unit,
    onNavigateToHome: () -> Unit,
    sessionId: Long,
    /**
     * Aviso en directo de la serie recién registrada (HU-46, CA-46.05), devuelto por la
     * pantalla de registro al volver. Se muestra en el `Snackbar`: no bloquea nada.
     */
    setNotice: String? = null,
    onSetNoticeShown: () -> Unit = {},
    viewModel: ActiveSessionViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val alternativeSelectionState by viewModel.alternativeSelectionState.collectAsStateWithLifecycle()
    val addExerciseSheetState by viewModel.addExerciseSheetState.collectAsStateWithLifecycle()
    val withdrawDialogState by viewModel.withdrawDialogState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val noticeScope = rememberCoroutineScope()
    val cardioUpdateError = stringResource(R.string.cardio_update_error)

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                ActiveSessionEvent.CardioUpdateFailed -> snackbarHostState.showSnackbar(cardioUpdateError)
            }
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.dismissError()
        }
    }

    // Consuming the notice changes the key of this effect and cancels it, so the snackbar runs in
    // the scope of the screen: inside the effect it was dismissed before being seen (CA-60.03).
    LaunchedEffect(setNotice) {
        setNotice?.let { notice ->
            onSetNoticeShown()
            noticeScope.launch { snackbarHostState.showSnackbar(notice) }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.navigateToSessionSummary.collect { sessionId ->
            onNavigateToSessionSummary(sessionId)
        }
    }

    BackHandler {
        viewModel.onCloseSessionRequested()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            SessionTopBar(
                routineName = uiState.routineName,
                versionNumber = uiState.versionNumber,
                movementCategory = uiState.movementCategory,
            )

            ProgressBar(
                completedCount = uiState.completedCount,
                totalCount = uiState.totalCount,
                progress = uiState.progress,
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item { Spacer(modifier = Modifier.height(8.dp)) }

                items(uiState.exercises, key = { it.sessionExerciseId }) { exercise ->
                    ExerciseRow(
                        exercise = exercise,
                        onRegister = { onNavigateToRegisterSet(exercise.sessionExerciseId) },
                        onCorrect = { onNavigateToCorrectSet(exercise.sessionExerciseId) },
                        onViewDetail = { exercise.exerciseId?.let { onNavigateToExerciseDetail(it) } },
                        onFinalize = { viewModel.onFinalizeExercise(exercise.sessionExerciseId) },
                        onSelectAlternative = { viewModel.onSelectAlternative(exercise) },
                        onWithdraw = { viewModel.onWithdrawRequested(exercise) },
                    )
                }

                // Always last among the exercises, and not blocked before finishing the weights:
                // the order is a recommendation (HU-55, CA-55.03, RN-1).
                uiState.cardio?.let { progress ->
                    item {
                        CardioCard(
                            prescription = progress.cardio.prescription,
                            statusText = cardioStatusText(progress),
                            isDone = progress.cardio.isDone,
                            note = stringResource(R.string.cardio_session_only)
                                .takeIf { progress.cardio.isSessionOnly },
                            menuActions = sessionCardioActions(
                                cardio = progress.cardio,
                                onRemove = viewModel::onRemoveCardio,
                            ),
                            onClick = { onNavigateToCardio(sessionId) },
                        )
                    }
                }

                // El boton va al FINAL de la lista, tras el ultimo ejercicio: su posicion
                // refuerza que el anadido entra al final y fuera de los puestos (CA-43.01).
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { viewModel.onAddExerciseRequested() },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !uiState.isClosing,
                    ) {
                        Text(text = stringResource(R.string.session_add_exercise))
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    OutlinedButton(
                        onClick = { viewModel.onCloseSessionRequested() },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !uiState.isClosing,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.primary,
                        ),
                        border = ButtonDefaults.outlinedButtonBorder(enabled = !uiState.isClosing).copy(
                            brush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
                        ),
                    ) {
                        Text(
                            text = stringResource(R.string.session_close),
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }

        uiState.cardioSecondsToSave?.let { elapsedSeconds ->
            CardioRunningDialog(
                elapsedSeconds = elapsedSeconds,
                canSave = uiState.canSaveCardio,
                onConfirm = viewModel::onCardioCloseConfirmed,
                onKeepGoing = viewModel::onCardioCloseDismissed,
            )
        }

        if (uiState.showCloseDialog) {
            CloseSessionDialog(
                isAllCompleted = uiState.isAllCompleted,
                incompleteCount = uiState.incompleteCount,
                canClose = uiState.hasAnySetRegistered,
                isClosing = uiState.isClosing,
                onConfirm = { viewModel.onCloseSessionConfirmed() },
                onDismiss = { viewModel.onCloseDialogDismissed() },
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }

    if (withdrawDialogState.isVisible) {
        WithdrawExerciseDialog(
            state = withdrawDialogState,
            onConfirm = viewModel::onWithdrawConfirmed,
            onDismiss = viewModel::onDismissWithdrawDialog,
        )
    }

    if (addExerciseSheetState.isVisible) {
        AddExerciseSheet(
            state = addExerciseSheetState,
            onQueryChanged = viewModel::onAddQueryChanged,
            onExerciseChosen = viewModel::onExerciseChosen,
            onCardioChosen = viewModel::onCardioChosen,
            onCreateNew = {
                viewModel.onDismissAddExercise()
                onNavigateToCreateExercise(sessionId)
            },
            onDismiss = viewModel::onDismissAddExercise,
        )
    }

    // Alternative selection bottom sheet
    if (alternativeSelectionState.isVisible) {
        AlternativeSelectionSheet(
            state = alternativeSelectionState,
            onDismiss = viewModel::onDismissAlternativeSelection,
            onAlternativeSelected = viewModel::onAlternativeSelected,
            onConfirm = viewModel::onConfirmAlternativeSelection,
        )
    }
}

/** Only the bicycle added today can be taken out; the one of the plan has no menu (CA-57.06). */
@Composable
private fun sessionCardioActions(
    cardio: SessionCardio,
    onRemove: () -> Unit,
): List<CardioMenuAction> = if (cardio.isSessionOnly) {
    listOf(
        CardioMenuAction(
            label = stringResource(R.string.cardio_remove_from_session),
            blockReason = cardioRemovalBlockRes(cardio)?.let { stringResource(it) },
            onClick = onRemove,
        ),
    )
} else {
    emptyList()
}

/** How the bicycle is going. Null while it has not started. */
@Composable
private fun cardioStatusText(progress: CardioProgress): String? {
    val performedSeconds = progress.cardio.performedSeconds
    return when {
        performedSeconds != null -> stringResource(
            R.string.cardio_done,
            CardioTimeFormatter.elapsed(performedSeconds),
            CardioTimeFormatter.elapsed(progress.cardio.prescription.plannedSeconds),
        )
        progress.cardio.isRunning -> stringResource(
            R.string.cardio_running,
            CardioTimeFormatter.remaining(progress.remainingSeconds),
        )
        else -> null
    }
}

/** Closing with the countdown running: what to do with those minutes first (HU-55, CA-55.10). */
@Composable
private fun CardioRunningDialog(
    elapsedSeconds: Int,
    canSave: Boolean,
    onConfirm: () -> Unit,
    onKeepGoing: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onKeepGoing,
        title = { Text(text = stringResource(R.string.cardio_close_title)) },
        text = {
            Text(
                text = if (canSave) {
                    stringResource(R.string.cardio_close_message)
                } else {
                    stringResource(R.string.cardio_close_message_short)
                },
            )
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text(
                    text = if (canSave) {
                        stringResource(R.string.cardio_save_time, CardioTimeFormatter.elapsed(elapsedSeconds))
                    } else {
                        stringResource(R.string.cardio_close_discard)
                    },
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onKeepGoing) { Text(text = stringResource(R.string.cardio_keep_going)) }
        },
    )
}

@Composable
private fun SessionTopBar(
    routineName: String,
    versionNumber: Int,
    movementCategory: MovementCategory?,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            EntityNameText(
                text = stringResource(R.string.session_routine_version_format, routineName, versionNumber),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f, fill = false),
            )
            // La categoría del día, que acota lo que se puede añadir (CA-46.09).
            movementCategory?.let { MovementCategoryTag(category = it) }
        }
        Text(
            text = stringResource(R.string.session_active_label),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ProgressBar(
    completedCount: Int,
    totalCount: Int,
    progress: Float,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Text(
            text = stringResource(R.string.session_progress_format, completedCount, totalCount),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            strokeCap = StrokeCap.Round,
        )
        Text(
            text = "${(progress * 100).toInt()}%",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
        )
    }
}

@Composable
private fun ExerciseRow(
    exercise: ExerciseUiItem,
    onRegister: () -> Unit,
    onCorrect: () -> Unit,
    onViewDetail: () -> Unit,
    onFinalize: () -> Unit,
    onSelectAlternative: () -> Unit,
    onWithdraw: () -> Unit,
) {
    val isDark = isSystemInDarkTheme()
    when {
        exercise.status == ExerciseSessionStatus.NOT_STARTED -> NotStartedExerciseRow(
            exercise = exercise,
            onRegister = onRegister,
            onViewDetail = onViewDetail,
            onSelectAlternative = onSelectAlternative,
            onWithdraw = onWithdraw,
        )
        exercise.status == ExerciseSessionStatus.IN_PROGRESS -> InProgressExerciseRow(
            exercise = exercise,
            isDark = isDark,
            onRegister = onRegister,
            onCorrect = onCorrect,
            onFinalize = onFinalize,
            onViewDetail = onViewDetail,
            onWithdraw = onWithdraw,
        )
        else -> CompletedExerciseRow(
            exercise = exercise,
            isDark = isDark,
            onRegister = onRegister,
            onCorrect = onCorrect,
            onViewDetail = onViewDetail,
            onWithdraw = onWithdraw,
        )
    }
}

/**
 * El menu contextual del ejercicio, con la unica accion que HU-43 anade (CA-43.04).
 *
 * Vive junto al ejercicio que va a desaparecer y no en un modo de edicion ni en la barra
 * superior: asi no hay que elegir el objetivo en una segunda lista, ni entrar y salir de un
 * modo. Cuando la accion no se puede ejecutar **se muestra con su causa** en lugar de
 * ocultarse; decirlo antes de tocar es lo que convierte la restriccion en explicacion.
 */
@Composable
private fun ExerciseOverflowMenu(
    exercise: ExerciseUiItem,
    onWithdraw: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = stringResource(R.string.session_exercise_menu),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            val blockReason = exercise.withdrawalBlockReason
            DropdownMenuItem(
                enabled = blockReason == null,
                text = {
                    Column {
                        Text(text = stringResource(R.string.session_withdraw))
                        if (blockReason != null) {
                            Text(
                                text = blockReason,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                onClick = {
                    expanded = false
                    onWithdraw()
                },
            )
        }
    }
}

/**
 * The action that corrects the last registered set (HU-47, CA-47.01).
 *
 * It sits under the exercise name, as a sub-action of its card, and not in the menu: the
 * correction is for the mistake noticed **right then**, so it must be visible without
 * searching for it. Only the exercise owning the last set of the session draws it, so it never
 * shows on two cards at once (CA-47.07). Icon plus text: it does not rely on color.
 */
@Composable
private fun CorrectLastSetAction(onCorrect: () -> Unit) {
    val description = stringResource(R.string.session_correct_set_description)
    TextButton(
        onClick = onCorrect,
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .semantics { contentDescription = description },
    ) {
        Icon(
            imageVector = Icons.Filled.Edit,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.session_correct_set),
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

/** Marca del ejercicio anadido: la lista distingue lo que trajo el plan de lo que no. */
@Composable
private fun AddedToSessionBadge() {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        modifier = Modifier.padding(top = 2.dp),
    ) {
        Text(
            text = stringResource(R.string.session_exercise_added_badge),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun WithdrawExerciseDialog(
    state: WithdrawDialogState,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = stringResource(R.string.session_withdraw_dialog_title, state.exerciseName))
        },
        text = {
            Text(
                text = if (state.isExtra) {
                    stringResource(R.string.session_withdraw_dialog_message_extra)
                } else {
                    stringResource(R.string.session_withdraw_dialog_message)
                },
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = stringResource(R.string.session_withdraw_dialog_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.session_withdraw_dialog_cancel))
            }
        },
    )
}

@Composable
private fun NotStartedExerciseRow(
    exercise: ExerciseUiItem,
    onRegister: () -> Unit,
    onViewDetail: () -> Unit,
    onSelectAlternative: () -> Unit,
    onWithdraw: () -> Unit,
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.background,
        ),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            StatusIndicator(color = Color(0xFF857370))

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                EntityNameText(
                    text = exercise.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (exercise.isBodyweight) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.padding(top = 2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.exercise_outside_gym),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(
                                horizontal = 6.dp,
                                vertical = 2.dp,
                            ),
                        )
                    }
                }
                if (exercise.isExtra) {
                    AddedToSessionBadge()
                }
                Text(
                    text = exercise.statusDisplayText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LoadText(exercise = exercise)

                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = onRegister,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    ) {
                        Text(
                            text = stringResource(R.string.session_register_set),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    if (exercise.hasAlternatives) {
                        IconButton(
                            onClick = onSelectAlternative,
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SwapHoriz,
                                contentDescription = stringResource(R.string.select_exercise_for_slot),
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                    IconButton(
                        onClick = onViewDetail,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoCamera,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    ExerciseOverflowMenu(exercise = exercise, onWithdraw = onWithdraw)
                }
            }
        }
    }
}

@Composable
private fun InProgressExerciseRow(
    exercise: ExerciseUiItem,
    isDark: Boolean,
    onRegister: () -> Unit,
    onCorrect: () -> Unit,
    onFinalize: () -> Unit,
    onViewDetail: () -> Unit,
    onWithdraw: () -> Unit,
) {
    val bgColor = if (isDark) Color(0xFF1A2733) else Color(0xFFE3F2FD)
    val indicatorColor = if (isDark) Color(0xFF64B5F6) else Color(0xFF1565C0)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            StatusIndicator(color = indicatorColor)

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                EntityNameText(
                    text = exercise.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (exercise.isBodyweight) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.padding(top = 2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.exercise_outside_gym),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(
                                horizontal = 6.dp,
                                vertical = 2.dp,
                            ),
                        )
                    }
                }
                if (exercise.isExtra) {
                    AddedToSessionBadge()
                }
                Text(
                    text = exercise.statusDisplayText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LoadText(exercise = exercise)

                if (exercise.canCorrect) {
                    CorrectLastSetAction(onCorrect = onCorrect)
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val isExtraSet = exercise.completedSets >= exercise.sets
                    Button(
                        onClick = onRegister,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Text(
                            text = if (isExtraSet) {
                                stringResource(R.string.session_extra_set)
                            } else {
                                stringResource(R.string.session_register_set)
                            },
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    FilledTonalButton(
                        onClick = onFinalize,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.session_finalize),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    IconButton(
                        onClick = onViewDetail,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoCamera,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    ExerciseOverflowMenu(exercise = exercise, onWithdraw = onWithdraw)
                }
            }
        }
    }
}

@Composable
private fun CompletedExerciseRow(
    exercise: ExerciseUiItem,
    isDark: Boolean,
    onRegister: () -> Unit,
    onCorrect: () -> Unit,
    onViewDetail: () -> Unit,
    onWithdraw: () -> Unit,
) {
    val bgColor = if (isDark) Color(0xFF1A2E1A) else Color(0xFFE8F5E9)
    val indicatorColor = if (isDark) Color(0xFF81C784) else Color(0xFF2E7D32)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .alpha(0.7f),
            verticalAlignment = Alignment.Top,
        ) {
            StatusIndicator(color = indicatorColor)

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                EntityNameText(
                    text = exercise.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (exercise.isBodyweight) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.padding(top = 2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.exercise_outside_gym),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(
                                horizontal = 6.dp,
                                vertical = 2.dp,
                            ),
                        )
                    }
                }
                if (exercise.isExtra) {
                    AddedToSessionBadge()
                }
                Text(
                    text = exercise.statusDisplayText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (exercise.canCorrect) {
                    CorrectLastSetAction(onCorrect = onCorrect)
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onRegister,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.session_extra_set),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    IconButton(
                        onClick = onViewDetail,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoCamera,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    ExerciseOverflowMenu(exercise = exercise, onWithdraw = onWithdraw)
                }
            }
        }
    }
}

@Composable
private fun StatusIndicator(color: Color) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .background(color = color, shape = CircleShape),
    )
}

@Composable
private fun LoadText(exercise: ExerciseUiItem) {
    val isNoHistory = !exercise.isBodyweight && !exercise.isIsometric &&
        exercise.lastWeightKg == null

    val textColor = if (isNoHistory || exercise.isBodyweight || exercise.isIsometric) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Text(
        text = exercise.loadDisplayText,
        style = MaterialTheme.typography.bodyMedium.copy(
            fontStyle = if (isNoHistory) FontStyle.Italic else FontStyle.Normal,
        ),
        color = textColor,
    )
    // The indication of the same pair as the weight, on its own line (HU-54, CA-54.01).
    exercise.rangeSignal?.let { rangeSignalHint(it) }?.let { hint ->
        Text(
            text = hint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CloseSessionDialog(
    isAllCompleted: Boolean,
    incompleteCount: Int,
    canClose: Boolean,
    isClosing: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = if (!isAllCompleted) {
            {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(24.dp),
                )
            }
        } else {
            null
        },
        title = { Text(text = stringResource(R.string.session_close_title)) },
        text = {
            Text(
                text = when {
                    !canClose -> stringResource(R.string.session_close_needs_sets)
                    isAllCompleted -> stringResource(R.string.session_close_complete_message)
                    else -> stringResource(
                        R.string.session_close_incomplete_message,
                        incompleteCount,
                    )
                },
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isClosing && canClose,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isAllCompleted) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                ),
            ) {
                if (isClosing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(
                        text = if (isAllCompleted) {
                            stringResource(R.string.session_close_confirm_complete)
                        } else {
                            stringResource(R.string.session_close_confirm_incomplete)
                        },
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isClosing) {
                Text(text = stringResource(R.string.session_close_cancel))
            }
        },
    )
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun AlternativeSelectionSheet(
    state: AlternativeSelectionUiState,
    onDismiss: () -> Unit,
    onAlternativeSelected: (Long) -> Unit,
    onConfirm: () -> Unit,
) {
    val sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(
                text = stringResource(R.string.select_exercise_for_slot),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 16.dp),
            )
            LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                items(state.alternatives) { option ->
                    androidx.compose.material3.ListItem(
                        headlineContent = { Text(option.name) },
                        supportingContent = { Text("${option.muscleZonesSummary} · ${option.equipmentSummary}") },
                        modifier = Modifier.clickable { onAlternativeSelected(option.exerciseId) },
                        colors = androidx.compose.material3.ListItemDefaults.colors(
                            containerColor = if (state.selectedExerciseId == option.exerciseId) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                        ),
                    )
                }
            }
            androidx.compose.material3.FilledTonalButton(
                onClick = onConfirm,
                enabled = state.selectedExerciseId != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
            ) {
                Text(stringResource(R.string.confirm_selection_button))
            }
        }
    }
}
