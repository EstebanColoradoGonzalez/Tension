package com.estebancoloradogonzalez.tension

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.estebancoloradogonzalez.tension.domain.model.CardioMetrics
import com.estebancoloradogonzalez.tension.domain.model.CardioStage
import com.estebancoloradogonzalez.tension.domain.model.CardioWeekMinutes
import com.estebancoloradogonzalez.tension.ui.metrics.CardioMetricsSection
import com.estebancoloradogonzalez.tension.ui.theme.TensionTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** The texts of the Cardio section (HU-58, CA-58.01, CA-58.09, CA-58.10). */
@RunWith(AndroidJUnit4::class)
class CardioMetricsSectionTest {

    @get:Rule
    val compose = createComposeRule()

    /** QA-01, QA-06. */
    @Test
    fun given_several_weeks_when_shown_then_the_week_the_sessions_and_the_evolution_are_there() {
        // Given
        val metrics = CardioMetrics(
            weeks = listOf(
                CardioWeekMinutes(MONDAY.minusWeeks(2), 45, 45),
                CardioWeekMinutes(MONDAY.minusWeeks(1), 0, 45),
                CardioWeekMinutes(MONDAY, 50, 70),
            ),
            completedCount = 7,
            stage = CardioStage.FULL_PACE,
        )

        // When
        show(metrics)

        // Then
        listOf("45 de 45 min", "0 de 45 min", "7 sesiones completadas", "Ritmo completo").forEach {
            compose.onNodeWithText(it).assertExists()
        }
        // The week in progress, above and in its row.
        compose.onAllNodesWithText("50 de 70 min").assertCountEquals(2)
    }

    /** QA-10. */
    @Test
    fun given_no_bicycle_when_shown_then_only_the_message_is_there() {
        // Given
        val metrics = CardioMetrics(
            weeks = emptyList(),
            completedCount = 0,
            stage = CardioStage.ADAPTATION,
        )

        // When
        show(metrics)

        // Then
        compose.onNodeWithText("Aún no tienes sesiones de bicicleta").assertIsDisplayed()
        compose.onNodeWithText("Esta semana").assertDoesNotExist()
        compose.onNodeWithText("Adaptación").assertDoesNotExist()
    }

    /** QA-11. */
    @Test
    fun given_a_week_without_planned_when_shown_then_only_the_performed_minutes_are_there() {
        // Given
        val metrics = CardioMetrics(
            weeks = listOf(CardioWeekMinutes(MONDAY, 5, plannedMinutes = null)),
            completedCount = 1,
            stage = CardioStage.ADAPTATION,
        )

        // When
        show(metrics)

        // Then
        compose.onAllNodesWithText("5 min").assertCountEquals(2)
        compose.onAllNodesWithText("de 0 min", substring = true).assertCountEquals(0)
        compose.onNodeWithText("1 sesión completada").assertExists()
    }

    private fun show(metrics: CardioMetrics) {
        compose.setContent { TensionTheme { CardioMetricsSection(metrics = metrics) } }
    }

    private companion object {
        val MONDAY: LocalDate = LocalDate.of(2026, 12, 28)
    }
}
