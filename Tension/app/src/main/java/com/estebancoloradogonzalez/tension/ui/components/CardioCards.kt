package com.estebancoloradogonzalez.tension.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.estebancoloradogonzalez.tension.R
import com.estebancoloradogonzalez.tension.domain.model.CardioPrescription
import com.estebancoloradogonzalez.tension.domain.model.CardioRecord
import com.estebancoloradogonzalez.tension.domain.util.CardioTimeFormatter

/**
 * The bicycle at the end of a list of exercises (HU-55, CA-55.03).
 *
 * Without [onClick] it offers nothing to touch: that is how the plan and the preview show it,
 * because its time cannot be changed there (CA-55.12). [statusText] tells how it is going in the
 * active session, always in words and with an icon, never by color alone. With
 * [isWaitingForFullPace] it says when it starts instead of its time (HU-56, CA-56.02).
 */
@Composable
fun CardioCard(
    prescription: CardioPrescription,
    modifier: Modifier = Modifier,
    statusText: String? = null,
    isDone: Boolean = false,
    isWaitingForFullPace: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val doseText = if (isWaitingForFullPace) {
        stringResource(R.string.cardio_from_full_pace)
    } else {
        cardioPrescriptionText(prescription)
    }
    val shape = RoundedCornerShape(12.dp)
    val colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    val cardModifier = modifier
        .fillMaxWidth()
        .heightIn(min = 48.dp)
    if (onClick == null) {
        Card(modifier = cardModifier, shape = shape, colors = colors) {
            CardioCardContent(
                exerciseName = prescription.exerciseName,
                doseText = doseText,
                statusText = statusText,
                isDone = isDone,
            )
        }
    } else {
        Card(onClick = onClick, modifier = cardModifier, shape = shape, colors = colors) {
            CardioCardContent(
                exerciseName = prescription.exerciseName,
                doseText = doseText,
                statusText = statusText,
                isDone = isDone,
            )
        }
    }
}

@Composable
private fun CardioCardContent(
    exerciseName: String,
    doseText: String,
    statusText: String?,
    isDone: Boolean,
) {
    Row(
        modifier = Modifier.padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (isDone) Icons.Filled.CheckCircle else Icons.AutoMirrored.Filled.DirectionsBike,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            EntityNameText(
                text = exerciseName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = doseText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (statusText != null) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/** Cardio done in a session, apart from the weights: "Zona 2: 10:00 de 15:00" (CA-55.07). */
@Composable
fun CardioRecordBlock(record: CardioRecord, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(R.string.cardio_section_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        EntityNameText(
            text = record.exerciseName,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(
                R.string.cardio_record,
                stringResource(cardioTypeLabelRes(record.type)),
                CardioTimeFormatter.elapsed(record.performedSeconds),
                CardioTimeFormatter.elapsed(record.plannedSeconds),
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
