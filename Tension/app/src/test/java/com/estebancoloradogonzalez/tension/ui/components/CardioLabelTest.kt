package com.estebancoloradogonzalez.tension.ui.components

import com.estebancoloradogonzalez.tension.R
import com.estebancoloradogonzalez.tension.domain.model.CardioType
import org.junit.Assert.assertEquals
import org.junit.Test

/** CA-55.04 (QA-06): each type of session has its own name and its own guide. */
class CardioLabelTest {

    @Test
    fun `given each type, when resolving its guide, then it is the one of the story`() {
        // Given
        val expected = mapOf(
            CardioType.ZONE_2 to R.string.cardio_guide_zone_2,
            CardioType.EASY to R.string.cardio_guide_easy,
            CardioType.VERY_EASY to R.string.cardio_guide_very_easy,
        )

        // When
        val actual = CardioType.entries.associateWith { cardioGuideRes(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `given each type, when resolving its name, then it is the one of the story`() {
        // Given
        val expected = mapOf(
            CardioType.ZONE_2 to R.string.cardio_type_zone_2,
            CardioType.EASY to R.string.cardio_type_easy,
            CardioType.VERY_EASY to R.string.cardio_type_very_easy,
        )

        // When
        val actual = CardioType.entries.associateWith { cardioTypeLabelRes(it) }

        // Then
        assertEquals(expected, actual)
    }
}
