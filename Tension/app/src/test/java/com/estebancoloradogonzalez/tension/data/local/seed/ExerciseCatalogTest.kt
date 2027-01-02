package com.estebancoloradogonzalez.tension.data.local.seed

import com.estebancoloradogonzalez.tension.domain.model.MovementCategory
import com.estebancoloradogonzalez.tension.domain.model.ProgressionDifficulty
import com.estebancoloradogonzalez.tension.domain.rules.PlateauThresholdRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseCatalogTest {

    private fun equipmentNamesOf(id: Long): List<String> =
        ExerciseCatalog.byId(id)!!.equipmentTypeIds.map { EquipmentCatalog.byId(it)!!.name }

    private fun zoneNamesOf(zoneIds: List<Long>): List<String> =
        zoneIds.map { MuscleZoneCatalog.byId(it)!!.name }

    @Test
    fun `given the seed catalog, when counting exercises, then there are exactly 40`() {
        assertEquals(40, ExerciseCatalog.ALL.size)
    }

    @Test
    fun `exercise ids are unique`() {
        val ids = ExerciseCatalog.ALL.map { it.id }
        assertEquals(ids.size, ids.distinct().size)
    }

    // CA-39.02 — el nombre es único por sí solo: el implemento no es parte de la identidad

    @Test
    fun `exercise names are unique on their own`() {
        val names = ExerciseCatalog.ALL.map { it.name }
        assertEquals(names.size, names.distinct().size)
    }

    // ============================================================
    // CA-41.02 / CA-41.03 — Jerarquía principal / secundaria
    // ============================================================

    @Test
    fun `given the seed catalog, when counting muscle zone relations, then they total 89`() {
        assertEquals(89, ExerciseCatalog.ALL.sumOf { it.allMuscleZoneIds.size })
    }

    @Test
    fun `given the seed catalog, when splitting zone relations, then 53 are primary and 36 secondary`() {
        assertEquals(53, ExerciseCatalog.ALL.sumOf { it.primaryMuscleZoneIds.size })
        assertEquals(36, ExerciseCatalog.ALL.sumOf { it.secondaryMuscleZoneIds.size })
    }

    @Test
    fun `given the strength exercises, when reading their zones, then each has a primary one`() {
        ExerciseCatalog.ALL.filter { it.movementCategory != MovementCategory.CARDIO }.forEach { exercise ->
            assertTrue(
                "${exercise.name} sin zona principal",
                exercise.primaryMuscleZoneIds.isNotEmpty(),
            )
        }
    }

    @Test
    fun `no zone is primary and secondary of the same exercise`() {
        ExerciseCatalog.ALL.forEach { exercise ->
            val shared = exercise.primaryMuscleZoneIds
                .intersect(exercise.secondaryMuscleZoneIds.toSet())
            assertTrue(
                "${exercise.name} repite zonas entre principal y secundaria: $shared",
                shared.isEmpty(),
            )
        }
    }

    @Test
    fun `every declared muscle zone exists in the catalog and is not duplicated`() {
        ExerciseCatalog.ALL.forEach { exercise ->
            exercise.allMuscleZoneIds.forEach { zoneId ->
                assertNotNull(
                    "${exercise.name} declara una zona inexistente: $zoneId",
                    MuscleZoneCatalog.byId(zoneId),
                )
            }
            assertEquals(
                "${exercise.name} con zonas duplicadas",
                exercise.allMuscleZoneIds.size,
                exercise.allMuscleZoneIds.distinct().size,
            )
        }
    }

    @Test
    fun `no exercise declares a retired muscle zone`() {
        ExerciseCatalog.ALL.forEach { exercise ->
            exercise.allMuscleZoneIds.forEach { zoneId ->
                assertFalse(
                    "${exercise.name} usa la zona retirada $zoneId",
                    zoneId in MuscleZoneCatalog.RETIRED_IDS,
                )
            }
        }
    }

    /**
     * La tabla de CA-41.03 transcrita desde el texto de la historia, **por nombre y no por
     * id**.
     *
     * Por nombre a propósito: un id equivocado en el seed y el mismo id equivocado aquí se
     * cancelarían sin que nadie lo notara. Los nombres los fija [MuscleZoneCatalog], que
     * tiene su propia prueba contra la tabla de CA-41.01.
     */
    @Test
    fun `given the acceptance table, when reading the zones of every exercise, then the 40 match exactly`() {
        val expected = mapOf(
            "Aductores" to (listOf("Aductores") to emptyList<String>()),
            "Cruce de Polea Alta" to (listOf("Pectoral Inferior") to listOf("Deltoides Anterior")),
            "Crunch Abdominal" to (listOf("Recto Abdominal") to emptyList()),
            "Curl Bayesian en Banco Inclinado" to (listOf("Bíceps — Cabeza Larga") to emptyList()),
            "Curl de Concentración" to (listOf("Bíceps Braquial") to emptyList()),
            "Curl de Isquiotibiales Sentado" to (listOf("Isquiotibiales") to emptyList()),
            "Curl de Martillo Cruzado" to
                (listOf("Braquial", "Braquiorradial") to listOf("Bíceps Braquial")),
            "Curl de Predicador" to (listOf("Bíceps — Cabeza Corta") to emptyList()),
            "Elevación de Pantorrilla de Pie" to (listOf("Gastrocnemio") to emptyList()),
            "Elevación Lateral" to (listOf("Deltoides Lateral") to emptyList()),
            "Extensión de Cuádriceps" to (listOf("Cuádriceps") to emptyList()),
            "Extensión de Tríceps (Pushdown)" to
                (listOf("Tríceps — Cabeza Lateral", "Tríceps — Cabeza Medial") to emptyList()),
            "Extensión de Tríceps sobre Cabeza" to
                (listOf("Tríceps — Cabeza Larga") to emptyList()),
            "Face Pull" to (listOf("Deltoides Posterior", "Trapecio") to listOf("Manguito Rotador")),
            "Hip Thrust" to (listOf("Glúteo Mayor") to listOf("Isquiotibiales", "Cuádriceps")),
            "Peso Muerto Rumano" to
                (listOf("Isquiotibiales", "Glúteo Mayor") to listOf("Erectores Espinales")),
            "Prensa Inclinada" to
                (listOf("Cuádriceps", "Glúteo Mayor") to listOf("Isquiotibiales")),
            "Press de Banca Inclinado" to
                (listOf("Pectoral Superior") to listOf("Deltoides Anterior", "Tríceps Braquial")),
            "Press de Banca Plano" to
                (listOf("Pectoral Medio") to listOf("Deltoides Anterior", "Tríceps Braquial")),
            "Press Pallof" to (listOf("Oblicuos") to listOf("Recto Abdominal")),
            "Remo T Inclinado" to
                (listOf("Dorsal Ancho", "Trapecio") to listOf("Bíceps Braquial", "Romboides")),
            "Sentadilla Búlgara" to (listOf("Cuádriceps", "Glúteo Mayor") to emptyList()),
            "Sentadilla Sumo" to (listOf("Glúteo Mayor", "Cuádriceps") to listOf("Aductores")),
            "Sentadilla Hack" to (listOf("Cuádriceps") to listOf("Glúteo Mayor")),
            "Jalón al Pecho" to
                (listOf("Dorsal Ancho") to listOf("Bíceps Braquial", "Espalda Alta")),
            "Vuelos Posteriores (Pájaros)" to
                (listOf("Deltoides Posterior") to listOf("Trapecio", "Romboides")),
            "Remo al Mentón" to
                (listOf("Deltoides Lateral", "Trapecio Superior") to listOf("Bíceps Braquial")),
            "Aperturas" to (listOf("Pectoral Mayor") to listOf("Deltoides Anterior")),
            "Pull-Over" to (listOf("Dorsal Ancho") to listOf("Pectoral Inferior")),
            "Curl Martillo" to
                (listOf("Braquial", "Braquiorradial") to listOf("Bíceps Braquial")),
            "Press Francés" to (listOf("Tríceps Braquial") to emptyList()),
            // Renamed by HU-50 from "Remo Horizontal": same classification.
            "Remo Gironda" to
                (listOf("Dorsal Ancho") to listOf("Trapecio", "Romboides", "Bíceps Braquial")),
            "Zancadas (Lunges)" to (listOf("Cuádriceps", "Glúteo Mayor") to emptyList()),
            "Press Militar" to
                (listOf("Deltoides Anterior", "Deltoides Lateral") to listOf("Tríceps Braquial")),
            "Dominadas" to
                (listOf("Dorsal Ancho") to listOf("Bíceps Braquial", "Trapecio Inferior")),
            // Renamed by HU-52 from "Remo Unilateral Polea Baja": same classification.
            "Remo Gironda Unilateral" to
                (listOf("Dorsal Ancho") to listOf("Bíceps Braquial", "Romboides")),
            "Remo Unilateral Polea Alta" to
                (listOf("Dorsal Ancho", "Espalda Alta") to listOf("Bíceps Braquial")),
            // Añadido por HU-41 para el cuarto puesto del viernes.
            "Trapecios con Apoyo en Banco Inclinado" to
                (
                    listOf("Trapecio", "Trapecio Inferior") to
                        listOf("Romboides", "Deltoides Posterior")
                    ),
            // Added by HU-50 (CA-50.03): identical to Sentadilla Hack.
            "Sentadilla Squat" to (listOf("Cuádriceps") to listOf("Glúteo Mayor")),
            // Added by HU-55 (CA-55.01): no zones, so that it adds no volume to the weights.
            "Bicicleta Estática" to (emptyList<String>() to emptyList()),
        )

        assertEquals(40, expected.size)
        assertEquals(
            expected,
            ExerciseCatalog.ALL.associate { exercise ->
                exercise.name to (
                    zoneNamesOf(exercise.primaryMuscleZoneIds) to
                        zoneNamesOf(exercise.secondaryMuscleZoneIds)
                    )
            },
        )
    }

    @Test
    fun `every exercise declares a media resource`() {
        ExerciseCatalog.ALL.forEach { exercise ->
            assertTrue("${exercise.name} sin media_resource", exercise.mediaResource.isNotBlank())
        }
    }

    // ============================================================
    // CA-39.01 / CA-52.01 — Normalized equipment catalog, without the generic «Máquina»
    // ============================================================

    @Test
    fun `given the seed catalog, when listing equipment, then there are 35 atomic types in declared order`() {
        // Given
        val expected = listOf(
            // HU-52: the 19 specific machines take the place of the generic one.
            "Máquina Dual de Abducción y Aducción",
            "Máquina Hack Squat",
            "Máquina Prensa de 45°",
            "Máquina Flexo-Extensión de Pierna Dual",
            "Máquina Remo T",
            "Máquina V-Squat",
            "Máquina Contractor",
            "Máquina de Vuelos Posteriores",
            "Máquina de Crunch Abdominal",
            "Máquina de Curl Predicador",
            "Máquina de Elevaciones Laterales",
            "Máquina Hip Thrust",
            "Máquina de Press Inclinado",
            "Máquina de Press de Pecho",
            "Máquina de Press de Hombro",
            "Máquina de Jalón al Pecho",
            "Máquina de Pull-Over",
            "Máquina de Remo Sentado",
            "Máquina de Dominadas Asistidas",
            "Máquina Smith",
            "Polea",
            "Polea con Cuerda", // HU-59
            "Barra",
            "Barra Fija",
            "Mancuerna",
            "Pesa Rusa",
            "Banda Elástica",
            "Peso Corporal",
            "Peso Añadido",
            "Barra EZ",
            "TRX/Suspensión",
            "Balón Medicinal",
            "Rodillo de Abdomen",
            "Paralelas/Dip Station",
            "Bicicleta Estática",
        )

        // When
        val actual = EquipmentCatalog.ALL.map { it.name }

        // Then
        assertEquals(expected, actual)
    }

    /** El identificador encoda el orden declarado: es el que la interfaz presenta. */
    @Test
    fun `given the seed catalog, when reading equipment ids, then they are the positions one to 35`() {
        // Given
        val catalog = EquipmentCatalog.ALL

        // When
        val ids = catalog.map { it.id }

        // Then
        assertEquals((1L..35L).toList(), ids)
    }

    @Test
    fun `given the seed catalog, when looking for the generic machine, then it does not exist`() {
        // Given
        val names = EquipmentCatalog.ALL.map { it.name }

        // When
        val generic = names.filter { it == "Máquina" }

        // Then
        assertTrue(generic.isEmpty())
    }

    /** CA-52.01: the 19 machines sit right before Máquina Smith, the rest keep their order. */
    @Test
    fun `given the seed catalog, when locating maquina smith, then the 19 specific machines precede it`() {
        // Given
        val names = EquipmentCatalog.ALL.map { it.name }

        // When
        val smithIndex = names.indexOf("Máquina Smith")

        // Then
        assertEquals(19, smithIndex)
        assertEquals(EquipmentCatalog.MAQUINA_SMITH, EquipmentCatalog.ALL[smithIndex].id)
    }

    @Test
    fun `no equipment type expresses a disjunction`() {
        EquipmentCatalog.ALL.forEach { type ->
            assertFalse(
                "${type.name} expresa una disyunción, no un implemento",
                type.name.contains(" o "),
            )
        }
    }

    @Test
    fun `given the seed catalog, when looking for the retired types, then none is back`() {
        // Given
        val retired = listOf(
            "Mancuernas",
            "Pesa",
            "Máquina Multiestación",
            "Polea con Barra en V",
            "Polea con Cuerda o Polea con Barra en V",
            "Mancuerna o Polea",
            "Mancuerna o Polea o Barra",
            "Barra o Mancuernas",
            "Mancuernas o Polea",
            "Mancuerna o Pesa Rusa",
            "Barra de Pesas",
            "Kettlebell",
            "Cuerpo",
        )

        // When
        val current = EquipmentCatalog.ALL.map { it.name }

        // Then
        retired.forEach { name ->
            assertFalse("$name sigue en el catálogo", name in current)
        }
    }

    @Test
    fun `equipment names are unique`() {
        val names = EquipmentCatalog.ALL.map { it.name }
        assertEquals(names.size, names.distinct().size)
    }

    /** HU-52 (RN-1): each machine is named for what it is; the generic name is gone. */
    @Test
    fun `given the seed catalog, when reading machine names, then each one is specific`() {
        // Given
        val current = EquipmentCatalog.ALL.map { it.name }

        // When
        val machines = current.filter { it.startsWith("Máquina") }

        // Then
        assertEquals(20, machines.size) // 19 specific machines + Máquina Smith
        assertFalse("Máquina" in current)
        assertFalse("Máquina de Remo" in current)
        assertTrue("Máquina Contractor" in current)
    }

    // ============================================================
    // CA-39.02 / CA-39.06 — Un ejercicio, varios implementos
    // ============================================================

    @Test
    fun `given the seed catalog, when counting equipment relations, then they total 103`() {
        // Given
        val exercises = ExerciseCatalog.ALL

        // When
        val relations = exercises.sumOf { it.equipmentTypeIds.size }

        // Then
        assertEquals(103, relations)
    }

    /** CA-59.06 (RN-1): the rope is an implement only where it changes the weight moved. */
    @Test
    fun `given the seed catalog, when looking for the rope, then only pull-over admits it`() {
        // Given
        val rope = EquipmentCatalog.ALL.single { it.name == "Polea con Cuerda" }.id

        // When
        val admitting = ExerciseCatalog.ALL.filter { rope in it.equipmentTypeIds }.map { it.name }

        // Then
        assertEquals(listOf("Pull-Over"), admitting)
    }

    @Test
    fun `no exercise is left without equipment`() {
        ExerciseCatalog.ALL.forEach { exercise ->
            assertTrue(
                "${exercise.name} sin equipamiento admitido",
                exercise.equipmentTypeIds.isNotEmpty(),
            )
        }
    }

    @Test
    fun `every declared equipment exists in the catalog and is not duplicated`() {
        ExerciseCatalog.ALL.forEach { exercise ->
            exercise.equipmentTypeIds.forEach { id ->
                assertNotNull(
                    "${exercise.name} declara el equipamiento inexistente $id",
                    EquipmentCatalog.byId(id),
                )
            }
            assertEquals(
                "${exercise.name} con equipamientos duplicados",
                exercise.equipmentTypeIds.size,
                exercise.equipmentTypeIds.distinct().size,
            )
        }
    }

    /**
     * La tabla completa y cerrada de CA-39.06.
     *
     * Declarada como tabla y no como delta narrado: es la lección de HU-29 — una
     * recategorización enunciada por diferencias deja ambigüedad en el sembrado.
     */
    @Test
    fun `given the acceptance table, when reading the equipment of every exercise, then the 40 match exactly`() {
        val expected = mapOf(
            1L to listOf("Máquina Dual de Abducción y Aducción", "Polea", "Banda Elástica"),
            2L to listOf("Polea"),
            3L to listOf("Peso Corporal", "Polea", "Máquina de Crunch Abdominal"),
            4L to listOf("Polea", "Mancuerna"),
            5L to listOf("Mancuerna", "Polea"),
            6L to listOf("Máquina Flexo-Extensión de Pierna Dual"),
            7L to listOf("Mancuerna", "Polea"),
            8L to listOf("Barra", "Mancuerna", "Máquina de Curl Predicador", "Polea"),
            9L to listOf("Máquina V-Squat", "Máquina Smith"),
            10L to listOf("Mancuerna", "Polea", "Máquina de Elevaciones Laterales"),
            11L to listOf("Máquina Flexo-Extensión de Pierna Dual"),
            12L to listOf("Polea"),
            13L to listOf("Mancuerna", "Barra", "Polea"),
            14L to listOf("Polea", "Banda Elástica"),
            15L to listOf("Barra", "Máquina Hip Thrust", "Mancuerna", "Máquina Smith"),
            16L to listOf("Barra", "Mancuerna", "Máquina Smith"),
            17L to listOf("Máquina Prensa de 45°"),
            18L to listOf("Barra", "Mancuerna", "Máquina de Press Inclinado", "Máquina Smith"),
            19L to listOf("Barra", "Mancuerna", "Máquina de Press de Pecho", "Máquina Smith"),
            20L to listOf("Polea", "Banda Elástica"),
            21L to listOf("Barra", "Máquina Remo T"),
            22L to listOf("Peso Corporal", "Mancuerna", "Barra", "Máquina Smith"),
            23L to listOf("Mancuerna", "Pesa Rusa", "Barra", "Polea"),
            24L to listOf("Máquina Hack Squat", "Barra"),
            25L to listOf("Polea", "Máquina de Jalón al Pecho"),
            26L to listOf("Mancuerna", "Polea", "Máquina de Vuelos Posteriores"),
            27L to listOf("Barra", "Polea", "Mancuerna"),
            28L to listOf("Mancuerna", "Polea", "Máquina Contractor"),
            29L to listOf("Mancuerna", "Polea", "Polea con Cuerda", "Barra", "Máquina de Pull-Over"),
            30L to listOf("Mancuerna", "Polea"),
            31L to listOf("Barra", "Mancuerna", "Polea"),
            32L to listOf("Barra", "Mancuerna", "Polea", "Máquina de Remo Sentado"),
            33L to listOf("Peso Corporal", "Mancuerna", "Barra", "Máquina Smith"),
            34L to listOf("Barra", "Mancuerna", "Máquina de Press de Hombro", "Máquina Smith"),
            35L to listOf("Barra Fija", "Máquina de Dominadas Asistidas", "Peso Añadido"),
            36L to listOf("Polea"),
            37L to listOf("Polea"),
            38L to listOf("Mancuerna", "Barra", "Máquina Smith"),
            39L to listOf("Máquina V-Squat"), // HU-50 (CA-50.03), HU-52 (CA-52.02)
            40L to listOf("Bicicleta Estática"), // HU-55 (CA-55.01)
        )

        assertEquals(40, expected.size)
        expected.forEach { (exerciseId, equipmentNames) ->
            assertEquals(
                "Equipamiento incorrecto en ${ExerciseCatalog.byId(exerciseId)!!.name}",
                equipmentNames,
                equipmentNamesOf(exerciseId),
            )
        }
    }

    /** Cinco tipos nacen sin ejercicio semilla: disponibles a futuro (CA-39.01). */
    @Test
    fun `five equipment types have no seeded exercise`() {
        val used = ExerciseCatalog.ALL.flatMap { it.equipmentTypeIds }.toSet()
        val unused = EquipmentCatalog.ALL.filterNot { it.id in used }.map { it.name }
        assertEquals(
            listOf(
                "Barra EZ",
                "TRX/Suspensión",
                "Balón Medicinal",
                "Rodillo de Abdomen",
                "Paralelas/Dip Station",
            ),
            unused,
        )
    }

    // ============================================================
    // CA-39.07 — Renombrado de ocho ejercicios
    // ============================================================

    @Test
    fun `the eight renamed exercises carry their new names`() {
        val renamed = mapOf(
            9L to "Elevación de Pantorrilla de Pie",
            12L to "Extensión de Tríceps (Pushdown)",
            13L to "Extensión de Tríceps sobre Cabeza",
            23L to "Sentadilla Sumo",
            26L to "Vuelos Posteriores (Pájaros)",
            33L to "Zancadas (Lunges)",
            36L to "Remo Gironda Unilateral", // renamed again by HU-52
            37L to "Remo Unilateral Polea Alta",
        )
        renamed.forEach { (id, name) ->
            assertEquals(name, ExerciseCatalog.byId(id)!!.name)
        }
    }

    @Test
    fun `the former names are gone from the catalog`() {
        val formerNames = listOf(
            "Elevación de Pantorrilla en Máquina de Pie",
            "Extensión de Tríceps en Polea (Pushdown)",
            "Extensión de Tríceps por encima de la Cabeza",
            "Sentadilla de Zumo",
            "Vuelos Posteriores",
            "Zancadas",
            "Remo Unilateral en Polea Baja",
            "Remo Unilateral en Polea Alta",
        )
        formerNames.forEach { name ->
            assertNull(
                "El nombre anterior $name sigue en el catálogo",
                ExerciseCatalog.ALL.firstOrNull { it.name == name },
            )
        }
    }

    /**
     * El asset **no** se renombra: el recurso visual se conserva, como en HU-29.
     *
     * La clasificación muscular ya no se comprueba aquí: HU-41 la reescribió entera y la
     * tabla cerrada de CA-41.03 la verifica ejercicio a ejercicio. Lo que este caso
     * protege es lo que un renombrado no puede tocar — el identificador y la imagen.
     */
    @Test
    fun `each renamed exercise keeps its id and its media resource`() {
        val preserved = mapOf(
            9L to "elevacion_de_pantorrilla_en_maquina_de_pie_maquina",
            12L to "extension_de_triceps_en_polea_pushdown_polea_con_cuerda",
            13L to "extension_de_triceps_por_encima_de_la_cabeza_mancuernas",
            23L to "sentadilla_de_zumo_mancuerna",
            26L to "vuelos_posteriores_mancuernas",
            33L to "zancadas_mancuernas",
            36L to "remo_unilateral_en_polea_baja_polea",
            37L to "remo_unilateral_en_polea_alta_polea",
        )
        preserved.forEach { (id, mediaResource) ->
            assertEquals(mediaResource, ExerciseCatalog.byId(id)!!.mediaResource)
        }
    }

    @Test
    fun `given the hu-39 renames, when counting the other exercises, then thirty-two remain`() {
        val renamedIds = setOf(9L, 12L, 13L, 23L, 26L, 33L, 36L, 37L)
        assertEquals(32, ExerciseCatalog.ALL.count { it.id !in renamedIds })
    }

    @Test
    fun `exercise names do not embed their equipment variant`() {
        ExerciseCatalog.ALL.forEach { exercise ->
            assertFalse(
                "${exercise.name} incorpora la mención del equipamiento",
                exercise.name.contains(" o "),
            )
        }
    }

    // CA-29.03 — Renombrado de Tirón de Dorsales

    @Test
    fun `jalon al pecho keeps the identity of tiron de dorsales`() {
        val exercise = ExerciseCatalog.byId(25)
        assertNotNull(exercise)
        assertEquals("Jalón al Pecho", exercise!!.name)
        assertEquals("tiron_de_dorsales_polea", exercise.mediaResource)
        assertEquals(listOf(MuscleZoneCatalog.DORSAL_ANCHO), exercise.primaryMuscleZoneIds)
    }

    @Test
    fun `tiron de dorsales is not duplicated under its former name`() {
        assertNull(ExerciseCatalog.ALL.firstOrNull { it.name == "Tirón de Dorsales" })
        assertEquals(1, ExerciseCatalog.ALL.count { it.mediaResource == "tiron_de_dorsales_polea" })
    }

    // CA-50.02 — Remo Horizontal renamed

    @Test
    fun `given the seed catalog, when reading exercise 32, then it is remo gironda with its identity intact`() {
        // Given
        val id = 32L

        // When
        val exercise = ExerciseCatalog.byId(id)!!

        // Then
        assertEquals("Remo Gironda", exercise.name)
        assertEquals("remo_horizontal_polea", exercise.mediaResource)
        assertEquals(listOf("Barra", "Mancuerna", "Polea", "Máquina de Remo Sentado"), equipmentNamesOf(id))
        assertEquals(listOf(MuscleZoneCatalog.DORSAL_ANCHO), exercise.primaryMuscleZoneIds)
        assertEquals(
            listOf(MuscleZoneCatalog.TRAPECIO, MuscleZoneCatalog.ROMBOIDES, MuscleZoneCatalog.BICEPS_BRAQUIAL),
            exercise.secondaryMuscleZoneIds,
        )
        assertEquals(MovementCategory.PULL, exercise.movementCategory)
        assertEquals(ProgressionDifficulty.MEDIUM, exercise.progressionDifficulty)
    }

    @Test
    fun `given the seed catalog, when looking for remo horizontal, then it is not duplicated under its former name`() {
        // Given
        val catalog = ExerciseCatalog.ALL

        // When
        val formerName = catalog.firstOrNull { it.name == "Remo Horizontal" }
        val sharingTheAsset = catalog.count { it.mediaResource == "remo_horizontal_polea" }

        // Then
        assertNull(formerName)
        assertEquals(1, sharingTheAsset)
    }

    // CA-50.03 — Sentadilla Squat in the dictionary

    @Test
    fun `given the seed catalog, when reading sentadilla squat, then it carries the attributes of the story`() {
        // Given
        val name = "Sentadilla Squat"

        // When
        val exercise = ExerciseCatalog.ALL.single { it.name == name }

        // Then
        assertEquals(39L, exercise.id)
        assertEquals(listOf("Máquina V-Squat"), equipmentNamesOf(exercise.id))
        assertEquals(listOf("Cuádriceps"), zoneNamesOf(exercise.primaryMuscleZoneIds))
        assertEquals(listOf("Glúteo Mayor"), zoneNamesOf(exercise.secondaryMuscleZoneIds))
        assertEquals(MovementCategory.LEGS, exercise.movementCategory)
        assertFalse(exercise.isBodyweight)
        assertEquals(0, exercise.bodyWeightPercent)
        assertFalse(exercise.isIsometric)
        assertFalse(exercise.isToTechnicalFailure)
        assertEquals(ProgressionDifficulty.LOW, exercise.progressionDifficulty)
        assertEquals("sentadilla_squat", exercise.mediaResource)
    }

    /** RN-5: same muscle classification and difficulty as its sibling. */
    @Test
    fun `given sentadilla hack, when comparing sentadilla squat, then zones and difficulty are identical`() {
        // Given
        val hack = ExerciseCatalog.ALL.single { it.name == "Sentadilla Hack" }

        // When
        val squat = ExerciseCatalog.ALL.single { it.name == "Sentadilla Squat" }

        // Then
        assertEquals(hack.primaryMuscleZoneIds, squat.primaryMuscleZoneIds)
        assertEquals(hack.secondaryMuscleZoneIds, squat.secondaryMuscleZoneIds)
        assertEquals(hack.progressionDifficulty, squat.progressionDifficulty)
        assertEquals(hack.movementCategory, squat.movementCategory)
    }

    // CA-29.02 / CA-29.06 — Ejercicios nuevos

    @Test
    fun `press militar is registered with its four implements and deltoid zones`() {
        val exercise = ExerciseCatalog.byId(34)!!
        assertEquals("Press Militar", exercise.name)
        assertEquals(
            listOf("Barra", "Mancuerna", "Máquina de Press de Hombro", "Máquina Smith"),
            equipmentNamesOf(34),
        )
        // HU-41 reemplazó la zona genérica «Hombro» por los deltoides que ejecutan el
        // press, con el tríceps asistiendo.
        assertEquals(
            listOf(MuscleZoneCatalog.DELTOIDES_ANTERIOR, MuscleZoneCatalog.DELTOIDES_LATERAL),
            exercise.primaryMuscleZoneIds,
        )
        assertEquals(listOf(MuscleZoneCatalog.TRICEPS_BRAQUIAL), exercise.secondaryMuscleZoneIds)
        assertEquals("press_militar_mancuernas", exercise.mediaResource)
        assertFalse(exercise.isBodyweight)
    }

    // CA-39.05 / CA-39.06 — Dominadas

    @Test
    fun `dominadas keeps its bodyweight mark and offers peso anadido`() {
        val exercise = ExerciseCatalog.byId(35)!!
        assertEquals("Dominadas", exercise.name)
        assertEquals(listOf("Barra Fija", "Máquina de Dominadas Asistidas", "Peso Añadido"), equipmentNamesOf(35))
        assertEquals(listOf(MuscleZoneCatalog.DORSAL_ANCHO), exercise.primaryMuscleZoneIds)
        assertEquals("dominadas_barra_fija", exercise.mediaResource)
        assertTrue(exercise.isBodyweight)
    }

    @Test
    fun `dominadas is the only bodyweight exercise of the seed`() {
        val bodyweight = ExerciseCatalog.ALL.filter { it.isBodyweight }.map { it.name }
        assertEquals(listOf("Dominadas"), bodyweight)
    }

    /**
     * `Peso Añadido` existe para un solo ejercicio, y es el único de peso corporal.
     *
     * Que ningún otro lo declare no es casualidad: es lastre sobre el propio cuerpo, y sin
     * la marca de peso corporal el implemento no significa nada.
     */
    @Test
    fun `peso anadido is only admitted by the bodyweight exercise`() {
        val withAddedWeight = ExerciseCatalog.ALL
            .filter { EquipmentCatalog.PESO_ANADIDO in it.equipmentTypeIds }
        assertEquals(listOf("Dominadas"), withAddedWeight.map { it.name })
        assertTrue(withAddedWeight.all { it.isBodyweight })
    }

    @Test
    fun `no seeded exercise is isometric or to technical failure`() {
        assertTrue(ExerciseCatalog.ALL.none { it.isIsometric })
        assertTrue(ExerciseCatalog.ALL.none { it.isToTechnicalFailure })
    }

    // CA-41.03 — Auditoría de catalogación muscular

    /**
     * Recatalogado dos veces, y esta prueba registra el porqué de la segunda.
     *
     * HU-29 lo dejó en «Espalda Alta» porque el catálogo de entonces no tenía con qué
     * distinguir el deltoides lateral del trapecio superior: la única alternativa era la
     * pareja genérica «Hombro» + «Trapecio», que decía menos. Con las 33 zonas de HU-41 sí
     * la hay, y el movimiento vuelve a lo que ejecuta.
     */
    @Test
    fun `remo al menton is recatalogued onto the anatomical zones`() {
        val exercise = ExerciseCatalog.byId(27)!!
        assertEquals("Remo al Mentón", exercise.name)
        assertEquals(
            listOf(MuscleZoneCatalog.DELTOIDES_LATERAL, MuscleZoneCatalog.TRAPECIO_SUPERIOR),
            exercise.primaryMuscleZoneIds,
        )
        assertEquals(listOf(MuscleZoneCatalog.BICEPS_BRAQUIAL), exercise.secondaryMuscleZoneIds)
        // La zona genérica que HU-29 le había dado ya no le corresponde.
        assertFalse(MuscleZoneCatalog.ESPALDA_ALTA in exercise.allMuscleZoneIds)
    }

    // CA-29.07 — Preservación del diccionario

    // CA-41.03 / D13 — El ejercicio que HU-41 añade

    @Test
    fun `trapecios con apoyo is the exercise added by this story`() {
        val exercise = ExerciseCatalog.byId(38)!!
        assertEquals("Trapecios con Apoyo en Banco Inclinado", exercise.name)
        assertEquals(listOf("Mancuerna", "Barra", "Máquina Smith"), equipmentNamesOf(38))
        assertEquals(ProgressionDifficulty.MEDIUM, exercise.progressionDifficulty)
        assertFalse(exercise.isBodyweight)
        assertFalse(exercise.isIsometric)
        // El asset llegó sin el «en» que el nombre sí lleva, y manda el archivo: el asset
        // no se renombra (misma regla que HU-29).
        assertEquals("trapecios_con_apoyo_banco_inclinado_mancuernas", exercise.mediaResource)
    }

    @Test
    fun `the suggested equipment of the new exercise is its first listed option`() {
        // Regla de CA-41.07: la sugerencia del plan es el valor atómico de la primera
        // opción listada. Aquí se fija el lado del catálogo; DefaultPlanTest fija el otro.
        assertEquals(EquipmentCatalog.MANCUERNA, ExerciseCatalog.byId(38)!!.equipmentTypeIds.first())
    }

    @Test
    fun `exercises dropped from the default plan remain in the dictionary`() {
        listOf(27L, 33L, 11L).forEach { id ->
            assertNotNull("El ejercicio $id fue eliminado del catálogo", ExerciseCatalog.byId(id))
        }
    }

    // CA-32.05 / CA-32.06 — Dificultad de progresión del catálogo seed

    private val expectedHighDifficulty = listOf(
        "Aperturas",
        "Cruce de Polea Alta",
        "Curl Bayesian en Banco Inclinado",
        "Curl Martillo",
        "Curl de Concentración",
        "Curl de Martillo Cruzado",
        "Curl de Predicador",
        "Elevación Lateral",
        "Extensión de Tríceps (Pushdown)",
        "Extensión de Tríceps sobre Cabeza",
        "Face Pull",
        "Press Francés",
        "Vuelos Posteriores (Pájaros)",
    )

    private val expectedLowDifficulty = listOf(
        "Hip Thrust",
        "Peso Muerto Rumano",
        "Prensa Inclinada",
        "Press Militar",
        "Press de Banca Inclinado",
        "Press de Banca Plano",
        "Remo T Inclinado",
        "Sentadilla Hack",
        "Sentadilla Squat",
    )

    @Test
    fun `every seeded exercise declares a progression difficulty`() {
        ExerciseCatalog.ALL.forEach { exercise ->
            assertTrue(
                "${exercise.name} sin dificultad de progresión",
                exercise.progressionDifficulty in ProgressionDifficulty.entries,
            )
        }
    }

    /**
     * CA-41.03: the progression difficulty of the original 37 **does not change**. Exercise
     * 38 adds a `MEDIUM` (16 → 17) and HU-50's exercise 39 a `LOW` (8 → 9). The
     * bicycle (HU-55) is left out: the value its row carries means nothing.
     */
    @Test
    fun `given the seed catalog, when grouping by difficulty, then it splits into 13 high, 9 low and 17 medium`() {
        val byDifficulty = ExerciseCatalog.ALL
            .filter { it.movementCategory != MovementCategory.CARDIO }
            .groupingBy { it.progressionDifficulty }.eachCount()

        assertEquals(13, byDifficulty[ProgressionDifficulty.HIGH])
        assertEquals(9, byDifficulty[ProgressionDifficulty.LOW])
        assertEquals(17, byDifficulty[ProgressionDifficulty.MEDIUM])
    }

    @Test
    fun `small zone isolation work is classified as high difficulty`() {
        val actual = ExerciseCatalog.ALL
            .filter { it.progressionDifficulty == ProgressionDifficulty.HIGH }
            .map { it.name }
            .sorted()

        assertEquals(expectedHighDifficulty.sorted(), actual)
    }

    @Test
    fun `heavy multi joint compounds are classified as low difficulty`() {
        val actual = ExerciseCatalog.ALL
            .filter { it.progressionDifficulty == ProgressionDifficulty.LOW }
            .map { it.name }
            .sorted()

        assertEquals(expectedLowDifficulty.sorted(), actual)
    }

    @Test
    fun `the rest of the catalog stays on the default medium difficulty`() {
        val classified = (expectedHighDifficulty + expectedLowDifficulty).toSet()
        val medium = ExerciseCatalog.ALL
            .filter { it.progressionDifficulty == ProgressionDifficulty.MEDIUM }
            .map { it.name }

        medium.forEach { name ->
            assertFalse("$name está clasificado y no debería quedar en Media", name in classified)
        }
        assertEquals(ExerciseCatalog.ALL.size - classified.size, medium.size)
    }

    @Test
    fun `effective thresholds with the default base reflect the seed classification`() {
        val base = PlateauThresholdRule.DEFAULT_BASE_THRESHOLD

        // Base 10 desde HU-46 (CA-46.07): Alta → 20, Baja → 10, Media → 15.
        assertEquals(
            20,
            PlateauThresholdRule.effectiveThreshold(base, ExerciseCatalog.byId(10)!!.progressionDifficulty),
        )
        assertEquals(
            10,
            PlateauThresholdRule.effectiveThreshold(base, ExerciseCatalog.byId(17)!!.progressionDifficulty),
        )
        assertEquals(
            15,
            PlateauThresholdRule.effectiveThreshold(base, ExerciseCatalog.byId(25)!!.progressionDifficulty),
        )
    }

    // ============================================================
    // CA-46.08 — Categoría de movimiento. La tabla se transcribe de la historia, no del
    // código: si alguien reclasifica un ejercicio en el catálogo, este test lo delata.
    // ============================================================

    private val pushFromStory = setOf(
        "Press de Banca Plano", "Press de Banca Inclinado", "Press Militar", "Aperturas",
        "Cruce de Polea Alta", "Elevación Lateral", "Extensión de Tríceps (Pushdown)",
        "Extensión de Tríceps sobre Cabeza", "Press Francés",
    )

    private val pullFromStory = setOf(
        "Jalón al Pecho", "Dominadas", "Remo T Inclinado", "Remo Gironda",
        "Remo Gironda Unilateral", "Remo Unilateral Polea Alta", "Pull-Over", "Face Pull",
        "Vuelos Posteriores (Pájaros)", "Trapecios con Apoyo en Banco Inclinado", "Remo al Mentón",
        "Curl Martillo", "Curl Bayesian en Banco Inclinado", "Curl de Predicador",
        "Curl de Concentración", "Curl de Martillo Cruzado", "Crunch Abdominal", "Press Pallof",
    )

    private val legsFromStory = setOf(
        "Sentadilla Hack", "Prensa Inclinada", "Sentadilla Búlgara", "Sentadilla Sumo",
        "Zancadas (Lunges)", "Extensión de Cuádriceps", "Curl de Isquiotibiales Sentado",
        "Peso Muerto Rumano", "Hip Thrust", "Aductores", "Elevación de Pantorrilla de Pie",
        "Sentadilla Squat", // HU-50
    )

    private fun namesIn(category: MovementCategory): Set<String> =
        ExerciseCatalog.ALL.filter { it.movementCategory == category }.map { it.name }.toSet()

    @Test
    fun `given the story table, when counting by category, then it has 9 push, 18 pull and 12 legs`() {
        assertEquals(9, pushFromStory.size)
        assertEquals(18, pullFromStory.size)
        assertEquals(12, legsFromStory.size)
    }

    @Test
    fun `push exercises match the story table`() {
        assertEquals(pushFromStory, namesIn(MovementCategory.PUSH))
    }

    @Test
    fun `pull exercises match the story table`() {
        assertEquals(pullFromStory, namesIn(MovementCategory.PULL))
    }

    @Test
    fun `legs exercises match the story table`() {
        assertEquals(legsFromStory, namesIn(MovementCategory.LEGS))
    }

    @Test
    fun `every exercise that trains the abdomen is pull`() {
        // RN-10
        val abdomenZones = MuscleZoneCatalog.ALL.filter { it.muscleGroup == "Abdomen" }.map { it.id }.toSet()
        val abdominal = ExerciseCatalog.ALL.filter { exercise ->
            exercise.allMuscleZoneIds.any { it in abdomenZones }
        }
        assertTrue(abdominal.isNotEmpty())
        abdominal.forEach { assertEquals(it.name, MovementCategory.PULL, it.movementCategory) }
    }

    // ============================================================
    // HU-55 — The bicycle (CA-55.01, QA-01)
    // ============================================================

    @Test
    fun `given the seed catalog, when looking for cardio, then the bicycle is the only exercise`() {
        // When
        val cardio = ExerciseCatalog.ALL.filter { it.movementCategory == MovementCategory.CARDIO }

        // Then
        assertEquals(listOf("Bicicleta Estática"), cardio.map { it.name })
        val bicycle = cardio.single()
        assertEquals(ExerciseCatalog.STATIONARY_BIKE_ID, bicycle.id)
        assertEquals("bicicleta_estatica", bicycle.mediaResource)
        assertTrue(bicycle.allMuscleZoneIds.isEmpty())
        assertEquals(0, bicycle.bodyWeightPercent)
    }

    @Test
    fun `given the strength categories, when listing what can be chosen, then cardio is not there`() {
        // Given
        val expected = listOf(
            MovementCategory.PUSH,
            MovementCategory.PULL,
            MovementCategory.LEGS,
        )

        // When
        val offered = MovementCategory.STRENGTH

        // Then
        assertEquals(expected, offered)
    }

    // ============================================================
    // HU-49 — seeded body-weight percentage (CA-49.04, QA-10)
    // ============================================================

    @Test
    fun `given the seed catalog, when reading the body weight percent, then it matches the story table`() {
        // Given
        val expected = mapOf(
            "Dominadas" to 100,
            "Sentadilla Búlgara" to 85,
            "Zancadas (Lunges)" to 85,
            "Crunch Abdominal" to 35,
        )

        // When
        val actual = ExerciseCatalog.ALL.associate { it.name to it.bodyWeightPercent }

        // Then
        expected.forEach { (name, percent) -> assertEquals(name, percent, actual[name]) }
        actual.filterKeys { it !in expected }.forEach { (name, percent) -> assertEquals(name, 0, percent) }
    }

    // ============================================================
    // HU-52 — The real machines of the trainee's gym
    // ============================================================

    /** CA-52.02: the 21 exercises that admitted "Máquina" and the machine that replaces it. */
    private val machineByExercise = mapOf(
        "Aductores" to "Máquina Dual de Abducción y Aducción",
        "Sentadilla Hack" to "Máquina Hack Squat",
        "Prensa Inclinada" to "Máquina Prensa de 45°",
        "Extensión de Cuádriceps" to "Máquina Flexo-Extensión de Pierna Dual",
        "Curl de Isquiotibiales Sentado" to "Máquina Flexo-Extensión de Pierna Dual",
        "Remo T Inclinado" to "Máquina Remo T",
        "Sentadilla Squat" to "Máquina V-Squat",
        "Elevación de Pantorrilla de Pie" to "Máquina V-Squat",
        "Aperturas" to "Máquina Contractor",
        "Vuelos Posteriores (Pájaros)" to "Máquina de Vuelos Posteriores",
        "Crunch Abdominal" to "Máquina de Crunch Abdominal",
        "Curl de Predicador" to "Máquina de Curl Predicador",
        "Elevación Lateral" to "Máquina de Elevaciones Laterales",
        "Hip Thrust" to "Máquina Hip Thrust",
        "Press de Banca Inclinado" to "Máquina de Press Inclinado",
        "Press de Banca Plano" to "Máquina de Press de Pecho",
        "Press Militar" to "Máquina de Press de Hombro",
        "Jalón al Pecho" to "Máquina de Jalón al Pecho",
        "Pull-Over" to "Máquina de Pull-Over",
        "Remo Gironda" to "Máquina de Remo Sentado",
        "Dominadas" to "Máquina de Dominadas Asistidas",
    )

    @Test
    fun `given the 21 exercises that admitted maquina, when reading their equipment, then each admits its machine`() {
        // Given
        assertEquals(21, machineByExercise.size)

        machineByExercise.forEach { (exerciseName, machine) ->
            // When
            val exercise = ExerciseCatalog.ALL.single { it.name == exerciseName }

            // Then
            assertTrue("$exerciseName no admite $machine", machine in equipmentNamesOf(exercise.id))
        }
    }

    /** RN-4: one to one — the machine is the only machine-specific option each one gained. */
    @Test
    fun `given the specific machines, when counting the exercises that admit them, then only the mapped ones do`() {
        // Given
        val specificMachines = EquipmentCatalog.ALL.take(19).map { it.name }

        // When
        val admittedBy = specificMachines.associateWith { machine ->
            ExerciseCatalog.ALL.filter { machine in equipmentNamesOf(it.id) }.map { it.name }.toSet()
        }

        // Then
        specificMachines.forEach { machine ->
            val expected = machineByExercise.filterValues { it == machine }.keys
            assertEquals("Ejercicios de $machine", expected, admittedBy.getValue(machine))
        }
    }

    /** RN-2: a shared machine is a single equipment serving two exercises. */
    @Test
    fun `given the shared machines, when reading their exercises, then each one serves exactly two`() {
        // Given
        val flexoExtension = EquipmentCatalog.MAQUINA_FLEXO_EXTENSION
        val vSquat = EquipmentCatalog.MAQUINA_V_SQUAT

        // When
        val flexoExercises = ExerciseCatalog.ALL.filter { flexoExtension in it.equipmentTypeIds }.map { it.name }
        val vSquatExercises = ExerciseCatalog.ALL.filter { vSquat in it.equipmentTypeIds }.map { it.name }

        // Then
        assertEquals(listOf("Curl de Isquiotibiales Sentado", "Extensión de Cuádriceps"), flexoExercises)
        assertEquals(listOf("Elevación de Pantorrilla de Pie", "Sentadilla Squat"), vSquatExercises)
    }

    /** RN-3: the trainee's Contractor has fixed arms and cannot do rear flyes. */
    @Test
    fun `given the contractor, when reading vuelos posteriores, then it uses its own machine instead`() {
        // Given
        val flyes = ExerciseCatalog.ALL.single { it.name == "Vuelos Posteriores (Pájaros)" }
        val aperturas = ExerciseCatalog.ALL.single { it.name == "Aperturas" }

        // When
        val flyesEquipment = equipmentNamesOf(flyes.id)

        // Then
        assertFalse("Máquina Contractor" in flyesEquipment)
        assertTrue("Máquina de Vuelos Posteriores" in flyesEquipment)
        assertTrue("Máquina Contractor" in equipmentNamesOf(aperturas.id))
    }

    /** CA-52.03: renaming is not duplicating — id, implement, asset, zones, category, difficulty. */
    @Test
    fun `given exercise 36, when reading it, then it is remo gironda unilateral with its identity intact`() {
        // Given
        val id = 36L

        // When
        val exercise = ExerciseCatalog.byId(id)!!

        // Then
        assertEquals("Remo Gironda Unilateral", exercise.name)
        assertEquals("remo_unilateral_en_polea_baja_polea", exercise.mediaResource)
        assertEquals(listOf("Polea"), equipmentNamesOf(id))
        assertEquals(listOf(MuscleZoneCatalog.DORSAL_ANCHO), exercise.primaryMuscleZoneIds)
        assertEquals(
            listOf(MuscleZoneCatalog.BICEPS_BRAQUIAL, MuscleZoneCatalog.ROMBOIDES),
            exercise.secondaryMuscleZoneIds,
        )
        assertEquals(MovementCategory.PULL, exercise.movementCategory)
        assertEquals(ProgressionDifficulty.MEDIUM, exercise.progressionDifficulty)
    }

    @Test
    fun `given the seed catalog, when looking for remo unilateral polea baja, then it is not duplicated`() {
        // Given
        val catalog = ExerciseCatalog.ALL

        // When
        val formerName = catalog.firstOrNull { it.name == "Remo Unilateral Polea Baja" }
        val sharingTheAsset = catalog.count { it.mediaResource == "remo_unilateral_en_polea_baja_polea" }

        // Then
        assertNull(formerName)
        assertEquals(1, sharingTheAsset)
        assertEquals(1, catalog.count { it.name == "Remo Gironda" })
    }
}
