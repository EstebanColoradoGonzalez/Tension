package com.estebancoloradogonzalez.tension.domain.usecase.cardio

import com.estebancoloradogonzalez.tension.domain.model.AdaptationProgress
import com.estebancoloradogonzalez.tension.domain.repository.CardioRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** CA-56.01 (QA-02). */
class GetAdaptationProgressUseCaseTest {

    @Test
    fun `given the completed bicycles, when the sixth arrives, then the progress goes away`() = runTest {
        // Given
        val repository: CardioRepository = mockk()
        every { repository.observeCompletedCount() } returns flowOf(5, 6)

        // When
        val progress = GetAdaptationProgressUseCase(repository)().toList()

        // Then
        assertEquals(listOf(AdaptationProgress(5, 6), null), progress)
    }
}
