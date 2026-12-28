package com.estebancoloradogonzalez.tension.domain.usecase.session

import com.estebancoloradogonzalez.tension.data.local.dao.ExerciseSummaryDto
import com.estebancoloradogonzalez.tension.data.local.dao.SessionPairSummaryDto
import com.estebancoloradogonzalez.tension.data.local.dao.SessionSummaryInfo
import com.estebancoloradogonzalez.tension.data.repository.model.SessionSummaryData
import com.estebancoloradogonzalez.tension.domain.model.ActionSignal
import com.estebancoloradogonzalez.tension.domain.model.CardioRecord
import com.estebancoloradogonzalez.tension.domain.model.CardioStage
import com.estebancoloradogonzalez.tension.domain.model.CardioType
import com.estebancoloradogonzalez.tension.domain.model.ProgressionClassification
import com.estebancoloradogonzalez.tension.domain.repository.CardioRepository
import com.estebancoloradogonzalez.tension.domain.repository.SessionRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GetSessionSummaryUseCaseTest {

    private val repository: SessionRepository = mockk()
    private val cardioRepository: CardioRepository = mockk<CardioRepository>().also {
        coEvery { it.getRecord(any()) } returns null
        coEvery { it.getStageReached(any()) } returns null
    }
    private val useCase = GetSessionSummaryUseCase(repository, cardioRepository)

    private val sessionId = 7L
    private val sessionExerciseId = 70L

    private val info = SessionSummaryInfo(
        status = "COMPLETED",
        routineName = "Push",
        versionNumber = 1,
        routineId = 1L,
        totalTonnageKg = 2148.5,
        totalExercises = 4,
        completedExercises = 4,
    )

    private fun exercise(
        classification: String? = "POSITIVE_PROGRESSION",
        avgWeightKg: Double = 10.0,
        setCount: Int = 4,
    ) = ExerciseSummaryDto(
        sessionExerciseId = sessionExerciseId,
        exerciseId = 10L,
        exerciseName = "Elevación Lateral",
        classification = classification,
        isBodyweight = 0,
        isIsometric = 0,
        avgWeightKg = avgWeightKg,
        totalReps = 40,
        setCount = setCount,
        prescribedSets = 4,
        isMastered = 0,
        muscleGroup = "Hombro",
        previousTotalReps = 38,
    )

    private fun pair(
        equipmentTypeId: Long,
        equipmentTypeName: String,
        classification: String?,
        avgWeightKg: Double = 10.0,
        setCount: Int = 2,
        topRangeStreak: Int? = null,
        admitsAddedWeight: Boolean = false,
    ) = SessionPairSummaryDto(
        sessionExerciseId = sessionExerciseId,
        exerciseId = 10L,
        equipmentTypeId = equipmentTypeId,
        equipmentTypeName = equipmentTypeName,
        classification = classification,
        avgWeightKg = avgWeightKg,
        totalReps = 20,
        setCount = setCount,
        previousTotalReps = 19,
        topRangeStreak = topRangeStreak,
        admitsAddedWeight = admitsAddedWeight,
    )

    // ----- CA-55.07 / CA-55.09 (QA-12, QA-14): the cardio is added and nothing else moves -----

    @Test
    fun `given a session with bicycle, when building the summary, then only the cardio is added`() = runTest {
        // Given
        val record = CardioRecord("Bicicleta Estática", CardioType.ZONE_2, performedSeconds = 600, plannedSeconds = 900)
        coEvery { repository.getSessionSummaryData(sessionId) } returns SessionSummaryData(
            info = info,
            exercises = listOf(exercise()),
            pairs = emptyList(),
        )
        val withoutCardio = useCase(sessionId)

        // When
        coEvery { cardioRepository.getRecord(sessionId) } returns record
        val withCardio = useCase(sessionId)

        // Then
        assertNull(withoutCardio.cardio)
        assertEquals(withoutCardio.copy(cardio = record), withCardio)
    }

    // ----- CA-56.04, CA-56.10 (QA-05, QA-13) -----

    @Test
    fun `given the session that enters full pace, when building the summary, then only its notice is new`() = runTest {
        // Given
        coEvery { repository.getSessionSummaryData(sessionId) } returns SessionSummaryData(
            info = info,
            exercises = listOf(exercise()),
            pairs = emptyList(),
        )
        val withoutNotice = useCase(sessionId)

        // When
        coEvery { cardioRepository.getStageReached(sessionId) } returns CardioStage.FULL_PACE
        val withNotice = useCase(sessionId)

        // Then
        assertNull(withoutNotice.cardioStageReached)
        assertEquals(withoutNotice.copy(cardioStageReached = CardioStage.FULL_PACE), withNotice)
    }

    // ----- CA-40.02: un renglón por implemento ejecutado -----

    @Test
    fun `given two implements in one session, when building the summary, then there are two lines`() =
        runTest {
            // Given — mancuerna progresó y polea se estrena
            coEvery { repository.getSessionSummaryData(sessionId) } returns SessionSummaryData(
                info = info,
                exercises = listOf(exercise()),
                pairs = listOf(
                    pair(6L, "Mancuerna", "POSITIVE_PROGRESSION", avgWeightKg = 12.0),
                    pair(8L, "Polea", null, avgWeightKg = 8.0),
                ),
            )

            // When
            val summary = useCase(sessionId)

            // Then
            val item = summary.exercises.single()
            assertEquals(2, item.pairs.size)
            assertEquals("Mancuerna", item.pairs[0].equipmentTypeName)
            assertEquals(
                ProgressionClassification.POSITIVE_PROGRESSION,
                item.pairs[0].classification,
            )
            // El estreno de la polea es Sin Historial, nunca una regresión
            assertEquals("Polea", item.pairs[1].equipmentTypeName)
            assertNull(item.pairs[1].classification)
            assertTrue(item.pairs[1].signal is ActionSignal.FirstSession)
        }

    @Test
    fun `given the pairs classify differently, when building the summary, then each keeps its own weight`() =
        runTest {
            coEvery { repository.getSessionSummaryData(sessionId) } returns SessionSummaryData(
                info = info,
                exercises = listOf(exercise()),
                pairs = listOf(
                    pair(6L, "Mancuerna", "POSITIVE_PROGRESSION", avgWeightKg = 12.0),
                    pair(8L, "Polea", "MAINTENANCE", avgWeightKg = 8.0),
                ),
            )

            val item = useCase(sessionId).exercises.single()

            assertEquals(12.0, item.pairs[0].weightKg, 0.001)
            assertEquals(8.0, item.pairs[1].weightKg, 0.001)
        }

    // ----- Each pair line shows its own signal (HU-54: without a number) -----

    @Test
    fun `given each pair has its own streak, when building the signal, then each line shows its own`() =
        runTest {
            // Given — the dumbbell reaches 4 de 4 and the cable is at 2 de 4
            coEvery { repository.getSessionSummaryData(sessionId) } returns SessionSummaryData(
                info = info,
                exercises = listOf(exercise()),
                pairs = listOf(
                    pair(6L, "Mancuerna", "CONSOLIDATION", avgWeightKg = 12.5, topRangeStreak = 4),
                    pair(8L, "Polea", "CONSOLIDATION", avgWeightKg = 8.0, topRangeStreak = 2),
                ),
            )

            // When
            val item = useCase(sessionId).exercises.single()

            // Then — each line with its own signal; the raise never carries a weight (CA-54.01)
            assertEquals(ActionSignal.IncreaseLoad(4), item.pairs[0].signal)
            assertEquals(ActionSignal.Consolidating(2), item.pairs[1].signal)
        }

    // ----- CA-40.08: con un solo implemento la pantalla es la de siempre -----

    @Test
    fun `given a single implement, when building the summary, then there is one pair and the same signal`() =
        runTest {
            coEvery { repository.getSessionSummaryData(sessionId) } returns SessionSummaryData(
                info = info,
                exercises = listOf(exercise(avgWeightKg = 70.0)),
                pairs = listOf(
                    pair(4L, "Barra", "CONSOLIDATION", avgWeightKg = 70.0, setCount = 4, topRangeStreak = 3),
                ),
            )

            val item = useCase(sessionId).exercises.single()

            assertEquals(1, item.pairs.size)
            // La señal del ejercicio coincide con la de su único par
            assertEquals(item.pairs.single().signal, item.signal)
            assertEquals(ActionSignal.Consolidating(3), item.signal)
        }

    // ----- CA-40.04: el ejercicio muestra la lectura consolidada -----

    @Test
    fun `given one pair progressed, when reading the exercise, then the consolidated classification is progression`() =
        runTest {
            // La consolidación la resuelve el motor al cerrar; el resumen la lee tal cual.
            coEvery { repository.getSessionSummaryData(sessionId) } returns SessionSummaryData(
                info = info,
                exercises = listOf(exercise(classification = "POSITIVE_PROGRESSION")),
                pairs = listOf(
                    pair(6L, "Mancuerna", "POSITIVE_PROGRESSION"),
                    pair(8L, "Polea", "REGRESSION"),
                ),
            )

            val item = useCase(sessionId).exercises.single()

            assertEquals(
                ProgressionClassification.POSITIVE_PROGRESSION,
                item.classification,
            )
        }

    @Test
    fun `given no pair rows, when building the summary, then the exercise line still resolves`() =
        runTest {
            // A session without per-pair classification: the exercise line must still be
            // presentable.
            coEvery { repository.getSessionSummaryData(sessionId) } returns SessionSummaryData(
                info = info,
                exercises = listOf(exercise(classification = null)),
                pairs = emptyList(),
            )

            val item = useCase(sessionId).exercises.single()

            assertTrue(item.pairs.isEmpty())
            assertTrue(item.signal is ActionSignal.FirstSession)
        }

    // ----- HU-51: the summary never suggests a deload (CA-51.03, QA-05) -----

    @Test
    fun `given an exercise that regressed, when building the summary, then it shows the current regression signal`() =
        runTest {
            // Given
            coEvery { repository.getSessionSummaryData(sessionId) } returns SessionSummaryData(
                info = info,
                exercises = listOf(exercise(classification = "REGRESSION")),
                pairs = emptyList(),
            )

            // When
            val item = useCase(sessionId).exercises.single()

            // Then — never «Considerar descarga» nor «Sesión de descarga»
            assertEquals(ActionSignal.MaintainLoad("Mantener carga"), item.signal)
        }

    // ----- HU-46: la señal de rango 8–12 manda sobre la comparación con la sesión anterior -----

    private suspend fun singlePairSignal(pair: SessionPairSummaryDto, classification: String? = null): ActionSignal {
        coEvery { repository.getSessionSummaryData(sessionId) } returns SessionSummaryData(
            info = info,
            exercises = listOf(exercise(classification = classification)),
            pairs = listOf(pair),
        )
        return useCase(sessionId).exercises.single().signal
    }

    @Test
    fun `given a first consolidation, when building the summary, then it is consolidating 1 of 4`() =
        runTest {
            // HU-53, QA-06 S1: «Consolidando — sesión 1 de 4 con 12 en todas las series»
            val signal = singlePairSignal(
                pair(6L, "Mancuerna", "CONSOLIDATION", topRangeStreak = 1),
                classification = "CONSOLIDATION",
            )
            assertEquals(ActionSignal.Consolidating(1), signal)
        }

    @Test
    fun `given a consolidation, when building the summary, then the item and the pair carry its n of 4`() =
        runTest {
            // HU-53, QA-21: «Consolidación 2 de 4»
            coEvery { repository.getSessionSummaryData(sessionId) } returns SessionSummaryData(
                info = info,
                exercises = listOf(exercise(classification = "CONSOLIDATION")),
                pairs = listOf(
                    pair(6L, "Mancuerna", "CONSOLIDATION", topRangeStreak = 2),
                ),
            )

            val item = useCase(sessionId).exercises.single()

            assertEquals(ProgressionClassification.CONSOLIDATION, item.classification)
            assertEquals(2, item.consolidationStreak)
            assertEquals(2, item.pairs.single().consolidationStreak)
        }

    @Test
    fun `given a progression, when building the summary, then no consolidation streak is shown`() =
        runTest {
            coEvery { repository.getSessionSummaryData(sessionId) } returns SessionSummaryData(
                info = info,
                exercises = listOf(exercise(classification = "PROGRESSION")),
                pairs = listOf(
                    pair(6L, "Mancuerna", "PROGRESSION", topRangeStreak = 0),
                ),
            )

            val item = useCase(sessionId).exercises.single()

            assertEquals(ProgressionClassification.PROGRESSION, item.classification)
            assertNull(item.consolidationStreak)
            assertEquals(ActionSignal.WithinRange, item.signal)
        }

    @Test
    fun `given a weight adjusted in the moment, when building the summary, then there is no lower-weight signal`() =
        runTest {
            // HU-54 QA-10, QA-12: the correction was made in the moment (CA-54.06)
            val signal = singlePairSignal(
                pair(6L, "Mancuerna", "WEIGHT_ADJUSTED", topRangeStreak = 0),
                classification = "WEIGHT_ADJUSTED",
            )
            assertEquals(ActionSignal.WithinRange, signal)
        }

    @Test
    fun `given the fourth consolidation, when building the summary, then it is time to raise without a number`() =
        runTest {
            // HU-54 QA-01, QA-03: «Es momento de subir el peso — tú eliges cuánto»
            val signal = singlePairSignal(
                pair(6L, "Mancuerna", "CONSOLIDATION", avgWeightKg = 60.0, topRangeStreak = 4),
                classification = "CONSOLIDATION",
            )
            assertEquals(ActionSignal.IncreaseLoad(4), signal)
        }

    @Test
    fun `given a session within the range, when building the summary, then keep within the range`() = runTest {
        // QA-02
        val signal = singlePairSignal(
            pair(6L, "Mancuerna", "MAINTENANCE", topRangeStreak = 0),
            classification = "MAINTENANCE",
        )
        assertEquals(ActionSignal.WithinRange, signal)
    }

    @Test
    fun `given a bodyweight pair that admits added weight, when four top sessions close, then add ballast`() =
        runTest {
            // HU-54 QA-21: Dominadas with Barra Fija, without external load
            coEvery { repository.getSessionSummaryData(sessionId) } returns SessionSummaryData(
                info = info,
                exercises = listOf(exercise().copy(isBodyweight = 1)),
                pairs = listOf(
                    pair(
                        5L,
                        "Barra Fija",
                        "MAINTENANCE",
                        topRangeStreak = 4,
                        admitsAddedWeight = true,
                    ),
                ),
            )
            assertEquals(ActionSignal.AddExtraWeight(4), useCase(sessionId).exercises.single().signal)
        }

    @Test
    fun `given a bodyweight pair without added weight, when building the summary, then no weight signal`() =
        runTest {
            // QA-27: Fondos en Banco no admite «Peso Añadido»: se conserva la lectura de siempre
            coEvery { repository.getSessionSummaryData(sessionId) } returns SessionSummaryData(
                info = info,
                exercises = listOf(exercise().copy(isBodyweight = 1)),
                pairs = listOf(
                    pair(9L, "Peso Corporal", "MAINTENANCE", topRangeStreak = 4),
                ),
            )
            assertTrue(useCase(sessionId).exercises.single().signal is ActionSignal.BodyweightSignal)
        }

    @Test
    fun `given the assisted pull-up machine at 4 de 4, when building the summary, then there is no raise`() =
        runTest {
            // HU-54 QA-22: progressing there is removing counterweight
            coEvery { repository.getSessionSummaryData(sessionId) } returns SessionSummaryData(
                info = info,
                exercises = listOf(exercise().copy(isBodyweight = 1)),
                pairs = listOf(
                    pair(
                        19L,
                        "Máquina de Dominadas Asistidas",
                        "CONSOLIDATION",
                        topRangeStreak = 4,
                        admitsAddedWeight = true,
                    ),
                ),
            )
            val signal = useCase(sessionId).exercises.single().signal
            assertTrue("$signal", signal !is ActionSignal.AddExtraWeight && signal !is ActionSignal.IncreaseLoad)
        }
}
