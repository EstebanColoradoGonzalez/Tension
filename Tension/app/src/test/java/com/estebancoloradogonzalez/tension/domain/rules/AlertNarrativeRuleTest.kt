package com.estebancoloradogonzalez.tension.domain.rules

import com.estebancoloradogonzalez.tension.domain.model.PlateauCause
import com.estebancoloradogonzalez.tension.domain.model.ProgressionDifficulty
import com.estebancoloradogonzalez.tension.domain.model.SuggestedActionKind
import com.estebancoloradogonzalez.tension.domain.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlertNarrativeRuleTest {

    private val headlines = listOf(
        AlertNarrativeRule.plateauHeadline(10, 60.0, WeightUnit.KG),
        AlertNarrativeRule.progressionRateHeadline("Elevación Lateral", 18, 6L),
        AlertNarrativeRule.rirHeadline("Push", 1.2, isLow = true, sessions = 3),
        AlertNarrativeRule.rirHeadline("Push", 1.9, isLow = false, sessions = 3),
        AlertNarrativeRule.adherenceHeadline(45, 2),
        AlertNarrativeRule.tonnageHeadline("Espalda", 18, 2),
        AlertNarrativeRule.inactivityHeadline("Pull", 16L),
    )

    private val explanations = listOf(
        AlertNarrativeRule.plateauExplanation(
            "Elevación Lateral", 10, ProgressionDifficulty.HIGH, PlateauCause.LOW_RIR_LIMIT,
        ),
        AlertNarrativeRule.plateauExplanation(
            "Prensa Inclinada", 5, ProgressionDifficulty.LOW, PlateauCause.MIXED,
        ),
        AlertNarrativeRule.progressionRateExplanation(
            "Elevación Lateral", 18, ProgressionDifficulty.MEDIUM, isCritical = false,
        ),
        AlertNarrativeRule.progressionRateExplanation(
            "Elevación Lateral", 8, ProgressionDifficulty.HIGH, isCritical = true,
        ),
        AlertNarrativeRule.rirExplanation("Push", 1.2, isLow = true),
        AlertNarrativeRule.rirExplanation("Push", 1.9, isLow = false),
        AlertNarrativeRule.adherenceExplanation(45, 2),
        AlertNarrativeRule.adherenceExplanation(30, 3),
        AlertNarrativeRule.tonnageExplanation("Espalda", 18),
        AlertNarrativeRule.inactivityExplanation("Pull", 16L, listOf("Espalda", "Bíceps")),
        AlertNarrativeRule.inactivityExplanation("Pull", 16L, emptyList()),
    )

    private val actionTexts = SuggestedActionKind.entries.map { kind ->
        AlertNarrativeRule.suggestedActionText(
            kind = kind,
            exerciseName = "Elevación Lateral",
            routineName = "Push",
        )
    }

    private val allTexts = headlines + explanations + actionTexts

    @Test
    fun `given any suggested action, when it is written, then it suggests no weight nor increment`() {
        // HU-54, CA-54.02 / QA-04: «Prueba subir 2.5 kg» is gone from every alert
        actionTexts.forEach { text ->
            assertFalse("a weight leaked into: $text", Regex("""\d+(\.\d+)?\s*(kg|Kg|lb)""").containsMatchIn(text))
            assertFalse("an increment leaked into: $text", text.contains("Prueba subir"))
        }
    }

    @Test
    fun `given any alert text, when it is produced, then it exposes no internal identifiers`() {
        listOf("_id", "id=", "exerciseId", "routineId").forEach { forbidden ->
            allTexts.forEach { text ->
                assertFalse("\"$forbidden\" leaked into: $text", text.contains(forbidden))
            }
        }
    }

    @Test
    fun `given any alert text, when it is produced, then it exposes no internal codes`() {
        listOf(
            "PLATEAU",
            "LOW_PROGRESSION_RATE",
            "RIR_OUT_OF_RANGE",
            "LOW_ADHERENCE",
            "TONNAGE_DROP",
            "ROUTINE_INACTIVITY",
            "MEDIUM_ALERT",
            "HIGH_ALERT",
            "CRISIS",
        ).forEach { forbidden ->
            allTexts.forEach { text ->
                assertFalse("\"$forbidden\" leaked into: $text", text.contains(forbidden))
            }
        }
    }

    @Test
    fun `given any alert text, when it is produced, then it names no rule of the engine`() {
        listOf("Rule", "Threshold", "umbral").forEach { forbidden ->
            allTexts.forEach { text ->
                assertFalse("\"$forbidden\" leaked into: $text", text.contains(forbidden))
            }
        }
    }

    @Test
    fun `given a headline, when it is produced, then it names the element it is about`() {
        // The plateau alert names the exercise next to its headline; the headline names the
        // working weight it stalled with (CA-53.08).
        assertTrue(headlines[0].contains("60 kg"))
        assertTrue(headlines[1].contains("Elevación Lateral"))
        assertTrue(headlines[2].contains("Push"))
        assertTrue(headlines[3].contains("Push"))
        assertTrue(headlines[4].contains("semanas"))
        assertTrue(headlines[5].contains("Espalda"))
        assertTrue(headlines[6].contains("Pull"))
    }

    @Test
    fun `given a headline, when it is produced, then it carries the figure that originated it`() {
        assertTrue(headlines[0].contains("10"))
        assertTrue(headlines[1].contains("18"))
        assertTrue(headlines[2].contains("3"))
        assertTrue(headlines[4].contains("45"))
        assertTrue(headlines[5].contains("18"))
        assertTrue(headlines[6].contains("16"))
    }

    @Test
    fun `given a hard to progress exercise, when the plateau is explained, then the wait is justified`() {
        val text = AlertNarrativeRule.plateauExplanation(
            "Elevación Lateral", 10, ProgressionDifficulty.HIGH, PlateauCause.MIXED,
        )

        assertTrue(text.contains("despacio"))
        assertTrue(text.contains("10"))
    }

    // ----- CA-40.05: la meseta nombra los implementos estancados -----

    @Test
    fun `given two stalled implements, when the plateau is explained, then both are named`() {
        val text = AlertNarrativeRule.plateauExplanation(
            "Elevación Lateral",
            10,
            ProgressionDifficulty.HIGH,
            PlateauCause.MIXED,
            stalledPairs = listOf("Mancuerna" to 11, "Polea" to 12),
        )

        assertTrue(text.contains("mancuerna"))
        assertTrue(text.contains("polea"))
        assertTrue(text.contains("11"))
        assertTrue(text.contains("12"))
    }

    // ----- CA-40.08: con un solo implemento el texto no cambia -----

    @Test
    fun `given a single stalled implement, when the plateau is explained, then the text is the old one`() {
        val withoutPairs = AlertNarrativeRule.plateauExplanation(
            "Press de Banca Plano", 10, ProgressionDifficulty.MEDIUM, PlateauCause.MIXED,
        )
        val withOnePair = AlertNarrativeRule.plateauExplanation(
            "Press de Banca Plano",
            10,
            ProgressionDifficulty.MEDIUM,
            PlateauCause.MIXED,
            stalledPairs = listOf("Barra" to 10),
        )

        assertEquals(withoutPairs, withOnePair)
    }

    @Test
    fun `given a tonnage drop, when it is explained, then it keeps its explanation without any deload context`() {
        // Given / When — CA-51.02, QA-04: "Tu volumen de Pecho bajó 18%…"
        val text = AlertNarrativeRule.tonnageExplanation("Pecho", 18)

        // Then
        assertTrue(text.startsWith("El volumen que moviste en Pecho cayó un 18%"))
        assertFalse(text.contains("descarga", ignoreCase = true))
    }

    @Test
    fun `given every alert text, when it is produced, then none of them proposes a deload`() {
        // Given — CA-51.02, QA-03: every headline, explanation and action the engine produces
        val texts = allTexts

        // When / Then — no "Toca bajar el ritmo" and no "Activa la descarga"
        texts.forEach { text ->
            assertFalse("a deload leaked into: $text", text.contains("descarga", ignoreCase = true))
            assertFalse("a deload leaked into: $text", text.contains("dejó de avanzar a la vez"))
            assertFalse("a percentage load leaked into: $text", text.contains("al 60%"))
        }
    }

    @Test
    fun `given every suggested action, when it is written, then none of them is empty`() {
        assertTrue(actionTexts.size == SuggestedActionKind.entries.size)
        actionTexts.forEach { text ->
            assertTrue("an action was left without text", text.isNotBlank())
        }
    }

    // ----- HU-53, CA-53.08 / CA-53.16: headline and actions of the plateau (QA-14) -----

    @Test
    fun `given a stalled pair in kg, when the headline is written, then it says sessions, weight and no set gained`() {
        assertEquals(
            "Llevas 10 sesiones con 60 kg sin sumar repeticiones en ninguna serie",
            AlertNarrativeRule.plateauHeadline(10, 60.0, WeightUnit.KG),
        )
        assertEquals(
            "Llevas 15 sesiones con 5 kg sin sumar repeticiones en ninguna serie",
            AlertNarrativeRule.plateauHeadline(15, 5.0, WeightUnit.KG),
        )
        assertEquals(
            "Llevas 10 sesiones con 17.5 kg sin sumar repeticiones en ninguna serie",
            AlertNarrativeRule.plateauHeadline(10, 17.5, WeightUnit.KG),
        )
    }

    @Test
    fun `given a stalled pair captured in lb, when the headline is written, then the weight is in lb`() {
        // Given — 135 lb as stored: the canonical kilograms of the capture
        val storedKg = 135 * 0.45359237

        // When / Then
        assertEquals(
            "Llevas 10 sesiones con 135 lb sin sumar repeticiones en ninguna serie",
            AlertNarrativeRule.plateauHeadline(10, storedKg, WeightUnit.LB),
        )
    }

    @Test
    fun `given a stalled pair without external load, when the headline is written, then it says body weight`() {
        assertEquals(
            "Llevas 15 sesiones con tu peso corporal sin sumar repeticiones en ninguna serie",
            AlertNarrativeRule.plateauHeadline(15, null, WeightUnit.KG),
        )
    }

    @Test
    fun `given the plateau actions, when they are written, then they are the texts of the story without numbers`() {
        val text = { kind: SuggestedActionKind ->
            AlertNarrativeRule.suggestedActionText(kind, "Hip Thrust", "Sábado")
        }

        assertEquals(
            "Revisar descanso, técnica y esfuerzo (RIR) en las series.",
            text(SuggestedActionKind.REVIEW_REST_TECHNIQUE_EFFORT),
        )
        assertEquals(
            "Bajar el peso un escalón y volver a construir de 8 a 12 repeticiones.",
            text(SuggestedActionKind.LOWER_WEIGHT_AND_REBUILD),
        )
        assertEquals("Cambiar a la alternativa del puesto.", text(SuggestedActionKind.TRY_SLOT_ALTERNATIVE))
        listOf(
            SuggestedActionKind.REVIEW_REST_TECHNIQUE_EFFORT,
            SuggestedActionKind.LOWER_WEIGHT_AND_REBUILD,
            SuggestedActionKind.TRY_SLOT_ALTERNATIVE,
        ).forEach { kind ->
            assertFalse("a weight leaked into: ${text(kind)}", text(kind).contains("kg"))
            assertFalse("an increment leaked into: ${text(kind)}", text(kind).contains("2.5"))
        }
    }

    @Test
    fun `given every alert text, when it is produced, then none of them is blank`() {
        allTexts.forEach { text ->
            assertTrue("a blank alert text was produced", text.isNotBlank())
        }
    }
}
