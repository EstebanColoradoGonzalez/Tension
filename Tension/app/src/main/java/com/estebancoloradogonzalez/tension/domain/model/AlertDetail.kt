package com.estebancoloradogonzalez.tension.domain.model

/**
 * Full content of an alert. [suggestedActions] is never empty: an alert that only
 * describes a problem leaves the executant to work out the next step, which is the work
 * the system exists to do. Most alerts propose one action; the plateau alert proposes up to
 * three, in order (HU-53, CA-53.08).
 */
data class AlertDetail(
    val alertId: Long,
    val type: String,
    val level: String,
    val entityName: String,
    val message: String,
    val createdAt: String,
    val triggerData: AlertTriggerData,
    val causalAnalysis: String,
    val suggestedActions: List<SuggestedAction>,
    val exerciseId: Long?,
) {
    init {
        require(suggestedActions.isNotEmpty()) { "An alert must propose at least one action" }
    }
}
