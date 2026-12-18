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
 * [status], [sessionsWithoutProgression] and the raise indication are therefore per pair. The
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
     * Whether the indication to raise the weight is pending for the pair (HU-54, CA-54.01). It
     * is set by the close that reaches 4 de 4 — only on a pair that can earn a raise
     * (`ExternalLoadRule.canEarnRaise`) — and stays set **until it is fulfilled**, even if a later
     * session does not consolidate: a streak goes back to 0, the indication does not. It is
     * cleared by the close of a session in which it was fulfilled: the first set of the pair
     * above [masteredWeightKg] or, on a pair without external load, a set with «Peso Añadido».
     */
    @ColumnInfo(name = "raise_pending", defaultValue = "0")
    val raisePending: Int = 0,

    /**
     * Weight the pair mastered when the raise became pending: the working weight of its fourth
     * consolidation. Zero on a pair without external load. While [raisePending] is set, the
     * first set of the pair in a session is only saved above it (CA-54.03). Null while nothing
     * was ever mastered.
     */
    @ColumnInfo(name = "mastered_weight_kg")
    val masteredWeightKg: Double? = null,
)
