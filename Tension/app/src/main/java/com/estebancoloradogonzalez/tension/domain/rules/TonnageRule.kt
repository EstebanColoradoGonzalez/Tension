package com.estebancoloradogonzalez.tension.domain.rules

import com.estebancoloradogonzalez.tension.domain.model.ExercisePairKey
import com.estebancoloradogonzalez.tension.domain.model.SetForTonnage
import com.estebancoloradogonzalez.tension.domain.model.SetTonnageData

object TonnageRule {

    fun calculateForMuscleGroup(
        sets: List<SetForTonnage>,
    ): Map<String, Double> {
        return sets.groupBy { it.muscleGroup }
            .mapValues { (_, groupSets) ->
                groupSets.sumOf { it.weightKg * it.reps }
            }
    }

    /**
     * Real-load tonnage per muscle group of one microcycle, **for the tonnage-drop
     * comparison** (HU-53, CA-53.11).
     *
     * [excludedPairs] are the (exercise, implement) pairs whose working weight changed in the
     * evaluated microcycle — raised, or lowered into a «Peso ajustado». Their tonnage moved
     * because the weight did, not because the effort fell, so the caller passes the same set
     * for **both** microcycles and the pair simply does not enter the comparison. A drop of
     * reps with the same weight still does: it is a real drop of volume.
     */
    fun microcycleTonnage(
        sets: List<SetTonnageData>,
        excludedPairs: Set<ExercisePairKey>,
    ): Map<String, Double> = calculateForMuscleGroup(
        sets.filterNot { it.pair in excludedPairs }
            .map { SetForTonnage(it.realLoadKg, it.reps, it.muscleGroup) },
    )
}
