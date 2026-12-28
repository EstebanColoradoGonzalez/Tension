package com.estebancoloradogonzalez.tension.data.local.seed.model

import com.estebancoloradogonzalez.tension.domain.model.CardioType

/** Cardio that closes a routine of the default plan (HU-55, CA-55.02). */
data class SeedCardio(
    val routineVersionId: Long,
    val exerciseId: Long,
    val type: CardioType,
    val plannedSeconds: Int,
    val isOptional: Boolean = false,
)
