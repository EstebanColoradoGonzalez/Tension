package com.estebancoloradogonzalez.tension.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.estebancoloradogonzalez.tension.R
import com.estebancoloradogonzalez.tension.domain.model.ProgressionClassification
import com.estebancoloradogonzalez.tension.domain.rules.HypertrophyRangeRule
import com.estebancoloradogonzalez.tension.ui.theme.LocalTensionSemanticColors

/**
 * Text of a classification, the same in the post-session summary, the exercise history and
 * the session detail (HU-53, CA-53.13): «Progresión», «Consolidación n de 4», «Peso
 * ajustado», «Sin avance», «Primera sesión». The three labels of HU-10 only reach isometric
 * and technical-failure exercises (CA-53.17). Null when there is no classification.
 *
 * [consolidationStreak] is the «n» of a «Consolidación»; it never reads past 4.
 */
@Composable
fun classificationLabel(
    classification: ProgressionClassification?,
    consolidationStreak: Int?,
): String? = when (classification) {
    null -> null
    ProgressionClassification.FIRST_SESSION -> stringResource(R.string.classification_first_session)
    ProgressionClassification.WEIGHT_ADJUSTED ->
        stringResource(R.string.classification_weight_adjusted)
    ProgressionClassification.CONSOLIDATION -> stringResource(
        R.string.classification_consolidation,
        (consolidationStreak ?: 1).coerceIn(1, HypertrophyRangeRule.SESSIONS_TO_INCREASE),
    )
    ProgressionClassification.PROGRESSION -> stringResource(R.string.classification_progression)
    ProgressionClassification.NO_PROGRESS -> stringResource(R.string.classification_no_progress)
    ProgressionClassification.POSITIVE_PROGRESSION ->
        stringResource(R.string.classification_positive_progression)
    ProgressionClassification.MAINTENANCE -> stringResource(R.string.classification_maintenance)
    ProgressionClassification.REGRESSION -> stringResource(R.string.classification_regression)
}

/**
 * Color of a classification. A «Peso ajustado» and a first session are neutral: adjusting
 * the weight never punishes (CA-53.05), so it never takes the color of a regression.
 */
@Composable
fun classificationColor(classification: ProgressionClassification?): Color {
    val semanticColors = LocalTensionSemanticColors.current
    return when (classification) {
        ProgressionClassification.PROGRESSION,
        ProgressionClassification.CONSOLIDATION,
        ProgressionClassification.POSITIVE_PROGRESSION,
        -> semanticColors.progressionPositive
        ProgressionClassification.NO_PROGRESS,
        ProgressionClassification.MAINTENANCE,
        -> semanticColors.maintenance
        ProgressionClassification.REGRESSION -> semanticColors.regression
        ProgressionClassification.WEIGHT_ADJUSTED,
        ProgressionClassification.FIRST_SESSION,
        null,
        -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}
