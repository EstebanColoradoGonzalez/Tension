package com.estebancoloradogonzalez.tension.ui.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.estebancoloradogonzalez.tension.R
import com.estebancoloradogonzalez.tension.domain.model.CardioPrescription
import com.estebancoloradogonzalez.tension.domain.model.CardioType
import com.estebancoloradogonzalez.tension.domain.util.CardioTimeFormatter

/** Name of the type of cardio session, the only translation of the code (HU-55). */
@StringRes
fun cardioTypeLabelRes(type: CardioType): Int = when (type) {
    CardioType.ZONE_2 -> R.string.cardio_type_zone_2
    CardioType.EASY -> R.string.cardio_type_easy
    CardioType.VERY_EASY -> R.string.cardio_type_very_easy
}

/** What to do on the bicycle in each type of session (CA-55.04). */
@StringRes
fun cardioGuideRes(type: CardioType): Int = when (type) {
    CardioType.ZONE_2 -> R.string.cardio_guide_zone_2
    CardioType.EASY -> R.string.cardio_guide_easy
    CardioType.VERY_EASY -> R.string.cardio_guide_very_easy
}

/** "15 min · Zona 2" or "5 min · Muy suave · Opcional" (CA-55.03). */
@Composable
fun cardioPrescriptionText(prescription: CardioPrescription): String {
    val minutes = CardioTimeFormatter.minutes(prescription.plannedSeconds)
    val type = stringResource(cardioTypeLabelRes(prescription.type))
    return if (prescription.isOptional) {
        stringResource(R.string.cardio_prescription_optional, minutes, type)
    } else {
        stringResource(R.string.cardio_prescription, minutes, type)
    }
}
