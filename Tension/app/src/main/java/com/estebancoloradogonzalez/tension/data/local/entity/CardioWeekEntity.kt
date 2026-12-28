package com.estebancoloradogonzalez.tension.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A week whose planned bicycle is already fixed (HU-58, CA-58.06).
 *
 * The row exists even when nothing was planned: a week without minutes (CA-58.10) is not the same as
 * a week still to be fixed. What it planned is in [CardioWeekRoutineEntity].
 */
@Entity(tableName = CardioWeekEntity.TABLE_NAME)
data class CardioWeekEntity(
    /** Its Monday, `YYYY-MM-DD`. */
    @PrimaryKey
    @ColumnInfo(name = COLUMN_WEEK_START)
    val weekStart: String,
) {
    companion object {
        const val TABLE_NAME = "cardio_week"
        const val COLUMN_WEEK_START = "week_start"
    }
}
