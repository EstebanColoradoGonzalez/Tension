package com.estebancoloradogonzalez.tension.domain.util

import com.estebancoloradogonzalez.tension.data.local.seed.EquipmentCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.text.Normalizer

class EquipmentNameValidatorTest {

    private val seeded = EquipmentCatalog.ALL.map { it.name }
    private val withCreated = seeded + "Máquina Glúteo Patada"

    // D5 of qa.md: lengths counted on the normalized name.
    private val name49 = "Máquina de Patada de Glúteo de Pie con Polea Baja"
    private val name50 = "Máquina de Patada de Glúteo de Pie con Polea Doble"
    private val name51 = "Máquina de Patada de Glúteo de Pie con Poleas Bajas"

    // CA-52.06 — Required name (QA-10)

    @Test
    fun `given an empty or whitespace-only name, when validated, then Blank is reported`() {
        // Given
        val inputs = listOf("", "   ", "\t \n")

        // When
        val results = inputs.map { EquipmentNameValidator.validate(it, seeded) }

        // Then
        assertEquals(List(inputs.size) { EquipmentNameError.Blank }, results)
    }

    // CA-52.06 — Up to 50 characters, counted on the normalized name (QA-11, QA-12)

    @Test
    fun `given the length limits of d5, when validated, then 49 and 50 pass and 51 is TooLong`() {
        // Given
        val names = listOf(name49, name50, name51)

        // When
        val results = names.map { EquipmentNameValidator.validate(it, seeded) }

        // Then
        assertEquals(listOf(49, 50, 51), names.map { it.length })
        assertEquals(listOf(null, null, EquipmentNameError.TooLong), results)
    }

    @Test
    fun `given 50 characters with spaces at the edges, when validated, then the extra spaces do not count`() {
        // Given
        val typed = "  $name50  "

        // When
        val result = EquipmentNameValidator.validate(typed, seeded)

        // Then
        assertEquals(54, typed.length)
        assertNull(result)
    }

    @Test
    fun `given 50 characters with a double inner space, when validated, then it is counted once`() {
        // Given
        val typed = "Máquina de Patada de Glúteo de Pie con Polea  Doble"

        // When
        val result = EquipmentNameValidator.validate(typed, seeded)

        // Then
        assertEquals(51, typed.length)
        assertNull(result)
    }

    @Test
    fun `given accents typed in decomposed form, when validated, then each accented letter counts once`() {
        // Given
        val decomposed = Normalizer.normalize(name50, Normalizer.Form.NFD)

        // When
        val result = EquipmentNameValidator.validate(decomposed, seeded)

        // Then
        assertEquals(52, decomposed.length)
        assertNull(result)
    }

    // CA-52.07 — Unique name, ignoring case, accents and extra spaces (QA-13)

    @Test
    fun `given variants of a seeded or created name, when validated, then Duplicate is reported`() {
        // Given
        val variants = listOf(
            "Máquina Contractor" to seeded,
            "MÁQUINA CONTRACTOR" to seeded,
            "maquina  contractor" to seeded,
            " Máquina Contractor " to seeded,
            "polea" to seeded,
            "maquina gluteo patada" to withCreated,
            "  MÁQUINA   Glúteo Patada" to withCreated,
        )

        // When
        val results = variants.map { (typed, existing) -> typed to EquipmentNameValidator.validate(typed, existing) }

        // Then
        results.forEach { (typed, error) -> assertEquals("«$typed»", EquipmentNameError.Duplicate, error) }
    }

    /** CA-52.09: the two names with special load behavior can never be created again. */
    @Test
    fun `given a variant of peso corporal or peso anadido, when validated, then Duplicate is reported`() {
        // Given
        val typed = listOf("peso corporal", "PESO ANADIDO", "Peso  Añadido")

        // When
        val results = typed.map { EquipmentNameValidator.validate(it, seeded) }

        // Then
        assertEquals(List(typed.size) { EquipmentNameError.Duplicate }, results)
    }

    // CA-52.07 limit of the comparison and the order note (QA-14)

    @Test
    fun `given names similar to an existing one or generic, when validated, then they are accepted`() {
        // Given
        val typed = listOf("Contractor", "Máquina Contractor Inclinada", "Máquina")

        // When
        val results = typed.map { EquipmentNameValidator.validate(it, seeded) }

        // Then
        assertEquals(listOf(null, null, null), results)
    }

    // CA-52.08 — Stored name without extra spaces (QA-16)

    @Test
    fun `given names with extra spaces, when normalized, then they are trimmed and collapsed`() {
        // Given
        val typed = listOf("   Banco Romano", "Banco Scott   ", "Máquina   Glúteo    Patada")

        // When
        val normalized = typed.map { EquipmentNameValidator.normalize(it) }

        // Then
        assertEquals(listOf("Banco Romano", "Banco Scott", "Máquina Glúteo Patada"), normalized)
    }

    @Test
    fun `given a name stored normalized, when the clean name is typed again, then Duplicate is reported`() {
        // Given
        val stored = EquipmentNameValidator.normalize("   Banco Romano")

        // When
        val result = EquipmentNameValidator.validate("Banco Romano", seeded + stored)

        // Then
        assertEquals(EquipmentNameError.Duplicate, result)
    }

    @Test
    fun `given names differing in case and accents, when building their comparison key, then the keys match`() {
        // Given
        val stored = "Máquina Contractor"
        val typed = "  MAQUINA   contractor "

        // When
        val storedKey = EquipmentNameValidator.comparisonKey(stored)
        val typedKey = EquipmentNameValidator.comparisonKey(typed)

        // Then
        assertEquals(storedKey, typedKey)
    }
}
