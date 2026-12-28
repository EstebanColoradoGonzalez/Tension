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
import com.estebancoloradogonzalez.tension.data.repository.PlanRepositoryImpl
import com.estebancoloradogonzalez.tension.data.repository.RoutineRepositoryImpl
import com.estebancoloradogonzalez.tension.data.repository.SessionRepositoryImpl
import com.estebancoloradogonzalez.tension.domain.model.CardioRecord
import com.estebancoloradogonzalez.tension.domain.model.CardioSettlement
import com.estebancoloradogonzalez.tension.domain.model.CardioStage
import com.estebancoloradogonzalez.tension.domain.model.CardioType
import com.estebancoloradogonzalez.tension.domain.model.ClockReading
import com.estebancoloradogonzalez.tension.domain.model.MovementCategory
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
 * The bicycle to the measure of the executant, on a real database (HU-57).
 *
 * The values of the selector are a pure rule covered on the JVM. What this test watches is what
 * only the database can say: that a custom time survives the stages, what each session copies,
 * which bicycles count, and that neither the weights nor the backup are affected.
 */
@RunWith(AndroidJUnit4::class)
class BicycleMyWayTest {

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

    // ----- CA-57.01, CA-57.02 (QA-02) -----

    @Test
    fun given_a_custom_time_when_the_stages_change_then_only_the_other_routines_grow() = runBlocking {
        listOf(3_600, 600).forEach { custom ->
            // Given
            restart()
            cardio.setCustomTime(1L, custom)
            complete(5)

            // When
            val timesAtEachCount = listOf(5, 6, 10).map { count ->
                complete(count - completed())
                planned(1L) to planned(4L)
            }

            // Then
            assertEquals(listOf(custom to 900, custom to 1_200, custom to 1_200), timesAtEachCount)
            assertTrue(cardio.observePlanCardio(1L).first()!!.isCustomTime)
        }
    }

    // ----- CA-57.03, CA-57.04 (QA-03, QA-04) -----

    @Test
    fun given_the_adaptation_when_the_second_routine_has_a_custom_time_then_its_session_takes_it() = runBlocking {
        // Given
        complete(3)

        // When
        cardio.setCustomTime(2L, 600)
        val session = sessions.startSession(2L)

        // Then
        assertEquals(600, planned(2L))
        assertEquals(600, cardio.observeSessionCardio(session).first()?.prescription?.plannedSeconds)

        // When
        sessions.discardSession(session)
        cardio.resetToAutomaticTime(2L)
        val afterwards = sessions.startSession(2L)

        // Then — «Desde ritmo completo» again
        assertEquals(false, cardio.observePlanCardio(2L).first()?.isAvailable)
        assertNull(cardio.observeSessionCardio(afterwards).first())
    }

    @Test
    fun given_a_custom_time_when_going_back_then_the_time_is_that_of_the_current_stage() = runBlocking {
        // Given
        val expected = mapOf(3 to 900, 10 to 1_200)

        // When
        val actual = expected.keys.associateWith { count ->
            complete(count - completed())
            cardio.setCustomTime(1L, 2_400)
            assertTrue(cardio.observePlanCardio(1L).first()!!.canReturnToAutomatic)
            cardio.resetToAutomaticTime(1L)
            planned(1L)
        }

        // Then
        assertEquals(expected, actual)
        assertFalse(cardio.observePlanCardio(1L).first()!!.isCustomTime)
    }

    // ----- CA-57.05, CA-57.11 (QA-05, QA-13) -----

    @Test
    fun given_a_routine_of_each_category_when_assigning_the_bicycle_then_it_starts_with_15_of_its_own() = runBlocking {
        MovementCategory.STRENGTH.forEach { category ->
            // Given
            val routine = createRoutine("Extra $category", category)
            assertEquals(listOf(BIKE_ID), cardio.observeAssignableCardio(routine).first().map { it.exerciseId })

            // When
            cardio.assignToRoutine(routine, BIKE_ID)

            // Then
            val assigned = cardio.observePlanCardio(routine).first()!!
            assertEquals(CardioType.ZONE_2, assigned.prescription.type)
            assertEquals(900, assigned.prescription.plannedSeconds)
            assertFalse(assigned.prescription.isOptional)
            assertTrue(assigned.isCustomTime)
            assertFalse(assigned.canReturnToAutomatic)
            assertTrue(cardio.observeAssignableCardio(routine).first().isEmpty())
            assertTrue(runCatching { cardio.resetToAutomaticTime(routine) }.isFailure)
            assertTrue(runCatching { cardio.assignToRoutine(routine, BIKE_ID) }.isFailure)
        }
    }

    // ----- CA-57.06, CA-57.11 (QA-06, QA-07, QA-13) -----

    @Test
    fun given_the_second_routine_in_adaptation_when_adding_the_bicycle_then_only_the_session_has_it() = runBlocking {
        // Given
        val planBefore = dump(db, "plan_cardio")
        val session = sessions.startSession(2L)
        assertEquals(listOf(BIKE_ID), cardio.observeAddableCardio(session).first().map { it.exerciseId })

        // When
        cardio.addToSession(session, BIKE_ID)

        // Then
        val added = cardio.observeSessionCardio(session).first()!!
        assertEquals(CardioType.ZONE_2, added.prescription.type)
        assertEquals(900, added.prescription.plannedSeconds)
        assertTrue(added.isSessionOnly)
        assertTrue(cardio.observeAddableCardio(session).first().isEmpty())
        assertTrue(runCatching { cardio.addToSession(session, BIKE_ID) }.isFailure)
        assertEquals(planBefore, dump(db, "plan_cardio"))
    }

    @Test
    fun given_each_state_of_the_bicycle_when_removing_it_then_only_the_untouched_one_goes() = runBlocking {
        // Given
        val session = sessions.startSession(2L)
        cardio.addToSession(session, BIKE_ID)

        // When
        cardio.removeFromSession(session)

        // Then
        assertNull(cardio.observeSessionCardio(session).first())

        // When
        cardio.addToSession(session, BIKE_ID)
        cardio.startCountdown(session)
        val whileRunning = runCatching { cardio.removeFromSession(session) }
        now = now.copy(elapsedMs = now.elapsedMs + 480_000L)
        cardio.saveElapsed(session, 480)
        val afterwards = runCatching { cardio.removeFromSession(session) }

        // Then
        assertTrue(whileRunning.isFailure)
        assertTrue(afterwards.isFailure)
        assertEquals(480, cardio.getRecord(session)?.performedSeconds)
    }

    @Test
    fun given_the_bicycle_of_the_plan_when_removing_it_from_the_session_then_it_is_rejected() = runBlocking {
        // Given
        val session = sessions.startSession(1L)

        // When
        val result = runCatching { cardio.removeFromSession(session) }

        // Then
        assertTrue(result.isFailure)
        assertTrue(cardio.observeAddableCardio(session).first().isEmpty())
    }

    // ----- CA-57.07 (QA-08) -----

    @Test
    fun given_a_record_when_the_bicycle_leaves_the_plan_then_the_record_stays_and_it_can_return() = runBlocking {
        // Given
        val past = train(1L, 900)

        // When
        cardio.removeFromRoutine(1L)
        val next = sessions.startSession(1L)

        // Then
        assertNull(cardio.observePlanCardio(1L).first())
        assertNull(cardio.observeSessionCardio(next).first())
        assertEquals(CardioRecord(BICYCLE, CardioType.ZONE_2, 900, 900), cardio.getRecord(past))

        // When
        cardio.assignToRoutine(1L, BIKE_ID)

        // Then
        assertEquals(900, planned(1L))
        assertTrue(cardio.observePlanCardio(1L).first()!!.isCustomTime)
    }

    // ----- CA-57.08, CA-57.10 (QA-09, QA-12) -----

    @Test
    fun given_each_bicycle_completed_when_closing_then_only_those_of_the_plan_and_not_optional_count() = runBlocking {
        // Given
        val extra = createRoutine("Push Extra", MovementCategory.PUSH, withBenchPress = true)
        cardio.assignToRoutine(extra, BIKE_ID)
        cardio.setCustomTime(1L, 1_800)
        cardio.setCustomTime(3L, 1_200)

        // When
        val custom = countAfter { train(1L, 1_800) }
        val assigned = countAfter { train(extra, 900) }
        val onlyToday = countAfter { trainWithBicycleOfToday() }
        val optional = countAfter { train(3L, 1_200) }

        // Then
        assertEquals(listOf(1, 1, 0, 0), listOf(custom, assigned, onlyToday, optional))
        val third = cardio.observePlanCardio(3L).first()!!
        assertTrue(third.isCustomTime)
        assertTrue(third.prescription.isOptional)
        assertEquals(1_200, third.prescription.plannedSeconds)
    }

    // ----- CA-57.09 (QA-10, QA-11) -----

    @Test
    fun given_ten_completed_when_the_time_is_custom_then_the_intervals_wait_for_the_automatic_one() = runBlocking {
        // Given
        complete(10)
        cardio.setCustomTime(1L, 3_600)

        // When
        val withCustomTime = offersIntervals(1L)
        cardio.resetToAutomaticTime(1L)
        val withAutomaticTime = offersIntervals(1L)

        // Then
        assertFalse(withCustomTime)
        assertTrue(withAutomaticTime)
    }

    @Test
    fun given_the_tenth_completed_when_the_first_routine_has_no_intervals_then_they_are_not_announced() = runBlocking {
        // Given
        val changes = listOf<Pair<CardioStage?, suspend () -> Unit>>(
            CardioStage.FULL_PACE_WITH_INTERVALS to { },
            null to { cardio.setCustomTime(1L, 3_600) },
            null to { cardio.removeFromRoutine(1L) },
        )

        changes.forEach { (expected, change) ->
            restart()
            complete(9)
            change()

            // When
            val tenth = train(4L, 1_200)

            // Then
            assertEquals(10, completed())
            assertEquals(expected, cardio.getStageReached(tenth))
        }
    }

    // ----- CA-57.12 (QA-14) -----

    @Test
    fun given_a_new_weight_exercise_when_assigned_then_the_bicycle_is_still_apart_and_no_alternative() = runBlocking {
        // Given
        val plan = planRepository()
        val offered = plan.getAvailableExercisesForVersion(1L).first()

        // When
        plan.assignExercise(1L, PRESS_FRANCES, 3, "8-12", EquipmentCatalog.MANCUERNA)

        // Then
        assertFalse(offered.any { it.id == BIKE_ID })
        assertEquals(PRESS_FRANCES, plan.getVersionDetail(1L).first()!!.exercises.last().exerciseId)
        assertEquals(900, planned(1L))
        assertEquals(0L, longs("SELECT COUNT(*) FROM plan_assignment WHERE exercise_id = $BIKE_ID").single())
    }

    @Test
    fun given_the_bicycle_added_when_withdrawing_a_weight_then_it_is_still_not_allowed() = runBlocking {
        // Given
        val session = sessions.startSession(2L)
        cardio.addToSession(session, BIKE_ID)
        val weight = sessions.getSessionExercises(session).first().first()

        // When
        val result = runCatching { sessions.withdrawFromSession(weight.sessionExerciseId) }
        val asWeight = runCatching { sessions.addExerciseToSession(session, BIKE_ID) }

        // Then
        assertTrue(result.isFailure)
        assertTrue(asWeight.isFailure)
        assertEquals(0, sessions.getSessionAdjustment(session).first().addedCount)
    }

    // ----- CA-57.13 (QA-15) -----

    @Test
    fun given_the_same_weights_when_the_bicycle_is_mine_then_every_figure_is_identical() = runBlocking {
        // Given
        val variants = listOf<Pair<Long, suspend () -> suspend (Long) -> Unit>>(
            1L to {
                cardio.setCustomTime(1L, 3_600)
                val notDone: suspend (Long) -> Unit = { }
                notDone
            },
            1L to {
                cardio.removeFromRoutine(1L)
                cardio.assignToRoutine(1L, BIKE_ID)
                val done: suspend (Long) -> Unit = { pedal(it, 900) }
                done
            },
            2L to {
                val added: suspend (Long) -> Unit = { cardio.addToSession(it, BIKE_ID) }
                added
            },
        )

        variants.forEach { (routine, prepare) ->
            restart()
            val ride = prepare()
            val withBicycle = backupOf(db).exportToJson()
            cardio.removeFromRoutine(routine)
            val withoutBicycle = backupOf(db).exportToJson()

            // When
            val actual = weightsAfter(withBicycle, routine, ride)
            val expected = weightsAfter(withoutBicycle, routine) { }

            // Then
            assertEquals(expected, actual)
        }
    }

    // ----- CA-57.14 (QA-16) -----

    @Test
    fun given_a_session_started_when_the_plan_changes_then_the_session_keeps_its_bicycle() = runBlocking {
        // Given
        val session = sessions.startSession(1L)

        // When
        cardio.setCustomTime(1L, 1_800)
        val afterEditing = cardio.observeSessionCardio(session).first()?.prescription?.plannedSeconds
        cardio.removeFromRoutine(1L)
        val afterRemoving = cardio.observeSessionCardio(session).first()?.prescription?.plannedSeconds

        // Then
        assertEquals(900, afterEditing)
        assertEquals(900, afterRemoving)
    }

    // ----- CA-57.15 (QA-17) -----

    @Test
    fun given_one_hour_when_the_time_is_up_then_60_of_60_are_recorded() = runBlocking {
        // Given
        cardio.setCustomTime(1L, 3_600)

        // When
        val session = train(1L, 3_600)

        // Then
        assertEquals(CardioRecord(BICYCLE, CardioType.ZONE_2, 3_600, 3_600), cardio.getRecord(session))
    }

    // ----- CA-57.16 (QA-18) -----

    @Test
    fun given_a_modified_plan_when_restored_on_a_fresh_install_then_it_is_exactly_the_same() = runBlocking {
        // Given
        val extra = createRoutine("Push Extra", MovementCategory.PUSH)
        cardio.setCustomTime(1L, 3_600)
        cardio.removeFromRoutine(4L)
        cardio.assignToRoutine(extra, BIKE_ID)
        trainWithBicycleOfToday()
        val backup = backupOf(db).exportToJson()
        val freshDb = newDatabase()

        try {
            // When
            backupOf(freshDb).importFromJson(backup)

            // Then
            val restored = cardioRepositoryOf(freshDb)
            assertEquals(3_600, restored.observePlanCardio(1L).first()?.prescription?.plannedSeconds)
            assertNull(restored.observePlanCardio(4L).first())
            assertEquals(false, restored.observePlanCardio(extra).first()?.canReturnToAutomatic)
            assertEquals(0, restored.observeCompletedCount().first())
            listOf("plan_cardio", "session_cardio").forEach { assertEquals(dump(db, it), dump(freshDb, it)) }
        } finally {
            freshDb.close()
        }
    }

    // ----- Helpers -----

    /** A fresh install in the middle of a test, for those that go through several cases. */
    private fun restart() {
        tearDown()
        setUp()
    }

    private suspend fun planned(routine: Long): Int? =
        cardio.observePlanCardio(routine).first()?.forNextSession?.plannedSeconds

    private suspend fun countAfter(training: suspend () -> Unit): Int {
        val before = completed()
        training()
        return completed() - before
    }

    /** Routine 2 in the adaptation has no bicycle of its own. */
    private suspend fun trainWithBicycleOfToday() {
        val session = sessions.startSession(2L)
        cardio.addToSession(session, BIKE_ID)
        pedal(session, 900)
        close(session)
    }

    private suspend fun createRoutine(
        name: String,
        category: MovementCategory,
        withBenchPress: Boolean = false,
    ): Long {
        RoutineRepositoryImpl(
            routineDao = db.routineDao(),
            routineVersionDao = db.routineVersionDao(),
            routineCurrentVersionDao = db.routineCurrentVersionDao(),
            rotationStateDao = db.rotationStateDao(),
            sessionDao = db.sessionDao(),
            database = db,
            cardioDao = db.cardioDao(),
            currentDateProvider = CurrentDateProvider(),
        ).createRoutine(name, category)
        val version = longs("SELECT MAX(id) FROM routine_version").single()
        if (withBenchPress) {
            planRepository().assignExercise(version, PRESS_DE_BANCA, 3, "8-12", EquipmentCatalog.MANCUERNA)
        }
        return version
    }

    private fun planRepository() = PlanRepositoryImpl(
        planAssignmentDao = db.planAssignmentDao(),
        routineVersionDao = db.routineVersionDao(),
        routineDao = db.routineDao(),
        exerciseDao = db.exerciseDao(),
    )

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
        const val BIKE_ID = ExerciseCatalog.STATIONARY_BIKE_ID
        const val PRESS_DE_BANCA = 19L
        const val PRESS_FRANCES = 31L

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
