package com.estebancoloradogonzalez.tension.domain.usecase.routine

import com.estebancoloradogonzalez.tension.domain.repository.RoutineRepository
import javax.inject.Inject

class CreateRoutineVersionUseCase @Inject constructor(
    private val routineRepository: RoutineRepository,
) {

    suspend operator fun invoke(routineId: Long) {
        routineRepository.createVersion(routineId)
    }
}
