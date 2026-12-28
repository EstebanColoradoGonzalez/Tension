package com.estebancoloradogonzalez.tension.domain.repository

import com.estebancoloradogonzalez.tension.domain.model.CardioRecord
import com.estebancoloradogonzalez.tension.domain.model.CardioSettlement
import com.estebancoloradogonzalez.tension.domain.model.CardioStage
import com.estebancoloradogonzalez.tension.domain.model.PlanCardio
import com.estebancoloradogonzalez.tension.domain.model.SessionCardio
import kotlinx.coroutines.flow.Flow

/**
 * The bicycle that closes a session (HU-55).
 *
 * It lives apart from `SessionRepository` because the cardio never touches the weights: none of
 * the figures of a session — status, adherence, tonnage, progression, alerts, tree — reads this
 * contract (CA-55.08, CA-55.09).
 */
interface CardioRepository {

    /** The cardio of the routine version for the current stage, or null if it has none. */
    fun observePlanCardio(routineVersionId: Long): Flow<PlanCardio?>

    /** Completed bicycles, the ones that make the time grow (HU-56, CA-56.03). */
    fun observeCompletedCount(): Flow<Int>

    /** The stage a closed session made the executant enter, or null (HU-56, CA-56.04). */
    suspend fun getStageReached(sessionId: Long): CardioStage?

    fun observeSessionCardio(sessionId: Long): Flow<SessionCardio?>

    /** The cardio whose countdown is running, if any. */
    fun observeRunningCardio(): Flow<SessionCardio?>

    /** The cardio of the session in progress, whatever its state. */
    suspend fun getCardioOfActiveSession(): SessionCardio?

    /** The cardio done in a session, or null if it was not done (CA-55.07). */
    suspend fun getRecord(sessionId: Long): CardioRecord?

    /**
     * Starts the countdown, by intervals if [withIntervals] and the session offers them (HU-56,
     * CA-56.05). Does nothing if it is already running or the cardio is done.
     */
    suspend fun startCountdown(sessionId: Long, withIntervals: Boolean = false)

    /**
     * Stops the countdown and records [elapsedSeconds], the time it had when the executant
     * pressed stop and not when they answered (CA-55.06). If the time ran out meanwhile, it
     * records the full time. Does nothing when no countdown is running.
     */
    suspend fun saveElapsed(sessionId: Long, elapsedSeconds: Int)

    /** Stops the countdown without recording anything. The bicycle can start again (CA-55.13). */
    suspend fun discardCountdown(sessionId: Long)

    /** Brings the countdown up to date with the clock: records it if due, drops it if lost. */
    suspend fun settle(): CardioSettlement

    /**
     * Whether the executant still has to be told that the remaining time will not be visible
     * outside the application (CA-55.15). It answers yes only once.
     */
    suspend fun consumeNotificationsOffNotice(): Boolean
}
