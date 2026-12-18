package com.estebancoloradogonzalez.tension.domain.usecase.routine

import com.estebancoloradogonzalez.tension.domain.repository.RoutineRepository
import javax.inject.Inject

class DeleteRoutineVersionUseCase @Inject constructor(
    private val routineRepository: RoutineRepository,
) {

    suspend operator fun invoke(versionId: Long, routineId: Long) {
        require(routineRepository.countVersionsByRoutine(routineId) > 1) {
            "No se puede eliminar la última versión"
        }
        require(!routineRepository.hasSessionsForVersion(versionId)) {
            "No se puede eliminar una versión con historial de sesiones"
        }
        routineRepository.deleteVersion(versionId, routineId)
    }
}
