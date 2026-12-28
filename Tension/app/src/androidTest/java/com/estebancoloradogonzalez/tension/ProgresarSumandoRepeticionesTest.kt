package com.estebancoloradogonzalez.tension

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.estebancoloradogonzalez.tension.data.local.database.TensionDatabase
import com.estebancoloradogonzalez.tension.data.local.seed.EquipmentCatalog
import com.estebancoloradogonzalez.tension.data.local.seed.PrepopulateCallback
import com.estebancoloradogonzalez.tension.data.repository.SessionRepositoryImpl
import com.estebancoloradogonzalez.tension.domain.model.ExercisePairKey
import com.estebancoloradogonzalez.tension.domain.model.ProgressionClassification
import com.estebancoloradogonzalez.tension.domain.model.ProgressionDifficulty
import com.estebancoloradogonzalez.tension.domain.model.SetSaveResult
import com.estebancoloradogonzalez.tension.domain.model.WeightUnit
import com.estebancoloradogonzalez.tension.domain.rules.PlateauThresholdRule
import com.estebancoloradogonzalez.tension.domain.rules.SetRangeNotice
import com.estebancoloradogonzalez.tension.domain.util.CurrentDateProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Progressing is adding reps, over a real database (HU-53).
 *
 * The single reading lives in `HypertrophyRangeRule.readSession` and is covered on the JVM
 * with the tables of `qa.md`. This test watches what no pure rule reaches:
 *
 * - that the close **persists** the pair's classification, streak and `weight_raised`, and
 *   takes the previous session **of the pair** and the planned sets of the slot;
 * - that the plateau counter emits the alert at N with its headline, and that the alert
 *   resolves itself when the counter resets;
 * - that the counting queries treat «Primera sesión» and «Peso ajustado» as neutral;
 * - that the 12-reps notice reads the working weight of the pair's previous session;
 * - that the history and the detail carry the pair's classification with its «n de 4».
 */
@RunWith(AndroidJUnit4::class)
class ProgresarSumandoRepeticionesTest {

    private lateinit var db: TensionDatabase
    private lateinit var repository: SessionRepositoryImpl

    /** «Press de Banca Plano», in Push with 3 planned sets. */
    private val flatBenchPress = 19L
    private val dumbbell = EquipmentCatalog.MANCUERNA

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

    // ----- CA-53.01, CA-53.03, CA-53.13: persisted classification and streak (QA-03, QA-06) -----

    @Test
    fun given_a_first_session_and_consolidations_when_closing_then_the_pair_persists_class_and_streak() =
        runBlocking {
            val s0 = closeSession(60.0, 12, 12, 12)
            assertEquals("FIRST_SESSION", pairClassification(s0))
            assertEquals(0L, pairStreak(s0))

            val s1 = closeSession(60.0, 12, 12, 12)
            assertEquals("CONSOLIDATION", pairClassification(s1))
            assertEquals(1L, pairStreak(s1))

            val s2 = closeSession(60.0, 13, 12, 12)
            assertEquals(2L, pairStreak(s2))

            val s3 = closeSession(60.0, 12, 12, 11)
            assertEquals("NO_PROGRESS", pairClassification(s3))
            assertEquals(0L, pairStreak(s3))
            assertEquals(0L, readLong(pairSql("top_range_streak")))
        }

    @Test
    fun given_fewer_sets_than_planned_when_closing_then_the_session_never_consolidates() = runBlocking {
        // QA-24: 2 of 3 sets with 12
        closeSession(60.0, 12, 12, 12)

        val incomplete = closeSession(60.0, 12, 12)

        assertEquals("NO_PROGRESS", pairClassification(incomplete))
        assertEquals(0L, pairStreak(incomplete))
    }

    // ----- CA-53.05, CA-53.06, CA-53.11: raise and weight adjusted (QA-09, QA-10, QA-18) -----

    @Test
    fun given_a_lower_working_weight_when_closing_then_it_is_weight_adjusted_and_the_new_baseline() =
        runBlocking {
            closeSession(45.0, 12, 11, 10)

            val adjusted = closeSession(40.0, 11, 10, 9)
            assertEquals("WEIGHT_ADJUSTED", pairClassification(adjusted))
            assertEquals(0L, readLong(pairSql("sessions_without_progression")))

            // The next one is compared against 40 kg, not 45 kg
            val next = closeSession(40.0, 11, 10, 10)
            assertEquals("PROGRESSION", pairClassification(next))
        }

    @Test
    fun given_a_raise_or_an_adjustment_when_closing_then_the_pair_is_left_out_of_the_tonnage_drop() =
        runBlocking {
            closeSession(60.0, 12, 11, 10)
            val raised = closeSession(65.0, 9, 8, 8)
            assertEquals("PROGRESSION", pairClassification(raised))
            assertEquals(1L, readLong(closeSql(raised, "weight_raised")))

            val adjusted = closeSession(55.0, 9, 8, 8)
            assertEquals(0L, readLong(closeSql(adjusted, "weight_raised")))

            val unchanged = closeSession(55.0, 9, 8, 8)
            assertEquals(0L, readLong(closeSql(unchanged, "weight_raised")))

            val pair = ExercisePairKey(exerciseId = flatBenchPress, equipmentTypeId = dumbbell)
            val dao = db.sessionExerciseProgressionDao()
            assertEquals(listOf(pair), dao.getWeightChangedPairsBySessionIds(listOf(raised)))
            assertEquals(listOf(pair), dao.getWeightChangedPairsBySessionIds(listOf(adjusted)))
            assertEquals(emptyList<ExercisePairKey>(), dao.getWeightChangedPairsBySessionIds(listOf(unchanged)))
        }

    @Test
    fun given_a_raise_when_closing_then_the_prefill_is_the_last_weight_and_never_a_proposal() = runBlocking {
        // HU-54, CA-54.07: no weight is proposed; the field shows the last one registered
        closeSession(60.0, 12, 11, 10)

        closeSession(62.5, 9, 8, 8)

        val session = openSession()
        assertEquals(
            62.5,
            repository.getPrefilledLoadForPair(sessionExerciseOf(session), dumbbell)?.weightKg!!,
            0.001,
        )
    }

    // ----- CA-53.07, CA-53.08: plateau at N, with its headline (QA-12, QA-14, QA-15) -----

    @Test
    fun given_n_sessions_without_progress_when_closing_then_the_plateau_alert_is_emitted_and_resolves_itself() =
        runBlocking {
            val n = effectiveThreshold()
            closeSession(60.0, 12, 11, 10)
            repeat(n - 1) { closeSession(60.0, 12, 11, 10) }
            assertEquals(0L, activePlateauAlerts())

            closeSession(60.0, 12, 11, 10)

            assertEquals(1L, activePlateauAlerts())
            assertEquals(
                "Llevas $n sesiones con 60 kg sin sumar repeticiones en ninguna serie",
                readText(
                    "SELECT message FROM alert WHERE type = 'PLATEAU' AND is_active = 1 " +
                        "AND exercise_id = $flatBenchPress",
                ),
            )

            // A set that gains reps resets the counter and the alert resolves itself
            closeSession(60.0, 12, 11, 11)

            assertEquals(0L, activePlateauAlerts())
            assertEquals(0L, readLong(pairSql("sessions_without_progression")))
        }

    // ----- CA-53.10, CA-53.12: sessions with advance, neutral ones out (QA-16, QA-17, QA-20) -----

    @Test
    fun given_neutral_sessions_when_counting_advance_then_they_enter_neither_numerator_nor_denominator() =
        runBlocking {
            closeSession(60.0, 12, 10, 10) // First session — neutral
            closeSession(60.0, 12, 10, 10) // No progress
            closeSession(60.0, 12, 11, 10) // Progression
            closeSession(55.0, 12, 12, 12) // Weight adjusted — neutral
            closeSession(55.0, 12, 12, 12) // Consolidation 1 of 4
            closeSession(55.0, 12, 12, 12) // Consolidation 2 of 4

            val count = db.sessionExerciseDao().getClassificationCountsByPeriod("2000-01-01")
                .single { it.exerciseId == flatBenchPress }

            assertEquals(3, count.positiveCount)
            assertEquals(4, count.totalCount)
        }

    // ----- CA-53.14: notice at 12 reps with the previous working weight (QA-22) -----

    @Test
    fun given_the_previous_working_weight_when_registering_12_reps_then_the_notice_depends_on_the_weight() =
        runBlocking {
            val first = openSession()
            assertEquals(SetRangeNotice.TwelveReps(null), register(first, 60.0, 12))
            repository.closeSession(first)

            closeSession(60.0, 12, 12, 12) // Consolidation 1 of 4

            val session = openSession()
            assertEquals(SetRangeNotice.TwelveReps(2), register(session, 60.0, 12))
            assertEquals(SetRangeNotice.TwelveReps(1), register(session, 62.5, 13))
            assertEquals(SetRangeNotice.TwelveReps(null), register(session, 55.0, 12))
            assertNull(register(session, 60.0, 11))
        }

    // ----- CA-53.13: history and detail with the pair's classification (QA-21) -----

    @Test
    fun given_a_consolidation_when_reading_history_and_detail_then_they_carry_the_pair_class_and_its_n() =
        runBlocking {
            closeSession(60.0, 12, 12, 12)
            val consolidated = closeSession(60.0, 12, 12, 12)

            val entry = repository.getExerciseHistory(flatBenchPress).entries.first()
            assertEquals(ProgressionClassification.CONSOLIDATION, entry.classification)
            assertEquals(1, entry.consolidationStreak)

            val detail = repository.getSessionDetail(consolidated).exercises
                .single { it.exerciseId == flatBenchPress }
            assertEquals(ProgressionClassification.CONSOLIDATION, detail.classification)
            assertEquals(1, detail.consolidationStreak)
        }

    // ----- Helpers -----

    private suspend fun openSession(): Long = repository.startSession(
        readLong(
            "SELECT rv.id FROM routine_version rv WHERE rv.routine_id = 1 " +
                "AND rv.version_number = COALESCE((SELECT current_version_number " +
                "FROM routine_current_version WHERE routine_id = 1), 1)",
        )!!,
    )

    private suspend fun register(
        sessionId: Long,
        weightKg: Double,
        reps: Int,
    ): SetRangeNotice? =
        when (
            val result = repository.registerSet(
                sessionExerciseOf(sessionId),
                weightKg,
                reps,
                1,
                WeightUnit.KG,
                dumbbell,
            )
        ) {
            is SetSaveResult.Saved -> result.notice
            is SetSaveResult.Rejected -> error("Rejected by HU-54: ${result.violation}")
        }

    /** A Push session with «Press de Banca Plano» at the given weight and reps. */
    private suspend fun closeSession(weightKg: Double, vararg reps: Int): Long {
        val sessionId = openSession()
        reps.forEach { register(sessionId, weightKg, it) }
        repository.closeSession(sessionId)
        return sessionId
    }

    private fun effectiveThreshold(): Int = PlateauThresholdRule.effectiveThreshold(
        PlateauThresholdRule.DEFAULT_BASE_THRESHOLD,
        ProgressionDifficulty.fromCode(
            readText("SELECT progression_difficulty FROM exercise WHERE id = $flatBenchPress"),
        ),
    )

    private fun activePlateauAlerts(): Long = readLong(
        "SELECT COUNT(*) FROM alert WHERE type = 'PLATEAU' AND is_active = 1 " +
            "AND exercise_id = $flatBenchPress",
    )!!

    private fun sessionExerciseOf(sessionId: Long): Long = readLong(
        "SELECT id FROM session_exercise WHERE session_id = $sessionId AND exercise_id = $flatBenchPress",
    )!!

    private fun closeSql(sessionId: Long, column: String) =
        "SELECT sep.$column FROM session_exercise_progression sep " +
            "WHERE sep.session_exercise_id = ${sessionExerciseOf(sessionId)} " +
            "AND sep.equipment_type_id = $dumbbell"

    private fun pairClassification(sessionId: Long): String? =
        readText(closeSql(sessionId, "progression_classification"))

    private fun pairStreak(sessionId: Long): Long? = readLong(closeSql(sessionId, "top_range_streak"))

    private fun pairSql(column: String) =
        "SELECT $column FROM exercise_progression " +
            "WHERE exercise_id = $flatBenchPress AND equipment_type_id = $dumbbell"

    private fun readLong(sql: String): Long? =
        db.openHelper.readableDatabase.query(sql).use { c ->
            if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else null
        }

    private fun readText(sql: String): String? =
        db.openHelper.readableDatabase.query(sql).use { c ->
            if (c.moveToFirst() && !c.isNull(0)) c.getString(0) else null
        }
}
