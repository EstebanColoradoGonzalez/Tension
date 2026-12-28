package com.estebancoloradogonzalez.tension.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.estebancoloradogonzalez.tension.domain.rules.PlateauThresholdRule

@Entity(tableName = "profile")
data class ProfileEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: Int = 1,

    @ColumnInfo(name = "height_m")
    val heightM: Double,

    @ColumnInfo(name = "weekly_frequency")
    val weeklyFrequency: Int = 6,

    @ColumnInfo(name = "plateau_base_threshold", defaultValue = "10")
    val plateauBaseThreshold: Int = PlateauThresholdRule.DEFAULT_BASE_THRESHOLD,

    @ColumnInfo(name = "created_at")
    val createdAt: String,

    /**
     * Whether the executant was already told that, with the notifications off, the remaining
     * time of the countdown is not visible outside the application (HU-55, CA-55.15).
     */
    @ColumnInfo(name = COLUMN_COUNTDOWN_NOTICE_SHOWN, defaultValue = "0")
    val countdownNoticeShown: Int = 0,
) {
    companion object {
        const val COLUMN_COUNTDOWN_NOTICE_SHOWN = "countdown_notice_shown"
    }
}
