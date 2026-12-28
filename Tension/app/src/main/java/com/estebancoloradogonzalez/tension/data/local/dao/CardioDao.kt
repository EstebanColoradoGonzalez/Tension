package com.estebancoloradogonzalez.tension.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.estebancoloradogonzalez.tension.data.local.entity.CardioCountdownEntity
import kotlinx.coroutines.flow.Flow

/** Cardio prescribed by a routine version, with the name of its exercise. */
data class PlanCardioDto(
    val exerciseId: Long,
    val exerciseName: String,
    val cardioType: String,
    val plannedSeconds: Int,
    val isOptional: Int,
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
    val startedAtElapsedMs: Long?,
    val bootCount: Int?,
)

@Dao
interface CardioDao {

    @Query(
        """
        SELECT pc.exercise_id AS exerciseId, e.name AS exerciseName, pc.cardio_type AS cardioType,
               pc.planned_seconds AS plannedSeconds, pc.is_optional AS isOptional
        FROM plan_cardio pc
        INNER JOIN exercise e ON pc.exercise_id = e.id
        WHERE pc.routine_version_id = :routineVersionId
        """,
    )
    fun observePlanCardio(routineVersionId: Long): Flow<PlanCardioDto?>

    /** Copies the plan's cardio into the session that starts. Without one, it writes nothing. */
    @Query(
        """
        INSERT INTO session_cardio (session_id, exercise_id, cardio_type, planned_seconds, is_optional)
        SELECT :sessionId, exercise_id, cardio_type, planned_seconds, is_optional
        FROM plan_cardio WHERE routine_version_id = :routineVersionId
        """,
    )
    suspend fun copyPlanCardioToSession(sessionId: Long, routineVersionId: Long)

    @Query(
        """
        SELECT sc.session_id AS sessionId, sc.exercise_id AS exerciseId, e.name AS exerciseName,
               sc.cardio_type AS cardioType, sc.planned_seconds AS plannedSeconds,
               sc.is_optional AS isOptional, sc.performed_seconds AS performedSeconds,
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

    @Query("UPDATE session_cardio SET performed_seconds = :performedSeconds WHERE session_id = :sessionId")
    suspend fun updatePerformedSeconds(sessionId: Long, performedSeconds: Int)
}
