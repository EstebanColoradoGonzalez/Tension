package com.estebancoloradogonzalez.tension.domain.util

/**
 * Load shown for an exercise in the preview and the active session list. It is the last
 * weight registered with the pair the set form would preselect — the same one the form
 * prefills (HU-54, CA-54.07) —, never a proposed raise (CA-54.02) nor a percentage of a
 * previous weight (CA-51.04).
 */
object LoadDisplayMapper {
    fun mapLoadDisplay(
        isIsometric: Boolean,
        isBodyweight: Boolean,
        lastWeightKg: Double?,
    ): String {
        return when {
            isIsometric -> "Isométrico (30\u201345s)"
            isBodyweight -> "Peso corporal"
            lastWeightKg != null -> "%.1f Kg".format(lastWeightKg)
            else -> "Sin historial \u2014 establecer carga"
        }
    }
}
