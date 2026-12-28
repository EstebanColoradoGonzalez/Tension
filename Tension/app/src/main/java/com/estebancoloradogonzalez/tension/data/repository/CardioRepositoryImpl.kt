package com.estebancoloradogonzalez.tension.data.repository

import androidx.room.withTransaction
import com.estebancoloradogonzalez.tension.data.local.dao.CardioDao
import com.estebancoloradogonzalez.tension.data.local.dao.CardioExerciseDto
import com.estebancoloradogonzalez.tension.data.local.dao.CardioWeekRoutineDto
import com.estebancoloradogonzalez.tension.data.local.dao.PlanCardioDto
import com.estebancoloradogonzalez.tension.data.local.dao.ProfileDao
import com.estebancoloradogonzalez.tension.data.local.dao.SessionCardioDto
import com.estebancoloradogonzalez.tension.data.local.dao.toTimes
import com.estebancoloradogonzalez.tension.data.local.database.TensionDatabase
import com.estebancoloradogonzalez.tension.data.local.entity.CardioCountdownEntity
import com.estebancoloradogonzalez.tension.data.local.entity.PlanCardioEntity
import com.estebancoloradogonzalez.tension.data.local.entity.SessionCardioEntity
import com.estebancoloradogonzalez.tension.domain.model.CardioDone
import com.estebancoloradogonzalez.tension.domain.model.CardioExercise
import com.estebancoloradogonzalez.tension.domain.model.CardioPrescription
import com.estebancoloradogonzalez.tension.domain.model.CardioRecord
import com.estebancoloradogonzalez.tension.domain.model.CardioSettlement
import com.estebancoloradogonzalez.tension.domain.model.CardioStage
import com.estebancoloradogonzalez.tension.domain.model.CardioType
import com.estebancoloradogonzalez.tension.domain.model.CardioWeekPlan
import com.estebancoloradogonzalez.tension.domain.model.CardioWeekRoutine
import com.estebancoloradogonzalez.tension.domain.model.ClockReading
import com.estebancoloradogonzalez.tension.domain.model.PlanCardio
import com.estebancoloradogonzalez.tension.domain.model.SessionCardio
import com.estebancoloradogonzalez.tension.domain.repository.CardioRepository
import com.estebancoloradogonzalez.tension.domain.rules.CardioCountdownRule
import com.estebancoloradogonzalez.tension.domain.rules.CardioStageRule
import com.estebancoloradogonzalez.tension.domain.rules.CountdownStatus
import com.estebancoloradogonzalez.tension.domain.rules.CustomCardioTimeRule
import com.estebancoloradogonzalez.tension.domain.rules.IntervalsRule
import com.estebancoloradogonzalez.tension.domain.util.CurrentDateProvider
import com.estebancoloradogonzalez.tension.domain.util.MonotonicClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Every write re-reads the countdown inside its own transaction: the service that ends it, the
 * screen that stops it and the start of the application may coincide, and only one can win.
 */
@Singleton
class CardioRepositoryImpl @Inject constructor(
    private val cardioDao: CardioDao,
    private val profileDao: ProfileDao,
    private val database: TensionDatabase,
    private val clock: MonotonicClock,
    private val currentDateProvider: CurrentDateProvider,
) : CardioRepository {

    private val cardioWeekWriter = CardioWeekWriter(cardioDao)

    override fun observePlanCardio(routineVersionId: Long): Flow<PlanCardio?> = combine(
        cardioDao.observePlanCardio(routineVersionId),
        observeCompletedCount(),
    ) { cardio, completed -> cardio?.toDomain(CardioStageRule.stageOf(completed)) }
        .distinctUntilChanged()

    override suspend fun setCustomTime(routineVersionId: Long, seconds: Int) {
        changingPlan {
            check(cardioDao.updateCustomSeconds(routineVersionId, seconds) == 1) { NO_PLAN_CARDIO }
        }
    }

    override suspend fun resetToAutomaticTime(routineVersionId: Long) {
        changingPlan {
            val cardio = cardioDao.observePlanCardio(routineVersionId).first()
            checkNotNull(cardio) { NO_PLAN_CARDIO }
            checkNotNull(cardio.fullPaceSeconds) { "The bicycle has no automatic time to go back to" }
            cardioDao.updateCustomSeconds(routineVersionId, null)
        }
    }

    override fun observeAssignableCardio(routineVersionId: Long): Flow<List<CardioExercise>> =
        cardioDao.observeAssignableCardio(routineVersionId).map { list -> list.map { it.toDomain() } }

    override suspend fun assignToRoutine(routineVersionId: Long, exerciseId: Long) {
        changingPlan {
            check(cardioDao.observePlanCardio(routineVersionId).first() == null) {
                "The routine already has a bicycle"
            }
            cardioDao.insertPlanCardio(
                PlanCardioEntity(
                    routineVersionId = routineVersionId,
                    exerciseId = exerciseId,
                    cardioType = CustomCardioTimeRule.DEFAULT_TYPE.name,
                    adaptationSeconds = null,
                    fullPaceSeconds = null,
                    customSeconds = CustomCardioTimeRule.toSeconds(CustomCardioTimeRule.DEFAULT_MINUTES),
                ),
            )
        }
    }

    override suspend fun removeFromRoutine(routineVersionId: Long) {
        changingPlan { cardioDao.deletePlanCardio(routineVersionId) }
    }

    override fun observeAddableCardio(sessionId: Long): Flow<List<CardioExercise>> =
        cardioDao.observeAddableCardio(sessionId).map { list -> list.map { it.toDomain() } }

    override suspend fun addToSession(sessionId: Long, exerciseId: Long) {
        inTransaction {
            check(cardioDao.isSessionInProgress(sessionId)) { "Cannot adjust a session that is not in progress" }
            check(cardioDao.getCardioOfActiveSession() == null) { "The session already has a bicycle" }
            cardioDao.insertSessionCardio(
                SessionCardioEntity(
                    sessionId = sessionId,
                    exerciseId = exerciseId,
                    cardioType = CustomCardioTimeRule.DEFAULT_TYPE.name,
                    plannedSeconds = CustomCardioTimeRule.toSeconds(CustomCardioTimeRule.DEFAULT_MINUTES),
                    isSessionOnly = 1,
                ),
            )
        }
    }

    override suspend fun removeFromSession(sessionId: Long) {
        inTransaction {
            val cardio = cardioDao.getCardioOfActiveSession()?.toDomain()
            check(cardio?.sessionId == sessionId && cardio.canRemove) {
                "The bicycle cannot be removed from the session"
            }
            cardioDao.deleteSessionCardio(sessionId)
        }
    }

    override fun observeCompletedCount(): Flow<Int> =
        cardioDao.observeCompletedCount(IntervalsRule.TOTAL_SECONDS).distinctUntilChanged()

    override suspend fun getStageReached(sessionId: Long): CardioStage? = withContext(Dispatchers.IO) {
        val reached = CardioStageRule.stageReached(
            completedBefore = completedUpTo(sessionId - 1),
            completedAfter = completedUpTo(sessionId),
        )
        reached.takeUnless { it == CardioStage.FULL_PACE_WITH_INTERVALS && !cardioDao.doesPlanOfferIntervals() }
    }

    override suspend fun fixWeek() {
        inTransaction { cardioWeekWriter.fixUpTo(currentDateProvider.today()) }
    }

    override fun observeWeekPlans(): Flow<List<CardioWeekPlan>> = cardioDao.observeWeekRoutines()
        .map { rows ->
            rows.groupBy { it.weekStart }.map { (weekStart, routines) ->
                CardioWeekPlan(
                    weekStart = LocalDate.parse(weekStart),
                    routines = routines.mapNotNull { it.toDomain() },
                )
            }
        }
        .distinctUntilChanged()

    override fun observeDone(): Flow<List<CardioDone>> = cardioDao.observeDone()
        .map { rows ->
            rows.map {
                CardioDone(
                    date = LocalDate.parse(it.date),
                    routineId = it.routineId,
                    performedSeconds = it.performedSeconds,
                    isIntervals = it.isIntervals == 1,
                )
            }
        }
        .distinctUntilChanged()

    override fun observeSessionCardio(sessionId: Long): Flow<SessionCardio?> =
        cardioDao.observeSessionCardio(sessionId).map { it?.toDomain() }.distinctUntilChanged()

    override fun observeRunningCardio(): Flow<SessionCardio?> =
        cardioDao.observeRunningCardio().map { it?.toDomain() }.distinctUntilChanged()

    override suspend fun getCardioOfActiveSession(): SessionCardio? =
        withContext(Dispatchers.IO) { cardioDao.getCardioOfActiveSession()?.toDomain() }

    override suspend fun getRecord(sessionId: Long): CardioRecord? = withContext(Dispatchers.IO) {
        val cardio = cardioDao.observeSessionCardio(sessionId).first()?.toDomain() ?: return@withContext null
        val performedSeconds = cardio.performedSeconds ?: return@withContext null
        CardioRecord(
            exerciseName = cardio.prescription.exerciseName,
            type = cardio.prescription.type,
            performedSeconds = performedSeconds,
            plannedSeconds = cardio.prescription.plannedSeconds,
        )
    }

    override suspend fun startCountdown(sessionId: Long, withIntervals: Boolean) {
        inTransaction {
            val cardio = cardioDao.getCardioOfActiveSession()?.toDomain()
            if (cardio == null || cardio.sessionId != sessionId) {
                throw IllegalStateException("The session in progress has no cardio to start")
            }
            if (cardio.isDone || cardio.isRunning) return@inTransaction
            check(!withIntervals || cardio.allowsIntervals) { "The session does not offer intervals" }
            cardioDao.updateIsIntervals(sessionId, if (withIntervals) 1 else 0)
            val now = clock.now()
            cardioDao.insertCountdown(
                CardioCountdownEntity(
                    sessionId = sessionId,
                    startedAtElapsedMs = now.elapsedMs,
                    bootCount = now.bootCount,
                ),
            )
        }
    }

    override suspend fun saveElapsed(sessionId: Long, elapsedSeconds: Int) {
        inTransaction {
            val cardio = runningCardio()?.takeIf { it.sessionId == sessionId } ?: return@inTransaction
            when (statusOf(cardio)) {
                is CountdownStatus.Running -> record(sessionId, elapsedSeconds)
                CountdownStatus.Finished -> record(sessionId, cardio.prescription.plannedSeconds)
                CountdownStatus.Lost, null -> drop(sessionId)
            }
        }
    }

    override suspend fun discardCountdown(sessionId: Long) {
        inTransaction {
            if (runningCardio()?.sessionId == sessionId) drop(sessionId)
        }
    }

    override suspend fun settle(): CardioSettlement = inTransaction {
        val cardio = runningCardio() ?: return@inTransaction CardioSettlement.NONE
        when (statusOf(cardio)) {
            is CountdownStatus.Running -> CardioSettlement.RUNNING
            CountdownStatus.Finished -> {
                record(cardio.sessionId, cardio.prescription.plannedSeconds)
                CardioSettlement.FINISHED
            }
            CountdownStatus.Lost, null -> {
                drop(cardio.sessionId)
                CardioSettlement.LOST
            }
        }
    }

    override suspend fun consumeNotificationsOffNotice(): Boolean = inTransaction {
        val isPending = profileDao.getCountdownNoticeShown() == 0
        if (isPending) profileDao.markCountdownNoticeShown()
        isPending
    }

    private suspend fun <T> inTransaction(block: suspend () -> T): T =
        withContext(Dispatchers.IO) { database.withTransaction(block) }

    /** What the week already planned stays as it was: it is fixed before the plan changes (HU-58, CA-58.06). */
    private suspend fun changingPlan(block: suspend () -> Unit) = inTransaction {
        cardioWeekWriter.fixUpTo(currentDateProvider.today())
        block()
    }

    private suspend fun runningCardio(): SessionCardio? =
        cardioDao.observeRunningCardio().first()?.toDomain()

    private fun statusOf(cardio: SessionCardio): CountdownStatus? = cardio.countdownStart?.let {
        CardioCountdownRule.status(it, clock.now(), cardio.prescription.plannedSeconds)
    }

    private suspend fun record(sessionId: Long, seconds: Int) {
        cardioDao.updatePerformedSeconds(sessionId, seconds)
        cardioDao.deleteCountdown(sessionId)
    }

    /** Nothing is recorded and the choice of intervals comes back to what the plan prescribed. */
    private suspend fun drop(sessionId: Long) {
        cardioDao.updateIsIntervals(sessionId, 0)
        cardioDao.deleteCountdown(sessionId)
    }

    private suspend fun completedUpTo(sessionId: Long): Int =
        cardioDao.observeCompletedCount(IntervalsRule.TOTAL_SECONDS, sessionId).first()

    private fun PlanCardioDto.toDomain(stage: CardioStage): PlanCardio? {
        val type = CardioType.fromCode(cardioType) ?: return null
        val times = toTimes()
        val plannedSeconds = CardioStageRule.plannedSeconds(stage, times)
        return PlanCardio(
            prescription = CardioPrescription(
                exerciseId = exerciseId,
                exerciseName = exerciseName,
                type = type,
                plannedSeconds = plannedSeconds ?: fullPaceSeconds ?: return null,
                isOptional = isOptional == 1,
            ),
            isAvailable = plannedSeconds != null,
            isCustomTime = times.isCustom,
            canReturnToAutomatic = times.canReturnToAutomatic,
        )
    }

    private fun CardioWeekRoutineDto.toDomain(): CardioWeekRoutine? {
        return CardioWeekRoutine(
            routineId = routineId ?: return null,
            dayCount = dayCount ?: return null,
            plannedSeconds = plannedSeconds ?: return null,
        )
    }

    private fun CardioExerciseDto.toDomain() = CardioExercise(
        exerciseId = exerciseId,
        name = exerciseName,
        equipmentSummary = equipmentTypes.toAggregatedList().joinToString(" · "),
    )

    private fun SessionCardioDto.toDomain(): SessionCardio? {
        val type = CardioType.fromCode(cardioType) ?: return null
        val prescribed = CardioPrescription(
            exerciseId = exerciseId,
            exerciseName = exerciseName,
            type = type,
            plannedSeconds = plannedSeconds,
            isOptional = isOptional == 1,
        )
        val startedAt = startedAtElapsedMs
        val boot = bootCount
        return SessionCardio(
            sessionId = sessionId,
            prescription = if (isIntervals == 1) IntervalsRule.applyTo(prescribed) else prescribed,
            performedSeconds = performedSeconds,
            countdownStart = if (startedAt != null && boot != null) ClockReading(startedAt, boot) else null,
            allowsIntervals = allowsIntervals == 1,
            isSessionOnly = isSessionOnly == 1,
        )
    }

    private companion object {
        const val NO_PLAN_CARDIO = "The routine has no bicycle"
    }
}
