package com.estebancoloradogonzalez.tension.ui.session

import com.estebancoloradogonzalez.tension.domain.model.CardioProgress
import com.estebancoloradogonzalez.tension.domain.model.ExerciseSessionStatus
import com.estebancoloradogonzalez.tension.domain.model.MovementCategory
import com.estebancoloradogonzalez.tension.domain.rules.CardioCountdownRule
import com.estebancoloradogonzalez.tension.domain.rules.RangeSignal

data class ActiveSessionUiState(
    val isLoading: Boolean = true,
    val routineName: String = "",
    val versionNumber: Int = 0,
    val exercises: List<ExerciseUiItem> = emptyList(),
    val showCloseDialog: Boolean = false,
    val isClosing: Boolean = false,
    val errorMessage: String? = null,
    /** Cuantos ejercicios ha anadido el ejecutante a esta sesion (CA-43.04). */
    val addedCount: Int = 0,
    /** Cuantos del plan ha retirado. Nunca por encima de [addedCount] (CA-43.05). */
    val withdrawnCount: Int = 0,
    /** Categoria del dia: la de la rutina de la sesion (HU-46, CA-46.09). */
    val movementCategory: MovementCategory? = null,
    /** The bicycle of the session. Null if its routine has none. It counts for no figure above. */
    val cardio: CardioProgress? = null,
    /** Time the countdown had on asking to close, while that question is open (CA-55.10). */
    val cardioCloseElapsedSeconds: Int? = null,
) {
    /**
     * Seconds the closing question offers to save. Below one minute it follows the countdown
     * instead of staying frozen: if the minute is reached while deciding, it can be saved.
     */
    val cardioSecondsToSave: Int?
        get() = cardioCloseElapsedSeconds?.let { frozen ->
            if (CardioCountdownRule.isRecordable(frozen)) frozen else cardio?.elapsedSeconds ?: frozen
        }

    /** Whether those seconds reach the minimum to be recorded (CA-55.13). */
    val canSaveCardio: Boolean get() = cardioSecondsToSave?.let(CardioCountdownRule::isRecordable) == true

    val completedCount: Int get() = exercises.count { it.status == ExerciseSessionStatus.COMPLETED }
    val totalCount: Int get() = exercises.size
    val progress: Float get() = if (totalCount > 0) completedCount.toFloat() / totalCount else 0f
    val incompleteCount: Int get() = totalCount - completedCount
    val isAllCompleted: Boolean get() = completedCount == totalCount && totalCount > 0

    /** Si no hay ninguna serie, cerrar descarta la sesión en lugar de guardarla. */
    val hasAnySetRegistered: Boolean get() = exercises.any { it.completedSets > 0 }

    /** Cuantos del plan pueden retirarse todavia: uno entra, uno puede salir (CA-43.04). */
    val withdrawalBudget: Int get() = addedCount - withdrawnCount
}

data class AlternativeSelectionUiState(
    val isVisible: Boolean = false,
    val sessionExerciseId: Long = 0,
    val slot: Int = 0,
    val alternatives: List<AlternativeOption> = emptyList(),
    val selectedExerciseId: Long? = null,
)

data class AlternativeOption(
    val exerciseId: Long,
    val name: String,
    val equipmentSummary: String,
    val muscleZonesSummary: String,
)

data class ExerciseUiItem(
    val sessionExerciseId: Long,
    val exerciseId: Long?,
    val name: String,
    val equipmentSummary: String,
    val muscleZones: String,
    val sets: Int,
    val reps: String,
    /** Last weight registered with the pair the set form would preselect (HU-54, CA-54.07). */
    val lastWeightKg: Double?,
    val isBodyweight: Boolean,
    val isIsometric: Boolean,
    val isToTechnicalFailure: Boolean,
    val completedSets: Int,
    val status: ExerciseSessionStatus,
    val loadDisplayText: String,
    val statusDisplayText: String,
    val isFinalized: Boolean,
    val slot: Int,
    val hasAlternatives: Boolean,
    /** Anadido a esta sesion: se marca, no ocupa puesto y no tiene alternativas (CA-43.01). */
    val isExtra: Boolean = false,
    /**
     * Por que no puede retirarse, ya redactado. `null` habilita la accion.
     *
     * El mensaje se resuelve en el ViewModel a partir del veredicto de
     * `SessionAdjustmentRule`, y no en el Composable, porque la causa depende de datos que
     * la fila no tiene —cuantos anadidos hay y que ejercicio esta pendiente de reponer—.
     */
    val withdrawalBlockReason: String? = null,
    /**
     * Indication of the same pair as [lastWeightKg]: the pending raise, without a number (HU-54,
     * CA-54.01), or the n de 4 consolidation (CA-53.03). `null` when there is nothing to say.
     */
    val rangeSignal: RangeSignal? = null,
    /**
     * Whether it shows the «Corregir» action: it owns the last registered set of the session
     * (HU-47, CA-47.01). Never `true` on two exercises at once (CA-47.07).
     */
    val canCorrect: Boolean = false,
)

/** Hoja de seleccion para anadir un ejercicio a la sesion (CA-43.01, CA-43.02). */
data class AddExerciseSheetState(
    val isVisible: Boolean = false,
    /** La lista ya llega acotada a ella; la hoja la nombra (HU-46, CA-46.10). */
    val dayCategory: MovementCategory? = null,
    val query: String = "",
    val exercises: List<AddableExerciseUiItem> = emptyList(),
    val isAdding: Boolean = false,
) {
    /** The bicycle is offered too, so the list is not only of the category of the day (CA-57.06). */
    val offersCardio: Boolean get() = exercises.any { it.isCardio }

    /** Filtrado en memoria: el catalogo completo ya viaja en el estado. */
    val visibleExercises: List<AddableExerciseUiItem>
        get() = if (query.isBlank()) {
            exercises
        } else {
            exercises.filter { it.name.contains(query.trim(), ignoreCase = true) }
        }
}

data class AddableExerciseUiItem(
    val exerciseId: Long,
    val name: String,
    val equipmentSummary: String,
    val muscleZonesSummary: String,
    /** Ya esta en la sesion: se muestra, atenuado, y no se puede elegir (CA-43.01). */
    val isAlreadyInSession: Boolean,
    /** The bicycle: it closes the session instead of joining the weights (HU-57). */
    val isCardio: Boolean = false,
)

/** One-shot events of the session; the screen resolves the message. */
sealed interface ActiveSessionEvent {
    data object CardioUpdateFailed : ActiveSessionEvent
}

/** Confirmacion del retiro, que enuncia que el plan no cambia (CA-43.04). */
data class WithdrawDialogState(
    val isVisible: Boolean = false,
    val sessionExerciseId: Long = 0,
    val exerciseName: String = "",
    val isExtra: Boolean = false,
)
