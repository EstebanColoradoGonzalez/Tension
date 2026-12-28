package com.estebancoloradogonzalez.tension.data.repository

import androidx.room.withTransaction
import com.estebancoloradogonzalez.tension.data.local.dao.CardioDao
import com.estebancoloradogonzalez.tension.data.local.dao.PlanCardioDto
import com.estebancoloradogonzalez.tension.data.local.dao.ProfileDao
import com.estebancoloradogonzalez.tension.data.local.dao.SessionCardioDto
import com.estebancoloradogonzalez.tension.data.local.database.TensionDatabase
import com.estebancoloradogonzalez.tension.data.local.entity.CardioCountdownEntity
import com.estebancoloradogonzalez.tension.domain.model.CardioPrescription
import com.estebancoloradogonzalez.tension.domain.model.CardioRecord
import com.estebancoloradogonzalez.tension.domain.model.CardioSettlement
import com.estebancoloradogonzalez.tension.domain.model.CardioType
import com.estebancoloradogonzalez.tension.domain.model.ClockReading
import com.estebancoloradogonzalez.tension.domain.model.SessionCardio
import com.estebancoloradogonzalez.tension.domain.repository.CardioRepository
import com.estebancoloradogonzalez.tension.domain.rules.CardioCountdownRule
import com.estebancoloradogonzalez.tension.domain.rules.CountdownStatus
import com.estebancoloradogonzalez.tension.domain.util.MonotonicClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.withContext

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
) : CardioRepository {

    override fun observePlanCardio(routineVersionId: Long): Flow<CardioPrescription?> =
        cardioDao.observePlanCardio(routineVersionId).map { it?.toDomain() }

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

    override suspend fun startCountdown(sessionId: Long) {
        inTransaction {
            val cardio = cardioDao.getCardioOfActiveSession()?.toDomain()
            if (cardio == null || cardio.sessionId != sessionId) {
                throw IllegalStateException("The session in progress has no cardio to start")
            }
            if (cardio.isDone || cardio.isRunning) return@inTransaction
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
                CountdownStatus.Lost, null -> cardioDao.deleteCountdown(sessionId)
            }
        }
    }

    override suspend fun discardCountdown(sessionId: Long) {
        inTransaction { cardioDao.deleteCountdown(sessionId) }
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
                cardioDao.deleteCountdown(cardio.sessionId)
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

    private suspend fun runningCardio(): SessionCardio? =
        cardioDao.observeRunningCardio().first()?.toDomain()

    private fun statusOf(cardio: SessionCardio): CountdownStatus? = cardio.countdownStart?.let {
        CardioCountdownRule.status(it, clock.now(), cardio.prescription.plannedSeconds)
    }

    private suspend fun record(sessionId: Long, seconds: Int) {
        cardioDao.updatePerformedSeconds(sessionId, seconds)
        cardioDao.deleteCountdown(sessionId)
    }

    private fun PlanCardioDto.toDomain(): CardioPrescription? {
        val type = CardioType.fromCode(cardioType) ?: return null
        return CardioPrescription(exerciseId, exerciseName, type, plannedSeconds, isOptional == 1)
    }

    private fun SessionCardioDto.toDomain(): SessionCardio? {
        val type = CardioType.fromCode(cardioType) ?: return null
        val startedAt = startedAtElapsedMs
        val boot = bootCount
        return SessionCardio(
            sessionId = sessionId,
            prescription = CardioPrescription(exerciseId, exerciseName, type, plannedSeconds, isOptional == 1),
            performedSeconds = performedSeconds,
            countdownStart = if (startedAt != null && boot != null) ClockReading(startedAt, boot) else null,
        )
    }
}
