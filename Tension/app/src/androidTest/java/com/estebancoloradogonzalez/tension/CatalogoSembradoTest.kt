package com.estebancoloradogonzalez.tension

import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.estebancoloradogonzalez.tension.data.local.database.TensionDatabase
import com.estebancoloradogonzalez.tension.data.local.seed.PrepopulateCallback
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Integridad del catálogo que `PrepopulateFacade` siembra en una instalación limpia.
 *
 * Sustituye a `MigrationV6ToV7Test` y `MigrationV7ToV8Test`, que llevaban rotas desde que la
 * migración `8→9` renombró el vocabulario del dominio: consultaban `module_code`,
 * `module_version_id` y la tabla `module_version`, que dejaron de existir, y fallaban con
 * `no such column`. Su nombre además prometía algo que no hacían — construían una base en
 * memoria **en la versión actual**, donde `addMigrations` no llega a ejecutarse nunca, así que
 * jamás ejercitaron una migración. Lo que sí comprobaban, y aquí se conserva, es que el
 * sembrado deja un catálogo coherente. Las migraciones de verdad las cubre
 * [MigrationV16ToV19Test].
 *
 * Las afirmaciones son **invariantes, no cifras fijadas a mano**. Las antiguas clavaban
 * conteos concretos —14 ejercicios en el módulo A, 93 asignaciones— y el catálogo cambió sin
 * que nadie tocara la prueba: aserciones así envejecen mal y acaban desactivadas o ignoradas.
 * Lo que no puede cambiar sin que algo esté roto es que el plan esté completo y sin referencias
 * colgando.
 */
@RunWith(AndroidJUnit4::class)
class CatalogoSembradoTest {

    private lateinit var db: TensionDatabase

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, TensionDatabase::class.java)
            .addCallback(PrepopulateCallback())
            .build()
        // Fuerza la creación y con ella el sembrado.
        db.openHelper.writableDatabase
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun cada_rutina_tiene_version_inicial_y_version_vigente() {
        val rutinas = contar("SELECT COUNT(*) FROM routine")
        assertTrue("El plan por defecto no puede estar vacío", rutinas > 0)
        assertEquals(
            "Cada rutina necesita su versión inicial",
            rutinas,
            contar("SELECT COUNT(*) FROM routine_version"),
        )
        assertEquals(
            "Cada rutina necesita una versión marcada como vigente",
            rutinas,
            contar("SELECT COUNT(*) FROM routine_current_version"),
        )
    }

    @Test
    fun ninguna_version_de_rutina_queda_sin_ejercicios() {
        val vacias = contar(
            """
            SELECT COUNT(*) FROM routine_version rv
            WHERE NOT EXISTS (
                SELECT 1 FROM plan_assignment pa WHERE pa.routine_version_id = rv.id
            )
            """.trimIndent(),
        )
        assertEquals("Hay versiones de rutina sin un solo ejercicio asignado", 0, vacias)
    }

    /**
     * El orden de los ejercicios dentro de una rutina es lo que la pantalla de sesión recorre,
     * así que un hueco o un duplicado en `sort_order` se ve directamente como un ejercicio que
     * se salta o se repite.
     */
    @Test
    fun el_orden_dentro_de_cada_rutina_es_una_secuencia_desde_uno() {
        val desordenadas = contar(
            """
            SELECT COUNT(*) FROM (
                SELECT routine_version_id
                FROM plan_assignment
                GROUP BY routine_version_id
                HAVING MIN(sort_order) != 1
                    OR MAX(sort_order) != COUNT(*)
                    OR COUNT(DISTINCT sort_order) != COUNT(*)
            )
            """.trimIndent(),
        )
        assertEquals("Hay rutinas con el orden de ejercicios roto", 0, desordenadas)
    }

    @Test
    fun ninguna_asignacion_apunta_a_algo_inexistente() {
        assertEquals(
            "Asignaciones que apuntan a un ejercicio que no existe",
            0,
            contar(
                "SELECT COUNT(*) FROM plan_assignment pa " +
                    "LEFT JOIN exercise e ON e.id = pa.exercise_id WHERE e.id IS NULL",
            ),
        )
        assertEquals(
            "Asignaciones que apuntan a una versión de rutina que no existe",
            0,
            contar(
                "SELECT COUNT(*) FROM plan_assignment pa " +
                    "LEFT JOIN routine_version rv ON rv.id = pa.routine_version_id " +
                    "WHERE rv.id IS NULL",
            ),
        )
    }

    /**
     * The seeded equipment catalog has 35 atomic types (HU-39, HU-52, HU-55, HU-59). One more or one less
     * means the seed and the acceptance table diverged.
     *
     * Snake case instead of backticks with spaces: test names in `androidTest` are dexed, and
     * D8 rejects spaces in method names below API 30 (minSdk is 26).
     */
    @Test
    fun given_a_fresh_install_when_counting_equipment_then_there_are_35_types() {
        // Given
        val sql = "SELECT COUNT(*) FROM equipment_type"

        // When
        val count = contar(sql)

        // Then
        assertEquals("El catálogo de equipamiento debe tener 35 tipos atómicos", 35, count)
    }

    /** HU-59 (CA-59.06): each leg day gains one position. */
    @Test
    fun given_a_fresh_install_when_counting_assignments_then_there_are_37() {
        // Given
        val sql = "SELECT COUNT(*) FROM plan_assignment"

        // When
        val count = contar(sql)

        // Then
        assertEquals("El plan por defecto debe tener 37 asignaciones", 37, count)
    }

    /** HU-52 (CA-52.01): no generic «Máquina»; the 19 specific machines come before the Smith. */
    @Test
    fun given_a_fresh_install_when_reading_machines_then_no_generic_one_and_19_precede_smith() {
        // Given
        val genericSql = "SELECT COUNT(*) FROM equipment_type WHERE name = 'Máquina'"
        val beforeSmithSql = "SELECT COUNT(*) FROM equipment_type WHERE name LIKE 'Máquina%' AND id < " +
            "(SELECT id FROM equipment_type WHERE name = 'Máquina Smith')"

        // When
        val generic = contar(genericSql)
        val beforeSmith = contar(beforeSmithSql)

        // Then
        assertEquals(0, generic)
        assertEquals(19, beforeSmith)
    }

    /**
     * Sin equipamiento un ejercicio no se puede registrar: el formulario de serie no tendría
     * ninguna opción que ofrecer y el equipamiento es obligatorio en la serie.
     */
    @Test
    fun todo_ejercicio_admite_al_menos_un_equipamiento() {
        val huerfanos = contar(
            "SELECT COUNT(*) FROM exercise e " +
                "LEFT JOIN exercise_equipment ee ON ee.exercise_id = e.id " +
                "WHERE ee.exercise_id IS NULL",
        )
        assertEquals("Hay ejercicios sin ningún equipamiento admitido", 0, huerfanos)
    }

    @Test
    fun las_relaciones_ejercicio_equipamiento_no_cuelgan_de_nada() {
        assertEquals(
            "Relaciones que apuntan a un ejercicio que no existe",
            0,
            contar(
                "SELECT COUNT(*) FROM exercise_equipment ee " +
                    "LEFT JOIN exercise e ON e.id = ee.exercise_id WHERE e.id IS NULL",
            ),
        )
        assertEquals(
            "Relaciones que apuntan a un equipamiento que no existe",
            0,
            contar(
                "SELECT COUNT(*) FROM exercise_equipment ee " +
                    "LEFT JOIN equipment_type et ON et.id = ee.equipment_type_id " +
                    "WHERE et.id IS NULL",
            ),
        )
    }

    /**
     * Sin zona muscular un ejercicio no entra en la distribución de volumen ni en el análisis
     * de fatiga por grupo: existe en el catálogo pero es invisible para las métricas.
     * El cardio no tiene zonas a propósito: no cuenta en las estadísticas de pesas (CA-55.09).
     */
    @Test
    fun todo_ejercicio_tiene_al_menos_una_zona_muscular() {
        val huerfanos = contar(
            "SELECT COUNT(*) FROM exercise e " +
                "LEFT JOIN exercise_muscle_zone z ON z.exercise_id = e.id " +
                "WHERE z.exercise_id IS NULL AND e.movement_category <> 'CARDIO'",
        )
        assertEquals("Hay ejercicios sin ninguna zona muscular asociada", 0, huerfanos)
    }

    /**
     * Los 7 días existen siempre y el domingo queda sin rutina, que es el modo en que el
     * descanso se vuelve un concepto visible en lugar de una fila ausente (HU-36).
     */
    @Test
    fun la_semana_esta_completa_con_el_domingo_en_descanso() {
        assertEquals("Deben existir los 7 días", 7, contar("SELECT COUNT(*) FROM week_day"))

        val domingo = db.openHelper.readableDatabase.query(
            "SELECT code, routine_id FROM week_day WHERE id = 7",
        ).use { cursor ->
            assertTrue("Falta el domingo", cursor.moveToNext())
            cursor.getString(0) to if (cursor.isNull(1)) null else cursor.getLong(1)
        }
        assertEquals("SUNDAY", domingo.first)
        assertNull("El domingo no lleva rutina asignada", domingo.second)

        assertEquals(
            "Los días de lunes a sábado deben tener rutina",
            0,
            contar("SELECT COUNT(*) FROM week_day WHERE id < 7 AND routine_id IS NULL"),
        )
    }

    /**
     * Las tablas de historial nacen vacías pero accesibles. Una instalación limpia que no
     * pudiera consultarlas reventaría en la primera pantalla que las lee.
     */
    @Test
    fun las_tablas_de_historial_existen_y_se_pueden_consultar() {
        listOf(
            "session",
            "session_exercise",
            "exercise_set",
            "exercise_progression",
            "alert",
            "rotation_state",
            "day_skip",
            "daily_routine_override",
            "tree_state",
            "exercise_equipment",
            "session_exercise_progression",
        ).forEach { tabla ->
            db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM $tabla").use { cursor ->
                assertTrue("La tabla $tabla no es consultable", cursor.moveToNext())
            }
        }
    }

    // ============================================================
    // HU-41 — jerarquía de zonas y equipamiento sugerido del plan
    // ============================================================

    /**
     * Invariantes, no cifras: las tablas cerradas de CA-41.01, CA-41.03 y CA-41.07 las
     * verifican los tests JVM contra el texto de la historia. Lo que aquí no puede fallar
     * sin que algo esté roto es que el sembrado deje el esquema coherente.
     */
    @Test
    fun toda_relacion_de_zona_declara_su_jerarquia() {
        assertEquals(
            "Hay relaciones ejercicio-zona con is_primary fuera de {0,1}",
            0,
            contar("SELECT COUNT(*) FROM exercise_muscle_zone WHERE is_primary NOT IN (0, 1)"),
        )
    }

    @Test
    fun ningun_ejercicio_queda_sin_zona_principal() {
        assertEquals(
            "Hay ejercicios sin ninguna zona principal",
            0,
            contar(
                """
                SELECT COUNT(*) FROM exercise e
                WHERE e.movement_category <> 'CARDIO' AND NOT EXISTS (
                    SELECT 1 FROM exercise_muscle_zone emz
                    WHERE emz.exercise_id = e.id AND emz.is_primary = 1
                )
                """,
            ),
        )
    }

    /**
     * La PK `(exercise_id, muscle_zone_id)` hace irrepresentable que una zona sea principal
     * y secundaria a la vez (CA-41.09). Esto comprueba que la PK sigue siendo esa: si
     * alguien la ampliara con `is_primary`, la contradicción pasaría a ser posible y este
     * caso lo vería.
     */
    @Test
    fun una_zona_no_puede_ser_principal_y_secundaria_del_mismo_ejercicio() {
        assertEquals(
            0,
            contar(
                """
                SELECT COUNT(*) FROM (
                    SELECT exercise_id, muscle_zone_id
                    FROM exercise_muscle_zone
                    GROUP BY exercise_id, muscle_zone_id
                    HAVING COUNT(*) > 1
                )
                """,
            ),
        )
    }

    @Test
    fun ninguna_zona_queda_huerfana_de_grupo_muscular() {
        assertEquals(
            0,
            contar("SELECT COUNT(*) FROM muscle_zone WHERE muscle_group IS NULL OR muscle_group = ''"),
        )
        assertEquals(
            "El orden del catálogo debe ser único: es el que gobierna el selector",
            contar("SELECT COUNT(*) FROM muscle_zone"),
            contar("SELECT COUNT(DISTINCT sort_order) FROM muscle_zone"),
        )
    }

    @Test
    fun ninguna_asignacion_del_plan_queda_sin_equipamiento_sugerido() {
        assertEquals(
            0,
            contar("SELECT COUNT(*) FROM plan_assignment WHERE suggested_equipment_type_id IS NULL"),
        )
    }

    /**
     * La verificación cruzada de CA-41.08 sobre la base ya sembrada: toda sugerencia debe
     * estar entre los implementos que su ejercicio admite.
     *
     * Su gemela JVM cruza las mismas dos tablas en los datos semilla. Esta comprueba que
     * el sembrado las escribió como las declaran, que es el otro modo de romperlo.
     */
    @Test
    fun toda_sugerencia_del_plan_es_una_opcion_admitida_por_su_ejercicio() {
        assertEquals(
            "Hay asignaciones que sugieren un implemento que el ejercicio no admite",
            0,
            contar(
                """
                SELECT COUNT(*) FROM plan_assignment pa
                WHERE NOT EXISTS (
                    SELECT 1 FROM exercise_equipment ee
                    WHERE ee.exercise_id = pa.exercise_id
                      AND ee.equipment_type_id = pa.suggested_equipment_type_id
                )
                """,
            ),
        )
    }

    private fun contar(sql: String): Int = contar(db.openHelper.readableDatabase, sql)

    private fun contar(db: SupportSQLiteDatabase, sql: String): Int =
        db.query(sql).use { if (it.moveToNext()) it.getInt(0) else -1 }
}
