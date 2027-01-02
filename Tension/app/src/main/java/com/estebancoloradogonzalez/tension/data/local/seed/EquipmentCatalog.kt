package com.estebancoloradogonzalez.tension.data.local.seed

import com.estebancoloradogonzalez.tension.data.local.seed.model.SeedEquipmentType
import com.estebancoloradogonzalez.tension.domain.rules.ExternalLoadRule

/**
 * Equipment catalog seeded on a fresh install: **35 atomic types** (HU-59).
 *
 * Un tipo, un implemento. Los valores compuestos que el catálogo llegó a tener
 * —`Mancuerna o Polea`, `Barra o Mancuernas`, `Mancuerna o Polea o Barra`— describían una
 * disyunción y no un implemento: el ejercicio decía «se hace con una cosa o con otra» y la
 * serie no registraba cuál. Desde HU-39 la disyunción vive en `exercise_equipment` y la
 * elección en `exercise_set.equipment_type_id`.
 *
 * Since HU-52 there is no generic `Máquina`: with progression tracked per exercise–equipment
 * pair (HU-40) it mixed machines with different levers and weight stacks in a single history.
 * It is replaced by **19 specific machines**, the ones in the trainee's gym, and one machine
 * can serve several exercises (Flexo-Extensión, V-Squat).
 *
 * The id **encodes the declared order**, which is the order of the checkbox list in the
 * exercise form: the 19 machines take the place `Máquina` had, before `Máquina Smith`.
 * Equipment created by the trainee (HU-52) gets the next autoincrement id, so ordering by `id`
 * lists the catalog first, in its order, and then the created ones, in creation order.
 *
 * Grips are not equipment: rope and V-bar are `Polea`. The only exception is
 * `Polea con Cuerda` (HU-59, RN-1), which only `Pull-Over` admits: there the rope changes the
 * weight moved, so sharing a history with the bar would compare two different loads.
 */
object EquipmentCatalog {

    // HU-52: the 19 specific machines, in the order of CA-52.01.
    const val MAQUINA_ABDUCCION_ADUCCION = 1L
    const val MAQUINA_HACK_SQUAT = 2L
    const val MAQUINA_PRENSA_45 = 3L
    const val MAQUINA_FLEXO_EXTENSION = 4L
    const val MAQUINA_REMO_T = 5L
    const val MAQUINA_V_SQUAT = 6L
    const val MAQUINA_CONTRACTOR = 7L
    const val MAQUINA_VUELOS_POSTERIORES = 8L
    const val MAQUINA_CRUNCH_ABDOMINAL = 9L
    const val MAQUINA_CURL_PREDICADOR = 10L
    const val MAQUINA_ELEVACIONES_LATERALES = 11L
    const val MAQUINA_HIP_THRUST = 12L
    const val MAQUINA_PRESS_INCLINADO = 13L
    const val MAQUINA_PRESS_PECHO = 14L
    const val MAQUINA_PRESS_HOMBRO = 15L
    const val MAQUINA_JALON_PECHO = 16L
    const val MAQUINA_PULL_OVER = 17L
    const val MAQUINA_REMO_SENTADO = 18L
    const val MAQUINA_DOMINADAS_ASISTIDAS = 19L

    const val MAQUINA_SMITH = 20L
    const val POLEA = 21L
    const val CABLE_WITH_ROPE = 22L
    const val BARRA = 23L
    const val BARRA_FIJA = 24L
    const val MANCUERNA = 25L
    const val PESA_RUSA = 26L
    const val BANDA_ELASTICA = 27L
    const val PESO_CORPORAL = 28L
    const val PESO_ANADIDO = 29L
    const val BARRA_EZ = 30L
    const val TRX_SUSPENSION = 31L
    const val BALON_MEDICINAL = 32L
    const val RODILLO_DE_ABDOMEN = 33L
    const val PARALELAS_DIP_STATION = 34L
    const val STATIONARY_BIKE = 35L

    val ALL: List<SeedEquipmentType> = listOf(
        SeedEquipmentType(MAQUINA_ABDUCCION_ADUCCION, "Máquina Dual de Abducción y Aducción"),
        SeedEquipmentType(MAQUINA_HACK_SQUAT, "Máquina Hack Squat"),
        SeedEquipmentType(MAQUINA_PRENSA_45, "Máquina Prensa de 45°"),
        SeedEquipmentType(MAQUINA_FLEXO_EXTENSION, "Máquina Flexo-Extensión de Pierna Dual"),
        SeedEquipmentType(MAQUINA_REMO_T, "Máquina Remo T"),
        SeedEquipmentType(MAQUINA_V_SQUAT, "Máquina V-Squat"),
        SeedEquipmentType(MAQUINA_CONTRACTOR, "Máquina Contractor"),
        SeedEquipmentType(MAQUINA_VUELOS_POSTERIORES, "Máquina de Vuelos Posteriores"),
        SeedEquipmentType(MAQUINA_CRUNCH_ABDOMINAL, "Máquina de Crunch Abdominal"),
        SeedEquipmentType(MAQUINA_CURL_PREDICADOR, "Máquina de Curl Predicador"),
        SeedEquipmentType(MAQUINA_ELEVACIONES_LATERALES, "Máquina de Elevaciones Laterales"),
        SeedEquipmentType(MAQUINA_HIP_THRUST, "Máquina Hip Thrust"),
        SeedEquipmentType(MAQUINA_PRESS_INCLINADO, "Máquina de Press Inclinado"),
        SeedEquipmentType(MAQUINA_PRESS_PECHO, "Máquina de Press de Pecho"),
        SeedEquipmentType(MAQUINA_PRESS_HOMBRO, "Máquina de Press de Hombro"),
        SeedEquipmentType(MAQUINA_JALON_PECHO, "Máquina de Jalón al Pecho"),
        SeedEquipmentType(MAQUINA_PULL_OVER, "Máquina de Pull-Over"),
        SeedEquipmentType(MAQUINA_REMO_SENTADO, "Máquina de Remo Sentado"),
        SeedEquipmentType(MAQUINA_DOMINADAS_ASISTIDAS, "Máquina de Dominadas Asistidas"),
        SeedEquipmentType(MAQUINA_SMITH, "Máquina Smith"),
        SeedEquipmentType(POLEA, "Polea"),
        SeedEquipmentType(CABLE_WITH_ROPE, "Polea con Cuerda"),
        SeedEquipmentType(BARRA, "Barra"),
        SeedEquipmentType(BARRA_FIJA, "Barra Fija"),
        SeedEquipmentType(MANCUERNA, "Mancuerna"),
        SeedEquipmentType(PESA_RUSA, "Pesa Rusa"),
        SeedEquipmentType(BANDA_ELASTICA, "Banda Elástica"),
        SeedEquipmentType(PESO_CORPORAL, ExternalLoadRule.PESO_CORPORAL),
        SeedEquipmentType(PESO_ANADIDO, ExternalLoadRule.PESO_ANADIDO),
        // Sin ejercicio semilla: disponibles para los ejercicios que cree el ejecutante.
        SeedEquipmentType(BARRA_EZ, "Barra EZ"),
        SeedEquipmentType(TRX_SUSPENSION, "TRX/Suspensión"),
        SeedEquipmentType(BALON_MEDICINAL, "Balón Medicinal"),
        SeedEquipmentType(RODILLO_DE_ABDOMEN, "Rodillo de Abdomen"),
        SeedEquipmentType(PARALELAS_DIP_STATION, "Paralelas/Dip Station"),
        // Cardio (HU-55).
        SeedEquipmentType(STATIONARY_BIKE, "Bicicleta Estática"),
    )

    fun byId(id: Long): SeedEquipmentType? = ALL.firstOrNull { it.id == id }
}
