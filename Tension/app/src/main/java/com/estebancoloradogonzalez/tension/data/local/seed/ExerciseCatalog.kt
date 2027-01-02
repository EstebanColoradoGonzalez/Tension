package com.estebancoloradogonzalez.tension.data.local.seed

import com.estebancoloradogonzalez.tension.data.local.seed.model.SeedExercise
import com.estebancoloradogonzalez.tension.domain.model.MovementCategory
import com.estebancoloradogonzalez.tension.domain.model.ProgressionDifficulty

/**
 * Catálogo base de ejercicios precargado en instalación fresca: **40 ejercicios**.
 *
 * Cada ejercicio declara **la lista de implementos con los que se puede hacer** (HU-39),
 * siempre al menos uno. El equipamiento dejó de ser identidad del ejercicio: el mismo
 * movimiento con distintos implementos es un solo ejercicio con varias opciones, y la
 * serie registra cuál se usó. Por eso el nombre ya no lleva el implemento dentro y ocho
 * ejercicios se renombraron para quitárselo (CA-39.07).
 *
 * Desde HU-41 la clasificación muscular es **jerárquica**: zonas principales, las que
 * ejecutan el movimiento, y secundarias, las que asisten. El criterio sigue siendo
 * biomecánico —el músculo que trabaja, no la máquina ni la ubicación aparente— pero la
 * granularidad es anatómica: los tres deltoides y el manguito rotador en lugar de un
 * genérico «Hombro», las cabezas del bíceps y del tríceps, braquial y braquiorradial, las
 * porciones del pectoral. Ver [MuscleZoneCatalog].
 *
 * La dificultad de progresión clasifica la capacidad intrínseca de avance del
 * ejercicio: `HIGH` para el aislamiento de zonas pequeñas, donde el salto mínimo
 * disponible pesa mucho sobre la carga habitual; `LOW` para los compuestos
 * multiarticulares pesados; `MEDIUM` (valor por defecto, no anotado) para el resto.
 *
 * Desde HU-46 cada ejercicio declara **una sola** categoría de movimiento —Empuje, Jalón o
 * Pierna—, la que acota en qué sesiones y en qué rutinas puede aparecer: 9 de Empuje, 18 de
 * Jalón y 12 de Pierna. Todo lo que trabaja el abdomen es Jalón (RN-10).
 *
 * Since HU-52 no exercise admits the generic `Máquina`: each one admits its specific machine in
 * the same position of its list, one to one, and the relations still total 101. The
 * Contractor cannot do rear flyes (RN-3): `Vuelos Posteriores` has its own machine.
 *
 * HU-55 adds the only cardio exercise, `Bicicleta Estática`: no muscle zones and no body-weight
 * percentage, so it cannot reach the volume of the weights, and its progression difficulty means
 * nothing (CA-55.01). It is the only exercise allowed to have no primary zone.
 *
 * HU-59 adds `Polea con Cuerda` to `Pull-Over` and to no other exercise: 103 relations.
 *
 * Ningún ejercicio se elimina jamás del catálogo. Los que no forman parte del plan
 * predeterminado siguen disponibles como alternativa de slot o para asignación manual, y
 * hoy son nueve. Un ejercicio renombrado conserva su identificador, su recurso visual, su
 * clasificación muscular y su historial — el asset **no** se renombra.
 */
object ExerciseCatalog {

    /** The cardio exercise the default plan closes its routines with (HU-55). */
    const val STATIONARY_BIKE_ID = 40L

    // Zonas musculares (muscle_zone.id) — ver MuscleZoneCatalog
    private const val PECTORAL_SUPERIOR = MuscleZoneCatalog.PECTORAL_SUPERIOR
    private const val PECTORAL_MEDIO = MuscleZoneCatalog.PECTORAL_MEDIO
    private const val PECTORAL_INFERIOR = MuscleZoneCatalog.PECTORAL_INFERIOR
    private const val PECTORAL_MAYOR = MuscleZoneCatalog.PECTORAL_MAYOR
    private const val DELTOIDES_ANTERIOR = MuscleZoneCatalog.DELTOIDES_ANTERIOR
    private const val DELTOIDES_LATERAL = MuscleZoneCatalog.DELTOIDES_LATERAL
    private const val DELTOIDES_POSTERIOR = MuscleZoneCatalog.DELTOIDES_POSTERIOR
    private const val MANGUITO_ROTADOR = MuscleZoneCatalog.MANGUITO_ROTADOR
    private const val DORSAL_ANCHO = MuscleZoneCatalog.DORSAL_ANCHO
    private const val ESPALDA_ALTA = MuscleZoneCatalog.ESPALDA_ALTA
    private const val TRAPECIO = MuscleZoneCatalog.TRAPECIO
    private const val TRAPECIO_SUPERIOR = MuscleZoneCatalog.TRAPECIO_SUPERIOR
    private const val TRAPECIO_INFERIOR = MuscleZoneCatalog.TRAPECIO_INFERIOR
    private const val ROMBOIDES = MuscleZoneCatalog.ROMBOIDES
    private const val ERECTORES_ESPINALES = MuscleZoneCatalog.ERECTORES_ESPINALES
    private const val BICEPS_BRAQUIAL = MuscleZoneCatalog.BICEPS_BRAQUIAL
    private const val BICEPS_CABEZA_LARGA = MuscleZoneCatalog.BICEPS_CABEZA_LARGA
    private const val BICEPS_CABEZA_CORTA = MuscleZoneCatalog.BICEPS_CABEZA_CORTA
    private const val TRICEPS_BRAQUIAL = MuscleZoneCatalog.TRICEPS_BRAQUIAL
    private const val TRICEPS_CABEZA_LARGA = MuscleZoneCatalog.TRICEPS_CABEZA_LARGA
    private const val TRICEPS_CABEZA_LATERAL = MuscleZoneCatalog.TRICEPS_CABEZA_LATERAL
    private const val TRICEPS_CABEZA_MEDIAL = MuscleZoneCatalog.TRICEPS_CABEZA_MEDIAL
    private const val BRAQUIAL = MuscleZoneCatalog.BRAQUIAL
    private const val BRAQUIORRADIAL = MuscleZoneCatalog.BRAQUIORRADIAL
    private const val RECTO_ABDOMINAL = MuscleZoneCatalog.RECTO_ABDOMINAL
    private const val OBLICUOS = MuscleZoneCatalog.OBLICUOS
    private const val CUADRICEPS = MuscleZoneCatalog.CUADRICEPS
    private const val ISQUIOTIBIALES = MuscleZoneCatalog.ISQUIOTIBIALES
    private const val GLUTEO_MAYOR = MuscleZoneCatalog.GLUTEO_MAYOR
    private const val ADUCTORES = MuscleZoneCatalog.ADUCTORES
    private const val GASTROCNEMIO = MuscleZoneCatalog.GASTROCNEMIO

    // Categorías de movimiento (HU-46, CA-46.08). Todo lo que trabaja abdomen es Jalón.
    private val PUSH = MovementCategory.PUSH
    private val PULL = MovementCategory.PULL
    private val LEGS = MovementCategory.LEGS

    // Tipos de equipamiento (equipment_type.id) — ver EquipmentCatalog
    private const val MAQUINA_ABDUCCION_ADUCCION = EquipmentCatalog.MAQUINA_ABDUCCION_ADUCCION
    private const val MAQUINA_HACK_SQUAT = EquipmentCatalog.MAQUINA_HACK_SQUAT
    private const val MAQUINA_PRENSA_45 = EquipmentCatalog.MAQUINA_PRENSA_45
    private const val MAQUINA_FLEXO_EXTENSION = EquipmentCatalog.MAQUINA_FLEXO_EXTENSION
    private const val MAQUINA_REMO_T = EquipmentCatalog.MAQUINA_REMO_T
    private const val MAQUINA_V_SQUAT = EquipmentCatalog.MAQUINA_V_SQUAT
    private const val MAQUINA_CONTRACTOR = EquipmentCatalog.MAQUINA_CONTRACTOR
    private const val MAQUINA_VUELOS_POSTERIORES = EquipmentCatalog.MAQUINA_VUELOS_POSTERIORES
    private const val MAQUINA_CRUNCH_ABDOMINAL = EquipmentCatalog.MAQUINA_CRUNCH_ABDOMINAL
    private const val MAQUINA_CURL_PREDICADOR = EquipmentCatalog.MAQUINA_CURL_PREDICADOR
    private const val MAQUINA_ELEVACIONES_LATERALES = EquipmentCatalog.MAQUINA_ELEVACIONES_LATERALES
    private const val MAQUINA_HIP_THRUST = EquipmentCatalog.MAQUINA_HIP_THRUST
    private const val MAQUINA_PRESS_INCLINADO = EquipmentCatalog.MAQUINA_PRESS_INCLINADO
    private const val MAQUINA_PRESS_PECHO = EquipmentCatalog.MAQUINA_PRESS_PECHO
    private const val MAQUINA_PRESS_HOMBRO = EquipmentCatalog.MAQUINA_PRESS_HOMBRO
    private const val MAQUINA_JALON_PECHO = EquipmentCatalog.MAQUINA_JALON_PECHO
    private const val MAQUINA_PULL_OVER = EquipmentCatalog.MAQUINA_PULL_OVER
    private const val MAQUINA_REMO_SENTADO = EquipmentCatalog.MAQUINA_REMO_SENTADO
    private const val MAQUINA_DOMINADAS_ASISTIDAS = EquipmentCatalog.MAQUINA_DOMINADAS_ASISTIDAS
    private const val MAQUINA_SMITH = EquipmentCatalog.MAQUINA_SMITH
    private const val POLEA = EquipmentCatalog.POLEA
    private const val CABLE_WITH_ROPE = EquipmentCatalog.CABLE_WITH_ROPE
    private const val BARRA = EquipmentCatalog.BARRA
    private const val BARRA_FIJA = EquipmentCatalog.BARRA_FIJA
    private const val MANCUERNA = EquipmentCatalog.MANCUERNA
    private const val PESA_RUSA = EquipmentCatalog.PESA_RUSA
    private const val BANDA_ELASTICA = EquipmentCatalog.BANDA_ELASTICA
    private const val PESO_CORPORAL = EquipmentCatalog.PESO_CORPORAL
    private const val PESO_ANADIDO = EquipmentCatalog.PESO_ANADIDO

    val ALL: List<SeedExercise> = listOf(
        SeedExercise(
            1,
            "Aductores",
            listOf(MAQUINA_ABDUCCION_ADUCCION, POLEA, BANDA_ELASTICA),
            primaryMuscleZoneIds = listOf(ADUCTORES),
            secondaryMuscleZoneIds = emptyList(),
            movementCategory = LEGS,
            mediaResource = "aductores_maquina",
        ),
        SeedExercise(
            2,
            "Cruce de Polea Alta",
            listOf(POLEA),
            primaryMuscleZoneIds = listOf(PECTORAL_INFERIOR),
            secondaryMuscleZoneIds = listOf(DELTOIDES_ANTERIOR),
            movementCategory = PUSH,
            mediaResource = "cruce_de_polea_alta_polea",
            progressionDifficulty = ProgressionDifficulty.HIGH,
        ),
        SeedExercise(
            3,
            "Crunch Abdominal",
            listOf(PESO_CORPORAL, POLEA, MAQUINA_CRUNCH_ABDOMINAL),
            primaryMuscleZoneIds = listOf(RECTO_ABDOMINAL),
            secondaryMuscleZoneIds = emptyList(),
            movementCategory = PULL,
            mediaResource = "crunch_abdominal_polea",
            bodyWeightPercent = 35,
        ),
        SeedExercise(
            4,
            "Curl Bayesian en Banco Inclinado",
            listOf(POLEA, MANCUERNA),
            primaryMuscleZoneIds = listOf(BICEPS_CABEZA_LARGA),
            secondaryMuscleZoneIds = emptyList(),
            movementCategory = PULL,
            mediaResource = "curl_bayesian_en_banco_inclinado_mancuernas",
            progressionDifficulty = ProgressionDifficulty.HIGH,
        ),
        SeedExercise(
            5,
            "Curl de Concentración",
            listOf(MANCUERNA, POLEA),
            primaryMuscleZoneIds = listOf(BICEPS_BRAQUIAL),
            secondaryMuscleZoneIds = emptyList(),
            movementCategory = PULL,
            mediaResource = "curl_de_concentracion_mancuerna",
            progressionDifficulty = ProgressionDifficulty.HIGH,
        ),
        SeedExercise(
            6,
            "Curl de Isquiotibiales Sentado",
            listOf(MAQUINA_FLEXO_EXTENSION),
            primaryMuscleZoneIds = listOf(ISQUIOTIBIALES),
            secondaryMuscleZoneIds = emptyList(),
            movementCategory = LEGS,
            mediaResource = "curl_de_isquiotibiales_sentado_maquina",
        ),
        SeedExercise(
            7,
            "Curl de Martillo Cruzado",
            listOf(MANCUERNA, POLEA),
            primaryMuscleZoneIds = listOf(BRAQUIAL, BRAQUIORRADIAL),
            secondaryMuscleZoneIds = listOf(BICEPS_BRAQUIAL),
            movementCategory = PULL,
            mediaResource = "curl_de_martillo_cruzado_mancuernas",
            progressionDifficulty = ProgressionDifficulty.HIGH,
        ),
        SeedExercise(
            8,
            "Curl de Predicador",
            listOf(BARRA, MANCUERNA, MAQUINA_CURL_PREDICADOR, POLEA),
            primaryMuscleZoneIds = listOf(BICEPS_CABEZA_CORTA),
            secondaryMuscleZoneIds = emptyList(),
            movementCategory = PULL,
            mediaResource = "curl_de_predicador_mancuerna",
            progressionDifficulty = ProgressionDifficulty.HIGH,
        ),
        // Renombrado en HU-39 desde "Elevación de Pantorrilla en Máquina de Pie": el nombre
        // llevaba el implemento dentro y el ejercicio se hace en Máquina o en Máquina Smith.
        SeedExercise(
            9,
            "Elevación de Pantorrilla de Pie",
            listOf(MAQUINA_V_SQUAT, MAQUINA_SMITH),
            primaryMuscleZoneIds = listOf(GASTROCNEMIO),
            secondaryMuscleZoneIds = emptyList(),
            movementCategory = LEGS,
            mediaResource = "elevacion_de_pantorrilla_en_maquina_de_pie_maquina",
        ),
        SeedExercise(
            10,
            "Elevación Lateral",
            listOf(MANCUERNA, POLEA, MAQUINA_ELEVACIONES_LATERALES),
            primaryMuscleZoneIds = listOf(DELTOIDES_LATERAL),
            secondaryMuscleZoneIds = emptyList(),
            movementCategory = PUSH,
            mediaResource = "elevacion_lateral_mancuernas",
            progressionDifficulty = ProgressionDifficulty.HIGH,
        ),
        SeedExercise(
            11,
            "Extensión de Cuádriceps",
            listOf(MAQUINA_FLEXO_EXTENSION),
            primaryMuscleZoneIds = listOf(CUADRICEPS),
            secondaryMuscleZoneIds = emptyList(),
            movementCategory = LEGS,
            mediaResource = "extension_de_cuadriceps_maquina",
        ),
        // Renombrado en HU-39 desde "Extensión de Tríceps en Polea (Pushdown)": ya no
        // necesita decir «en Polea».
        SeedExercise(
            12,
            "Extensión de Tríceps (Pushdown)",
            listOf(POLEA),
            primaryMuscleZoneIds = listOf(TRICEPS_CABEZA_LATERAL, TRICEPS_CABEZA_MEDIAL),
            secondaryMuscleZoneIds = emptyList(),
            movementCategory = PUSH,
            mediaResource = "extension_de_triceps_en_polea_pushdown_polea_con_cuerda",
            progressionDifficulty = ProgressionDifficulty.HIGH,
        ),
        // Renombrado en HU-39 desde "Extensión de Tríceps por encima de la Cabeza".
        SeedExercise(
            13,
            "Extensión de Tríceps sobre Cabeza",
            listOf(MANCUERNA, BARRA, POLEA),
            primaryMuscleZoneIds = listOf(TRICEPS_CABEZA_LARGA),
            secondaryMuscleZoneIds = emptyList(),
            movementCategory = PUSH,
            mediaResource = "extension_de_triceps_por_encima_de_la_cabeza_mancuernas",
            progressionDifficulty = ProgressionDifficulty.HIGH,
        ),
        SeedExercise(
            14,
            "Face Pull",
            listOf(POLEA, BANDA_ELASTICA),
            primaryMuscleZoneIds = listOf(DELTOIDES_POSTERIOR, TRAPECIO),
            secondaryMuscleZoneIds = listOf(MANGUITO_ROTADOR),
            movementCategory = PULL,
            mediaResource = "face_pull_polea_con_cuerda",
            progressionDifficulty = ProgressionDifficulty.HIGH,
        ),
        SeedExercise(
            15,
            "Hip Thrust",
            listOf(BARRA, MAQUINA_HIP_THRUST, MANCUERNA, MAQUINA_SMITH),
            primaryMuscleZoneIds = listOf(GLUTEO_MAYOR),
            secondaryMuscleZoneIds = listOf(ISQUIOTIBIALES, CUADRICEPS),
            movementCategory = LEGS,
            mediaResource = "hip_thrust_maquina",
            progressionDifficulty = ProgressionDifficulty.LOW,
        ),
        SeedExercise(
            16,
            "Peso Muerto Rumano",
            listOf(BARRA, MANCUERNA, MAQUINA_SMITH),
            primaryMuscleZoneIds = listOf(ISQUIOTIBIALES, GLUTEO_MAYOR),
            secondaryMuscleZoneIds = listOf(ERECTORES_ESPINALES),
            movementCategory = LEGS,
            mediaResource = "peso_muerto_rumano_barra",
            progressionDifficulty = ProgressionDifficulty.LOW,
        ),
        SeedExercise(
            17,
            "Prensa Inclinada",
            listOf(MAQUINA_PRENSA_45),
            primaryMuscleZoneIds = listOf(CUADRICEPS, GLUTEO_MAYOR),
            secondaryMuscleZoneIds = listOf(ISQUIOTIBIALES),
            movementCategory = LEGS,
            mediaResource = "prensa_inclinada_maquina",
            progressionDifficulty = ProgressionDifficulty.LOW,
        ),
        SeedExercise(
            18,
            "Press de Banca Inclinado",
            listOf(BARRA, MANCUERNA, MAQUINA_PRESS_INCLINADO, MAQUINA_SMITH),
            primaryMuscleZoneIds = listOf(PECTORAL_SUPERIOR),
            secondaryMuscleZoneIds = listOf(DELTOIDES_ANTERIOR, TRICEPS_BRAQUIAL),
            movementCategory = PUSH,
            mediaResource = "press_de_banca_inclinado_mancuerna",
            progressionDifficulty = ProgressionDifficulty.LOW,
        ),
        SeedExercise(
            19,
            "Press de Banca Plano",
            listOf(BARRA, MANCUERNA, MAQUINA_PRESS_PECHO, MAQUINA_SMITH),
            primaryMuscleZoneIds = listOf(PECTORAL_MEDIO),
            secondaryMuscleZoneIds = listOf(DELTOIDES_ANTERIOR, TRICEPS_BRAQUIAL),
            movementCategory = PUSH,
            mediaResource = "press_de_banca_plano_barra",
            progressionDifficulty = ProgressionDifficulty.LOW,
        ),
        // Recatalogado en HU-41: `Core` no es una zona sino una región, y el movimiento
        // anti-rotación lo ejecutan los oblicuos con el recto abdominal asistiendo.
        SeedExercise(
            20,
            "Press Pallof",
            listOf(POLEA, BANDA_ELASTICA),
            primaryMuscleZoneIds = listOf(OBLICUOS),
            secondaryMuscleZoneIds = listOf(RECTO_ABDOMINAL),
            movementCategory = PULL,
            mediaResource = "press_pallof_polea",
        ),
        SeedExercise(
            21,
            "Remo T Inclinado",
            listOf(BARRA, MAQUINA_REMO_T),
            primaryMuscleZoneIds = listOf(DORSAL_ANCHO, TRAPECIO),
            secondaryMuscleZoneIds = listOf(BICEPS_BRAQUIAL, ROMBOIDES),
            movementCategory = PULL,
            mediaResource = "remo_t_inclinado_maquina",
            progressionDifficulty = ProgressionDifficulty.LOW,
        ),
        SeedExercise(
            22,
            "Sentadilla Búlgara",
            listOf(PESO_CORPORAL, MANCUERNA, BARRA, MAQUINA_SMITH),
            primaryMuscleZoneIds = listOf(CUADRICEPS, GLUTEO_MAYOR),
            secondaryMuscleZoneIds = emptyList(),
            movementCategory = LEGS,
            mediaResource = "sentadilla_bulgara_mancuernas",
            bodyWeightPercent = 85,
        ),
        // Renombrado en HU-39 desde "Sentadilla de Zumo": el nombre correcto del patrón
        // es sumo.
        SeedExercise(
            23,
            "Sentadilla Sumo",
            listOf(MANCUERNA, PESA_RUSA, BARRA, POLEA),
            primaryMuscleZoneIds = listOf(GLUTEO_MAYOR, CUADRICEPS),
            secondaryMuscleZoneIds = listOf(ADUCTORES),
            movementCategory = LEGS,
            mediaResource = "sentadilla_de_zumo_mancuerna",
        ),
        SeedExercise(
            24,
            "Sentadilla Hack",
            listOf(MAQUINA_HACK_SQUAT, BARRA),
            primaryMuscleZoneIds = listOf(CUADRICEPS),
            secondaryMuscleZoneIds = listOf(GLUTEO_MAYOR),
            movementCategory = LEGS,
            mediaResource = "sentadilla_hack_maquina",
            progressionDifficulty = ProgressionDifficulty.LOW,
        ),
        // Renombrado desde "Tirón de Dorsales" (HU-29): mismo movimiento, conserva id,
        // zona muscular, recurso visual e historial.
        SeedExercise(
            25,
            "Jalón al Pecho",
            listOf(POLEA, MAQUINA_JALON_PECHO),
            primaryMuscleZoneIds = listOf(DORSAL_ANCHO),
            secondaryMuscleZoneIds = listOf(BICEPS_BRAQUIAL, ESPALDA_ALTA),
            movementCategory = PULL,
            mediaResource = "tiron_de_dorsales_polea",
        ),
        // Renombrado en HU-39 desde "Vuelos Posteriores".
        SeedExercise(
            26,
            "Vuelos Posteriores (Pájaros)",
            listOf(MANCUERNA, POLEA, MAQUINA_VUELOS_POSTERIORES),
            primaryMuscleZoneIds = listOf(DELTOIDES_POSTERIOR),
            secondaryMuscleZoneIds = listOf(TRAPECIO, ROMBOIDES),
            movementCategory = PULL,
            mediaResource = "vuelos_posteriores_mancuernas",
            progressionDifficulty = ProgressionDifficulty.HIGH,
        ),
        // Recatalogado dos veces. HU-29 lo movió de «Hombro y Trapecio» a Espalda Alta
        // cuando el catálogo no tenía con qué distinguirlos; HU-41, con los tres deltoides
        // y las porciones del trapecio disponibles, lo devuelve a lo que el movimiento
        // hace: deltoides lateral y trapecio superior ejecutan, el bíceps asiste.
        SeedExercise(
            27,
            "Remo al Mentón",
            listOf(BARRA, POLEA, MANCUERNA),
            primaryMuscleZoneIds = listOf(DELTOIDES_LATERAL, TRAPECIO_SUPERIOR),
            secondaryMuscleZoneIds = listOf(BICEPS_BRAQUIAL),
            movementCategory = PULL,
            mediaResource = "remo_al_menton_barra",
        ),
        SeedExercise(
            28,
            "Aperturas",
            listOf(MANCUERNA, POLEA, MAQUINA_CONTRACTOR),
            primaryMuscleZoneIds = listOf(PECTORAL_MAYOR),
            secondaryMuscleZoneIds = listOf(DELTOIDES_ANTERIOR),
            movementCategory = PUSH,
            mediaResource = "aperturas_contractor",
            progressionDifficulty = ProgressionDifficulty.HIGH,
        ),
        SeedExercise(
            29,
            "Pull-Over",
            listOf(MANCUERNA, POLEA, CABLE_WITH_ROPE, BARRA, MAQUINA_PULL_OVER),
            primaryMuscleZoneIds = listOf(DORSAL_ANCHO),
            secondaryMuscleZoneIds = listOf(PECTORAL_INFERIOR),
            movementCategory = PULL,
            mediaResource = "pull_over_polea",
        ),
        SeedExercise(
            30,
            "Curl Martillo",
            listOf(MANCUERNA, POLEA),
            primaryMuscleZoneIds = listOf(BRAQUIAL, BRAQUIORRADIAL),
            secondaryMuscleZoneIds = listOf(BICEPS_BRAQUIAL),
            movementCategory = PULL,
            mediaResource = "curl_martillo_mancuernas",
            progressionDifficulty = ProgressionDifficulty.HIGH,
        ),
        // Renombrado desde "Rompecráneos": el nombre oficial del movimiento es press
        // francés; "rompecráneos" es el apodo. El asset conserva el slug antiguo.
        SeedExercise(
            31,
            "Press Francés",
            listOf(BARRA, MANCUERNA, POLEA),
            primaryMuscleZoneIds = listOf(TRICEPS_BRAQUIAL),
            secondaryMuscleZoneIds = emptyList(),
            movementCategory = PUSH,
            mediaResource = "rompecraneos_barra",
            progressionDifficulty = ProgressionDifficulty.HIGH,
        ),
        // Renamed in HU-50 from "Remo Horizontal", the trainee's name for the movement. Keeps
        // its id, equipment, muscle zones, media resource and history (CA-50.02).
        SeedExercise(
            32,
            "Remo Gironda",
            listOf(BARRA, MANCUERNA, POLEA, MAQUINA_REMO_SENTADO),
            primaryMuscleZoneIds = listOf(DORSAL_ANCHO),
            secondaryMuscleZoneIds = listOf(TRAPECIO, ROMBOIDES, BICEPS_BRAQUIAL),
            movementCategory = PULL,
            mediaResource = "remo_horizontal_polea",
        ),
        // Renombrado en HU-39 desde "Zancadas".
        SeedExercise(
            33,
            "Zancadas (Lunges)",
            listOf(PESO_CORPORAL, MANCUERNA, BARRA, MAQUINA_SMITH),
            primaryMuscleZoneIds = listOf(CUADRICEPS, GLUTEO_MAYOR),
            secondaryMuscleZoneIds = emptyList(),
            movementCategory = LEGS,
            mediaResource = "zancadas_mancuernas",
            bodyWeightPercent = 85,
        ),
        SeedExercise(
            34,
            "Press Militar",
            listOf(BARRA, MANCUERNA, MAQUINA_PRESS_HOMBRO, MAQUINA_SMITH),
            primaryMuscleZoneIds = listOf(DELTOIDES_ANTERIOR, DELTOIDES_LATERAL),
            secondaryMuscleZoneIds = listOf(TRICEPS_BRAQUIAL),
            movementCategory = PUSH,
            mediaResource = "press_militar_mancuernas",
            progressionDifficulty = ProgressionDifficulty.LOW,
        ),
        // The only bodyweight seed exercise. Of its three options only `Peso Añadido` enables
        // load capture: `Barra Fija` is the strict pull-up and `Máquina de Dominadas Asistidas`
        // the assisted one, whose counterweight subtracts effort (CA-39.05, CA-52.11).
        SeedExercise(
            35,
            "Dominadas",
            listOf(BARRA_FIJA, MAQUINA_DOMINADAS_ASISTIDAS, PESO_ANADIDO),
            primaryMuscleZoneIds = listOf(DORSAL_ANCHO),
            secondaryMuscleZoneIds = listOf(BICEPS_BRAQUIAL, TRAPECIO_INFERIOR),
            movementCategory = PULL,
            mediaResource = "dominadas_barra_fija",
            isBodyweight = true,
            bodyWeightPercent = 100,
        ),
        // Renamed in HU-39 from "Remo Unilateral en Polea Baja", and in HU-52 from "Remo Unilateral
        // Polea Baja" to the trainee's name for the movement. Keeps its id, equipment, muscle
        // zones, media resource and history (CA-52.03).
        SeedExercise(
            36,
            "Remo Gironda Unilateral",
            listOf(POLEA),
            primaryMuscleZoneIds = listOf(DORSAL_ANCHO),
            secondaryMuscleZoneIds = listOf(BICEPS_BRAQUIAL, ROMBOIDES),
            movementCategory = PULL,
            mediaResource = "remo_unilateral_en_polea_baja_polea",
        ),
        // Renombrado en HU-39 desde "Remo Unilateral en Polea Alta". Sale del plan por
        // defecto en HU-41 y permanece en el Diccionario.
        SeedExercise(
            37,
            "Remo Unilateral Polea Alta",
            listOf(POLEA),
            primaryMuscleZoneIds = listOf(DORSAL_ANCHO, ESPALDA_ALTA),
            secondaryMuscleZoneIds = listOf(BICEPS_BRAQUIAL),
            movementCategory = PULL,
            mediaResource = "remo_unilateral_en_polea_alta_polea",
        ),
        // Añadido en HU-41: ocupa el cuarto puesto del viernes que deja Remo Unilateral
        // Polea Alta. El `mediaResource` no lleva el «en» que el nombre sí tiene, porque
        // el asset manda sobre el nombre y no se renombra (misma regla que HU-29).
        SeedExercise(
            38,
            "Trapecios con Apoyo en Banco Inclinado",
            listOf(MANCUERNA, BARRA, MAQUINA_SMITH),
            primaryMuscleZoneIds = listOf(TRAPECIO, TRAPECIO_INFERIOR),
            secondaryMuscleZoneIds = listOf(ROMBOIDES, DELTOIDES_POSTERIOR),
            movementCategory = PULL,
            mediaResource = "trapecios_con_apoyo_banco_inclinado_mancuernas",
        ),
        // Added in HU-50, outside the default plan: the squat done on the squat machine. It
        // inherits the muscle zones and the difficulty of its sibling Sentadilla Hack (RN-5).
        SeedExercise(
            39,
            "Sentadilla Squat",
            listOf(MAQUINA_V_SQUAT),
            primaryMuscleZoneIds = listOf(CUADRICEPS),
            secondaryMuscleZoneIds = listOf(GLUTEO_MAYOR),
            movementCategory = LEGS,
            mediaResource = "sentadilla_squat",
            progressionDifficulty = ProgressionDifficulty.LOW,
        ),
        // Added in HU-55. Its image highlights leg muscles, but it declares no zone on purpose:
        // a zone would add its time to the volume of the weights (CA-55.01).
        SeedExercise(
            STATIONARY_BIKE_ID,
            "Bicicleta Estática",
            listOf(EquipmentCatalog.STATIONARY_BIKE),
            primaryMuscleZoneIds = emptyList(),
            secondaryMuscleZoneIds = emptyList(),
            movementCategory = MovementCategory.CARDIO,
            mediaResource = "bicicleta_estatica",
        ),
    )

    fun byId(id: Long): SeedExercise? = ALL.firstOrNull { it.id == id }
}
