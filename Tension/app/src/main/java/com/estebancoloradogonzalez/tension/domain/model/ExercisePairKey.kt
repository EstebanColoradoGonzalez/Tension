package com.estebancoloradogonzalez.tension.domain.model

/** Identity of an (exercise, implement) pair, the unit of comparison since HU-40. */
data class ExercisePairKey(
    val exerciseId: Long,
    val equipmentTypeId: Long,
)
