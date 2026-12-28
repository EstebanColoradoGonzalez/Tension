package com.estebancoloradogonzalez.tension.ui.metrics

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.estebancoloradogonzalez.tension.R
import com.estebancoloradogonzalez.tension.domain.model.CardioMetrics
import com.estebancoloradogonzalez.tension.domain.model.CardioWeekMinutes
import com.estebancoloradogonzalez.tension.ui.components.MetricListCard
import com.estebancoloradogonzalez.tension.ui.components.MetricSectionHeader
import com.estebancoloradogonzalez.tension.ui.components.cardioStageLabelRes
import com.estebancoloradogonzalez.tension.ui.components.cardioWeekText
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * The bicycle in the metrics, apart from the weights (HU-58, CA-58.01). It informs and never
 * scolds: no alert, no percentage and no colour for a week below what was planned (RN-4).
 */
@Composable
fun CardioMetricsSection(
    metrics: CardioMetrics,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        MetricSectionHeader(title = stringResource(R.string.metrics_section_cardio))
        Spacer(modifier = Modifier.height(16.dp))
        val currentWeek = metrics.currentWeek
        if (currentWeek == null) {
            NoCardioCard()
        } else {
            CurrentWeekCard(week = currentWeek, metrics = metrics)
            Spacer(modifier = Modifier.height(16.dp))
            EvolutionCard(weeks = metrics.weeks)
        }
    }
}

@Composable
private fun NoCardioCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Text(
            text = stringResource(R.string.metrics_cardio_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Composable
private fun CurrentWeekCard(week: CardioWeekMinutes, metrics: CardioMetrics) {
    MetricListCard(
        label = stringResource(R.string.metrics_cardio_week_title),
        description = stringResource(R.string.metrics_cardio_week_description),
        period = stringResource(R.string.metrics_period_current_week),
    ) {
        Text(
            text = cardioWeekText(week),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        week.plannedMinutes?.let { planned ->
            Spacer(modifier = Modifier.height(8.dp))
            MinutesBar(
                minutes = week.performedMinutes,
                outOf = planned,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = pluralStringResource(
                R.plurals.metrics_cardio_completed,
                metrics.completedCount,
                metrics.completedCount,
            ),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(cardioStageLabelRes(metrics.stage)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun EvolutionCard(weeks: List<CardioWeekMinutes>) {
    val longestWeek = weeks.maxOf { it.performedMinutes }
    MetricListCard(
        label = stringResource(R.string.metrics_cardio_evolution_title),
        description = stringResource(R.string.metrics_cardio_evolution_description),
        period = stringResource(R.string.metrics_cardio_evolution_period),
    ) {
        weeks.forEach { week -> EvolutionRow(week = week, longestWeek = longestWeek) }
    }
}

@Composable
private fun EvolutionRow(week: CardioWeekMinutes, longestWeek: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 32.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = week.weekStart.format(EvolutionFormat.WEEK_DATE),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.widthIn(min = 56.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        MinutesBar(
            minutes = week.performedMinutes,
            outOf = longestWeek,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = cardioWeekText(week),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.widthIn(min = 104.dp),
        )
    }
}

/** Full from [outOf] on. The text next to it always says the same (RNF05). */
@Composable
private fun MinutesBar(
    minutes: Int,
    outOf: Int,
    modifier: Modifier = Modifier,
) {
    LinearProgressIndicator(
        progress = { if (outOf == 0) 0f else (minutes.toFloat() / outOf).coerceAtMost(1f) },
        modifier = modifier
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp)),
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.surfaceVariant,
        strokeCap = StrokeCap.Round,
        gapSize = 0.dp,
        drawStopIndicator = {},
    )
}

private object EvolutionFormat {
    val WEEK_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM", Locale("es"))
}
