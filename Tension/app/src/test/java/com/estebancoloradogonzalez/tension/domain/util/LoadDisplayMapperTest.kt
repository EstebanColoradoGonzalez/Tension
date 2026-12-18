package com.estebancoloradogonzalez.tension.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class LoadDisplayMapperTest {

    @Test
    fun `given an isometric exercise, when its load is shown, then it shows 30-45s`() {
        val result = LoadDisplayMapper.mapLoadDisplay(
            isIsometric = true,
            isBodyweight = false,
            prescribedLoadKg = null,
        )
        assertEquals("Isométrico (30\u201345s)", result)
    }

    @Test
    fun `given a bodyweight exercise, when its load is shown, then it shows peso corporal`() {
        val result = LoadDisplayMapper.mapLoadDisplay(
            isIsometric = false,
            isBodyweight = true,
            prescribedLoadKg = null,
        )
        assertEquals("Peso corporal", result)
    }

    @Test
    fun `prescribed load returns formatted kg`() {
        val result = LoadDisplayMapper.mapLoadDisplay(
            isIsometric = false,
            isBodyweight = false,
            prescribedLoadKg = 42.5,
        )
        assertEquals("42.5 Kg", result)
    }

    @Test
    fun `no history returns sin historial`() {
        val result = LoadDisplayMapper.mapLoadDisplay(
            isIsometric = false,
            isBodyweight = false,
            prescribedLoadKg = null,
        )
        assertEquals("Sin historial \u2014 establecer carga", result)
    }

    // ----- HU-51: no weight is ever a percentage (CA-51.04, QA-07) -----

    @Test
    fun `given the last working weights, when they are shown, then each one is shown as is`() {
        // Given — QA-07: last working weight of each pair
        val lastWorkingWeights = mapOf(
            120.0 to listOf("72.0", "108.0"),
            24.0 to listOf("14.4", "21.6"),
            8.0 to listOf("4.8", "7.2"),
            14.0 to listOf("8.4", "12.6"),
        )

        lastWorkingWeights.forEach { (weightKg, forbidden) ->
            // When
            val result = LoadDisplayMapper.mapLoadDisplay(
                isIsometric = false,
                isBodyweight = false,
                prescribedLoadKg = weightKg,
            )

            // Then
            assertEquals("%.1f Kg".format(weightKg), result)
            assertFalse("deload prefix leaked into $result", result.contains("\uD83D\uDD04"))
            forbidden.forEach { assertFalse("$it leaked into $result", result.startsWith(it)) }
        }
    }
}
