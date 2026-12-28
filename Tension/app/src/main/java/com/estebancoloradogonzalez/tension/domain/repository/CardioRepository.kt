package com.estebancoloradogonzalez.tension.domain.repository

import com.estebancoloradogonzalez.tension.domain.model.CardioDone
import com.estebancoloradogonzalez.tension.domain.model.CardioExercise
import com.estebancoloradogonzalez.tension.domain.model.CardioRecord
import com.estebancoloradogonzalez.tension.domain.model.CardioSettlement
import com.estebancoloradogonzalez.tension.domain.model.CardioStage
import com.estebancoloradogonzalez.tension.domain.model.CardioWeekPlan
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

    /**
     * Sets the time of the bicycle of a routine, from its next session (HU-57, CA-57.01). Nothing
     * here reaches a session already started: it keeps its own copy (CA-57.14).
     */
    suspend fun setCustomTime(routineVersionId: Long, seconds: Int)

    /** Back to the time of the stage (CA-57.04). Fails if the bicycle never had one (CA-57.05). */
    suspend fun resetToAutomaticTime(routineVersionId: Long)

    /** The bicycles the routine can take: none once it has one (CA-57.11). */
    fun observeAssignableCardio(routineVersionId: Long): Flow<List<CardioExercise>>

    /** Closes the routine with the bicycle, with the default time as a custom one (CA-57.05). */
    suspend fun assignToRoutine(routineVersionId: Long, exerciseId: Long)

    /** The routine stops including it. The records of past sessions stay (CA-57.07). */
    suspend fun removeFromRoutine(routineVersionId: Long)

    /** The bicycles the session can take, whatever its routine has (CA-57.11). */
    fun observeAddableCardio(sessionId: Long): Flow<List<CardioExercise>>

    /** Adds the bicycle to the session in progress only: the plan does not change (CA-57.06). */
    suspend fun addToSession(sessionId: Long, exerciseId: Long)

    /** Undoes [addToSession]. Fails with the countdown running or with time recorded (CA-57.06). */
    suspend fun removeFromSession(sessionId: Long)

    /** Completed bicycles, the ones that make the time grow (HU-56, CA-56.03, HU-57, CA-57.08). */
    fun observeCompletedCount(): Flow<Int>

    /**
     * The stage a closed session made the executant enter, or null (HU-56, CA-56.04). The intervals
     * are not announced while no routine of the plan offers them (HU-57, CA-57.09).
     */
    suspend fun getStageReached(sessionId: Long): CardioStage?

    /**
     * Fixes the planned bicycle of the current week if it is not fixed yet (HU-58, CA-58.06). Every
     * write that could alter it does the same first, so calling this late never changes the result.
     */
    suspend fun fixWeek()

    /** What was planned for each fixed week, without the adjustment of the intervals (CA-58.03). */
    fun observeWeekPlans(): Flow<List<CardioWeekPlan>>

    /** The bicycles done in closed sessions, whatever their origin (CA-58.02, CA-58.07). */
    fun observeDone(): Flow<List<CardioDone>>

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
