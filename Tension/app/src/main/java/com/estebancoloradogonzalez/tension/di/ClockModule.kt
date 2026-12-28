package com.estebancoloradogonzalez.tension.di

import com.estebancoloradogonzalez.tension.data.local.clock.DeviceMonotonicClock
import com.estebancoloradogonzalez.tension.domain.util.MonotonicClock
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class ClockModule {

    @Binds
    abstract fun bindMonotonicClock(impl: DeviceMonotonicClock): MonotonicClock
}
