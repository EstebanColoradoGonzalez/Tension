package com.estebancoloradogonzalez.tension.ui.components

import com.estebancoloradogonzalez.tension.R
import com.estebancoloradogonzalez.tension.domain.model.CardioPrescription
import com.estebancoloradogonzalez.tension.domain.model.CardioStage
import com.estebancoloradogonzalez.tension.domain.model.CardioType
import com.estebancoloradogonzalez.tension.domain.model.ClockReading
import com.estebancoloradogonzalez.tension.domain.model.PlanCardio
import com.estebancoloradogonzalez.tension.domain.model.SessionCardio
import com.estebancoloradogonzalez.tension.domain.rules.IntervalPhase
import org.junit.Assert.assertEquals
import org.junit.Test

/** CA-55.04 (QA-06): each type of session has its own name and its own guide. */
class CardioLabelTest {

    @Test
    fun `given each type, when resolving its guide, then it is the one of the story`() {
        // Given
        val expected = mapOf(
            CardioType.ZONE_2 to R.string.cardio_guide_zone_2,
            CardioType.EASY to R.string.cardio_guide_easy,
            CardioType.VERY_EASY to R.string.cardio_guide_very_easy,
            CardioType.INTERVALS to R.string.cardio_guide_intervals,
        )

        // When
        val actual = CardioType.entries.associateWith { cardioGuideRes(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `given each type, when resolving its name, then it is the one of the story`() {
        // Given
        val expected = mapOf(
            CardioType.ZONE_2 to R.string.cardio_type_zone_2,
            CardioType.EASY to R.string.cardio_type_easy,
            CardioType.VERY_EASY to R.string.cardio_type_very_easy,
            CardioType.INTERVALS to R.string.cardio_type_intervals,
        )

        // When
        val actual = CardioType.entries.associateWith { cardioTypeLabelRes(it) }

        // Then
        assertEquals(expected, actual)
    }

    /** CA-56.06 (QA-09). */
    @Test
    fun `given each phase of the intervals, when resolving its name, then it is the one of the story`() {
        // Given
        val expected = mapOf(
            IntervalPhase.EASY to R.string.cardio_phase_easy,
            IntervalPhase.FAST to R.string.cardio_phase_fast,
            IntervalPhase.VERY_SLOW to R.string.cardio_phase_very_slow,
        )

        // When
        val actual = IntervalPhase.entries.associateWith { intervalPhaseLabelRes(it) }

        // Then
        assertEquals(expected, actual)
    }

    /** CA-57.01, CA-57.10 (QA-04, QA-12). */
    @Test
    fun `given each bicycle of the plan, when labelling its time, then it says whose it is`() {
        // Given
        val prescription = CardioPrescription(40L, "Bicicleta Estática", CardioType.ZONE_2, 900, false)
        val expected = mapOf(
            PlanCardio(prescription, isAvailable = true, isCustomTime = true) to R.string.cardio_custom_time,
            PlanCardio(prescription, isAvailable = true) to R.string.cardio_automatic_time,
            PlanCardio(prescription, isAvailable = false) to null,
        )

        // When
        val actual = expected.keys.associateWith { planCardioTimeLabelRes(it) }

        // Then
        assertEquals(expected, actual)
    }

    /** CA-57.06 (QA-07). */
    @Test
    fun `given each state of the bicycle of today, when asking to take it out, then it says why it cannot`() {
        // Given
        val prescription = CardioPrescription(40L, "Bicicleta Estática", CardioType.ZONE_2, 900, false)
        val added = SessionCardio(7L, prescription, isSessionOnly = true)
        val expected = mapOf(
            added to null,
            added.copy(countdownStart = ClockReading(0L, 1)) to R.string.cardio_remove_blocked_running,
            added.copy(performedSeconds = 480) to R.string.cardio_remove_blocked_done,
        )

        // When
        val actual = expected.keys.associateWith { cardioRemovalBlockRes(it) }

        // Then
        assertEquals(expected, actual)
        assertEquals(expected.values.map { it == null }, expected.keys.map { it.canRemove })
    }

    /** CA-56.04 (QA-05, QA-06). */
    @Test
    fun `given each stage reached, when announcing it, then it has its own message`() {
        // Given
        val expected = mapOf(
            CardioStage.ADAPTATION to null,
            CardioStage.FULL_PACE to R.string.cardio_stage_full_pace,
            CardioStage.FULL_PACE_WITH_INTERVALS to R.string.cardio_stage_intervals,
        )

        // When
        val actual = CardioStage.entries.associateWith { cardioStageReachedRes(it) }

        // Then
        assertEquals(expected, actual)
    }

    /** CA-58.04 (QA-05). */
    @Test
    fun `given each stage, when naming it in the metrics, then the intervals are still full pace`() {
        // Given
        val stages = CardioStage.entries

        // When
        val names = stages.map(::cardioStageLabelRes)

        // Then
        assertEquals(
            listOf(
                R.string.cardio_stage_name_adaptation,
                R.string.cardio_stage_name_full_pace,
                R.string.cardio_stage_name_full_pace,
            ),
            names,
        )
    }
}
