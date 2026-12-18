package com.estebancoloradogonzalez.tension.domain.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * HU-54 (CA-54.07): the prefilled weight — and the one the session list and the preview show —
 * is the last weight registered with the pair. No proposed load comes first any more.
 */
class PrefilledLoadRuleTest {

    @Test
    fun `given a previous set of the pair in the session, when resolved, then it is that weight`() {
        // Given / When — QA-14 row 1, QA-09: set 2 opens with the weight of set 1
        val result = PrefilledLoadRule.resolve(lastWeightInSessionKg = 25.0, lastWeightInPreviousSessionKg = 22.5)

        // Then
        assertEquals(25.0, result!!, DELTA)
    }

    @Test
    fun `given no set of the pair in the session, when resolved, then it is the last of its previous session`() {
        // Given / When — QA-14 row 2, QA-10: the weight lowered in the last set of the pair
        val result = PrefilledLoadRule.resolve(lastWeightInSessionKg = null, lastWeightInPreviousSessionKg = 22.5)

        // Then
        assertEquals(22.5, result!!, DELTA)
    }

    @Test
    fun `given a pair mastered at 20 kg, when resolved, then it is 20 kg and never a proposed raise`() {
        // Given / When — QA-03: before HU-54 the field proposed 22.5 kg
        val result = PrefilledLoadRule.resolve(lastWeightInSessionKg = null, lastWeightInPreviousSessionKg = 20.0)

        // Then
        assertEquals(20.0, result!!, DELTA)
    }

    @Test
    fun `given a pair without history, when resolved, then there is nothing to prefill`() {
        // Given / When / Then
        assertNull(PrefilledLoadRule.resolve(lastWeightInSessionKg = null, lastWeightInPreviousSessionKg = null))
    }

    private companion object {
        const val DELTA = 0.001
    }
}
