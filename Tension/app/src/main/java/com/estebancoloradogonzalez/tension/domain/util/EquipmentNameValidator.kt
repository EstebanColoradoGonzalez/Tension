package com.estebancoloradogonzalez.tension.domain.util

import java.text.Normalizer
import java.util.Locale

/** Reason why a typed equipment name cannot be created (HU-52, CA-52.06, CA-52.07). */
sealed interface EquipmentNameError {
    /** Empty, or only whitespace. */
    data object Blank : EquipmentNameError

    /** Longer than [EquipmentNameValidator.MAX_LENGTH] once normalized. */
    data object TooLong : EquipmentNameError

    /** Another equipment already has the same name, ignoring case, accents and extra spaces. */
    data object Duplicate : EquipmentNameError
}

/**
 * Validates and normalizes the name of an equipment created by the trainee (HU-52).
 *
 * Every check runs on the **normalized** name, the one that is stored (CA-52.08): no leading
 * or trailing spaces and inner runs of whitespace reduced to one. The length limit is counted
 * on that value, so typed spaces that are going to disappear never count (CA-52.06).
 *
 * Uniqueness compares a looser key (CA-52.07): the normalized name without diacritics and in
 * lower case, so "maquina  contractor" and "MÁQUINA CONTRACTOR" collide with
 * "Máquina Contractor". It is checked against every existing equipment, seeded or created,
 * which also keeps anyone from creating a second "Peso Corporal" or "Peso Añadido": those two
 * names carry special load behavior and must stay unique (CA-52.09).
 *
 * Pure Kotlin plus `java.text`: no Android dependency, testable on the JVM.
 */
object EquipmentNameValidator {

    const val MAX_LENGTH = 50

    private val WHITESPACE_RUN = Regex("\\s+")
    private val COMBINING_MARKS = Regex("\\p{Mn}+")

    /**
     * The name as it is stored and shown: composed Unicode (so an accented letter counts as
     * one character), trimmed, and with inner whitespace runs collapsed to a single space.
     */
    fun normalize(input: String): String =
        Normalizer.normalize(input, Normalizer.Form.NFC)
            .trim()
            .replace(WHITESPACE_RUN, " ")

    /** Key used to compare names: normalized, without accents and in lower case. */
    fun comparisonKey(name: String): String =
        Normalizer.normalize(normalize(name), Normalizer.Form.NFD)
            .replace(COMBINING_MARKS, "")
            .lowercase(Locale.ROOT)

    /** Returns null when [input] can be created next to [existingNames]. */
    fun validate(input: String, existingNames: Collection<String>): EquipmentNameError? {
        val normalized = normalize(input)
        if (normalized.isEmpty()) return EquipmentNameError.Blank
        if (normalized.length > MAX_LENGTH) return EquipmentNameError.TooLong

        val key = comparisonKey(normalized)
        if (existingNames.any { comparisonKey(it) == key }) return EquipmentNameError.Duplicate

        return null
    }
}
