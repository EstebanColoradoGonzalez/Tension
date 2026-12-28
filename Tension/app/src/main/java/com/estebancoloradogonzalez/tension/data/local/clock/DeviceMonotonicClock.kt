package com.estebancoloradogonzalez.tension.data.local.clock

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import com.estebancoloradogonzalez.tension.domain.model.ClockReading
import com.estebancoloradogonzalez.tension.domain.util.MonotonicClock
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** `elapsedRealtime` counts the time the phone is asleep; `BOOT_COUNT` tells one boot from another. */
class DeviceMonotonicClock @Inject constructor(
    @ApplicationContext private val context: Context,
) : MonotonicClock {

    override fun now(): ClockReading = ClockReading(
        elapsedMs = SystemClock.elapsedRealtime(),
        bootCount = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0),
    )
}
