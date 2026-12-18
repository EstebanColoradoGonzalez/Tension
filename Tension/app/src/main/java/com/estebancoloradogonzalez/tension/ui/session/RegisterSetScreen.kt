package com.estebancoloradogonzalez.tension.ui.session

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.estebancoloradogonzalez.tension.R
import com.estebancoloradogonzalez.tension.domain.model.PreselectionOrigin
import com.estebancoloradogonzalez.tension.domain.model.WeightUnit
import com.estebancoloradogonzalez.tension.domain.rules.SetLoadViolation
import com.estebancoloradogonzalez.tension.domain.rules.SetRangeNotice
import com.estebancoloradogonzalez.tension.domain.util.WeightConverter
import com.estebancoloradogonzalez.tension.ui.components.CounterText
import com.estebancoloradogonzalez.tension.ui.components.EntityNameText
import com.estebancoloradogonzalez.tension.ui.session.components.IsometricChronometer
import com.estebancoloradogonzalez.tension.ui.session.components.SetEquipmentSelector
import com.estebancoloradogonzalez.tension.ui.session.components.WeightUnitSelector
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterSetScreen(
    /** Vuelve a la sesión con el aviso en directo de la serie registrada, o `null`. */
    onNavigateBack: (setNotice: String?) -> Unit,
    viewModel: RegisterSetViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.navigateBack.collect { result ->
            onNavigateBack(result.message(context))
        }
    }

    // The set is no longer the one in the window: nothing to correct and nothing to
    // explain, the action simply no longer exists (CA-47.07).
    LaunchedEffect(uiState.isCorrectionWindowClosed) {
        if (uiState.isCorrectionWindowClosed) onNavigateBack(null)
    }

    if (uiState.isLoading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
        return
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                expandedHeight = 96.dp,
                title = {
                    // The set counter is measured first (no weight), so it always keeps
                    // the space it needs; the exercise name is the one that yields.
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        EntityNameText(
                            text = uiState.exerciseName,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        CounterText(
                            text = when {
                                // The title says the set is corrected, not registered (CA-47.03).
                                uiState.isCorrection -> stringResource(
                                    R.string.correct_set_title_format,
                                    uiState.currentSetNumber,
                                )
                                uiState.currentSetNumber > uiState.totalSets -> stringResource(
                                    R.string.register_set_extra_title_format,
                                    uiState.currentSetNumber - uiState.totalSets,
                                )
                                else -> stringResource(
                                    R.string.register_set_title_format,
                                    uiState.currentSetNumber,
                                    uiState.totalSets,
                                )
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { onNavigateBack(null) }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.register_set_cancel),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            uiState.registeredValues?.let { registered ->
                RegisteredValuesCard(values = registered, isIsometric = uiState.isIsometric)
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Aviso de la serie anterior (CA-46.05): arriba, para leerlo antes de elegir el
            // peso, y sin tapar el formulario. No bloquea nada.
            uiState.previousSetNotice?.let { notice ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    ),
                ) {
                    Text(
                        text = setNoticeText(context, notice),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(16.dp),
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // El implemento va antes del peso porque lo gobierna: decide si el campo se
            // captura y qué significa el número (CA-39.04, CA-39.05).
            SetEquipmentSelector(
                options = uiState.equipmentOptions,
                selectedId = uiState.selectedEquipmentTypeId,
                onSelected = viewModel::onEquipmentSelected,
                error = uiState.equipmentError,
            )

            // Por qué nace con ese implemento. Sin rótulo cuando es la primera opción del
            // catálogo: no hay nada que explicar (CA-41.05).
            // When correcting, the label says why the implement is not touched (CA-47.03).
            val originLabel = when {
                uiState.isCorrection -> stringResource(R.string.correct_set_equipment_locked)
                uiState.preselectionOrigin == PreselectionOrigin.PLAN_SUGGESTION ->
                    stringResource(R.string.register_set_equipment_from_plan)
                uiState.preselectionOrigin == PreselectionOrigin.LAST_USED ->
                    stringResource(R.string.register_set_equipment_last_used)
                else -> null
            }
            if (originLabel != null) {
                Text(
                    text = originLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            WeightSection(
                uiState = uiState,
                onValueChange = viewModel::onWeightChanged,
                onUnitSelected = viewModel::onUnitSelected,
                onWeightStep = viewModel::onWeightStep,
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (uiState.showChronometer) {
                IsometricChronometer(
                    timerState = uiState.timerState,
                    timerSeconds = uiState.timerSeconds,
                    minSeconds = uiState.minSeconds,
                    maxSeconds = uiState.maxSeconds,
                    onStartTimer = viewModel::onStartTimer,
                    onStopTimer = viewModel::onStopTimer,
                    onResetTimer = viewModel::onResetTimer,
                )
            } else {
                RepsField(uiState = uiState, onValueChange = viewModel::onRepsChanged)
            }

            Spacer(modifier = Modifier.height(16.dp))

            RirSelector(
                selectedRir = uiState.selectedRir,
                onRirSelected = viewModel::onRirSelected,
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = { viewModel.onConfirm() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                enabled = uiState.isConfirmEnabled,
            ) {
                Text(text = stringResource(R.string.register_set_confirm))
            }

            Spacer(modifier = Modifier.height(8.dp))

            TextButton(
                onClick = { onNavigateBack(null) },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text(
                    text = stringResource(R.string.register_set_cancel),
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/** What was registered, above the correction form (HU-47, CA-47.03). */
@Composable
private fun RegisteredValuesCard(
    values: RegisteredSetValues,
    isIsometric: Boolean,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Text(
            text = stringResource(
                R.string.correct_set_registered_format,
                values.weight,
                stringResource(unitLabelRes(values.unit)),
                values.reps,
                stringResource(
                    if (isIsometric) {
                        R.string.register_set_seconds_suffix
                    } else {
                        R.string.register_set_reps_suffix
                    },
                ),
                values.rir,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
        )
    }
}

private fun unitLabelRes(unit: WeightUnit): Int = when (unit) {
    WeightUnit.KG -> R.string.register_set_unit_kg
    WeightUnit.LB -> R.string.register_set_unit_lb
}

@Composable
private fun WeightSection(
    uiState: RegisterSetUiState,
    onValueChange: (String) -> Unit,
    onUnitSelected: (WeightUnit) -> Unit,
    onWeightStep: (Boolean) -> Unit,
) {
    Column {
        Row(verticalAlignment = Alignment.Top) {
            WeightField(
                uiState = uiState,
                onValueChange = onValueChange,
                modifier = Modifier.weight(1f),
            )

            if (uiState.isUnitSelectorVisible) {
                Spacer(modifier = Modifier.width(8.dp))
                WeightUnitSelector(
                    selectedUnit = uiState.captureUnit,
                    onUnitSelected = onUnitSelected,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }

        if (uiState.isWeightEditable) {
            Spacer(modifier = Modifier.height(8.dp))
            WeightStepControls(unit = uiState.captureUnit, onWeightStep = onWeightStep)
        }

        if (uiState.isAddedWeight) {
            Text(
                text = stringResource(R.string.register_set_weight_added_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun WeightStepControls(
    unit: WeightUnit,
    onWeightStep: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedIconButton(
            onClick = { onWeightStep(false) },
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Remove,
                contentDescription = stringResource(R.string.register_set_weight_decrease),
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        OutlinedIconButton(
            onClick = { onWeightStep(true) },
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = stringResource(R.string.register_set_weight_increase),
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Text(
            text = stringResource(
                R.string.register_set_increment_hint_format,
                stringResource(
                    if (unit == WeightUnit.LB) {
                        R.string.register_set_increment_lb
                    } else {
                        R.string.register_set_increment_kg
                    },
                ),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun WeightField(
    uiState: RegisterSetUiState,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = when {
        uiState.isIsometric -> stringResource(R.string.register_set_weight_isometric_label)
        // `Peso Añadido` es lo único que se captura sobre un ejercicio de peso corporal, y
        // la etiqueta lo nombra: el valor es el lastre, no el peso movido (CA-39.05).
        uiState.isAddedWeight -> stringResource(
            R.string.register_set_weight_added_label_format,
            stringResource(unitLabelRes(uiState.captureUnit)),
        )
        !uiState.isWeightEditable -> stringResource(
            R.string.register_set_weight_bodyweight_label,
        )
        else -> stringResource(
            R.string.register_set_weight_label_format,
            stringResource(unitLabelRes(uiState.captureUnit)),
        )
    }

    // With the selector on screen the unit is already visible; the in-field suffix is
    // only needed for exercises without external load, where there is no selector.
    val trailingIcon: @Composable (() -> Unit)? = if (uiState.isUnitSelectorVisible) {
        null
    } else {
        {
            Text(
                text = stringResource(R.string.register_set_weight_suffix),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    val convertedHint = uiState.convertedWeightKg
        ?.takeIf { uiState.captureUnit == WeightUnit.LB }

    val violationText = uiState.weightViolation?.let { violationText(it, uiState.captureUnit) }
    val supportingText: @Composable (() -> Unit)? = when {
        uiState.weightError != null -> {
            { Text(uiState.weightError, color = MaterialTheme.colorScheme.error) }
        }
        violationText != null -> {
            { Text(violationText, color = MaterialTheme.colorScheme.error) }
        }
        convertedHint != null -> {
            {
                Text(
                    text = stringResource(
                        R.string.register_set_converted_hint_format,
                        String.format(Locale("es"), "%.2f", convertedHint),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        else -> null
    }

    OutlinedTextField(
        value = uiState.weightInput,
        onValueChange = onValueChange,
        label = { Text(label) },
        trailingIcon = trailingIcon,
        isError = uiState.weightError != null || violationText != null,
        supportingText = supportingText,
        enabled = uiState.isWeightEditable,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier.fillMaxWidth(),
        colors = if (!uiState.isWeightEditable) {
            OutlinedTextFieldDefaults.colors(
                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    .copy(alpha = 0.5f),
                disabledTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledBorderColor = MaterialTheme.colorScheme.outline,
            )
        } else {
            OutlinedTextFieldDefaults.colors()
        },
    )
}

@Composable
private fun RepsField(
    uiState: RegisterSetUiState,
    onValueChange: (String) -> Unit,
) {
    val label = if (uiState.isIsometric) {
        stringResource(R.string.register_set_seconds_label)
    } else {
        stringResource(R.string.register_set_reps_label)
    }

    val suffix = if (uiState.isIsometric) {
        stringResource(R.string.register_set_seconds_suffix)
    } else {
        stringResource(R.string.register_set_reps_suffix)
    }

    val supportingText: @Composable (() -> Unit)? = when {
        uiState.repsError != null -> {
            { Text(uiState.repsError, color = MaterialTheme.colorScheme.error) }
        }
        uiState.isIsometric -> {
            {
                Text(
                    text = stringResource(R.string.register_set_seconds_reference),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        else -> null
    }

    OutlinedTextField(
        value = uiState.reps,
        onValueChange = onValueChange,
        label = { Text(label) },
        trailingIcon = {
            Text(
                text = suffix,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        isError = uiState.repsError != null,
        supportingText = supportingText,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun RirSelector(
    selectedRir: Int?,
    onRirSelected: (Int) -> Unit,
) {
    Column {
        Text(
            text = stringResource(R.string.register_set_rir_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (rir in 0..2) {
                val isSelected = rir == selectedRir
                val rirDescription = "RIR $rir"

                Surface(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onRirSelected(rir) }
                        .semantics { contentDescription = rirDescription },
                    shape = CircleShape,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    border = if (isSelected) {
                        null
                    } else {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "$rir",
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Text of the live notice (CA-46.05, CA-53.14). One function for the snackbar back in the
 * session and for the card of the next form, so the two can never say different things.
 */
private fun setNoticeText(context: Context, notice: SetRangeNotice): String = when (notice) {
    is SetRangeNotice.LowerNextSet -> context.getString(R.string.set_notice_lower_next)
    is SetRangeNotice.TwelveReps -> notice.sessionNumber?.let {
        context.getString(R.string.set_notice_twelve_reps_counting, it)
    } ?: context.getString(R.string.set_notice_twelve_reps)
    is SetRangeNotice.RaiseDue -> if (notice.addBallast) {
        context.getString(R.string.raise_indication_ballast)
    } else {
        context.getString(R.string.raise_indication)
    }
}

/**
 * Message of a weight restriction (HU-54), next to the weight field: the weight in the capture
 * unit the form is using, with its rounding (CA-54.10) — «Ya dominaste 44.1 lb: …».
 */
@Composable
private fun violationText(violation: SetLoadViolation, unit: WeightUnit): String = when (violation) {
    is SetLoadViolation.RaiseRequired -> stringResource(
        R.string.error_raise_required,
        WeightConverter.formatForDisplay(violation.masteredWeightKg, unit),
    )
    is SetLoadViolation.BallastRequired -> stringResource(R.string.error_ballast_required)
    is SetLoadViolation.LowerRequired -> stringResource(
        R.string.error_lower_required,
        WeightConverter.formatForDisplay(violation.firstSetWeightKg, unit),
    )
}

/** What the session shows when the form closes: the correction, the notice, or nothing. */
private fun SetRegistered.message(context: Context): String? = when {
    correctedSetNumber != null -> context.getString(R.string.correct_set_done_format, correctedSetNumber)
    else -> notice?.let { setNoticeText(context, it) }
}
