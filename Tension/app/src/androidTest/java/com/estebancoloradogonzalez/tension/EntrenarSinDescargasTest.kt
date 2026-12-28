package com.estebancoloradogonzalez.tension

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.estebancoloradogonzalez.tension.data.local.database.TensionDatabase
import com.estebancoloradogonzalez.tension.data.local.seed.EquipmentCatalog
import com.estebancoloradogonzalez.tension.data.local.seed.PrepopulateCallback
import com.estebancoloradogonzalez.tension.data.repository.SessionRepositoryImpl
import com.estebancoloradogonzalez.tension.domain.model.WeightUnit
import com.estebancoloradogonzalez.tension.domain.util.CurrentDateProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The deload is gone, **through the real write path** (HU-51).
 *
 * The pure rules no longer know about a deload and are covered on the JVM. What this test
 * guards is what only the database and the close transaction can say:
 *
 * - completing a microcycle always counts it and rotates every routine, even one that stalls
 *   as a whole (CA-51.07, QA-10);
 * - the prefill of the next set is the weight just typed, never a percentage (CA-51.04, QA-06);
 * - the schema carries no deload table and `session` no deload column (CA-51.10, QA-13).
 *
 * Test names use snake case instead of backticked sentences: DEX before version 040
 * (minSdk 26) rejects spaces in method names, as in `CorrectLastSetTest`.
 */
@RunWith(AndroidJUnit4::class)
class EntrenarSinDescargasTest {

    private lateinit var db: TensionDatabase
    private lateinit var repository: SessionRepositoryImpl

    /** «Push — Foco Deltoides Lateral y Medio», the routine that stalls in QA-10. */
    private val pushRoutine = 1L

    /** `Sentadilla Hack`, trained with the machine in QA-06. */
    private val hackSquat = 24L

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, TensionDatabase::class.java)
            .addCallback(PrepopulateCallback())
            .build()
        db.openHelper.writableDatabase

        repository = SessionRepositoryImpl(
            sessionDao = db.sessionDao(),
            sessionExerciseDao = db.sessionExerciseDao(),
            planAssignmentDao = db.planAssignmentDao(),
            rotationStateDao = db.rotationStateDao(),
            routineDao = db.routineDao(),
            routineVersionDao = db.routineVersionDao(),
            routineCurrentVersionDao = db.routineCurrentVersionDao(),
            weekDayDao = db.weekDayDao(),
            dailyRoutineOverrideDao = db.dailyRoutineOverrideDao(),
            daySkipDao = db.daySkipDao(),
            exerciseSetDao = db.exerciseSetDao(),
            exerciseProgressionDao = db.exerciseProgressionDao(),
            exerciseOneRmDao = db.exerciseOneRmDao(),
            sessionExerciseProgressionDao = db.sessionExerciseProgressionDao(),
            sessionWithdrawalDao = db.sessionWithdrawalDao(),
            alertDao = db.alertDao(),
            database = db,
            exerciseDao = db.exerciseDao(),
            equipmentTypeDao = db.equipmentTypeDao(),
            profileDao = db.profileDao(),
            cardioDao = db.cardioDao(),
            currentDateProvider = CurrentDateProvider(),
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    // ----- CA-51.07: the rotation and the microcycle counter always advance -----

    @Test
    fun given_a_routine_that_stalls_when_the_microcycle_completes_then_it_counts_and_rotates() = runBlocking {
        // Given — the push routine has a v2 that rotates every microcycle, and every one of its
        // exercises goes backwards in this microcycle (the condition that used to lead to a deload)
        addSecondVersion(pushRoutine)
        val counterBefore = readLong("SELECT microcycle_count FROM rotation_state")!!

        // When — one closed session of each routine of the plan
        routineIdsInOrder().forEach { routineId ->
            val weightKg = if (routineId == pushRoutine) 2.0 else 20.0
            closeOneSession(
                routineId = routineId,
                weightKg = weightKg,
                reps = 6,
            )
        }

        // Then
        assertEquals(counterBefore + 1, readLong("SELECT microcycle_count FROM rotation_state"))
        assertEquals(
            2L,
            readLong(
                "SELECT current_version_number FROM routine_current_version WHERE routine_id = $pushRoutine",
            ),
        )
    }

    // ----- CA-51.04: the typed weight is what the next set prefills -----

    @Test
    fun given_a_typed_weight_when_the_next_set_opens_then_it_prefills_that_weight() = runBlocking {
        // Given — QA-06, rows 1 and 3: 125 kg and 120 kg on the machine
        listOf(125.0, 120.0).forEach { typedKg ->
            val sessionId = repository.startSession(currentVersionId(routineOf(hackSquat)))
            val sessionExerciseId = sessionExerciseOf(sessionId, hackSquat)

            // When
            repository.registerSet(
                sessionExerciseId = sessionExerciseId,
                weightKg = typedKg,
                reps = 10,
                rir = 1,
                captureUnit = WeightUnit.KG,
                equipmentTypeId = EquipmentCatalog.MAQUINA_HACK_SQUAT,
            )
            val prefilled = repository.getPrefilledLoadForPair(sessionExerciseId, EquipmentCatalog.MAQUINA_HACK_SQUAT)

            // Then — never 60% (75 / 72 kg) nor 90% (112.5 / 108 kg) of it
            assertEquals(typedKg, prefilled!!.weightKg!!, 0.001)
            repository.closeSession(sessionId)
        }
    }

    // ----- CA-51.10: no deload data left to store or to back up -----

    @Test
    fun given_a_fresh_install_when_the_schema_is_read_then_it_has_no_deload_data() {
        // Given / When
        val deloadTables = readLong(
            "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name LIKE 'deload%'",
        )
        val sessionColumns = db.query("PRAGMA table_info(session)", null).use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.getString(cursor.getColumnIndexOrThrow("name"))) }
        }

        // Then
        assertEquals(0L, deloadTables)
        assertFalse(sessionColumns.contains("deload_id"))
    }

    // ----- Utilities -----

    /** Copies v1 of [routineId] into a v2, so the rotation has somewhere to go. */
    private fun addSecondVersion(routineId: Long) {
        val sql = db.openHelper.writableDatabase
        sql.execSQL("INSERT INTO routine_version (routine_id, version_number) VALUES ($routineId, 2)")
        val v1 = readLong("SELECT id FROM routine_version WHERE routine_id = $routineId AND version_number = 1")
        val v2 = readLong("SELECT id FROM routine_version WHERE routine_id = $routineId AND version_number = 2")
        sql.execSQL(
            "INSERT INTO plan_assignment " +
                "(routine_version_id, exercise_id, sets, reps, sort_order, slot, suggested_equipment_type_id) " +
                "SELECT $v2, exercise_id, sets, reps, sort_order, slot, suggested_equipment_type_id " +
                "FROM plan_assignment WHERE routine_version_id = $v1",
        )
    }

    /** Opens a session of [routineId], registers one set on an exercise with external load and closes it. */
    private suspend fun closeOneSession(routineId: Long, weightKg: Double, reps: Int) {
        val sessionId = repository.startSession(currentVersionId(routineId))
        val (sessionExerciseId, equipmentTypeId) = loadedExerciseOf(sessionId)
        repository.registerSet(
            sessionExerciseId = sessionExerciseId,
            weightKg = weightKg,
            reps = reps,
            rir = 1,
            captureUnit = WeightUnit.KG,
            equipmentTypeId = equipmentTypeId,
        )
        repository.closeSession(sessionId)
    }

    private fun routineIdsInOrder(): List<Long> = db.query("SELECT id FROM routine ORDER BY sort_order", null)
        .use { cursor -> buildList { while (cursor.moveToNext()) add(cursor.getLong(0)) } }

    private fun currentVersionId(routineId: Long): Long = readLong(
        "SELECT rv.id FROM routine_version rv " +
            "INNER JOIN routine_current_version rcv ON rcv.routine_id = rv.routine_id " +
            "WHERE rv.routine_id = $routineId AND rv.version_number = rcv.current_version_number",
    )!!

    private fun routineOf(exerciseId: Long): Long = readLong(
        "SELECT rv.routine_id FROM plan_assignment pa " +
            "INNER JOIN routine_version rv ON rv.id = pa.routine_version_id " +
            "WHERE pa.exercise_id = $exerciseId ORDER BY rv.routine_id LIMIT 1",
    )!!

    private fun sessionExerciseOf(sessionId: Long, exerciseId: Long): Long = readLong(
        "SELECT id FROM session_exercise WHERE session_id = $sessionId AND exercise_id = $exerciseId",
    )!!

    /** A session exercise whose suggested implement carries external load, with that implement. */
    private fun loadedExerciseOf(sessionId: Long): Pair<Long, Long> = db.query(
        "SELECT se.id, pa.suggested_equipment_type_id FROM session_exercise se " +
            "INNER JOIN session s ON s.id = se.session_id " +
            "INNER JOIN plan_assignment pa ON pa.routine_version_id = s.routine_version_id " +
            "AND pa.exercise_id = se.exercise_id " +
            "WHERE se.session_id = $sessionId AND pa.suggested_equipment_type_id IN " +
            "(${EquipmentCatalog.MANCUERNA}, ${EquipmentCatalog.MAQUINA_CONTRACTOR}, ${EquipmentCatalog.POLEA}) " +
            "ORDER BY se.id LIMIT 1",
        null,
    ).use { cursor ->
        cursor.moveToFirst()
        cursor.getLong(0) to cursor.getLong(1)
    }

    private fun readLong(sql: String): Long? = db.query(sql, null).use {
        if (it.moveToFirst() && !it.isNull(0)) it.getLong(0) else null
    }
}
