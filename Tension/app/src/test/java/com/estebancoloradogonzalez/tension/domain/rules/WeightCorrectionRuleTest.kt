package com.estebancoloradogonzalez.tension.domain.rules

import com.estebancoloradogonzalez.tension.domain.model.WeightUnit
import com.estebancoloradogonzalez.tension.domain.util.WeightConverter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * HU-54 — the two weight restrictions to save a set and when a session applied them. The data
 * of each test is transcribed from `qa.md` (QA-NN), not from the code.
 */
class WeightCorrectionRuleTest {

    private val dumbbell = 24L
    private val cable = 21L
    private val bar = 22L
    private val pullUpBar = 23L
    private val addedWeight = 28L

    private fun set(
        equipmentTypeId: Long,
        weightKg: Double,
        reps: Int,
    ) =
        SessionSet(equipmentTypeId, weightKg, reps)

    @Suppress("LongParameterList")
    private fun check(
        weightKg: Double,
        equipmentTypeId: Long = dumbbell,
        earlierSets: List<SessionSet> = emptyList(),
        raisePending: Boolean = false,
        masteredWeightKg: Double? = null,
        hasExternalLoad: Boolean = true,
        inRange: Boolean = true,
        addedWeightEquipmentTypeId: Long? = null,
    ) = WeightCorrectionRule.check(
        inRange = inRange,
        weightKg = weightKg,
        equipmentTypeId = equipmentTypeId,
        hasExternalLoad = hasExternalLoad,
        earlierSets = earlierSets,
        raisePending = raisePending,
        masteredWeightKg = masteredWeightKg,
        addedWeightEquipmentTypeId = addedWeightEquipmentTypeId,
    )

    // ----- Mandatory raise (CA-54.03, QA-05, QA-06) -----

    @Test
    fun `given a pending raise, when the first set is equal or lower than the mastered weight, then it is rejected`() {
        // Given — QA-05: 20 kg mastered (3 sets) and 70 kg mastered (2 sets)
        val rows = listOf(20.0 to 20.0, 17.5 to 20.0, 70.0 to 70.0, 65.0 to 70.0)

        rows.forEach { (typed, mastered) ->
            // When
            val actual = check(typed, raisePending = true, masteredWeightKg = mastered)

            // Then
            assertEquals("$typed vs $mastered", SetLoadViolation.RaiseRequired(mastered), actual)
        }
    }

    @Test
    fun `given a pending raise, when the first set is above the mastered weight, then it is saved`() {
        // Given / When / Then — QA-06: 22.5 and 21 over 20; 75 and 72.5 over 70
        listOf(22.5 to 20.0, 21.0 to 20.0, 75.0 to 70.0, 72.5 to 70.0).forEach { (typed, mastered) ->
            assertNull("$typed vs $mastered", check(typed, raisePending = true, masteredWeightKg = mastered))
        }
    }

    @Test
    fun `given a raise fulfilled by set 1, when the next sets go back to the mastered weight, then they are saved`() {
        // Given — QA-06: S1 22.5 x 10, then S2 and S3 with 20 kg
        val earlier = listOf(set(dumbbell, 22.5, 10))

        // When / Then
        assertNull(check(20.0, earlierSets = earlier, raisePending = true, masteredWeightKg = 20.0))
        assertNull(
            check(
                20.0,
                earlierSets = earlier + set(dumbbell, 20.0, 10),
                raisePending = true,
                masteredWeightKg = 20.0,
            ),
        )
    }

    @Test
    fun `given a pending raise on the dumbbell, when the first set is with another implement, then it is saved`() {
        // Given / When / Then — QA-24: Polea with 20 kg, equal to the mastered dumbbell weight.
        // The pending raise lives on the dumbbell pair; the cable pair has none.
        assertNull(check(20.0, equipmentTypeId = cable, raisePending = false))
    }

    @Test
    fun `given set 1 with the cable, when set 2 is the first with the pending dumbbell, then the raise applies`() {
        // Given — decision 7a of the plan: «primera serie» is the first of the pair
        val earlier = listOf(set(cable, 20.0, 10))

        // When
        val actual = check(20.0, earlierSets = earlier, raisePending = true, masteredWeightKg = 20.0)

        // Then
        assertEquals(SetLoadViolation.RaiseRequired(20.0), actual)
    }

    @Test
    fun `given a pending raise in lb, when compared, then the real load decides`() {
        // Given — QA-16: mastered 20 kg; mastered 60 lb (27.22 kg)
        val lb = { value: Double -> WeightConverter.toKg(value, WeightUnit.LB) }

        // When / Then
        assertEquals(
            SetLoadViolation.RaiseRequired(20.0),
            check(lb(44.0), raisePending = true, masteredWeightKg = 20.0),
        )
        assertNull(check(lb(45.0), raisePending = true, masteredWeightKg = 20.0))
        assertEquals(
            SetLoadViolation.RaiseRequired(lb(60.0)),
            check(lb(60.0), raisePending = true, masteredWeightKg = lb(60.0)),
        )
        assertNull(check(lb(70.0), raisePending = true, masteredWeightKg = lb(60.0)))
    }

    @Test
    fun `given a pending raise on the added weight, when the ballast is not above the mastered, then it is rejected`() {
        // Given / When / Then — QA-23: 4 de 4 with 5 kg of ballast
        assertEquals(
            SetLoadViolation.RaiseRequired(5.0),
            check(5.0, equipmentTypeId = addedWeight, raisePending = true, masteredWeightKg = 5.0),
        )
        assertNull(check(7.5, equipmentTypeId = addedWeight, raisePending = true, masteredWeightKg = 5.0))
    }

    // ----- Mandatory ballast on bodyweight (CA-54.12, QA-21) -----

    @Test
    fun `given a pending raise on the pull-up bar, when its first set has no ballast before, then it is rejected`() {
        // Given / When
        val actual = check(
            0.0,
            equipmentTypeId = pullUpBar,
            raisePending = true,
            masteredWeightKg = 0.0,
            hasExternalLoad = false,
            addedWeightEquipmentTypeId = addedWeight,
        )

        // Then
        assertEquals(SetLoadViolation.BallastRequired, actual)
    }

    @Test
    fun `given ballast above 0 earlier in the session, when the pull-up bar set comes, then it is saved`() {
        // Given / When / Then
        assertNull(
            check(
                0.0,
                equipmentTypeId = pullUpBar,
                earlierSets = listOf(set(addedWeight, 5.0, 9)),
                raisePending = true,
                masteredWeightKg = 0.0,
                hasExternalLoad = false,
                addedWeightEquipmentTypeId = addedWeight,
            ),
        )
    }

    // ----- Mandatory lowering (CA-54.05, CA-54.08, CA-54.14, QA-08, QA-09, QA-11, QA-25) -----

    @Test
    fun `given set 1 under 8, when set 2 of the same pair is equal or higher, then it is rejected`() {
        // Given — QA-08
        val rows = listOf(
            Triple(25.0, 7, 25.0),
            Triple(25.0, 7, 27.5),
            Triple(65.0, 7, 65.0),
            Triple(65.0, 7, 70.0),
        )

        rows.forEach { (first, reps, second) ->
            // When
            val actual = check(second, earlierSets = listOf(set(dumbbell, first, reps)))

            // Then
            assertEquals("$first x $reps → $second", SetLoadViolation.LowerRequired(first), actual)
        }
    }

    @Test
    fun `given set 1 under 8, when set 2 is lower, then it is saved and set 3 is free`() {
        // Given — QA-09
        val first = set(dumbbell, 25.0, 7)

        // When / Then
        assertNull(check(22.5, earlierSets = listOf(first)))
        assertNull(check(24.0, earlierSets = listOf(first)))
        // Set 3, even after a set 2 also under 8, and even back to the weight of set 1.
        assertNull(check(24.0, earlierSets = listOf(first, set(dumbbell, 24.0, 6))))
        assertNull(check(25.0, earlierSets = listOf(first, set(dumbbell, 22.5, 7))))
    }

    @Test
    fun `given set 1 with 8 or more, when the next sets come with any weight, then nothing is blocked`() {
        // Given / When / Then — QA-11
        assertNull(check(25.0, earlierSets = listOf(set(dumbbell, 25.0, 8))))
        assertNull(check(27.5, earlierSets = listOf(set(dumbbell, 25.0, 12))))
        assertNull(check(25.0, earlierSets = listOf(set(dumbbell, 25.0, 9), set(dumbbell, 25.0, 7))))
    }

    @Test
    fun `given set 1 under 8 with the dumbbell, when set 2 is with the bar, then the lowering does not apply`() {
        // Given / When / Then — QA-25
        assertNull(check(40.0, equipmentTypeId = bar, earlierSets = listOf(set(dumbbell, 25.0, 7))))
    }

    @Test
    fun `given set 1 under 8 in lb, when set 2 is compared, then the real load decides`() {
        // Given — QA-16: set 1 with 25 kg x 7
        val lb = { value: Double -> WeightConverter.toKg(value, WeightUnit.LB) }
        val first = listOf(set(dumbbell, 25.0, 7))

        // When / Then
        assertEquals(SetLoadViolation.LowerRequired(25.0), check(lb(56.0), earlierSets = first))
        assertNull(check(lb(55.0), earlierSets = first))
    }

    @Test
    fun `given set 1 under 8 without external load, when set 2 comes, then it only warned and nothing is blocked`() {
        // Given / When / Then — QA-20
        assertNull(
            check(
                0.0,
                equipmentTypeId = pullUpBar,
                earlierSets = listOf(set(pullUpBar, 0.0, 6)),
                hasExternalLoad = false,
            ),
        )
    }

    @Test
    fun `given set 1 under 8 with ballast, when set 2 does not lower the ballast, then it is rejected`() {
        // Given / When / Then — QA-23
        val first = listOf(set(addedWeight, 10.0, 6))
        assertEquals(
            SetLoadViolation.LowerRequired(10.0),
            check(10.0, equipmentTypeId = addedWeight, earlierSets = first),
        )
        assertNull(check(5.0, equipmentTypeId = addedWeight, earlierSets = first))
    }

    @Test
    fun `given an isometric or technical-failure exercise, when any set comes, then nothing applies`() {
        // Given / When / Then — QA-27
        assertNull(check(0.0, inRange = false, earlierSets = listOf(set(dumbbell, 0.0, 6))))
        assertNull(check(0.0, inRange = false, raisePending = true, masteredWeightKg = 0.0))
    }

    // ----- What the session applied (CA-54.06, CA-54.01) -----

    @Test
    fun `given a session, when asked if the lowering was applied, then set 1 under 8 and a second of the pair count`() {
        // Given / When / Then — QA-10, QA-12, QA-13, QA-25
        assertTrue(
            WeightCorrectionRule.appliedLowering(
                listOf(set(bar, 65.0, 7), set(bar, 60.0, 9)),
                bar,
                hasExternalLoad = true,
            ),
        )
        assertFalse(
            "solo la serie 1",
            WeightCorrectionRule.appliedLowering(listOf(set(bar, 65.0, 7)), bar, hasExternalLoad = true),
        )
        assertFalse(
            "serie 1 con 8 o más",
            WeightCorrectionRule.appliedLowering(
                listOf(set(bar, 65.0, 8), set(bar, 65.0, 6)),
                bar,
                hasExternalLoad = true,
            ),
        )
        assertFalse(
            "la segunda con otro implemento",
            WeightCorrectionRule.appliedLowering(
                listOf(set(dumbbell, 25.0, 7), set(bar, 40.0, 9)),
                bar,
                hasExternalLoad = true,
            ),
        )
        assertFalse(
            "sin carga externa",
            WeightCorrectionRule.appliedLowering(
                listOf(set(pullUpBar, 0.0, 6), set(pullUpBar, 0.0, 7)),
                pullUpBar,
                hasExternalLoad = false,
            ),
        )
    }

    @Test
    fun `given a pending raise, when the session trained the pair or added ballast, then it is no longer pending`() {
        // Given / When / Then — QA-06, QA-21, QA-24
        val pending = { external: Boolean, eq: Long, sets: List<SessionSet> ->
            WeightCorrectionRule.isRaiseStillPending(true, external, eq, sets, addedWeight)
        }
        assertTrue("sin series", pending(true, dumbbell, emptyList()))
        assertTrue("solo con Polea", pending(true, dumbbell, listOf(set(cable, 20.0, 10))))
        assertFalse("con la mancuerna", pending(true, dumbbell, listOf(set(dumbbell, 22.5, 10))))
        assertTrue("Barra Fija sin lastre", pending(false, pullUpBar, emptyList()))
        assertFalse("con lastre > 0", pending(false, pullUpBar, listOf(set(addedWeight, 5.0, 9))))
        assertFalse(
            "sin indicación no hay nada pendiente",
            WeightCorrectionRule.isRaiseStillPending(false, true, dumbbell, emptyList(), null),
        )
    }
}
