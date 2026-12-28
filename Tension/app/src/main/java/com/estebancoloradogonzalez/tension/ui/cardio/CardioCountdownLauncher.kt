package com.estebancoloradogonzalez.tension.ui.cardio

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * Brings up the service that keeps the countdown alive (HU-55, CA-55.05).
 *
 * It is a class of its own so that the ViewModels can ask for it without touching `Context`.
 */
class CardioCountdownLauncher @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    /**
     * Idempotent: starting it twice leaves a single service. If the system refuses to start it
     * the countdown is still right —it is computed from the instant it started—, so the refusal
     * is logged and does not reach the executant.
     */
    fun launch() {
        try {
            ContextCompat.startForegroundService(
                context,
                Intent(context, CardioCountdownService::class.java),
            )
        } catch (e: IllegalStateException) {
            Log.w(TAG, "The countdown service could not start", e)
        }
    }

    private companion object {
        const val TAG = "CardioCountdown"
    }
}
