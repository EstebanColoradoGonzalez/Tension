package com.estebancoloradogonzalez.tension.domain.rules

import com.estebancoloradogonzalez.tension.domain.model.ExerciseSessionData
import com.estebancoloradogonzalez.tension.domain.model.ProgressionClassification
import com.estebancoloradogonzalez.tension.domain.model.SetData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressionClassificationRuleTest {

    // ──────────────────────────────────────────────────────────────
    // Helper factories
    // ──────────────────────────────────────────────────────────────

    private fun sessionData(vararg sets: SetData) =
        ExerciseSessionData(sets = sets.toList())

    private fun set(weightKg: Double = 40.0, reps: Int = 10, rir: Int = 2) =
        SetData(weightKg = weightKg, reps = reps, rir = rir)

    // ──────────────────────────────────────────────────────────────
    // classify() — dispatcher tests
    // ──────────────────────────────────────────────────────────────

    @Test
    fun `classify returns null when previous is null`() {
        val current = sessionData(set())
        val result = ProgressionClassificationRule.classify(
            current = current,
            previous = null,
            isBodyweight = false,
            isIsometric = false,
        )
        assertNull(result)
    }

    @Test
    fun `classify returns null when previous sets are empty`() {
        val current = sessionData(set())
        val previous = sessionData()
        val result = ProgressionClassificationRule.classify(
            current = current,
            previous = previous,
            isBodyweight = false,
            isIsometric = false,
        )
        assertNull(result)
    }

    @Test
    fun `classify returns null when current sets are empty`() {
        val current = sessionData()
        val previous = sessionData(set())
        val result = ProgressionClassificationRule.classify(
            current = current,
            previous = previous,
            isBodyweight = false,
            isIsometric = false,
        )
        assertNull(result)
    }

    @Test
    fun `classify dispatches to isometric when isIsometric is true`() {
        val current = sessionData(
            set(weightKg = 0.0, reps = 40, rir = 2),
            set(weightKg = 0.0, reps = 40, rir = 2),
            set(weightKg = 0.0, reps = 40, rir = 2),
            set(weightKg = 0.0, reps = 40, rir = 2),
        )
        val previous = sessionData(
            set(weightKg = 0.0, reps = 35, rir = 2),
            set(weightKg = 0.0, reps = 35, rir = 2),
            set(weightKg = 0.0, reps = 35, rir = 2),
            set(weightKg = 0.0, reps = 35, rir = 2),
        )
        val result = ProgressionClassificationRule.classify(
            current = current,
            previous = previous,
            isBodyweight = true,
            isIsometric = true,
        )
        assertEquals(ProgressionClassification.POSITIVE_PROGRESSION, result)
    }

    // ──────────────────────────────────────────────────────────────
    // classifyStandard tests
    // ──────────────────────────────────────────────────────────────

    @Test
    fun `standard — weight increased with stable RIR → POSITIVE_PROGRESSION`() {
        val current = sessionData(
            set(weightKg = 42.5, reps = 10, rir = 2),
            set(weightKg = 42.5, reps = 10, rir = 2),
            set(weightKg = 42.5, reps = 10, rir = 2),
            set(weightKg = 42.5, reps = 10, rir = 2),
        )
        val previous = sessionData(
            set(weightKg = 40.0, reps = 10, rir = 2),
            set(weightKg = 40.0, reps = 10, rir = 2),
            set(weightKg = 40.0, reps = 10, rir = 2),
            set(weightKg = 40.0, reps = 10, rir = 2),
        )
        assertEquals(
            ProgressionClassification.POSITIVE_PROGRESSION,
            ProgressionClassificationRule.classify(current, previous, false, false),
        )
    }

    @Test
    fun `standard — same weight more reps stable RIR → POSITIVE_PROGRESSION`() {
        val current = sessionData(
            set(weightKg = 40.0, reps = 12, rir = 2),
            set(weightKg = 40.0, reps = 12, rir = 2),
            set(weightKg = 40.0, reps = 11, rir = 2),
            set(weightKg = 40.0, reps = 10, rir = 2),
        )
        val previous = sessionData(
            set(weightKg = 40.0, reps = 10, rir = 2),
            set(weightKg = 40.0, reps = 10, rir = 2),
            set(weightKg = 40.0, reps = 10, rir = 2),
            set(weightKg = 40.0, reps = 10, rir = 2),
        )
        assertEquals(
            ProgressionClassification.POSITIVE_PROGRESSION,
            ProgressionClassificationRule.classify(current, previous, false, false),
        )
    }

    @Test
    fun `given a raise and a RIR rise of 1_5, when classifying standard, then it is positive progression`() {
        val current = sessionData(
            set(weightKg = 42.5, reps = 10, rir = 4),
            set(weightKg = 42.5, reps = 10, rir = 4),
            set(weightKg = 42.5, reps = 10, rir = 4),
            set(weightKg = 42.5, reps = 10, rir = 4),
        )
        val previous = sessionData(
            set(weightKg = 40.0, reps = 10, rir = 2),
            set(weightKg = 40.0, reps = 10, rir = 2),
            set(weightKg = 40.0, reps = 10, rir = 2),
            set(weightKg = 40.0, reps = 10, rir = 2),
        )
        assertEquals(
            ProgressionClassification.POSITIVE_PROGRESSION,
            ProgressionClassificationRule.classify(current, previous, false, false),
        )
    }

    @Test
    fun `standard — same weight same reps stable RIR → MAINTENANCE`() {
        val current = sessionData(
            set(weightKg = 40.0, reps = 10, rir = 2),
            set(weightKg = 40.0, reps = 10, rir = 2),
            set(weightKg = 40.0, reps = 10, rir = 2),
            set(weightKg = 40.0, reps = 10, rir = 2),
        )
        val previous = sessionData(
            set(weightKg = 40.0, reps = 10, rir = 2),
            set(weightKg = 40.0, reps = 10, rir = 2),
            set(weightKg = 40.0, reps = 10, rir = 2),
            set(weightKg = 40.0, reps = 10, rir = 2),
        )
        assertEquals(
            ProgressionClassification.MAINTENANCE,
            ProgressionClassificationRule.classify(current, previous, false, false),
        )
    }

    @Test
    fun `standard — weight decreased → REGRESSION`() {
        val current = sessionData(
            set(weightKg = 37.5, reps = 10, rir = 2),
            set(weightKg = 37.5, reps = 10, rir = 2),
            set(weightKg = 37.5, reps = 10, rir = 2),
            set(weightKg = 37.5, reps = 10, rir = 2),
        )
        val previous = sessionData(
            set(weightKg = 40.0, reps = 10, rir = 2),
            set(weightKg = 40.0, reps = 10, rir = 2),
            set(weightKg = 40.0, reps = 10, rir = 2),
            set(weightKg = 40.0, reps = 10, rir = 2),
        )
        assertEquals(
            ProgressionClassification.REGRESSION,
            ProgressionClassificationRule.classify(current, previous, false, false),
        )
    }

    @Test
    fun `standard — same weight fewer reps → REGRESSION`() {
        val current = sessionData(
            set(weightKg = 40.0, reps = 8, rir = 2),
            set(weightKg = 40.0, reps = 8, rir = 2),
            set(weightKg = 40.0, reps = 8, rir = 2),
            set(weightKg = 40.0, reps = 8, rir = 2),
        )
        val previous = sessionData(
            set(weightKg = 40.0, reps = 10, rir = 2),
            set(weightKg = 40.0, reps = 10, rir = 2),
            set(weightKg = 40.0, reps = 10, rir = 2),
            set(weightKg = 40.0, reps = 10, rir = 2),
        )
        assertEquals(
            ProgressionClassification.REGRESSION,
            ProgressionClassificationRule.classify(current, previous, false, false),
        )
    }

    @Test
    fun `given same weight and reps and a RIR rise of 1_5, when classifying standard, then it is maintenance`() {
        val current = sessionData(
            set(weightKg = 40.0, reps = 10, rir = 4),
            set(weightKg = 40.0, reps = 10, rir = 4),
            set(weightKg = 40.0, reps = 10, rir = 4),
            set(weightKg = 40.0, reps = 10, rir = 4),
        )
        val previous = sessionData(
            set(weightKg = 40.0, reps = 10, rir = 2),
            set(weightKg = 40.0, reps = 10, rir = 2),
            set(weightKg = 40.0, reps = 10, rir = 2),
            set(weightKg = 40.0, reps = 10, rir = 2),
        )
        assertEquals(
            ProgressionClassification.MAINTENANCE,
            ProgressionClassificationRule.classify(current, previous, false, false),
        )
    }

    @Test
    fun `standard — weight increased reps decreased stable RIR → POSITIVE_PROGRESSION`() {
        val current = sessionData(
            set(weightKg = 42.5, reps = 8, rir = 2),
            set(weightKg = 42.5, reps = 8, rir = 2),
            set(weightKg = 42.5, reps = 8, rir = 2),
            set(weightKg = 42.5, reps = 8, rir = 2),
        )
        val previous = sessionData(
            set(weightKg = 40.0, reps = 12, rir = 2),
            set(weightKg = 40.0, reps = 12, rir = 2),
            set(weightKg = 40.0, reps = 12, rir = 2),
            set(weightKg = 40.0, reps = 12, rir = 2),
        )
        assertEquals(
            ProgressionClassification.POSITIVE_PROGRESSION,
            ProgressionClassificationRule.classify(current, previous, false, false),
        )
    }

    // ──────────────────────────────────────────────────────────────
    // classifyBodyweight tests
    // ──────────────────────────────────────────────────────────────

    @Test
    fun `bodyweight — total reps increased stable RIR → POSITIVE_PROGRESSION`() {
        val current = sessionData(
            set(weightKg = 0.0, reps = 15, rir = 2),
            set(weightKg = 0.0, reps = 14, rir = 2),
            set(weightKg = 0.0, reps = 13, rir = 2),
            set(weightKg = 0.0, reps = 12, rir = 2),
        )
        val previous = sessionData(
            set(weightKg = 0.0, reps = 12, rir = 2),
            set(weightKg = 0.0, reps = 12, rir = 2),
            set(weightKg = 0.0, reps = 12, rir = 2),
            set(weightKg = 0.0, reps = 12, rir = 2),
        )
        assertEquals(
            ProgressionClassification.POSITIVE_PROGRESSION,
            ProgressionClassificationRule.classify(current, previous, true, false),
        )
    }

    @Test
    fun `bodyweight — same reps stable RIR → MAINTENANCE`() {
        val current = sessionData(
            set(weightKg = 0.0, reps = 12, rir = 2),
            set(weightKg = 0.0, reps = 12, rir = 2),
            set(weightKg = 0.0, reps = 12, rir = 2),
            set(weightKg = 0.0, reps = 12, rir = 2),
        )
        val previous = sessionData(
            set(weightKg = 0.0, reps = 12, rir = 2),
            set(weightKg = 0.0, reps = 12, rir = 2),
            set(weightKg = 0.0, reps = 12, rir = 2),
            set(weightKg = 0.0, reps = 12, rir = 2),
        )
        assertEquals(
            ProgressionClassification.MAINTENANCE,
            ProgressionClassificationRule.classify(current, previous, true, false),
        )
    }

    @Test
    fun `bodyweight — fewer reps → REGRESSION`() {
        val current = sessionData(
            set(weightKg = 0.0, reps = 10, rir = 2),
            set(weightKg = 0.0, reps = 10, rir = 2),
            set(weightKg = 0.0, reps = 10, rir = 2),
            set(weightKg = 0.0, reps = 10, rir = 2),
        )
        val previous = sessionData(
            set(weightKg = 0.0, reps = 12, rir = 2),
            set(weightKg = 0.0, reps = 12, rir = 2),
            set(weightKg = 0.0, reps = 12, rir = 2),
            set(weightKg = 0.0, reps = 12, rir = 2),
        )
        assertEquals(
            ProgressionClassification.REGRESSION,
            ProgressionClassificationRule.classify(current, previous, true, false),
        )
    }

    @Test
    fun `given the same reps with a RIR rise of 1_5, when classifying a bodyweight exercise, then it is maintenance`() {
        val current = sessionData(
            set(weightKg = 0.0, reps = 12, rir = 4),
            set(weightKg = 0.0, reps = 12, rir = 4),
            set(weightKg = 0.0, reps = 12, rir = 4),
            set(weightKg = 0.0, reps = 12, rir = 4),
        )
        val previous = sessionData(
            set(weightKg = 0.0, reps = 12, rir = 2),
            set(weightKg = 0.0, reps = 12, rir = 2),
            set(weightKg = 0.0, reps = 12, rir = 2),
            set(weightKg = 0.0, reps = 12, rir = 2),
        )
        assertEquals(
            ProgressionClassification.MAINTENANCE,
            ProgressionClassificationRule.classify(current, previous, true, false),
        )
    }

    @Test
    fun `given more reps and a RIR rise of 1_5, when classifying bodyweight, then it is positive progression`() {
        val current = sessionData(
            set(weightKg = 0.0, reps = 14, rir = 4),
            set(weightKg = 0.0, reps = 14, rir = 4),
            set(weightKg = 0.0, reps = 14, rir = 4),
            set(weightKg = 0.0, reps = 14, rir = 4),
        )
        val previous = sessionData(
            set(weightKg = 0.0, reps = 12, rir = 2),
            set(weightKg = 0.0, reps = 12, rir = 2),
            set(weightKg = 0.0, reps = 12, rir = 2),
            set(weightKg = 0.0, reps = 12, rir = 2),
        )
        assertEquals(
            ProgressionClassification.POSITIVE_PROGRESSION,
            ProgressionClassificationRule.classify(current, previous, true, false),
        )
    }

    // ──────────────────────────────────────────────────────────────
    // classifyIsometric tests
    // ──────────────────────────────────────────────────────────────

    @Test
    fun `isometric — seconds increased stable RIR → POSITIVE_PROGRESSION`() {
        val current = sessionData(
            set(weightKg = 0.0, reps = 40, rir = 2),
            set(weightKg = 0.0, reps = 40, rir = 2),
            set(weightKg = 0.0, reps = 40, rir = 2),
            set(weightKg = 0.0, reps = 40, rir = 2),
        )
        val previous = sessionData(
            set(weightKg = 0.0, reps = 35, rir = 2),
            set(weightKg = 0.0, reps = 35, rir = 2),
            set(weightKg = 0.0, reps = 35, rir = 2),
            set(weightKg = 0.0, reps = 35, rir = 2),
        )
        assertEquals(
            ProgressionClassification.POSITIVE_PROGRESSION,
            ProgressionClassificationRule.classify(current, previous, true, true),
        )
    }

    @Test
    fun `isometric — same seconds stable RIR → MAINTENANCE`() {
        val current = sessionData(
            set(weightKg = 0.0, reps = 35, rir = 2),
            set(weightKg = 0.0, reps = 35, rir = 2),
            set(weightKg = 0.0, reps = 35, rir = 2),
            set(weightKg = 0.0, reps = 35, rir = 2),
        )
        val previous = sessionData(
            set(weightKg = 0.0, reps = 35, rir = 2),
            set(weightKg = 0.0, reps = 35, rir = 2),
            set(weightKg = 0.0, reps = 35, rir = 2),
            set(weightKg = 0.0, reps = 35, rir = 2),
        )
        assertEquals(
            ProgressionClassification.MAINTENANCE,
            ProgressionClassificationRule.classify(current, previous, true, true),
        )
    }

    @Test
    fun `isometric — seconds decreased → REGRESSION`() {
        val current = sessionData(
            set(weightKg = 0.0, reps = 30, rir = 2),
            set(weightKg = 0.0, reps = 30, rir = 2),
            set(weightKg = 0.0, reps = 30, rir = 2),
            set(weightKg = 0.0, reps = 30, rir = 2),
        )
        val previous = sessionData(
            set(weightKg = 0.0, reps = 35, rir = 2),
            set(weightKg = 0.0, reps = 35, rir = 2),
            set(weightKg = 0.0, reps = 35, rir = 2),
            set(weightKg = 0.0, reps = 35, rir = 2),
        )
        assertEquals(
            ProgressionClassification.REGRESSION,
            ProgressionClassificationRule.classify(current, previous, true, true),
        )
    }

    @Test
    fun `given the same seconds with a RIR rise of 1_5, when classifying an isometric, then it is maintenance`() {
        val current = sessionData(
            set(weightKg = 0.0, reps = 35, rir = 4),
            set(weightKg = 0.0, reps = 35, rir = 4),
            set(weightKg = 0.0, reps = 35, rir = 4),
            set(weightKg = 0.0, reps = 35, rir = 4),
        )
        val previous = sessionData(
            set(weightKg = 0.0, reps = 35, rir = 2),
            set(weightKg = 0.0, reps = 35, rir = 2),
            set(weightKg = 0.0, reps = 35, rir = 2),
            set(weightKg = 0.0, reps = 35, rir = 2),
        )
        assertEquals(
            ProgressionClassification.MAINTENANCE,
            ProgressionClassificationRule.classify(current, previous, true, true),
        )
    }

    @Test
    fun `given more seconds with a RIR rise of 1_5, when classifying an isometric, then it is positive progression`() {
        val current = sessionData(
            set(weightKg = 0.0, reps = 40, rir = 4),
            set(weightKg = 0.0, reps = 40, rir = 4),
            set(weightKg = 0.0, reps = 40, rir = 4),
            set(weightKg = 0.0, reps = 40, rir = 4),
        )
        val previous = sessionData(
            set(weightKg = 0.0, reps = 35, rir = 2),
            set(weightKg = 0.0, reps = 35, rir = 2),
            set(weightKg = 0.0, reps = 35, rir = 2),
            set(weightKg = 0.0, reps = 35, rir = 2),
        )
        assertEquals(
            ProgressionClassification.POSITIVE_PROGRESSION,
            ProgressionClassificationRule.classify(current, previous, true, true),
        )
    }

    // ──────────────────────────────────────────────────────────────
    // isIsometricMastered tests
    // ──────────────────────────────────────────────────────────────

    @Test
    fun `isIsometricMastered — 4 sets all ge 45s → true`() {
        val data = sessionData(
            set(reps = 45), set(reps = 50), set(reps = 45), set(reps = 46),
        )
        assertTrue(ProgressionClassificationRule.isIsometricMastered(data))
    }

    @Test
    fun `isIsometricMastered — 4 sets one below 45s → false`() {
        val data = sessionData(
            set(reps = 45), set(reps = 44), set(reps = 45), set(reps = 45),
        )
        assertFalse(ProgressionClassificationRule.isIsometricMastered(data))
    }

    @Test
    fun `isIsometricMastered — 3 sets all ge 45s → false (incomplete)`() {
        val data = sessionData(
            set(reps = 45), set(reps = 45), set(reps = 45),
        )
        assertFalse(ProgressionClassificationRule.isIsometricMastered(data))
    }

    // ──────────────────────────────────────────────────────────────
    // resolveNewProgressionState tests
    // ──────────────────────────────────────────────────────────────

    @Test
    fun `state — isometric mastered → MASTERED, counter 0`() {
        val (status, counter) = ProgressionClassificationRule.resolveNewProgressionState(
            currentStatus = "IN_PROGRESSION",
            currentCounter = 2,
            classification = ProgressionClassification.POSITIVE_PROGRESSION,
            isIsometric = true,
            isMastered = true,
            plateauThreshold = 3,
        )
        assertEquals("MASTERED", status)
        assertEquals(0, counter)
    }

    @Test
    fun `state — null classification → no change`() {
        val (status, counter) = ProgressionClassificationRule.resolveNewProgressionState(
            currentStatus = "NO_HISTORY",
            currentCounter = 0,
            classification = null,
            isIsometric = false,
            isMastered = false,
            plateauThreshold = 3,
        )
        assertEquals("NO_HISTORY", status)
        assertEquals(0, counter)
    }

    @Test
    fun `given a pair that keeps stalling, when its state is updated, then it reaches the plateau`() {
        // Given — CA-51.08, QA-11: Press de Banca Plano 24 kg 10·9 four sessions in a row
        var state = "IN_PROGRESSION" to 0
        val classifications = listOf(
            ProgressionClassification.MAINTENANCE,
            ProgressionClassification.MAINTENANCE,
            ProgressionClassification.REGRESSION,
        )

        // When
        classifications.forEach { classification ->
            state = ProgressionClassificationRule.resolveNewProgressionState(
                currentStatus = state.first,
                currentCounter = state.second,
                classification = classification,
                isIsometric = false,
                isMastered = false,
                plateauThreshold = 3,
            )
        }

        // Then
        assertEquals("IN_PLATEAU", state.first)
        assertEquals(3, state.second)
    }

    @Test
    fun `state — MASTERED with any classification → no change (terminal)`() {
        val (status, counter) = ProgressionClassificationRule.resolveNewProgressionState(
            currentStatus = "MASTERED",
            currentCounter = 0,
            classification = ProgressionClassification.REGRESSION,
            isIsometric = true,
            isMastered = false,
            plateauThreshold = 3,
        )
        assertEquals("MASTERED", status)
        assertEquals(0, counter)
    }

    @Test
    fun `state — POSITIVE_PROGRESSION → IN_PROGRESSION, counter 0`() {
        val (status, counter) = ProgressionClassificationRule.resolveNewProgressionState(
            currentStatus = "IN_PROGRESSION",
            currentCounter = 2,
            classification = ProgressionClassification.POSITIVE_PROGRESSION,
            isIsometric = false,
            isMastered = false,
            plateauThreshold = 3,
        )
        assertEquals("IN_PROGRESSION", status)
        assertEquals(0, counter)
    }

    @Test
    fun `state — NO_HISTORY + MAINTENANCE → NO_HISTORY, counter 1`() {
        val (status, counter) = ProgressionClassificationRule.resolveNewProgressionState(
            currentStatus = "NO_HISTORY",
            currentCounter = 0,
            classification = ProgressionClassification.MAINTENANCE,
            isIsometric = false,
            isMastered = false,
            plateauThreshold = 3,
        )
        assertEquals("NO_HISTORY", status)
        assertEquals(1, counter)
    }

    @Test
    fun `state — IN_PROGRESSION + MAINTENANCE x2 → counter 2, status unchanged`() {
        val (status1, counter1) = ProgressionClassificationRule.resolveNewProgressionState(
            currentStatus = "IN_PROGRESSION",
            currentCounter = 0,
            classification = ProgressionClassification.MAINTENANCE,
            isIsometric = false,
            isMastered = false,
            plateauThreshold = 3,
        )
        assertEquals("IN_PROGRESSION", status1)
        assertEquals(1, counter1)

        val (status2, counter2) = ProgressionClassificationRule.resolveNewProgressionState(
            currentStatus = status1,
            currentCounter = counter1,
            classification = ProgressionClassification.MAINTENANCE,
            isIsometric = false,
            isMastered = false,
            plateauThreshold = 3,
        )
        assertEquals("IN_PROGRESSION", status2)
        assertEquals(2, counter2)
    }

    @Test
    fun `state — IN_PROGRESSION + REGRESSION x3 → IN_PLATEAU, counter 3`() {
        var status = "IN_PROGRESSION"
        var counter = 0

        repeat(3) {
            val (newStatus, newCounter) =
                ProgressionClassificationRule.resolveNewProgressionState(
                    currentStatus = status,
                    currentCounter = counter,
                    classification = ProgressionClassification.REGRESSION,
                    isIsometric = false,
                    isMastered = false,
                    plateauThreshold = 3,
                )
            status = newStatus
            counter = newCounter
        }

        assertEquals("IN_PLATEAU", status)
        assertEquals(3, counter)
    }

    @Test
    fun `state — IN_PLATEAU + POSITIVE_PROGRESSION → IN_PROGRESSION, counter 0`() {
        val (status, counter) = ProgressionClassificationRule.resolveNewProgressionState(
            currentStatus = "IN_PLATEAU",
            currentCounter = 3,
            classification = ProgressionClassification.POSITIVE_PROGRESSION,
            isIsometric = false,
            isMastered = false,
            plateauThreshold = 3,
        )
        assertEquals("IN_PROGRESSION", status)
        assertEquals(0, counter)
    }

    @Test
    fun `state — counter continues past 3 for escalated actions`() {
        var status = "IN_PLATEAU"
        var counter = 3

        val (newStatus, newCounter) = ProgressionClassificationRule.resolveNewProgressionState(
            currentStatus = status,
            currentCounter = counter,
            classification = ProgressionClassification.MAINTENANCE,
            isIsometric = false,
            isMastered = false,
            plateauThreshold = 3,
        )

        assertEquals("IN_PLATEAU", newStatus)
        assertEquals(4, newCounter)
    }

    // ──────────────────────────────────────────────────────────────
    // Configurable plateau threshold (HU-32)
    // ──────────────────────────────────────────────────────────────

    private fun accumulate(
        startStatus: String,
        startCounter: Int,
        times: Int,
        plateauThreshold: Int,
        classification: ProgressionClassification = ProgressionClassification.MAINTENANCE,
    ): Pair<String, Int> {
        var status = startStatus
        var counter = startCounter
        repeat(times) {
            val (newStatus, newCounter) =
                ProgressionClassificationRule.resolveNewProgressionState(
                    currentStatus = status,
                    currentCounter = counter,
                    classification = classification,
                    isIsometric = false,
                    isMastered = false,
                    plateauThreshold = plateauThreshold,
                )
            status = newStatus
            counter = newCounter
        }
        return status to counter
    }

    @Test
    fun `given base threshold 5, when four maintenance sessions accumulate, then no plateau is declared`() {
        val (status, counter) = accumulate("IN_PROGRESSION", 0, times = 4, plateauThreshold = 5)

        assertEquals("IN_PROGRESSION", status)
        assertEquals(4, counter)
    }

    @Test
    fun `given base threshold 5, when the fifth maintenance session closes, then the plateau is declared`() {
        val (status, counter) = accumulate("IN_PROGRESSION", 0, times = 5, plateauThreshold = 5)

        assertEquals("IN_PLATEAU", status)
        assertEquals(5, counter)
    }

    @Test
    fun `given a medium difficulty threshold of 8, when five sessions accumulate, then no plateau is declared`() {
        val (status, counter) = accumulate("IN_PROGRESSION", 0, times = 5, plateauThreshold = 8)

        assertEquals("IN_PROGRESSION", status)
        assertEquals(5, counter)
    }

    @Test
    fun `given a medium difficulty threshold of 8, when the eighth session closes, then the plateau is declared`() {
        val (status, counter) = accumulate("IN_PROGRESSION", 0, times = 8, plateauThreshold = 8)

        assertEquals("IN_PLATEAU", status)
        assertEquals(8, counter)
    }

    @Test
    fun `given a high difficulty threshold of 10, when nine sessions accumulate, then no plateau is declared`() {
        val (status, counter) = accumulate("IN_PROGRESSION", 0, times = 9, plateauThreshold = 10)

        assertEquals("IN_PROGRESSION", status)
        assertEquals(9, counter)
    }

    @Test
    fun `given a high difficulty threshold of 10, when the tenth session closes, then the plateau is declared`() {
        val (status, counter) = accumulate("IN_PROGRESSION", 0, times = 10, plateauThreshold = 10)

        assertEquals("IN_PLATEAU", status)
        assertEquals(10, counter)
    }

    // CA-32.07 — changing the difficulty re-evaluates without resetting the counter

    @Test
    fun `given 6 sessions accumulated under threshold 10, when the difficulty drops to threshold 5, then the plateau is declared keeping the counter`() {
        val (status, counter) = ProgressionClassificationRule.resolveNewProgressionState(
            currentStatus = "IN_PROGRESSION",
            currentCounter = 6,
            classification = ProgressionClassification.MAINTENANCE,
            isIsometric = false,
            isMastered = false,
            plateauThreshold = 5,
        )

        assertEquals("IN_PLATEAU", status)
        assertEquals(7, counter)
    }

    @Test
    fun `given a plateau reached under threshold 5, when the difficulty rises to threshold 10, then the counter keeps accumulating`() {
        val (status, counter) = ProgressionClassificationRule.resolveNewProgressionState(
            currentStatus = "IN_PLATEAU",
            currentCounter = 5,
            classification = ProgressionClassification.MAINTENANCE,
            isIsometric = false,
            isMastered = false,
            plateauThreshold = 10,
        )

        assertEquals("IN_PLATEAU", status)
        assertEquals(6, counter)
    }

    // CA-32.08 — positive progression resets the counter

    @Test
    fun `given a counter of 7 under the new thresholds, when positive progression is registered, then the counter resets to zero`() {
        val (status, counter) = ProgressionClassificationRule.resolveNewProgressionState(
            currentStatus = "IN_PROGRESSION",
            currentCounter = 7,
            classification = ProgressionClassification.POSITIVE_PROGRESSION,
            isIsometric = false,
            isMastered = false,
            plateauThreshold = 10,
        )

        assertEquals("IN_PROGRESSION", status)
        assertEquals(0, counter)
    }

    // CA-32.09 — the mastered state stays out of the evaluation

    @Test
    fun `given a mastered exercise, when the new thresholds apply, then its state and counter stay untouched`() {
        val (status, counter) = ProgressionClassificationRule.resolveNewProgressionState(
            currentStatus = "MASTERED",
            currentCounter = 9,
            classification = ProgressionClassification.REGRESSION,
            isIsometric = true,
            isMastered = false,
            plateauThreshold = 5,
        )

        assertEquals("MASTERED", status)
        assertEquals(9, counter)
    }

    // ──────────────────────────────────────────────────────────────
    // HU-53 — the plateau counter only grows on «Sin avance» (CA-53.07)
    // ──────────────────────────────────────────────────────────────

    private fun next(
        status: String,
        counter: Int,
        classification: ProgressionClassification,
        threshold: Int = 10,
    ) = ProgressionClassificationRule.resolveNewProgressionState(
        currentStatus = status,
        currentCounter = counter,
        classification = classification,
        isIsometric = false,
        isMastered = false,
        plateauThreshold = threshold,
    )

    @Test
    fun `given N-1 sessions without progress, when one more closes, then the pair plateaus at N and not before`() {
        // QA-12: the first session plus N-1 identical sessions do not plateau; the N-th does
        var state = next("NO_HISTORY", 0, ProgressionClassification.FIRST_SESSION)
        assertEquals("NO_HISTORY" to 0, state)
        repeat(9) { state = next(state.first, state.second, ProgressionClassification.NO_PROGRESS) }
        assertEquals(9, state.second)
        assertFalse(state.first == "IN_PLATEAU")

        state = next(state.first, state.second, ProgressionClassification.NO_PROGRESS)

        assertEquals("IN_PLATEAU" to 10, state)
    }

    @Test
    fun `given a counter of 9, when any reading but no progress closes, then it goes back to zero`() {
        // QA-13: progression, consolidation, weight adjusted and a raise (progression) reset it
        listOf(
            ProgressionClassification.PROGRESSION,
            ProgressionClassification.CONSOLIDATION,
            ProgressionClassification.WEIGHT_ADJUSTED,
        ).forEach { classification ->
            assertEquals("$classification", "IN_PROGRESSION" to 0, next("IN_PROGRESSION", 9, classification))
        }
    }

    @Test
    fun `given a plateaued pair, when a progression closes, then the pair leaves the plateau`() {
        // QA-15: the alert resolves itself because the counter resets
        assertEquals("IN_PROGRESSION" to 0, next("IN_PLATEAU", 10, ProgressionClassification.PROGRESSION))
        assertEquals("IN_PROGRESSION" to 0, next("IN_PLATEAU", 10, ProgressionClassification.WEIGHT_ADJUSTED))
    }

    @Test
    fun `given a different threshold, when sessions without progress accumulate, then it plateaus at that N`() {
        // QA-12: N = 15 (medium) and N = 8 (base configured to 8)
        listOf(15, 8, 20).forEach { threshold ->
            var state = "IN_PROGRESSION" to 0
            repeat(threshold - 1) {
                state = next(state.first, state.second, ProgressionClassification.NO_PROGRESS, threshold)
            }
            assertFalse("N=$threshold", state.first == "IN_PLATEAU")
            state = next(state.first, state.second, ProgressionClassification.NO_PROGRESS, threshold)
            assertEquals("N=$threshold", "IN_PLATEAU", state.first)
        }
    }
}
