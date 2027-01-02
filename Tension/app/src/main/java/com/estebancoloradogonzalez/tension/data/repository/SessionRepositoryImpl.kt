package com.estebancoloradogonzalez.tension.data.repository

import androidx.room.withTransaction
import com.estebancoloradogonzalez.tension.data.local.dao.AlertDao
import com.estebancoloradogonzalez.tension.data.local.dao.CardioDao
import com.estebancoloradogonzalez.tension.data.local.dao.CorrectableSetData
import com.estebancoloradogonzalez.tension.data.local.dao.DailyRoutineOverrideDao
import com.estebancoloradogonzalez.tension.data.local.dao.DaySkipDao
import com.estebancoloradogonzalez.tension.data.local.dao.EquipmentTypeDao
import com.estebancoloradogonzalez.tension.data.local.dao.ExerciseDao
import com.estebancoloradogonzalez.tension.data.local.dao.ExerciseOneRmDao
import com.estebancoloradogonzalez.tension.data.local.dao.ExerciseProgressionDao
import com.estebancoloradogonzalez.tension.data.local.dao.ExerciseSetDao
import com.estebancoloradogonzalez.tension.data.local.dao.ExerciseSetData
import com.estebancoloradogonzalez.tension.data.local.dao.PlanAssignmentDao
import com.estebancoloradogonzalez.tension.data.local.dao.ProfileDao
import com.estebancoloradogonzalez.tension.data.local.dao.RotationStateDao
import com.estebancoloradogonzalez.tension.data.local.dao.RoutineCurrentVersionDao
import com.estebancoloradogonzalez.tension.data.local.dao.RoutineDao
import com.estebancoloradogonzalez.tension.data.local.dao.RoutineVersionDao
import com.estebancoloradogonzalez.tension.data.local.dao.SessionDao
import com.estebancoloradogonzalez.tension.data.local.dao.SessionExerciseDao
import com.estebancoloradogonzalez.tension.data.local.dao.SessionExerciseProgressionDao
import com.estebancoloradogonzalez.tension.data.local.dao.SessionExerciseWithDetails
import com.estebancoloradogonzalez.tension.data.local.dao.SessionSummaryInfo
import com.estebancoloradogonzalez.tension.data.local.dao.SessionWithdrawalDao
import com.estebancoloradogonzalez.tension.data.local.dao.SetExerciseInfo
import com.estebancoloradogonzalez.tension.data.local.dao.WeekDayDao
import com.estebancoloradogonzalez.tension.data.local.dao.toTimes
import com.estebancoloradogonzalez.tension.data.local.database.TensionDatabase
import com.estebancoloradogonzalez.tension.data.local.entity.AlertEntity
import com.estebancoloradogonzalez.tension.data.local.entity.DailyRoutineOverrideEntity
import com.estebancoloradogonzalez.tension.data.local.entity.DaySkipEntity
import com.estebancoloradogonzalez.tension.data.local.entity.ExerciseProgressionEntity
import com.estebancoloradogonzalez.tension.data.local.entity.ExerciseSetEntity
import com.estebancoloradogonzalez.tension.data.local.entity.SessionCardioEntity
import com.estebancoloradogonzalez.tension.data.local.entity.SessionEntity
import com.estebancoloradogonzalez.tension.data.local.entity.SessionExerciseEntity
import com.estebancoloradogonzalez.tension.data.local.entity.SessionExerciseProgressionEntity
import com.estebancoloradogonzalez.tension.data.local.entity.SessionWithdrawalEntity
import com.estebancoloradogonzalez.tension.data.local.entity.WeekDayEntity
import com.estebancoloradogonzalez.tension.data.repository.model.SessionSummaryData
import com.estebancoloradogonzalez.tension.domain.model.ActiveSession
import com.estebancoloradogonzalez.tension.domain.model.AddableExercise
import com.estebancoloradogonzalez.tension.domain.model.CorrectableSet
import com.estebancoloradogonzalez.tension.domain.model.DailyRoutineOverride
import com.estebancoloradogonzalez.tension.domain.model.DayOutcome
import com.estebancoloradogonzalez.tension.domain.model.EquipmentType
import com.estebancoloradogonzalez.tension.domain.model.ExerciseHistoryData
import com.estebancoloradogonzalez.tension.domain.model.ExerciseHistoryEntry
import com.estebancoloradogonzalez.tension.domain.model.ExerciseSessionData
import com.estebancoloradogonzalez.tension.domain.model.ExerciseSessionStatus
import com.estebancoloradogonzalez.tension.domain.model.MovementCategory
import com.estebancoloradogonzalez.tension.domain.model.NextSession
import com.estebancoloradogonzalez.tension.domain.model.PrefilledLoad
import com.estebancoloradogonzalez.tension.domain.model.PreselectionOrigin
import com.estebancoloradogonzalez.tension.domain.model.ProgressionClassification
import com.estebancoloradogonzalez.tension.domain.model.ProgressionDifficulty
import com.estebancoloradogonzalez.tension.domain.model.RegisterSetInfo
import com.estebancoloradogonzalez.tension.domain.model.RotationResolver
import com.estebancoloradogonzalez.tension.domain.model.RotationState
import com.estebancoloradogonzalez.tension.domain.model.SessionAdjustment
import com.estebancoloradogonzalez.tension.domain.model.SessionDetail
import com.estebancoloradogonzalez.tension.domain.model.SessionDetailExercise
import com.estebancoloradogonzalez.tension.domain.model.SessionExerciseDetail
import com.estebancoloradogonzalez.tension.domain.model.SessionHistoryItem
import com.estebancoloradogonzalez.tension.domain.model.SessionPreviewExercise
import com.estebancoloradogonzalez.tension.domain.model.SetData
import com.estebancoloradogonzalez.tension.domain.model.SetSaveResult
import com.estebancoloradogonzalez.tension.domain.model.TodaySession
import com.estebancoloradogonzalez.tension.domain.model.UpcomingSession
import com.estebancoloradogonzalez.tension.domain.model.WeekDay
import com.estebancoloradogonzalez.tension.domain.model.WeightUnit
import com.estebancoloradogonzalez.tension.domain.model.WithdrawnExercise
import com.estebancoloradogonzalez.tension.domain.repository.SessionRepository
import com.estebancoloradogonzalez.tension.domain.rules.AdherenceRule
import com.estebancoloradogonzalez.tension.domain.rules.AlertNarrativeRule
import com.estebancoloradogonzalez.tension.domain.rules.AlertThresholdRule
import com.estebancoloradogonzalez.tension.domain.rules.AvgRirRule
import com.estebancoloradogonzalez.tension.domain.rules.CardioStageRule
import com.estebancoloradogonzalez.tension.domain.rules.ConsolidationStreak
import com.estebancoloradogonzalez.tension.domain.rules.DailyRoutineRule
import com.estebancoloradogonzalez.tension.domain.rules.DayResolutionRule
import com.estebancoloradogonzalez.tension.domain.rules.ExternalLoadRule
import com.estebancoloradogonzalez.tension.domain.rules.HypertrophyRangeRule
import com.estebancoloradogonzalez.tension.domain.rules.IntervalsRule
import com.estebancoloradogonzalez.tension.domain.rules.MovementCategoryRule
import com.estebancoloradogonzalez.tension.domain.rules.NextTrainingDayRule
import com.estebancoloradogonzalez.tension.domain.rules.OneRmRule
import com.estebancoloradogonzalez.tension.domain.rules.PlateauThresholdRule
import com.estebancoloradogonzalez.tension.domain.rules.PrefilledLoadRule
import com.estebancoloradogonzalez.tension.domain.rules.ProgressionClassificationRule
import com.estebancoloradogonzalez.tension.domain.rules.ProgressionConsolidationRule
import com.estebancoloradogonzalez.tension.domain.rules.ProgressionRateRule
import com.estebancoloradogonzalez.tension.domain.rules.RangeSet
import com.estebancoloradogonzalez.tension.domain.rules.RangeSignal
import com.estebancoloradogonzalez.tension.domain.rules.SessionAdjustmentRule
import com.estebancoloradogonzalez.tension.domain.rules.SessionSet
import com.estebancoloradogonzalez.tension.domain.rules.SetRangeNotice
import com.estebancoloradogonzalez.tension.domain.rules.TonnageRule
import com.estebancoloradogonzalez.tension.domain.rules.WeightCorrectionRule
import com.estebancoloradogonzalez.tension.domain.rules.WithdrawalVerdict
import com.estebancoloradogonzalez.tension.domain.util.CurrentDateProvider
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

@Suppress("TooManyFunctions", "LargeClass")
class SessionRepositoryImpl @Inject constructor(
    private val sessionDao: SessionDao,
    private val sessionExerciseDao: SessionExerciseDao,
    private val planAssignmentDao: PlanAssignmentDao,
    private val rotationStateDao: RotationStateDao,
    private val routineDao: RoutineDao,
    private val routineVersionDao: RoutineVersionDao,
    private val routineCurrentVersionDao: RoutineCurrentVersionDao,
    private val weekDayDao: WeekDayDao,
    private val dailyRoutineOverrideDao: DailyRoutineOverrideDao,
    private val daySkipDao: DaySkipDao,
    private val exerciseSetDao: ExerciseSetDao,
    private val exerciseProgressionDao: ExerciseProgressionDao,
    private val exerciseOneRmDao: ExerciseOneRmDao,
    private val sessionExerciseProgressionDao: SessionExerciseProgressionDao,
    private val sessionWithdrawalDao: SessionWithdrawalDao,
    private val alertDao: AlertDao,
    private val database: TensionDatabase,
    private val exerciseDao: ExerciseDao,
    private val equipmentTypeDao: EquipmentTypeDao,
    private val profileDao: ProfileDao,
    private val cardioDao: CardioDao,
    private val currentDateProvider: CurrentDateProvider,
) : SessionRepository {

    /**
     * The only writer of the 1RM records from this repository: registering and correcting a
     * set rebuild the pair through it, inside their own transaction (HU-49).
     */
    private val oneRmRecordWriter = OneRmRecordWriter(exerciseSetDao, exerciseOneRmDao)

    private val cardioWeekWriter = CardioWeekWriter(cardioDao)

    /**
     * Resuelve la sesión de hoy: el día de la semana decide la rutina, y la reasignación
     * temporal la sustituye si hay una vigente para hoy (HU-36).
     *
     * `rotation_state` no participa. Conserva íntegro su rol de avanzar la posición y contar
     * microciclos al cerrar la sesión —de lo que depende la rotación de versiones (HU-23)—,
     * pero deja de indexar la rutina. Esa separación es lo que hace que la reasignación no
     * pueda alterar la rotación: no la toca en ningún punto de esta cadena.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun getTodaySession(): Flow<TodaySession> {
        return currentDateProvider.dateFlow().flatMapLatest { today ->
            val weekDay = WeekDay.fromIso(today.dayOfWeek.value)

            combine(
                weekDayDao.getByIdFlow(weekDay.isoNumber),
                dailyRoutineOverrideDao.getOverride(),
                weekDayDao.getAll(),
                sessionDao.hasClosedSessionOn(today.toString()),
                daySkipDao.getSkip(),
            ) { todayEntity, overrideEntity, allWeekDays, trainedToday, skip ->
                DayInputs(todayEntity?.routineId, overrideEntity, allWeekDays, trainedToday, skip?.date)
            }.flatMapLatest { inputs ->
                val outcome = DayResolutionRule.resolve(
                    today = today.toString(),
                    hasClosedSessionToday = inputs.trainedToday,
                    skippedDate = inputs.skippedDate,
                )
                if (outcome != null) {
                    resolveResolvedDay(weekDay, outcome, inputs.allWeekDays)
                } else {
                    resolveTodaySession(
                        today = today,
                        weekDay = weekDay,
                        permanentRoutineId = inputs.permanentRoutineId,
                        override = inputs.override?.let {
                            DailyRoutineOverride(date = it.date, routineId = it.routineId)
                        },
                        allWeekDays = inputs.allWeekDays,
                    )
                }
            }
        }
    }

    private data class DayInputs(
        val permanentRoutineId: Long?,
        val override: DailyRoutineOverrideEntity?,
        val allWeekDays: List<WeekDayEntity>,
        val trainedToday: Boolean,
        val skippedDate: String?,
    )

    /**
     * El día ya se resolvió: se informa qué toca después y no se ofrece nada iniciable.
     *
     * La propuesta del siguiente día salta los días de descanso y **no lleva
     * `routineVersionId`**: no es iniciable, y la versión vigente puede rotar antes de que ese
     * día llegue.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun resolveResolvedDay(
        weekDay: WeekDay,
        outcome: DayOutcome,
        allWeekDays: List<WeekDayEntity>,
    ): Flow<TodaySession> {
        val routineByWeekDay = allWeekDays.mapNotNull { entity ->
            val routineId = entity.routineId ?: return@mapNotNull null
            val day = WeekDay.fromCode(entity.code) ?: return@mapNotNull null
            day to routineId
        }.toMap()

        val nextDay = NextTrainingDayRule.resolve(weekDay, routineByWeekDay.keys)
            ?: return flowOf(TodaySession(weekDay = weekDay, dayOutcome = outcome))
        val nextRoutineId = routineByWeekDay.getValue(nextDay)

        return combine(
            routineDao.getAll(),
            routineCurrentVersionDao.getAll(),
        ) { routines, currentVersions ->
            val routine = routines.find { it.id == nextRoutineId }
            val versionNumber = currentVersions.find { it.routineId == nextRoutineId }
                ?.currentVersionNumber
            TodaySession(
                weekDay = weekDay,
                dayOutcome = outcome,
                upcoming = if (routine != null && versionNumber != null) {
                    UpcomingSession(
                        weekDay = nextDay,
                        routineName = routine.name,
                        versionNumber = versionNumber,
                    )
                } else {
                    null
                },
            )
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun resolveTodaySession(
        today: LocalDate,
        weekDay: WeekDay,
        permanentRoutineId: Long?,
        override: DailyRoutineOverride?,
        allWeekDays: List<WeekDayEntity>,
    ): Flow<TodaySession> {
        val resolution = DailyRoutineRule.resolve(
            today = today.toString(),
            permanentRoutineId = permanentRoutineId,
            override = override,
        )
        val routineId = resolution.routineId
            ?: return flowOf(TodaySession(weekDay = weekDay, isRestDay = true))

        val sourceWeekDay = allWeekDays
            .firstOrNull { it.routineId == routineId && it.id != weekDay.isoNumber }
            ?.let { WeekDay.fromCode(it.code) }

        // The day always resolves to the current version of the routine (CA-51.07).
        return routineDao.getAll().flatMapLatest { routines ->
            val routine = routines.find { it.id == routineId }
                ?: return@flatMapLatest flowOf(TodaySession(weekDay = weekDay))

            routineCurrentVersionDao.getAll().map { currentVersions ->
                val versionNumber = currentVersions
                    .find { it.routineId == routineId }
                    ?.currentVersionNumber
                if (versionNumber == null) {
                    TodaySession(weekDay = weekDay)
                } else {
                    buildTodaySession(
                        weekDay = weekDay,
                        routineId = routineId,
                        routineName = routine.name,
                        versionNumber = versionNumber,
                        isOverridden = resolution.isOverridden,
                        sourceWeekDay = sourceWeekDay,
                    )
                }
            }
        }
    }


    /**
     * Traduce una rutina y su número de versión a la propuesta del día. Devuelve una sesión
     * sin propuesta cuando la versión no existe o está vacía: una versión sin ejercicios no
     * puede iniciarse, y presentarla sería ofrecer un botón que falla.
     */
    private suspend fun buildTodaySession(
        weekDay: WeekDay,
        routineId: Long,
        routineName: String,
        versionNumber: Int,
        isOverridden: Boolean,
        sourceWeekDay: WeekDay?,
    ): TodaySession {
        val routineVersionId = routineVersionDao
            .getByRoutineIdAndVersion(routineId, versionNumber)
            ?.id
            ?: return TodaySession(weekDay = weekDay)

        if (planAssignmentDao.countExercisesForRoutineVersion(routineVersionId) == 0) {
            return TodaySession(weekDay = weekDay)
        }

        return TodaySession(
            weekDay = weekDay,
            session = NextSession(
                routineId = routineId,
                routineName = routineName,
                versionNumber = versionNumber,
                routineVersionId = routineVersionId,
            ),
            isTemporaryOverride = isOverridden,
            overriddenFromWeekDay = sourceWeekDay.takeIf { isOverridden },
        )
    }

    override suspend fun startSession(routineVersionId: Long): Long {
        return database.withTransaction {
            val activeSession = sessionDao.getActiveSession().first()
            if (activeSession != null) {
                throw IllegalStateException("A session is already in progress")
            }

            val rv = routineVersionDao.getById(routineVersionId).first()
                ?: throw IllegalStateException("Routine version not found")

            val cv = routineCurrentVersionDao.getByRoutineId(rv.routineId)
            if (cv != null && cv.currentVersionNumber != rv.versionNumber) {
                throw IllegalStateException("Routine version is no longer the active version")
            }

            val sessionId = sessionDao.insert(
                SessionEntity(
                    routineVersionId = routineVersionId,
                    date = LocalDate.now().toString(),
                    status = "IN_PROGRESS",
                ),
            )

            val planAssignments = planAssignmentDao.getByRoutineVersionId(routineVersionId).first()
            if (planAssignments.isEmpty()) {
                throw IllegalStateException("No exercises assigned to this routine version")
            }

            // Group assignments by slot. Always assign the primary exercise (first by sort_order).
            // The user can switch to an alternative from within the exercise during the session.
            val bySlot = planAssignments.groupBy { it.slot }
            val sessionExercises = bySlot.entries
                .sortedBy { it.key }
                .map { (slot, alternatives) ->
                    SessionExerciseEntity(
                        sessionId = sessionId,
                        exerciseId = alternatives.first().exerciseId,
                        progressionClassification = null,
                        pendingSelection = 0,
                        slot = slot,
                    )
                }
            sessionExerciseDao.insertAll(sessionExercises)

            copyPlanCardio(sessionId, routineVersionId)

            sessionId
        }
    }

    /**
     * The bicycle travels to the session already resolved for the stage of today: neither the plan
     * nor the completed bicycles alter a session already started (HU-55, HU-56, CA-56.12). A
     * routine that waits for the full pace starts without one (CA-56.02), unless the executant set
     * its time (HU-57, CA-57.03).
     */
    private suspend fun copyPlanCardio(sessionId: Long, routineVersionId: Long) {
        val planCardio = cardioDao.observePlanCardio(routineVersionId).first() ?: return
        val completed = cardioDao.observeCompletedCount(IntervalsRule.TOTAL_SECONDS).first()
        val stage = CardioStageRule.stageOf(completed)
        val times = planCardio.toTimes()
        val plannedSeconds = CardioStageRule.plannedSeconds(stage, times) ?: return
        val offersIntervals = CardioStageRule.offersIntervals(
            stage = stage,
            allowsIntervals = planCardio.allowsIntervals == 1,
            times = times,
        )
        cardioDao.insertSessionCardio(
            SessionCardioEntity(
                sessionId = sessionId,
                exerciseId = planCardio.exerciseId,
                cardioType = planCardio.cardioType,
                plannedSeconds = plannedSeconds,
                isOptional = planCardio.isOptional,
                allowsIntervals = if (offersIntervals) 1 else 0,
            ),
        )
    }

    override fun getActiveSession(): Flow<ActiveSession?> {
        return sessionDao.getActiveSessionWithRoutineVersion().map { info ->
            info?.let {
                ActiveSession(
                    sessionId = it.sessionId,
                    routineName = it.routineName,
                    versionNumber = it.versionNumber,
                    totalExercises = it.totalExercises,
                    completedExercises = it.completedExercises,
                    registeredSets = it.registeredSets,
                )
            }
        }
    }

    override fun getSessionExercises(sessionId: Long): Flow<List<SessionExerciseDetail>> {
        return sessionExerciseDao.getBySessionIdWithDetails(sessionId).map { list ->
            list.map { detail ->
                val shown = displayedPairInSession(sessionId, detail)
                val isPending = detail.pendingSelection == 1
                val status = when {
                    isPending -> ExerciseSessionStatus.NOT_STARTED
                    detail.isFinalized == 1 -> ExerciseSessionStatus.COMPLETED
                    detail.completedSets == 0 -> ExerciseSessionStatus.NOT_STARTED
                    else -> ExerciseSessionStatus.IN_PROGRESS
                }
                SessionExerciseDetail(
                    sessionExerciseId = detail.sessionExerciseId,
                    exerciseId = detail.exerciseId,
                    name = detail.exerciseName,
                    equipmentTypes = detail.equipmentTypes.toAggregatedList(),
                    muscleZones = detail.muscleZones.toAggregatedList(),
                    sets = detail.sets,
                    reps = detail.reps,
                    isBodyweight = detail.isBodyweight == 1,
                    isIsometric = detail.isIsometric == 1,
                    isToTechnicalFailure = detail.isToTechnicalFailure == 1,
                    lastWeightKg = shown.lastWeightKg,
                    completedSets = detail.completedSets,
                    status = status,
                    muscleGroup = detail.muscleGroup,
                    isFinalized = detail.isFinalized == 1,
                    pendingSelection = isPending,
                    slot = detail.slot,
                    hasAlternatives = detail.alternativesInSlot > 1,
                    isExtra = detail.isExtra == 1,
                    rangeSignal = shown.rangeSignal,
                    canCorrectLastSet = detail.ownsCorrectableSet == 1,
                )
            }
        }
    }

    /** What an exercise shows next to its name: the weight and the indication of one pair. */
    private data class DisplayedPair(
        val lastWeightKg: Double?,
        val rangeSignal: RangeSignal?,
    )

    /**
     * The pair an exercise of the session in course shows (HU-54, CA-54.07): the one the set
     * form would preselect, with the weight the form would prefill. Showing the highest
     * proposed load across implements — as the list did — is what made the list and the form
     * disagree.
     */
    private suspend fun displayedPairInSession(
        sessionId: Long,
        detail: SessionExerciseWithDetails,
    ): DisplayedPair {
        val exerciseId = detail.exerciseId ?: return DisplayedPair(null, null)
        val profile = pairLoadProfile(exerciseId, detail.isBodyweight == 1, detail.isIsometric == 1)
        val equipmentTypeId = resolveEquipmentPreselection(
            sessionExerciseId = detail.sessionExerciseId,
            sessionId = sessionId,
            exerciseId = exerciseId,
            equipmentOptions = profile.options,
        ).first
        return displayedPair(
            exerciseId = exerciseId,
            equipmentTypeId = equipmentTypeId,
            inRange = detail.isIsometric == 0 && detail.isToTechnicalFailure == 0,
            profile = profile,
            sessionExerciseId = detail.sessionExerciseId,
            sessionSets = exerciseSetDao.getSetsForSessionExercise(detail.sessionExerciseId)
                .map { it.toSessionSet() },
            currentSessionId = sessionId,
        )
    }

    /**
     * Weight and indication of one pair (HU-54).
     *
     * The weight is the last one registered with the pair ([PrefilledLoadRule]); a pair without
     * external load has none to show. The indication is the raise **still** pending — one
     * fulfilled in the session in course no longer shows (CA-54.01, QA-06) — or «consolidando
     * n de 2». Isometric and technical-failure exercises have none: they are outside the 8–12
     * range (CA-54.16). Neither has a pair that cannot earn a raise (CA-54.12).
     */
    @Suppress("LongParameterList")
    private suspend fun displayedPair(
        exerciseId: Long,
        equipmentTypeId: Long,
        inRange: Boolean,
        profile: PairLoadProfile,
        sessionExerciseId: Long?,
        sessionSets: List<SessionSet>,
        currentSessionId: Long,
    ): DisplayedPair {
        val hasExternalLoad = profile.hasExternalLoad(equipmentTypeId)
        val lastWeightKg = if (hasExternalLoad) {
            lastWeightOfPair(sessionExerciseId, exerciseId, equipmentTypeId, currentSessionId)
        } else {
            null
        }
        if (!inRange || !profile.canEarnRaise(equipmentTypeId)) return DisplayedPair(lastWeightKg, null)

        val progression = exerciseProgressionDao.getByPair(exerciseId, equipmentTypeId)
        val signal = HypertrophyRangeRule.carriedSignal(
            raisePending = WeightCorrectionRule.isRaiseStillPending(
                raisePending = progression?.raisePending == 1,
                hasExternalLoad = hasExternalLoad,
                equipmentTypeId = equipmentTypeId,
                sessionSets = sessionSets,
                addedWeightEquipmentTypeId = profile.addedWeightEquipmentTypeId,
            ),
            streak = progression?.topRangeStreak ?: 0,
            hasExternalLoad = hasExternalLoad,
            canEarnRaise = true,
        )
        return DisplayedPair(lastWeightKg, signal)
    }

    override fun getRotationState(): Flow<RotationState?> {
        return rotationStateDao.getRotationState().map { entity ->
            entity?.let {
                RotationState(
                    microcyclePosition = it.microcyclePosition,
                    microcycleCount = it.microcycleCount,
                )
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun getSessionRoutineVersion(sessionId: Long): Flow<Pair<String, Int>?> {
        return sessionDao.getById(sessionId).flatMapLatest { session ->
            if (session == null) {
                flowOf(null)
            } else {
                routineVersionDao.getById(session.routineVersionId).map { rv ->
                    if (rv != null) {
                        val routine = routineDao.getById(rv.routineId)
                        Pair(routine?.name ?: "", rv.versionNumber)
                    } else {
                        null
                    }
                }
            }
        }
    }

    override suspend fun getRegisterSetInfo(sessionExerciseId: Long): RegisterSetInfo? {
        val info = sessionExerciseDao.getExerciseInfoForSet(sessionExerciseId) ?: return null
        val nextSetNumber = exerciseSetDao.getNextSetNumber(sessionExerciseId)

        val equipmentIds = exerciseDao.getEquipmentIdsByExercise(info.exerciseId).first()
        val equipmentOptions = equipmentTypeDao.getByIds(equipmentIds).first()
            .map { EquipmentType(id = it.id, name = it.name) }
        val preselection = resolveEquipmentPreselection(
            sessionExerciseId = sessionExerciseId,
            sessionId = info.sessionId,
            exerciseId = info.exerciseId,
            equipmentOptions = equipmentOptions,
        )
        val preselectedEquipmentTypeId = preselection.first

        // El valor con el que el campo nace es el del par preseleccionado. La pantalla
        // vuelve a preguntar por `getPrefilledLoadForPair` cada vez que el ejecutante
        // cambia de implemento (CA-40.03).
        val prefilled = resolvePrefilledLoad(
            info = info,
            sessionExerciseId = sessionExerciseId,
            equipmentTypeId = preselectedEquipmentTypeId,
            equipmentName = equipmentOptions
                .firstOrNull { it.id == preselectedEquipmentTypeId }?.name,
        )

        return RegisterSetInfo(
            sessionExerciseId = sessionExerciseId,
            exerciseId = info.exerciseId,
            exerciseName = info.exerciseName,
            currentSetNumber = nextSetNumber,
            totalSets = info.totalSets,
            lastWeightKg = prefilled.weightKg,
            isBodyweight = info.isBodyweight == 1,
            isIsometric = info.isIsometric == 1,
            isToTechnicalFailure = info.isToTechnicalFailure == 1,
            prescribedReps = info.reps,
            captureUnit = prefilled.captureUnit,
            equipmentOptions = equipmentOptions,
            preselectedEquipmentTypeId = preselectedEquipmentTypeId,
            preselectionOrigin = preselection.second,
            previousSetNotice = previousSetNotice(info, sessionExerciseId),
        )
    }

    /**
     * Notice of the last registered set of this exercise in the session (CA-46.05). It is the
     * same computation [registerSet] returns when saving, repeated here so the form of the next
     * set shows it: after a set 1 under 8, the form of set 2 opens with the warning visible
     * (CA-54.04). It is derived from the persisted sets, so correcting set 1 makes it appear or
     * disappear (CA-54.11).
     */
    private suspend fun previousSetNotice(
        info: SetExerciseInfo,
        sessionExerciseId: Long,
    ): SetRangeNotice? {
        val sets = exerciseSetDao.getSetsForSessionExercise(sessionExerciseId)
        val lastSet = sets.lastOrNull() ?: return null
        return rangeNotice(
            info = info,
            equipmentTypeId = lastSet.equipmentTypeId,
            weightKg = lastSet.weightKg,
            reps = lastSet.reps,
            sessionSets = sets.map { it.toSessionSet() },
            profile = pairLoadProfile(info.exerciseId, info.isBodyweight == 1, info.isIsometric == 1),
        )
    }

    /**
     * Live notice of a set (CA-54.04, CA-60.03). Nothing for isometric or technical-failure
     * exercises, which are outside the 8–12 range (CA-53.17). [sessionSets] are the sets of the
     * session exercise up to and including this one: they tell whether it is set 1 of the
     * session and whether it is the first one of its pair (CA-60.12). The streak read is the
     * pair's **before** this session.
     *
     * A bodyweight pair whose pending ballast was already added in this session closes with its
     * streak at 0 (CA-54.12), so its first set announces no count.
     */
    @Suppress("LongParameterList")
    private suspend fun rangeNotice(
        info: SetExerciseInfo,
        equipmentTypeId: Long,
        weightKg: Double,
        reps: Int,
        sessionSets: List<SessionSet>,
        profile: PairLoadProfile,
    ): SetRangeNotice? {
        if (info.isIsometric == 1 || info.isToTechnicalFailure == 1) return null
        val progression = exerciseProgressionDao.getByPair(info.exerciseId, equipmentTypeId)
        val hasExternalLoad = profile.hasExternalLoad(equipmentTypeId)
        val ballastJustAdded = progression?.raisePending == 1 &&
            !hasExternalLoad &&
            WeightCorrectionRule.ballastAdded(sessionSets, profile.addedWeightEquipmentTypeId)
        return HypertrophyRangeRule.setNotice(
            reps = reps,
            weightKg = weightKg,
            isFirstSetOfSession = sessionSets.size == 1,
            isFirstSetOfPair = sessionSets.count { it.equipmentTypeId == equipmentTypeId } == 1,
            streak = ConsolidationStreak(
                count = progression?.topRangeStreak ?: 0,
                weightKg = progression?.topRangeWeightKg,
            ),
            hasExternalLoad = hasExternalLoad,
            canEarnRaise = profile.canEarnRaise(equipmentTypeId) && !ballastJustAdded,
        )
    }

    override suspend fun getSessionMovementCategory(sessionId: Long): MovementCategory? =
        MovementCategory.fromCode(routineDao.getMovementCategoryOfSession(sessionId))

    /**
     * Con qué implemento nace el selector de la serie, y por qué (CA-41.05, CA-39.04).
     *
     * Tres niveles, en orden:
     *
     * 1. **El último usado en esta sesión.** El último cambio manda: si el ejecutante ya
     *    registró una serie con otro implemento, la siguiente nace con ese y no con el del
     *    plan.
     * 2. **La sugerencia del plan**, si el ejercicio tiene asignación en la versión de
     *    rutina de la sesión. Es la primera serie del ejercicio en la sesión.
     * 3. **CA-39.04 sin cambios**: el último implemento usado en cualquier sesión y, si
     *    nunca se usó, la primera opción admitida. Es el camino del ejercicio sin
     *    asignación —el que se añade dentro de la sesión— y también la red de los dos
     *    niveles anteriores.
     *
     * Cada nivel comprueba que el candidato **siga admitido**: un implemento retirado del
     * ejercicio después de usarlo no puede preseleccionarse, o el selector nacería con un
     * valor que no está entre sus opciones.
     */
    private suspend fun resolveEquipmentPreselection(
        sessionExerciseId: Long,
        sessionId: Long,
        exerciseId: Long,
        equipmentOptions: List<EquipmentType>,
    ): Pair<Long, PreselectionOrigin> = preselectEquipment(
        lastInSession = exerciseSetDao.getLastEquipmentTypeIdInSessionExercise(sessionExerciseId),
        planSuggestion = planAssignmentDao.getSuggestedEquipmentForSession(sessionId, exerciseId),
        exerciseId = exerciseId,
        equipmentOptions = equipmentOptions,
    )

    /**
     * The three levels of [resolveEquipmentPreselection] over candidates already read. The
     * preview uses it too, without a session (HU-54): there is no last implement in the
     * session, and the plan's suggestion is the one of the slot it lists.
     */
    private suspend fun preselectEquipment(
        lastInSession: Long?,
        planSuggestion: Long?,
        exerciseId: Long,
        equipmentOptions: List<EquipmentType>,
    ): Pair<Long, PreselectionOrigin> {
        fun Long?.admitted(): Long? =
            this?.takeIf { candidate -> equipmentOptions.any { it.id == candidate } }

        lastInSession.admitted()?.let { return it to PreselectionOrigin.LAST_USED }
        planSuggestion.admitted()?.let { return it to PreselectionOrigin.PLAN_SUGGESTION }
        exerciseSetDao.getLastEquipmentTypeIdForExercise(exerciseId).admitted()
            ?.let { return it to PreselectionOrigin.LAST_USED }

        return (equipmentOptions.firstOrNull()?.id ?: 0L) to PreselectionOrigin.FIRST_OPTION
    }

    override suspend fun getPrefilledLoadForPair(
        sessionExerciseId: Long,
        equipmentTypeId: Long,
    ): PrefilledLoad? {
        val info = sessionExerciseDao.getExerciseInfoForSet(sessionExerciseId) ?: return null
        val equipmentName = equipmentTypeDao.getByIds(listOf(equipmentTypeId)).first()
            .firstOrNull()?.name
        return resolvePrefilledLoad(info, sessionExerciseId, equipmentTypeId, equipmentName)
    }

    /**
     * The last weight registered with the pair (HU-54, CA-54.07): the one the set form prefills
     * and the one the session list and the preview show, so the three cannot disagree. Memory of
     * the last handled weight, resolved on the exercise actually executed and on the implement
     * actually selected: swapping a slot for its alternative must not inherit the primary's
     * history, and swapping the implement must not inherit the other implement's weight.
     * Without [sessionExerciseId] — the preview — only the closed sessions count.
     */
    private suspend fun lastWeightOfPair(
        sessionExerciseId: Long?,
        exerciseId: Long,
        equipmentTypeId: Long,
        currentSessionId: Long,
    ): Double? = PrefilledLoadRule.resolve(
        lastWeightInSessionKg = sessionExerciseId?.let {
            exerciseSetDao.getLastWeightForPairInSessionExercise(it, equipmentTypeId)
        },
        lastWeightInPreviousSessionKg = exerciseSetDao.getLastWeightForPairInPreviousSession(
            exerciseId,
            equipmentTypeId,
            currentSessionId,
        ),
    )

    /**
     * Resolves the prefilled weight and the capture unit **for one pair** (CA-40.03).
     *
     * The precedence is [PrefilledLoadRule]'s — previous set in this session, last set in the
     * pair's most recent closed session, empty —, every term resolved over
     * `(exercise, equipment)`. Since HU-54 no proposed load comes first: the field shows the
     * last weight registered (CA-54.07). A pair with no history leaves the field empty: the weight of
     * another implement is never inherited, because it is the weight of a different thing.
     */
    private suspend fun resolvePrefilledLoad(
        info: SetExerciseInfo,
        sessionExerciseId: Long,
        equipmentTypeId: Long,
        equipmentName: String?,
    ): PrefilledLoad {

        // La carga externa la gobierna el implemento, no solo la marca del ejercicio
        // (CA-39.05).
        val hasExternalLoad = ExternalLoadRule.isCaptureEnabled(
            isBodyweight = info.isBodyweight == 1,
            isIsometric = info.isIsometric == 1,
            equipmentName = equipmentName,
        )

        if (!hasExternalLoad) {
            return PrefilledLoad(weightKg = 0.0, captureUnit = WeightUnit.KG)
        }

        // No percentage of a previous weight (CA-51.04) and no proposed raise (CA-54.02) ever
        // reaches the field: the last weight registered is the only source.
        val weightKg = lastWeightOfPair(sessionExerciseId, info.exerciseId, equipmentTypeId, info.sessionId)

        val captureUnit = WeightUnit.fromCode(
            exerciseSetDao.getLastCaptureUnitForPair(info.exerciseId, equipmentTypeId),
        )

        return PrefilledLoad(weightKg = weightKg, captureUnit = captureUnit)
    }

    override suspend fun registerSet(
        sessionExerciseId: Long,
        weightKg: Double,
        reps: Int,
        rir: Int,
        captureUnit: WeightUnit,
        equipmentTypeId: Long,
    ): SetSaveResult {
        return database.withTransaction {
            val nextSetNumber = exerciseSetDao.getNextSetNumber(sessionExerciseId)
            val info = sessionExerciseDao.getExerciseInfoForSet(sessionExerciseId)
                ?: throw IllegalStateException("Session exercise not found")

            // El implemento tiene que estar entre los que el ejercicio admite. La interfaz
            // solo ofrece esos; esta guarda cubre la ruta de datos (CA-39.04).
            val admitted = exerciseDao.getEquipmentIdsByExercise(info.exerciseId).first()
            require(equipmentTypeId in admitted) {
                "Equipment is not admitted by this exercise"
            }

            // Sin carga externa no hay peso ni unidad que elegir: la serie se registra en
            // cero kilogramos. Lo decide el implemento y no solo la marca del ejercicio
            // (CA-39.05) — el contrapeso de una máquina asistida registrado como peso
            // invertiría el significado del dato.
            val equipmentName = equipmentTypeDao.getByIds(listOf(equipmentTypeId)).first()
                .firstOrNull()?.name
            val hasExternalLoad = ExternalLoadRule.isCaptureEnabled(
                isBodyweight = info.isBodyweight == 1,
                isIsometric = info.isIsometric == 1,
                equipmentName = equipmentName,
            )
            val persistedUnit = if (hasExternalLoad) captureUnit else WeightUnit.KG
            val persistedWeightKg = if (hasExternalLoad) weightKg else 0.0

            // The two weight restrictions of HU-54 are read here, inside the transaction that
            // would write, against the sets already persisted: nothing between the check and
            // the write can change what set 1 was or whether the raise is still pending. A
            // rejected set writes nothing at all.
            val earlierSets = exerciseSetDao.getSetsForSessionExercise(sessionExerciseId)
                .map { it.toSessionSet() }
            val profile = pairLoadProfile(info.exerciseId, info.isBodyweight == 1, info.isIsometric == 1)
            val progression = exerciseProgressionDao.getByPair(info.exerciseId, equipmentTypeId)
            WeightCorrectionRule.check(
                inRange = info.isIsometric == 0 && info.isToTechnicalFailure == 0,
                weightKg = persistedWeightKg,
                equipmentTypeId = equipmentTypeId,
                hasExternalLoad = hasExternalLoad,
                earlierSets = earlierSets,
                raisePending = progression?.raisePending == 1,
                masteredWeightKg = progression?.masteredWeightKg,
                addedWeightEquipmentTypeId = profile.addedWeightEquipmentTypeId,
            )?.let { return@withTransaction SetSaveResult.Rejected(it) }

            exerciseSetDao.insert(
                ExerciseSetEntity(
                    sessionExerciseId = sessionExerciseId,
                    setNumber = nextSetNumber,
                    weightKg = persistedWeightKg,
                    reps = reps,
                    rir = rir,
                    captureUnit = persistedUnit.name,
                    equipmentTypeId = equipmentTypeId,
                ),
            )

            // El estado de progresión se crea para el **par**, no para el ejercicio
            // (CA-40.01): un ejercicio entrenado con tres implementos mantiene tres
            // estados independientes.
            exerciseProgressionDao.insertIfNotExists(
                ExerciseProgressionEntity(
                    exerciseId = info.exerciseId,
                    equipmentTypeId = equipmentTypeId,
                ),
            )

            // The pair's 1RM, if this set has the shape of the reference set (CA-42.03). It is
            // rebuilt from every reference set of the pair, this one included, over their real
            // load: the persisted external load plus the body weight the exercise moves, with
            // the body weight in force on the session date (HU-49, CA-49.02). The result is the
            // same maximum as HU-42's incremental write, but the date and the real load come
            // from a single place (`OneRmRecordWriter`).
            //
            // It runs inside this transaction, not in a later best-effort step like the tree
            // recalculation: either the set and its record are persisted, or neither is.
            if (reps == OneRmRule.REFERENCE_REPS && rir == OneRmRule.REFERENCE_RIR) {
                oneRmRecordWriter.rebuildPair(info.exerciseId, equipmentTypeId)
            }

            // El aviso se calcula sobre el peso **persistido**, igual que el 1RM: es el dato
            // que queda en la fila. Leerlo aquí, y no en un paso posterior, lo ata a la serie
            // que se acaba de escribir.
            val notice = rangeNotice(
                info = info,
                equipmentTypeId = equipmentTypeId,
                weightKg = persistedWeightKg,
                reps = reps,
                sessionSets = earlierSets + SessionSet(equipmentTypeId, persistedWeightKg, reps),
                profile = profile,
            )
            SetSaveResult.Saved(notice)
        }
    }

    override suspend fun getCorrectableSet(sessionExerciseId: Long): CorrectableSet? =
        exerciseSetDao.getCorrectableSet(sessionExerciseId)?.toDomain()

    override suspend fun correctSet(
        sessionExerciseId: Long,
        setId: Long,
        weightKg: Double,
        reps: Int,
        rir: Int,
        captureUnit: WeightUnit,
    ): SetSaveResult {
        return database.withTransaction {
            // The window is re-read here, inside the transaction that writes (CA-47.07,
            // CA-47.08). A form opened before another set was registered, or before the
            // session was closed, no longer points at the window and must write nothing.
            val window = exerciseSetDao.getCorrectableSet(sessionExerciseId)
            check(window != null && window.setId == setId) {
                "Set is no longer correctable"
            }

            // External load is decided by the **registered** implement, which is not
            // correctable (CA-47.03). Same rule as the registration: without external load
            // the set stays at zero kilograms and in `KG` (CA-39.05, CA-47.09).
            val hasExternalLoad = ExternalLoadRule.isCaptureEnabled(
                isBodyweight = window.isBodyweight == 1,
                isIsometric = window.isIsometric == 1,
                equipmentName = window.equipmentTypeName,
            )
            val persistedUnit = if (hasExternalLoad) captureUnit else WeightUnit.KG
            val persistedWeightKg = if (hasExternalLoad) weightKg else 0.0

            // Correcting does not dodge the weight restrictions (HU-54, CA-54.11). The window
            // is the last set of the session, so it is also the last of its session exercise:
            // the sets before it are the ones a registration would have seen.
            val profile = pairLoadProfile(window.exerciseId, window.isBodyweight == 1, window.isIsometric == 1)
            val progression = exerciseProgressionDao.getByPair(window.exerciseId, window.equipmentTypeId)
            WeightCorrectionRule.check(
                inRange = window.isIsometric == 0 && window.isToTechnicalFailure == 0,
                weightKg = persistedWeightKg,
                equipmentTypeId = window.equipmentTypeId,
                hasExternalLoad = hasExternalLoad,
                earlierSets = exerciseSetDao.getSetsForSessionExercise(sessionExerciseId)
                    .dropLast(1)
                    .map { it.toSessionSet() },
                raisePending = progression?.raisePending == 1,
                masteredWeightKg = progression?.masteredWeightKg,
                addedWeightEquipmentTypeId = profile.addedWeightEquipmentTypeId,
            )?.let { return@withTransaction SetSaveResult.Rejected(it) }

            exerciseSetDao.updateValues(
                setId = setId,
                weightKg = persistedWeightKg,
                reps = reps,
                rir = rir,
                captureUnit = persistedUnit.name,
            )

            // The 1RM is the only derived value that stores something of the set: everything
            // else — summary, detail, KPIs, previous-set notice — is read from `exercise_set`
            // when queried. The pair's record is rebuilt from its qualifying sets, already
            // with the corrected value and over their real load (HU-49), so it ends up as if
            // the mistake had never existed: it may go down, go up or disappear (CA-47.11).
            oneRmRecordWriter.rebuildPair(window.exerciseId, window.equipmentTypeId)
            SetSaveResult.Saved()
        }
    }

    private fun CorrectableSetData.toDomain() = CorrectableSet(
        setId = setId,
        sessionExerciseId = sessionExerciseId,
        setNumber = setNumber,
        totalSets = totalSets,
        exerciseName = exerciseName,
        isBodyweight = isBodyweight == 1,
        isIsometric = isIsometric == 1,
        weightKg = weightKg,
        reps = reps,
        rir = rir,
        captureUnit = WeightUnit.fromCode(captureUnit),
        equipmentTypeId = equipmentTypeId,
        equipmentTypeName = equipmentTypeName,
    )

    override suspend fun finalizeExercise(sessionExerciseId: Long) {
        sessionExerciseDao.finalizeExercise(sessionExerciseId)
    }

    override suspend fun switchAlternativeInSession(sessionExerciseId: Long, exerciseId: Long) {
        sessionExerciseDao.switchAlternativeExercise(sessionExerciseId, exerciseId)
    }

    /**
     * El Diccionario **de la categoría del día** (CA-46.10), con los que ya están en la
     * sesión marcados (CA-43.01). Los de otra categoría no viajan: no aparecen ni en el
     * listado ni en la búsqueda, que filtra en memoria sobre esta lista.
     */
    override fun getAddableExercises(sessionId: Long): Flow<List<AddableExercise>> {
        return combine(
            exerciseDao.getAll(),
            sessionExerciseDao.getBySessionId(sessionId),
            flow { emit(routineDao.getMovementCategoryOfSession(sessionId)) },
        ) { catalog, inSession, dayCategory ->
            val present = inSession.mapNotNull { it.exerciseId }.toSet()
            catalog.filter { it.movementCategory == dayCategory }.map { dto ->
                AddableExercise(
                    exerciseId = dto.id,
                    name = dto.name,
                    equipmentSummary = dto.equipmentTypes.toAggregatedList().joinToString(" · "),
                    muscleZonesSummary = (
                        dto.primaryMuscleZones.toAggregatedList() +
                            dto.secondaryMuscleZones.toAggregatedList()
                        ).joinToString(", "),
                    isAlreadyInSession = dto.id in present,
                )
            }
        }
    }

    /**
     * Añade un ejercicio a la sesión en curso (CA-43.01, CA-43.03).
     *
     * `slot` queda en 0 y es **indiferente**: desde HU-43 todo lo que depende del puesto va
     * guardado por `is_extra = 0` en las consultas, porque los puestos del plan empiezan
     * también en 0 y sin esas guardas el añadido heredaría las series y las alternativas del
     * primer puesto. El añadido está fuera de la estructura de puestos, y esa es la razón de
     * que no tenga alternativas intercambiables: no se elige, es consecuencia.
     *
     * La prescripción se decide aquí y se persiste en la fila, en vez de resolverse en cada
     * consulta: [SessionAdjustmentRule] es el único sitio que sabe qué son 3 x 8-12 y cómo se
     * ajustan al modo del ejercicio.
     */
    override suspend fun addExerciseToSession(sessionId: Long, exerciseId: Long): Long {
        return database.withTransaction {
            val session = sessionDao.getById(sessionId).first()
                ?: throw IllegalStateException("Session not found: $sessionId")
            if (session.status != "IN_PROGRESS") {
                throw IllegalStateException("Cannot adjust a session that is not in progress")
            }
            // El indice unico (session_id, exercise_id) ya lo impediria; el rechazo explicito
            // dice que paso, en vez de dejar que lo diga un codigo de error de SQLite.
            if (sessionExerciseDao.existsInSession(sessionId, exerciseId)) {
                throw IllegalStateException("Exercise is already in this session")
            }
            val exercise = exerciseDao.getByIdOnce(exerciseId)
                ?: throw IllegalArgumentException("Exercise not found: $exerciseId")
            // La sesión solo admite ejercicios de la categoría del día (CA-46.10). La hoja ya
            // no ofrece los demás; esta guarda cubre la ruta de datos.
            val dayCategory = MovementCategory.fromCode(
                routineDao.getMovementCategoryOfSession(sessionId),
            )
            val exerciseCategory = MovementCategory.fromCode(exercise.movementCategory)
            if (!MovementCategoryRule.isAssignable(exerciseCategory, dayCategory)) {
                throw IllegalStateException("Exercise does not belong to the category of the day")
            }

            sessionExerciseDao.insert(
                SessionExerciseEntity(
                    sessionId = sessionId,
                    exerciseId = exerciseId,
                    progressionClassification = null,
                    pendingSelection = 0,
                    slot = 0,
                    isExtra = 1,
                    prescribedSets = SessionAdjustmentRule.DEFAULT_SETS,
                    prescribedReps = SessionAdjustmentRule.defaultReps(
                        isIsometric = exercise.isIsometric == 1,
                        isToTechnicalFailure = exercise.isToTechnicalFailure == 1,
                    ),
                ),
            )
        }
    }

    /**
     * Retira un ejercicio de la sesión en curso (CA-43.04, CA-43.05, CA-43.06).
     *
     * La fila **se borra**. Con 0 series no hay nada inmutable que destruir, y borrarla saca
     * al ejercicio de golpe del cierre, de la clasificación, del tonelaje y del historial sin
     * tocar ninguna de esas consultas.
     *
     * Retirar uno del plan deja constancia en `session_withdrawal`; quitar un añadido es
     * *deshacer* y no deja ninguna. El veredicto se vuelve a evaluar aquí, con los conteos
     * releídos dentro de la transacción: la interfaz deshabilita la acción con su causa, y
     * esta guarda cubre la ruta de datos.
     */
    override suspend fun withdrawFromSession(sessionExerciseId: Long) {
        database.withTransaction {
            val row = sessionExerciseDao.getById(sessionExerciseId)
                ?: throw IllegalArgumentException("Session exercise not found: $sessionExerciseId")
            val session = sessionDao.getById(row.sessionId).first()
                ?: throw IllegalStateException("Session not found: " + row.sessionId)
            if (session.status != "IN_PROGRESS") {
                throw IllegalStateException("Cannot adjust a session that is not in progress")
            }

            val completedSets = exerciseSetDao.countSetsForSessionExercise(sessionExerciseId)
            val addedCount = sessionExerciseDao.countExtrasInSession(row.sessionId)
            val withdrawnCount = sessionWithdrawalDao.countBySession(row.sessionId)
            val isExtra = row.isExtra == 1

            val verdict = if (isExtra) {
                SessionAdjustmentRule.verdictForAddedExercise(
                    addedCount = addedCount,
                    withdrawnCount = withdrawnCount,
                    completedSets = completedSets,
                )
            } else {
                SessionAdjustmentRule.verdictForPlanExercise(
                    addedCount = addedCount,
                    withdrawnCount = withdrawnCount,
                    completedSets = completedSets,
                )
            }
            if (verdict != WithdrawalVerdict.Allowed) {
                throw IllegalStateException("Exercise cannot be withdrawn: $verdict")
            }

            if (!isExtra) {
                val exerciseId = row.exerciseId
                    ?: throw IllegalStateException("A pending slot has no exercise to withdraw")
                sessionWithdrawalDao.insert(
                    SessionWithdrawalEntity(sessionId = row.sessionId, exerciseId = exerciseId),
                )
            }
            sessionExerciseDao.deleteById(sessionExerciseId)
        }
    }

    override fun getSessionAdjustment(sessionId: Long): Flow<SessionAdjustment> {
        return combine(
            sessionExerciseDao.observeExtraCountInSession(sessionId),
            sessionWithdrawalDao.observeCountBySession(sessionId),
            sessionWithdrawalDao.observePendingBySession(sessionId),
        ) { added, withdrawn, pending ->
            SessionAdjustment(
                addedCount = added,
                withdrawnCount = withdrawn,
                pendingWithdrawals = pending.map {
                    WithdrawnExercise(exerciseId = it.exerciseId, name = it.exerciseName)
                },
            )
        }
    }

    override suspend fun closeSession(sessionId: Long) {
        database.withTransaction {
            // Determine COMPLETED/INCOMPLETE BEFORE bulk-finalizing
            val sessionInfo = sessionDao.getActiveSessionWithRoutineVersion().first()
                ?: throw IllegalStateException("No active session found")
            if (sessionInfo.sessionId != sessionId) {
                throw IllegalStateException("Session $sessionId is not the active session")
            }

            // Cerrar es dar por terminado lo entrenado, y sin ninguna serie no hay nada que
            // terminar: persistirla como INCOMPLETE la haría aparecer en el historial, contar
            // como adherencia y silenciar la alerta de inactividad de su rutina. La sesión se
            // queda en curso y el ejecutante resuelve el día con "Hoy no entreno". La interfaz
            // deshabilita el cierre en ese estado; esta guarda cubre la ruta de datos.
            if (exerciseSetDao.countSetsInSession(sessionId) == 0) {
                throw IllegalStateException("Cannot close a session without any registered set")
            }

            val status = if (sessionInfo.completedExercises == sessionInfo.totalExercises) {
                "COMPLETED"
            } else {
                "INCOMPLETE"
            }

            // Closing may change the stage of the bicycle and the version in force of each routine,
            // and the week already started must not notice (HU-58, CA-58.06).
            cardioWeekWriter.fixUpTo(currentDateProvider.today())

            // Finalize all un-finalized exercises before closing
            sessionExerciseDao.finalizeAllInSession(sessionId)
            sessionDao.updateStatus(sessionId, status)

            val routineVersionId = sessionDao.getRoutineVersionIdBySessionId(sessionId)
            evaluateProgression(
                sessionId = sessionId,
                routineVersionId = routineVersionId,
            )

            // The rotation always advances with the routines of the plan, and completing a
            // microcycle always rotates every routine to its next version (CA-51.07).
            val routineCount = routineDao.countRoutines()
            val rotationEntity = rotationStateDao.getRotationState().first()
                ?: throw IllegalStateException("Rotation state not found")
            val currentRotation = RotationState(
                microcyclePosition = rotationEntity.microcyclePosition,
                microcycleCount = rotationEntity.microcycleCount,
            )
            val newRotation = RotationResolver.advanceRotation(
                currentRotation,
                routineCount,
            )

            if (newRotation.microcycleCount > currentRotation.microcycleCount) {
                val allCurrentVersions = routineCurrentVersionDao.getAllOnce()
                for (cv in allCurrentVersions) {
                    val newVersion = findNextNonEmptyVersion(
                        cv.routineId,
                        cv.currentVersionNumber,
                    )
                    if (newVersion != cv.currentVersionNumber) {
                        routineCurrentVersionDao.update(
                            cv.copy(currentVersionNumber = newVersion),
                        )
                    }
                }
            }

            rotationStateDao.update(
                rotationEntity.copy(
                    microcyclePosition = newRotation.microcyclePosition,
                    microcycleCount = newRotation.microcycleCount,
                ),
            )
        }
    }

    private suspend fun evaluateProgression(
        sessionId: Long,
        routineVersionId: Long,
    ) {
        val routineVersion = routineVersionDao.getById(routineVersionId).first()
        val routineId = routineVersion?.routineId ?: return

        val exercises = sessionExerciseDao.getSessionExercisesForProgression(sessionId)
        val today = LocalDate.now().toString()

        // Plateau base threshold is a single executant-level parameter: read once, not
        // once per exercise. It is absent until onboarding completes, hence the default.
        val plateauBaseThreshold = profileDao.getProfile().first()?.plateauBaseThreshold
            ?: PlateauThresholdRule.DEFAULT_BASE_THRESHOLD

        for (exercise in exercises) {
            val currentSetDtos = exerciseSetDao.getSetsForSessionExercise(
                exercise.sessionExerciseId,
            )
            if (currentSetDtos.isEmpty()) continue

            val isBodyweight = exercise.isBodyweight == 1
            val isIsometric = exercise.isIsometric == 1

            // La unidad de comparación es el par (ejercicio, equipamiento): una sesión con
            // mancuerna y polea del mismo ejercicio produce dos evaluaciones independientes
            // (CA-40.02). Los implementos salen de las series efectivamente registradas.
            val equipmentIdsInSession = currentSetDtos
                .map { it.equipmentTypeId }
                .distinct()

            // Effective threshold = base (the person's pace) x difficulty (the
            // exercise's capacity to progress). La dificultad sigue siendo del ejercicio
            // —es una propiedad del movimiento— y solo se **compara** contra el contador
            // de cada par (CA-40.01).
            val effectivePlateauThreshold = PlateauThresholdRule.effectiveThreshold(
                plateauBaseThreshold,
                ProgressionDifficulty.fromCode(exercise.progressionDifficulty),
            )

            val pairClassifications = mutableListOf<ProgressionClassification?>()
            val stalledCandidates = mutableListOf<StalledCandidate>()
            val loadProfile = pairLoadProfile(exercise.exerciseId, isBodyweight, isIsometric)

            // A single reading of the session for the exercises of the 8–12 range (HU-53).
            // Isometric and technical-failure exercises stay out and keep their classification
            // (CA-53.17).
            val inRange = !isIsometric && exercise.isToTechnicalFailure == 0
            val sessionSets = currentSetDtos.map { it.toSessionSet() }

            for (equipmentTypeId in equipmentIdsInSession) {
                val pairSets = currentSetDtos.filter { it.equipmentTypeId == equipmentTypeId }

                // The comparison term is the last session **of the same pair**. Breaking in an
                // implement has nothing to compare against: it is «Primera sesión», never a
                // regression (CA-40.02, CA-53.13).
                val previousSetDtos = exerciseSetDao.getLastHistoricalSetsForPair(
                    exercise.exerciseId,
                    equipmentTypeId,
                    sessionId,
                )
                val currentProgression = exerciseProgressionDao
                    .getByPair(exercise.exerciseId, equipmentTypeId)
                val hasExternalLoad = loadProfile.hasExternalLoad(equipmentTypeId)

                val range = if (inRange) {
                    HypertrophyRangeRule.readSession(
                        current = pairSets.map { RangeSet(it.weightKg, it.reps) },
                        previous = previousSetDtos.map { RangeSet(it.weightKg, it.reps) },
                        previousStreak = currentProgression
                            ?.let { ConsolidationStreak(it.topRangeStreak, it.topRangeWeightKg) }
                            ?: ConsolidationStreak.NONE,
                        // Lowering the weight in the moment never punishes (CA-54.06).
                        weightLowered = WeightCorrectionRule.appliedLowering(
                            sessionSets = sessionSets,
                            equipmentTypeId = equipmentTypeId,
                            hasExternalLoad = hasExternalLoad,
                        ),
                        previousWeightLowered = previousSessionLowered(previousSetDtos, hasExternalLoad),
                    )
                } else {
                    null
                }

                val currentData = ExerciseSessionData(
                    sets = pairSets.map { SetData(it.weightKg, it.reps, it.rir) },
                )
                val classification = range?.classification
                    ?: ProgressionClassificationRule.classify(
                        current = currentData,
                        previous = previousSetDtos.takeIf { it.isNotEmpty() }?.let { sets ->
                            ExerciseSessionData(sets.map { SetData(it.weightKg, it.reps, it.rir) })
                        },
                        isBodyweight = isBodyweight,
                        isIsometric = isIsometric,
                    )
                pairClassifications.add(classification)

                currentProgression ?: continue

                val isMastered = isIsometric &&
                    ProgressionClassificationRule.isIsometricMastered(currentData)

                val (newStatus, newCounter) =
                    ProgressionClassificationRule.resolveNewProgressionState(
                        currentStatus = currentProgression.status,
                        currentCounter = currentProgression.sessionsWithoutProgression,
                        classification = classification,
                        isIsometric = isIsometric,
                        isMastered = isMastered,
                        plateauThreshold = effectivePlateauThreshold,
                    )

                // The raise indication (CA-54.01). A pending raise fulfilled in this session is
                // cleared; on a pair without external load fulfilling it — adding ballast —
                // also restarts its streak (CA-54.12). Otherwise reaching 2 de 2 on a pair that
                // can earn it sets it, with the weight just mastered; and it stays set while it
                // is not fulfilled, whatever later sessions read.
                val fulfilled = currentProgression.raisePending == 1 &&
                    !WeightCorrectionRule.isRaiseStillPending(
                        raisePending = true,
                        hasExternalLoad = hasExternalLoad,
                        equipmentTypeId = equipmentTypeId,
                        sessionSets = sessionSets,
                        addedWeightEquipmentTypeId = loadProfile.addedWeightEquipmentTypeId,
                    )
                val streak = if (fulfilled && !hasExternalLoad) ConsolidationStreak.NONE else range?.streak
                val raisesNow = !fulfilled &&
                    streak != null &&
                    streak.count >= HypertrophyRangeRule.SESSIONS_TO_INCREASE &&
                    loadProfile.canEarnRaise(equipmentTypeId)

                exerciseProgressionDao.update(
                    currentProgression.copy(
                        status = newStatus,
                        sessionsWithoutProgression = newCounter,
                        topRangeStreak = streak?.count ?: currentProgression.topRangeStreak,
                        topRangeWeightKg = if (streak != null) {
                            streak.weightKg
                        } else {
                            currentProgression.topRangeWeightKg
                        },
                        raisePending = when {
                            raisesNow -> 1
                            fulfilled -> 0
                            else -> currentProgression.raisePending
                        },
                        masteredWeightKg = if (raisesNow) {
                            range?.workingWeightKg
                        } else {
                            currentProgression.masteredWeightKg
                        },
                    ),
                )

                // The pair's classification is persisted apart from the consolidated one: it is
                // what the post-session summary and the history show per implement. The streak
                // and the raise of this close travel with it: it is a faithful record, not a
                // value later sessions may move.
                sessionExerciseProgressionDao.upsert(
                    SessionExerciseProgressionEntity(
                        sessionExerciseId = exercise.sessionExerciseId,
                        equipmentTypeId = equipmentTypeId,
                        progressionClassification = classification?.name,
                        topRangeStreak = streak?.count,
                        weightRaised = if (range?.weightRaised == true) 1 else 0,
                    ),
                )

                // The headline names the working weight (CA-60.14). A session with the mandatory
                // lowering resets the counter, so in the range it is always the first set's.
                val workingSet = if (inRange) pairSets.first() else pairSets.last()
                stalledCandidates.add(
                    StalledCandidate(
                        counter = newCounter,
                        workingWeightKg = if (hasExternalLoad) workingSet.weightKg else null,
                        captureUnit = WeightUnit.fromCode(workingSet.captureUnit),
                    ),
                )
            }

            fulfilBallastRaise(exercise.exerciseId, equipmentIdsInSession, sessionSets, loadProfile)

            // `session_exercise.progression_classification` guarda la lectura **consolidada**
            // del ejercicio (CA-40.04). Es lo que consumen la tasa de progresión, los KPIs
            // comparativos y las alertas, sin que ninguna de sus consultas tenga que saber
            // de implementos.
            val consolidated = ProgressionConsolidationRule.consolidate(pairClassifications)

            sessionExerciseDao.updateProgressionClassification(
                exercise.sessionExerciseId,
                consolidated?.name,
            )

            // La meseta se declara por conjunción: solo cuando **todos** los pares del
            // ejercicio han alcanzado el umbral efectivo (CA-40.05). Un implemento en
            // progresión desmiente la meseta, y por eso se evalúa después de haber
            // actualizado todos los pares y no dentro del bucle.
            val allPairs = exerciseProgressionDao.getAllByExercise(exercise.exerciseId)
            val wasInPlateau = alertDao.existsActiveByExercise(exercise.exerciseId, "PLATEAU")
            val isInPlateau = ProgressionConsolidationRule.isInPlateau(
                allPairs.map { it.sessionsWithoutProgression },
                effectivePlateauThreshold,
            )

            if (isInPlateau && !wasInPlateau) {
                alertDao.insert(
                    AlertEntity(
                        type = "PLATEAU",
                        level = "HIGH_ALERT",
                        exerciseId = exercise.exerciseId,
                        routineId = routineId,
                        message = plateauHeadline(stalledCandidates, effectivePlateauThreshold),
                        isActive = 1,
                        createdAt = today,
                    ),
                )
            } else if (!isInPlateau && wasInPlateau) {
                alertDao.resolveByExerciseAndType(exercise.exerciseId, "PLATEAU", today)
            }
        }

        try { evaluateLowAdherence(today) } catch (_: Exception) { }
        try { evaluateRoutineInactivity(today, routineId) } catch (_: Exception) { }
        try { evaluateLowProgressionRate(today) } catch (_: Exception) { }
        try { evaluateRirOutOfRange(today) } catch (_: Exception) { }
        try { evaluateTonnageDrop(today) } catch (_: Exception) { }
    }

    /**
     * Whether the previous session of a pair applied the mandatory lowering (CA-60.09). It can
     * only have if the first set of the pair was set 1 of its session.
     */
    private fun previousSessionLowered(pairSets: List<ExerciseSetData>, hasExternalLoad: Boolean): Boolean {
        val first = pairSets.firstOrNull()?.takeIf { it.setNumber == 1 } ?: return false
        return WeightCorrectionRule.appliedLowering(
            sessionSets = pairSets.map { it.toSessionSet() },
            equipmentTypeId = first.equipmentTypeId,
            hasExternalLoad = hasExternalLoad,
        )
    }

    /** A pair of the closed session, as the plateau headline needs it (CA-53.08). */
    private data class StalledCandidate(
        val counter: Int,
        /** Null without external load: «con tu peso corporal» (CA-53.16). */
        val workingWeightKg: Double?,
        val captureUnit: WeightUnit,
    )

    /**
     * Headline of the plateau alert (CA-53.08): the sessions without progress and the working
     * weight of the pair of this session stalled the longest, in its capture unit (HU-30).
     */
    private fun plateauHeadline(candidates: List<StalledCandidate>, threshold: Int): String {
        val stalled = candidates.maxByOrNull { it.counter }
        return AlertNarrativeRule.plateauHeadline(
            sessions = stalled?.counter?.coerceAtLeast(threshold) ?: threshold,
            workingWeightKg = stalled?.workingWeightKg,
            captureUnit = stalled?.captureUnit ?: WeightUnit.KG,
        )
    }

    /**
     * A set with «Peso Añadido» fulfils the raise of the pairs **without external load** of the
     * exercise (CA-54.12), also those not trained in the session — that is the whole point:
     * the raise was to stop training them without ballast. Their streak goes back to 0. The
     * pairs trained in the session were already settled in the loop of [evaluateProgression].
     */
    private suspend fun fulfilBallastRaise(
        exerciseId: Long,
        trainedEquipmentIds: List<Long>,
        sessionSets: List<SessionSet>,
        loadProfile: PairLoadProfile,
    ) {
        if (!WeightCorrectionRule.ballastAdded(sessionSets, loadProfile.addedWeightEquipmentTypeId)) return
        exerciseProgressionDao.getAllByExercise(exerciseId)
            .filter {
                it.raisePending == 1 &&
                    it.equipmentTypeId !in trainedEquipmentIds &&
                    !loadProfile.hasExternalLoad(it.equipmentTypeId)
            }
            .forEach {
                exerciseProgressionDao.update(
                    it.copy(raisePending = 0, topRangeStreak = 0, topRangeWeightKg = null),
                )
            }
    }

    /**
     * Lo que decide, por par, qué señales de peso caben (CA-46.15): si el implemento lleva
     * carga externa —lo decide `ExternalLoadRule`, no la marca del ejercicio— y si el
     * ejercicio admite «Peso Añadido», que es lo único que permite proponer peso a quien
     * entrena con su cuerpo.
     */
    private class PairLoadProfile(
        /** The implements the exercise admits, in catalog order. */
        val options: List<EquipmentType>,
        private val isBodyweight: Boolean,
        private val isIsometric: Boolean,
    ) {
        private val equipmentNamesById = options.associate { it.id to it.name }

        /** «Peso Añadido», when the exercise admits it. */
        val addedWeightEquipmentTypeId: Long? =
            options.firstOrNull { it.name == ExternalLoadRule.PESO_ANADIDO }?.id

        val admitsAddedWeight: Boolean
            get() = addedWeightEquipmentTypeId != null

        fun hasExternalLoad(equipmentTypeId: Long): Boolean = ExternalLoadRule.isCaptureEnabled(
            isBodyweight = isBodyweight,
            isIsometric = isIsometric,
            equipmentName = equipmentNamesById[equipmentTypeId],
        )

        /** Whether the pair can earn the raise indication (HU-54, CA-54.12). */
        fun canEarnRaise(equipmentTypeId: Long): Boolean = ExternalLoadRule.canEarnRaise(
            hasExternalLoad = hasExternalLoad(equipmentTypeId),
            admitsAddedWeight = admitsAddedWeight,
            equipmentName = equipmentNamesById[equipmentTypeId],
        )
    }

    private suspend fun pairLoadProfile(
        exerciseId: Long,
        isBodyweight: Boolean,
        isIsometric: Boolean,
    ): PairLoadProfile {
        val admittedIds = exerciseDao.getEquipmentIdsByExercise(exerciseId).first()
        val options = equipmentTypeDao.getByIds(admittedIds).first()
            .map { EquipmentType(id = it.id, name = it.name) }
        return PairLoadProfile(options, isBodyweight, isIsometric)
    }

    private fun ExerciseSetData.toSessionSet() = SessionSet(equipmentTypeId, weightKg, reps)

    override suspend fun getSessionSummaryData(sessionId: Long): SessionSummaryData {
        val info = sessionSummaryInfo(sessionId)
        val exercises = sessionExerciseDao.getExercisesForSummary(sessionId)
        val pairs = sessionExerciseProgressionDao.getPairSummariesForSession(sessionId)
        return SessionSummaryData(
            info = info,
            exercises = exercises,
            pairs = pairs,
        )
    }

    /**
     * Una sesión en curso sin series se descarta al omitir el día: se abrió y no se entrenó
     * nada, así que dejarla viva bloquearía el inicio de las siguientes. Con series registradas
     * no se llega aquí — el caso de uso lo rechaza antes.
     */
    override suspend fun skipToday() {
        database.withTransaction {
            val activeSession = sessionDao.getActiveSession().first()
            if (activeSession != null && exerciseSetDao.countSetsInSession(activeSession.id) == 0) {
                sessionDao.delete(activeSession.id)
            }
            daySkipDao.upsert(DaySkipEntity(date = LocalDate.now().toString()))
        }
    }

    override suspend fun hasSetsInActiveSession(): Boolean {
        val activeSession = sessionDao.getActiveSession().first() ?: return false
        return exerciseSetDao.countSetsInSession(activeSession.id) > 0
    }

    override suspend fun getStaleActiveSessionId(): Long? =
        sessionDao.getStaleActiveSessionId(currentDateProvider.today().toString())

    override suspend fun discardSession(sessionId: Long) {
        sessionDao.delete(sessionId)
    }

    override suspend fun undoSkipToday() {
        daySkipDao.clear()
    }

    override suspend fun hasActiveSession(): Boolean =
        sessionDao.getActiveSession().first() != null

    override suspend fun hasActiveSessionForVersion(routineVersionId: Long): Boolean =
        sessionDao.hasActiveSessionForVersion(routineVersionId)

    override suspend fun getRoutineVersionIdBySessionId(sessionId: Long): Long =
        sessionDao.getRoutineVersionIdBySessionId(sessionId)

    override suspend fun getSessionHistory(): List<SessionHistoryItem> {
        // Real-load tonnage of every closed session, in one read (HU-49, CA-49.01).
        val tonnageBySession = exerciseSetDao.getRealLoadSetsOfClosedSessions()
            .groupBy { it.sessionId }
            .mapValues { (_, sets) -> sets.sumOf { it.tonnageKg } }
        return sessionDao.getClosedSessionsWithSummary().map { dto ->
            SessionHistoryItem(
                sessionId = dto.sessionId,
                date = dto.date,
                routineName = dto.routineName,
                versionNumber = dto.versionNumber,
                status = dto.status,
                totalTonnageKg = tonnageBySession[dto.sessionId] ?: 0.0,
            )
        }
    }

    /**
     * The session summary with its tonnage over the **real load** of every set (HU-49,
     * CA-49.01): the post-session summary and the session detail read the same figure.
     */
    private suspend fun sessionSummaryInfo(sessionId: Long): SessionSummaryInfo {
        val header = sessionDao.getSessionSummaryHeader(sessionId)
        val tonnageKg = exerciseSetDao.getRealLoadSetsBySession(sessionId).sumOf { it.tonnageKg }
        return SessionSummaryInfo(
            status = header.status,
            routineName = header.routineName,
            versionNumber = header.versionNumber,
            routineId = header.routineId,
            totalTonnageKg = tonnageKg,
            totalExercises = header.totalExercises,
            completedExercises = header.completedExercises,
        )
    }

    override suspend fun getSessionDetail(sessionId: Long): SessionDetail {
        val summaryInfo = sessionSummaryInfo(sessionId)
        val sessionEntity = sessionDao.getById(sessionId).first()
            ?: throw IllegalArgumentException("Session not found: $sessionId")
        val exerciseDtos = sessionExerciseDao.getExercisesForSessionDetail(sessionId)

        val exercises = exerciseDtos.map { dto ->
            val sets = exerciseSetDao.getSetsForSessionExercise(dto.sessionExerciseId).map { set ->
                SetData(
                    weightKg = set.weightKg,
                    reps = set.reps,
                    rir = set.rir,
                    captureUnit = WeightUnit.fromCode(set.captureUnit),
                    equipmentTypeName = set.equipmentTypeName,
                )
            }
            SessionDetailExercise(
                exerciseId = dto.exerciseId,
                exerciseName = dto.exerciseName,
                classification = dto.classification?.let { parseClassification(it) },
                sets = sets,
                isExtra = dto.isExtra,
                consolidationStreak = dto.consolidationStreak,
            )
        }
        // Los retiros repuestos no se anuncian: el ejercicio acabó estando en la sesión, y
        // decir que se retiró sería cierto y engañoso a la vez (CA-43.08).
        val withdrawnNames = sessionWithdrawalDao.getPendingBySession(sessionId)
            .map { it.exerciseName }

        return SessionDetail(
            sessionId = sessionId,
            date = sessionEntity.date,
            routineName = summaryInfo.routineName,
            versionNumber = summaryInfo.versionNumber,
            status = summaryInfo.status,
            totalTonnageKg = summaryInfo.totalTonnageKg,
            totalExercises = summaryInfo.totalExercises,
            completedExercises = summaryInfo.completedExercises,
            exercises = exercises,
            withdrawnExerciseNames = withdrawnNames,
        )
    }

    override suspend fun getExerciseHistory(exerciseId: Long): ExerciseHistoryData {
        val exercise = exerciseDao.getByIdOnce(exerciseId)
            ?: throw IllegalArgumentException("Exercise not found: $exerciseId")
        val historyDtos = sessionExerciseDao.getExerciseHistoryEntries(exerciseId)

        val entries = historyDtos.map { dto ->
            ExerciseHistoryEntry(
                date = dto.date,
                routineName = dto.routineName,
                versionNumber = dto.versionNumber,
                equipmentTypeName = dto.equipmentTypeName,
                avgWeightKg = dto.avgWeightKg,
                totalReps = dto.totalReps,
                avgRir = dto.avgRir,
                classification = dto.classification?.let { parseClassification(it) },
                consolidationStreak = dto.consolidationStreak,
            )
        }

        // Solo los implementos con los que se ha entrenado de verdad: un ejercicio que
        // admite varios pero se ha hecho con uno solo muestra ese uno, sin selectores
        // vacíos ni agrupaciones sin datos (CA-39.08). El orden es el de la consulta.
        val equipmentOptions = entries.map { it.equipmentTypeName }.distinct()

        // El estado del ciclo de vida es del par (CA-40.01), así que se entrega uno por
        // implemento y la pantalla muestra el del que tenga seleccionado. Un implemento sin
        // estado persistido queda fuera del mapa en vez de entrar como `NO_HISTORY`: el
        // selector solo ofrece los que tienen historial.
        val progressionStatusByEquipment = exerciseProgressionDao
            .getPairStatesByExercise(exerciseId)
            .associate { it.equipmentTypeName to it.status }

        return ExerciseHistoryData(
            exerciseName = exercise.name,
            progressionStatusByEquipment = progressionStatusByEquipment,
            isBodyweight = exercise.isBodyweight == 1,
            isIsometric = exercise.isIsometric == 1,
            equipmentOptions = equipmentOptions,
            entries = entries,
        )
    }

    private fun parseClassification(value: String): ProgressionClassification? {
        return try {
            ProgressionClassification.valueOf(value)
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private suspend fun evaluateLowProgressionRate(today: String) {
        val startDate = LocalDate.now()
            .minusWeeks(AlertThresholdRule.PROGRESSION_WINDOW_WEEKS)
            .toString()
        val counts = sessionExerciseDao.getClassificationCountsByPeriod(startDate)

        for (exerciseCount in counts) {
            val exerciseId = exerciseCount.exerciseId

            // An incomplete window emits nothing at all, not even a notice of missing
            // data: a ratio over one or two sessions is a coin toss, not a rate.
            if (exerciseCount.totalCount < AlertThresholdRule.PROGRESSION_MIN_OBSERVATIONS) {
                continue
            }

            val rate = ProgressionRateRule.calculate(
                exerciseCount.positiveCount,
                exerciseCount.totalCount,
            )
            val difficulty = ProgressionDifficulty.fromCode(
                exerciseCount.progressionDifficulty,
            )
            val level = AlertThresholdRule.progressionLevel(rate, difficulty)

            alertDao.resolveByExerciseAndType(exerciseId, "LOW_PROGRESSION_RATE", today)
            if (level != null) {
                alertDao.insert(
                    AlertEntity(
                        type = "LOW_PROGRESSION_RATE",
                        level = level,
                        exerciseId = exerciseId,
                        message = AlertNarrativeRule.progressionRateHeadline(
                            exerciseCount.exerciseName,
                            rate.toInt(),
                            AlertThresholdRule.PROGRESSION_WINDOW_WEEKS,
                        ),
                        isActive = 1,
                        createdAt = today,
                    ),
                )
            }
        }
    }

    private suspend fun evaluateRirOutOfRange(today: String) {
        val window = AlertThresholdRule.RIR_SUSTAINED_SESSIONS
        val routines = routineDao.getAllOnce()
        for (routine in routines) {
            val sessionIds = sessionDao.getSessionIdsByRoutineInRange(routine.id, window)
            if (sessionIds.size < window) continue

            val rirValuesPerSession = sessionIds.map { sessionId ->
                exerciseSetDao.getRirValuesBySessionIds(listOf(sessionId))
            }
            if (rirValuesPerSession.any { it.isEmpty() }) continue

            val averages = rirValuesPerSession.map { AvgRirRule.calculate(it) }
            val allLow = averages.all { AlertThresholdRule.isRirLow(it) }
            val allHigh = averages.all { AlertThresholdRule.isRirHigh(it) }

            if (allLow || allHigh) {
                alertDao.resolveByRoutineAndType(routine.id, "RIR_OUT_OF_RANGE", today)
                alertDao.insert(
                    AlertEntity(
                        type = "RIR_OUT_OF_RANGE",
                        level = "MEDIUM_ALERT",
                        routineId = routine.id,
                        message = AlertNarrativeRule.rirHeadline(
                            routine.name,
                            AvgRirRule.calculate(rirValuesPerSession.flatten()),
                            allLow,
                            window,
                        ),
                        isActive = 1,
                        createdAt = today,
                    ),
                )
            } else {
                val allOptimal = averages.none { AlertThresholdRule.isRirOutOfRange(it) }
                if (allOptimal) {
                    alertDao.resolveByRoutineAndType(
                        routine.id,
                        "RIR_OUT_OF_RANGE",
                        today,
                    )
                }
            }
        }
    }

    private suspend fun findNextNonEmptyVersion(
        routineId: Long,
        currentVersionNumber: Int,
    ): Int {
        val allVersions = routineVersionDao.getVersionNumbersByRoutineId(routineId)
        if (allVersions.isEmpty()) return currentVersionNumber
        val sorted = allVersions.sorted()
        val startIdx = sorted.indexOf(currentVersionNumber)
        for (offset in 1..sorted.size) {
            val candidate = sorted[(startIdx + offset) % sorted.size]
            val rv = routineVersionDao.getByRoutineIdAndVersion(routineId, candidate)
            if (rv != null && planAssignmentDao.countExercisesForRoutineVersion(rv.id) > 0) {
                return candidate
            }
        }
        return currentVersionNumber
    }

    private suspend fun evaluateLowAdherence(today: String) {
        val firstSessionDate = sessionDao.getFirstSessionDate() ?: return
        val todayDate = LocalDate.now()
        // Two consecutive weeks is the shortest window that tells a drop in adherence
        // apart from one bad week, so nothing is evaluated with less history than that.
        val minHistoryDays = AlertThresholdRule.ADHERENCE_ALERT_WEEKS * DAYS_PER_WEEK.toLong()
        if (ChronoUnit.DAYS.between(
                LocalDate.parse(firstSessionDate), todayDate,
            ) < minHistoryDays
        ) return

        val profile = profileDao.getProfile().first() ?: return
        val weeklyFrequency = profile.weeklyFrequency

        // Index 0 is last week, and the list walks backwards from there.
        val weeklyAdherence = (1..AlertThresholdRule.ADHERENCE_LOOKBACK_WEEKS).map { weeksAgo ->
            val weekDate = todayDate.minusWeeks(weeksAgo.toLong())
            val weekStart = weekDate.with(DayOfWeek.MONDAY).toString()
            val weekEnd = weekDate.with(DayOfWeek.SUNDAY).toString()
            AdherenceRule.calculate(
                sessionDao.countSessionsInWeek(weekStart, weekEnd),
                weeklyFrequency,
            )
        }
        val consecutiveLowWeeks = weeklyAdherence
            .takeWhile { AlertThresholdRule.isAdherenceLow(it) }
            .size
        val level = AlertThresholdRule.adherenceLevel(consecutiveLowWeeks)

        alertDao.resolveAllByType("LOW_ADHERENCE", today)
        if (level != null) {
            alertDao.insert(
                AlertEntity(
                    type = "LOW_ADHERENCE",
                    level = level,
                    message = AlertNarrativeRule.adherenceHeadline(
                        weeklyAdherence.first().toInt(),
                        consecutiveLowWeeks,
                    ),
                    isActive = 1,
                    createdAt = today,
                ),
            )
        }
    }

    private suspend fun evaluateTonnageDrop(today: String) {
        val closedSessions = sessionDao.getClosedSessionsOrdered()
        val routineCount = routineDao.countRoutines()
        val cycleSize = if (routineCount > 0) routineCount else 1
        val completeMicrocycles = closedSessions.chunked(cycleSize).filter { it.size == cycleSize }
        if (completeMicrocycles.size < 2) return

        val currentMicrocycle = completeMicrocycles.last()
        val previousMicrocycle = completeMicrocycles[completeMicrocycles.size - 2]

        // The pairs whose working weight changed in the evaluated microcycle do not enter the
        // comparison, neither in this microcycle nor in the previous one (CA-53.11).
        val weightChangedPairs = sessionExerciseProgressionDao
            .getWeightChangedPairsBySessionIds(currentMicrocycle.map { it.id })
            .toSet()
        val currentTonnage = TonnageRule.microcycleTonnage(
            exerciseSetDao.getTonnageDataBySessionIds(currentMicrocycle.map { it.id }),
            weightChangedPairs,
        )
        val previousTonnage = TonnageRule.microcycleTonnage(
            exerciseSetDao.getTonnageDataBySessionIds(previousMicrocycle.map { it.id }),
            weightChangedPairs,
        )

        val allMuscleGroups = (currentTonnage.keys + previousTonnage.keys).toSet()
        for (muscleGroup in allMuscleGroups) {
            val prev = previousTonnage[muscleGroup] ?: 0.0
            val curr = currentTonnage[muscleGroup] ?: 0.0
            if (prev <= 0.0) continue

            val dropPercentage = ((prev - curr) / prev) * 100.0
            val level = AlertThresholdRule.tonnageLevel(dropPercentage)

            if (level != null) {
                alertDao.resolveByMuscleGroupAndType(muscleGroup, "TONNAGE_DROP", today)
                val message = AlertNarrativeRule.tonnageHeadline(
                    muscleGroup,
                    dropPercentage.toInt(),
                    AlertThresholdRule.TONNAGE_MICROCYCLES,
                )
                alertDao.insert(
                    AlertEntity(
                        type = "TONNAGE_DROP",
                        level = level,
                        muscleGroup = muscleGroup,
                        message = message,
                        isActive = 1,
                        createdAt = today,
                    ),
                )
            } else {
                alertDao.resolveByMuscleGroupAndType(muscleGroup, "TONNAGE_DROP", today)
            }
        }
    }

    private suspend fun evaluateRoutineInactivity(today: String, currentRoutineId: Long) {
        val routines = routineDao.getAllOnce()
        for (routine in routines) {
            if (routine.id == currentRoutineId) {
                alertDao.resolveByRoutineAndType(routine.id, "ROUTINE_INACTIVITY", today)
                continue
            }

            val lastDate = sessionDao.getLastSessionDateByRoutine(routine.id)
            if (lastDate == null) {
                alertDao.resolveByRoutineAndType(routine.id, "ROUTINE_INACTIVITY", today)
                continue
            }
            val daysSince = ChronoUnit.DAYS.between(
                LocalDate.parse(lastDate),
                LocalDate.now(),
            )
            val level = AlertThresholdRule.inactivityLevel(daysSince)

            if (level != null) {
                alertDao.resolveByRoutineAndType(routine.id, "ROUTINE_INACTIVITY", today)
                alertDao.insert(
                    AlertEntity(
                        type = "ROUTINE_INACTIVITY",
                        level = level,
                        routineId = routine.id,
                        message = AlertNarrativeRule.inactivityHeadline(
                            routine.name,
                            daysSince,
                        ),
                        isActive = 1,
                        createdAt = today,
                    ),
                )
            } else {
                alertDao.resolveByRoutineAndType(routine.id, "ROUTINE_INACTIVITY", today)
            }
        }
    }

    override fun getSessionPreviewExercises(
        routineVersionId: Long,
    ): Flow<List<SessionPreviewExercise>> {
        return planAssignmentDao.getPreviewByRoutineVersionId(routineVersionId).map { dtos ->
            // HU-25: a slot may have multiple alternatives. The preview shows ONE entry per slot
            // (the primary exercise: lowest sort_order). dtos are already ORDER BY sort_order ASC,
            // so groupBy preserves that order and first() picks the primary.
            dtos.groupBy { it.slot }.values.map { slotDtos -> slotDtos.first() }.map { dto ->
                // The pair the set form would preselect at the start of the session: the plan's
                // suggestion, else the last implement used (HU-54, CA-54.07).
                val profile = pairLoadProfile(dto.exerciseId, dto.isBodyweight == 1, dto.isIsometric == 1)
                val equipmentTypeId = preselectEquipment(
                    lastInSession = null,
                    planSuggestion = dto.suggestedEquipmentTypeId,
                    exerciseId = dto.exerciseId,
                    equipmentOptions = profile.options,
                ).first
                val shown = displayedPair(
                    exerciseId = dto.exerciseId,
                    equipmentTypeId = equipmentTypeId,
                    inRange = dto.isIsometric == 0 && dto.isToTechnicalFailure == 0,
                    profile = profile,
                    sessionExerciseId = null,
                    sessionSets = emptyList(),
                    currentSessionId = NO_SESSION_ID,
                )
                SessionPreviewExercise(
                    exerciseId = dto.exerciseId,
                    exerciseName = dto.exerciseName,
                    equipmentTypes = dto.equipmentTypes.toAggregatedList(),
                    muscleZones = dto.muscleZones.toAggregatedList().joinToString(", "),
                    sets = dto.sets,
                    reps = dto.reps,
                    isBodyweight = dto.isBodyweight == 1,
                    isIsometric = dto.isIsometric == 1,
                    isToTechnicalFailure = dto.isToTechnicalFailure == 1,
                    lastWeightKg = shown.lastWeightKg,
                    muscleGroup = dto.muscleGroup,
                    rangeSignal = shown.rangeSignal,
                )
            }
        }
    }

    private companion object {
        const val DAYS_PER_WEEK = 7

        /** No session id is 0: the preview reads the pair's history without excluding any. */
        const val NO_SESSION_ID = 0L
    }
}
