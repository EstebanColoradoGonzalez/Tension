package com.estebancoloradogonzalez.tension

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.estebancoloradogonzalez.tension.data.local.database.TensionDatabase
import com.estebancoloradogonzalez.tension.data.local.entity.SessionEntity
import com.estebancoloradogonzalez.tension.data.local.entity.SessionExerciseEntity
import com.estebancoloradogonzalez.tension.data.local.seed.EquipmentCatalog
import com.estebancoloradogonzalez.tension.data.local.seed.PrepopulateCallback
import com.estebancoloradogonzalez.tension.data.repository.SessionRepositoryImpl
import com.estebancoloradogonzalez.tension.domain.model.SetSaveResult
import com.estebancoloradogonzalez.tension.domain.model.WeightUnit
import com.estebancoloradogonzalez.tension.domain.rules.RangeSignal
import com.estebancoloradogonzalez.tension.domain.rules.SetLoadViolation
import com.estebancoloradogonzalez.tension.domain.rules.SetRangeNotice
import com.estebancoloradogonzalez.tension.domain.util.CurrentDateProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Raising the weight by the first set, on a real database (HU-60).
 *
 * The rule lives in `HypertrophyRangeRule` and is covered on the JVM. This test watches what no
 * pure rule reaches: what each close persists and the next session reads back — the count, the
 * baseline after a mandatory lowering, the pending raise —, the sets the notice looks at, and
 * the pairs the volume comparison leaves out.
 */
@RunWith(AndroidJUnit4::class)
class RaiseByFirstSetTest {

    private lateinit var db: TensionDatabase
    private lateinit var repository: SessionRepositoryImpl

    private val flatBenchPress = 19L
    private val lateralRaise by lazy { long("SELECT id FROM exercise WHERE name = 'Elevación Lateral'")!! }
    private val pullUps = 35L

    private val dumbbell = EquipmentCatalog.MANCUERNA
    private val cable = EquipmentCatalog.POLEA
    private val pullUpBar = EquipmentCatalog.BARRA_FIJA
    private val addedWeight = EquipmentCatalog.PESO_ANADIDO
    private val assistedMachine = EquipmentCatalog.MAQUINA_DOMINADAS_ASISTIDAS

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

        // Creating the profile creates `rotation_state`; a test database never does.
        db.openHelper.writableDatabase.execSQL(
            "INSERT OR IGNORE INTO rotation_state (id, microcycle_position, microcycle_count) " +
                "VALUES (1, 1, 0)",
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    // ----- CA-60.02, CA-60.04 (QA-02, QA-04) -----

    @Test
    fun given_two_sessions_with_12_in_the_first_set_when_the_third_starts_then_the_raise_is_mandatory() =
        runBlocking {
            // Given — the first session of the pair already counts
            val first = bench("20x12 20x10 20x9")
            assertClose(first, dumbbell, "FIRST_SESSION", 1)
            val second = bench("20x12 20x9 20x9")
            assertClose(second, dumbbell, "CONSOLIDATION", 2)

            // When
            val third = open(flatBenchPress)
            val shown = repository.getSessionExercises(sessionOf(third)).first().single()
            val rejected = register(third, dumbbell, 20.0, 12)
            val saved = register(third, dumbbell, 22.5, 9)

            // Then
            assertEquals(RangeSignal.Increase(2), shown.rangeSignal)
            assertEquals(SetSaveResult.Rejected(SetLoadViolation.RaiseRequired(20.0)), rejected)
            assertEquals(SetSaveResult.Saved(), saved)
            assertNull(repository.getSessionExercises(sessionOf(third)).first().single().rangeSignal)
            close(third)
            assertClose(third, dumbbell, "PROGRESSION", 0)
            assertEquals(0L, pair("raise_pending", flatBenchPress, dumbbell))
        }

    // ----- CA-60.08 (QA-07) -----

    @Test
    fun given_a_voluntary_drop_when_closing_then_it_counts_with_the_first_weight_and_keeps_the_last_prefilled() =
        runBlocking {
            // Given
            bench("20x11 20x10 20x9")
            bench("20x12 20x9 20x8")

            // When
            val dropped = bench("20x12 17.5x10 17.5x9")

            // Then
            assertClose(dropped, dumbbell, "CONSOLIDATION", 2)
            val next = open(flatBenchPress)
            assertEquals(17.5, repository.getPrefilledLoadForPair(next, dumbbell)!!.weightKg!!, 0.001)
            assertEquals(
                SetSaveResult.Rejected(SetLoadViolation.RaiseRequired(20.0)),
                register(next, dumbbell, 20.0, 12),
            )
        }

    @Test
    fun given_less_volume_by_a_voluntary_drop_when_the_microcycle_closes_then_there_is_no_volume_alert() =
        runBlocking {
            // Given — a full microcycle with the same weight in every set
            val cycle = long("SELECT COUNT(*) FROM routine")!!.toInt()
            repeat(cycle) { bench("20x11 20x10 20x9") }

            // When — another one with much less volume, because the weight was lowered
            repeat(cycle) { bench("20x10 10x8 10x8") }

            // Then
            assertEquals(0L, volumeAlerts())
        }

    @Test
    fun given_less_volume_with_the_same_weight_when_the_microcycle_closes_then_the_volume_alert_stays() =
        runBlocking {
            // Given
            val cycle = long("SELECT COUNT(*) FROM routine")!!.toInt()
            repeat(cycle) { bench("20x11 20x10 20x9") }

            // When — the same drop in volume, now by reps
            repeat(cycle) { bench("20x10 20x4 20x4") }

            // Then
            assertEquals(true, volumeAlerts() > 0)
        }

    // ----- CA-60.09 (QA-08) -----

    @Test
    fun given_the_mandatory_lowering_when_the_next_session_closes_then_its_baseline_is_the_last_weight() =
        runBlocking {
            // Given
            bench("20x11 20x10 20x9")
            val lowered = bench("25x7 22.5x12 22.5x10")
            assertClose(lowered, dumbbell, "WEIGHT_ADJUSTED", 0)

            // When
            val next = bench("22.5x12 22.5x10 22.5x9")

            // Then
            assertClose(next, dumbbell, "CONSOLIDATION", 1)
        }

    // ----- CA-60.10 (QA-09) -----

    @Test
    fun given_days_with_different_sets_when_both_reach_12_first_then_they_add_to_the_same_count() = runBlocking {
        // Given
        bench("20x11 20x10 20x9")

        // When — Monday plans 2 sets and only the first is done; Thursday plans 3
        val monday = train(flatBenchPress, dumbbell, "20x12", prescribedSets = 2)
        val thursday = train(flatBenchPress, dumbbell, "20x12 20x9 20x8", prescribedSets = 3)

        // Then
        assertClose(monday, dumbbell, "CONSOLIDATION", 1)
        assertClose(thursday, dumbbell, "CONSOLIDATION", 2)
    }

    // ----- CA-60.03, CA-60.11 (QA-03, QA-10) -----

    @Test
    fun given_the_first_set_when_corrected_around_12_then_the_notice_and_the_count_follow_it() = runBlocking {
        // Given
        bench("20x11 20x10 20x9")
        val session = open(flatBenchPress)
        val counts = SetRangeNotice.SessionCounts(1)
        assertEquals(SetSaveResult.Saved(counts), register(session, dumbbell, 20.0, 12))
        val setId = repository.getCorrectableSet(session)!!.setId

        // When
        repository.correctSet(session, setId, 20.0, 11, 1, WeightUnit.KG)
        val noticeWith11 = repository.getRegisterSetInfo(session)!!.previousSetNotice
        repository.correctSet(session, setId, 20.0, 12, 1, WeightUnit.KG)
        val noticeWith12 = repository.getRegisterSetInfo(session)!!.previousSetNotice
        val secondSet = register(session, dumbbell, 20.0, 12)
        close(session)

        // Then — it goes away with 11, it is back with 12, and the second set says nothing
        assertNull(noticeWith11)
        assertEquals(counts, noticeWith12)
        assertEquals(SetSaveResult.Saved(), secondSet)
        assertClose(session, dumbbell, "CONSOLIDATION", 1)
    }

    // ----- CA-60.12 (QA-11) -----

    @Test
    fun given_two_implements_in_a_session_when_closing_then_each_one_counts_by_its_own_first_set() = runBlocking {
        // Given
        train(lateralRaise, dumbbell, "12x11 12x10")
        train(lateralRaise, cable, "8x11 8x10")
        val session = open(lateralRaise)
        val counts = SetSaveResult.Saved(SetRangeNotice.SessionCounts(1))

        // When
        assertEquals(counts, register(session, dumbbell, 12.0, 12))
        assertEquals(counts, register(session, cable, 8.0, 12))
        assertEquals(SetSaveResult.Saved(), register(session, cable, 8.0, 9))
        close(session)

        // Then
        assertClose(session, dumbbell, "CONSOLIDATION", 1)
        assertClose(session, cable, "CONSOLIDATION", 1)
        assertEquals(12.0, double(pairSql("top_range_weight_kg", lateralRaise, dumbbell))!!, 0.001)
        assertEquals(8.0, double(pairSql("top_range_weight_kg", lateralRaise, cable))!!, 0.001)
    }

    // ----- CA-60.13 (QA-12) -----

    @Test
    fun given_pull_ups_at_2_de_2_when_ballast_comes_first_then_the_raise_is_fulfilled_without_a_false_notice() =
        runBlocking {
            // Given
            train(pullUps, pullUpBar, "0x12 0x9 0x8")
            val second = open(pullUps)
            assertEquals(
                SetSaveResult.Saved(SetRangeNotice.RaiseNextSession(addBallast = true)),
                register(second, pullUpBar, 0.0, 12),
            )
            close(second)
            val third = open(pullUps)

            // When
            val withoutBallast = register(third, pullUpBar, 0.0, 12)
            register(third, addedWeight, 5.0, 9)
            val afterBallast = register(third, pullUpBar, 0.0, 12)
            close(third)

            // Then — the ballast was already added: nothing announces it again
            assertEquals(SetSaveResult.Rejected(SetLoadViolation.BallastRequired), withoutBallast)
            assertEquals(SetSaveResult.Saved(), afterBallast)
            assertEquals(0L, pair("raise_pending", pullUps, pullUpBar))
            assertEquals(0L, pair("top_range_streak", pullUps, pullUpBar))
        }

    @Test
    fun given_the_assisted_machine_when_two_sessions_count_then_only_the_classification_changes() = runBlocking {
        // Given
        train(pullUps, assistedMachine, "0x11 0x9 0x8")

        // When
        val first = train(pullUps, assistedMachine, "0x12 0x9 0x8")
        val second = train(pullUps, assistedMachine, "0x12 0x9 0x8")

        // Then
        assertClose(first, assistedMachine, "CONSOLIDATION", 1)
        assertClose(second, assistedMachine, "CONSOLIDATION", 2)
        assertEquals(0L, pair("raise_pending", pullUps, assistedMachine))
        assertEquals(SetSaveResult.Saved(), register(open(pullUps), assistedMachine, 0.0, 12))
    }

    // ----- CA-60.14, RN-5 (QA-13) -----

    @Test
    fun given_exercises_outside_the_range_when_closing_then_they_keep_their_class_and_have_no_count() = runBlocking {
        val outside = listOf("is_isometric" to lateralRaise, "is_to_technical_failure" to flatBenchPress)
        outside.forEach { (flag, exercise) ->
            // Given — the catalog has no exercise of either kind: the executant marks it
            db.openHelper.writableDatabase.execSQL("UPDATE exercise SET $flag = 1 WHERE id = $exercise")
            val equipment = dumbbell
            train(exercise, equipment, "10x12 10x12")

            // When
            val session = open(exercise)
            val saved = register(session, equipment, 10.0, 13)
            register(session, equipment, 10.0, 13)
            close(session)

            // Then
            assertEquals(flag, SetSaveResult.Saved(), saved)
            assertEquals(flag, "POSITIVE_PROGRESSION", text(closeSql("progression_classification", session, equipment)))
            assertNull(flag, long(closeSql("top_range_streak", session, equipment)))
            assertEquals(flag, 0L, pair("raise_pending", exercise, equipment))
        }
    }

    @Test
    fun given_another_rir_or_slot_when_closing_then_the_count_is_the_same() = runBlocking {
        // Given
        listOf(0 to 1, 2 to 1, 1 to 7).forEach { (rir, slot) ->
            bench("20x11 20x10 20x9")

            // When
            val session = open(flatBenchPress, slot = slot)
            listOf(12, 9, 8).forEach { register(session, dumbbell, 20.0, it, rir) }
            close(session)

            // Then
            assertClose(session, dumbbell, "CONSOLIDATION", 1)
        }
    }

    @Test
    fun given_ten_sessions_without_progress_when_one_consolidates_then_the_stagnation_resolves() = runBlocking {
        // Given — low progression difficulty: the threshold is 10
        db.openHelper.writableDatabase.execSQL(
            "UPDATE exercise SET progression_difficulty = 'LOW' WHERE id = $flatBenchPress",
        )
        val stalled = "20x11 17.5x10 17.5x9"
        bench(stalled)
        repeat(9) { bench(stalled) }
        assertNull(stagnationHeadline())

        // When
        bench(stalled)

        // Then — it names the working weight, the one of the first set (RN-3)
        assertEquals(
            "Llevas 10 sesiones con 20 kg sin sumar repeticiones en ninguna serie",
            stagnationHeadline(),
        )

        // When
        bench("20x12 17.5x10 17.5x9")

        // Then
        assertNull(stagnationHeadline())
    }

    // ----- Helpers -----

    /** Opens a session with one exercise and returns its session exercise. */
    private suspend fun open(
        exerciseId: Long,
        slot: Int = 1,
        prescribedSets: Int = 3,
    ): Long {
        val sessionId = db.sessionDao().insert(SessionEntity(routineVersionId = 1L, date = "2027-01-01"))
        db.sessionExerciseDao().insertAll(
            listOf(
                SessionExerciseEntity(
                    sessionId = sessionId,
                    exerciseId = exerciseId,
                    slot = slot,
                    prescribedSets = prescribedSets,
                ),
            ),
        )
        return long("SELECT id FROM session_exercise WHERE session_id = $sessionId")!!
    }

    private suspend fun register(
        sessionExercise: Long,
        equipment: Long,
        weightKg: Double,
        reps: Int,
        rir: Int = 1,
    ): SetSaveResult =
        repository.registerSet(sessionExercise, weightKg, reps, rir, WeightUnit.KG, equipment)

    private suspend fun close(sessionExercise: Long) = repository.closeSession(sessionOf(sessionExercise))

    /** Closes a session with the [sets] written as `"20x12 17.5x10"` and returns its session exercise. */
    private suspend fun train(
        exerciseId: Long,
        equipment: Long,
        sets: String,
        prescribedSets: Int = 3,
    ): Long {
        val sessionExercise = open(exerciseId, prescribedSets = prescribedSets)
        sets.split(" ").forEach { set ->
            val (weight, reps) = set.split("x")
            val result = register(sessionExercise, equipment, weight.toDouble(), reps.toInt())
            check(result is SetSaveResult.Saved) { "$set was rejected: $result" }
        }
        close(sessionExercise)
        return sessionExercise
    }

    private suspend fun bench(sets: String): Long = train(flatBenchPress, dumbbell, sets)

    private fun sessionOf(sessionExercise: Long): Long =
        long("SELECT session_id FROM session_exercise WHERE id = $sessionExercise")!!

    private fun assertClose(
        sessionExercise: Long,
        equipment: Long,
        classification: String,
        count: Long,
    ) {
        assertEquals(classification, text(closeSql("progression_classification", sessionExercise, equipment)))
        assertEquals(count, long(closeSql("top_range_streak", sessionExercise, equipment)))
    }

    private fun closeSql(
        column: String,
        sessionExercise: Long,
        equipment: Long,
    ) =
        "SELECT $column FROM session_exercise_progression " +
            "WHERE session_exercise_id = $sessionExercise AND equipment_type_id = $equipment"

    private fun pairSql(
        column: String,
        exerciseId: Long,
        equipment: Long,
    ) =
        "SELECT $column FROM exercise_progression WHERE exercise_id = $exerciseId AND equipment_type_id = $equipment"

    private fun pair(
        column: String,
        exerciseId: Long,
        equipment: Long,
    ): Long? =
        long(pairSql(column, exerciseId, equipment))

    private fun volumeAlerts(): Long =
        long("SELECT COUNT(*) FROM alert WHERE type = 'TONNAGE_DROP' AND is_active = 1")!!

    private fun stagnationHeadline(): String? =
        text("SELECT message FROM alert WHERE type = 'PLATEAU' AND is_active = 1 AND exercise_id = $flatBenchPress")

    private fun long(sql: String): Long? =
        db.openHelper.readableDatabase.query(sql).use { c ->
            if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else null
        }

    private fun double(sql: String): Double? =
        db.openHelper.readableDatabase.query(sql).use { c ->
            if (c.moveToFirst() && !c.isNull(0)) c.getDouble(0) else null
        }

    private fun text(sql: String): String? =
        db.openHelper.readableDatabase.query(sql).use { c ->
            if (c.moveToFirst() && !c.isNull(0)) c.getString(0) else null
        }
}
