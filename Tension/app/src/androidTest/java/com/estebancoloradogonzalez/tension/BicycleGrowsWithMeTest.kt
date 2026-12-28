package com.estebancoloradogonzalez.tension

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.estebancoloradogonzalez.tension.data.local.database.TensionDatabase
import com.estebancoloradogonzalez.tension.data.local.seed.EquipmentCatalog
import com.estebancoloradogonzalez.tension.data.local.seed.PrepopulateCallback
import com.estebancoloradogonzalez.tension.data.repository.BackupRepositoryImpl
import com.estebancoloradogonzalez.tension.data.repository.CardioRepositoryImpl
import com.estebancoloradogonzalez.tension.data.repository.SessionRepositoryImpl
import com.estebancoloradogonzalez.tension.domain.model.CardioRecord
import com.estebancoloradogonzalez.tension.domain.model.CardioSettlement
import com.estebancoloradogonzalez.tension.domain.model.CardioStage
import com.estebancoloradogonzalez.tension.domain.model.CardioType
import com.estebancoloradogonzalez.tension.domain.model.ClockReading
import com.estebancoloradogonzalez.tension.domain.model.WeightUnit
import com.estebancoloradogonzalez.tension.domain.util.CurrentDateProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The bicycle grows with the completed sessions, on a real database (HU-56).
 *
 * The stages and the sequence of the intervals are pure rules covered on the JVM. What this test
 * watches is what only the database can say: which sessions count, what each session copies when
 * it starts, and that the weights and the backup are not affected. The clock is moved by hand.
 */
@RunWith(AndroidJUnit4::class)
class BicycleGrowsWithMeTest {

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

    // ----- CA-56.01, CA-56.02 (QA-01, QA-03) -----

    @Test
    fun given_each_count_when_reading_the_plan_then_the_times_are_those_of_the_story() = runBlocking {
        // Given
        val adaptation = mapOf(
            1L to 15,
            2L to null,
            3L to 5,
            4L to 15,
            5L to 15,
            6L to 5,
        )
        val fullPace = adaptation + mapOf(
            1L to 20,
            2L to 15,
            4L to 20,
        )
        val expected = mapOf(
            0 to adaptation,
            5 to adaptation,
            6 to fullPace,
            10 to fullPace,
        )

        // When
        val actual = expected.keys.associateWith { count ->
            complete(count - completed())
            (1L..6L).associateWith { cardio.observePlanCardio(it).first()?.forNextSession?.plannedSeconds?.div(60) }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun given_the_second_routine_when_the_full_pace_arrives_then_its_session_takes_the_bicycle() = runBlocking {
        // Given
        complete(5)

        // When
        val planned = cardio.observePlanCardio(2L).first()
        val withoutBicycle = sessions.startSession(2L)

        // Then — in the adaptation the plan shows it, but the session does not take it
        assertEquals(false, planned?.isAvailable)
        assertNull(cardio.observeSessionCardio(withoutBicycle).first())

        // When
        close(withoutBicycle)
        complete(1)
        val withBicycle = sessions.startSession(2L)

        // Then
        val prescription = cardio.observeSessionCardio(withBicycle).first()?.prescription
        assertEquals(CardioType.EASY, prescription?.type)
        assertEquals(900, prescription?.plannedSeconds)
    }

    // ----- CA-56.03 (QA-04) -----

    @Test
    fun given_a_complete_a_stopped_and_an_optional_bicycle_when_closing_then_only_the_complete_counts() = runBlocking {
        // Given
        val cases = listOf(
            Triple(1L, 900, 1),
            Triple(4L, 899, 1),
            Triple(3L, 300, 1),
        )

        // When
        val counts = cases.map { (routine, seconds, _) ->
            train(routine, seconds)
            completed()
        }

        // Then
        assertEquals(cases.map { it.third }, counts)
        assertEquals(
            cases.map { it.second.toLong() },
            longs("SELECT performed_seconds FROM session_cardio ORDER BY session_id"),
        )
    }

    // ----- CA-56.04, CA-56.12 (QA-05, QA-06, QA-07, QA-15) -----

    @Test
    fun given_five_completed_when_the_sixth_is_done_then_it_applies_from_the_next_session() = runBlocking {
        // Given
        complete(5)
        val sixth = sessions.startSession(1L)

        // When — done, but the session is still open
        pedal(sixth, 900)

        // Then
        assertEquals(5, completed())
        assertEquals(CardioRecord(BICYCLE, CardioType.ZONE_2, 900, 900), cardio.getRecord(sixth))

        // When
        close(sixth)

        // Then
        assertEquals(CardioStage.FULL_PACE, cardio.getStageReached(sixth))
        assertEquals(CardioRecord(BICYCLE, CardioType.ZONE_2, 900, 900), cardio.getRecord(sixth))
        assertEquals(1_200, cardio.observePlanCardio(1L).first()?.prescription?.plannedSeconds)
    }

    @Test
    fun given_nine_completed_when_the_tenth_closes_then_the_intervals_are_announced_only_there() = runBlocking {
        // Given
        complete(9)

        // When
        val tenth = train(1L, 1_200)
        val eleventh = train(1L, 1_200)

        // Then
        assertEquals(CardioStage.FULL_PACE_WITH_INTERVALS, cardio.getStageReached(tenth))
        assertNull(cardio.getStageReached(eleventh))
    }

    @Test
    fun given_full_pace_when_closing_without_bicycle_long_after_then_the_stage_does_not_go_back() = runBlocking {
        // Given
        complete(6)
        db.openHelper.writableDatabase.execSQL("UPDATE session SET date = '2025-01-01'")

        // When
        val session = train(1L, seconds = null)

        // Then
        assertNull(cardio.getStageReached(session))
        assertEquals(1_200, cardio.observePlanCardio(1L).first()?.prescription?.plannedSeconds)
    }

    // ----- CA-56.05, CA-56.06, CA-56.08, CA-56.09 (QA-08, QA-11, QA-12) -----

    @Test
    fun given_each_count_when_a_session_starts_then_only_the_first_routine_offers_intervals_from_ten() = runBlocking {
        // Given
        complete(9)

        // When
        val atNine = offersIntervals(1L)
        complete(1)
        val atTen = offersIntervals(1L)
        val otherRoutine = offersIntervals(4L)

        // Then
        assertFalse(atNine)
        assertTrue(atTen)
        assertFalse(otherRoutine)
    }

    @Test
    fun given_the_intervals_complete_when_closing_then_they_are_17_of_17_and_count() = runBlocking {
        // Given
        complete(10)
        val session = sessions.startSession(1L)

        // When
        pedal(session, 1_020, withIntervals = true)
        close(session)

        // Then
        assertEquals(CardioRecord(BICYCLE, CardioType.INTERVALS, 1_020, 1_020), cardio.getRecord(session))
        assertEquals(11, completed())
    }

    @Test
    fun given_the_intervals_stopped_at_9_when_closing_then_they_are_9_of_17_and_do_not_count() = runBlocking {
        // Given
        complete(10)
        val session = sessions.startSession(1L)

        // When
        pedal(session, 540, withIntervals = true)
        close(session)

        // Then
        assertEquals(CardioRecord(BICYCLE, CardioType.INTERVALS, 540, 1_020), cardio.getRecord(session))
        assertEquals(10, completed())
    }

    @Test
    fun given_the_intervals_dropped_when_looking_again_then_zone_2_is_back() = runBlocking {
        // Given
        complete(10)
        val session = sessions.startSession(1L)
        cardio.startCountdown(session, withIntervals = true)
        assertEquals(CardioType.INTERVALS, cardio.observeRunningCardio().first()?.prescription?.type)

        // When
        cardio.discardCountdown(session)

        // Then
        val current = cardio.observeSessionCardio(session).first()
        assertEquals(CardioType.ZONE_2, current?.prescription?.type)
        assertEquals(1_200, current?.prescription?.plannedSeconds)
        assertTrue(current!!.canChooseIntervals)
    }

    @Test
    fun given_a_session_without_intervals_when_starting_by_intervals_then_it_is_rejected() = runBlocking {
        // Given
        val session = sessions.startSession(1L)

        // When
        val result = runCatching { cardio.startCountdown(session, withIntervals = true) }

        // Then
        assertTrue(result.exceptionOrNull() is IllegalStateException)
        assertNull(cardio.observeRunningCardio().first())
    }

    // ----- CA-56.10 (QA-13) -----

    @Test
    fun given_the_same_weights_when_the_bicycle_changes_then_every_figure_is_identical() = runBlocking {
        // Given
        val variants = listOf<Pair<Long, suspend (Long) -> Unit>>(
            1L to { session -> pedal(session, 1_200) },
            1L to { session -> pedal(session, 1_020, withIntervals = true) },
            2L to { session -> pedal(session, 900) },
        )
        complete(10)
        val backup = backupOf(db).exportToJson()

        variants.forEach { (routine, ride) ->
            // When
            val withBicycle = weightsAfter(backup, routine, ride)
            val withoutBicycle = weightsAfter(backup, routine) { }

            // Then
            assertEquals(withoutBicycle, withBicycle)
        }
    }

    // ----- CA-56.13 (QA-16) -----

    @Test
    fun given_seven_completed_when_restored_on_a_fresh_install_then_it_goes_on_at_full_pace() = runBlocking {
        // Given
        complete(7)
        val backup = backupOf(db).exportToJson()
        val freshDb = newDatabase()

        try {
            // When
            val target = backupOf(freshDb)
            assertTrue(target.validateBackup(backup).isValid)
            target.importFromJson(backup)

            // Then
            val restored = cardioRepositoryOf(freshDb)
            assertEquals(7, restored.observeCompletedCount().first())
            assertEquals(1_200, restored.observePlanCardio(1L).first()?.prescription?.plannedSeconds)
            assertEquals(dump(db, "plan_cardio"), dump(freshDb, "plan_cardio"))
        } finally {
            freshDb.close()
        }
    }

    // ----- Helpers -----

    private suspend fun completed(): Int = cardio.observeCompletedCount().first()

    /** Closes [times] sessions of routine 1 with its bicycle done to the end. */
    private suspend fun complete(times: Int) {
        repeat(times) {
            val session = sessions.startSession(1L)
            val planned = cardio.observeSessionCardio(session).first()!!.prescription.plannedSeconds
            pedal(session, planned)
            close(session)
        }
    }

    /** A closed session of [routine] with [seconds] of bicycle, or without it. */
    private suspend fun train(routine: Long, seconds: Int?): Long {
        val session = sessions.startSession(routine)
        if (seconds != null) pedal(session, seconds)
        close(session)
        return session
    }

    private suspend fun offersIntervals(routine: Long): Boolean {
        val session = sessions.startSession(routine)
        val isOffered = cardio.observeSessionCardio(session).first()!!.canChooseIntervals
        sessions.discardSession(session)
        return isOffered
    }

    private suspend fun pedal(
        session: Long,
        seconds: Int,
        withIntervals: Boolean = false,
    ) {
        cardio.startCountdown(session, withIntervals)
        now = now.copy(elapsedMs = now.elapsedMs + seconds * 1_000L)
        if (cardio.settle() == CardioSettlement.RUNNING) cardio.saveElapsed(session, seconds)
    }

    /** One set is the minimum to close; every variant registers the same one. */
    private suspend fun close(session: Long) {
        val exercise = sessions.getSessionExercises(session).first().first()
        val equipment = longs(
            "SELECT MIN(equipment_type_id) FROM exercise_equipment WHERE exercise_id = ${exercise.exerciseId} " +
                "AND equipment_type_id <> ${EquipmentCatalog.PESO_CORPORAL}",
        ).single()
        sessions.registerSet(exercise.sessionExerciseId, 20.0, 10, 2, WeightUnit.KG, equipment)
        sessions.closeSession(session)
    }

    /** Every table of the weights after one more session of [routine] on a copy of [backup]. */
    private suspend fun weightsAfter(
        backup: String,
        routine: Long,
        ride: suspend (Long) -> Unit,
    ): Map<String, List<String>> {
        val original = Triple(db, sessions, cardio)
        val copy = newDatabase()
        try {
            backupOf(copy).importFromJson(backup)
            db = copy
            sessions = sessionRepositoryOf(copy)
            cardio = cardioRepositoryOf(copy)
            val session = sessions.startSession(routine)
            ride(session)
            close(session)
            return WEIGHT_TABLES.associateWith { dump(copy, it) }
        } finally {
            db = original.first
            sessions = original.second
            cardio = original.third
            copy.close()
        }
    }

    private fun backupOf(database: TensionDatabase) =
        BackupRepositoryImpl(database, InstrumentationRegistry.getInstrumentation().targetContext)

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

    private fun longs(sql: String): List<Long> =
        db.openHelper.readableDatabase.query(sql).use { c ->
            buildList { while (c.moveToNext()) add(c.getLong(0)) }
        }

    private companion object {
        const val BICYCLE = "Bicicleta Estática"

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
