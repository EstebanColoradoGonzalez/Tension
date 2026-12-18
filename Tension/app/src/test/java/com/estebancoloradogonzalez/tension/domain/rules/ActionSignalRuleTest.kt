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

    // --- Escenario 10: estándar DU cumplido ---
    @Test
    fun `resolve — standard DU met → IncreaseLoad(62_5)`() {
        val result = resolve(
            classification = ProgressionClassification.POSITIVE_PROGRESSION,
            prescribedLoadKg = 62.5,
            avgWeightKg = 60.0,
        )
        assertEquals(ActionSignal.IncreaseLoad(62.5), result)
    }

    // --- Escenario 11: estándar DU NO cumplido + progresión ---
    @Test
    fun `resolve — standard DU not met + positive → ProgressInReps`() {
        val result = resolve(
            classification = ProgressionClassification.POSITIVE_PROGRESSION,
            prescribedLoadKg = 60.0,
            avgWeightKg = 60.0,
        )
        assertEquals(ActionSignal.ProgressInReps, result)
    }

    // --- Escenario 12: estándar DU NO cumplido + mantenimiento ---
    @Test
    fun `resolve — standard DU not met + maintenance → MaintainLoad with reps message`() {
        val result = resolve(
            classification = ProgressionClassification.MAINTENANCE,
            prescribedLoadKg = 60.0,
            avgWeightKg = 60.0,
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
            avgWeightKg = 60.0,
        )

        // Then
        assertEquals(ActionSignal.MaintainLoad("Mantener carga"), result)
    }

    // --- Escenario 15: boundary tolerance (0.01 diff NOT > TOLERANCE) ---
    @Test
    fun `resolve — standard prescribed exactly 0_01 above avg → ProgressInReps (not IncreaseLoad)`() {
        val result = resolve(
            classification = ProgressionClassification.POSITIVE_PROGRESSION,
            prescribedLoadKg = 60.01,
            avgWeightKg = 60.0,
        )
        assertEquals(ActionSignal.ProgressInReps, result)
    }

    // --- Escenario 16: estándar prescribedLoadKg == null + mantenimiento ---
    @Test
    fun `resolve — standard null prescribed + maintenance → MaintainLoad`() {
        val result = resolve(
            classification = ProgressionClassification.MAINTENANCE,
            prescribedLoadKg = null,
            avgWeightKg = 60.0,
        )
        assertEquals(
            ActionSignal.MaintainLoad("Mantener carga — progresar en reps"),
            result,
        )
    }

    // --- Escenario 17: estándar prescribedLoadKg == avgWeightKg + progresión ---
    @Test
    fun `resolve — standard prescribed equals avg + positive → ProgressInReps`() {
        val result = resolve(
            classification = ProgressionClassification.POSITIVE_PROGRESSION,
            prescribedLoadKg = 60.0,
            avgWeightKg = 60.0,
        )
        assertEquals(ActionSignal.ProgressInReps, result)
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
        val result = resolve(classification = classification, avgWeightKg = 120.0)

        // Then — the signal it always showed for a regression, never a deload suggestion
        assertEquals(ActionSignal.MaintainLoad("Mantener carga"), result)
    }

    @Test
    fun `given a regression read below the range, when resolving, then the range signal prevails as today`() {
        // Given
        val rangeSignal = RangeSignal.Decrease

        // When
        val result = resolve(
            classification = ProgressionClassification.REGRESSION,
            avgWeightKg = 120.0,
            rangeSignal = rangeSignal,
        )

        // Then
        assertEquals(ActionSignal.DecreaseLoad, result)
    }

    // --- Helper factory ---
    private fun resolve(
        classification: ProgressionClassification? = ProgressionClassification.MAINTENANCE,
        prescribedLoadKg: Double? = null,
        avgWeightKg: Double = 0.0,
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
            prescribedLoadKg = prescribedLoadKg,
            avgWeightKg = avgWeightKg,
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
    fun `given an increase by range, when resolving, then the target is the prescribed load`() {
        val result = resolve(
            classification = ProgressionClassification.MAINTENANCE,
            prescribedLoadKg = 62.5,
            avgWeightKg = 60.0,
            rangeSignal = RangeSignal.Increase(4),
        )
        assertEquals(ActionSignal.IncreaseLoad(62.5, 4), result)
    }

    @Test
    fun `given an isometric exercise, when resolving with a range reading, then the seconds signal is kept`() {
        // CA-46.16, QA-28: los isométricos miden resistencia y conservan su progresión por segundos
        val result = resolve(
            classification = ProgressionClassification.POSITIVE_PROGRESSION,
            isIsometric = true,
            totalReps = 90,
            setCount = 3,
            rangeSignal = RangeSignal.Decrease,
        )
        assertEquals(ActionSignal.IsometricSignal(3, 30), result)
    }
}
