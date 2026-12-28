package com.estebancoloradogonzalez.tension.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * The cardio of one session (HU-55): what the plan prescribed when the session started and, once
 * done, the time actually performed.
 *
 * The prescription is **copied** from [PlanCardioEntity] when the session starts, so the record
 * keeps saying "10:00 of 15:00" whatever happens later to the plan. The session is the primary
 * key: a session has at most one bicycle. Deleting the session deletes its minutes (CA-55.11).
 */
@Entity(
    tableName = SessionCardioEntity.TABLE_NAME,
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = [SessionCardioEntity.COLUMN_SESSION_ID],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = [SessionCardioEntity.COLUMN_EXERCISE_ID],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index(value = [SessionCardioEntity.COLUMN_EXERCISE_ID])],
)
data class SessionCardioEntity(
    @PrimaryKey
    @ColumnInfo(name = COLUMN_SESSION_ID)
    val sessionId: Long,

    @ColumnInfo(name = COLUMN_EXERCISE_ID)
    val exerciseId: Long,

    @ColumnInfo(name = COLUMN_CARDIO_TYPE)
    val cardioType: String,

    @ColumnInfo(name = COLUMN_PLANNED_SECONDS)
    val plannedSeconds: Int,

    @ColumnInfo(name = COLUMN_IS_OPTIONAL, defaultValue = "0")
    val isOptional: Int = 0,

    /** Real time, from one minute up. `NULL` while the bicycle has not been done (CA-55.07). */
    @ColumnInfo(name = COLUMN_PERFORMED_SECONDS)
    val performedSeconds: Int? = null,

    /** Whether this session may be done by intervals, resolved when it started (HU-56, CA-56.12). */
    @ColumnInfo(name = COLUMN_ALLOWS_INTERVALS, defaultValue = "0")
    val allowsIntervals: Int = 0,

    /**
     * Whether the executant chose intervals. [cardioType] and [plannedSeconds] keep what the plan
     * prescribed, so dropping the countdown brings the choice back (CA-56.05).
     */
    @ColumnInfo(name = COLUMN_IS_INTERVALS, defaultValue = "0")
    val isIntervals: Int = 0,

    /** Added by the executant to this session only: it never counts to grow (HU-57, CA-57.08). */
    @ColumnInfo(name = COLUMN_IS_SESSION_ONLY, defaultValue = "0")
    val isSessionOnly: Int = 0,
) {
    companion object {
        const val TABLE_NAME = "session_cardio"
        const val COLUMN_SESSION_ID = "session_id"
        const val COLUMN_EXERCISE_ID = "exercise_id"
        const val COLUMN_CARDIO_TYPE = "cardio_type"
        const val COLUMN_PLANNED_SECONDS = "planned_seconds"
        const val COLUMN_IS_OPTIONAL = "is_optional"
        const val COLUMN_PERFORMED_SECONDS = "performed_seconds"
        const val COLUMN_ALLOWS_INTERVALS = "allows_intervals"
        const val COLUMN_IS_INTERVALS = "is_intervals"
        const val COLUMN_IS_SESSION_ONLY = "is_session_only"
    }
}
