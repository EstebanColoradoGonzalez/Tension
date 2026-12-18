package com.estebancoloradogonzalez.tension.domain.util

/**
 * Load shown for an exercise in the preview and the active session list. It is never a
 * percentage of a previous weight (CA-51.04).
 */
object LoadDisplayMapper {
    fun mapLoadDisplay(
        isIsometric: Boolean,
        isBodyweight: Boolean,
        prescribedLoadKg: Double?,
    ): String {
        return when {
            isIsometric -> "Isométrico (30\u201345s)"
            isBodyweight -> "Peso corporal"
            prescribedLoadKg != null -> "%.1f Kg".format(prescribedLoadKg)
            else -> "Sin historial \u2014 establecer carga"
        }
    }
}
