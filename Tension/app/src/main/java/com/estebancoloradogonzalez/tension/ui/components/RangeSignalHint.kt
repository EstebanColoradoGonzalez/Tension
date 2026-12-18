package com.estebancoloradogonzalez.tension.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.estebancoloradogonzalez.tension.R
import com.estebancoloradogonzalez.tension.domain.rules.RangeSignal

/**
 * The indication an exercise carries next to its weight, in the session list and in the
 * preview (HU-54, CA-54.01): «▲ Es momento de subir el peso — tú eliges cuánto», «▲ Es momento
 * de agregar lastre — tú eliges cuánto» or «· consolidando n de 4» (CA-53.03). Never a weight
 * nor an increment (CA-54.02), and always with a symbol, never by color alone (RNF05). Inside
 * the range nothing is said: keeping the weight is what the weight already expresses.
 *
 * It lives here because both screens show it, so the two cannot drift apart.
 */
@Composable
fun rangeSignalHint(signal: RangeSignal): String? = when (signal) {
    is RangeSignal.Increase -> stringResource(R.string.raise_indication)
    is RangeSignal.AddExtraWeight -> stringResource(R.string.raise_indication_ballast)
    is RangeSignal.Consolidating ->
        stringResource(R.string.session_range_hint_consolidating, signal.streak)
    is RangeSignal.InRange -> null
}
