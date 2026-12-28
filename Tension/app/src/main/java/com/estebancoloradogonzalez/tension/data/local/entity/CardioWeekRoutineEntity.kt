package com.estebancoloradogonzalez.tension.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey

/**
 * What one routine contributes to the planned bicycle of a week (HU-58, CA-58.03).
 *
 * It is kept per routine and not as a total because the intervals replace the time of **one**
 * routine. There is no foreign key to the routine on purpose: deleting it must not change what a
 * week already planned (CA-58.06), and its id is never reused.
 */
@Entity(
    tableName = CardioWeekRoutineEntity.TABLE_NAME,
    primaryKeys = [
        CardioWeekRoutineEntity.COLUMN_WEEK_START,
        CardioWeekRoutineEntity.COLUMN_ROUTINE_ID,
    ],
    foreignKeys = [
        ForeignKey(
            entity = CardioWeekEntity::class,
            parentColumns = [CardioWeekEntity.COLUMN_WEEK_START],
            childColumns = [CardioWeekRoutineEntity.COLUMN_WEEK_START],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class CardioWeekRoutineEntity(
    @ColumnInfo(name = COLUMN_WEEK_START)
    val weekStart: String,

    @ColumnInfo(name = COLUMN_ROUTINE_ID)
    val routineId: Long,

    /** Days of the week the routine was assigned to. */
    @ColumnInfo(name = COLUMN_DAY_COUNT)
    val dayCount: Int,

    /** Time of its bicycle on each of those days. */
    @ColumnInfo(name = COLUMN_PLANNED_SECONDS)
    val plannedSeconds: Int,
) {
    companion object {
        const val TABLE_NAME = "cardio_week_routine"
        const val COLUMN_WEEK_START = "week_start"
        const val COLUMN_ROUTINE_ID = "routine_id"
        const val COLUMN_DAY_COUNT = "day_count"
        const val COLUMN_PLANNED_SECONDS = "planned_seconds"
    }
}
