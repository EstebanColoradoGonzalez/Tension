package com.estebancoloradogonzalez.tension.domain.util

import org.junit.Assert.assertEquals
import org.junit.Test

class CardioTimeFormatterTest {

    @Test
    fun `given elapsed seconds, when formatting, then minutes carry no leading zero`() {
        // Given
        val seconds = listOf(
            40,
            60,
            600,
        )

        // When
        val texts = seconds.map { CardioTimeFormatter.elapsed(it) }

        // Then
        assertEquals(listOf(
                "0:40",
                "1:00",
                "10:00",
            ), texts)
    }

    @Test
    fun `given remaining seconds, when formatting, then both parts have two digits`() {
        // Given
        val seconds = listOf(
            900,
            307,
            0,
        )

        // When
        val texts = seconds.map { CardioTimeFormatter.remaining(it) }

        // Then
        assertEquals(listOf(
                "15:00",
                "05:07",
                "00:00",
            ), texts)
    }

    @Test
    fun `given the planned dose, when formatting, then it is told in minutes`() {
        // Given
        val seconds = listOf(900, 300)

        // When
        val texts = seconds.map { CardioTimeFormatter.minutes(it) }

        // Then
        assertEquals(listOf(15, 5), texts)
    }
}
