package com.estebancoloradogonzalez.tension.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * The cardio that closes a routine version of the plan (HU-55, CA-55.02).
 *
 * It is **not** a `plan_assignment` on purpose: every statistic of the weights — tonnage,
 * volume, RIR, progression, 1RM, alerts, the state of the session — reads that table and
 * `session_exercise`. Placing the bicycle there would force every one of those queries to
 * exclude it, and forgetting one would count it silently. A table of its own isolates it by
 * construction (CA-55.09).
 *
 * The routine version is the primary key: a routine has at most one bicycle.
 *
 * It holds the time of **each stage** (HU-56, CA-56.01). Which one applies depends on the completed
 * bicycles, which are counted and never stored.
 *
 * The time the executant sets lives apart, in [customSeconds] (HU-57): it prevails over the stages
 * without erasing them, so going back to the automatic time is just clearing it.
 */
@Entity(
    tableName = PlanCardioEntity.TABLE_NAME,
    foreignKeys = [
        ForeignKey(
            entity = RoutineVersionEntity::class,
            parentColumns = ["id"],
            childColumns = [PlanCardioEntity.COLUMN_ROUTINE_VERSION_ID],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = [PlanCardioEntity.COLUMN_EXERCISE_ID],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index(value = [PlanCardioEntity.COLUMN_EXERCISE_ID])],
)
data class PlanCardioEntity(
    @PrimaryKey
    @ColumnInfo(name = COLUMN_ROUTINE_VERSION_ID)
    val routineVersionId: Long,

    @ColumnInfo(name = COLUMN_EXERCISE_ID)
    val exerciseId: Long,

    /** `ZONE_2`, `EASY` or `VERY_EASY` (`CardioType`). */
    @ColumnInfo(name = COLUMN_CARDIO_TYPE)
    val cardioType: String,

    /** Time during the adaptation. `NULL` when the routine has no bicycle until full pace (CA-56.02). */
    @ColumnInfo(name = COLUMN_ADAPTATION_SECONDS)
    val adaptationSeconds: Int?,

    /** `NULL` when the executant assigned the bicycle: there is no automatic time (CA-57.05). */
    @ColumnInfo(name = COLUMN_FULL_PACE_SECONDS)
    val fullPaceSeconds: Int?,

    @ColumnInfo(name = COLUMN_IS_OPTIONAL, defaultValue = "0")
    val isOptional: Int = 0,

    /** Whether the routine offers intervals once they are unlocked (CA-56.05). */
    @ColumnInfo(name = COLUMN_ALLOWS_INTERVALS, defaultValue = "0")
    val allowsIntervals: Int = 0,

    /** Time set by the executant. `NULL` while the time is automatic (HU-57, CA-57.01). */
    @ColumnInfo(name = COLUMN_CUSTOM_SECONDS)
    val customSeconds: Int? = null,
) {
    companion object {
        const val TABLE_NAME = "plan_cardio"
        const val COLUMN_ROUTINE_VERSION_ID = "routine_version_id"
        const val COLUMN_EXERCISE_ID = "exercise_id"
        const val COLUMN_CARDIO_TYPE = "cardio_type"
        const val COLUMN_ADAPTATION_SECONDS = "adaptation_seconds"
        const val COLUMN_FULL_PACE_SECONDS = "full_pace_seconds"
        const val COLUMN_IS_OPTIONAL = "is_optional"
        const val COLUMN_ALLOWS_INTERVALS = "allows_intervals"
        const val COLUMN_CUSTOM_SECONDS = "custom_seconds"
    }
}
