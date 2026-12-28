package com.estebancoloradogonzalez.tension.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.estebancoloradogonzalez.tension.data.local.entity.CardioCountdownEntity
import com.estebancoloradogonzalez.tension.data.local.entity.SessionCardioEntity
import kotlinx.coroutines.flow.Flow

/** Cardio of a routine version with the time of each stage, and the name of its exercise. */
data class PlanCardioDto(
    val exerciseId: Long,
    val exerciseName: String,
    val cardioType: String,
    val adaptationSeconds: Int?,
    val fullPaceSeconds: Int,
    val isOptional: Int,
    val allowsIntervals: Int,
)

/** Cardio of a session, with its countdown when it is running (both columns null otherwise). */
data class SessionCardioDto(
    val sessionId: Long,
    val exerciseId: Long,
    val exerciseName: String,
    val cardioType: String,
    val plannedSeconds: Int,
    val isOptional: Int,
    val performedSeconds: Int?,
    val allowsIntervals: Int,
    val isIntervals: Int,
    val startedAtElapsedMs: Long?,
    val bootCount: Int?,
)

@Dao
interface CardioDao {

    @Query(
        """
        SELECT pc.exercise_id AS exerciseId, e.name AS exerciseName, pc.cardio_type AS cardioType,
               pc.adaptation_seconds AS adaptationSeconds, pc.full_pace_seconds AS fullPaceSeconds,
               pc.is_optional AS isOptional, pc.allows_intervals AS allowsIntervals
        FROM plan_cardio pc
        INNER JOIN exercise e ON pc.exercise_id = e.id
        WHERE pc.routine_version_id = :routineVersionId
        """,
    )
    fun observePlanCardio(routineVersionId: Long): Flow<PlanCardioDto?>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSessionCardio(sessionCardio: SessionCardioEntity)

    /**
     * Completed bicycles up to a session: closed, not optional and with the planned time reached
     * (HU-56, CA-56.03). It is counted and never stored, so it cannot drift from the history.
     */
    @Query(
        """
        SELECT COUNT(*)
        FROM session_cardio sc
        INNER JOIN session s ON sc.session_id = s.id
        WHERE s.status <> 'IN_PROGRESS'
          AND s.id <= :lastSessionId
          AND sc.is_optional = 0
          AND sc.performed_seconds >=
              CASE WHEN sc.is_intervals = 1 THEN :intervalsSeconds ELSE sc.planned_seconds END
        """,
    )
    fun observeCompletedCount(intervalsSeconds: Int, lastSessionId: Long = Long.MAX_VALUE): Flow<Int>

    @Query(
        """
        SELECT sc.session_id AS sessionId, sc.exercise_id AS exerciseId, e.name AS exerciseName,
               sc.cardio_type AS cardioType, sc.planned_seconds AS plannedSeconds,
               sc.is_optional AS isOptional, sc.performed_seconds AS performedSeconds,
               sc.allows_intervals AS allowsIntervals, sc.is_intervals AS isIntervals,
               cc.started_at_elapsed_ms AS startedAtElapsedMs, cc.boot_count AS bootCount
        FROM session_cardio sc
        INNER JOIN exercise e ON sc.exercise_id = e.id
        LEFT JOIN cardio_countdown cc ON cc.session_id = sc.session_id
        WHERE sc.session_id = :sessionId
        """,
    )
    fun observeSessionCardio(sessionId: Long): Flow<SessionCardioDto?>

    /** The cardio whose countdown is running. At most one: only one session is in progress. */
    @Query(
        """
        SELECT sc.session_id AS sessionId, sc.exercise_id AS exerciseId, e.name AS exerciseName,
               sc.cardio_type AS cardioType, sc.planned_seconds AS plannedSeconds,
               sc.is_optional AS isOptional, sc.performed_seconds AS performedSeconds,
               sc.allows_intervals AS allowsIntervals, sc.is_intervals AS isIntervals,
               cc.started_at_elapsed_ms AS startedAtElapsedMs, cc.boot_count AS bootCount
        FROM cardio_countdown cc
        INNER JOIN session_cardio sc ON cc.session_id = sc.session_id
        INNER JOIN exercise e ON sc.exercise_id = e.id
        LIMIT 1
        """,
    )
    fun observeRunningCardio(): Flow<SessionCardioDto?>

    /** Cardio of the session in progress, whatever its state. */
    @Query(
        """
        SELECT sc.session_id AS sessionId, sc.exercise_id AS exerciseId, e.name AS exerciseName,
               sc.cardio_type AS cardioType, sc.planned_seconds AS plannedSeconds,
               sc.is_optional AS isOptional, sc.performed_seconds AS performedSeconds,
               sc.allows_intervals AS allowsIntervals, sc.is_intervals AS isIntervals,
               cc.started_at_elapsed_ms AS startedAtElapsedMs, cc.boot_count AS bootCount
        FROM session s
        INNER JOIN session_cardio sc ON sc.session_id = s.id
        INNER JOIN exercise e ON sc.exercise_id = e.id
        LEFT JOIN cardio_countdown cc ON cc.session_id = sc.session_id
        WHERE s.status = 'IN_PROGRESS'
        LIMIT 1
        """,
    )
    suspend fun getCardioOfActiveSession(): SessionCardioDto?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCountdown(countdown: CardioCountdownEntity)

    @Query("DELETE FROM cardio_countdown WHERE session_id = :sessionId")
    suspend fun deleteCountdown(sessionId: Long)

    @Query("UPDATE session_cardio SET is_intervals = :isIntervals WHERE session_id = :sessionId")
    suspend fun updateIsIntervals(sessionId: Long, isIntervals: Int)

    @Query("UPDATE session_cardio SET performed_seconds = :performedSeconds WHERE session_id = :sessionId")
    suspend fun updatePerformedSeconds(sessionId: Long, performedSeconds: Int)
}
