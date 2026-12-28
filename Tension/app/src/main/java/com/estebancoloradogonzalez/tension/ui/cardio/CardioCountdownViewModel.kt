package com.estebancoloradogonzalez.tension.ui.cardio

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.estebancoloradogonzalez.tension.domain.rules.CardioCountdownRule
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.ConsumeNotificationsOffNoticeUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.GetAdaptationProgressUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.GetCardioProgressUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.StartCardioUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.StopCardioUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Countdown of the bicycle (HU-55) and choice of intervals (HU-56, CA-56.05). */
@HiltViewModel
class CardioCountdownViewModel @Inject constructor(
    private val getCardioProgressUseCase: GetCardioProgressUseCase,
    private val startCardioUseCase: StartCardioUseCase,
    private val stopCardioUseCase: StopCardioUseCase,
    private val consumeNotificationsOffNoticeUseCase: ConsumeNotificationsOffNoticeUseCase,
    getAdaptationProgressUseCase: GetAdaptationProgressUseCase,
    private val launcher: CardioCountdownLauncher,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val sessionId: Long = checkNotNull(savedStateHandle["sessionId"])

    private val _uiState = MutableStateFlow(CardioCountdownUiState())
    val uiState: StateFlow<CardioCountdownUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<CardioCountdownEvent>()
    val events: SharedFlow<CardioCountdownEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            getCardioProgressUseCase(sessionId).collect { progress ->
                _uiState.update { current ->
                    current.copy(
                        isLoading = false,
                        progress = progress,
                        // With the time up there is nothing left to ask: the question closes and
                        // the full time is saved (CA-55.06).
                        stopElapsedSeconds = current.stopElapsedSeconds
                            ?.takeIf { progress?.cardio?.isRunning == true && progress.remainingSeconds > 0 },
                        // Once started the choice is spent: dropping the countdown asks again,
                        // with the prescribed session preselected (CA-56.05).
                        isIntervalsSelected = current.isIntervalsSelected &&
                            progress?.cardio?.canChooseIntervals == true,
                    )
                }
            }
        }
        viewModelScope.launch {
            getAdaptationProgressUseCase().collect { adaptation ->
                _uiState.update { it.copy(adaptation = adaptation) }
            }
        }
    }

    /** Only before starting: with the countdown running the choice is closed (HU-56, CA-56.05). */
    fun onIntervalsSelected(isSelected: Boolean) {
        if (_uiState.value.progress?.cardio?.canChooseIntervals != true) return
        _uiState.update { it.copy(isIntervalsSelected = isSelected) }
    }

    /** Starts whether or not the notifications are allowed; without them it only tells it once. */
    fun onStart(areNotificationsEnabled: Boolean) {
        val state = _uiState.value
        val withIntervals = state.isIntervalsSelected && state.progress?.cardio?.canChooseIntervals == true
        viewModelScope.launch {
            try {
                startCardioUseCase(sessionId, withIntervals)
                launcher.launch()
                if (!areNotificationsEnabled && consumeNotificationsOffNoticeUseCase()) {
                    _uiState.update { it.copy(showNotificationsOffNotice = true) }
                }
            } catch (_: IllegalStateException) {
                // The session was closed or discarded from somewhere else.
                _events.emit(CardioCountdownEvent.StartFailed)
            }
        }
    }

    /** Below one minute there is nothing to save nor to ask: it just stops (CA-55.13). */
    fun onStopRequested() {
        val progress = _uiState.value.progress?.takeIf { it.cardio.isRunning } ?: return
        if (progress.remainingSeconds == 0) return
        if (CardioCountdownRule.isRecordable(progress.elapsedSeconds)) {
            _uiState.update { it.copy(stopElapsedSeconds = progress.elapsedSeconds) }
        } else {
            stop(progress.elapsedSeconds)
        }
    }

    fun onSaveConfirmed() {
        val elapsedSeconds = _uiState.value.stopElapsedSeconds ?: return
        _uiState.update { it.copy(stopElapsedSeconds = null) }
        stop(elapsedSeconds)
    }

    fun onKeepGoing() {
        _uiState.update { it.copy(stopElapsedSeconds = null) }
    }

    fun onNotificationsOffNoticeDismissed() {
        _uiState.update { it.copy(showNotificationsOffNotice = false) }
    }

    private fun stop(elapsedSeconds: Int) {
        viewModelScope.launch {
            try {
                stopCardioUseCase(sessionId, elapsedSeconds)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _events.emit(CardioCountdownEvent.StopFailed)
            }
        }
    }
}
