package com.estebancoloradogonzalez.tension.ui.session

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.estebancoloradogonzalez.tension.R
import com.estebancoloradogonzalez.tension.domain.model.CardioProgress
import com.estebancoloradogonzalez.tension.domain.model.SessionAdjustment
import com.estebancoloradogonzalez.tension.domain.model.ExerciseSessionStatus
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.AddCardioToSessionUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.GetCardioProgressUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.RemoveCardioFromSessionUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.StopCardioUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.session.CloseSessionUseCase
import com.estebancoloradogonzalez.tension.domain.util.LoadDisplayMapper
import com.estebancoloradogonzalez.tension.domain.usecase.session.GetSessionExercisesUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.session.FinalizeExerciseUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.session.AddExerciseToSessionUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.session.GetAddableExercisesUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.session.GetSessionAdjustmentUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.session.GetSessionMovementCategoryUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.session.WithdrawFromSessionUseCase
import com.estebancoloradogonzalez.tension.domain.rules.SessionAdjustmentRule
import com.estebancoloradogonzalez.tension.domain.rules.WithdrawalVerdict
import com.estebancoloradogonzalez.tension.domain.repository.PlanRepository
import com.estebancoloradogonzalez.tension.domain.repository.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ActiveSessionViewModel @Inject constructor(
    private val getSessionExercisesUseCase: GetSessionExercisesUseCase,
    private val closeSessionUseCase: CloseSessionUseCase,
    private val finalizeExerciseUseCase: FinalizeExerciseUseCase,
    private val sessionRepository: SessionRepository,
    private val planRepository: PlanRepository,
    private val getSessionAdjustmentUseCase: GetSessionAdjustmentUseCase,
    private val getAddableExercisesUseCase: GetAddableExercisesUseCase,
    private val addExerciseToSessionUseCase: AddExerciseToSessionUseCase,
    private val withdrawFromSessionUseCase: WithdrawFromSessionUseCase,
    private val getSessionMovementCategoryUseCase: GetSessionMovementCategoryUseCase,
    private val getCardioProgressUseCase: GetCardioProgressUseCase,
    private val stopCardioUseCase: StopCardioUseCase,
    private val addCardioToSessionUseCase: AddCardioToSessionUseCase,
    private val removeCardioFromSessionUseCase: RemoveCardioFromSessionUseCase,
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val sessionId: Long = savedStateHandle.get<Long>("sessionId")
        ?: throw IllegalArgumentException("sessionId is required")

    private val _uiState = MutableStateFlow(ActiveSessionUiState())
    val uiState: StateFlow<ActiveSessionUiState> = _uiState.asStateFlow()

    private val _navigateToSessionSummary = MutableSharedFlow<Long>(replay = 0)
    val navigateToSessionSummary: SharedFlow<Long> = _navigateToSessionSummary.asSharedFlow()

    private val _events = MutableSharedFlow<ActiveSessionEvent>()
    val events: SharedFlow<ActiveSessionEvent> = _events.asSharedFlow()

    private val _alternativeSelectionState = MutableStateFlow(AlternativeSelectionUiState())
    val alternativeSelectionState: StateFlow<AlternativeSelectionUiState> = _alternativeSelectionState.asStateFlow()

    private val _addExerciseSheetState = MutableStateFlow(AddExerciseSheetState())
    val addExerciseSheetState: StateFlow<AddExerciseSheetState> = _addExerciseSheetState.asStateFlow()

    private val _withdrawDialogState = MutableStateFlow(WithdrawDialogState())
    val withdrawDialogState: StateFlow<WithdrawDialogState> = _withdrawDialogState.asStateFlow()

    init {
        observeCardio()
        viewModelScope.launch {
            val dayCategory = getSessionMovementCategoryUseCase(sessionId)

            combine(
                getSessionExercisesUseCase(sessionId),
                sessionRepository.getSessionRoutineVersion(sessionId),
                getSessionAdjustmentUseCase(sessionId),
            ) { exercises, routineVersion, adjustment ->
                Triple(exercises, routineVersion, adjustment)
            }.collect { (exercises, routineVersion, adjustment) ->
                _uiState.update { current ->
                    current.copy(
                        isLoading = false,
                        routineName = routineVersion?.first ?: "",
                        versionNumber = routineVersion?.second ?: 0,
                        addedCount = adjustment.addedCount,
                        withdrawnCount = adjustment.withdrawnCount,
                        movementCategory = dayCategory,
                        exercises = exercises.map { detail ->
                            val statusLabel = when (detail.status) {
                                ExerciseSessionStatus.NOT_STARTED -> "No Iniciado"
                                ExerciseSessionStatus.IN_PROGRESS -> "En Ejecución"
                                ExerciseSessionStatus.COMPLETED -> "Completado"
                            }
                            val loadText = LoadDisplayMapper.mapLoadDisplay(
                                isIsometric = detail.isIsometric,
                                isBodyweight = detail.isBodyweight,
                                lastWeightKg = detail.lastWeightKg,
                            )
                            ExerciseUiItem(
                                sessionExerciseId = detail.sessionExerciseId,
                                exerciseId = detail.exerciseId,
                                name = detail.name ?: "",
                                equipmentSummary = detail.equipmentTypes.joinToString(" · "),
                                muscleZones = detail.muscleZones.joinToString(", "),
                                sets = detail.sets,
                                reps = detail.reps,
                                lastWeightKg = detail.lastWeightKg,
                                isBodyweight = detail.isBodyweight,
                                isIsometric = detail.isIsometric,
                                isToTechnicalFailure = detail.isToTechnicalFailure,
                                completedSets = detail.completedSets,
                                status = detail.status,
                                loadDisplayText = loadText,
                                statusDisplayText = "$statusLabel · ${detail.completedSets}/${detail.sets} series",
                                isFinalized = detail.isFinalized,
                                slot = detail.slot,
                                hasAlternatives = detail.hasAlternatives,
                                isExtra = detail.isExtra,
                                withdrawalBlockReason = withdrawalBlockReason(
                                    isExtra = detail.isExtra,
                                    completedSets = detail.completedSets,
                                    adjustment = adjustment,
                                ),
                                rangeSignal = detail.rangeSignal,
                                canCorrect = detail.canCorrectLastSet,
                            )
                        },
                    )
                }
            }
        }
    }

    /** Apart from the `combine` above: it ticks every second and the exercises do not change. */
    private fun observeCardio() {
        viewModelScope.launch {
            getCardioProgressUseCase(sessionId).collect { progress ->
                _uiState.update { current -> current.withCardio(progress) }
            }
        }
    }

    /** If the countdown ends with its question open, there is nothing to ask: closing goes on. */
    private fun ActiveSessionUiState.withCardio(progress: CardioProgress?): ActiveSessionUiState {
        val isQuestionOver = cardioCloseElapsedSeconds != null && progress?.cardio?.isRunning != true
        return copy(
            cardio = progress,
            cardioCloseElapsedSeconds = cardioCloseElapsedSeconds.takeUnless { isQuestionOver },
            showCloseDialog = showCloseDialog || isQuestionOver,
        )
    }

    /**
     * With the countdown running it asks first what to do with those minutes (HU-55, CA-55.10).
     * Without a set of weights the session cannot be closed anyway, so nothing is asked.
     */
    fun onCloseSessionRequested() {
        val state = _uiState.value
        if (state.isClosing) return
        val runningCardio = state.cardio?.takeIf { it.cardio.isRunning }
        if (runningCardio != null && state.hasAnySetRegistered) {
            _uiState.update { it.copy(cardioCloseElapsedSeconds = runningCardio.elapsedSeconds) }
        } else {
            _uiState.update { it.copy(showCloseDialog = true) }
        }
    }

    /** Saves the time of the bicycle, or drops it below one minute, and goes on closing. */
    fun onCardioCloseConfirmed() {
        val elapsedSeconds = _uiState.value.cardioSecondsToSave ?: return
        _uiState.update { it.copy(cardioCloseElapsedSeconds = null) }
        viewModelScope.launch {
            try {
                stopCardioUseCase(sessionId, elapsedSeconds)
                _uiState.update { it.copy(showCloseDialog = true) }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message) }
            }
        }
    }

    fun onCardioCloseDismissed() {
        _uiState.update { it.copy(cardioCloseElapsedSeconds = null) }
    }

    fun onCloseDialogDismissed() {
        _uiState.update { it.copy(showCloseDialog = false) }
    }

    fun onCloseSessionConfirmed() {
        if (_uiState.value.isClosing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isClosing = true, showCloseDialog = false, errorMessage = null) }
            try {
                closeSessionUseCase(sessionId)
                _navigateToSessionSummary.emit(sessionId)
            } catch (e: Exception) {
                _uiState.update { it.copy(isClosing = false, errorMessage = e.message) }
            }
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun onFinalizeExercise(sessionExerciseId: Long) {
        viewModelScope.launch {
            try {
                finalizeExerciseUseCase(sessionExerciseId)
            } catch (_: Exception) {
                // Finalization failed — no-op
            }
        }
    }

    fun onSelectAlternative(exercise: ExerciseUiItem) {
        if (!exercise.hasAlternatives) return
        if (exercise.completedSets > 0) return
        if (exercise.isFinalized) return
        viewModelScope.launch {
            try {
                val routineVersionId = sessionRepository.getRoutineVersionIdBySessionId(sessionId)
                val options = planRepository.getAlternativesForSlot(routineVersionId, exercise.slot)
                _alternativeSelectionState.value = AlternativeSelectionUiState(
                    isVisible = true,
                    sessionExerciseId = exercise.sessionExerciseId,
                    slot = exercise.slot,
                    alternatives = options.map { alt ->
                        AlternativeOption(
                            exerciseId = alt.exerciseId,
                            name = alt.name,
                            equipmentSummary = alt.equipmentTypes.joinToString(" · "),
                            muscleZonesSummary = alt.muscleZones.joinToString(", "),
                        )
                    },
                )
            } catch (_: Exception) {
                // Failed to load alternatives — no-op
            }
        }
    }

    fun onAlternativeSelected(exerciseId: Long) {
        _alternativeSelectionState.update { it.copy(selectedExerciseId = exerciseId) }
    }

    fun onConfirmAlternativeSelection() {
        val state = _alternativeSelectionState.value
        val exerciseId = state.selectedExerciseId ?: return
        viewModelScope.launch {
            try {
                sessionRepository.switchAlternativeInSession(state.sessionExerciseId, exerciseId)
            } catch (_: Exception) {
                // Failed — no-op
            } finally {
                _alternativeSelectionState.value = AlternativeSelectionUiState()
            }
        }
    }

    fun onDismissAlternativeSelection() {
        _alternativeSelectionState.value = AlternativeSelectionUiState()
    }

    /**
     * Por qué este ejercicio no puede retirarse, ya redactado. `null` habilita la acción.
     *
     * El veredicto lo decide [SessionAdjustmentRule] —incluido el orden de evaluación, que
     * antepone las series al presupuesto—; aquí solo se traduce a la línea que el menú
     * muestra bajo la acción deshabilitada. Decirlo antes de tocar, y no después en un
     * `Snackbar`, es lo que convierte la restricción en explicación.
     */
    private fun withdrawalBlockReason(
        isExtra: Boolean,
        completedSets: Int,
        adjustment: SessionAdjustment,
    ): String? {
        val verdict = if (isExtra) {
            SessionAdjustmentRule.verdictForAddedExercise(
                addedCount = adjustment.addedCount,
                withdrawnCount = adjustment.withdrawnCount,
                completedSets = completedSets,
            )
        } else {
            SessionAdjustmentRule.verdictForPlanExercise(
                addedCount = adjustment.addedCount,
                withdrawnCount = adjustment.withdrawnCount,
                completedSets = completedSets,
            )
        }
        return when (verdict) {
            is WithdrawalVerdict.Allowed -> null
            is WithdrawalVerdict.HasSets -> if (verdict.count == 1) {
                context.getString(R.string.session_withdraw_blocked_sets_one)
            } else {
                context.getString(R.string.session_withdraw_blocked_sets, verdict.count)
            }
            // "Otro" en cuanto ya se anadio algo: con presupuesto agotado y un anadido
            // hecho, pedir "un ejercicio" sonaria a que no se ha anadido ninguno.
            is WithdrawalVerdict.BudgetExhausted -> if (adjustment.addedCount == 0) {
                context.getString(R.string.session_withdraw_blocked_budget)
            } else {
                context.getString(R.string.session_withdraw_blocked_budget_more)
            }
            // El nombre siempre existe: el veredicto implica que queda un retiro sin
            // reponer. La demostracion vive en el KDoc de la regla.
            is WithdrawalVerdict.WouldBreakInvariant -> context.getString(
                R.string.session_withdraw_blocked_invariant,
                adjustment.pendingWithdrawals.firstOrNull()?.name.orEmpty(),
            )
        }
    }

    fun onAddExerciseRequested() {
        _addExerciseSheetState.value = AddExerciseSheetState(
            isVisible = true,
            dayCategory = _uiState.value.movementCategory,
        )
        viewModelScope.launch {
            getAddableExercisesUseCase(sessionId).collect { catalog ->
                _addExerciseSheetState.update { current ->
                    if (!current.isVisible) return@update current
                    current.copy(
                        exercises = catalog.map {
                            AddableExerciseUiItem(
                                exerciseId = it.exerciseId,
                                name = it.name,
                                equipmentSummary = it.equipmentSummary,
                                muscleZonesSummary = it.muscleZonesSummary,
                                isAlreadyInSession = it.isAlreadyInSession,
                                isCardio = it.isCardio,
                            )
                        },
                    )
                }
            }
        }
    }

    fun onAddQueryChanged(query: String) {
        _addExerciseSheetState.update { it.copy(query = query) }
    }

    fun onExerciseChosen(exerciseId: Long) {
        if (_addExerciseSheetState.value.isAdding) return
        viewModelScope.launch {
            _addExerciseSheetState.update { it.copy(isAdding = true) }
            try {
                addExerciseToSessionUseCase(sessionId, exerciseId)
                _addExerciseSheetState.value = AddExerciseSheetState()
            } catch (e: Exception) {
                _addExerciseSheetState.update { it.copy(isAdding = false) }
                _uiState.update { it.copy(errorMessage = e.message) }
            }
        }
    }

    /** The bicycle goes to the end of this session only (HU-57, CA-57.06). */
    fun onCardioChosen(exerciseId: Long) {
        if (_addExerciseSheetState.value.isAdding) return
        _addExerciseSheetState.update { it.copy(isAdding = true) }
        updateCardio {
            try {
                addCardioToSessionUseCase(sessionId, exerciseId)
            } finally {
                _addExerciseSheetState.value = AddExerciseSheetState()
            }
        }
    }

    /** Nothing is lost, so nothing is asked: it can only go while it has no time (CA-57.06). */
    fun onRemoveCardio() {
        if (_uiState.value.cardio?.cardio?.canRemove != true) return
        updateCardio { removeCardioFromSessionUseCase(sessionId) }
    }

    private fun updateCardio(change: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                change()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _events.emit(ActiveSessionEvent.CardioUpdateFailed)
            }
        }
    }

    fun onDismissAddExercise() {
        _addExerciseSheetState.value = AddExerciseSheetState()
    }

    fun onWithdrawRequested(exercise: ExerciseUiItem) {
        if (exercise.withdrawalBlockReason != null) return
        _withdrawDialogState.value = WithdrawDialogState(
            isVisible = true,
            sessionExerciseId = exercise.sessionExerciseId,
            exerciseName = exercise.name,
            isExtra = exercise.isExtra,
        )
    }

    fun onWithdrawConfirmed() {
        val state = _withdrawDialogState.value
        if (!state.isVisible) return
        _withdrawDialogState.value = WithdrawDialogState()
        viewModelScope.launch {
            try {
                withdrawFromSessionUseCase(state.sessionExerciseId)
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message) }
            }
        }
    }

    fun onDismissWithdrawDialog() {
        _withdrawDialogState.value = WithdrawDialogState()
    }
}
