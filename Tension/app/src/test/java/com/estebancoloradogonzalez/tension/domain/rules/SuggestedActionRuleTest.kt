package com.estebancoloradogonzalez.tension.domain.rules

import com.estebancoloradogonzalez.tension.domain.model.SuggestedActionKind
import com.estebancoloradogonzalez.tension.domain.model.SuggestedActionTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SuggestedActionRuleTest {

    private fun context(
        alertType: String,
        level: String = "MEDIUM_ALERT",
        exerciseId: Long? = 7L,
        hasSlotAlternative: Boolean = false,
        hasExternalLoad: Boolean = true,
        isRirLow: Boolean = false,
    ) = SuggestedActionContext(
        alertType = alertType,
        level = level,
        exerciseId = exerciseId,
        hasSlotAlternative = hasSlotAlternative,
        hasExternalLoad = hasExternalLoad,
        isRirLow = isRirLow,
    )

    /** Every family but the plateau proposes exactly one action. */
    private fun single(context: SuggestedActionContext) = SuggestedActionRule.resolve(context).single()

    private val allTypes = listOf(
        "PLATEAU",
        "LOW_PROGRESSION_RATE",
        "RIR_OUT_OF_RANGE",
        "LOW_ADHERENCE",
        "TONNAGE_DROP",
        "ROUTINE_INACTIVITY",
    )

    @Test
    fun `given any of the six families, when resolved, then all of them propose an action`() {
        allTypes.forEach { type ->
            val actions = SuggestedActionRule.resolve(context(type))
            assertTrue("$type produced no action", actions.isNotEmpty())
        }
    }

    @Test
    fun `given an unknown alert type, when resolved, then it still proposes an action`() {
        val (kind, target) = single(context("SOMETHING_ELSE"))

        assertEquals(SuggestedActionKind.REVIEW_TECHNIQUE, kind)
        assertNull(target)
    }

    // ----- HU-53, CA-53.08 / CA-53.16: acciones del estancamiento (QA-14) -----

    @Test
    fun `given a stalled pair with load and an alternative, when resolved, then it proposes actions 1, 2 and 3`() {
        val actions = SuggestedActionRule.resolve(context("PLATEAU", hasSlotAlternative = true))

        assertEquals(
            listOf(
                SuggestedActionKind.REVIEW_REST_TECHNIQUE_EFFORT to null,
                SuggestedActionKind.LOWER_WEIGHT_AND_REBUILD to null,
                SuggestedActionKind.TRY_SLOT_ALTERNATIVE to SuggestedActionTarget.TrainingPlan,
            ),
            actions,
        )
    }

    @Test
    fun `given a slot without alternative, when resolved, then action 3 does not appear`() {
        val kinds = SuggestedActionRule.resolve(context("PLATEAU", hasSlotAlternative = false))
            .map { it.first }

        assertEquals(
            listOf(
                SuggestedActionKind.REVIEW_REST_TECHNIQUE_EFFORT,
                SuggestedActionKind.LOWER_WEIGHT_AND_REBUILD,
            ),
            kinds,
        )
    }

    @Test
    fun `given a pair without external load, when resolved, then lowering the weight is never proposed`() {
        val kinds = SuggestedActionRule.resolve(
            context("PLATEAU", hasSlotAlternative = true, hasExternalLoad = false),
        ).map { it.first }

        assertEquals(
            listOf(SuggestedActionKind.REVIEW_REST_TECHNIQUE_EFFORT, SuggestedActionKind.TRY_SLOT_ALTERNATIVE),
            kinds,
        )
    }

    @Test
    fun `given a progression crisis without an alternative, when resolved, then it proposes raising load`() {
        val (kind, target) = single(
            context("LOW_PROGRESSION_RATE", level = "CRISIS", hasSlotAlternative = false),
        )

        assertEquals(SuggestedActionKind.INCREASE_LOAD_SLIGHTLY, kind)
        assertEquals(SuggestedActionTarget.ExerciseHistory(7L), target)
    }

    @Test
    fun `given a progression crisis with an alternative, when resolved, then it proposes the swap`() {
        val (kind, _) = single(
            context("LOW_PROGRESSION_RATE", level = "CRISIS", hasSlotAlternative = true),
        )

        assertEquals(SuggestedActionKind.SWITCH_TO_SLOT_ALTERNATIVE, kind)
    }

    @Test
    fun `given a low rir alert, when resolved, then the action is text only`() {
        val (kind, target) = single(
            context("RIR_OUT_OF_RANGE", exerciseId = null, isRirLow = true),
        )

        assertEquals(SuggestedActionKind.LEAVE_REPS_IN_RESERVE, kind)
        assertNull(target)
    }

    @Test
    fun `given a high rir alert, when resolved, then it points at the plan`() {
        val (kind, target) = single(
            context("RIR_OUT_OF_RANGE", exerciseId = null, isRirLow = false),
        )

        assertEquals(SuggestedActionKind.INCREASE_LOAD_FOR_STIMULUS, kind)
        assertEquals(SuggestedActionTarget.TrainingPlan, target)
    }

    @Test
    fun `given a low adherence alert, when resolved, then the action is text only`() {
        val (kind, target) = single(
            context("LOW_ADHERENCE", exerciseId = null),
        )

        assertEquals(SuggestedActionKind.INCREASE_WEEKLY_FREQUENCY, kind)
        assertNull(target)
    }

    @Test
    fun `given the retired deload alert type, when resolved, then no family proposes a deload`() {
        // Given — CA-51.01, CA-51.02: the type is no longer emitted; an unknown type falls back
        val context = context("ROUTINE_REQUIRES_DELOAD", exerciseId = null)

        // When
        val (kind, target) = single(context)

        // Then
        assertEquals(SuggestedActionKind.REVIEW_TECHNIQUE, kind)
        assertNull(target)
    }

    @Test
    fun `given an inactivity alert, when resolved, then it points at the plan`() {
        val (kind, target) = single(
            context("ROUTINE_INACTIVITY", exerciseId = null),
        )

        assertEquals(SuggestedActionKind.RESUME_MODULE, kind)
        assertEquals(SuggestedActionTarget.TrainingPlan, target)
    }

    @Test
    fun `given a tonnage alert, when resolved, then it points at the plan`() {
        val (kind, target) = single(
            context("TONNAGE_DROP", exerciseId = null),
        )

        assertEquals(SuggestedActionKind.REDUCE_VOLUME, kind)
        assertEquals(SuggestedActionTarget.TrainingPlan, target)
    }

    @Test
    fun `given every family, when resolved, then no destination outside the defined ones appears`() {
        allTypes.forEach { type ->
            SuggestedActionRule.resolve(context(type)).forEach { (_, target) ->
                val isKnown = target == null ||
                    target is SuggestedActionTarget.ExerciseHistory ||
                    target == SuggestedActionTarget.TrainingPlan
                assertTrue("$type produced an unknown destination", isKnown)
            }
        }
    }
}
