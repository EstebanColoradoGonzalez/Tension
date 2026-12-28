package com.estebancoloradogonzalez.tension.data.local.seed.model

import com.estebancoloradogonzalez.tension.domain.model.CardioType

/** Cardio that closes a routine of the default plan (HU-55, CA-55.02). */
data class SeedCardio(
    val routineVersionId: Long,
    val exerciseId: Long,
    val type: CardioType,
    /** Null when the routine has no bicycle during the adaptation (HU-56, CA-56.02). */
    val adaptationSeconds: Int?,
    val fullPaceSeconds: Int,
    val isOptional: Boolean = false,
    val allowsIntervals: Boolean = false,
)
