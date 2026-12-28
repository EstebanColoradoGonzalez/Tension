package com.estebancoloradogonzalez.tension.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.estebancoloradogonzalez.tension.data.local.entity.ProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(profile: ProfileEntity)

    @Query("SELECT * FROM profile WHERE id = 1")
    fun getProfile(): Flow<ProfileEntity?>

    @Update
    suspend fun update(profile: ProfileEntity)

    @Query("UPDATE profile SET plateau_base_threshold = :value WHERE id = 1")
    suspend fun updatePlateauBaseThreshold(value: Int)

    @Query("SELECT countdown_notice_shown FROM profile WHERE id = 1")
    suspend fun getCountdownNoticeShown(): Int?

    @Query("UPDATE profile SET countdown_notice_shown = 1 WHERE id = 1")
    suspend fun markCountdownNoticeShown()
}
