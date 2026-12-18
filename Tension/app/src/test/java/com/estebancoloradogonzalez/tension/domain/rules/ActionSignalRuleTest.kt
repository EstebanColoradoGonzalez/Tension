package com.estebancoloradogonzalez.tension.domain.rules

import com.estebancoloradogonzalez.tension.domain.model.ActionSignal
import com.estebancoloradogonzalez.tension.domain.model.ProgressionClassification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ActionSignalRuleTest {

    // --- Escenario 1: classification == null → FirstSession ---
    @Test
    fun `resolve — null classification → FirstSession`() {
        val result = resolve(classification = null)
        assertEquals(ActionSignal.FirstSession, result)
    }

    // --- Escenario 2: isométrico dominado → IsometricMastered ---
    @Test
    fun `resolve — isometric mastered → IsometricMastered`() {
        val result = resolve(
            classification = ProgressionClassification.POSITIVE_PROGRESSION,
            isIsometric = true,
            isMastered = true,
            totalReps = 180,
            setCount = 4,
        )
        assertEquals(ActionSignal.IsometricMastered, result)
    }

    // --- Escenario 3: isométrico progresión → IsometricSignal ---
    @Test
    fun `resolve — isometric positive progression → IsometricSignal(4, 42)`() {
        val result = resolve(
            classification = ProgressionClassification.POSITIVE_PROGRESSION,
            isIsometric = true,
            totalReps = 168,
            setCount = 4,
        )
        assertEquals(ActionSignal.IsometricSignal(4, 42), result)
    }

    // --- Escenario 4: isométrico mantenimiento ---
    @Test
    fun `resolve — isometric maintenance → IsometricSignal(4, 40)`() {
        val result = resolve(
            classification = ProgressionClassification.MAINTENANCE,
            isIsometric = true,
            totalReps = 160,
            setCount = 4,
        )
        assertEquals(ActionSignal.IsometricSignal(4, 40), result)
    }

    // --- Escenario 5: isométrico regresión ---
    @Test
    fun `resolve — isometric regression → IsometricSignal(4, 35)`() {
        val result = resolve(
            classification = ProgressionClassification.REGRESSION,
            isIsometric = true,
            totalReps = 140,
            setCount = 4,
        )
        assertEquals(ActionSignal.IsometricSignal(4, 35), result)
    }

    // --- Escenario 6: bodyweight progresión con historial ---
    @Test
    fun `resolve — bodyweight positive with history → BodyweightSignal(48, +3)`() {
        val result = resolve(
            classification = ProgressionClassification.POSITIVE_PROGRESSION,
            isBodyweight = true,
            totalReps = 48,
            previousTotalReps = 45,
        )
        assertEquals(ActionSignal.BodyweightSignal(48, 3), result)
    }

    // --- Escenario 7: bodyweight mantenimiento ---
    @Test
    fun `resolve — bodyweight maintenance → BodyweightSignal(45, 0)`() {
        val result = resolve(
            classification = ProgressionClassification.MAINTENANCE,
            isBodyweight = true,
            totalReps = 45,
            previousTotalReps = 45,
        )
        assertEquals(ActionSignal.BodyweightSignal(45, 0), result)
    }

    // --- Escenario 8: bodyweight regresión ---
    @Test
    fun `resolve — bodyweight regression → BodyweightSignal(40, -5)`() {
        val result = resolve(
            classification = ProgressionClassification.REGRESSION,
            isBodyweight = true,
            totalReps = 40,
            previousTotalReps = 45,
        )
        assertEquals(ActionSignal.BodyweightSignal(40, -5), result)
    }

    // --- Escenario 9: bodyweight sin historial previo ---
    @Test
    fun `resolve — bodyweight no previous → BodyweightSignal(48, null)`() {
        val result = resolve(
            classification = ProgressionClassification.POSITIVE_PROGRESSION,
            isBodyweight = true,
            totalReps = 48,
            previousTotalReps = null,
        )
        assertEquals(ActionSignal.BodyweightSignal(48, null), result)
    }

    // --- Scenario 10 (HU-54): the raise carries no number ---
    @Test
    fun `given a raise earned by the range, when resolving, then it is IncreaseLoad without a target weight`() {
        val result = resolve(
            classification = ProgressionClassification.CONSOLIDATION,
            rangeSignal = RangeSignal.Increase(4),
        )
        assertEquals(ActionSignal.IncreaseLoad(4), result)
    }

    // --- Scenario 11: outside the range + progression ---
    @Test
    fun `given a positive progression outside the range, when resolving, then progress in reps`() {
        val result = resolve(
            classification = ProgressionClassification.POSITIVE_PROGRESSION,
        )
        assertEquals(ActionSignal.ProgressInReps, result)
    }

    // --- Scenario 12: outside the range + maintenance ---
    @Test
    fun `given a maintenance outside the range, when resolving, then maintain load with the reps message`() {
        val result = resolve(
            classification = ProgressionClassification.MAINTENANCE,
        )
        assertEquals(
            ActionSignal.MaintainLoad("Mantener carga — progresar en reps"),
            result,
        )
    }

    // --- Scenario 14: standard regression ---
    @Test
    fun `given a standard regression, when resolving, then the load is maintained`() {
        // Given / When
        val result = resolve(
            classification = ProgressionClassification.REGRESSION,
        )

        // Then
        assertEquals(ActionSignal.MaintainLoad("Mantener carga"), result)
    }

    // --- Escenario 18: isométrico con classification == null → FirstSession ---
    @Test
    fun `resolve — isometric null classification → FirstSession (null priority)`() {
        val result = resolve(
            classification = null,
            isIsometric = true,
            totalReps = 160,
            setCount = 4,
        )
        assertEquals(ActionSignal.FirstSession, result)
    }

    // --- Scenario 19: bodyweight regression ---
    @Test
    fun `given a bodyweight regression, when resolving, then the bodyweight signal is shown`() {
        // Given / When
        val result = resolve(
            classification = ProgressionClassification.REGRESSION,
            isBodyweight = true,
            totalReps = 40,
            previousTotalReps = 45,
        )

        // Then
        assertEquals(ActionSignal.BodyweightSignal(40, -5), result)
    }

    // ----- HU-51: the summary never suggests a deload (CA-51.03, QA-05) -----

    @Test
    fun `given a regression in a stalled routine, when resolving, then the current regression signal is shown`() {
        // Given — Sentadilla Hack 120 kg 10·9 after 11·10: the session regressed
        val classification = ProgressionClassification.REGRESSION

        // When
        val result = resolve(classification = classification)

        // Then — the signal it always showed for a regression, never a deload suggestion
        assertEquals(ActionSignal.MaintainLoad("Mantener carga"), result)
    }

    @Test
    fun `given a bodyweight pair at 4 de 4, when resolving, then it is time to add ballast without a number`() {
        // Given — HU-54 QA-21: Dominadas with Barra Fija
        val rangeSignal = RangeSignal.AddExtraWeight(4)

        // When
        val result = resolve(
            classification = ProgressionClassification.CONSOLIDATION,
            isBodyweight = true,
            rangeSignal = rangeSignal,
        )

        // Then
        assertEquals(ActionSignal.AddExtraWeight(4), result)
    }

    // --- Helper factory ---
    private fun resolve(
        classification: ProgressionClassification? = ProgressionClassification.MAINTENANCE,
        isBodyweight: Boolean = false,
        isIsometric: Boolean = false,
        totalReps: Int = 0,
        previousTotalReps: Int? = null,
        setCount: Int = 4,
        isMastered: Boolean = false,
        rangeSignal: RangeSignal? = null,
    ): ActionSignal {
        return ActionSignalRule.resolve(
            classification = classification,
            isBodyweight = isBodyweight,
            isIsometric = isIsometric,
            totalReps = totalReps,
            previousTotalReps = previousTotalReps,
            setCount = setCount,
            isMastered = isMastered,
            rangeSignal = rangeSignal,
        )
    }

    // ----- HU-46: la señal de rango manda -----

    @Test
    fun `given a range reading, when resolving, then it prevails over the first session`() {
        val result = resolve(classification = null, rangeSignal = RangeSignal.Consolidating(1))
        assertEquals(ActionSignal.Consolidating(1), result)
    }

    // ----- HU-53: classifications of the range (CA-53.13) -----

    @Test
    fun `given a first session without range signal, when resolving, then it is a first session`() {
        val result = resolve(classification = ProgressionClassification.FIRST_SESSION)
        assertEquals(ActionSignal.FirstSession, result)
    }

    @Test
    fun `given a classification of the range without range signal, when resolving, then no signal of HU-10 appears`() {
        listOf(
            ProgressionClassification.PROGRESSION,
            ProgressionClassification.CONSOLIDATION,
            ProgressionClassification.NO_PROGRESS,
            ProgressionClassification.WEIGHT_ADJUSTED,
        ).forEach { classification ->
            val result = resolve(classification = classification)
            assertTrue("$classification", result !is ActionSignal.ProgressInReps)
            assertTrue("$classification", result !is ActionSignal.MaintainLoad)
        }
    }

    @Test
    fun `given an isometric exercise, when resolving with a range reading, then the seconds signal is kept`() {
        // CA-46.16, QA-28: los isométricos miden resistencia y conservan su progresión por segundos
        val result = resolve(
            classification = ProgressionClassification.POSITIVE_PROGRESSION,
            isIsometric = true,
            totalReps = 90,
            setCount = 3,
            rangeSignal = RangeSignal.Increase(4),
        )
        assertEquals(ActionSignal.IsometricSignal(3, 30), result)
    }
}
