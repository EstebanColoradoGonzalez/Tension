package com.estebancoloradogonzalez.tension.ui.cardio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.content.getSystemService
import com.estebancoloradogonzalez.tension.MainActivity
import com.estebancoloradogonzalez.tension.R
import com.estebancoloradogonzalez.tension.domain.model.SessionCardio
import com.estebancoloradogonzalez.tension.domain.rules.IntervalPhase
import com.estebancoloradogonzalez.tension.ui.components.cardioTypeLabelRes
import com.estebancoloradogonzalez.tension.ui.components.intervalPhaseLabelRes

/**
 * The notification that shows the time left (HU-55, CA-55.05).
 *
 * The system draws the countdown by itself from the instant it ends, so nothing has to wake up
 * every second to update it. The channel is silent: the alert belongs to [CardioAlertPlayer].
 */
internal object CardioCountdownNotification {

    const val ID = 55

    private const val CHANNEL_ID = "cardio_countdown"

    fun build(
        context: Context,
        cardio: SessionCardio?,
        remainingMillis: Long,
        phase: IntervalPhase? = null,
    ): Notification {
        createChannel(context)
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_cardio)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        if (cardio == null) return builder.setContentTitle(context.getString(R.string.app_name)).build()
        return builder
            .setContentTitle(cardio.prescription.exerciseName)
            .setContentText(contentText(context, cardio, phase))
            .setWhen(System.currentTimeMillis() + remainingMillis)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setContentIntent(openCountdownIntent(context, cardio.sessionId))
            .build()
    }

    /** By intervals it says the current pace; the total time left is the one the system draws (CA-56.07). */
    private fun contentText(
        context: Context,
        cardio: SessionCardio,
        phase: IntervalPhase?,
    ): String = if (phase == null) {
        context.getString(
            R.string.cardio_notification_text,
            context.getString(cardioTypeLabelRes(cardio.prescription.type)),
        )
    } else {
        context.getString(
            R.string.cardio_notification_phase,
            context.getString(intervalPhaseLabelRes(phase)),
        )
    }

    private fun openCountdownIntent(context: Context, sessionId: Long): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(MainActivity.EXTRA_CARDIO_SESSION_ID, sessionId)
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.cardio_notification_channel),
            NotificationManager.IMPORTANCE_LOW,
        )
        context.getSystemService<NotificationManager>()?.createNotificationChannel(channel)
    }
}
