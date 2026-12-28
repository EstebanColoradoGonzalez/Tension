package com.estebancoloradogonzalez.tension.domain.model

/**
 * Intensity the plan asks for in the bicycle (HU-55). It is guidance on screen, never a datum the
 * executant reports: resistance, RPM and effort are not recorded (RN-3).
 */
enum class CardioType {
    ZONE_2,
    EASY,
    VERY_EASY,
    ;

    companion object {
        /** An unknown code yields null instead of inventing an intensity nobody prescribed. */
        fun fromCode(code: String?): CardioType? = entries.firstOrNull { it.name == code }
    }
}
