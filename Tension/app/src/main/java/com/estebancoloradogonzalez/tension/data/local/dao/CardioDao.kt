package com.estebancoloradogonzalez.tension.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.estebancoloradogonzalez.tension.data.local.entity.CardioCountdownEntity
import com.estebancoloradogonzalez.tension.data.local.entity.CardioWeekEntity
import com.estebancoloradogonzalez.tension.data.local.entity.CardioWeekRoutineEntity
import com.estebancoloradogonzalez.tension.data.local.entity.PlanCardioEntity
import com.estebancoloradogonzalez.tension.data.local.entity.SessionCardioEntity
import com.estebancoloradogonzalez.tension.domain.model.CardioPlanDay
import com.estebancoloradogonzalez.tension.domain.model.CardioTimes
import kotlinx.coroutines.flow.Flow

/** Cardio of a routine version with the time of each stage, and the name of its exercise. */
data class PlanCardioDto(
    val exerciseId: Long,
    val exerciseName: String,
    val cardioType: String,
    val adaptationSeconds: Int?,
    val fullPaceSeconds: Int?,
    val isOptional: Int,
    val allowsIntervals: Int,
    val customSeconds: Int?,
)

fun PlanCardioDto.toTimes() = CardioTimes(
    adaptationSeconds = adaptationSeconds,
    fullPaceSeconds = fullPaceSeconds,
    customSeconds = customSeconds,
)

/** An exercise of cardio that can still be assigned or added (HU-57). */
data class CardioExerciseDto(
    val exerciseId: Long,
    val exerciseName: String,
    /** Admitted equipment, separated by [AGGREGATE_SEPARATOR]. */
    val equipmentTypes: String?,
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
    val isSessionOnly: Int,
    val startedAtElapsedMs: Long?,
    val bootCount: Int?,
)

/** The bicycle, not optional, of the routine assigned to one day of the week (HU-58). */
data class CardioPlanDayDto(
    val isoDay: Int,
    val routineId: Long,
    val adaptationSeconds: Int?,
    val fullPaceSeconds: Int?,
    val customSeconds: Int?,
)

fun CardioPlanDayDto.toDomain() = CardioPlanDay(
    isoDay = isoDay,
    routineId = routineId,
    times = CardioTimes(
        adaptationSeconds = adaptationSeconds,
        fullPaceSeconds = fullPaceSeconds,
        customSeconds = customSeconds,
    ),
)

/** One routine of a fixed week. The three last columns are null when nothing was planned (HU-58). */
data class CardioWeekRoutineDto(
    val weekStart: String,
    val routineId: Long?,
    val dayCount: Int?,
    val plannedSeconds: Int?,
)

/** Bicycle recorded in a closed session (HU-58). */
data class CardioDoneDto(
    val date: String,
    val routineId: Long,
    val performedSeconds: Int,
    val isIntervals: Int,
)

/** The exercises of cardio, for the queries that offer the bicycle (HU-57). */
private const val SELECT_CARDIO_EXERCISES = """
        SELECT e.id AS exerciseId, e.name AS exerciseName,
               (SELECT GROUP_CONCAT(name, '|') FROM (
                   SELECT et.name AS name FROM exercise_equipment ee
                   INNER JOIN equipment_type et ON ee.equipment_type_id = et.id
                   WHERE ee.exercise_id = e.id
                   ORDER BY et.id
               )) AS equipmentTypes
        FROM exercise e
        WHERE e.movement_category = 'CARDIO'"""

@Dao
interface CardioDao {

    @Query(
        """
        SELECT pc.exercise_id AS exerciseId, e.name AS exerciseName, pc.cardio_type AS cardioType,
               pc.adaptation_seconds AS adaptationSeconds, pc.full_pace_seconds AS fullPaceSeconds,
               pc.is_optional AS isOptional, pc.allows_intervals AS allowsIntervals,
               pc.custom_seconds AS customSeconds
        FROM plan_cardio pc
        INNER JOIN exercise e ON pc.exercise_id = e.id
        WHERE pc.routine_version_id = :routineVersionId
        """,
    )
    fun observePlanCardio(routineVersionId: Long): Flow<PlanCardioDto?>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPlanCardio(planCardio: PlanCardioEntity)

    /** Null brings the automatic time back. Returns how many rows it changed. */
    @Query("UPDATE plan_cardio SET custom_seconds = :seconds WHERE routine_version_id = :routineVersionId")
    suspend fun updateCustomSeconds(routineVersionId: Long, seconds: Int?): Int

    @Query("DELETE FROM plan_cardio WHERE routine_version_id = :routineVersionId")
    suspend fun deletePlanCardio(routineVersionId: Long)

    /** The cardio a routine version can take: none once it has one (HU-57, CA-57.11). */
    @Query(
        """
        $SELECT_CARDIO_EXERCISES
          AND NOT EXISTS (SELECT 1 FROM plan_cardio WHERE routine_version_id = :routineVersionId)
        ORDER BY e.name ASC
        """,
    )
    fun observeAssignableCardio(routineVersionId: Long): Flow<List<CardioExerciseDto>>

    /** The cardio a session can take. It looks at the session, not at its routine (CA-57.11). */
    @Query(
        """
        $SELECT_CARDIO_EXERCISES
          AND NOT EXISTS (SELECT 1 FROM session_cardio WHERE session_id = :sessionId)
        ORDER BY e.name ASC
        """,
    )
    fun observeAddableCardio(sessionId: Long): Flow<List<CardioExerciseDto>>

    /**
     * Whether the current version of some routine offers intervals once unlocked. One with a custom
     * time does not, so there is nothing to announce (HU-57, CA-57.09).
     */
    @Query(
        """
        SELECT EXISTS(
            SELECT 1 FROM plan_cardio pc
            INNER JOIN routine_version rv ON pc.routine_version_id = rv.id
            INNER JOIN routine_current_version rcv
                ON rcv.routine_id = rv.routine_id AND rcv.current_version_number = rv.version_number
            WHERE pc.allows_intervals = 1 AND pc.custom_seconds IS NULL
        )
        """,
    )
    suspend fun doesPlanOfferIntervals(): Boolean

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSessionCardio(sessionCardio: SessionCardioEntity)

    @Query("SELECT EXISTS(SELECT 1 FROM session WHERE id = :sessionId AND status = 'IN_PROGRESS')")
    suspend fun isSessionInProgress(sessionId: Long): Boolean

    @Query("DELETE FROM session_cardio WHERE session_id = :sessionId")
    suspend fun deleteSessionCardio(sessionId: Long)

    /**
     * Completed bicycles up to a session: closed, of the plan (HU-57, CA-57.08), not optional and
     * with the planned time reached (HU-56, CA-56.03). It is counted and never stored, so it
     * cannot drift from the history.
     */
    @Query(
        """
        SELECT COUNT(*)
        FROM session_cardio sc
        INNER JOIN session s ON sc.session_id = s.id
        WHERE s.status <> 'IN_PROGRESS'
          AND s.id <= :lastSessionId
          AND sc.is_optional = 0
          AND sc.is_session_only = 0
          AND sc.performed_seconds >=
              CASE WHEN sc.is_intervals = 1 THEN :intervalsSeconds ELSE sc.planned_seconds END
        """,
    )
    fun observeCompletedCount(intervalsSeconds: Int, lastSessionId: Long = Long.MAX_VALUE): Flow<Int>

    /** The bicycles the current plan sets on each day of the week. The optional ones do not count (HU-58, RN-3). */
    @Query(
        """
        SELECT wd.id AS isoDay, wd.routine_id AS routineId, pc.adaptation_seconds AS adaptationSeconds,
               pc.full_pace_seconds AS fullPaceSeconds, pc.custom_seconds AS customSeconds
        FROM week_day wd
        INNER JOIN routine_current_version rcv ON rcv.routine_id = wd.routine_id
        INNER JOIN routine_version rv
            ON rv.routine_id = rcv.routine_id AND rv.version_number = rcv.current_version_number
        INNER JOIN plan_cardio pc ON pc.routine_version_id = rv.id
        WHERE pc.is_optional = 0
        ORDER BY wd.id ASC
        """,
    )
    suspend fun getPlanDays(): List<CardioPlanDayDto>

    @Query("SELECT MAX(week_start) FROM cardio_week")
    suspend fun getLastFixedWeek(): String?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertWeek(week: CardioWeekEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertWeekRoutines(routines: List<CardioWeekRoutineEntity>)

    @Query(
        """
        SELECT w.week_start AS weekStart, r.routine_id AS routineId, r.day_count AS dayCount,
               r.planned_seconds AS plannedSeconds
        FROM cardio_week w
        LEFT JOIN cardio_week_routine r ON r.week_start = w.week_start
        ORDER BY w.week_start ASC
        """,
    )
    fun observeWeekRoutines(): Flow<List<CardioWeekRoutineDto>>

    /** Every bicycle done in a closed session: also the optional, the added and the stopped one (CA-58.02). */
    @Query(
        """
        SELECT s.date AS date, rv.routine_id AS routineId, sc.performed_seconds AS performedSeconds,
               sc.is_intervals AS isIntervals
        FROM session_cardio sc
        INNER JOIN session s ON sc.session_id = s.id
        INNER JOIN routine_version rv ON s.routine_version_id = rv.id
        WHERE s.status <> 'IN_PROGRESS'
          AND sc.performed_seconds IS NOT NULL
        """,
    )
    fun observeDone(): Flow<List<CardioDoneDto>>

    @Query(
        """
        SELECT sc.session_id AS sessionId, sc.exercise_id AS exerciseId, e.name AS exerciseName,
               sc.cardio_type AS cardioType, sc.planned_seconds AS plannedSeconds,
               sc.is_optional AS isOptional, sc.performed_seconds AS performedSeconds,
               sc.allows_intervals AS allowsIntervals, sc.is_intervals AS isIntervals,
               sc.is_session_only AS isSessionOnly,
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
               sc.is_session_only AS isSessionOnly,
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
               sc.is_session_only AS isSessionOnly,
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
