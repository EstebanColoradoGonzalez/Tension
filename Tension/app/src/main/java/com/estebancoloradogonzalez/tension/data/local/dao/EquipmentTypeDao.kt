package com.estebancoloradogonzalez.tension.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.estebancoloradogonzalez.tension.data.local.entity.EquipmentTypeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EquipmentTypeDao {

    /**
     * Ordenado por `id`, no por nombre.
     *
     * El identificador encoda el orden declarado del catálogo (ver `EquipmentCatalog`), que
     * es el que presenta la lista de casillas del formulario de ejercicio. Equipment created by
     * the trainee (HU-52) gets the next autoincrement id, so it lists after the catalog, in
     * creation order: the id is still the position.
     */
    @Query("SELECT * FROM equipment_type ORDER BY id ASC")
    fun getAll(): Flow<List<EquipmentTypeEntity>>

    /** Solo los tipos con al menos un ejercicio: filtrar por algo sin resultados es ruido. */
    @Query(
        """
        SELECT DISTINCT et.* FROM equipment_type et
        INNER JOIN exercise_equipment ee ON et.id = ee.equipment_type_id
        ORDER BY et.id ASC
        """,
    )
    fun getWithExercises(): Flow<List<EquipmentTypeEntity>>

    @Query("SELECT * FROM equipment_type WHERE id IN (:ids) ORDER BY id ASC")
    fun getByIds(ids: List<Long>): Flow<List<EquipmentTypeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(types: List<EquipmentTypeEntity>)

    /**
     * Inserts an equipment created by the trainee (HU-52) and returns its id. No `REPLACE`: a
     * new row must never overwrite an existing one.
     */
    @Insert
    suspend fun insert(type: EquipmentTypeEntity): Long
}
