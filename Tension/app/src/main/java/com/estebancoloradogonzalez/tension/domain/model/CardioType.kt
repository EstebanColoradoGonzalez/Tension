package com.estebancoloradogonzalez.tension.domain.model

/**
 * Intensity the plan asks for in the bicycle (HU-55). It is guidance on screen, never a datum the
 * executant reports: resistance, RPM and effort are not recorded (RN-3).
 */
enum class CardioType {
    ZONE_2,
    EASY,
    VERY_EASY,

    /** Chosen by the executant instead of the prescribed type; the plan never holds it (HU-56). */
    INTERVALS,
    ;

    companion object {
        /** An unknown code yields null instead of inventing an intensity nobody prescribed. */
        fun fromCode(code: String?): CardioType? = entries.firstOrNull { it.name == code }
    }
}
