package com.estebancoloradogonzalez.tension.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * Progression classification of one **(session exercise, equipment) pair** (HU-40).
 *
 * `session_exercise.progression_classification` holds the *consolidated* reading of the
 * exercise — what the KPIs, the progression rate and the alerts consume. This table holds
 * the reading of each implement separately, which is what the post-session summary shows
 * as one line per pair.
 *
 * It is a dated, immutable fact and not a state, which is why it is persisted rather than
 * derived: deriving it at read time would give the summary and the KPIs two different
 * sources for the same classification.
 *
 * `CASCADE` on `session_exercise` because a discarded session already drags its
 * `exercise_set` rows the same way: this row is of the same order of datum as a set.
 */
@Entity(
    tableName = "session_exercise_progression",
    primaryKeys = ["session_exercise_id", "equipment_type_id"],
    foreignKeys = [
        ForeignKey(
            entity = SessionExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["session_exercise_id"],
            onDelete = ForeignKey.CASCADE,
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
data class SessionExerciseProgressionEntity(
    @ColumnInfo(name = "session_exercise_id")
    val sessionExerciseId: Long,

    @ColumnInfo(name = "equipment_type_id")
    val equipmentTypeId: Long,

    /** Null means *no history for this pair* — never a regression (CA-40.02). */
    @ColumnInfo(name = "progression_classification")
    val progressionClassification: String? = null,

    /**
     * Consecutive sessions of the pair that count for the raise **after** this close — 12 or
     * more reps in its first set, with the same weight (HU-60, CA-60.01): the «n de 2». Capped
     * at 2. A «Primera sesión» or a «Peso ajustado» may also leave it at 1 (CA-60.04, CA-60.06).
     * Null when the range rule did not read the pair — isometric and technical-failure
     * exercises —, so it also tells whether the close read the pair by the 8–12 range.
     */
    @ColumnInfo(name = "top_range_streak")
    val topRangeStreak: Int? = null,

    /**
     * Whether this close raised the pair's working weight over its previous session (HU-53).
     *
     * A raise — like a «Peso ajustado» — changes the tonnage for a reason that is not a drop
     * in effort, so the tonnage-drop alert leaves the pair out of that comparison (CA-53.11).
     * The classification alone does not say it: a raise reads as «Progresión» or as
     * «Consolidación 1 de 2».
     */
    @ColumnInfo(name = "weight_raised", defaultValue = "0")
    val weightRaised: Int = 0,
)
