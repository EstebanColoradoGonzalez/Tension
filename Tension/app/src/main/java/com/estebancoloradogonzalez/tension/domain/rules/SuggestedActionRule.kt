package com.estebancoloradogonzalez.tension.domain.rules

import com.estebancoloradogonzalez.tension.domain.model.SuggestedActionKind
import com.estebancoloradogonzalez.tension.domain.model.SuggestedActionTarget

/**
 * Everything the rule needs to decide what an alert should propose. It is all
 * primitives: the rule stays a pure function and the executability check has a single,
 * explicit input.
 */
data class SuggestedActionContext(
    val alertType: String,
    val level: String,
    val exerciseId: Long?,
    val hasSlotAlternative: Boolean,
    /** Whether the stalled pair carries external load: without it there is no weight to lower. */
    val hasExternalLoad: Boolean,
    val isRirLow: Boolean,
)

/** One proposed action and, when the app can take the executant there, where. */
typealias SuggestedActionChoice = Pair<SuggestedActionKind, SuggestedActionTarget?>

/**
 * Decides which actions an alert proposes and whether they are reachable by navigation.
 *
 * Two invariants:
 * - **Every alert gets an action.** The fallback branch covers any type the rule does
 *   not know, so no alert can end up describing a problem and proposing nothing.
 * - **The action must be executable.** Switching an exercise for the alternative in its
 *   slot is only proposed when the slot actually has one.
 *
 * The plateau alert proposes up to three actions, in this order and never with a number
 * (HU-53, CA-53.08): review rest, technique and effort; lower the weight one step and
 * rebuild from 8 to 12 — only with external load (CA-53.16) —; switch to the alternative of
 * the slot — only if it has one —. They replace the escalated corrective actions of HU-18.
 */
object SuggestedActionRule {

    private const val TYPE_PLATEAU = "PLATEAU"
    private const val TYPE_LOW_PROGRESSION_RATE = "LOW_PROGRESSION_RATE"
    private const val TYPE_RIR_OUT_OF_RANGE = "RIR_OUT_OF_RANGE"
    private const val TYPE_LOW_ADHERENCE = "LOW_ADHERENCE"
    private const val TYPE_TONNAGE_DROP = "TONNAGE_DROP"
    private const val TYPE_ROUTINE_INACTIVITY = "ROUTINE_INACTIVITY"

    private const val LEVEL_CRISIS = "CRISIS"

    /** The actions of the alert, in the order they are shown. Never empty. */
    fun resolve(context: SuggestedActionContext): List<SuggestedActionChoice> {
        return when (context.alertType) {
            TYPE_PLATEAU -> resolvePlateau(context)
            TYPE_LOW_PROGRESSION_RATE -> listOf(resolveProgressionRate(context))
            TYPE_RIR_OUT_OF_RANGE -> listOf(resolveRir(context))
            TYPE_LOW_ADHERENCE ->
                listOf(SuggestedActionKind.INCREASE_WEEKLY_FREQUENCY to null)
            TYPE_TONNAGE_DROP ->
                listOf(SuggestedActionKind.REDUCE_VOLUME to SuggestedActionTarget.TrainingPlan)
            TYPE_ROUTINE_INACTIVITY ->
                listOf(SuggestedActionKind.RESUME_MODULE to SuggestedActionTarget.TrainingPlan)
            else -> listOf(SuggestedActionKind.REVIEW_TECHNIQUE to null)
        }
    }

    private fun resolvePlateau(context: SuggestedActionContext): List<SuggestedActionChoice> =
        buildList {
            add(SuggestedActionKind.REVIEW_REST_TECHNIQUE_EFFORT to null)
            if (context.hasExternalLoad) {
                add(SuggestedActionKind.LOWER_WEIGHT_AND_REBUILD to null)
            }
            if (context.hasSlotAlternative) {
                add(SuggestedActionKind.TRY_SLOT_ALTERNATIVE to SuggestedActionTarget.TrainingPlan)
            }
        }

    private fun resolveProgressionRate(context: SuggestedActionContext): SuggestedActionChoice {
        return if (context.level == LEVEL_CRISIS && context.hasSlotAlternative) {
            SuggestedActionKind.SWITCH_TO_SLOT_ALTERNATIVE to SuggestedActionTarget.TrainingPlan
        } else {
            SuggestedActionKind.INCREASE_LOAD_SLIGHTLY to exerciseTarget(context)
        }
    }

    private fun resolveRir(context: SuggestedActionContext): SuggestedActionChoice {
        return if (context.isRirLow) {
            SuggestedActionKind.LEAVE_REPS_IN_RESERVE to null
        } else {
            SuggestedActionKind.INCREASE_LOAD_FOR_STIMULUS to SuggestedActionTarget.TrainingPlan
        }
    }

    private fun exerciseTarget(context: SuggestedActionContext): SuggestedActionTarget? =
        context.exerciseId?.let { SuggestedActionTarget.ExerciseHistory(it) }
}
