package com.estebancoloradogonzalez.tension.data.local.seed

import com.estebancoloradogonzalez.tension.data.local.seed.model.SeedAssignment
import com.estebancoloradogonzalez.tension.data.local.seed.model.SeedCardio
import com.estebancoloradogonzalez.tension.domain.model.CardioType
import com.estebancoloradogonzalez.tension.domain.model.MovementCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultPlanTest {

    private fun routine(routineVersionId: Long): List<Triple<Long, Int, Int>> =
        DefaultPlan.ASSIGNMENTS
            .filter { it.routineVersionId == routineVersionId }
            .sortedBy { it.sortOrder }
            .map { Triple(it.exerciseId, it.sets, it.slot) }

    private fun slotsOf(routineVersionId: Long): Map<Int, List<SeedAssignment>> =
        DefaultPlan.ASSIGNMENTS.filter { it.routineVersionId == routineVersionId }.groupBy { it.slot }

    // CA-29.01 — Composición del plan por defecto

    @Test
    fun `plan has six routines with sequential sort order`() {
        assertEquals(6, DefaultPlan.ROUTINES.size)
        assertEquals((1..6).toList(), DefaultPlan.ROUTINES.map { it.sortOrder })
        assertEquals((1L..6L).toList(), DefaultPlan.ROUTINES.map { it.id })
    }

    @Test
    fun `routine names reflect their focus`() {
        val names = DefaultPlan.ROUTINES.associate { it.id to it.name }
        assertEquals("Push — Foco Deltoides Lateral y Medio", names[1L])
        assertEquals("Pull — Foco Dorsal Ancho", names[2L])
        assertEquals("Lower — Foco Cuádriceps", names[3L])
        assertEquals("Push — Foco Tríceps", names[4L])
        assertEquals("Pull — Foco Trapecios y Espalda Media", names[5L])
        assertEquals("Lower — Foco Isquiotibiales y Glúteo", names[6L])
    }

    // CA-36.01 — El nombre de la rutina deja de depender del día

    @Test
    fun `no routine name mentions a week day`() {
        val weekDayWords = listOf(
            "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo",
        )

        DefaultPlan.ROUTINES.forEach { routine ->
            weekDayWords.forEach { day ->
                assertFalse(
                    "El nombre \"${routine.name}\" vuelve a nombrar el día $day",
                    routine.name.contains(day, ignoreCase = true),
                )
            }
        }
    }

    @Test
    fun `given the default plan, when counting assignments, then there are 37`() {
        // Given
        val assignments = DefaultPlan.ASSIGNMENTS

        // When
        val count = assignments.size

        // Then
        assertEquals(37, count)
    }

    @Test
    fun `every assignment uses the 8-12 rep range`() {
        assertTrue(DefaultPlan.ASSIGNMENTS.all { it.reps == "8-12" })
    }

    // CA-50.01 — Exact composition of the current plan, transcribed from the story table

    @Test
    fun `monday composition matches the story`() {
        assertEquals(
            listOf(
                Triple(18L, 3, 1), // Press de Banca Inclinado
                Triple(34L, 3, 1), // Press Militar
                Triple(19L, 2, 2), // Press de Banca Plano — HU-50: 3 → 2 sets
                Triple(10L, 3, 3), // Elevación Lateral — HU-50: 4 → 3 sets, moves to third
                Triple(28L, 3, 4), // Aperturas
            ),
            routine(1),
        )
    }

    @Test
    fun `tuesday composition matches the story`() {
        assertEquals(
            listOf(
                Triple(25L, 3, 1), // Jalón al Pecho — HU-50: 4 → 3 sets
                Triple(35L, 3, 1), // Dominadas
                Triple(36L, 3, 2), // Remo Gironda Unilateral
                Triple(29L, 3, 3), // Pull-Over
                Triple(4L, 3, 4), // Curl Bayesian en Banco Inclinado
                Triple(30L, 3, 5), // Curl Martillo
                Triple(3L, 3, 6), // Crunch Abdominal
            ),
            routine(2),
        )
    }

    @Test
    fun `wednesday composition matches the story`() {
        assertEquals(
            listOf(
                Triple(1L, 3, 1), // Aductores
                Triple(24L, 2, 2), // Sentadilla Hack — HU-50: 3 → 2 sets, moves up to second
                Triple(17L, 2, 2), // Prensa Inclinada
                Triple(22L, 3, 3), // Sentadilla Búlgara
                Triple(11L, 3, 4), // Extensión de Cuádriceps — HU-50: 4 → 3 sets
                Triple(6L, 2, 5), // Curl de Isquiotibiales Sentado — HU-59
                Triple(9L, 3, 6), // Elevación de Pantorrilla
            ),
            routine(3),
        )
    }

    @Test
    fun `thursday composition matches the story`() {
        assertEquals(
            listOf(
                Triple(19L, 3, 1), // Press de Banca Plano — HU-50: opens the routine
                Triple(13L, 3, 2), // Extensión de Tríceps sobre Cabeza — HU-50: 4 → 3 sets
                Triple(31L, 3, 3), // Press Francés — HU-50: moves to third
                Triple(28L, 3, 4), // Aperturas
                Triple(12L, 3, 5), // Extensión de Tríceps (Pushdown)
            ),
            routine(4),
        )
    }

    @Test
    fun `friday composition matches the story`() {
        assertEquals(
            listOf(
                Triple(21L, 2, 1), // Remo T Inclinado — HU-50: 4 → 2 sets
                Triple(32L, 3, 2), // Remo Gironda
                Triple(14L, 3, 3), // Face Pull
                Triple(26L, 3, 3), // Vuelos Posteriores
                Triple(38L, 3, 4), // Trapecios con Apoyo en Banco Inclinado
                Triple(8L, 3, 5), // Curl de Predicador
                Triple(3L, 3, 6), // Crunch Abdominal
            ),
            routine(5),
        )
    }

    @Test
    fun `saturday composition matches the story`() {
        assertEquals(
            listOf(
                Triple(1L, 3, 1), // Aductores
                Triple(16L, 2, 2), // Peso Muerto Rumano — HU-50: 3 → 2 sets, moves up to second
                Triple(15L, 3, 3), // Hip Thrust
                Triple(6L, 3, 4), // Curl de Isquiotibiales Sentado — HU-50: 4 → 3 sets
                Triple(11L, 2, 5), // Extensión de Cuádriceps — HU-59
                Triple(9L, 3, 6), // Elevación de Pantorrilla
            ),
            routine(6),
        )
    }

    /**
     * Nine set changes against the HU-41 plan: the eight the story lists plus Elevación
     * Lateral, which only the CA-50.01 table declares (confirmed by the PO).
     */
    @Test
    fun `given the hu-41 plan, when comparing set counts, then exactly nine positions changed`() {
        // Given
        val previousSets = mapOf(
            (1L to 10L) to 4,
            (1L to 19L) to 3,
            (2L to 25L) to 4,
            (2L to 35L) to 4,
            (3L to 24L) to 3,
            (3L to 17L) to 3,
            (3L to 11L) to 4,
            (4L to 13L) to 4,
            (5L to 21L) to 4,
            (6L to 16L) to 3,
            (6L to 6L) to 4,
        )

        // When
        val changed = DefaultPlan.ASSIGNMENTS.filter { assignment ->
            previousSets[assignment.routineVersionId to assignment.exerciseId]
                ?.let { it != assignment.sets } ?: false
        }

        // Then — each of the two dual slots counts once (Jalón/Dominadas, Hack/Prensa)
        assertEquals(11, changed.size)
        assertEquals(9, changed.distinctBy { it.routineVersionId to it.slot }.size)
    }

    @Test
    fun `exercises removed from the plan are no longer assigned`() {
        val assigned = DefaultPlan.ASSIGNMENTS.map { it.exerciseId }.toSet()
        assertTrue("Remo al Mentón sigue en el plan", 27L !in assigned)
        assertTrue("Zancadas sigue en el plan", 33L !in assigned)
        // HU-41 lo saca del cuarto puesto del viernes.
        assertTrue("Remo Unilateral Polea Alta sigue en el plan", 37L !in assigned)
    }

    /** Salir del plan no es salir del catálogo: siguen asignables a mano (CA-41.06, CA-50.07). */
    @Test
    fun `given the default plan, when listing unassigned exercises, then the ten remain in the dictionary`() {
        val assigned = DefaultPlan.ASSIGNMENTS.map { it.exerciseId }.toSet()
        val outside = ExerciseCatalog.ALL.map { it.id }.filter { it !in assigned }
        assertEquals(
            listOf(
                2L,
                5L,
                7L,
                20L,
                23L,
                27L,
                33L,
                37L,
                39L,
                40L,
            ),
            outside,
        )
        outside.forEach { id ->
            assertNotNull("El ejercicio $id salió del catálogo", ExerciseCatalog.byId(id))
        }
    }

    // CA-50.04 — Sentadilla Squat joins the dictionary, not the plan

    @Test
    fun `given the default plan, when looking for sentadilla squat, then it has no assignment`() {
        // Given
        val sentadillaSquat = ExerciseCatalog.ALL.single { it.name == "Sentadilla Squat" }

        // When
        val assignments = DefaultPlan.ASSIGNMENTS.filter { it.exerciseId == sentadillaSquat.id }

        // Then
        assertTrue("Sentadilla Squat no debe tener asignaciones: $assignments", assignments.isEmpty())
    }

    // ============================================================
    // CA-41.07 / CA-50.01 / CA-59.01 to CA-59.04 — The 37 assignments with their suggested equipment
    // ============================================================

    /**
     * La tabla de CA-41.07 transcrita desde el texto de la historia, por **nombre** de
     * ejercicio y de implemento.
     *
     * Por nombre y no por id por la misma razón que en [ExerciseCatalogTest]: un id
     * equivocado en el seed y el mismo id equivocado aquí se cancelarían.
     */
    @Test
    fun `given the acceptance table, when reading the 37 assignments, then each one suggests its equipment`() {
        // Given
        val expected = listOf(
            // Lunes — Push Deltoides Lateral y Medio
            Triple(1L, "Press de Banca Inclinado", "Mancuerna"),
            Triple(1L, "Press Militar", "Mancuerna"),
            Triple(1L, "Press de Banca Plano", "Mancuerna"),
            Triple(1L, "Elevación Lateral", "Mancuerna"),
            Triple(1L, "Aperturas", "Máquina Contractor"), // HU-52
            // Martes — Pull Dorsal Ancho
            Triple(2L, "Jalón al Pecho", "Polea"),
            Triple(2L, "Dominadas", "Barra Fija"),
            Triple(2L, "Remo Gironda Unilateral", "Polea"),
            Triple(2L, "Pull-Over", "Polea con Cuerda"), // HU-59
            Triple(2L, "Curl Bayesian en Banco Inclinado", "Mancuerna"),
            Triple(2L, "Curl Martillo", "Mancuerna"),
            Triple(2L, "Crunch Abdominal", "Polea"),
            // Miércoles — Lower Cuádriceps
            Triple(3L, "Aductores", "Máquina Dual de Abducción y Aducción"),
            Triple(3L, "Sentadilla Hack", "Máquina Hack Squat"),
            Triple(3L, "Prensa Inclinada", "Máquina Prensa de 45°"),
            Triple(3L, "Sentadilla Búlgara", "Mancuerna"),
            Triple(3L, "Extensión de Cuádriceps", "Máquina Flexo-Extensión de Pierna Dual"),
            Triple(3L, "Curl de Isquiotibiales Sentado", "Máquina Flexo-Extensión de Pierna Dual"), // HU-59
            Triple(3L, "Elevación de Pantorrilla de Pie", "Máquina V-Squat"), // HU-52
            // Jueves — Push Tríceps
            Triple(4L, "Press de Banca Plano", "Mancuerna"),
            Triple(4L, "Extensión de Tríceps sobre Cabeza", "Mancuerna"),
            Triple(4L, "Press Francés", "Mancuerna"),
            Triple(4L, "Aperturas", "Máquina Contractor"), // HU-52
            Triple(4L, "Extensión de Tríceps (Pushdown)", "Polea"),
            // Viernes — Pull Trapecios y Espalda Media
            Triple(5L, "Remo T Inclinado", "Máquina Remo T"),
            Triple(5L, "Remo Gironda", "Polea"),
            Triple(5L, "Face Pull", "Polea"),
            Triple(5L, "Vuelos Posteriores (Pájaros)", "Mancuerna"),
            Triple(5L, "Trapecios con Apoyo en Banco Inclinado", "Mancuerna"),
            Triple(5L, "Curl de Predicador", "Mancuerna"),
            Triple(5L, "Crunch Abdominal", "Polea"),
            // Sábado — Lower Isquiotibiales y Glúteo
            Triple(6L, "Aductores", "Máquina Dual de Abducción y Aducción"),
            Triple(6L, "Peso Muerto Rumano", "Barra"),
            Triple(6L, "Hip Thrust", "Barra"), // HU-52
            Triple(6L, "Curl de Isquiotibiales Sentado", "Máquina Flexo-Extensión de Pierna Dual"),
            Triple(6L, "Extensión de Cuádriceps", "Máquina Flexo-Extensión de Pierna Dual"), // HU-59
            Triple(6L, "Elevación de Pantorrilla de Pie", "Máquina V-Squat"), // HU-52
        )

        // When
        val actual = DefaultPlan.ASSIGNMENTS
            .sortedWith(compareBy({ it.routineVersionId }, { it.sortOrder }))
            .map {
                Triple(
                    it.routineVersionId,
                    ExerciseCatalog.byId(it.exerciseId)!!.name,
                    EquipmentCatalog.byId(it.suggestedEquipmentTypeId)!!.name,
                )
            }

        // Then
        assertEquals(37, expected.size)
        assertEquals(expected, actual)
    }

    /** CA-52.04 (RN-1): no position of the default plan suggests the generic machine. */
    @Test
    fun `given the default plan, when reading every suggestion, then none is the generic machine`() {
        // Given
        val suggestions = DefaultPlan.ASSIGNMENTS.map { EquipmentCatalog.byId(it.suggestedEquipmentTypeId)!!.name }

        // When
        val generic = suggestions.filter { it == "Máquina" }

        // Then
        assertEquals(37, suggestions.size)
        assertTrue(generic.isEmpty())
    }

    /** CA-52.04: the nine positions HU-52 changes, by routine and exercise name. */
    @Test
    fun `given the positions changed by hu-52, when reading their suggestion, then each one is the new one`() {
        // Given
        val expected = listOf(
            Triple(1L, "Aperturas", "Máquina Contractor"),
            Triple(4L, "Aperturas", "Máquina Contractor"),
            Triple(3L, "Elevación de Pantorrilla de Pie", "Máquina V-Squat"),
            Triple(6L, "Elevación de Pantorrilla de Pie", "Máquina V-Squat"),
            Triple(6L, "Hip Thrust", "Barra"),
            Triple(3L, "Aductores", "Máquina Dual de Abducción y Aducción"),
            Triple(6L, "Aductores", "Máquina Dual de Abducción y Aducción"),
            Triple(3L, "Sentadilla Hack", "Máquina Hack Squat"),
            Triple(3L, "Prensa Inclinada", "Máquina Prensa de 45°"),
            Triple(3L, "Extensión de Cuádriceps", "Máquina Flexo-Extensión de Pierna Dual"),
            Triple(6L, "Curl de Isquiotibiales Sentado", "Máquina Flexo-Extensión de Pierna Dual"),
            Triple(5L, "Remo T Inclinado", "Máquina Remo T"),
        )

        expected.forEach { (routine, exerciseName, equipmentName) ->
            // When
            val assignment = DefaultPlan.ASSIGNMENTS.single {
                it.routineVersionId == routine && ExerciseCatalog.byId(it.exerciseId)!!.name == exerciseName
            }

            // Then
            assertEquals(
                "Sugerido de $exerciseName en la rutina $routine",
                equipmentName,
                EquipmentCatalog.byId(assignment.suggestedEquipmentTypeId)!!.name,
            )
        }
    }

    /**
     * La verificación cruzada de CA-41.08, y la que más aporta de este archivo: cruza la
     * tabla de CA-41.07 con la de CA-39.06, escritas en historias distintas.
     *
     * Sin ella, una sugerencia no admitida solo aparecería como un rechazo de
     * `SetSuggestedEquipmentUseCase` en tiempo de ejecución y sobre el dispositivo.
     */
    @Test
    fun `every suggestion is an option the exercise admits`() {
        DefaultPlan.ASSIGNMENTS.forEach { assignment ->
            val exercise = ExerciseCatalog.byId(assignment.exerciseId)!!
            assertTrue(
                "${exercise.name} sugiere un implemento que no admite: " +
                    EquipmentCatalog.byId(assignment.suggestedEquipmentTypeId)?.name,
                assignment.suggestedEquipmentTypeId in exercise.equipmentTypeIds,
            )
        }
    }

    @Test
    fun `no assignment is left without a suggestion`() {
        DefaultPlan.ASSIGNMENTS.forEach { assignment ->
            assertNotNull(
                "Asignación sin implemento sugerido: ${assignment.exerciseId}",
                EquipmentCatalog.byId(assignment.suggestedEquipmentTypeId),
            )
        }
    }

    /**
     * La sugerencia **no** es la primera opción que el ejercicio lista, y conviene dejarlo
     * escrito porque invita a creerlo.
     *
     * La regla del «valor atómico de la primera opción» con la que se resolvieron las 35
     * hablaba de las tablas que el requerimiento aportó —donde `Aperturas` decía *Máquina
     * Contractor* y los agarres de polea decían *cuerda* o *barra en V*—, no del orden de
     * [ExerciseCatalog]. Son cosas distintas y 11 de las 30 asignaciones las separan: el
     * `Crunch Abdominal` lista `Peso Corporal` primero y el plan sugiere `Polea`.
     *
     * La autoridad es la tabla de CA-41.07, verificada arriba renglón a renglón, salvo los
     * dos puestos corregidos a lo que El Ejecutante hace de verdad (Press Militar con
     * mancuerna y Peso Muerto Rumano con barra). Lo único que la sugerencia sí debe cumplir
     * siempre es estar entre las opciones admitidas.
     */
    @Test
    fun `a suggestion need not be the first option the exercise lists`() {
        val deviating = DefaultPlan.ASSIGNMENTS.count { assignment ->
            val exercise = ExerciseCatalog.byId(assignment.exerciseId)!!
            assignment.suggestedEquipmentTypeId != exercise.equipmentTypeIds.first()
        }
        assertTrue("La regla del orden del catálogo no gobierna la sugerencia", deviating > 0)
    }

    @Test
    fun `the dual slot of tuesday does not share its suggestion`() {
        // Jalón al Pecho sugiere Polea y Dominadas Barra Fija: comparten puesto, series y
        // repeticiones, pero no implemento (CA-41.05).
        val slot = slotsOf(2L).getValue(1)
        assertEquals(2, slot.size)
        assertEquals(
            listOf(EquipmentCatalog.POLEA, EquipmentCatalog.BARRA_FIJA),
            slot.sortedBy { it.sortOrder }.map { it.suggestedEquipmentTypeId },
        )
    }

    @Test
    fun `dual slots share sets and reps but not necessarily equipment`() {
        val dualSlots = DefaultPlan.ASSIGNMENTS
            .groupBy { it.routineVersionId to it.slot }
            .filterValues { it.size > 1 }
        assertEquals(4, dualSlots.size)
        dualSlots.forEach { (key, assignments) ->
            assertEquals("Series distintas en el slot dual $key", 1, assignments.map { it.sets }.distinct().size)
            assertEquals("Reps distintas en el slot dual $key", 1, assignments.map { it.reps }.distinct().size)
        }
    }

    // CA-29.04 — Slots duales

    // El slot es la unidad de conteo de ejercicios de una versión

    @Test
    fun `each routine prescribes fewer exercises than assignments where a slot is dual`() {
        // Fija la expectativa que la consulta de conteo debe cumplir: un slot dual son dos
        // asignaciones y **un** ejercicio de la sesión — o se hace uno o se hace el otro.
        val expectedSlotsByRoutine = mapOf(1L to 4, 2L to 6, 3L to 6, 4L to 5, 5L to 6, 6L to 6)

        expectedSlotsByRoutine.forEach { (routineVersionId, expectedSlots) ->
            assertEquals(
                "La rutina $routineVersionId debe prescribir $expectedSlots ejercicios",
                expectedSlots,
                slotsOf(routineVersionId).size,
            )
        }
    }

    @Test
    fun `counting assignments instead of slots would inflate the four dual-slot routines`() {
        val routinesWithDualSlot = listOf(1L, 2L, 3L, 5L)

        routinesWithDualSlot.forEach { routineVersionId ->
            val assignments = DefaultPlan.ASSIGNMENTS.count { it.routineVersionId == routineVersionId }
            assertEquals(
                "La rutina $routineVersionId tiene un slot dual: una asignación de más",
                assignments - 1,
                slotsOf(routineVersionId).size,
            )
        }
    }

    @Test
    fun `plan defines exactly four dual slots`() {
        val dualSlots = DefaultPlan.ASSIGNMENTS
            .groupBy { it.routineVersionId to it.slot }
            .filterValues { it.size > 1 }
        assertEquals(4, dualSlots.size)
        assertEquals(
            listOf(1L to 1, 2L to 1, 3L to 2, 5L to 3),
            dualSlots.keys.sortedWith(compareBy({ it.first }, { it.second })),
        )
    }

    /** CA-50.05: the same four pairs, with the sets of the current plan. */
    @Test
    fun `given the default plan, when reading the dual slots, then each pair carries the sets of the story`() {
        // Given
        val expected = mapOf(
            listOf(18L, 34L) to 3, // Press de Banca Inclinado / Press Militar
            listOf(25L, 35L) to 3, // Jalón al Pecho / Dominadas
            listOf(24L, 17L) to 2, // Sentadilla Hack / Prensa Inclinada
            listOf(14L, 26L) to 3, // Face Pull / Vuelos Posteriores
        )

        // When
        val actual = DefaultPlan.ASSIGNMENTS
            .groupBy { it.routineVersionId to it.slot }
            .filterValues { it.size > 1 }
            .values
            .associate { pair ->
                pair.sortedBy { it.sortOrder }.map { it.exerciseId } to pair.first().sets
            }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no slot holds more than two exercises`() {
        DefaultPlan.ASSIGNMENTS
            .groupBy { it.routineVersionId to it.slot }
            .forEach { (key, assignments) -> assertTrue("Slot $key con ${assignments.size}", assignments.size <= 2) }
    }

    @Test
    fun `dual slot pairs share sets and reps`() {
        DefaultPlan.ASSIGNMENTS
            .groupBy { it.routineVersionId to it.slot }
            .filterValues { it.size > 1 }
            .forEach { (key, pair) ->
                assertEquals("Series distintas en $key", 1, pair.map { it.sets }.distinct().size)
                assertEquals("Repeticiones distintas en $key", 1, pair.map { it.reps }.distinct().size)
            }
    }

    @Test
    fun `primary of each dual slot is the first one listed`() {
        val primaries = DefaultPlan.ASSIGNMENTS
            .groupBy { it.routineVersionId to it.slot }
            .filterValues { it.size > 1 }
            .mapValues { (_, pair) -> pair.minByOrNull { it.sortOrder }!!.exerciseId }
        assertEquals(18L, primaries[1L to 1]) // Press de Banca Inclinado sobre Press Militar
        assertEquals(25L, primaries[2L to 1]) // Jalón al Pecho sobre Dominadas
        assertEquals(24L, primaries[3L to 2]) // Sentadilla Hack sobre Prensa Inclinada
        assertEquals(14L, primaries[5L to 3]) // Face Pull sobre Vuelos Posteriores
    }

    @Test
    fun `curl bayesian occupies a single exercise slot`() {
        val slot = slotsOf(2).values.first { assignments -> assignments.any { it.exerciseId == 4L } }
        assertEquals(1, slot.size)
    }

    // Integridad estructural

    @Test
    fun `every assigned exercise exists in the catalog`() {
        DefaultPlan.ASSIGNMENTS.forEach { assignment ->
            assertNotNull(
                "El ejercicio ${assignment.exerciseId} no existe en el catálogo",
                ExerciseCatalog.byId(assignment.exerciseId),
            )
        }
    }

    @Test
    fun `no duplicated routine version and exercise pair`() {
        val keys = DefaultPlan.ASSIGNMENTS.map { it.routineVersionId to it.exerciseId }
        assertEquals(keys.size, keys.distinct().size)
    }

    @Test
    fun `sort order is sequential within each routine version`() {
        DefaultPlan.ROUTINES.forEach { routineSeed ->
            val sortOrders = DefaultPlan.ASSIGNMENTS
                .filter { it.routineVersionId == routineSeed.id }
                .map { it.sortOrder }
                .sorted()
            assertEquals((1..sortOrders.size).toList(), sortOrders)
        }
    }

    @Test
    fun `slots are sequential within each routine version`() {
        DefaultPlan.ROUTINES.forEach { routineSeed ->
            val slots = DefaultPlan.ASSIGNMENTS
                .filter { it.routineVersionId == routineSeed.id }
                .map { it.slot }
                .distinct()
                .sorted()
            assertEquals((1..slots.size).toList(), slots)
        }
    }

    // ============================================================
    // CA-46.09 / CA-46.12 — Categoría de las rutinas y coherencia del plan
    // ============================================================

    @Test
    fun `push routines are push, pull routines are pull and lower routines are legs`() {
        val expected = mapOf(
            1L to MovementCategory.PUSH,
            2L to MovementCategory.PULL,
            3L to MovementCategory.LEGS,
            4L to MovementCategory.PUSH,
            5L to MovementCategory.PULL,
            6L to MovementCategory.LEGS,
        )
        assertEquals(expected, DefaultPlan.ROUTINES.associate { it.id to it.movementCategory })
    }

    @Test
    fun `no assignment of the default plan mixes categories`() {
        val categoryOfRoutine = DefaultPlan.ROUTINES.associate { it.id to it.movementCategory }
        DefaultPlan.ASSIGNMENTS.forEach { assignment ->
            val exercise = ExerciseCatalog.byId(assignment.exerciseId)!!
            assertEquals(
                "${exercise.name} en la rutina ${assignment.routineVersionId}",
                categoryOfRoutine.getValue(assignment.routineVersionId),
                exercise.movementCategory,
            )
        }
    }

    // ============================================================
    // CA-55.02, CA-56.01 (QA-01) — The bicycle that closes each routine
    // ============================================================

    @Test
    fun `given the story table, when reading the bicycles, then only the second waits for the full pace`() {
        // Given
        val bicycle = ExerciseCatalog.STATIONARY_BIKE_ID
        val expected = listOf(
            SeedCardio(1, bicycle, CardioType.ZONE_2, 900, 1_200, isOptional = false, allowsIntervals = true),
            SeedCardio(2, bicycle, CardioType.EASY, null, 900, isOptional = false),
            SeedCardio(3, bicycle, CardioType.VERY_EASY, 300, 300, isOptional = true),
            SeedCardio(4, bicycle, CardioType.ZONE_2, 900, 1_200, isOptional = false),
            SeedCardio(5, bicycle, CardioType.EASY, 900, 900, isOptional = false),
            SeedCardio(6, bicycle, CardioType.VERY_EASY, 300, 300, isOptional = true),
        )

        // When
        val actual = DefaultPlan.CARDIO

        // Then
        assertEquals(expected, actual)
    }

    /** HU-56, RN-5: 45 minutes a week in the adaptation and 70 at full pace, without the optional ones. */
    @Test
    fun `given the default plan, when adding up the bicycles that are not optional, then they grow from 45 to 70`() {
        // Given
        val required = DefaultPlan.CARDIO.filterNot { it.isOptional }

        // When
        val adaptationSeconds = required.sumOf { it.adaptationSeconds ?: 0 }
        val fullPaceSeconds = required.sumOf { it.fullPaceSeconds }

        // Then
        assertEquals(45 * 60, adaptationSeconds)
        assertEquals(70 * 60, fullPaceSeconds)
    }

    @Test
    fun `given the default plan, when looking for the bicycle among the weights, then it is not assigned`() {
        // Given
        val bicycle = ExerciseCatalog.STATIONARY_BIKE_ID

        // When
        val assignments = DefaultPlan.ASSIGNMENTS.filter { it.exerciseId == bicycle }

        // Then
        assertTrue(assignments.isEmpty())
    }
}
