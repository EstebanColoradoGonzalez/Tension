package com.estebancoloradogonzalez.tension

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.estebancoloradogonzalez.tension.data.local.database.TensionDatabase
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Correcting the weight in the moment, on a real database (HU-54).
 *
 * The rules live in `WeightCorrectionRule` and `HypertrophyRangeRule` and are covered on the JVM.
 * What this test watches is what no pure rule reaches:
 *
 * - that the raise indication **is persisted** at 2 de 2 and is not lost until it is fulfilled;
 * - that `registerSet` and `correctSet` **write nothing** when the set breaks a restriction;
 * - that the close reads the lowering as «Peso ajustado» and fulfils the indication;
 * - that the session list shows the last weight and the indication of the pair the set form
 *   prefills.
 */
@RunWith(AndroidJUnit4::class)
class CorrectWeightInTheMomentTest {

    private lateinit var db: TensionDatabase
    private lateinit var repository: SessionRepositoryImpl

    /** «Press de Banca Plano» in Push (routine 1), suggested with Mancuerna. */
    private val flatBenchPress = 19L

    /** «Jalón al Pecho», dual slot of Pull (routine 2) with «Dominadas» as its alternative. */
    private val latPulldown = 25L
    private val pullUps = 35L

    private val dumbbell = EquipmentCatalog.MANCUERNA
    private val bar = EquipmentCatalog.BARRA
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

    // ----- CA-54.01, CA-54.03, CA-54.07, CA-54.14 (QA-01, QA-02, QA-05, QA-06, QA-14, QA-24) -----

    @Test
    fun given_two_sessions_that_count_when_the_next_sessions_come_then_the_raise_is_pending_until_fulfilled() =
        runBlocking {
            // Given — two sessions with 12 in the first set with 60 kg
            repeat(2) { closeBench(dumbbell, 60.0, 12, 12, 12) }
            assertEquals(1L, pairLong("raise_pending", flatBenchPress, dumbbell))
            assertEquals(60.0, pairDouble("mastered_weight_kg", flatBenchPress, dumbbell)!!, 0.001)

            // A session with the bar is free and does not touch the dumbbell's indication (QA-24)
            closeBench(bar, 40.0, 10, 10)
            assertEquals(1L, pairLong("raise_pending", flatBenchPress, dumbbell))

            // The list shows the last weight of the dumbbell — the plan's implement — and M5 (QA-01)
            val session = openPush()
            val shown = benchInList(session)
            assertEquals(60.0, shown.lastWeightKg!!, 0.001)
            assertEquals(RangeSignal.Increase(2), shown.rangeSignal)

            // When — the first set keeps the mastered weight (QA-05)
            val rejected = register(benchOf(session), dumbbell, 60.0, 12)

            // Then — nothing is written
            assertEquals(SetSaveResult.Rejected(SetLoadViolation.RaiseRequired(60.0)), rejected)
            assertEquals(0L, setsOf(benchOf(session)))

            // When — above the mastered weight, and back to it in the next sets (QA-06)
            assertTrue(register(benchOf(session), dumbbell, 62.5, 10) is SetSaveResult.Saved)
            assertTrue(register(benchOf(session), dumbbell, 60.0, 10) is SetSaveResult.Saved)

            // Then — the list no longer indicates the raise and shows the last weight (QA-14)
            val after = benchInList(session)
            assertNull(after.rangeSignal)
            assertEquals(60.0, after.lastWeightKg!!, 0.001)

            // And the close clears it
            repository.closeSession(session)
            assertEquals(0L, pairLong("raise_pending", flatBenchPress, dumbbell))
        }

    // ----- CA-54.04 – CA-54.08 (QA-07, QA-08, QA-09, QA-12) -----

    @Test
    fun given_set_1_under_8_when_set_2_does_not_lower_then_it_is_rejected_and_the_session_is_weight_adjusted() =
        runBlocking {
            // Given — last session 22.5 kg with 10 · 9 · 9
            closeBench(dumbbell, 22.5, 10, 9, 9)
            val session = openPush()
            val se = benchOf(session)

            // When — set 1 with 25 kg x 7: saved, with the warning (QA-07)
            val first = register(se, dumbbell, 25.0, 7)
            assertEquals(SetSaveResult.Saved(SetRangeNotice.LowerNextSet), first)

            // Then — the form of set 2 opens with M1 and 25 kg, ready to lower it (CA-54.04)
            val info = repository.getRegisterSetInfo(se)!!
            assertEquals(SetRangeNotice.LowerNextSet, info.previousSetNotice)
            assertEquals(25.0, info.lastWeightKg!!, 0.001)

            // When — set 2 with the same weight (QA-08), then lower (QA-09), then set 3 free
            assertEquals(
                SetSaveResult.Rejected(SetLoadViolation.LowerRequired(25.0)),
                register(se, dumbbell, 25.0, 8),
            )
            assertEquals(SetSaveResult.Saved(), register(se, dumbbell, 22.5, 9))
            assertEquals(SetSaveResult.Saved(), register(se, dumbbell, 25.0, 6))
            assertEquals(3L, setsOf(se))
            repository.closeSession(session)

            // Then — «Peso ajustado», streak 0, and no comparison with the session before (QA-12)
            assertEquals(
                "WEIGHT_ADJUSTED",
                text("SELECT progression_classification FROM session_exercise WHERE id = $se"),
            )
            assertEquals(0L, pairLong("top_range_streak", flatBenchPress, dumbbell))
        }

    // ----- CA-54.11 (QA-17, QA-18) -----

    @Test
    fun given_the_correction_of_the_last_set_when_it_breaks_a_restriction_then_nothing_is_written() =
        runBlocking {
            // Given — a pending raise over 60 kg
            repeat(2) { closeBench(dumbbell, 60.0, 12, 12, 12) }
            val session = openPush()
            val se = benchOf(session)
            register(se, dumbbell, 62.5, 10)
            val setId = repository.getCorrectableSet(se)!!.setId

            // When — corrected to the mastered weight, then above it
            val rejected = correct(se, setId, 60.0, 10)
            val saved = correct(se, setId, 61.0, 10)

            // Then
            assertEquals(SetSaveResult.Rejected(SetLoadViolation.RaiseRequired(60.0)), rejected)
            assertEquals(SetSaveResult.Saved(), saved)
            assertEquals(61.0, double("SELECT weight_kg FROM exercise_set WHERE id = $setId")!!, 0.001)
        }

    @Test
    fun given_set_1_corrected_to_8_when_set_2_keeps_the_weight_then_it_is_saved() = runBlocking {
        // Given — QA-18: set 1 with 25 kg x 7
        closeBench(dumbbell, 22.5, 10, 9, 9)
        val session = openPush()
        val se = benchOf(session)
        register(se, dumbbell, 25.0, 7)

        // When — corrected to 8 reps before set 2
        correct(se, repository.getCorrectableSet(se)!!.setId, 25.0, 8)

        // Then — no warning and no lowering
        assertNull(repository.getRegisterSetInfo(se)!!.previousSetNotice)
        assertEquals(SetSaveResult.Saved(), register(se, dumbbell, 25.0, 8))
    }

    @Test
    fun given_set_2_after_a_short_set_1_when_corrected_to_the_same_weight_then_it_is_rejected() = runBlocking {
        // Given — QA-17 row 2
        closeBench(dumbbell, 22.5, 10, 9, 9)
        val session = openPush()
        val se = benchOf(session)
        register(se, dumbbell, 25.0, 7)
        register(se, dumbbell, 22.5, 9)

        // When / Then
        val setId = repository.getCorrectableSet(se)!!.setId
        assertEquals(SetSaveResult.Rejected(SetLoadViolation.LowerRequired(25.0)), correct(se, setId, 25.0, 9))
        assertEquals(SetSaveResult.Saved(), correct(se, setId, 24.0, 9))
    }

    // ----- CA-54.12 (QA-20, QA-21, QA-22) -----

    @Test
    fun given_pull_ups_at_2_de_2_when_ballast_is_added_then_the_raise_is_fulfilled_and_the_streak_restarts() =
        runBlocking {
            // Given — two sessions with 12 in the first set with Barra Fija, without ballast
            repeat(2) { closePullUps(pullUpBar, 0.0, 12, 12, 12) }
            assertEquals(1L, pairLong("raise_pending", pullUps, pullUpBar))

            val session = openPullUps()
            val se = pullUpsOf(session)
            assertEquals(RangeSignal.AddExtraWeight(2), pullUpsInList(session).rangeSignal)

            // When — the bar without ballast is rejected; with ballast first, it is free
            assertEquals(SetSaveResult.Rejected(SetLoadViolation.BallastRequired), register(se, pullUpBar, 0.0, 12))
            assertEquals(SetSaveResult.Saved(), register(se, addedWeight, 5.0, 9))
            assertTrue(register(se, pullUpBar, 0.0, 10) is SetSaveResult.Saved)
            repository.closeSession(session)

            // Then — fulfilled, and the streak of the pair without ballast is back to 0
            assertEquals(0L, pairLong("raise_pending", pullUps, pullUpBar))
            assertEquals(0L, pairLong("top_range_streak", pullUps, pullUpBar))
        }

    @Test
    fun given_the_assisted_machine_at_2_de_2_when_closing_then_there_is_no_indication_nor_block() =
        runBlocking {
            // Given / When — QA-22
            repeat(2) { closePullUps(assistedMachine, 0.0, 12, 12, 12) }

            // Then
            assertEquals(0L, pairLong("raise_pending", pullUps, assistedMachine))
            val session = openPullUps()
            assertEquals(SetSaveResult.Saved(), register(pullUpsOf(session), assistedMachine, 0.0, 13))
        }

    // ----- Helpers -----

    private suspend fun openRoutine(routineId: Int): Long = repository.startSession(
        long(
            "SELECT rv.id FROM routine_version rv WHERE rv.routine_id = $routineId " +
                "AND rv.version_number = COALESCE((SELECT current_version_number " +
                "FROM routine_current_version WHERE routine_id = $routineId), 1)",
        )!!,
    )

    private suspend fun openPush(): Long = openRoutine(1)

    private suspend fun openPullUps(): Long {
        val session = openRoutine(2)
        val slot = long("SELECT id FROM session_exercise WHERE session_id = $session AND exercise_id = $latPulldown")!!
        repository.switchAlternativeInSession(slot, pullUps)
        return session
    }

    private fun benchOf(session: Long): Long =
        long("SELECT id FROM session_exercise WHERE session_id = $session AND exercise_id = $flatBenchPress")!!

    private fun pullUpsOf(session: Long): Long =
        long("SELECT id FROM session_exercise WHERE session_id = $session AND exercise_id = $pullUps")!!

    private suspend fun benchInList(session: Long) =
        repository.getSessionExercises(session).first().single { it.exerciseId == flatBenchPress }

    private suspend fun pullUpsInList(session: Long) =
        repository.getSessionExercises(session).first().single { it.exerciseId == pullUps }

    private suspend fun register(
        se: Long,
        equipment: Long,
        weightKg: Double,
        reps: Int,
    ) =
        repository.registerSet(se, weightKg, reps, 1, WeightUnit.KG, equipment)

    private suspend fun correct(
        se: Long,
        setId: Long,
        weightKg: Double,
        reps: Int,
    ) =
        repository.correctSet(se, setId, weightKg, reps, 1, WeightUnit.KG)

    private suspend fun closeBench(
        equipment: Long,
        weightKg: Double,
        vararg reps: Int,
    ) {
        val session = openPush()
        reps.forEach { register(benchOf(session), equipment, weightKg, it) }
        repository.closeSession(session)
    }

    private suspend fun closePullUps(
        equipment: Long,
        weightKg: Double,
        vararg reps: Int,
    ) {
        val session = openPullUps()
        reps.forEach { register(pullUpsOf(session), equipment, weightKg, it) }
        repository.closeSession(session)
    }

    private fun setsOf(se: Long): Long = long("SELECT COUNT(*) FROM exercise_set WHERE session_exercise_id = $se")!!

    private fun pairSql(
        column: String,
        exerciseId: Long,
        equipment: Long,
    ) =
        "SELECT $column FROM exercise_progression WHERE exercise_id = $exerciseId AND equipment_type_id = $equipment"

    private fun pairLong(
        column: String,
        exerciseId: Long,
        equipment: Long,
    ): Long? =
        long(pairSql(column, exerciseId, equipment))

    private fun pairDouble(
        column: String,
        exerciseId: Long,
        equipment: Long,
    ): Double? =
        double(pairSql(column, exerciseId, equipment))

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
