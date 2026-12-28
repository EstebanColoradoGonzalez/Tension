package com.estebancoloradogonzalez.tension.ui.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.estebancoloradogonzalez.tension.R
import com.estebancoloradogonzalez.tension.domain.model.CardioPrescription
import com.estebancoloradogonzalez.tension.domain.model.CardioStage
import com.estebancoloradogonzalez.tension.domain.model.CardioType
import com.estebancoloradogonzalez.tension.domain.model.CardioWeekMinutes
import com.estebancoloradogonzalez.tension.domain.model.PlanCardio
import com.estebancoloradogonzalez.tension.domain.model.SessionCardio
import com.estebancoloradogonzalez.tension.domain.rules.IntervalPhase
import com.estebancoloradogonzalez.tension.domain.util.CardioTimeFormatter

/** Name of the type of cardio session, the only translation of the code (HU-55). */
@StringRes
fun cardioTypeLabelRes(type: CardioType): Int = when (type) {
    CardioType.ZONE_2 -> R.string.cardio_type_zone_2
    CardioType.EASY -> R.string.cardio_type_easy
    CardioType.VERY_EASY -> R.string.cardio_type_very_easy
    CardioType.INTERVALS -> R.string.cardio_type_intervals
}

/** What to do on the bicycle in each type of session (CA-55.04). */
@StringRes
fun cardioGuideRes(type: CardioType): Int = when (type) {
    CardioType.ZONE_2 -> R.string.cardio_guide_zone_2
    CardioType.EASY -> R.string.cardio_guide_easy
    CardioType.VERY_EASY -> R.string.cardio_guide_very_easy
    CardioType.INTERVALS -> R.string.cardio_guide_intervals
}

/** Pace of each phase of the intervals, for the screen and the notification (HU-56, CA-56.06). */
@StringRes
fun intervalPhaseLabelRes(phase: IntervalPhase): Int = when (phase) {
    IntervalPhase.EASY -> R.string.cardio_phase_easy
    IntervalPhase.FAST -> R.string.cardio_phase_fast
    IntervalPhase.VERY_SLOW -> R.string.cardio_phase_very_slow
}

/** What the summary announces on entering a stage. Nobody enters the adaptation (CA-56.04). */
@StringRes
fun cardioStageReachedRes(stage: CardioStage): Int? = when (stage) {
    CardioStage.ADAPTATION -> null
    CardioStage.FULL_PACE -> R.string.cardio_stage_full_pace
    CardioStage.FULL_PACE_WITH_INTERVALS -> R.string.cardio_stage_intervals
}

/** Name of the stage in the metrics. The intervals do not change the pace, only add a choice (HU-58, CA-58.04). */
@StringRes
fun cardioStageLabelRes(stage: CardioStage): Int = when (stage) {
    CardioStage.ADAPTATION -> R.string.cardio_stage_name_adaptation
    CardioStage.FULL_PACE,
    CardioStage.FULL_PACE_WITH_INTERVALS,
    -> R.string.cardio_stage_name_full_pace
}

/**
 * Whether the time of the plan is the executant's or the automatic one (HU-57, CA-57.01). Null while
 * the routine waits for the full pace, because no time is shown then.
 */
@StringRes
fun planCardioTimeLabelRes(cardio: PlanCardio): Int? = when {
    cardio.isCustomTime -> R.string.cardio_custom_time
    cardio.isAvailable -> R.string.cardio_automatic_time
    else -> null
}

/** Why the bicycle of today cannot be taken out, or null if it can (HU-57, CA-57.06). */
@StringRes
fun cardioRemovalBlockRes(cardio: SessionCardio): Int? = when {
    cardio.isRunning -> R.string.cardio_remove_blocked_running
    cardio.isDone -> R.string.cardio_remove_blocked_done
    else -> null
}

/** "50 de 70 min", or just "5 min" in a week without planned bicycle (HU-58, CA-58.02, CA-58.10). */
@Composable
fun cardioWeekText(week: CardioWeekMinutes): String {
    val planned = week.plannedMinutes ?: return stringResource(R.string.cardio_minutes, week.performedMinutes)
    return stringResource(R.string.cardio_minutes_of, week.performedMinutes, planned)
}

/** "15 min · Zona 2" or "5 min · Muy suave · Opcional" (CA-55.03). */
@Composable
fun cardioPrescriptionText(prescription: CardioPrescription): String {
    val minutes = CardioTimeFormatter.minutes(prescription.plannedSeconds)
    val type = stringResource(cardioTypeLabelRes(prescription.type))
    return if (prescription.isOptional) {
        stringResource(R.string.cardio_prescription_optional, minutes, type)
    } else {
        stringResource(R.string.cardio_prescription, minutes, type)
    }
}
