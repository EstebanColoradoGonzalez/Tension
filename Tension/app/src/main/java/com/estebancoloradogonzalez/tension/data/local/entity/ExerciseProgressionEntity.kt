package com.estebancoloradogonzalez.tension.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * Progression state of one **(exercise, equipment) pair** (HU-40).
 *
 * The weight handled in a movement is not comparable across implements: the tension of a
 * cable, the stabilisation a dumbbell demands and the guided path of a machine produce
 * different effective loads for the same effort. Comparing them against each other reads a
 * change of implement as a regression, so the unit of comparison is the pair, not the
 * exercise.
 *
 * [status], [prescribedLoadKg] and [sessionsWithoutProgression] are therefore per pair. The
 * *progression difficulty* that scales the plateau threshold stays on the exercise — it is a
 * property of the movement — and is compared against each pair's own counter.
 *
 * The consolidated reading of the exercise (progresses if **any** pair progressed; plateaus
 * only if **all** pairs stalled) is derived by `ProgressionConsolidationRule` and is never
 * persisted: a stored consolidation is a second source for a fact this table already holds.
 */
@Entity(
    tableName = "exercise_progression",
    primaryKeys = ["exercise_id", "equipment_type_id"],
    foreignKeys = [
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exercise_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = EquipmentTypeEntity::class,
            parentColumns = ["id"],
            childColumns = ["equipment_type_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["equipment_type_id"]),
    ],
)
data class ExerciseProgressionEntity(
    @ColumnInfo(name = "exercise_id")
    val exerciseId: Long,

    /**
     * Implement this progression state belongs to. Mandatory and **without default**: the
     * schema changes on a fresh install (ADR-019), so there is no prior row to backfill,
     * and a default would let a progression state exist without the implement that
     * identifies it.
     */
    @ColumnInfo(name = "equipment_type_id")
    val equipmentTypeId: Long,

    @ColumnInfo(name = "status", defaultValue = "NO_HISTORY")
    val status: String = "NO_HISTORY",

    @ColumnInfo(name = "prescribed_load_kg")
    val prescribedLoadKg: Double? = null,

    @ColumnInfo(name = "sessions_without_progression", defaultValue = "0")
    val sessionsWithoutProgression: Int = 0,

    /**
     * Consecutive consolidation sessions of the pair **with the same working weight**: 12 or
     * more reps in **every** planned set, registered with that weight (HU-53, CA-53.03,
     * CA-53.09). At 4 the raise is indicated; the count is capped at 4.
     *
     * It is persisted and not read from the history because continuity has exceptions the
     * history does not tell by itself: a session without sets of the pair does not break it
     * (CA-46.17, CA-53.09). It travels in the backup (CA-46.19).
     */
    @ColumnInfo(name = "top_range_streak", defaultValue = "0")
    val topRangeStreak: Int = 0,

    /**
     * Working weight that holds [topRangeStreak]: the one of the **last** registered set of the
     * pair in the last session that added to it (HU-53, RN-2). Null while there is no streak.
     */
    @ColumnInfo(name = "top_range_weight_kg")
    val topRangeWeightKg: Double? = null,

    /**
     * Last reading of the pair against the range: `BELOW` when the strict majority of the sets
     * stayed under 8, `WITHIN` otherwise (`RangeReading`). It is what the next session needs to
     * show «bajar peso» next to the proposed weight (CA-46.02, intermediate state of HU-53
     * until HU-54). Null if the pair was never read by the range.
     */
    @ColumnInfo(name = "last_range_reading")
    val lastRangeReading: String? = null,
)
