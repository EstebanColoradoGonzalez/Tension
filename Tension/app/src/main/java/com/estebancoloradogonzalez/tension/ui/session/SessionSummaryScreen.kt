package com.estebancoloradogonzalez.tension.ui.session

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.estebancoloradogonzalez.tension.R
import com.estebancoloradogonzalez.tension.domain.model.ActionSignal
import com.estebancoloradogonzalez.tension.domain.model.ExercisePairSummary
import com.estebancoloradogonzalez.tension.domain.model.ExerciseSummaryItem
import com.estebancoloradogonzalez.tension.domain.model.ProgressionClassification
import com.estebancoloradogonzalez.tension.domain.model.SessionSummary
import com.estebancoloradogonzalez.tension.domain.rules.HypertrophyRangeRule
import com.estebancoloradogonzalez.tension.ui.components.CardioRecordBlock
import com.estebancoloradogonzalez.tension.ui.components.EntityNameText
import com.estebancoloradogonzalez.tension.ui.components.ProgressionIndicator
import com.estebancoloradogonzalez.tension.ui.components.cardioStageReachedRes
import com.estebancoloradogonzalez.tension.ui.components.classificationColor
import com.estebancoloradogonzalez.tension.ui.components.classificationLabel
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionSummaryScreen(
    onNavigateToHome: () -> Unit,
    onNavigateToExerciseHistory: (Long) -> Unit,
    viewModel: SessionSummaryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                expandedHeight = 96.dp,
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.session_summary_title),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        if (uiState is SessionSummaryUiState.Success) {
                            val summary = (uiState as SessionSummaryUiState.Success).summary
                            EntityNameText(
                                text = stringResource(
                                    R.string.session_routine_version_format,
                                    summary.routineName,
                                    summary.versionNumber,
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                ),
            )
        },
    ) { innerPadding ->
        when (val state = uiState) {
            is SessionSummaryUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
            is SessionSummaryUiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            is SessionSummaryUiState.Success -> {
                SessionSummaryContent(
                    summary = state.summary,
                    onNavigateToHome = onNavigateToHome,
                    onNavigateToExerciseHistory = onNavigateToExerciseHistory,
                    modifier = Modifier.padding(innerPadding),
                )
            }
        }
    }
}

@Composable
private fun SessionSummaryContent(
    summary: SessionSummary,
    onNavigateToHome: () -> Unit,
    onNavigateToExerciseHistory: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tonnageFormatter = NumberFormat.getIntegerInstance(Locale("es", "ES"))
    val isCompleted = summary.status == "COMPLETED"

    LazyColumn(
        modifier = modifier.fillMaxSize(),
    ) {
        // 1. Status + Tonnage Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isCompleted) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                ),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = if (isCompleted) {
                            stringResource(R.string.session_summary_completed)
                        } else {
                            stringResource(R.string.session_summary_incomplete)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isCompleted) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onErrorContainer
                        },
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${tonnageFormatter.format(summary.totalTonnageKg.toLong())} Kg",
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 32.sp),
                        color = if (isCompleted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onErrorContainer
                        },
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(
                            R.string.session_summary_exercises_completed,
                            summary.completedExercises,
                            summary.totalExercises,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isCompleted) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onErrorContainer
                        },
                    )
                }
            }
        }

        // 2. Divider
        item {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }

        // 3. Exercise list
        items(summary.exercises) { item ->
            ExerciseSummaryRow(
                item = item,
                onClick = { onNavigateToExerciseHistory(item.exerciseId) },
            )
        }

        // 4. Cardio, apart from the weights and only if it was done (HU-55, CA-55.07)
        summary.cardio?.let { record ->
            item {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                CardioRecordBlock(record = record)
            }
        }

        // 5. The stage this session unlocked, if any (HU-56, CA-56.04)
        summary.cardioStageReached?.let(::cardioStageReachedRes)?.let { messageRes ->
            item { CardioStageReachedCard(messageRes = messageRes) }
        }

        // 6. Spacer + Button
        item {
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onNavigateToHome,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Text(text = stringResource(R.string.session_summary_go_home))
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun CardioStageReachedCard(@StringRes messageRes: Int) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
    ) {
        Text(
            text = stringResource(messageRes),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Composable
private fun ExerciseSummaryRow(
    item: ExerciseSummaryItem,
    onClick: () -> Unit,
) {
    // Alto mínimo y no fijo: un ejercicio entrenado con dos implementos gana un renglón por
    // cada uno (CA-40.02). Con uno solo la fila mide lo mismo que siempre (CA-40.08).
    ListItem(
        modifier = Modifier
            .heightIn(min = 80.dp)
            .clickable(onClick = onClick),
        leadingContent = {
            ProgressionIndicator(classification = item.classification)
        },
        headlineContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                EntityNameText(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = if (item.isMastered) Modifier.weight(1f, fill = false) else Modifier,
                )
                if (item.isMastered) {
                    AssistChip(
                        onClick = {},
                        label = {
                            Text(
                                text = stringResource(R.string.session_summary_mastered),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        ),
                    )
                }
            }
        },
        supportingContent = {
            Column {
                // Line 1: Classification + context
                if (item.pairs.size > 1) {
                    // Un renglón por implemento: la clasificación se resolvió por par y
                    // mostrarla agregada escondería justo lo que la historia hace visible
                    // — que estrenar una polea no es un bache de la mancuerna.
                    item.pairs.forEach { pair ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            ProgressionIndicator(classification = pair.classification)
                            Text(
                                text = "${pair.equipmentTypeName} · " +
                                    formatPairClassification(pair, item),
                                style = MaterialTheme.typography.bodyMedium,
                                color = classificationColor(pair.classification),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        // La señal de rango es del par (HU-46): cada implemento lleva la suya.
                        SignalLines(signal = pair.signal, classification = pair.classification)
                    }
                } else {
                    val classificationText = formatClassificationLine(item)
                    if (classificationText != null) {
                        Text(
                            text = classificationText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = classificationColor(item.classification),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                // Line 2: Action signal — con varios implementos ya va en cada renglón de par
                if (item.pairs.size <= 1) {
                    SignalLines(signal = item.signal, classification = item.classification)
                }
                // Line 3: Series count
                Text(
                    text = "${item.completedSets}/${item.prescribedSets} series",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
    )
}

@Composable
private fun formatClassificationLine(item: ExerciseSummaryItem): String? {
    val classification = classificationLabel(item.classification, item.consolidationStreak)
        ?: return null
    val context = when {
        item.isBodyweight -> "Peso corporal"
        item.isIsometric -> "Isométrico"
        else -> "%.1f Kg".format(item.weightKg)
    }
    return "$classification · $context"
}

/**
 * Line of one implement. A pair without classification —breaking in an implement on an
 * isometric— is announced as «Sin historial» and never as a regression (CA-40.02).
 */
@Composable
private fun formatPairClassification(
    pair: ExercisePairSummary,
    item: ExerciseSummaryItem,
): String {
    val classText = classificationLabel(pair.classification, pair.consolidationStreak)
        ?: stringResource(R.string.classification_no_history)
    val context = when {
        item.isBodyweight -> "Peso corporal"
        item.isIsometric -> "Isométrico"
        else -> "%.1f Kg".format(pair.weightKg)
    }
    return "$classText · $context"
}

/**
 * Signal of the exercise or the pair. Once the count is complete the raise has no streak
 * line — the classification already says «Consolidación 2 de 2» (CA-60.05) — and no number: the
 * executant chooses how much (HU-54, CA-54.01). There is no «Bajar peso» line any more: the
 * weight was lowered in the moment (CA-54.06).
 */
@Composable
private fun SignalLines(
    signal: ActionSignal,
    classification: ProgressionClassification?,
) {
    Text(
        text = formatActionSignal(signal, classification),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun formatActionSignal(
    signal: ActionSignal,
    classification: ProgressionClassification?,
): String {
    return when (signal) {
        is ActionSignal.AddExtraWeight -> stringResource(R.string.raise_indication_ballast)
        is ActionSignal.Consolidating -> stringResource(
            R.string.summary_signal_consolidating,
            signal.streak.coerceAtMost(HypertrophyRangeRule.SESSIONS_TO_INCREASE),
        )
        is ActionSignal.WithinRange -> stringResource(R.string.summary_signal_within_range)
        is ActionSignal.IncreaseLoad -> stringResource(R.string.raise_indication)
        // Only outside the 8–12 range: technical-failure exercises (CA-53.17).
        is ActionSignal.ProgressInReps ->
            "Suma repeticiones antes de subir peso"
        is ActionSignal.MaintainLoad ->
            signal.message
        is ActionSignal.BodyweightSignal -> {
            val diffText = when {
                signal.diff == null -> ""
                signal.diff > 0 -> " (+${signal.diff})"
                signal.diff == 0 -> " (=)"
                else -> " (${signal.diff})"
            }
            "${signal.totalReps} reps totales$diffText"
        }
        is ActionSignal.IsometricSignal -> {
            val statusText = when (classification) {
                ProgressionClassification.POSITIVE_PROGRESSION -> "Progresando"
                ProgressionClassification.MAINTENANCE -> "Manteniendo"
                ProgressionClassification.REGRESSION -> "Regresando"
                else -> ""
            }
            "${signal.setCount}×${signal.avgSeconds}s — $statusText"
        }
        is ActionSignal.IsometricMastered ->
            "4×45s — \uD83C\uDFC6 Dominado"
        is ActionSignal.FirstSession ->
            "Primera vez: aún no hay con qué comparar"
    }
}
