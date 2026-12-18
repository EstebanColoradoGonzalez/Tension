package com.estebancoloradogonzalez.tension.domain.usecase.catalog

import com.estebancoloradogonzalez.tension.domain.model.EquipmentType
import com.estebancoloradogonzalez.tension.domain.repository.ExerciseRepository
import com.estebancoloradogonzalez.tension.domain.util.EquipmentNameError
import com.estebancoloradogonzalez.tension.domain.util.EquipmentNameValidator
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** The typed name was rejected; [error] says why, so the form can say it next to the field. */
class InvalidEquipmentNameException(
    val error: EquipmentNameError,
) : IllegalArgumentException("Invalid equipment name: $error")

/**
 * Creates an equipment typed by the trainee from the exercise form (HU-52, CA-52.05).
 *
 * Without a generic `Máquina`, a machine missing from the catalog has to be created on the
 * spot instead of logging sets with the wrong equipment. The name is validated here, in the
 * domain, against every existing equipment (CA-52.06, CA-52.07), and the **normalized** name
 * is the one stored (CA-52.08). The new equipment gets the next id, so it is listed after the
 * catalog, in creation order, and is available to every exercise from then on.
 *
 * A rejected name fails with [InvalidEquipmentNameException] and writes nothing; a storage
 * failure is returned as the repository's failed [Result].
 */
class CreateEquipmentTypeUseCase @Inject constructor(
    private val exerciseRepository: ExerciseRepository,
) {
    suspend operator fun invoke(name: String): Result<EquipmentType> {
        val existingNames = exerciseRepository.getAllEquipmentTypes().first().map { it.name }
        EquipmentNameValidator.validate(name, existingNames)?.let { error ->
            return Result.failure(InvalidEquipmentNameException(error))
        }
        val normalized = EquipmentNameValidator.normalize(name)
        return exerciseRepository.createEquipmentType(normalized)
            .map { id -> EquipmentType(id = id, name = normalized) }
    }
}
