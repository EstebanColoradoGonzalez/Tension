package com.estebancoloradogonzalez.tension.domain.rules

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// HU-52: the assisted pull-up machine is a specific machine, no longer the generic "Máquina".
private const val MAQUINA = "Máquina de Dominadas Asistidas"
private const val BARRA_FIJA = "Barra Fija"
private const val POLEA = "Polea"

class ExternalLoadRuleTest {

    // CA-39.05 — las cuatro opciones de Dominadas, dos comportamientos

    @Test
    fun `given a bodyweight exercise on peso corporal, when evaluated, then capture is disabled`() {
        assertFalse(
            ExternalLoadRule.isCaptureEnabled(
                isBodyweight = true,
                isIsometric = false,
                equipmentName = ExternalLoadRule.PESO_CORPORAL,
            ),
        )
    }

    @Test
    fun `given a bodyweight exercise on barra fija, when evaluated, then capture is disabled`() {
        assertFalse(
            ExternalLoadRule.isCaptureEnabled(
                isBodyweight = true,
                isIsometric = false,
                equipmentName = BARRA_FIJA,
            ),
        )
    }

    /**
     * La máquina asistida es el caso que motiva la regla: su carga es un contrapeso que
     * **resta** esfuerzo, y registrarlo como peso invertiría el significado del dato.
     */
    @Test
    fun `given a bodyweight exercise on assisted machine, when evaluated, then capture is disabled`() {
        assertFalse(
            ExternalLoadRule.isCaptureEnabled(
                isBodyweight = true,
                isIsometric = false,
                equipmentName = MAQUINA,
            ),
        )
    }

    @Test
    fun `given a bodyweight exercise on peso anadido, when evaluated, then capture is enabled`() {
        assertTrue(
            ExternalLoadRule.isCaptureEnabled(
                isBodyweight = true,
                isIsometric = false,
                equipmentName = ExternalLoadRule.PESO_ANADIDO,
            ),
        )
    }

    // El caso que la CA no contempla y la regla resuelve sin contradecirla

    /**
     * `Crunch Abdominal`, `Sentadilla Búlgara` y `Zancadas` admiten `Peso Corporal` sin
     * estar marcados como peso corporal. Decidir solo por la marca les pediría teclear un
     * peso para una serie hecha con el propio cuerpo.
     */
    @Test
    fun `given a regular exercise on peso corporal, when evaluated, then capture is disabled`() {
        assertFalse(
            ExternalLoadRule.isCaptureEnabled(
                isBodyweight = false,
                isIsometric = false,
                equipmentName = ExternalLoadRule.PESO_CORPORAL,
            ),
        )
    }

    /** Sobre un ejercicio normal la máquina sí es carga: la rama del contrapeso no aplica. */
    @Test
    fun `given a regular exercise on a machine, when evaluated, then capture is enabled`() {
        assertTrue(
            ExternalLoadRule.isCaptureEnabled(
                isBodyweight = false,
                isIsometric = false,
                equipmentName = MAQUINA,
            ),
        )
    }

    @Test
    fun `given a regular exercise on a cable, when evaluated, then capture is enabled`() {
        assertTrue(
            ExternalLoadRule.isCaptureEnabled(
                isBodyweight = false,
                isIsometric = false,
                equipmentName = POLEA,
            ),
        )
    }

    // El isométrico manda sobre el implemento: el cronómetro sustituye la captura

    @Test
    fun `given an isometric exercise, when evaluated, then capture is disabled whatever the implement`() {
        listOf(POLEA, MAQUINA, ExternalLoadRule.PESO_ANADIDO).forEach { equipment ->
            assertFalse(
                "El isométrico no captura peso con $equipment",
                ExternalLoadRule.isCaptureEnabled(
                    isBodyweight = true,
                    isIsometric = true,
                    equipmentName = equipment,
                ),
            )
        }
    }

    @Test
    fun `given no implement yet, when evaluated on a regular exercise, then capture is enabled`() {
        assertTrue(
            ExternalLoadRule.isCaptureEnabled(
                isBodyweight = false,
                isIsometric = false,
                equipmentName = null,
            ),
        )
    }

    // requiresPositiveLoad — el lastre es lo único que exige ser mayor que 0

    @Test
    fun `given peso anadido, when asked for a positive load, then it is required`() {
        assertTrue(ExternalLoadRule.requiresPositiveLoad(ExternalLoadRule.PESO_ANADIDO))
    }

    @Test
    fun `given any other implement, when asked for a positive load, then it is not required`() {
        listOf(POLEA, MAQUINA, BARRA_FIJA, ExternalLoadRule.PESO_CORPORAL, null).forEach {
            assertFalse("$it no debería exigir carga positiva", ExternalLoadRule.requiresPositiveLoad(it))
        }
    }

    // HU-52 — equipment created by the trainee (CA-52.09) and the assisted machine (CA-52.11)

    @Test
    fun `given a created equipment on a regular exercise, when evaluated, then capture is enabled`() {
        // Given — QA-18: «Máquina Glúteo Patada» on «Patada de Glúteo»
        val created = "Máquina Glúteo Patada"

        // When
        val enabled = ExternalLoadRule.isCaptureEnabled(
            isBodyweight = false,
            isIsometric = false,
            equipmentName = created,
        )

        // Then
        assertTrue(enabled)
        assertFalse(ExternalLoadRule.requiresPositiveLoad(created))
    }

    @Test
    fun `given created equipment on a bodyweight exercise, when evaluated, then capture stays disabled`() {
        // Given — QA-19: even a name that suggests ballast does not behave like Peso Añadido
        val created = listOf("Cajón de Step", "Chaleco Lastrado")

        created.forEach { name ->
            // When
            val enabled = ExternalLoadRule.isCaptureEnabled(
                isBodyweight = true,
                isIsometric = false,
                equipmentName = name,
            )

            // Then
            assertFalse(name, enabled)
            assertFalse(name, ExternalLoadRule.requiresPositiveLoad(name))
        }
    }

    @Test
    fun `given dominadas on the assisted pull-up machine, when evaluated, then capture is disabled`() {
        // Given — QA-22
        val machine = "Máquina de Dominadas Asistidas"

        // When
        val enabled = ExternalLoadRule.isCaptureEnabled(
            isBodyweight = true,
            isIsometric = false,
            equipmentName = machine,
        )

        // Then
        assertFalse(enabled)
        assertTrue(
            ExternalLoadRule.isCaptureEnabled(
                isBodyweight = true,
                isIsometric = false,
                equipmentName = ExternalLoadRule.PESO_ANADIDO,
            ),
        )
    }

    @Test
    fun `given each kind of pair, when asked if it can earn a raise, then only a weight or a ballast to add can`() {
        // Given / When / Then — HU-54 QA-21, QA-22
        assertTrue(
            "con carga externa",
            ExternalLoadRule.canEarnRaise(
                hasExternalLoad = true,
                admitsAddedWeight = false,
                equipmentName = "Mancuerna",
            ),
        )
        assertTrue(
            "Barra Fija en un ejercicio que admite «Peso Añadido»",
            ExternalLoadRule.canEarnRaise(
                hasExternalLoad = false,
                admitsAddedWeight = true,
                equipmentName = "Barra Fija",
            ),
        )
        assertFalse(
            "Máquina de Dominadas Asistidas: progresar es quitar contrapeso",
            ExternalLoadRule.canEarnRaise(
                hasExternalLoad = false,
                admitsAddedWeight = true,
                equipmentName = ExternalLoadRule.ASSISTED_PULL_UP_MACHINE,
            ),
        )
        assertFalse(
            "peso corporal sin «Peso Añadido» (Fondos)",
            ExternalLoadRule.canEarnRaise(
                hasExternalLoad = false,
                admitsAddedWeight = false,
                equipmentName = "Paralelas/Dip Station",
            ),
        )
    }
}
