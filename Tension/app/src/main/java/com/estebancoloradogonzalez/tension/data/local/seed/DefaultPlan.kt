package com.estebancoloradogonzalez.tension.data.local.seed

import com.estebancoloradogonzalez.tension.data.local.seed.model.SeedAssignment
import com.estebancoloradogonzalez.tension.data.local.seed.model.SeedCardio
import com.estebancoloradogonzalez.tension.data.local.seed.model.SeedRoutine
import com.estebancoloradogonzalez.tension.domain.model.CardioType
import com.estebancoloradogonzalez.tension.domain.model.MovementCategory

/**
 * Default training plan: 6 routines, one version per routine, 37 assignments.
 *
 * Los nombres no nombran el día: desde HU-36 el día de la semana es una entidad
 * (`week_day`) relacionada con la rutina, y [DefaultWeekDays] es quien establece esa
 * relación. El nombre expresa el patrón de movimiento y el enfoque, nada más.
 *
 * Desde HU-46 cada rutina lleva su **categoría** como dato —Push → Empuje, Pull → Jalón,
 * Lower → Pierna— y no solo en el nombre, y cada asignación respeta la de su rutina: el plan
 * por defecto no mezcla categorías (CA-46.09, CA-46.12).
 *
 * Dos sugerencias se corrigen a lo que El Ejecutante hace de verdad, y con lo que el propio
 * recurso multimedia de cada ejercicio ya muestra: el Press Militar se sugiere con
 * `Mancuerna` (`press_militar_mancuernas`) en lugar de `Barra`, y el Peso Muerto Rumano con
 * `Barra` (`peso_muerto_rumano_barra`) en lugar de `Mancuerna`. Ambos implementos siguen
 * siendo opciones que cada ejercicio admite, así que nada más se mueve.
 *
 * Es únicamente el punto de partida de una instalación fresca. El Ejecutante puede
 * crear versiones, asignar o remover ejercicios y agregar alternativas sin restricción.
 *
 * Dos asignaciones que comparten `slot` dentro de la misma versión forman un slot dual
 * (modelo HU-26): el de menor `sortOrder` es el primario y el otro su alternativa. Ambos
 * comparten series y repeticiones, pero **no** el equipamiento sugerido: son ejercicios
 * distintos con opciones distintas.
 *
 * Desde HU-41 cada asignación lleva su **equipamiento sugerido**, que preselecciona el
 * selector al registrar la serie sin imponerlo. La sugerencia es el implemento que El
 * Ejecutante usa de verdad en ese puesto —no necesariamente la primera opción que el
 * ejercicio lista en [ExerciseCatalog]— y siempre una de las que admite. Los dos press
 * de banca, plano e inclinado, se sugieren con «Mancuerna» aunque admitan barra.
 * HU-41 trajo además tres cambios de composición: `Aductores` pasa al primer
 * puesto del miércoles y del sábado, y el cuarto puesto del viernes deja de ser
 * `Remo Unilateral Polea Alta` para ser `Trapecios con Apoyo en Banco Inclinado`.
 *
 * HU-50 applies the program the trainee actually follows today: it reorders the six
 * routines, changes the sets of nine positions, and the Friday row becomes `Remo Gironda`
 * (same exercise, id 32). The number of routines, their names and categories, the 8-12
 * range, the composition of the four dual slots and every suggested equipment stay as they
 * were.
 *
 * HU-52 replaces the generic `Máquina` with the trainee's specific machines: every position
 * that suggested `Máquina` now suggests its own machine, Aperturas suggests the Contractor,
 * Elevación de Pantorrilla de Pie the V-Squat and Hip Thrust the barbell (CA-52.04). Row 36
 * is renamed `Remo Gironda Unilateral` (same exercise). Everything else stays as HU-50 left it.
 *
 * HU-55 closes five of the six routines with the bicycle, in [CARDIO] and not in [ASSIGNMENTS]:
 * the weights keep their assignments untouched (CA-55.02). The weekly dose is 45 minutes,
 * three sessions of 15, without counting the two optional ones of the leg days (RN-7).
 *
 * HU-59 gives each leg day two sets of the other muscle, right before the calf raise: the seated
 * curl on routine 3 and the quad extension on routine 6. Pull-Over now suggests
 * `Polea con Cuerda`. Everything else stays as it was.
 */
object DefaultPlan {

    const val REPS_8_12 = "8-12"

    private const val MAQUINA_ABDUCCION_ADUCCION = EquipmentCatalog.MAQUINA_ABDUCCION_ADUCCION
    private const val MAQUINA_HACK_SQUAT = EquipmentCatalog.MAQUINA_HACK_SQUAT
    private const val MAQUINA_PRENSA_45 = EquipmentCatalog.MAQUINA_PRENSA_45
    private const val MAQUINA_FLEXO_EXTENSION = EquipmentCatalog.MAQUINA_FLEXO_EXTENSION
    private const val MAQUINA_REMO_T = EquipmentCatalog.MAQUINA_REMO_T
    private const val MAQUINA_V_SQUAT = EquipmentCatalog.MAQUINA_V_SQUAT
    private const val MAQUINA_CONTRACTOR = EquipmentCatalog.MAQUINA_CONTRACTOR
    private const val POLEA = EquipmentCatalog.POLEA
    private const val CABLE_WITH_ROPE = EquipmentCatalog.CABLE_WITH_ROPE
    private const val BARRA = EquipmentCatalog.BARRA
    private const val BARRA_FIJA = EquipmentCatalog.BARRA_FIJA
    private const val MANCUERNA = EquipmentCatalog.MANCUERNA

    val ROUTINES: List<SeedRoutine> = listOf(
        SeedRoutine(1, "Push — Foco Deltoides Lateral y Medio", 1, MovementCategory.PUSH),
        SeedRoutine(2, "Pull — Foco Dorsal Ancho", 2, MovementCategory.PULL),
        SeedRoutine(3, "Lower — Foco Cuádriceps", 3, MovementCategory.LEGS),
        SeedRoutine(4, "Push — Foco Tríceps", 4, MovementCategory.PUSH),
        SeedRoutine(5, "Pull — Foco Trapecios y Espalda Media", 5, MovementCategory.PULL),
        SeedRoutine(6, "Lower — Foco Isquiotibiales y Glúteo", 6, MovementCategory.LEGS),
    )

    val ASSIGNMENTS: List<SeedAssignment> = listOf(
        // ===== Rutina 1 — Push Foco Deltoides Lateral y Medio =====
        // HU-50: the dual incline-press slot opens the routine and Elevación Lateral drops to third.
        // Press de Banca Inclinado (primario)
        pa(rv = 1, exerciseId = 18, sets = 3, sortOrder = 1, slot = 1, eq = MANCUERNA),
        // Press Militar (alternativa) — se sugiere con mancuerna, no con barra.
        pa(rv = 1, exerciseId = 34, sets = 3, sortOrder = 2, slot = 1, eq = MANCUERNA),
        pa(rv = 1, exerciseId = 19, sets = 2, sortOrder = 3, slot = 2, eq = MANCUERNA), // Press de Banca Plano
        pa(rv = 1, exerciseId = 10, sets = 3, sortOrder = 4, slot = 3, eq = MANCUERNA), // Elevación Lateral
        pa(rv = 1, exerciseId = 28, sets = 3, sortOrder = 5, slot = 4, eq = MAQUINA_CONTRACTOR), // Aperturas

        // ===== Rutina 2 — Pull Foco Dorsal Ancho =====
        // El slot dual no comparte sugerencia: la dominada no se hace en polea.
        pa(rv = 2, exerciseId = 25, sets = 3, sortOrder = 1, slot = 1, eq = POLEA), // Jalón al Pecho (primario)
        pa(rv = 2, exerciseId = 35, sets = 3, sortOrder = 2, slot = 1, eq = BARRA_FIJA), // Dominadas (alternativa)
        pa(rv = 2, exerciseId = 36, sets = 3, sortOrder = 3, slot = 2, eq = POLEA), // Remo Gironda Unilateral
        pa(rv = 2, exerciseId = 29, sets = 3, sortOrder = 4, slot = 3, eq = CABLE_WITH_ROPE), // Pull-Over
        // Curl Bayesian en Banco Inclinado
        pa(rv = 2, exerciseId = 4, sets = 3, sortOrder = 5, slot = 4, eq = MANCUERNA),
        pa(rv = 2, exerciseId = 30, sets = 3, sortOrder = 6, slot = 5, eq = MANCUERNA), // Curl Martillo
        pa(rv = 2, exerciseId = 3, sets = 3, sortOrder = 7, slot = 6, eq = POLEA), // Crunch Abdominal

        // ===== Rutina 3 — Lower Foco Cuádriceps =====
        // HU-50: the dual Hack/Prensa slot moves up to second, with 2 sets.
        pa(rv = 3, exerciseId = 1, sets = 3, sortOrder = 1, slot = 1, eq = MAQUINA_ABDUCCION_ADUCCION), // Aductores
        // Sentadilla Hack (primario)
        pa(rv = 3, exerciseId = 24, sets = 2, sortOrder = 2, slot = 2, eq = MAQUINA_HACK_SQUAT),
        // Prensa Inclinada (alternativa)
        pa(rv = 3, exerciseId = 17, sets = 2, sortOrder = 3, slot = 2, eq = MAQUINA_PRENSA_45),
        pa(rv = 3, exerciseId = 22, sets = 3, sortOrder = 4, slot = 3, eq = MANCUERNA), // Sentadilla Búlgara
        // Extensión de Cuádriceps
        pa(rv = 3, exerciseId = 11, sets = 3, sortOrder = 5, slot = 4, eq = MAQUINA_FLEXO_EXTENSION),
        // Curl de Isquiotibiales Sentado (HU-59)
        pa(rv = 3, exerciseId = 6, sets = 2, sortOrder = 6, slot = 5, eq = MAQUINA_FLEXO_EXTENSION),
        pa(rv = 3, exerciseId = 9, sets = 3, sortOrder = 7, slot = 6, eq = MAQUINA_V_SQUAT), // Elevación de Pantorrilla

        // ===== Rutina 4 — Push Foco Tríceps =====
        // HU-50: Press de Banca Plano opens the routine and Press Francés moves to third.
        pa(rv = 4, exerciseId = 19, sets = 3, sortOrder = 1, slot = 1, eq = MANCUERNA), // Press de Banca Plano
        // Extensión de Tríceps sobre Cabeza
        pa(rv = 4, exerciseId = 13, sets = 3, sortOrder = 2, slot = 2, eq = MANCUERNA),
        pa(rv = 4, exerciseId = 31, sets = 3, sortOrder = 3, slot = 3, eq = MANCUERNA), // Press Francés
        pa(rv = 4, exerciseId = 28, sets = 3, sortOrder = 4, slot = 4, eq = MAQUINA_CONTRACTOR), // Aperturas
        pa(rv = 4, exerciseId = 12, sets = 3, sortOrder = 5, slot = 5, eq = POLEA), // Extensión de Tríceps (Pushdown)

        // ===== Rutina 5 — Pull Foco Trapecios y Espalda Media =====
        // HU-50: Remo T Inclinado opens with 2 sets and Remo Gironda (formerly Remo Horizontal)
        // moves up to second, ahead of the dual Face Pull slot.
        pa(rv = 5, exerciseId = 21, sets = 2, sortOrder = 1, slot = 1, eq = MAQUINA_REMO_T), // Remo T Inclinado
        pa(rv = 5, exerciseId = 32, sets = 3, sortOrder = 2, slot = 2, eq = POLEA), // Remo Gironda
        pa(rv = 5, exerciseId = 14, sets = 3, sortOrder = 3, slot = 3, eq = POLEA), // Face Pull (primario)
        // Vuelos Posteriores (alternativa)
        pa(rv = 5, exerciseId = 26, sets = 3, sortOrder = 4, slot = 3, eq = MANCUERNA),
        // Trapecios con Apoyo en Banco Inclinado
        pa(rv = 5, exerciseId = 38, sets = 3, sortOrder = 5, slot = 4, eq = MANCUERNA),
        pa(rv = 5, exerciseId = 8, sets = 3, sortOrder = 6, slot = 5, eq = MANCUERNA), // Curl de Predicador
        pa(rv = 5, exerciseId = 3, sets = 3, sortOrder = 7, slot = 6, eq = POLEA), // Crunch Abdominal

        // ===== Rutina 6 — Lower Foco Isquiotibiales y Glúteo =====
        // HU-50: Peso Muerto Rumano moves up to second with 2 sets; the seated curl drops to fourth.
        pa(rv = 6, exerciseId = 1, sets = 3, sortOrder = 1, slot = 1, eq = MAQUINA_ABDUCCION_ADUCCION), // Aductores
        // Peso Muerto Rumano — se sugiere con barra, no con mancuerna.
        pa(rv = 6, exerciseId = 16, sets = 2, sortOrder = 2, slot = 2, eq = BARRA),
        pa(rv = 6, exerciseId = 15, sets = 3, sortOrder = 3, slot = 3, eq = BARRA), // Hip Thrust
        // Curl de Isquiotibiales Sentado
        pa(rv = 6, exerciseId = 6, sets = 3, sortOrder = 4, slot = 4, eq = MAQUINA_FLEXO_EXTENSION),
        // Extensión de Cuádriceps (HU-59)
        pa(rv = 6, exerciseId = 11, sets = 2, sortOrder = 5, slot = 5, eq = MAQUINA_FLEXO_EXTENSION),
        pa(rv = 6, exerciseId = 9, sets = 3, sortOrder = 6, slot = 6, eq = MAQUINA_V_SQUAT), // Elevación de Pantorrilla
    )

    private const val LONG_SECONDS = 20 * 60
    private const val STANDARD_SECONDS = 15 * 60
    private const val COOL_DOWN_SECONDS = 5 * 60

    /**
     * The bicycle of each routine, with its time in each stage (HU-56, CA-56.01). Routine 2 waits
     * for the full pace, and only routine 1 offers intervals (RN-4).
     */
    val CARDIO: List<SeedCardio> = listOf(
        SeedCardio(
            routineVersionId = 1,
            exerciseId = ExerciseCatalog.STATIONARY_BIKE_ID,
            type = CardioType.ZONE_2,
            adaptationSeconds = STANDARD_SECONDS,
            fullPaceSeconds = LONG_SECONDS,
            allowsIntervals = true,
        ),
        SeedCardio(
            routineVersionId = 2,
            exerciseId = ExerciseCatalog.STATIONARY_BIKE_ID,
            type = CardioType.EASY,
            adaptationSeconds = null,
            fullPaceSeconds = STANDARD_SECONDS,
        ),
        SeedCardio(
            routineVersionId = 3,
            exerciseId = ExerciseCatalog.STATIONARY_BIKE_ID,
            type = CardioType.VERY_EASY,
            adaptationSeconds = COOL_DOWN_SECONDS,
            fullPaceSeconds = COOL_DOWN_SECONDS,
            isOptional = true,
        ),
        SeedCardio(
            routineVersionId = 4,
            exerciseId = ExerciseCatalog.STATIONARY_BIKE_ID,
            type = CardioType.ZONE_2,
            adaptationSeconds = STANDARD_SECONDS,
            fullPaceSeconds = LONG_SECONDS,
        ),
        SeedCardio(
            routineVersionId = 5,
            exerciseId = ExerciseCatalog.STATIONARY_BIKE_ID,
            type = CardioType.EASY,
            adaptationSeconds = STANDARD_SECONDS,
            fullPaceSeconds = STANDARD_SECONDS,
        ),
        SeedCardio(
            routineVersionId = 6,
            exerciseId = ExerciseCatalog.STATIONARY_BIKE_ID,
            type = CardioType.VERY_EASY,
            adaptationSeconds = COOL_DOWN_SECONDS,
            fullPaceSeconds = COOL_DOWN_SECONDS,
            isOptional = true,
        ),
    )

    private fun pa(
        rv: Long,
        exerciseId: Long,
        sets: Int,
        sortOrder: Int,
        slot: Int,
        eq: Long,
    ) = SeedAssignment(
        routineVersionId = rv,
        exerciseId = exerciseId,
        sets = sets,
        reps = REPS_8_12,
        sortOrder = sortOrder,
        slot = slot,
        suggestedEquipmentTypeId = eq,
    )
}
