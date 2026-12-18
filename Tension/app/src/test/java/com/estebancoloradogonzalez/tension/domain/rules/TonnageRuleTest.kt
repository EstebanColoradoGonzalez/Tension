package com.estebancoloradogonzalez.tension.domain.rules

import com.estebancoloradogonzalez.tension.domain.model.ExercisePairKey
import com.estebancoloradogonzalez.tension.domain.model.SetForTonnage
import com.estebancoloradogonzalez.tension.domain.model.SetTonnageData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TonnageRuleTest {

    @Test
    fun `two muscle groups calculated correctly`() {
        val sets = listOf(
            SetForTonnage(60.0, 10, "Pecho"),
            SetForTonnage(60.0, 8, "Pecho"),
            SetForTonnage(40.0, 12, "Espalda"),
        )
        val result = TonnageRule.calculateForMuscleGroup(sets)
        // Pecho: 60*10 + 60*8 = 1080
        assertEquals(1080.0, result["Pecho"]!!, 0.001)
        // Espalda: 40*12 = 480
        assertEquals(480.0, result["Espalda"]!!, 0.001)
    }

    @Test
    fun `empty sets returns empty map`() {
        val result = TonnageRule.calculateForMuscleGroup(emptyList())
        assertTrue(result.isEmpty())
    }

    @Test
    fun `multi-zone exercise contributes fully to each group`() {
        // Sentadilla Búlgara: same set contributes to both Cuádriceps and Glúteos
        val sets = listOf(
            SetForTonnage(50.0, 8, "Cuádriceps"),
            SetForTonnage(50.0, 8, "Glúteos"),
        )
        val result = TonnageRule.calculateForMuscleGroup(sets)
        assertEquals(400.0, result["Cuádriceps"]!!, 0.001)
        assertEquals(400.0, result["Glúteos"]!!, 0.001)
    }

    @Test
    fun `single set single group`() {
        val sets = listOf(SetForTonnage(100.0, 5, "Hombro"))
        val result = TonnageRule.calculateForMuscleGroup(sets)
        assertEquals(500.0, result["Hombro"]!!, 0.001)
    }

    @Test
    fun `bodyweight with zero weight produces zero tonnage`() {
        val sets = listOf(SetForTonnage(0.0, 10, "Espalda"))
        val result = TonnageRule.calculateForMuscleGroup(sets)
        assertEquals(0.0, result["Espalda"]!!, 0.001)
    }

    // ============================================================
    // CA-41.04 — todas las zonas cuentan, sin ponderación
    // ============================================================

    /**
     * `Press de Banca Inclinado` tras HU-41: una zona principal (`Pectoral Superior`) y dos
     * secundarias (`Deltoides Anterior`, `Tríceps Braquial`), en tres grupos distintos.
     *
     * La misma serie aporta su tonelaje **íntegro** a los tres. La jerarquía es informativa
     * para el ejecutante, no un peso de cálculo: si alguna vez se ponderara, este es el
     * caso que se pondría rojo.
     */
    @Test
    fun `primary and secondary zones contribute the same tonnage`() {
        val sets = listOf(
            SetForTonnage(80.0, 10, "Pecho"),
            SetForTonnage(80.0, 10, "Hombro"),
            SetForTonnage(80.0, 10, "Tríceps"),
        )

        val result = TonnageRule.calculateForMuscleGroup(sets)

        assertEquals(800.0, result["Pecho"]!!, 0.001)
        assertEquals(800.0, result["Hombro"]!!, 0.001)
        assertEquals(800.0, result["Tríceps"]!!, 0.001)
    }

    @Test
    fun `the aggregation axis is the muscle group, not the zone`() {
        // Las 33 zonas caben dentro de los 14 grupos, así que dos zonas finas del mismo
        // grupo suman en él y no abren un eje nuevo: ningún KPI cambió de definición.
        val sets = listOf(
            SetForTonnage(30.0, 12, "Hombro"), // Deltoides Lateral
            SetForTonnage(45.0, 10, "Hombro"), // Deltoides Anterior
        )

        val result = TonnageRule.calculateForMuscleGroup(sets)

        assertEquals(1, result.size)
        assertEquals(810.0, result["Hombro"]!!, 0.001)
    }

    // ----- HU-53, CA-53.11: la caída de volumen ignora los pares con cambio de peso -----

    private fun set(
        weightKg: Double,
        reps: Int,
        group: String,
        exerciseId: Long,
        equipmentId: Long = 1L,
    ) = SetTonnageData(
            weightKg = weightKg,
            reps = reps,
            muscleGroup = group,
            exerciseId = exerciseId,
            equipmentTypeId = equipmentId,
        )

    private fun sets(
        weightKg: Double,
        reps: List<Int>,
        group: String,
        exerciseId: Long,
    ) = reps.map { set(weightKg, it, group, exerciseId) }

    @Test
    fun `given pairs with a raise or a weight adjusted, when comparing microcycles, then they enter neither side`() {
        // Given — QA-18: Hip Thrust raised 60 → 65, Aperturas adjusted 45 → 40; a third exercise
        // of each group stays identical
        val hipThrust = ExercisePairKey(exerciseId = 3L, equipmentTypeId = 1L)
        val aperturas = ExercisePairKey(exerciseId = 6L, equipmentTypeId = 1L)
        val previous = sets(60.0, listOf(12, 11, 10), "Glúteo", 3L) +
            sets(45.0, listOf(12, 11, 10), "Pecho", 6L) +
            sets(20.0, listOf(10, 10, 10), "Glúteo", 30L) +
            sets(20.0, listOf(10, 10, 10), "Pecho", 60L)
        val current = sets(65.0, listOf(9, 8, 8), "Glúteo", 3L) +
            sets(40.0, listOf(11, 10, 9), "Pecho", 6L) +
            sets(20.0, listOf(10, 10, 10), "Glúteo", 30L) +
            sets(20.0, listOf(10, 10, 10), "Pecho", 60L)
        val excluded = setOf(hipThrust, aperturas)

        // When
        val before = TonnageRule.microcycleTonnage(previous, excluded)
        val after = TonnageRule.microcycleTonnage(current, excluded)

        // Then — only the unchanged exercises are compared: no drop at all
        assertEquals(before["Glúteo"]!!, after["Glúteo"]!!, 0.001)
        assertEquals(before["Pecho"]!!, after["Pecho"]!!, 0.001)
    }

    @Test
    fun `given a real drop with the same weight, when comparing microcycles, then it enters the comparison`() {
        // Given — QA-19 row 3: 20 kg 12-11-10 (660) → 20 kg 11-9-8 (560), no weight change
        val previous = sets(20.0, listOf(12, 11, 10), "Pecho", 9L)
        val current = sets(20.0, listOf(11, 9, 8), "Pecho", 9L)

        // When
        val before = TonnageRule.microcycleTonnage(previous, emptySet())
        val after = TonnageRule.microcycleTonnage(current, emptySet())

        // Then
        assertEquals(660.0, before["Pecho"]!!, 0.001)
        assertEquals(560.0, after["Pecho"]!!, 0.001)
    }

    @Test
    fun `given the same exercise with another implement, when one pair is excluded, then the other still counts`() {
        val excluded = setOf(ExercisePairKey(exerciseId = 9L, equipmentTypeId = 1L))
        val data = listOf(
            set(20.0, 10, "Pecho", exerciseId = 9L, equipmentId = 1L),
            set(30.0, 10, "Pecho", exerciseId = 9L, equipmentId = 2L),
        )

        assertEquals(300.0, TonnageRule.microcycleTonnage(data, excluded)["Pecho"]!!, 0.001)
    }
}
