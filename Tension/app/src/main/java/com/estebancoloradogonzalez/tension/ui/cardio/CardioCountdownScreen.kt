package com.estebancoloradogonzalez.tension.ui.cardio

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.estebancoloradogonzalez.tension.R
import com.estebancoloradogonzalez.tension.domain.model.CardioProgress
import com.estebancoloradogonzalez.tension.domain.util.CardioTimeFormatter
import com.estebancoloradogonzalez.tension.ui.components.TensionTopAppBar
import com.estebancoloradogonzalez.tension.ui.components.cardioGuideRes
import com.estebancoloradogonzalez.tension.ui.components.cardioPrescriptionText

@Composable
fun CardioCountdownScreen(
    onNavigateBack: () -> Unit,
    viewModel: CardioCountdownViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val startErrorMessage = stringResource(R.string.cardio_start_error)
    val stopErrorMessage = stringResource(R.string.cardio_save_error)
    val notifications = NotificationManagerCompat.from(LocalContext.current)

    // Whatever the answer, the countdown starts: the permission only decides whether the time
    // left can be seen outside the application (CA-55.15).
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.onStart(notifications.areNotificationsEnabled())
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                CardioCountdownEvent.StartFailed -> snackbarHostState.showSnackbar(startErrorMessage)
                CardioCountdownEvent.StopFailed -> snackbarHostState.showSnackbar(stopErrorMessage)
            }
        }
    }

    Scaffold(
        topBar = {
            TensionTopAppBar(
                title = uiState.progress?.cardio?.prescription?.exerciseName.orEmpty(),
                onNavigateBack = onNavigateBack,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
        val progress = uiState.progress
        when {
            uiState.isLoading -> Box(modifier = contentModifier, contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            progress == null -> Box(modifier = contentModifier, contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.cardio_unavailable),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            else -> CountdownContent(
                progress = progress,
                onStart = {
                    val areEnabled = notifications.areNotificationsEnabled()
                    if (!areEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        viewModel.onStart(areEnabled)
                    }
                },
                onStop = viewModel::onStopRequested,
                onNavigateBack = onNavigateBack,
                modifier = contentModifier,
            )
        }
    }

    uiState.stopElapsedSeconds?.let { elapsedSeconds ->
        StopDialog(
            elapsedSeconds = elapsedSeconds,
            onSave = viewModel::onSaveConfirmed,
            onKeepGoing = viewModel::onKeepGoing,
        )
    }

    if (uiState.showNotificationsOffNotice) {
        AlertDialog(
            onDismissRequest = viewModel::onNotificationsOffNoticeDismissed,
            text = { Text(text = stringResource(R.string.cardio_notifications_off)) },
            confirmButton = {
                TextButton(onClick = viewModel::onNotificationsOffNoticeDismissed) {
                    Text(text = stringResource(R.string.cardio_notifications_off_confirm))
                }
            },
        )
    }
}

@Composable
private fun CountdownContent(
    progress: CardioProgress,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardio = progress.cardio
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        CountdownRing(progress = progress)
        Text(
            text = cardioPrescriptionText(cardio.prescription),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(cardioGuideRes(cardio.prescription.type)),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        val buttonModifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
        when {
            cardio.isDone -> Button(onClick = onNavigateBack, modifier = buttonModifier) {
                Text(text = stringResource(R.string.cardio_skip_back))
            }
            cardio.isRunning -> OutlinedButton(onClick = onStop, modifier = buttonModifier) {
                Text(text = stringResource(R.string.cardio_stop))
            }
            else -> Button(onClick = onStart, modifier = buttonModifier) {
                Text(text = stringResource(R.string.cardio_start))
            }
        }
    }
}

@Composable
private fun CountdownRing(progress: CardioProgress) {
    val prescription = progress.cardio.prescription
    val performedSeconds = progress.cardio.performedSeconds
    val fraction = if (performedSeconds != null) {
        performedSeconds.toFloat() / prescription.plannedSeconds
    } else {
        progress.remainingSeconds.toFloat() / prescription.plannedSeconds
    }
    Box(contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            progress = { fraction },
            modifier = Modifier.size(240.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            strokeWidth = 12.dp,
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (performedSeconds != null) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp),
                )
                Text(
                    text = stringResource(
                        R.string.cardio_done,
                        CardioTimeFormatter.elapsed(performedSeconds),
                        CardioTimeFormatter.elapsed(prescription.plannedSeconds),
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .width(176.dp)
                        .padding(top = 8.dp),
                )
            } else {
                Text(
                    text = CardioTimeFormatter.remaining(progress.remainingSeconds),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.cardio_remaining),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun StopDialog(
    elapsedSeconds: Int,
    onSave: () -> Unit,
    onKeepGoing: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onKeepGoing,
        title = {
            Text(text = stringResource(R.string.cardio_stop_title, CardioTimeFormatter.elapsed(elapsedSeconds)))
        },
        text = { Text(text = stringResource(R.string.cardio_stop_message)) },
        confirmButton = {
            Button(onClick = onSave) { Text(text = stringResource(R.string.cardio_save)) }
        },
        dismissButton = {
            TextButton(onClick = onKeepGoing) { Text(text = stringResource(R.string.cardio_keep_going)) }
        },
    )
}
