package com.estebancoloradogonzalez.tension

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.estebancoloradogonzalez.tension.data.local.database.TensionDatabase
import com.estebancoloradogonzalez.tension.data.local.seed.EquipmentCatalog
import com.estebancoloradogonzalez.tension.data.local.seed.ExerciseCatalog
import com.estebancoloradogonzalez.tension.data.local.seed.PrepopulateCallback
import com.estebancoloradogonzalez.tension.data.repository.BackupRepositoryImpl
import com.estebancoloradogonzalez.tension.data.repository.CardioRepositoryImpl
import com.estebancoloradogonzalez.tension.data.repository.SessionRepositoryImpl
import com.estebancoloradogonzalez.tension.domain.model.CardioRecord
import com.estebancoloradogonzalez.tension.domain.model.CardioSettlement
import com.estebancoloradogonzalez.tension.domain.model.CardioType
import com.estebancoloradogonzalez.tension.domain.model.ClockReading
import com.estebancoloradogonzalez.tension.domain.model.WeightUnit
import com.estebancoloradogonzalez.tension.domain.util.CurrentDateProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The bicycle that closes a session, on a real database (HU-55).
 *
 * The countdown is a pure rule covered on the JVM. What this test watches is what only the
 * database can say: that the plan seeds its bicycles, that each session takes its own, that
 * no figure of the weights moves, that the minutes leave with their session and that they survive
 * a backup. The clock is moved by hand, so nothing waits.
 */
@RunWith(AndroidJUnit4::class)
class BicycleAfterWeightsTest {

    private lateinit var db: TensionDatabase
    private lateinit var sessions: SessionRepositoryImpl
    private lateinit var cardio: CardioRepositoryImpl

    private var now = ClockReading(elapsedMs = 1_000_000L, bootCount = 5)

    @Before
    fun setUp() {
        db = newDatabase()
        sessions = sessionRepositoryOf(db)
        cardio = cardioRepositoryOf(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    // ----- CA-55.01, CA-55.02 (QA-01, QA-02, QA-03) -----

    @Test
    fun given_a_fresh_install_when_reading_the_bicycle_then_it_is_cardio_without_zones() {
        // Given
        val id = ExerciseCatalog.STATIONARY_BIKE_ID

        // When
        val category = text("SELECT movement_category FROM exercise WHERE id = $id")
        val zones = long("SELECT COUNT(*) FROM exercise_muscle_zone WHERE exercise_id = $id")
        val equipment = text(
            "SELECT et.name FROM exercise_equipment ee JOIN equipment_type et " +
                "ON et.id = ee.equipment_type_id WHERE ee.exercise_id = $id",
        )
        val cardioExercises = long("SELECT COUNT(*) FROM exercise WHERE movement_category = 'CARDIO'")

        // Then
        assertEquals("CARDIO", category)
        assertEquals(0L, zones)
        assertEquals("Bicicleta Estática", equipment)
        assertEquals(1L, cardioExercises)
    }

    @Test
    fun given_a_fresh_install_when_reading_the_plan_then_the_second_routine_has_no_bicycle() = runBlocking {
        // When
        val types = (1L..6L).associateWith { cardio.observePlanCardio(it).first()?.forNextSession }

        // Then
        assertEquals(CardioType.ZONE_2, types.getValue(1L)?.type)
        assertNull(types.getValue(2L))
        assertEquals(CardioType.VERY_EASY, types.getValue(3L)?.type)
        assertTrue(types.getValue(3L)!!.isOptional)
        assertEquals(900, types.getValue(5L)?.plannedSeconds)
        assertEquals(37L, long("SELECT COUNT(*) FROM plan_assignment"))
    }

    // ----- CA-55.12 (QA-17) -----

    @Test
    fun given_any_routine_when_listing_what_can_be_assigned_then_the_bicycle_is_not_there() = runBlocking {
        // Given
        val routineVersionIds = 1L..6L

        // When
        val offered = routineVersionIds.map { db.exerciseDao().getNotInVersion(it).first() }

        // Then
        assertTrue(offered.all { it.isNotEmpty() })
        assertFalse(offered.flatten().any { it.id == ExerciseCatalog.STATIONARY_BIKE_ID })
    }

    // ----- CA-55.06, CA-55.07, CA-55.13 (QA-08, QA-11, QA-12) -----

    @Test
    fun given_10_minutes_when_saved_then_the_record_says_10_of_15() = runBlocking {
        // Given
        val session = sessions.startSession(1L)
        cardio.startCountdown(session)
        advance(605)

        // When — it was at 10:00 on pressing stop and the answer came five seconds later
        cardio.saveElapsed(session, 600)

        // Then
        assertEquals(
            CardioRecord("Bicicleta Estática", CardioType.ZONE_2, performedSeconds = 600, plannedSeconds = 900),
            cardio.getRecord(session),
        )
        assertNull(cardio.observeRunningCardio().first())

        // When — a finished bicycle does not start again
        cardio.startCountdown(session)

        // Then
        assertNull(cardio.observeRunningCardio().first())
    }

    @Test
    fun given_a_countdown_discarded_when_starting_again_then_it_counts_from_zero() = runBlocking {
        // Given
        val session = sessions.startSession(1L)
        cardio.startCountdown(session)
        advance(59)
        cardio.discardCountdown(session)
        assertNull(cardio.getRecord(session))

        // When
        cardio.startCountdown(session)

        // Then
        assertEquals(now, cardio.observeRunningCardio().first()?.countdownStart)
    }

    @Test
    fun given_the_time_up_while_deciding_when_saving_then_the_full_time_is_recorded() = runBlocking {
        // Given — QA-10
        val session = sessions.startSession(1L)
        cardio.startCountdown(session)
        advance(901)

        // When
        cardio.saveElapsed(session, 890)

        // Then
        assertEquals(900, cardio.getRecord(session)?.performedSeconds)
    }

    // ----- CA-55.14 (QA-18, QA-19) -----

    @Test
    fun given_the_application_killed_when_it_reopens_then_the_countdown_is_up_to_date() = runBlocking {
        // Given
        val session = sessions.startSession(1L)
        cardio.startCountdown(session)

        // When / Then — reopened at 8:00 it is still running, and nothing is written
        advance(480)
        assertEquals(CardioSettlement.RUNNING, cardioRepositoryOf(db).settle())
        assertNull(cardio.getRecord(session))

        // When / Then — reopened at 16:00 it is finished with the full time, once
        advance(480)
        assertEquals(CardioSettlement.FINISHED, cardioRepositoryOf(db).settle())
        assertEquals(900, cardio.getRecord(session)?.performedSeconds)
        assertEquals(CardioSettlement.NONE, cardio.settle())
    }

    @Test
    fun given_the_phone_restarted_when_it_reopens_then_the_countdown_is_lost_and_can_start_again() = runBlocking {
        // Given
        val session = sessions.startSession(1L)
        cardio.startCountdown(session)

        // When
        now = ClockReading(elapsedMs = 20_000L, bootCount = 6)

        // Then
        assertEquals(CardioSettlement.LOST, cardio.settle())
        assertNull(cardio.getRecord(session))
        cardio.startCountdown(session)
        assertNotNull(cardio.observeRunningCardio().first())
    }

    // ----- CA-55.08, CA-55.09 (QA-13, QA-14) -----

    @Test
    fun given_the_same_weights_when_the_bicycle_is_done_or_not_then_every_figure_is_identical() = runBlocking {
        // Given
        val otherDb = newDatabase()
        try {
            // When
            trainRoutineOne(db, withCardio = true)
            trainRoutineOne(otherDb, withCardio = false)

            // Then
            assertEquals(1L, long("SELECT COUNT(*) FROM session_cardio WHERE performed_seconds = 900"))
            assertEquals("COMPLETED", text("SELECT status FROM session LIMIT 1"))
            WEIGHT_TABLES.forEach { table -> assertEquals(table, dump(otherDb, table), dump(db, table)) }
        } finally {
            otherDb.close()
        }
    }

    // ----- CA-55.11 (QA-23) -----

    @Test
    fun given_only_bicycle_when_the_day_is_skipped_then_the_session_and_its_minutes_are_gone() = runBlocking {
        // Given
        val session = sessions.startSession(1L)
        cardio.startCountdown(session)
        advance(300)

        // When
        sessions.skipToday()

        // Then — the countdown stops too: the service follows this flow
        assertNull(cardio.observeRunningCardio().first())
        assertEquals(0L, long("SELECT COUNT(*) FROM session"))
        assertEquals(0L, long("SELECT COUNT(*) FROM session_cardio"))
        assertEquals(0L, long("SELECT COUNT(*) FROM cardio_countdown"))
    }

    // ----- CA-55.15 (QA-20) -----

    @Test
    fun given_the_notifications_off_when_asking_for_the_notice_then_it_is_given_only_once() = runBlocking {
        // Given
        insertProfile(db)

        // When / Then
        assertTrue(cardio.consumeNotificationsOffNotice())
        assertFalse(cardio.consumeNotificationsOffNotice())
    }

    // ----- CA-55.17 (QA-22) -----

    @Test
    fun given_a_recorded_bicycle_when_restored_on_a_fresh_install_then_it_comes_back() = runBlocking {
        // Given
        trainRoutineOne(db, withCardio = true)
        val session = long("SELECT id FROM session")!!
        val expected = cardio.getRecord(session)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val backup = BackupRepositoryImpl(db, context).exportToJson()
        val freshDb = newDatabase()

        try {
            // When
            val target = BackupRepositoryImpl(freshDb, context)
            assertTrue(target.validateBackup(backup).isValid)
            target.importFromJson(backup)

            // Then
            assertNotNull(expected)
            assertEquals(expected, cardioRepositoryOf(freshDb).getRecord(session))
            assertEquals(dump(db, "plan_cardio"), dump(freshDb, "plan_cardio"))
        } finally {
            freshDb.close()
        }
    }

    // ----- Helpers -----

    private fun advance(seconds: Long) {
        now = now.copy(elapsedMs = now.elapsedMs + seconds * 1_000L)
    }

    private fun newDatabase(): TensionDatabase {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, TensionDatabase::class.java)
            .addCallback(PrepopulateCallback())
            .build()
        // Creating the profile creates `rotation_state`; a test database never does.
        database.openHelper.writableDatabase.execSQL(
            "INSERT OR IGNORE INTO rotation_state (id, microcycle_position, microcycle_count) VALUES (1, 1, 0)",
        )
        return database
    }

    private fun cardioRepositoryOf(database: TensionDatabase) = CardioRepositoryImpl(
        cardioDao = database.cardioDao(),
        profileDao = database.profileDao(),
        database = database,
        clock = { now },
        currentDateProvider = CurrentDateProvider(),
    )

    private fun sessionRepositoryOf(database: TensionDatabase) = SessionRepositoryImpl(
        sessionDao = database.sessionDao(),
        sessionExerciseDao = database.sessionExerciseDao(),
        planAssignmentDao = database.planAssignmentDao(),
        rotationStateDao = database.rotationStateDao(),
        routineDao = database.routineDao(),
        routineVersionDao = database.routineVersionDao(),
        routineCurrentVersionDao = database.routineCurrentVersionDao(),
        weekDayDao = database.weekDayDao(),
        dailyRoutineOverrideDao = database.dailyRoutineOverrideDao(),
        daySkipDao = database.daySkipDao(),
        exerciseSetDao = database.exerciseSetDao(),
        exerciseProgressionDao = database.exerciseProgressionDao(),
        exerciseOneRmDao = database.exerciseOneRmDao(),
        sessionExerciseProgressionDao = database.sessionExerciseProgressionDao(),
        sessionWithdrawalDao = database.sessionWithdrawalDao(),
        alertDao = database.alertDao(),
        database = database,
        exerciseDao = database.exerciseDao(),
        equipmentTypeDao = database.equipmentTypeDao(),
        profileDao = database.profileDao(),
        cardioDao = database.cardioDao(),
        currentDateProvider = CurrentDateProvider(),
    )

    /** Every exercise of routine 1 finished with the same load, closed, with or without its bicycle. */
    private suspend fun trainRoutineOne(database: TensionDatabase, withCardio: Boolean) {
        val repository = sessionRepositoryOf(database)
        val session = repository.startSession(1L)
        repository.getSessionExercises(session).first().forEach { exercise ->
            val equipment = longOf(
                database,
                "SELECT MIN(equipment_type_id) FROM exercise_equipment WHERE exercise_id = ${exercise.exerciseId} " +
                    "AND equipment_type_id <> ${EquipmentCatalog.PESO_CORPORAL}",
            )!!
            repeat(exercise.sets) {
                repository.registerSet(exercise.sessionExerciseId, 20.0, 10, 2, WeightUnit.KG, equipment)
            }
            repository.finalizeExercise(exercise.sessionExerciseId)
        }
        if (withCardio) {
            val cardioRepository = cardioRepositoryOf(database)
            cardioRepository.startCountdown(session)
            advance(900)
            cardioRepository.settle()
        }
        repository.closeSession(session)
    }

    private fun insertProfile(database: TensionDatabase) {
        val columns = database.openHelper.readableDatabase.query("PRAGMA table_info(profile)").use { c ->
            buildList {
                while (c.moveToNext()) {
                    val isRequired = c.getInt(c.getColumnIndexOrThrow("notnull")) == 1
                    val hasDefault = !c.isNull(c.getColumnIndexOrThrow("dflt_value"))
                    if (isRequired && !hasDefault) add(c.getString(c.getColumnIndexOrThrow("name")))
                }
            }
        }
        val values = ContentValues().apply { (columns + "id").distinct().forEach { put(it, 1) } }
        database.openHelper.writableDatabase.insert("profile", SQLiteDatabase.CONFLICT_ABORT, values)
    }

    /** Every row of [table] as text, without the time stamps, which differ between two runs. */
    private fun dump(database: TensionDatabase, table: String): List<String> =
        database.openHelper.readableDatabase.query("SELECT * FROM $table").use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        c.columnNames.indices
                            .filterNot { c.getColumnName(it).endsWith("_at") }
                            .joinToString { "${c.getColumnName(it)}=${c.getString(it)}" },
                    )
                }
            }
        }

    private fun long(sql: String): Long? = longOf(db, sql)

    private fun longOf(database: TensionDatabase, sql: String): Long? =
        database.openHelper.readableDatabase.query(sql).use { c ->
            if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else null
        }

    private fun text(sql: String): String? =
        db.openHelper.readableDatabase.query(sql).use { c ->
            if (c.moveToFirst() && !c.isNull(0)) c.getString(0) else null
        }

    private companion object {
        /** Everything the closing of a session writes and every statistic reads. */
        val WEIGHT_TABLES = listOf(
            "session",
            "session_exercise",
            "exercise_set",
            "exercise_progression",
            "session_exercise_progression",
            "exercise_one_rm",
            "alert",
            "rotation_state",
        )
    }
}
