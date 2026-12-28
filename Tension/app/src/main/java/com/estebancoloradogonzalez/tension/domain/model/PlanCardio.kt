package com.estebancoloradogonzalez.tension.domain.model

/** The bicycle of a routine in the plan, resolved for the current stage (HU-56, CA-56.02). */
data class PlanCardio(
    val prescription: CardioPrescription,
    /** False while the routine waits for the full pace: the plan shows it, the session does not. */
    val isAvailable: Boolean,
    /** Whether the executant set its time (HU-57, CA-57.01). */
    val isCustomTime: Boolean = false,
    /** False for a bicycle assigned by the executant: it never had an automatic time (CA-57.05). */
    val canReturnToAutomatic: Boolean = false,
) {
    /** What the next session of the routine takes, or null if it takes no bicycle yet. */
    val forNextSession: CardioPrescription? get() = prescription.takeIf { isAvailable }
}
