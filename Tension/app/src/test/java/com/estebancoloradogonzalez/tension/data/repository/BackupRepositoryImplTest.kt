package com.estebancoloradogonzalez.tension.data.repository

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import com.estebancoloradogonzalez.tension.data.local.database.TensionDatabase
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.slot
import io.mockk.unmockkConstructor
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class BackupRepositoryImplTest {

    private companion object {
        /** Mirror of the private value of the implementation: the format right before. */
        const val PREVIOUS_SCHEMA_VERSION = 22
    }

    private lateinit var database: TensionDatabase
    private lateinit var context: Context
    private lateinit var db: SupportSQLiteDatabase
    private lateinit var openHelper: SupportSQLiteOpenHelper
    private lateinit var repository: BackupRepositoryImpl

    private val sessionExerciseV16Columns = listOf(
        "id",
        "session_id",
        "exercise_id",
        "progression_classification",
        "is_finalized",
        "pending_selection",
        "slot",
    )

    @After
    fun tearDown() {
        unmockkConstructor(ContentValues::class)
    }

    @Before
    fun setup() {
        database = mockk(relaxed = true)
        context = mockk(relaxed = true)
        db = mockk(relaxed = true)
        openHelper = mockk(relaxed = true)

        every { database.openHelper } returns openHelper
        every { openHelper.readableDatabase } returns db
        every { openHelper.writableDatabase } returns db

        every { context.getString(any()) } returns "Error message"
        every { context.getString(any(), any()) } returns "Error message"
        every { context.getString(any(), any(), any()) } returns "Error message"

        repository = BackupRepositoryImpl(database, context)
    }

    private fun createEmptyCursor(): Cursor {
        val cursor = mockk<Cursor>()
        every { cursor.moveToNext() } returns false
        every { cursor.close() } returns Unit
        every { cursor.columnCount } returns 1
        every { cursor.getColumnName(0) } returns "id"
        return cursor
    }

    private fun createProfileCursor(): Cursor {
        val cursor = mockk<Cursor>()
        var callCount = 0
        every { cursor.moveToNext() } answers {
            callCount++
            callCount <= 1
        }
        every { cursor.close() } returns Unit
        every { cursor.columnCount } returns 3
        every { cursor.getColumnName(0) } returns "id"
        every { cursor.getColumnName(1) } returns "height_m"
        every { cursor.getColumnName(2) } returns "weekly_frequency"
        every { cursor.getType(0) } returns Cursor.FIELD_TYPE_INTEGER
        every { cursor.getType(1) } returns Cursor.FIELD_TYPE_FLOAT
        every { cursor.getType(2) } returns Cursor.FIELD_TYPE_INTEGER
        every { cursor.getLong(0) } returns 1L
        every { cursor.getDouble(1) } returns 1.75
        every { cursor.getLong(2) } returns 6L
        return cursor
    }

    @Test
    fun `exportToJson produces valid JSON with metadata and all tables`() = runTest {
        // Return profile data for profile table, empty for everything else
        every { db.query("SELECT * FROM profile") } returns createProfileCursor()
        BackupRepositoryImpl.TABLE_ORDER_INSERT
            .filter { it != "profile" }
            .forEach { table ->
                every { db.query("SELECT * FROM $table") } returns createEmptyCursor()
            }

        val json = repository.exportToJson()
        val parsed = JSONObject(json)

        assertTrue(parsed.has("metadata"))
        assertTrue(parsed.has("data"))

        val metadata = parsed.getJSONObject("metadata")
        assertEquals(BackupRepositoryImpl.SCHEMA_VERSION, metadata.getInt("schemaVersion"))
        assertEquals("1.0", metadata.getString("appVersion"))
        assertTrue(metadata.has("exportDate"))
        assertTrue(metadata.has("recordCount"))

        val data = parsed.getJSONObject("data")
        for (table in BackupRepositoryImpl.TABLE_ORDER_INSERT) {
            assertTrue("Missing table: $table", data.has(table))
        }
    }

    @Test
    fun `exportToJson includes correct recordCount in metadata`() = runTest {
        // Profile with 1 row, everything else empty
        every { db.query("SELECT * FROM profile") } returns createProfileCursor()
        BackupRepositoryImpl.TABLE_ORDER_INSERT
            .filter { it != "profile" }
            .forEach { table ->
                every { db.query("SELECT * FROM $table") } returns createEmptyCursor()
            }

        val json = repository.exportToJson()
        val parsed = JSONObject(json)
        val metadata = parsed.getJSONObject("metadata")
        assertEquals(1, metadata.getInt("recordCount"))
    }

    @Test
    fun `validateBackup returns valid for correct JSON`() {
        val json = buildValidBackupJson(sessionCount = 5)
        val result = repository.validateBackup(json)

        assertTrue(result.isValid)
        assertNotNull(result.metadata)
        assertEquals(BackupRepositoryImpl.SCHEMA_VERSION, result.metadata?.schemaVersion)
        assertEquals(5, result.sessionCount)
        assertNull(result.errorMessage)
    }

    @Test
    fun `validateBackup returns invalid for malformed JSON`() {
        val result = repository.validateBackup("not a json string")

        assertFalse(result.isValid)
        assertNull(result.metadata)
        assertNotNull(result.errorMessage)
    }

    @Test
    fun `validateBackup returns invalid for wrong schemaVersion`() {
        val json = buildBackupJsonWithSchemaVersion(99)
        val result = repository.validateBackup(json)

        assertFalse(result.isValid)
        assertNull(result.metadata)
        assertNotNull(result.errorMessage)
    }

    @Test
    fun `validateBackup returns invalid for missing data section`() {
        val json = JSONObject().apply {
            put("metadata", JSONObject().apply {
                put("appVersion", "1.0")
                put("schemaVersion", BackupRepositoryImpl.SCHEMA_VERSION)
                put("exportDate", "2026-02-20T14:00:00")
                put("recordCount", 0)
            })
        }.toString()

        val result = repository.validateBackup(json)

        assertFalse(result.isValid)
        assertNotNull(result.errorMessage)
    }

    @Test
    fun `validateBackup returns invalid for missing tables`() {
        val json = JSONObject().apply {
            put("metadata", JSONObject().apply {
                put("appVersion", "1.0")
                put("schemaVersion", BackupRepositoryImpl.SCHEMA_VERSION)
                put("exportDate", "2026-02-20T14:00:00")
                put("recordCount", 0)
            })
            put("data", JSONObject().apply {
                put("profile", org.json.JSONArray())
                // Missing every other table
            })
        }.toString()

        val result = repository.validateBackup(json)

        assertFalse(result.isValid)
        assertNotNull(result.errorMessage)
    }

    // =========================================================================
    // Arbol de entrenamiento — compatibilidad de formato (HU-37, CA-37.09)
    // =========================================================================

    @Test
    fun `exportToJson carries the tree state table`() = runTest {
        BackupRepositoryImpl.TABLE_ORDER_INSERT.forEach { table ->
            every { db.query("SELECT * FROM $table") } returns createEmptyCursor()
        }

        val data = JSONObject(repository.exportToJson()).getJSONObject("data")

        assertTrue(data.has("tree_state"))
    }

    // =========================================================================
    // Equipamiento de la serie — el formato anterior se rechaza (HU-39, CA-39.12)
    // =========================================================================

    // El argumento que salvo al formato sin tree_state no aplica: el arbol era derivable
    // del historial, el equipamiento de la serie no se deriva de nada. Un respaldo anterior
    // no dice con que implemento se hizo cada serie, y la columna es NOT NULL.

    @Test
    fun `exportToJson carries the exercise equipment table`() = runTest {
        BackupRepositoryImpl.TABLE_ORDER_INSERT.forEach { table ->
            every { db.query("SELECT * FROM $table") } returns createEmptyCursor()
        }

        val data = JSONObject(repository.exportToJson()).getJSONObject("data")

        assertTrue(data.has("exercise_equipment"))
    }

    @Test
    fun `exercise equipment is inserted after the tables it points at`() {
        val order = BackupRepositoryImpl.TABLE_ORDER_INSERT
        assertTrue(order.indexOf("exercise_equipment") > order.indexOf("exercise"))
        assertTrue(order.indexOf("exercise_equipment") > order.indexOf("equipment_type"))
    }

    // ----- HU-51: the backup carries no deload data (CA-51.10, QA-13) -----

    @Test
    fun `given the backup order, when it is read, then no deload table is exported or restored`() {
        // Given
        val insertOrder = BackupRepositoryImpl.TABLE_ORDER_INSERT
        val deleteOrder = BackupRepositoryImpl.TABLE_ORDER_DELETE

        // When / Then
        listOf("deload", "deload_frozen_version").forEach { table ->
            assertFalse("$table is still exported", insertOrder.contains(table))
            assertFalse("$table is still restored", deleteOrder.contains(table))
        }
    }

    @Test
    fun `given the backup order, when it is read, then everything else it carried is still there`() {
        // Given — QA-13: sessions with their sets, routines with versions, week days, pair progression
        val expected = listOf(
            "session",
            "session_exercise",
            "exercise_set",
            "routine",
            "routine_version",
            "routine_current_version",
            "plan_assignment",
            "week_day",
            "exercise_progression",
            "session_exercise_progression",
            "rotation_state",
            "alert",
        )

        // When / Then
        expected.forEach { table ->
            assertTrue("$table left the backup", BackupRepositoryImpl.TABLE_ORDER_INSERT.contains(table))
        }
    }

    @Test
    fun `given a session exported now, when it is dumped, then it carries no deload table`() = runTest {
        // Given — the dump is by cursor: the schema 28 session has no deload_id (CA-51.10)
        BackupRepositoryImpl.TABLE_ORDER_INSERT.forEach { table ->
            every { db.query("SELECT * FROM $table") } returns createEmptyCursor()
        }

        // When
        val data = JSONObject(repository.exportToJson()).getJSONObject("data")

        // Then
        assertFalse(data.has("deload"))
        assertFalse(data.has("deload_frozen_version"))
    }

    // ----- CA-40.09: la progresión de cada par viaja en el respaldo -----

    @Test
    fun `the per-pair classification table is part of the backup`() {
        assertTrue(
            BackupRepositoryImpl.TABLE_ORDER_INSERT.contains("session_exercise_progression"),
        )
    }

    @Test
    fun `per-pair classification is inserted after the tables it points at`() {
        val order = BackupRepositoryImpl.TABLE_ORDER_INSERT
        assertTrue(
            order.indexOf("session_exercise_progression") > order.indexOf("session_exercise"),
        )
        assertTrue(
            order.indexOf("session_exercise_progression") > order.indexOf("equipment_type"),
        )
    }

    // ----- CA-42.08: el 1RM de cada par viaja en el respaldo y no se recalcula -----

    @Test
    fun `exportToJson carries the one rm table`() = runTest {
        BackupRepositoryImpl.TABLE_ORDER_INSERT.forEach { table ->
            every { db.query("SELECT * FROM $table") } returns createEmptyCursor()
        }

        val data = JSONObject(repository.exportToJson()).getJSONObject("data")

        assertTrue(data.has("exercise_one_rm"))
    }

    @Test
    fun `one rm is inserted after the tables it points at`() {
        val order = BackupRepositoryImpl.TABLE_ORDER_INSERT
        assertTrue(order.indexOf("exercise_one_rm") > order.indexOf("exercise"))
        assertTrue(order.indexOf("exercise_one_rm") > order.indexOf("equipment_type"))
    }

    // Un respaldo del formato actual sin la tabla esta incompleto: el 1RM no se reconstruye
    // desde las series, asi que aceptarlo dejaria la vista vacia sobre un historial lleno.

    @Test
    fun `validateBackup rejects a current backup missing the one rm table`() {
        val json = JSONObject(buildValidBackupJson())
        json.getJSONObject("data").remove("exercise_one_rm")

        val result = repository.validateBackup(json.toString())

        assertFalse(result.isValid)
        assertNotNull(result.errorMessage)
    }

    @Test
    fun `given the current build, when reading the backup format, then it is 23`() {
        // Bumped because HU-58 keeps the bicycle planned for each week, which a 22 does not carry.
        // Given / When
        val version = BackupRepositoryImpl.SCHEMA_VERSION

        // Then
        assertEquals(23, version)
    }

    /** CA-58.13 (QA-14): the backups of HU-57. */
    @Test
    fun `given a format 22 backup, when validated, then it is rejected naming the planned weeks`() {
        // Given
        every {
            context.getString(com.estebancoloradogonzalez.tension.R.string.import_backup_no_cardio_weeks)
        } returns "sin minutos previstos"

        // When
        val result = repository.validateBackup(buildBackupJsonWithSchemaVersion(22))

        // Then
        assertFalse(result.isValid)
        assertEquals("sin minutos previstos", result.errorMessage)
    }

    /** CA-57.16 (QA-18): the backups of HU-56. */
    @Test
    fun `given a format 21 backup, when validated, then it is rejected naming the custom times`() {
        // Given
        every {
            context.getString(com.estebancoloradogonzalez.tension.R.string.import_backup_no_custom_cardio)
        } returns "sin tiempos propios"

        // When
        val result = repository.validateBackup(buildBackupJsonWithSchemaVersion(21))

        // Then
        assertFalse(result.isValid)
        assertEquals("sin tiempos propios", result.errorMessage)
    }

    /** CA-56.13 (QA-16): the backups of HU-55. */
    @Test
    fun `given a format 20 backup, when validated, then it is rejected naming the stages of the bicycle`() {
        // Given
        every {
            context.getString(com.estebancoloradogonzalez.tension.R.string.import_backup_no_cardio_stages)
        } returns "sin etapas"

        // When
        val result = repository.validateBackup(buildBackupJsonWithSchemaVersion(20))

        // Then
        assertFalse(result.isValid)
        assertEquals("sin etapas", result.errorMessage)
    }

    @Test
    fun `given a format 19 backup, when validated, then it is rejected naming the cardio`() {
        // Given
        every {
            context.getString(com.estebancoloradogonzalez.tension.R.string.import_backup_no_cardio)
        } returns "sin bicicleta"

        // When
        val result = repository.validateBackup(buildBackupJsonWithSchemaVersion(19))

        // Then
        assertFalse(result.isValid)
        assertEquals("sin bicicleta", result.errorMessage)
    }

    @Test
    fun `given the backup order, when it is read, then the cardio goes after the tables it points at`() {
        // Given
        val tables = BackupRepositoryImpl.TABLE_ORDER_INSERT

        // When
        val order = tables.toList()

        // Then
        assertTrue(order.indexOf("plan_cardio") > order.indexOf("routine_version"))
        assertTrue(order.indexOf("plan_cardio") > order.indexOf("exercise"))
        assertTrue(order.indexOf("session_cardio") > order.indexOf("session"))
        assertTrue(order.indexOf("session_cardio") > order.indexOf("exercise"))
        assertTrue(order.contains("cardio_week"))
        assertTrue(order.indexOf("cardio_week_routine") > order.indexOf("cardio_week"))
        assertFalse("A countdown means nothing on another phone", order.contains("cardio_countdown"))
    }

    @Test
    fun `given a format 18 backup, when validated, then it is rejected naming the body weight load`() {
        // Given
        every {
            context.getString(com.estebancoloradogonzalez.tension.R.string.import_backup_no_body_weight_load)
        } returns "sin peso corporal movido"

        // When
        val result = repository.validateBackup(buildBackupJsonWithSchemaVersion(18))

        // Then
        assertFalse(result.isValid)
        assertEquals("sin peso corporal movido", result.errorMessage)
    }

    @Test
    fun `given a format 17 backup, when validated, then it is rejected naming the movement category`() {
        every {
            context.getString(com.estebancoloradogonzalez.tension.R.string.import_backup_no_movement_category)
        } returns "sin categoría"

        val result = repository.validateBackup(buildBackupJsonWithSchemaVersion(17))

        assertFalse(result.isValid)
        assertEquals("sin categoría", result.errorMessage)
    }

    @Test
    fun `exportToJson carries the session withdrawal table`() = runTest {
        BackupRepositoryImpl.TABLE_ORDER_INSERT.forEach { table ->
            every { db.query("SELECT * FROM $table") } returns createEmptyCursor()
        }

        val data = JSONObject(repository.exportToJson()).getJSONObject("data")

        assertTrue(data.has("session_withdrawal"))
    }

    @Test
    fun `session withdrawal is inserted after the tables it points at`() {
        val order = BackupRepositoryImpl.TABLE_ORDER_INSERT
        assertTrue(order.indexOf("session_withdrawal") > order.indexOf("session"))
        assertTrue(order.indexOf("session_withdrawal") > order.indexOf("exercise"))
    }

    @Test
    fun `validateBackup rejects a current backup missing the session withdrawal table`() {
        val json = JSONObject(buildValidBackupJson())
        json.getJSONObject("data").remove("session_withdrawal")

        val result = repository.validateBackup(json.toString())

        assertFalse(result.isValid)
        assertNotNull(result.errorMessage)
    }

    @Test
    fun `validateBackup accepts the current format`() {
        val result = repository.validateBackup(buildValidBackupJson())

        assertTrue(result.isValid)
        assertEquals(23, result.metadata?.schemaVersion)
        assertNull(result.errorMessage)
    }

    @Test
    fun `validateBackup rejects the immediately previous format`() {
        val result = repository.validateBackup(buildPreviousFormatBackupJson())

        assertFalse(result.isValid)
        assertNull(result.metadata)
        assertNotNull(result.errorMessage)
    }

    @Test
    fun `validateBackup rejects every older format`() {
        listOf(
            18,
            17,
            16,
            15,
            14,
            13,
            11,
            10,
            8,
        ).forEach { version ->
            val result = repository.validateBackup(buildBackupJsonWithSchemaVersion(version))

            assertFalse("La version $version deberia rechazarse", result.isValid)
            assertNotNull(result.errorMessage)
        }
    }

    // Un respaldo del formato actual sin la tabla si esta incompleto: la exporto y la perdio.

    @Test
    fun `validateBackup rejects a current backup missing the tree state table`() {
        val json = JSONObject(buildValidBackupJson())
        json.getJSONObject("data").remove("tree_state")

        val result = repository.validateBackup(json.toString())

        assertFalse(result.isValid)
        assertNotNull(result.errorMessage)
    }

    @Test
    fun `importFromJson calls beginTransaction and setTransactionSuccessful`() = runTest {
        val json = buildValidBackupJson()

        repository.importFromJson(json)

        verify { db.beginTransaction() }
        verify { db.setTransactionSuccessful() }
        verify { db.endTransaction() }
    }

    @Test
    fun `importFromJson deletes tables in children-first order`() = runTest {
        val json = buildValidBackupJson()
        val deleteCalls = mutableListOf<String>()

        every { db.execSQL(any()) } answers {
            val sql = firstArg<String>()
            if (sql.startsWith("DELETE FROM")) {
                deleteCalls.add(sql.removePrefix("DELETE FROM "))
            }
        }

        repository.importFromJson(json)

        assertEquals(BackupRepositoryImpl.TABLE_ORDER_DELETE, deleteCalls)
    }

    @Test
    fun `importFromJson inserts tables in parents-first order`() = runTest {
        // Build JSON with 1 row per table to verify insert order
        val jsonObj = JSONObject()
        jsonObj.put("metadata", JSONObject().apply {
            put("appVersion", "1.0")
            put("schemaVersion", BackupRepositoryImpl.SCHEMA_VERSION)
            put("exportDate", "2026-02-20T14:00:00")
            put("recordCount", 16)
        })
        val data = JSONObject()
        for (table in BackupRepositoryImpl.TABLE_ORDER_INSERT) {
            val rows = org.json.JSONArray()
            rows.put(JSONObject().apply { put("id", 1) })
            data.put(table, rows)
        }
        jsonObj.put("data", data)

        val insertTableOrder = mutableListOf<String>()
        every { db.insert(any(), any(), any()) } answers {
            insertTableOrder.add(firstArg())
            1L
        }

        repository.importFromJson(jsonObj.toString())

        assertEquals(BackupRepositoryImpl.TABLE_ORDER_INSERT, insertTableOrder)
    }

    @Test
    fun `importFromJson rolls back on exception`() = runTest {
        val json = buildValidBackupJson()
        var transactionSuccessfulCalled = false

        every { db.setTransactionSuccessful() } answers {
            transactionSuccessfulCalled = true
        }
        // Throw exception during DELETE
        every { db.execSQL(any()) } throws RuntimeException("DB error")

        try {
            repository.importFromJson(json)
        } catch (_: RuntimeException) {
            // Expected
        }

        assertFalse(transactionSuccessfulCalled)
        verify { db.endTransaction() }
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    // region Column filtering on import (HU-34)

    private fun createColumnsCursor(names: List<String>): Cursor {
        val cursor = mockk<Cursor>()
        var index = -1
        every { cursor.getColumnIndex("name") } returns 0
        every { cursor.moveToNext() } answers {
            index++
            index < names.size
        }
        every { cursor.getString(0) } answers { names[index] }
        every { cursor.close() } returns Unit
        return cursor
    }

    private fun stubTableInfo(columnsByTable: Map<String, List<String>>) {
        every { db.query(match<String> { it.startsWith("PRAGMA table_info") }) } answers {
            val table = firstArg<String>()
                .substringAfter("PRAGMA table_info(")
                .substringBefore(")")
            createColumnsCursor(columnsByTable[table].orEmpty())
        }
    }

    private fun buildBackupWithSessionExerciseRow(row: Map<String, Int>): String {
        val json = JSONObject()
        json.put("metadata", JSONObject().apply {
            put("appVersion", "1.0")
            put("schemaVersion", BackupRepositoryImpl.SCHEMA_VERSION)
            put("exportDate", "2026-02-20T14:00:00")
            put("recordCount", 1)
        })
        val data = JSONObject()
        for (table in BackupRepositoryImpl.TABLE_ORDER_INSERT) {
            val rows = org.json.JSONArray()
            if (table == "session_exercise") {
                rows.put(JSONObject().apply { row.forEach { (k, v) -> put(k, v) } })
            }
            data.put(table, rows)
        }
        json.put("data", data)
        return json.toString()
    }

    private fun recordPutKeys(): MutableList<String> {
        val keys = mutableListOf<String>()
        mockkConstructor(ContentValues::class)
        every { anyConstructed<ContentValues>().put(any<String>(), any<Long>()) } answers {
            keys.add(firstArg())
            Unit
        }
        return keys
    }

    @Test
    fun `importFromJson drops keys absent from the current schema`() = runTest {
        stubTableInfo(mapOf("session_exercise" to sessionExerciseV16Columns))
        val json = buildBackupWithSessionExerciseRow(
            mapOf(
                "id" to 1,
                "session_id" to 1,
                "exercise_id" to 7,
                "original_exercise_id" to 3,
                "slot" to 2,
            ),
        )
        val putKeys = recordPutKeys()

        repository.importFromJson(json)

        assertFalse(
            "the retired column must not reach insert()",
            putKeys.contains("original_exercise_id"),
        )
        assertTrue(putKeys.contains("exercise_id"))
    }

    @Test
    fun `importFromJson keeps every key the schema still declares`() = runTest {
        stubTableInfo(mapOf("session_exercise" to sessionExerciseV16Columns))
        val json = buildBackupWithSessionExerciseRow(
            mapOf(
                "id" to 1,
                "session_id" to 1,
                "exercise_id" to 7,
                "original_exercise_id" to 3,
                "slot" to 2,
            ),
        )
        val putKeys = recordPutKeys()

        repository.importFromJson(json)

        assertEquals(
            listOf("id", "session_id", "exercise_id", "slot").sorted(),
            putKeys.sorted(),
        )
    }

    @Test
    fun `importFromJson restores a pre-v16 backup without failing`() = runTest {
        stubTableInfo(mapOf("session_exercise" to sessionExerciseV16Columns))
        val json = buildBackupWithSessionExerciseRow(
            mapOf("id" to 1, "session_id" to 1, "exercise_id" to 7, "original_exercise_id" to 3),
        )
        val insertedTables = mutableListOf<String>()
        every { db.insert(any(), any(), any()) } answers {
            insertedTables.add(firstArg())
            1L
        }

        repository.importFromJson(json)

        assertTrue(insertedTables.contains("session_exercise"))
        verify { db.setTransactionSuccessful() }
    }

    // endregion

    // region Profile without experience level (HU-48)

    private val profileV26Columns = listOf(
        "id",
        "height_m",
        "weekly_frequency",
        "plateau_base_threshold",
        "created_at",
    )

    private fun buildBackupWithProfileRow(row: JSONObject): String {
        val json = JSONObject()
        json.put("metadata", JSONObject().apply {
            put("appVersion", "1.0")
            put("schemaVersion", BackupRepositoryImpl.SCHEMA_VERSION)
            put("exportDate", "2026-10-22T14:00:00")
            put("recordCount", 1)
        })
        val data = JSONObject()
        for (table in BackupRepositoryImpl.TABLE_ORDER_INSERT) {
            val rows = org.json.JSONArray()
            if (table == "profile") rows.put(row)
            data.put(table, rows)
        }
        json.put("data", data)
        return json.toString()
    }

    @Test
    fun `given a profile carrying the level, when imported, then the level is dropped and the rest restores`() =
        runTest {
            // Given — QA-14 / CA-48.08: a file exported before HU-48 still carries the key
            stubTableInfo(mapOf("profile" to profileV26Columns))
            val json = buildBackupWithProfileRow(
                JSONObject().apply {
                    put("id", 1)
                    put("height_m", 1.78)
                    put("experience_level", "INTERMEDIATE")
                    put("weekly_frequency", 6)
                    put("plateau_base_threshold", 10)
                    put("created_at", "2026-09-02")
                },
            )
            val putKeys = mutableListOf<String>()
            mockkConstructor(ContentValues::class)
            every { anyConstructed<ContentValues>().put(any<String>(), any<Long>()) } answers {
                putKeys.add(firstArg())
                Unit
            }
            every { anyConstructed<ContentValues>().put(any<String>(), any<Double>()) } answers {
                putKeys.add(firstArg())
                Unit
            }
            every { anyConstructed<ContentValues>().put(any<String>(), any<String>()) } answers {
                putKeys.add(firstArg())
                Unit
            }

            // When
            repository.importFromJson(json)

            // Then
            assertFalse(putKeys.contains("experience_level"))
            assertEquals(profileV26Columns.sorted(), putKeys.sorted())
            verify { db.setTransactionSuccessful() }
        }

    // endregion

    private fun buildValidBackupJson(sessionCount: Int = 0): String {
        val json = JSONObject()
        json.put("metadata", JSONObject().apply {
            put("appVersion", "1.0")
            put("schemaVersion", BackupRepositoryImpl.SCHEMA_VERSION)
            put("exportDate", "2026-02-20T14:00:00")
            put("recordCount", sessionCount)
        })
        val data = JSONObject()
        for (table in BackupRepositoryImpl.TABLE_ORDER_INSERT) {
            val rows = org.json.JSONArray()
            if (table == "session") {
                repeat(sessionCount) { i ->
                    rows.put(JSONObject().apply { put("id", i + 1) })
                }
            }
            data.put(table, rows)
        }
        json.put("data", data)
        return json.toString()
    }

    /** Backup of the format right before the current one: no time per stage of the bicycle (HU-56). */
    private fun buildPreviousFormatBackupJson(): String {
        val json = JSONObject()
        json.put("metadata", JSONObject().apply {
            put("appVersion", "1.0")
            put("schemaVersion", PREVIOUS_SCHEMA_VERSION)
            put("exportDate", "2026-02-20T14:00:00")
            put("recordCount", 0)
        })
        val data = JSONObject()
        BackupRepositoryImpl.TABLE_ORDER_INSERT
            .filter { it != "session_withdrawal" }
            .forEach { data.put(it, org.json.JSONArray()) }
        json.put("data", data)
        return json.toString()
    }

    private fun buildBackupJsonWithSchemaVersion(version: Int): String {
        val json = JSONObject()
        json.put("metadata", JSONObject().apply {
            put("appVersion", "1.0")
            put("schemaVersion", version)
            put("exportDate", "2026-02-20T14:00:00")
            put("recordCount", 0)
        })
        val data = JSONObject()
        for (table in BackupRepositoryImpl.TABLE_ORDER_INSERT) {
            data.put(table, org.json.JSONArray())
        }
        json.put("data", data)
        return json.toString()
    }
}
