package com.estebancoloradogonzalez.tension.ui.cardio

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.getSystemService
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.lifecycleScope
import com.estebancoloradogonzalez.tension.domain.model.CardioSettlement
import com.estebancoloradogonzalez.tension.domain.model.CardioType
import com.estebancoloradogonzalez.tension.domain.model.SessionCardio
import com.estebancoloradogonzalez.tension.domain.rules.CardioCountdownRule
import com.estebancoloradogonzalez.tension.domain.rules.IntervalPhase
import com.estebancoloradogonzalez.tension.domain.rules.IntervalsRule
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.GetRunningCardioUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.cardio.SettleCardioUseCase
import com.estebancoloradogonzalez.tension.domain.util.MonotonicClock
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Keeps the countdown of the bicycle going outside the screen and ends it (HU-55, CA-55.05).
 *
 * It holds no state of its own: it follows the running countdown in the database. While there is
 * one it stays in the foreground, with a wake lock bounded by the time left; when it is saved,
 * discarded or its session deleted, it leaves without sounding.
 *
 * It implements [LifecycleOwner] so that its coroutines live in a scope with a lifecycle, without
 * adding the `lifecycle-service` dependency for a single class.
 */
@AndroidEntryPoint
class CardioCountdownService : Service(), LifecycleOwner {

    @Inject lateinit var getRunningCardioUseCase: GetRunningCardioUseCase

    @Inject lateinit var settleCardioUseCase: SettleCardioUseCase

    @Inject lateinit var alertPlayer: CardioAlertPlayer

    @Inject lateinit var clock: MonotonicClock

    private val lifecycleRegistry = LifecycleRegistry(this)
    override val lifecycle: Lifecycle get() = lifecycleRegistry

    private var wakeLock: PowerManager.WakeLock? = null
    private var isFinishing = false

    override fun onBind(intent: Intent?): IBinder? = null

    /**
     * The system requires the service to go to the foreground right after being started, before
     * the database has answered. Hence the plain notification first and the full one in [follow].
     */
    override fun onCreate() {
        super.onCreate()
        lifecycleRegistry.currentState = Lifecycle.State.STARTED
        goForeground(cardio = null, remainingMillis = 0L)
        lifecycleScope.launch {
            getRunningCardioUseCase().collectLatest { cardio ->
                if (cardio == null) {
                    if (!isFinishing) stopNow()
                } else {
                    follow(cardio)
                }
            }
        }
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int = START_STICKY

    private suspend fun follow(cardio: SessionCardio) {
        holdWakeLock(remainingMillisOf(cardio))
        if (cardio.prescription.type == CardioType.INTERVALS) {
            followIntervals(cardio)
        } else {
            goForeground(cardio, remainingMillisOf(cardio))
        }
        // The delay may drift against the clock of the countdown, so it is read again until zero.
        while (remainingMillisOf(cardio) > 0L) {
            delay(remainingMillisOf(cardio).coerceAtMost(MAX_WAIT_MILLIS))
        }
        finish()
    }

    /**
     * Announces each change of pace until the last phase (HU-56, CA-56.07), whose end is the end
     * of the countdown. The phase is always read from the clock: a service that comes back late
     * joins the current one, without sounding the changes it missed.
     */
    private suspend fun followIntervals(cardio: SessionCardio) {
        var announced: Int? = null
        while (remainingMillisOf(cardio) > 0L) {
            val elapsedMillis = elapsedMillisOf(cardio)
            val moment = IntervalsRule.momentAt((elapsedMillis / MILLIS_PER_SECOND).toInt())
            if (moment.index != announced) {
                val isChange = announced != null
                announced = moment.index
                goForeground(cardio, remainingMillisOf(cardio), moment.phase)
                if (isChange) alertPlayer.play(CardioAlert.PHASE_CHANGE)
            }
            delay(IntervalsRule.millisToNextPhase(elapsedMillisOf(cardio)).coerceIn(1L, MAX_WAIT_MILLIS))
        }
    }

    /**
     * In its own coroutine: recording the time removes the countdown, and that emission cancels
     * the one that was following it — the alert would be cut off with it.
     */
    private fun finish() {
        isFinishing = true
        lifecycleScope.launch {
            try {
                if (settleCardioUseCase() == CardioSettlement.FINISHED) alertPlayer.play(CardioAlert.FINISHED)
            } finally {
                stopNow()
            }
        }
    }

    private fun remainingMillisOf(cardio: SessionCardio): Long = cardio.countdownStart?.let {
        CardioCountdownRule.remainingMillis(it, clock.now(), cardio.prescription.plannedSeconds)
    } ?: 0L

    private fun elapsedMillisOf(cardio: SessionCardio): Long =
        cardio.prescription.plannedSeconds * MILLIS_PER_SECOND - remainingMillisOf(cardio)

    private fun goForeground(
        cardio: SessionCardio?,
        remainingMillis: Long,
        phase: IntervalPhase? = null,
    ) {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        try {
            ServiceCompat.startForeground(
                this,
                CardioCountdownNotification.ID,
                CardioCountdownNotification.build(
                    context = this,
                    cardio = cardio,
                    remainingMillis = remainingMillis,
                    phase = phase,
                ),
                type,
            )
        } catch (e: IllegalStateException) {
            // Restarted by the system in the background, it may not be allowed to come back. The
            // countdown is still right and is settled when the application opens (CA-55.14).
            Log.w(TAG, "The countdown cannot run in the foreground", e)
        }
    }

    private fun holdWakeLock(remainingMillis: Long) {
        releaseWakeLock()
        wakeLock = getSystemService<PowerManager>()
            ?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG)
            ?.apply { acquire(remainingMillis + WAKE_LOCK_MARGIN_MILLIS) }
    }

    private fun releaseWakeLock() {
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
    }

    private fun stopNow() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        releaseWakeLock()
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        super.onDestroy()
    }

    private companion object {
        const val TAG = "CardioCountdown"
        const val WAKE_LOCK_TAG = "tension:cardio-countdown"
        const val MAX_WAIT_MILLIS = 30_000L
        const val MILLIS_PER_SECOND = 1_000L

        /** Enough for the final alert to sound with the phone locked. */
        const val WAKE_LOCK_MARGIN_MILLIS = 15_000L
    }
}
