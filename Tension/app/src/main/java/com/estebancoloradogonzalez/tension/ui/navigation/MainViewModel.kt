package com.estebancoloradogonzalez.tension.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.estebancoloradogonzalez.tension.domain.model.CardioSettlement
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.FixCardioWeekUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.GetRunningCardioUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.SettleCardioUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.profile.CheckProfileExistsUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.session.ResolveStaleSessionUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.tree.RecalculateTreeStateUseCase
import com.estebancoloradogonzalez.tension.domain.util.CurrentDateProvider
import com.estebancoloradogonzalez.tension.ui.cardio.CardioCountdownLauncher
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class StartDestination {
    LOADING,
    ONBOARDING,
    HOME,
}

@HiltViewModel
class MainViewModel @Inject constructor(
    checkProfileExistsUseCase: CheckProfileExistsUseCase,
    private val resolveStaleSessionUseCase: ResolveStaleSessionUseCase,
    private val recalculateTreeStateUseCase: RecalculateTreeStateUseCase,
    private val currentDateProvider: CurrentDateProvider,
    private val settleCardioUseCase: SettleCardioUseCase,
    private val getRunningCardioUseCase: GetRunningCardioUseCase,
    private val cardioCountdownLauncher: CardioCountdownLauncher,
    private val fixCardioWeekUseCase: FixCardioWeekUseCase,
) : ViewModel() {

    private val _countdownToOpen = MutableStateFlow<Long?>(null)

    /** Session whose countdown the navigation has to open, after tapping its notification. */
    val countdownToOpen: StateFlow<Long?> = _countdownToOpen.asStateFlow()

    init {
        resumeCountdown()

        // La primera emisión es inmediata —cubre el arranque de la app— y las siguientes
        // llegan al cruzar la medianoche con la app abierta. Es el único momento en que el
        // sistema puede resolver lo que quedó del día anterior: con la app cerrada no corre
        // nada, así que el barrido ocurre en cuanto vuelve a abrirse.
        viewModelScope.launch {
            currentDateProvider.dateFlow().collect {
                fixCardioWeek()
                try {
                    resolveStaleSessionUseCase()
                    // DESPUÉS del barrido, nunca antes, y por eso va aquí y no en un
                    // observador aparte: el barrido cierra la sesión de ayer conservando su
                    // fecha original. Recalcular primero leería una fecha de último
                    // entrenamiento desactualizada y marchitaría el árbol de alguien que sí
                    // entrenó. Si el barrido se mueve algún día, esto se mueve con él.
                    recalculateTreeStateUseCase()
                } catch (_: Exception) {
                    // El barrido es best-effort: si falla, la sesión sigue reanudable a mano.
                }
            }
        }
    }

    /**
     * Before the sweep, never after it: closing yesterday's session may change the stage, and the
     * week that starts was planned without it (HU-58, CA-58.06).
     */
    private suspend fun fixCardioWeek() {
        try {
            fixCardioWeekUseCase()
        } catch (_: Exception) {
            // Best-effort: whatever could alter the week fixes it first, in its own transaction.
        }
    }

    /**
     * The phone may have killed the application with the countdown running (HU-55, CA-55.14): if
     * the time is up it is recorded, and if not the service comes back to finish it.
     */
    private fun resumeCountdown() {
        viewModelScope.launch {
            try {
                if (settleCardioUseCase() == CardioSettlement.RUNNING) cardioCountdownLauncher.launch()
            } catch (_: Exception) {
                // Best-effort, like the sweep: the countdown is settled again wherever it is read.
            }
        }
    }

    /**
     * Opens the countdown that is running **now**. Reopening the application from the recents
     * delivers the old tap again, and by then there may be nothing to open.
     */
    fun onCountdownOpened() {
        viewModelScope.launch {
            try {
                _countdownToOpen.value = getRunningCardioUseCase().first()?.sessionId
            } catch (_: Exception) {
                // The application is already open: the countdown is one tap away in the session.
            }
        }
    }

    fun onCountdownOpenHandled() {
        _countdownToOpen.value = null
    }

    val startDestination: StateFlow<StartDestination> = checkProfileExistsUseCase()
        .map { exists ->
            if (exists) StartDestination.HOME else StartDestination.ONBOARDING
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = StartDestination.LOADING,
        )
}
