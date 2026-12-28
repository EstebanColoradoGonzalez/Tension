package com.estebancoloradogonzalez.tension

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.estebancoloradogonzalez.tension.data.local.database.TensionDatabase
import com.estebancoloradogonzalez.tension.data.local.seed.EquipmentCatalog
import com.estebancoloradogonzalez.tension.data.local.seed.ExerciseCatalog
import com.estebancoloradogonzalez.tension.data.local.seed.PrepopulateCallback
import com.estebancoloradogonzalez.tension.data.repository.BackupRepositoryImpl
import com.estebancoloradogonzalez.tension.data.repository.CardioRepositoryImpl
import com.estebancoloradogonzalez.tension.data.repository.CardioWeekWriter
import com.estebancoloradogonzalez.tension.data.repository.MetricsRepositoryImpl
import com.estebancoloradogonzalez.tension.data.repository.RoutineRepositoryImpl
import com.estebancoloradogonzalez.tension.data.repository.SessionRepositoryImpl
import com.estebancoloradogonzalez.tension.data.repository.WeekDayRepositoryImpl
import com.estebancoloradogonzalez.tension.domain.model.CardioSettlement
import com.estebancoloradogonzalez.tension.domain.model.CardioWeekMinutes
import com.estebancoloradogonzalez.tension.domain.model.ClockReading
import com.estebancoloradogonzalez.tension.domain.model.MovementCategory
import com.estebancoloradogonzalez.tension.domain.model.WeightUnit
import com.estebancoloradogonzalez.tension.domain.rules.CardioWeekRule
import com.estebancoloradogonzalez.tension.domain.util.CurrentDateProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * The bicycle in the metrics, on a real database (HU-58).
 *
 * The sums are a pure rule covered on the JVM. What this test watches is what only the database can
 * say: what the plan sets on each day, that a week already started does not notice its changes,
 * which sessions count, and that neither the weights nor the backup are affected.
 *
 * The week under test is **the next one**, so the sessions that prepare each case, which take the
 * real date, always belong to a previous week whatever day the test runs.
 */
@RunWith(AndroidJUnit4::class)
class BicycleInMetricsTest {

    private lateinit var db: TensionDatabase
    private lateinit var sessions: SessionRepositoryImpl
    private lateinit var cardio: CardioRepositoryImpl

    private var now = ClockReading(elapsedMs = 1_000_000L, bootCount = 5)

    private val thisWeek: LocalDate = CardioWeekRule.weekStartOf(LocalDate.now())
    private val monday: LocalDate = thisWeek.plusWeeks(1)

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

    // ----- CA-58.02 (QA-02) -----

    @Test
    fun given_each_set_of_bicycles_when_reading_the_week_then_all_of_them_count() = runBlocking {
        // Given
        val fourDone = listOf(
            Ride(0, 1L, 1_200),
            Ride(1, 2L, 900),
            Ride(3, 4L, 1_200),
            Ride(4, 5L, 900),
        )
        val cases = listOf(
            listOf(Ride(0, 1L, 1_200), Ride(1, 2L, 900), Ride(3, 4L, 900)) to 50,
            fourDone + Ride(2, 3L, 300) to 75,
            listOf(Ride(0, 1L, 760), Ride(1, 2L, 760)) to 25,
            fourDone + Ride(5, 6L, 900, isAdded = true) to 85,
        )

        cases.forEach { (rides, expected) ->
            restart()
            complete(7)
            cardio.removeFromRoutine(6L)
            fixUpTo(monday)

            // When
            rides.forEach { ride(it) }

            // Then
            assertEquals(CardioWeekMinutes(monday, expected, 70), week(monday))
        }
    }

    // ----- CA-58.03 (QA-03) -----

    @Test
    fun given_each_situation_on_monday_when_the_week_is_fixed_then_it_plans_what_the_story_says() = runBlocking {
        // Given
        val cases = listOf<Triple<Int, suspend () -> Unit, Int>>(
            Triple(2, { }, 45),
            Triple(7, { }, 70),
            Triple(7, { cardio.setCustomTime(1L, 3_600) }, 110),
            Triple(7, { weekDays().setRoutineWeekDays(4L, emptySet()) }, 50),
        )

        cases.forEach { (completed, change, expected) ->
            restart()
            complete(completed)
            change()

            // When
            fixUpTo(monday)

            // Then
            assertEquals(expected, planned(monday))
        }
    }

    // ----- CA-58.03 (QA-04) -----

    @Test
    fun given_intervals_completed_or_not_when_closing_then_the_first_routine_is_worth_17() = runBlocking {
        listOf(1_020 to 17, 540 to 9).forEach { (seconds, performed) ->
            // Given
            restart()
            complete(10)
            fixUpTo(monday)

            // When
            ride(Ride(0, 1L, seconds, isIntervals = true))

            // Then
            assertEquals(CardioWeekMinutes(monday, performed, 67), week(monday))
        }
    }

    // ----- CA-58.05 (QA-06) -----

    @Test
    fun given_a_week_without_bicycle_when_reading_the_evolution_then_it_appears_with_zero() = runBlocking {
        // Given
        fixUpTo(monday)
        fixUpTo(monday.plusWeeks(2))
        ride(Ride(0, 1L, 900))
        ride(Ride(3, 4L, 900))
        ride(Ride(4, 5L, 900))
        ride(Ride(14, 1L, 900))
        ride(Ride(17, 4L, 900))

        // When
        val weeks = evolution(monday.plusWeeks(2))

        // Then
        assertEquals(listOf(45, 0, 30), weeks.map { it.performedMinutes })
        assertEquals(listOf(45, 45, 45), weeks.map { it.plannedMinutes })
    }

    // ----- CA-58.06 (QA-07) -----

    @Test
    fun given_a_week_started_when_the_plan_changes_then_only_the_next_one_notices() = runBlocking {
        // Given
        val cases = listOf<Triple<Int, suspend () -> Unit, Pair<Int, Int>>>(
            Triple(4, { complete(2) }, 45 to 70),
            Triple(7, { cardio.setCustomTime(1L, 3_600) }, 70 to 110),
            Triple(7, { weekDays().setRoutineWeekDays(4L, emptySet()) }, 70 to 50),
            Triple(7, { cardio.removeFromRoutine(5L) }, 70 to 55),
            Triple(7, { routines().deleteRoutine(4L) }, 70 to 50),
        )

        cases.forEach { (completed, change, expected) ->
            restart()
            complete(completed)
            fixUpTo(monday)

            // When
            change()
            val sameWeek = planned(monday)
            fixUpTo(monday.plusWeeks(1))

            // Then
            assertEquals(expected, sameWeek to planned(monday.plusWeeks(1)))
            assertEquals(expected.first, planned(monday))
        }
    }

    /** The application was open on Sunday and nobody told it that Monday came: the change itself does. */
    @Test
    fun given_a_week_not_fixed_yet_when_something_changes_then_it_is_fixed_before_the_change() = runBlocking {
        // Given
        val changes = listOf<suspend () -> Unit>(
            { complete(6) },
            { cardio.setCustomTime(1L, 3_600) },
            {
                cardio.setCustomTime(1L, 3_600)
                cardio.resetToAutomaticTime(1L)
            },
            { cardio.removeFromRoutine(1L) },
            { cardio.assignToRoutine(createRoutine(), BIKE_ID) },
            { weekDays().setRoutineWeekDays(4L, emptySet()) },
            { routines().deleteRoutine(4L) },
        )

        changes.forEach { change ->
            restart()
            fixUpTo(thisWeek.minusWeeks(1))

            // When
            change()

            // Then
            assertEquals(45, planned(thisWeek))
        }
    }

    @Test
    fun given_weeks_without_opening_the_application_when_it_opens_then_all_of_them_are_fixed() = runBlocking {
        // Given
        fixUpTo(thisWeek.minusWeeks(3))

        // When
        cardio.fixWeek()
        cardio.fixWeek()

        // Then
        val weeks = cardio.observeWeekPlans().first().map { it.weekStart }
        assertEquals((3L downTo 0L).map { thisWeek.minusWeeks(it) }, weeks)
    }

    // ----- CA-58.07 (QA-08) -----

    @Test
    fun given_a_session_in_progress_when_reading_the_week_then_it_only_counts_once_closed() = runBlocking {
        // Given
        complete(7)
        fixUpTo(monday)
        val session = sessions.startSession(1L)
        moveTo(session, monday)
        pedal(session, 1_200)

        // When
        val whileOpen = week(monday)
        close(session)

        // Then
        assertEquals(CardioWeekMinutes(monday, 0, 70), whileOpen)
        assertEquals(CardioWeekMinutes(monday, 20, 70), week(monday))
    }

    // ----- CA-58.04 (QA-05) -----

    @Test
    fun given_five_and_six_completed_when_starting_a_session_then_its_bicycle_is_that_of_the_stage() = runBlocking {
        listOf(5 to 900, 6 to 1_200).forEach { (completed, expected) ->
            // Given
            restart()
            complete(completed)

            // When
            val session = sessions.startSession(1L)

            // Then
            assertEquals(completed, cardio.observeCompletedCount().first())
            assertEquals(expected, cardio.observeSessionCardio(session).first()?.prescription?.plannedSeconds)
        }
    }

    // ----- CA-58.08 (QA-09) -----

    @Test
    fun given_the_same_weights_when_there_is_bicycle_then_every_metric_is_identical() = runBlocking {
        // Given
        val rides = listOf(Ride(0, 1L, 1_200), Ride(1, 2L, null), Ride(2, 3L, 300), Ride(3, 4L, 600))

        // When
        rides.forEach { ride(it) }
        val withBicycle = weightFigures()
        restart()
        rides.forEach { ride(it.copy(seconds = null)) }
        val withoutBicycle = weightFigures()

        // Then
        assertEquals(withoutBicycle, withBicycle)
    }

    // ----- CA-58.10 (QA-11) -----

    @Test
    fun given_only_optional_bicycles_when_reading_the_week_then_there_is_no_planned() = runBlocking {
        // Given
        listOf(1L, 2L, 4L, 5L).forEach { cardio.removeFromRoutine(it) }
        fixUpTo(monday)

        // When
        ride(Ride(2, 3L, 300))

        // Then
        assertEquals(CardioWeekMinutes(monday, 5, plannedMinutes = null), week(monday))
    }

    // ----- CA-58.11 (QA-12) -----

    @Test
    fun given_each_day_of_installation_when_the_week_is_fixed_then_the_days_gone_do_not_count() = runBlocking {
        // Given
        val expected = mapOf(0L to 45, 3L to 30, 4L to 15, 5L to null)

        // When
        val actual = expected.keys.associateWith { day ->
            restart()
            fixUpTo(monday.plusDays(day))
            ride(Ride(day, 3L, 300))
            week(monday)?.plannedMinutes
        }

        // Then
        assertEquals(expected, actual)
    }

    // ----- CA-58.12 (QA-13) -----

    @Test
    fun given_a_change_only_for_today_when_reading_the_week_then_the_planned_is_the_same() = runBlocking {
        // Given
        val changes = listOf<suspend () -> Unit>(
            { weekDays().setTodayOverride(3L) },
            { sessions.skipToday() },
        )

        changes.forEach { change ->
            restart()
            complete(7)
            fixUpTo(monday)

            // When
            change()
            fixUpTo(monday.plusWeeks(1))

            // Then
            assertEquals(listOf(70, 70), listOf(planned(monday), planned(monday.plusWeeks(1))))
        }
    }

    // ----- CA-58.13 (QA-14) -----

    @Test
    fun given_three_weeks_when_restored_on_a_fresh_install_then_every_one_is_the_same() = runBlocking {
        // Given
        fixUpTo(monday)
        fixUpTo(monday.plusWeeks(1))
        ride(Ride(0, 1L, 900))
        complete(5)
        fixUpTo(monday.plusWeeks(2))
        ride(Ride(14, 1L, 1_200))
        val before = evolution(monday.plusWeeks(2)).takeLast(3)
        val backup = backupOf(db).exportToJson()

        // When
        restart()
        backupOf(db).importFromJson(backup)

        // Then
        assertEquals(listOf(45, 45, 70), before.map { it.plannedMinutes })
        assertEquals(before, evolution(monday.plusWeeks(2)).takeLast(3))
    }

    @Test
    fun given_a_backup_of_the_previous_format_when_validated_then_it_is_rejected_with_its_reason() = runBlocking {
        // Given
        val current = "\"schemaVersion\": ${BackupRepositoryImpl.SCHEMA_VERSION}"
        val old = backupOf(db).exportToJson().replace(current, "\"schemaVersion\": 22")

        // When
        val result = backupOf(db).validateBackup(old)

        // Then
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertFalse(result.isValid)
        assertEquals(context.getString(R.string.import_backup_no_cardio_weeks), result.errorMessage)
        assertNull(result.metadata)
    }

    // ----- Helpers -----

    /** One closed session of a day of the week under test. Without [seconds], only its weights. */
    private data class Ride(
        val day: Long,
        val routine: Long,
        val seconds: Int?,
        val isIntervals: Boolean = false,
        val isAdded: Boolean = false,
    )

    /** A fresh install in the middle of a test, for those that go through several cases. */
    private fun restart() {
        tearDown()
        setUp()
    }

    private suspend fun fixUpTo(date: LocalDate) = CardioWeekWriter(db.cardioDao()).fixUpTo(date)

    private suspend fun ride(ride: Ride) {
        val session = sessions.startSession(ride.routine)
        moveTo(session, monday.plusDays(ride.day))
        if (ride.isAdded) cardio.addToSession(session, BIKE_ID)
        if (ride.seconds != null) pedal(session, ride.seconds, ride.isIntervals)
        close(session)
    }

    private fun moveTo(session: Long, date: LocalDate) {
        db.openHelper.writableDatabase.execSQL("UPDATE session SET date = '$date' WHERE id = $session")
    }

    private suspend fun evolution(today: LocalDate): List<CardioWeekMinutes> = CardioWeekRule.evolution(
        plans = cardio.observeWeekPlans().first(),
        done = cardio.observeDone().first(),
        today = today,
    )

    private suspend fun week(start: LocalDate): CardioWeekMinutes? =
        evolution(start).firstOrNull { it.weekStart == start }

    /** Minutes planned for a week, whether or not it has any bicycle done. */
    private suspend fun planned(start: LocalDate): Int =
        cardio.observeWeekPlans().first().single { it.weekStart == start }
            .routines.sumOf { it.dayCount * it.plannedSeconds } / 60

    /** What the metrics of the weights read, and every table behind the rest of them. */
    private suspend fun weightFigures(): List<Any> {
        val metrics = MetricsRepositoryImpl(
            sessionDao = db.sessionDao(),
            exerciseSetDao = db.exerciseSetDao(),
            sessionExerciseDao = db.sessionExerciseDao(),
            profileDao = db.profileDao(),
            routineDao = db.routineDao(),
        )
        val ids = longs("SELECT id FROM session ORDER BY id")
        val since = thisWeek.toString()
        return listOf(
            metrics.getSessionsCompletedInWeek(monday.toString(), monday.plusDays(6).toString()),
            metrics.getRirValuesByRoutine(1L, sessionLimit = 6),
            metrics.getClassificationCounts(since),
            metrics.getPairSessionRanges(since),
            metrics.getTonnageDataBySessionIds(ids),
            metrics.getSetDistributionBySessionIds(ids),
        ) + WEIGHT_TABLES.map { dump(db, it) }
    }

    /** Closes [times] sessions of routine 1 with its bicycle done to the end. */
    private suspend fun complete(times: Int) {
        repeat(times) {
            val session = sessions.startSession(1L)
            pedal(session, cardio.observeSessionCardio(session).first()!!.prescription.plannedSeconds)
            close(session)
        }
    }

    private suspend fun createRoutine(): Long {
        routines().createRoutine("Push Extra", MovementCategory.PUSH)
        return longs("SELECT MAX(id) FROM routine_version").single()
    }

    private fun routines() = RoutineRepositoryImpl(
        routineDao = db.routineDao(),
        routineVersionDao = db.routineVersionDao(),
        routineCurrentVersionDao = db.routineCurrentVersionDao(),
        rotationStateDao = db.rotationStateDao(),
        sessionDao = db.sessionDao(),
        database = db,
        cardioDao = db.cardioDao(),
        currentDateProvider = CurrentDateProvider(),
    )

    private fun weekDays() = WeekDayRepositoryImpl(
        weekDayDao = db.weekDayDao(),
        dailyRoutineOverrideDao = db.dailyRoutineOverrideDao(),
        routineDao = db.routineDao(),
        routineVersionDao = db.routineVersionDao(),
        routineCurrentVersionDao = db.routineCurrentVersionDao(),
        planAssignmentDao = db.planAssignmentDao(),
        database = db,
        cardioDao = db.cardioDao(),
        currentDateProvider = CurrentDateProvider(),
    )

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
        const val BIKE_ID = ExerciseCatalog.STATIONARY_BIKE_ID

        /** Everything the closing of a session writes and every statistic of the weights reads. */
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
