package com.estebancoloradogonzalez.tension.domain.usecase.session

import com.estebancoloradogonzalez.tension.domain.model.ExercisePairSummary
import com.estebancoloradogonzalez.tension.domain.model.ExerciseSummaryItem
import com.estebancoloradogonzalez.tension.domain.model.ProgressionClassification
import com.estebancoloradogonzalez.tension.domain.model.SessionSummary
import com.estebancoloradogonzalez.tension.domain.repository.CardioRepository
import com.estebancoloradogonzalez.tension.domain.repository.SessionRepository
import com.estebancoloradogonzalez.tension.domain.rules.ActionSignalRule
import com.estebancoloradogonzalez.tension.domain.rules.ConsolidationStreak
import com.estebancoloradogonzalez.tension.domain.rules.ExternalLoadRule
import com.estebancoloradogonzalez.tension.domain.rules.HypertrophyRangeRule
import com.estebancoloradogonzalez.tension.domain.rules.RangeSignal
import javax.inject.Inject

class GetSessionSummaryUseCase @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val cardioRepository: CardioRepository,
) {
    suspend operator fun invoke(sessionId: Long): SessionSummary {
        val data = sessionRepository.getSessionSummaryData(sessionId)
        val pairsBySessionExercise = data.pairs.groupBy { it.sessionExerciseId }

        val items = data.exercises.map { dto ->
            val classification = dto.classification?.let {
                ProgressionClassification.valueOf(it)
            }

            // Un renglón por implemento efectivamente usado (CA-40.02). La señal se resuelve
            // **por par**, con la carga que el motor prescribió para ese par: mostrar la del
            // ejercicio devolvería a la pantalla el peso de otro implemento, que es
            // exactamente el defecto que esta historia corrige.
            val pairDtos = pairsBySessionExercise[dto.sessionExerciseId].orEmpty()
            val pairs = pairDtos.map { pair ->
                val pairClassification = pair.classification?.let {
                    ProgressionClassification.valueOf(it)
                }
                val rangeSignal = rangeSignalOf(
                    topRangeStreak = pair.topRangeStreak,
                    equipmentName = pair.equipmentTypeName,
                    admitsAddedWeight = pair.admitsAddedWeight,
                    isBodyweight = dto.isBodyweight == 1,
                    isIsometric = dto.isIsometric == 1,
                )
                ExercisePairSummary(
                    equipmentTypeId = pair.equipmentTypeId,
                    equipmentTypeName = pair.equipmentTypeName,
                    classification = pairClassification,
                    signal = ActionSignalRule.resolve(
                        classification = pairClassification,
                        isBodyweight = dto.isBodyweight == 1,
                        isIsometric = dto.isIsometric == 1,
                        totalReps = pair.totalReps,
                        previousTotalReps = pair.previousTotalReps,
                        setCount = pair.setCount,
                        isMastered = dto.isMastered == 1,
                        rangeSignal = rangeSignal,
                    ),
                    weightKg = pair.avgWeightKg,
                    completedSets = pair.setCount,
                    consolidationStreak = pair.topRangeStreak
                        .takeIf { pairClassification == ProgressionClassification.CONSOLIDATION },
                )
            }

            // With a single implement the exercise's signal is its pair's, and the range signal
            // prevails (HU-46). With several, each line carries its own and the exercise's is
            // still resolved over its consolidated reading (CA-40.08). None carries a proposed
            // weight (HU-54, CA-54.02).
            val signal = pairs.singleOrNull()?.signal ?: ActionSignalRule.resolve(
                classification = classification,
                isBodyweight = dto.isBodyweight == 1,
                isIsometric = dto.isIsometric == 1,
                totalReps = dto.totalReps,
                previousTotalReps = dto.previousTotalReps,
                setCount = dto.setCount,
                isMastered = dto.isMastered == 1,
            )

            ExerciseSummaryItem(
                exerciseId = dto.exerciseId,
                name = dto.exerciseName,
                classification = classification,
                signal = signal,
                weightKg = dto.avgWeightKg,
                isBodyweight = dto.isBodyweight == 1,
                isIsometric = dto.isIsometric == 1,
                isMastered = dto.isMastered == 1,
                completedSets = dto.setCount,
                prescribedSets = dto.prescribedSets,
                pairs = pairs,
                // The consolidated «Consolidación» is the best pair's: its «n de 4» is the
                // highest streak among the consolidating pairs (HU-53).
                consolidationStreak = pairs.mapNotNull { it.consolidationStreak }.maxOrNull()
                    .takeIf { classification == ProgressionClassification.CONSOLIDATION },
            )
        }

        return SessionSummary(
            status = data.info.status,
            routineName = data.info.routineName,
            versionNumber = data.info.versionNumber,
            totalTonnageKg = data.info.totalTonnageKg,
            completedExercises = data.info.completedExercises,
            totalExercises = data.info.totalExercises,
            exercises = items,
            cardio = cardioRepository.getRecord(sessionId),
            cardioStageReached = cardioRepository.getStageReached(sessionId),
        )
    }

    /**
     * The 8–12 range signal of the pair in this close (HU-46, HU-53, HU-54): «Consolidando»
     * from 1 to 3, and at 4 de 4 «Es momento de subir el peso» or «…agregar lastre», never with
     * a number (CA-54.01). There is no «Bajar peso» any more: the weight was corrected in the
     * moment (CA-54.06).
     *
     * `null` when the close did not read the pair by the range — isometric and
     * technical-failure exercises, whose streak is not persisted — and when the pair cannot
     * earn a raise: no external load and no «Peso Añadido», or the `Máquina de Dominadas
     * Asistidas` (CA-54.12). In those cases the summary keeps the reading of always.
     */
    @Suppress("LongParameterList")
    private fun rangeSignalOf(
        topRangeStreak: Int?,
        equipmentName: String,
        admitsAddedWeight: Boolean,
        isBodyweight: Boolean,
        isIsometric: Boolean,
    ): RangeSignal? {
        val streak = topRangeStreak ?: return null
        val hasExternalLoad = ExternalLoadRule.isCaptureEnabled(
            isBodyweight = isBodyweight,
            isIsometric = isIsometric,
            equipmentName = equipmentName,
        )
        val canEarnRaise = ExternalLoadRule.canEarnRaise(hasExternalLoad, admitsAddedWeight, equipmentName)
        if (!canEarnRaise) return null
        return HypertrophyRangeRule.sessionSignal(
            streak = ConsolidationStreak(count = streak, weightKg = null),
            hasExternalLoad = hasExternalLoad,
            canEarnRaise = canEarnRaise,
        )
    }
}
