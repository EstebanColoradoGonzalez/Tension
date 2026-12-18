package com.estebancoloradogonzalez.tension.domain.model

import com.estebancoloradogonzalez.tension.domain.rules.SetLoadViolation
import com.estebancoloradogonzalez.tension.domain.rules.SetRangeNotice

/**
 * Outcome of saving a set — registering it or correcting the last one (HU-54).
 *
 * A set that breaks one of the weight restrictions of `WeightCorrectionRule` is not saved: it
 * is a validation, so it comes back as a result the form shows next to the weight field, not
 * as an exception (coding-standards §4.4).
 */
sealed interface SetSaveResult {

    /** The set was persisted. [notice] is its live notice, if any (CA-53.14, CA-54.04). */
    data class Saved(val notice: SetRangeNotice? = null) : SetSaveResult

    /** Nothing was persisted: the weight breaks [violation] (CA-54.03, CA-54.05, CA-54.11). */
    data class Rejected(val violation: SetLoadViolation) : SetSaveResult
}
