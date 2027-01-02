## Refinamiento Técnico — Historia #60: Subir de peso por la primera serie

**Autor**: esteban.colorado | **Fecha**: 2027-01-01

### Contexto

**Función análoga:** HU-54 (corregir el peso en el momento) y HU-53 (sumar repeticiones). Dejaron la lectura única, la racha por par, la subida pendiente y el aviso que esta historia cambia. HU-59, la última implementada, solo tocó datos semilla.

**Hallazgos que deciden el diseño:**

- **El esquema no cambia.** `top_range_streak`, `top_range_weight_kg`, `raise_pending` y `mastered_weight_kg` sirven con la regla nueva. Tampoco cambia el respaldo.
- **La cuenta depende solo de la primera serie y de la racha guardada.** Una única función la calcula para el cierre y para el aviso, así no pueden contradecirse. El aviso deja de leer la sesión anterior (CA-60.01, CA-60.03, CA-60.06).
- **La clasificación ya no decide si hay cuenta.** "Primera sesión" y "Peso ajustado" pueden quedar en 1 de 2 (CA-60.04, CA-60.06). El resumen ya toma "Consolidando" de la racha y no de la clasificación, así que lo muestra sin cambios.
- **La base de la sesión anterior depende de si hubo bajada obligatoria** (CA-60.09). Las series del par no lo dicen por sí solas: la bajada exige que su primera serie sea la serie 1 del ejercicio. La consulta de la sesión anterior debe traer `set_number`.
- **La bajada voluntaria se puede deducir de las series guardadas.** La consulta de la comparación de volumen excluye también los pares con alguna serie más ligera que la primera, solo en ejercicios del rango 8–12 (CA-60.08, CA-60.14).
- **"Primera serie" es la primera del par, no la del ejercicio** (CA-60.12). El aviso de menos de 8 repeticiones sigue mirando la serie 1 del ejercicio (HU-54).
- **Las series planificadas dejan de intervenir** (CA-60.10). Se retiran de la regla y de la consulta del cierre, que ya no tiene otro uso para ellas.
- **El titular de estancamiento toma hoy el peso de la última serie.** Pasa a usar el peso de trabajo y la unidad de esa misma serie (CA-60.14, RN-3).

### ⚠️ Decisiones para validar con el PO

El PO aprobó las cuatro propuestas el 2027-01-01.

1. **Aviso al corregir la primera serie de 11 a 12 (CA-60.11).** Hoy, al corregir, la sesión muestra "Serie 1 corregida", y el aviso se ve en la tarjeta del formulario de la serie siguiente. **Propuesta:** mantenerlo así, como en HU-54. La alternativa es mostrar el aviso también al corregir.
2. **Subir el peso después de la primera serie.** La historia no lo cubre: con 20×10, 22.5×10 tras una sesión de 20×10, 20×10, la sesión es "Sin avance", porque ninguna serie ganó repeticiones con el mismo peso. Hoy sería "Progresión". **Propuesta:** aplicar CA-60.07 tal como está escrito. La subida cuenta cuando se hace en la primera serie.
3. **Lastre añadido en la misma sesión.** Con la subida pendiente en Barra Fija, si se hace primero «Peso Añadido» y luego Barra Fija × 12, la indicación ya se cumplió y la cuenta vuelve a 0 (CA-54.12). **Propuesta:** no mostrar ningún aviso en esa serie, porque diría que toca agregar un lastre que ya se agregó.
4. **RF-25 (Doble Umbral).** **Propuesta:** reescribirlo como "Dominio del peso por la primera serie" y conservar su número, porque otros documentos lo citan. En el glosario, "Doble Umbral" queda como término retirado.

### Reutilización

| Componente | Decisión | Motivo |
|---|---|---|
| `HypertrophyRangeRule` | Modificar | Concentra el peso de trabajo, la lectura, la cuenta y el aviso |
| `WeightCorrectionRule.appliedLowering` | Sin cambios | Sirve para la sesión actual y para la anterior |
| `WeightCorrectionRule.check`, `ballastAdded`, `isRaiseStillPending` | Sin cambios | Las restricciones de HU-54 siguen igual |
| `ExternalLoadRule.canEarnRaise` | Sin cambios | Ya excluye la máquina asistida y los ejercicios sin «Peso Añadido» (CA-60.13) |
| `PrefilledLoadRule` | Sin cambios | La precarga sigue siendo el último peso (CA-60.08) |
| `ActionSignalRule`, `GetSessionSummaryUseCase` | Solo KDoc | Ya leen la racha y la constante |
| `previousSetNotice` y su tarjeta | Sin cambios | Se calculan de las series guardadas: al corregir, el aviso aparece o desaparece |
| `getWeightChangedPairsBySessionIds` | Modificar | La usan el cierre y el detalle de la alerta; un solo cambio cubre ambos |

### Estándares aplicables

- §2.1: código, KDoc y pruebas en inglés; textos en español en `strings.xml` (§3.6).
- §3.3: los avisos siguen siendo una `sealed interface`.
- §4.1 y §4.5: la regla es Kotlin puro. El repositorio solo le entrega datos.
- §5.2 a §5.5: Given / When / Then; en `androidTest`, nombres en snake case.
- §2.5 usa `SESSIONS_TO_INCREASE = 4` como ejemplo: se actualiza.
- Choque: parte del KDoc de los archivos afectados está en español. Solo se cambia lo que toca la historia.

### Tareas

- [x] **T1: regla** — `HypertrophyRangeRule.kt`: constante en 2; peso de trabajo de la primera serie, o de la última con bajada obligatoria; cuenta única para cierre y aviso; `readSession` sin series planificadas y con la bajada de la sesión anterior; avance por posición con el mismo peso; avisos de 1 de 2, 2 de 2 y lastre (cubre: QA-01, QA-03, QA-04, QA-06, QA-07, QA-08, QA-09)
- [x] **T2: consultas** — `ExerciseSetDao.kt` (`set_number`), `SessionExerciseDao.kt` (sin series planificadas), `SessionExerciseProgressionDao.kt` (bajada voluntaria fuera de la comparación de volumen) (cubre: QA-07, QA-08)
- [x] **T3: cierre y aviso** — `SessionRepositoryImpl.kt`: base de la sesión anterior, aviso por la primera serie del par, sin aviso si el lastre ya se agregó, peso de trabajo en el titular de estancamiento (cubre: QA-02, QA-07, QA-08, QA-10, QA-11, QA-12, QA-13)
- [x] **T4: textos** — `strings.xml`, `RegisterSetScreen.kt`: avisos de CA-60.03, "de 2" y "con 12 en la primera serie"; se retira el aviso suelto "12 repeticiones" (cubre: QA-03, QA-05)
- [x] **T5: KDoc** — modelos, entidades, `ClassificationLabel.kt`, `RangeSignalHint.kt`, `SessionSummaryScreen.kt`, `ActionSignalRule.kt` y `GetSessionSummaryUseCase.kt`: menciones a "4 de 4", "todas las series" y "última serie" (cubre: QA-05)
- [x] **T6: pruebas unitarias** — `HypertrophyRangeRuleTest.kt` con las tablas de `qa.md`; `GetSessionSummaryUseCaseTest.kt`, `ActionSignalRuleTest.kt` y `RegisterSetViewModelTest.kt` adaptadas (cubre: QA-01, QA-03, QA-04, QA-06, QA-08, QA-09, QA-12, QA-13)
- [x] **T7: instrumentadas existentes** — `ProgresarSumandoRepeticionesTest.kt`, `ProgresionPorRangoYCategoriaTest.kt`, `CorrectWeightInTheMomentTest.kt`, `ProgresionPorEquipamientoTest.kt`: retirar lo que la historia contradice y comprobar las demás que cierran sesiones con 12 repeticiones
- [x] **T8: instrumentada nueva** — `RaiseByFirstSetTest.kt`: subida en dos sesiones y su bloqueo, primera sesión, bajada voluntaria con volumen y precarga, bajada obligatoria, dos días con distinto número de series, corrección, dos implementos, peso corporal y máquina asistida, isométrico y al fallo, RIR y puesto, estancamiento (cubre: QA-02, QA-04, QA-07, QA-08, QA-09, QA-10, QA-11, QA-12, QA-13)
- [x] **T9: documentos** — `requirements_specification.md` (RF-23 a RF-26, RF-31, RF-59, RNF-30 y glosario), `system_definition_document.md`, `domain_and_state_model.md`, `interfaces_contract.md`, `architecture_blueprint.md` y `coding-standards.md` §2.5
- [x] **T11: aviso que no se veía** — `ActiveSessionScreen.kt`: el aviso se cancelaba antes de mostrarse, desde HU-46. Apareció en el recorrido (cubre: QA-03)
- [x] **T10: recorrido en el emulador** — aviso, resumen, lista, preview e historial; que los textos largos no se corten (cubre: QA-03, QA-05)

### No automatizable

- **QA-05** (Media): la ausencia de textos de la regla anterior se comprueba con una búsqueda en `strings.xml` y con las capturas de T10.
