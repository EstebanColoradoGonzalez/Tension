package com.estebancoloradogonzalez.tension.domain.model

/** The bicycle of a routine in the plan, resolved for the current stage (HU-56, CA-56.02). */
data class PlanCardio(
    val prescription: CardioPrescription,
    /** False while the routine waits for the full pace: the plan shows it, the session does not. */
    val isAvailable: Boolean,
) {
    /** What the next session of the routine takes, or null if it takes no bicycle yet. */
    val forNextSession: CardioPrescription? get() = prescription.takeIf { isAvailable }
}
