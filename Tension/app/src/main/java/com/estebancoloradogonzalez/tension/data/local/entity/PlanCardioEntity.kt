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

    @ColumnInfo(name = COLUMN_PLANNED_SECONDS)
    val plannedSeconds: Int,

    @ColumnInfo(name = COLUMN_IS_OPTIONAL, defaultValue = "0")
    val isOptional: Int = 0,
) {
    companion object {
        const val TABLE_NAME = "plan_cardio"
        const val COLUMN_ROUTINE_VERSION_ID = "routine_version_id"
        const val COLUMN_EXERCISE_ID = "exercise_id"
        const val COLUMN_CARDIO_TYPE = "cardio_type"
        const val COLUMN_PLANNED_SECONDS = "planned_seconds"
        const val COLUMN_IS_OPTIONAL = "is_optional"
    }
}
