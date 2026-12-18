package com.estebancoloradogonzalez.tension.domain.rules

/**
 * Decide si una serie captura carga externa, a partir del implemento usado y de las
 * marcas del ejercicio (HU-39, CA-39.05).
 *
 * La decisión es del **implemento**, no de la marca del ejercicio. Aplicar la regla solo
 * sobre `is_bodyweight` dejaría a `Crunch Abdominal`, `Sentadilla Búlgara` y `Zancadas`
 * —que admiten `Peso Corporal` sin estar marcados como peso corporal— pidiendo un peso
 * para una serie hecha con el propio cuerpo.
 *
 * It compares against the catalog name, which is seed data in Spanish.
 */
object ExternalLoadRule {

    /** El propio cuerpo no es carga: la serie se registra en 0 Kg. */
    const val PESO_CORPORAL = "Peso Corporal"

    /** Lastre sobre un ejercicio de peso corporal. Lo único que habilita la captura. */
    const val PESO_ANADIDO = "Peso Añadido"

    /** Assisted pull-up: its counterweight subtracts effort, so progressing is removing it. */
    const val ASSISTED_PULL_UP_MACHINE = "Máquina de Dominadas Asistidas"

    /**
     * Si el ejecutante debe teclear un peso para esta serie.
     *
     * The fourth branch covers `Dominadas`: `Barra Fija` is the strict pull-up with the
     * trainee's own weight, and `Máquina de Dominadas Asistidas` is the assisted one, where the
     * load set is a counterweight that **subtracts** effort (CA-52.11). Logging a counterweight
     * as weight would invert the meaning of the data and pollute tonnage and progression. On
     * any other exercise a machine is load and the branch is not reached.
     *
     * Equipment created by the trainee (HU-52) always falls in the last two branches: it asks
     * for load outside bodyweight exercises and does not enable it inside them (CA-52.09). It
     * never gets the behavior of `Peso Corporal` or `Peso Añadido`, because its name cannot
     * match them, not even ignoring accents or case (`EquipmentNameValidator`).
     */
    fun isCaptureEnabled(
        isBodyweight: Boolean,
        isIsometric: Boolean,
        equipmentName: String?,
    ): Boolean = when {
        isIsometric -> false
        equipmentName == PESO_CORPORAL -> false
        equipmentName == PESO_ANADIDO -> true
        isBodyweight -> false
        else -> true
    }

    /** El lastre debe ser estrictamente mayor que 0: sin lastre no hay peso añadido. */
    fun requiresPositiveLoad(equipmentName: String?): Boolean = equipmentName == PESO_ANADIDO

    /**
     * Whether a pair of the 8–12 range can earn the indication to raise the weight (HU-54,
     * CA-54.12).
     *
     * With external load, always: there is a weight to raise. Without it, only if the exercise
     * admits «Peso Añadido» — the raise is to add ballast — and the implement is not the
     * `Máquina de Dominadas Asistidas`, where progressing is removing counterweight. A
     * bodyweight exercise that does not admit «Peso Añadido» keeps progressing in reps.
     */
    fun canEarnRaise(
        hasExternalLoad: Boolean,
        admitsAddedWeight: Boolean,
        equipmentName: String?,
    ): Boolean = hasExternalLoad ||
        (admitsAddedWeight && equipmentName != ASSISTED_PULL_UP_MACHINE)
}
