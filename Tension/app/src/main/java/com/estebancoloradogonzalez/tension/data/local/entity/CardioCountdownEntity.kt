package com.estebancoloradogonzalez.tension.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

/**
 * The countdown in progress of a session's cardio (HU-55). The row exists only while it runs.
 *
 * It stores the **instant it started** and not the time left: the remaining time is always
 * computed, so it stays right even if the phone kills the application (CA-55.14). The instant is
 * the monotonic clock of the device, which only means something within one boot; [bootCount] is
 * what tells that the phone was restarted and the countdown lost.
 *
 * For the same reason it is not part of the backup: it is worthless on another boot.
 */
@Entity(
    tableName = CardioCountdownEntity.TABLE_NAME,
    foreignKeys = [
        ForeignKey(
            entity = SessionCardioEntity::class,
            parentColumns = [SessionCardioEntity.COLUMN_SESSION_ID],
            childColumns = [CardioCountdownEntity.COLUMN_SESSION_ID],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class CardioCountdownEntity(
    @PrimaryKey
    @ColumnInfo(name = COLUMN_SESSION_ID)
    val sessionId: Long,

    @ColumnInfo(name = COLUMN_STARTED_AT_ELAPSED_MS)
    val startedAtElapsedMs: Long,

    @ColumnInfo(name = COLUMN_BOOT_COUNT)
    val bootCount: Int,
) {
    companion object {
        const val TABLE_NAME = "cardio_countdown"
        const val COLUMN_SESSION_ID = "session_id"
        const val COLUMN_STARTED_AT_ELAPSED_MS = "started_at_elapsed_ms"
        const val COLUMN_BOOT_COUNT = "boot_count"
    }
}
