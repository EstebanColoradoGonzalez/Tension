package com.estebancoloradogonzalez.tension

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.estebancoloradogonzalez.tension.data.local.database.TensionDatabase
import com.estebancoloradogonzalez.tension.data.local.seed.EquipmentCatalog
import com.estebancoloradogonzalez.tension.data.local.seed.PrepopulateCallback
import com.estebancoloradogonzalez.tension.data.repository.PlanRepositoryImpl
import com.estebancoloradogonzalez.tension.data.repository.SessionRepositoryImpl
import com.estebancoloradogonzalez.tension.domain.model.WeightUnit
import com.estebancoloradogonzalez.tension.domain.util.CurrentDateProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The default plan of HU-59 on a freshly seeded database: the rope of the Pull-Over with its own
 * history, and the two leg exercises that now appear twice a week with a single one.
 */
@RunWith(AndroidJUnit4::class)
class MyRealDefaultPlanTest {

    private lateinit var db: TensionDatabase
    private lateinit var sessions: SessionRepositoryImpl
    private lateinit var plan: PlanRepositoryImpl

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, TensionDatabase::class.java)
            .addCallback(PrepopulateCallback())
            .build()
        // The profile creates this row, and a test database has no profile.
        db.openHelper.writableDatabase.execSQL(
            "INSERT OR IGNORE INTO rotation_state (id, microcycle_position, microcycle_count) VALUES (1, 1, 0)",
        )
        sessions = SessionRepositoryImpl(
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
        plan = PlanRepositoryImpl(
            planAssignmentDao = db.planAssignmentDao(),
            routineVersionDao = db.routineVersionDao(),
            routineDao = db.routineDao(),
            exerciseDao = db.exerciseDao(),
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    // ----- CA-59.03, CA-59.04 (QA-02) -----

    @Test
    fun given_tuesday_when_opening_the_pull_over_then_the_rope_is_preselected_among_five() = runBlocking {
        // Given
        val session = sessions.startSession(TUESDAY)
        val pullOver = sessionExerciseOf(session, PULL_OVER)

        // When
        val info = sessions.getRegisterSetInfo(pullOver)!!

        // Then
        assertEquals(
            listOf("Máquina de Pull-Over", "Polea", "Polea con Cuerda", "Barra", "Mancuerna"),
            info.equipmentOptions.map { it.name },
        )
        assertEquals(ROPE, info.preselectedEquipmentTypeId)
        assertEquals(3, info.totalSets)
    }

    @Test
    fun given_the_preselected_rope_when_saving_60_lb_then_the_set_keeps_both() = runBlocking {
        // Given
        val session = sessions.startSession(TUESDAY)
        val pullOver = sessionExerciseOf(session, PULL_OVER)
        val preselected = sessions.getRegisterSetInfo(pullOver)!!.preselectedEquipmentTypeId

        // When
        sessions.registerSet(pullOver, SIXTY_LB, 10, 1, WeightUnit.LB, preselected)

        // Then
        val set = db.exerciseSetDao().getSetsForSessionExercise(pullOver).single()
        assertEquals("Polea con Cuerda", set.equipmentTypeName)
        assertEquals(SIXTY_LB, set.weightKg, DELTA)
        assertEquals(WeightUnit.LB.name, set.captureUnit)
    }

    // ----- CA-59.05 (QA-03) -----

    @Test
    fun given_80_lb_with_the_bar_when_training_60_lb_with_the_rope_then_it_is_a_first_session() = runBlocking {
        // Given
        train(TUESDAY, PULL_OVER, BAR_GRIP, EIGHTY_LB, listOf(10, 9, 8))
        val barBefore = progressionOf(PULL_OVER, BAR_GRIP)

        // When
        val withRope = train(TUESDAY, PULL_OVER, ROPE, SIXTY_LB, listOf(10, 9, 8))

        // Then
        assertEquals("FIRST_SESSION", classificationOf(withRope, PULL_OVER))
        assertNotNull(barBefore)
        assertEquals(barBefore, progressionOf(PULL_OVER, BAR_GRIP))
        assertEquals(listOf(BAR_GRIP, ROPE), db.exerciseOneRmDao().getAll().first().map { it.equipmentTypeId })
    }

    @Test
    fun given_both_grips_trained_when_opening_the_form_then_each_one_prefills_its_own_weight() = runBlocking {
        // Given
        train(TUESDAY, PULL_OVER, BAR_GRIP, EIGHTY_LB, listOf(10, 9, 8))
        train(TUESDAY, PULL_OVER, ROPE, SIXTY_LB, listOf(10, 9, 8))
        val pullOver = sessionExerciseOf(sessions.startSession(TUESDAY), PULL_OVER)

        // When
        val bar = sessions.getPrefilledLoadForPair(pullOver, BAR_GRIP)
        val rope = sessions.getPrefilledLoadForPair(pullOver, ROPE)

        // Then
        assertEquals(EIGHTY_LB, bar!!.weightKg!!, DELTA)
        assertEquals(SIXTY_LB, rope!!.weightKg!!, DELTA)
    }

    // ----- CA-59.07 (QA-05) -----

    @Test
    fun given_three_sets_on_wednesday_when_doing_two_on_saturday_then_the_common_ones_progress() = runBlocking {
        // Given
        train(WEDNESDAY, QUAD_EXTENSION, LEG_MACHINE, 40.0, listOf(10, 9, 8))

        // When
        val saturday = sessions.startSession(SATURDAY)
        val info = sessions.getRegisterSetInfo(sessionExerciseOf(saturday, QUAD_EXTENSION))!!
        registerAndClose(saturday, QUAD_EXTENSION, LEG_MACHINE, 40.0, listOf(11, 9))

        // Then
        assertEquals(2, info.totalSets)
        assertEquals(40.0, info.lastWeightKg!!, DELTA)
        assertEquals("PROGRESSION", classificationOf(saturday, QUAD_EXTENSION))
        assertEquals(1, countOfProgressions(QUAD_EXTENSION))
    }

    @Test
    fun given_two_sets_on_wednesday_when_doing_three_on_saturday_then_the_common_ones_progress() = runBlocking {
        // Given
        train(WEDNESDAY, SEATED_CURL, LEG_MACHINE, 30.0, listOf(10, 9))

        // When
        val saturday = sessions.startSession(SATURDAY)
        val info = sessions.getRegisterSetInfo(sessionExerciseOf(saturday, SEATED_CURL))!!
        registerAndClose(saturday, SEATED_CURL, LEG_MACHINE, 30.0, listOf(11, 9, 8))

        // Then
        assertEquals(3, info.totalSets)
        assertEquals(30.0, info.lastWeightKg!!, DELTA)
        assertEquals("PROGRESSION", classificationOf(saturday, SEATED_CURL))
        assertEquals(1, countOfProgressions(SEATED_CURL))
    }

    // ----- RN-3 (QA-06) -----

    @Test
    fun given_the_new_positions_when_editing_them_then_only_their_routine_changes() = runBlocking {
        // Given
        val quadOnWednesday = setsOf(WEDNESDAY, QUAD_EXTENSION)

        // When
        plan.updatePlanAssignment(WEDNESDAY, SEATED_CURL, 3, "8-12")
        plan.unassignExercise(SATURDAY, QUAD_EXTENSION)

        // Then
        assertEquals(3, setsOf(WEDNESDAY, SEATED_CURL))
        assertEquals(null, setsOf(SATURDAY, QUAD_EXTENSION))
        assertEquals(quadOnWednesday, setsOf(WEDNESDAY, QUAD_EXTENSION))
    }

    // ----- Helpers -----

    private suspend fun train(
        routine: Long,
        exercise: Long,
        equipment: Long,
        weightKg: Double,
        reps: List<Int>,
    ): Long {
        val session = sessions.startSession(routine)
        registerAndClose(session, exercise, equipment, weightKg, reps)
        return session
    }

    private suspend fun registerAndClose(
        session: Long,
        exercise: Long,
        equipment: Long,
        weightKg: Double,
        reps: List<Int>,
    ) {
        val sessionExercise = sessionExerciseOf(session, exercise)
        reps.forEach { sessions.registerSet(sessionExercise, weightKg, it, 1, WeightUnit.KG, equipment) }
        sessions.closeSession(session)
    }

    private suspend fun sessionExerciseOf(session: Long, exercise: Long): Long =
        sessions.getSessionExercises(session).first().single { it.exerciseId == exercise }.sessionExerciseId

    private suspend fun progressionOf(exercise: Long, equipment: Long) =
        db.exerciseProgressionDao().getByPair(exercise, equipment)

    private suspend fun setsOf(routine: Long, exercise: Long): Int? =
        db.planAssignmentDao().getByRoutineVersionId(routine).first().find { it.exerciseId == exercise }?.sets

    private fun classificationOf(session: Long, exercise: Long): String? = db.query(
        "SELECT progression_classification FROM session_exercise " +
            "WHERE session_id = $session AND exercise_id = $exercise",
        null,
    ).use { if (it.moveToFirst()) it.getString(0) else null }

    private fun countOfProgressions(exercise: Long): Int = db.query(
        "SELECT COUNT(*) FROM exercise_progression WHERE exercise_id = $exercise",
        null,
    ).use { if (it.moveToFirst()) it.getInt(0) else -1 }

    private companion object {
        const val TUESDAY = 2L
        const val WEDNESDAY = 3L
        const val SATURDAY = 6L

        const val SEATED_CURL = 6L
        const val QUAD_EXTENSION = 11L
        const val PULL_OVER = 29L

        const val BAR_GRIP = EquipmentCatalog.POLEA
        const val ROPE = EquipmentCatalog.CABLE_WITH_ROPE
        const val LEG_MACHINE = EquipmentCatalog.MAQUINA_FLEXO_EXTENSION

        const val SIXTY_LB = 27.2155
        const val EIGHTY_LB = 36.2874
        const val DELTA = 0.01
    }
}
