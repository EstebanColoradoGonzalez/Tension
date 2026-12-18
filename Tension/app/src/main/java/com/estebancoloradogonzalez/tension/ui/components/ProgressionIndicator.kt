package com.estebancoloradogonzalez.tension.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.estebancoloradogonzalez.tension.domain.model.ProgressionClassification

/**
 * Icon of a classification. A signal is never carried by color alone (RNF05): every
 * classification has its own glyph, and the color comes from [classificationColor].
 */
@Composable
fun ProgressionIndicator(classification: ProgressionClassification?) {
    Box(
        modifier = Modifier.size(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        val glyph = glyphOf(classification) ?: return@Box
        Text(
            text = glyph,
            fontSize = 20.sp,
            color = classificationColor(classification),
        )
    }
}

private fun glyphOf(classification: ProgressionClassification?): String? = when (classification) {
    ProgressionClassification.PROGRESSION -> "▲"
    ProgressionClassification.CONSOLIDATION -> "◆"
    ProgressionClassification.WEIGHT_ADJUSTED -> "↓"
    ProgressionClassification.NO_PROGRESS -> "●"
    ProgressionClassification.FIRST_SESSION -> "○"
    ProgressionClassification.POSITIVE_PROGRESSION -> "↑"
    ProgressionClassification.MAINTENANCE -> "="
    ProgressionClassification.REGRESSION -> "↓"
    null -> null
}
