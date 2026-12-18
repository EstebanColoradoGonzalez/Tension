## Refinamiento Técnico (Developer)
**Autor**: esteban.colorado | **Fecha**: 2026-12-18

---

### Contexto

**Arquitectura:** MVVM con capa de dominio explícita (ADR-05): UI → ViewModel → Use Case → Repository → DAO/Room. Las reglas son Kotlin puro en `domain/rules` (ADR-06). Durante la beta el esquema cambia sin migración (ADR-019, RN-13: instalación fresca).

**Feature análoga: `HU-46`, progresión por rango 8–12 y categoría (agregada el 2026-10-22, `691872b`).** Es la historia más reciente que **redefinió la lectura de la sesión** en el motor de progresión. Su recorrido es exactamente el de HU-53:

- regla pura `HypertrophyRangeRule` (lectura, racha, señal de cierre, aviso en el momento) con su test;
- estado de rango por par en `exercise_progression` y registro fiel del cierre en `session_exercise_progression`;
- cierre en `SessionRepositoryImpl.evaluateProgression` y aviso en `registerSet`/`getRegisterSetInfo`;
- resumen (`GetSessionSummaryUseCase` + `ActionSignalRule` + `SessionSummaryScreen`), sesión activa y formulario de serie;
- umbral de meseta (`PlateauThresholdRule`), strings, instrumentado `ProgresionPorRangoYCategoriaTest` y documentación.

Candidatas descartadas:

- **Más recientes pero no redefinen la lectura:** `HU-51` (2026-12-18, retiro de la descarga), `HU-52` (catálogo de máquinas), `HU-49`/`HU-50` (carga real y seed). De `HU-51` se toma solo la forma del esquema sin migración y del instrumentado (`EntrenarSinDescargasTest`).
- **Por más antigua:** `HU-40` (2026-09-07, `7c0f348`), que introdujo el par (ejercicio, implemento) y `ProgressionConsolidationRule`.

#### Hallazgos que deciden el diseño

**1. Una sola lectura de la sesión, dentro de `HypertrophyRangeRule`.** Hoy conviven `ProgressionClassificationRule.classifyStandard/classifyBodyweight` (HU-10: repeticiones totales, peso medio y RIR) y `HypertrophyRangeRule.read/nextStreak` (HU-46: mayoría y peso mayor). Se reemplazan ambas, para los ejercicios del rango, por una función pura `HypertrophyRangeRule.readSession(current, previous, plannedSets, previousStreak)` que devuelve **la clasificación, la racha, el peso de trabajo y si hubo subida**, con la precedencia de RN-4:

1. **Primera sesión** — sin sesión anterior del par. Racha 0.
2. **Peso ajustado** — el peso de trabajo bajó. Racha 0.
3. **Consolidación n de 4** — `series registradas ≥ series planificadas` y **todas** con 12 o más **y con el peso de trabajo**. n = racha anterior + 1 si el peso es el mismo de la racha, o 1 si cambió (subida). La racha se **topa en 4** (QA-06 S5: «no avanza a 5 de 4»).
4. **Progresión** — el peso subió, o con el mismo peso al menos una posición común (registrada con el peso de trabajo en ambas sesiones) ganó repeticiones. Racha 0.
5. **Sin avance** — ninguno de los anteriores. Racha 0.

El **peso de trabajo** es el de la última serie registrada del par (RN-2); sin carga externa es 0 y la comparación es solo por repeticiones (CA-53.16). Con «Peso Añadido» el lastre es el peso del par, que es otro par (HU-40). El RIR no entra (CA-53.18).

**2. `ProgressionClassification` gana los cinco valores nuevos** (`FIRST_SESSION`, `WEIGHT_ADJUSTED`, `CONSOLIDATION`, `PROGRESSION`, `NO_PROGRESS`). `POSITIVE_PROGRESSION`, `MAINTENANCE` y `REGRESSION` quedan **solo** para isométricos y «al fallo técnico» (CA-53.17): sus etiquetas vigentes se conservan. La primera sesión del rango se persiste como `FIRST_SESSION` (hoy es `null`) para que el resumen, el historial y el detalle digan «Primera sesión»; en los isométricos/al fallo sigue siendo `null`.

**3. Contador de estancamiento (CA-53.07).** `resolveNewProgressionState`: `NO_PROGRESS` suma 1 (y declara `IN_PLATEAU` al llegar a N); cualquier otra clasificación del rango lo reinicia a 0 (`IN_PROGRESSION`). Isométricos y al fallo: `MAINTENANCE`/`REGRESSION` suman como hoy. La conjunción por pares de HU-40 (`isInPlateau`) y la emisión/resolución automática de la alerta no cambian (QA-15).

**4. Sesión con avance (CA-53.10, CA-53.12).** La consolidación por ejercicio (`ProgressionConsolidationRule.consolidate`) ordena `CONSOLIDATION > PROGRESSION > POSITIVE_PROGRESSION > NO_PROGRESS > MAINTENANCE > REGRESSION > WEIGHT_ADJUSTED > FIRST_SESSION`: un par con avance basta (disyunción de HU-40), y los neutros solo quedan si todos los pares lo son. Las tres consultas de conteo (`getClassificationCountsByPeriod`, `…ForSessions`, `…BySessionIds`) pasan a contar como avance `PROGRESSION`, `CONSOLIDATION` y `POSITIVE_PROGRESSION`, y a **excluir del denominador** `FIRST_SESSION` y `WEIGHT_ADJUSTED` (y `NULL`). Así cambian de una vez la alerta de progresión lenta (y su mínimo de 3 sesiones), su detalle, la tasa de Métricas y la tendencia por grupo. Umbrales y niveles intactos (RN-11).

**5. Caída de volumen (CA-53.11).** `session_exercise_progression` gana la columna `weight_raised` (dato inmutable del cierre, igual que la clasificación). Al evaluar `TONNAGE_DROP`, los pares (ejercicio, implemento) que en el microciclo evaluado tuvieron `weight_raised = 1` o `WEIGHT_ADJUSTED` se excluyen del tonelaje **de los dos microciclos**. El filtro vive en una sola función pura (`TonnageRule`) que usan el cierre (`SessionRepositoryImpl.evaluateTonnageDrop`) y el detalle de la alerta (`AlertRepositoryImpl.buildTonnageDropTrigger`), que hoy duplican el cálculo. La fatiga dentro de la sesión nunca intervino (el tonelaje es una suma).

**6. Alerta de estancamiento (CA-53.08, CA-53.16).**
- Titular: «Llevas N sesiones con X kg|lb sin sumar repeticiones en ninguna serie» (o «con tu peso corporal» sin carga externa). X es el peso de trabajo del par que la dispara, en su última unidad de captura (HU-30, `WeightConverter`).
- Acciones, en orden y sin pesos: (1) revisar descanso, técnica y RIR; (2) bajar el peso un escalón y reconstruir de 8 a 12 —omitida sin carga externa—; (3) cambiar a la alternativa del puesto —solo si el puesto la tiene, con el acceso vigente al plan—.
- `AlertDetail.suggestedAction` pasa a `suggestedActions: List<SuggestedAction>` (nunca vacía); las demás alertas siguen con una sola acción. `SuggestedActionCard` las numera cuando hay más de una.
- Se retiran `CorrectiveActionRule`, `CorrectiveAction`, `EXTEND_REPS_BEFORE_LOAD` y `ROTATE_ROUTINE_VERSION` (acciones escalonadas de meseta): ya no tienen consumidor (CA-53.19).

**7. Aviso en el momento (CA-53.14).** `SetRangeNotice.TopOfRange(n)` se reemplaza por `TwelveReps(sessionNumber: Int?)`. Con 12 o más: primera sesión del par o peso menor que el de trabajo anterior → sin conteo; peso mayor → 1; mismo peso → racha + 1, salvo 4 de 4 con el peso dominado → «Ya toca subir el peso» / «Ya toca añadir peso extra» (vigentes). El peso de trabajo anterior se lee de `getLastHistoricalSetsForPair` (última serie), sin persistir otra copia. «Menos de 8» sigue igual (RN-12).

**8. Estado intermedio hasta HU-54 (RN-12).** La subida numérica («Subir carga → X kg») y su precarga se calculan ahora sobre el **peso de trabajo** (antes, el peso mayor). «Bajar peso» conserva la lectura por mayoría de series bajo 8 (`RangeReading.BELOW`, `last_range_reading`). La acción «Prueba subir 2.5 kg» de la progresión lenta no cambia.

**9. Resumen, historial y detalle (CA-53.13).** Un único formateador de clasificación en `ui/components` (texto + ícono, nunca solo color, RNF05) para las tres pantallas: «▲ Progresión», «◆ Consolidación n de 4», «↓ Peso ajustado», «● Sin avance», «○ Primera sesión». En el resumen, con n de 1 a 3, la línea de señal es «Consolidando — sesión n de 4 con 12 en todas las series»; con 4 de 4, la subida vigente sin «Consolidando…» y sin la línea «n de 4 sesiones en el tope». El historial del ejercicio pasa a leer la clasificación **del par** (`session_exercise_progression`) y no la consolidada, porque cada entrada ya es por implemento y necesita su «n de 4».

**10. ⚠️ Decisiones para validar con el PO.**
- **a. RIR fuera de toda clasificación (CA-53.18 vs CA-53.17).** CA-53.18 dice «ningún ejercicio»; CA-53.17 pide que isométricos y al fallo conserven sus clasificaciones. Se conservan sus **etiquetas y criterio por repeticiones/segundos totales**, pero se retira la subida de RIR ≥ 1.5 también ahí (`RIR_SIGNIFICANT_RISE` desaparece).
- **b. «Al fallo técnico» queda fuera del rango 8–12.** CA-53.17 lo describe «como hoy», pero hoy el código solo excluye a los isométricos: un ejercicio al fallo recibe lectura de rango, racha y aviso de 12. Se excluye explícitamente (cierre, aviso, señal arrastrada) y conserva la clasificación de HU-10 sin RIR.
- **c. «● Mantener — dentro del rango 8–12» se mantiene.** CA-53.13 y QA-21 no lo retiran; solo desaparecen «Mantener — N de 4 sesiones en el tope», «Suma repeticiones antes de subir peso» y «Mantener carga» en los ejercicios del rango.

---

### Reutilización

| Componente | Decisión | Motivo |
|------------|----------|--------|
| `domain/rules/HypertrophyRangeRule` (HU-46) | Se reutiliza y amplía | T4: aloja la lectura única (`readSession`), la señal y el aviso; constantes `RANGE_MIN/MAX`, `SESSIONS_TO_INCREASE` |
| `ProgressionClassification` | Se extiende | T3: cinco valores nuevos; los tres vigentes quedan para isométricos/al fallo |
| `ProgressionClassificationRule.resolveNewProgressionState` / `classifyIsometric` | Se reutilizan y ajustan | T5: contador por `NO_PROGRESS`; isométricos sin RIR |
| `ProgressionConsolidationRule` (HU-40) | Se reutiliza | T6: nuevo orden de la disyunción; `isInPlateau` sin cambios |
| `PlateauThresholdRule` (HU-32/HU-46) | Se reutiliza sin cambios | T9: umbral N efectivo |
| `ExerciseSetDao.getLastHistoricalSetsForPair` | Se reutiliza | T9: base de comparación del cierre y peso de trabajo anterior del aviso |
| `exercise_progression.top_range_streak/top_range_weight_kg/last_range_reading` | Se reutilizan (cambia su semántica, no el esquema) | T9: racha de consolidación, su peso y la lectura por mayoría bajo 8 de «Bajar peso» |
| `session_exercise_progression` | Se extiende con `weight_raised` | T1, T8: dato inmutable del cierre para la caída de volumen |
| `TonnageRule` | Se amplía con el filtro de pares | T8: una sola función para el cierre y el detalle de la alerta (hoy duplicados) |
| `ProgressionRateRule`, `AlertThresholdRule` | Se reutilizan sin cambios | T2/T8: cambia qué cuenta, no cuánto (RN-11) |
| `WeightConverter.fromKg`, `WeightUnit` (HU-30) | Se reutilizan | T7: peso del titular en la unidad de captura |
| `PlanAssignmentDao.hasSlotAlternative` + destino `SuggestedActionTarget.TrainingPlan` | Se reutilizan | T7: acción 3 y su acceso vigente |
| `SuggestedActionCard` | Se reutiliza y extiende | T12: lista numerada de acciones |
| `ProgressionIndicator` | Se reutiliza y extiende | T11: íconos de las cinco clasificaciones |
| Formateador de clasificación (`ui/components/ClassificationLabel.kt`) | Se crea una vez | T11–T12: lo usan resumen, historial y detalle de sesión (hoy cada pantalla tiene su `classificationLabel` duplicado) |
| `CorrectiveActionRule`, `CorrectiveAction` | Se retiran | T7: sin consumidor tras CA-53.08 |

### Estándares aplicables

| Regla | Sección del estándar | Aplica a |
|-------|----------------------|----------|
| Código, KDoc y comentarios en inglés; strings de UI en español en `res/values/strings.xml` (los KDoc existentes en español se editan respetando el estilo del archivo) | §2.1, §3.6 | Todas |
| Mensajes persistidos de alerta en la capa Domain (`AlertNarrativeRule`), no en recursos | §3.6 + KDoc de `AlertNarrativeRule` | T7 |
| Domain sin `android.*`/`androidx.*`; reglas puras en `domain/rules`, testeables con JUnit 4 sin emulador | §3.2, §4.1, §4.5 | T3–T8 |
| Constantes `SCREAMING_SNAKE_CASE` en `object`/`companion` | §2.5 | T4 |
| ViewModel → Use Case → Repository; el ViewModel no accede a DAOs | §4.1, §3.5 | T10–T12 |
| Estados finitos con `sealed interface`/`enum` | §3.3 | T3, T4 (`SetRangeNotice`, `RangeSignal`) |
| `!!` solo en tests; sin wildcards; trailing commas; `when` con 3+ ramas; ≤ 120 columnas | §3.1–§3.3 | Todas |
| Repository interface en Domain e impl en Data | §4.1 | T7 (`AlertRepository` sin cambio de firma), T8 |
| Esquema sin migración en beta: subir `@Database(version)` y dejar constancia en el KDoc de `Migrations` (ADR-019) | Arquitectura (ADR-019), patrón de HU-48/HU-51 | T1 |
| Tests `given …, when …, then …` con Given/When/Then; reglas sin mocks; use cases con repositorios mockeados (mockk) | §5.2–§5.4 | T14–T19 |
| Cada regla con su archivo de tests (al borrar `CorrectiveActionRule` se borra su test) | §5.5 | T14, T16 |
| Instrumentados: nombres en `snake_case` sin backticks (D8, minSdk 26) | §5.3 | T20 |
| Señales de progresión nunca solo por color: siempre con ícono (RNF05); colores semánticos como extensión del tema | §6.1, §6.4 | T11 |
| Touch targets ≥ 48 dp en los accesos de las acciones | §6.3 | T12 |

### Tareas de Implementación

#### Fase 1 — Datos (CA-53.11, CA-53.13, CA-53.15)
- [x] **T1: `session_exercise_progression.weight_raised` (INTEGER NOT NULL DEFAULT 0); esquema 28 → 29 sin migración; KDoc de `Migrations`; KDoc de `exercise_progression` con la nueva semántica de la racha (consolidación estricta, peso de trabajo)** — `data/local/entity/SessionExerciseProgressionEntity.kt`, `ExerciseProgressionEntity.kt`, `data/local/database/TensionDatabase.kt`, `Migrations.kt` (Base: subida de HU-51). Respaldo: formato 19 sin cambios (la importación toma el default si falta la columna; se verifica en `BackupRepositoryImpl`)
- [x] **T2: Consultas** — `SessionExerciseForProgression` con `plannedSets` (mismo `COALESCE` que el resumen) e `isToTechnicalFailure`; las tres consultas de conteo con la definición de sesión con avance (Hallazgo 4); historial del ejercicio con la clasificación y la racha **del par**; detalle de sesión con la racha de consolidación; `getTonnageDataBySessionIds` con `exerciseId`/`equipmentTypeId`; nueva `getWeightChangedPairsBySessionIds` — `data/local/dao/SessionExerciseDao.kt`, `SessionExerciseProgressionDao.kt`, `ExerciseSetDao.kt`, `domain/model/SetTonnageData.kt`

#### Fase 2 — Dominio (CA-53.01 – CA-53.11, CA-53.14 – CA-53.18)
- [x] **T3: `ProgressionClassification` con los cinco valores nuevos y sus predicados `isAdvance`/`isNeutral`** — `domain/model/ProgressionClassification.kt`
- [x] **T4: `HypertrophyRangeRule`: `workingWeight`, `readSession` (precedencia RN-4, posiciones comunes, series planificadas, racha topada en 4), `isBelowRange` (mayoría < 8), `sessionSignal` sobre la racha (`Progressing` → `Consolidating`), `setNotice` con `TwelveReps(n?)` y el peso de trabajo anterior; se retiran `read` por mayoría de 12, `referenceWeight` y `nextStreak`** — `domain/rules/HypertrophyRangeRule.kt` (Hallazgos 1, 7, 8)
- [x] **T5: `ProgressionClassificationRule`: solo isométricos y al fallo, sin RIR; `resolveNewProgressionState` con `NO_PROGRESS`** — `domain/rules/ProgressionClassificationRule.kt` (Hallazgos 3, 10a, 10b)
- [x] **T6: `ProgressionConsolidationRule.consolidate` con el nuevo orden** — `domain/rules/ProgressionConsolidationRule.kt` (Hallazgo 4)
- [x] **T7: Alerta de estancamiento: `AlertNarrativeRule.plateauHeadline` nuevo (peso y unidad o peso corporal) y textos de las tres acciones; `SuggestedActionKind` con `REVIEW_REST_TECHNIQUE_EFFORT`, `LOWER_WEIGHT_AND_REBUILD`, `TRY_SLOT_ALTERNATIVE` (sin `EXTEND_REPS_BEFORE_LOAD`/`ROTATE_ROUTINE_VERSION`); `SuggestedActionRule.resolve` devuelve la lista; `AlertDetail.suggestedActions`; borrar `CorrectiveActionRule` y `CorrectiveAction`** — `domain/rules/AlertNarrativeRule.kt`, `SuggestedActionRule.kt`, `domain/model/AlertDetail.kt`, `SuggestedActionKind.kt` (Hallazgo 6)
- [x] **T8: `TonnageRule.excludingPairs` y su uso en el cierre y en el detalle de la alerta** — `domain/rules/TonnageRule.kt`, `data/repository/SessionRepositoryImpl.kt`, `AlertRepositoryImpl.kt` (Hallazgo 5)

#### Fase 3 — Repositorio y casos de uso
- [x] **T9: Cierre de sesión: `evaluateProgression` con `readSession` para el rango (excluye isométricos y al fallo), `weight_raised`, `FIRST_SESSION`, contador, prescripción sobre el peso de trabajo y titular de la alerta con el par que la dispara; aviso en el momento (`rangeNotice`) con el peso de trabajo anterior; señal arrastrada sin al fallo** — `data/repository/SessionRepositoryImpl.kt` (Hallazgos 1, 3, 6, 7, 8)
- [x] **T10: Resumen: clasificación y racha por par; `ActionSignalRule` con `Consolidating` y los valores nuevos (sin `ProgressInReps`/`MaintainLoad` en el rango); `ExercisePairSummary`/`ExerciseSummaryItem`/`ExerciseHistoryEntry`/`SessionDetailExercise` con `consolidationStreak`** — `domain/usecase/session/GetSessionSummaryUseCase.kt`, `domain/rules/ActionSignalRule.kt`, `domain/model/*`, `data/repository/SessionRepositoryImpl.kt` (getExerciseHistory, getSessionDetail)
- [x] **T11: `AlertRepositoryImpl.buildSuggestedActions` con carga externa del par estancado y alternativa del puesto** — `data/repository/AlertRepositoryImpl.kt`

#### Fase 4 — UI y textos (CA-53.08, CA-53.12 – CA-53.14)
- [x] **T12: Formateador único de clasificación + `ProgressionIndicator` con íconos; resumen (líneas de clasificación y señal, «Consolidando — sesión n de 4…», sin línea de racha bajo la subida); historial; detalle de sesión** — `ui/components/ClassificationLabel.kt` (nuevo), `ui/components/ProgressionIndicator.kt`, `ui/session/SessionSummaryScreen.kt`, `ui/history/ExerciseHistoryScreen.kt`, `ui/history/SessionDetailScreen.kt`
- [x] **T13: Detalle de alerta con la lista numerada de acciones y el acceso «Cambiar a la alternativa →»; aviso de 12 en `RegisterSetViewModel`; pista de la sesión activa; strings: «Sesiones con avance», «Se considerará estancado tras N sesiones sin sumar repeticiones», avisos y señales nuevos, retiro de `summary_signal_top_of_range`/`summary_signal_streak_detail`/`set_notice_top_of_range`** — `ui/alerts/SuggestedActionCard.kt`, `ui/alerts/AlertDetailScreen.kt`, `ui/session/RegisterSetViewModel.kt`, `ui/session/ActiveSessionScreen.kt`, `res/values/strings.xml`

#### Fase 5 — Tests (CA-53.19)
- [x] **T14: `HypertrophyRangeRuleTest` reescrito con las tablas de QA: precedencia y posiciones comunes (QA-01, QA-02, QA-03, QA-05, QA-10, QA-11, QA-24), racha estricta 11/12/13 y tope 4 (QA-04, QA-06, QA-07, QA-25, QA-26, QA-27), RIR irrelevante (QA-29), aviso de 12 en todas sus variantes y < 8 (QA-22), señal de cierre con «Bajar peso» por mayoría (QA-23)** — `test/.../domain/rules/HypertrophyRangeRuleTest.kt` (cubre: `QA-01`–`QA-07`, `QA-10`, `QA-11`, `QA-22`–`QA-27`, `QA-29`)
- [x] **T15: `ProgressionClassificationRuleTest`: contador por `NO_PROGRESS` (N−1/N), reinicio con cualquier otra clasificación, isométricos sin RIR; `ProgressionConsolidationRuleTest` con el nuevo orden** — (cubre: `QA-12`, `QA-13`, `QA-28`, `QA-29`)
- [x] **T16: `SuggestedActionRuleTest`, `AlertNarrativeRuleTest`: titular con kg/lb/peso corporal, acciones 1-2-3 según carga y alternativa, sin pesos numéricos; borrar `CorrectiveActionRuleTest`** — (cubre: `QA-14`)
- [x] **T17: `TonnageRuleTest`: exclusión de pares con subida o Peso ajustado en ambos microciclos; caída real con el mismo peso sí entra** — (cubre: `QA-18`, `QA-19`)
- [x] **T18: `ActionSignalRuleTest`, `GetSessionSummaryUseCaseTest`: «Consolidando» 1–3, subida a 4 de 4, «Bajar peso», primera sesión, sin `ProgressInReps`/`MaintainLoad` en el rango** — (cubre: `QA-06`, `QA-21`, `QA-23`)
- [x] **T19: Ajuste de firmas: `GetAlertDetailUseCaseTest`, `AlertDetailViewModelTest`, `GetExerciseHistoryUseCaseTest`, `GetSessionDetailUseCaseTest`, `ExerciseHistoryViewModelTest`, `SessionDetailViewModelTest`, `RegisterSetUseCaseTest`, `RegisterSetViewModelTest`, `ActiveSessionViewModelTest`**
- [x] **T20: Instrumentados: `ProgresionPorRangoYCategoriaTest` y `ProgresionPorEquipamientoTest` adaptados a la lectura estricta; nuevo `ProgresarSumandoRepeticionesTest` sobre base real (cierre de sesiones: clasificación y racha 0→4, Peso ajustado como nueva base, contador y alerta al llegar a N con su titular, conteos de sesión con avance con neutras excluidas, `weight_raised` y exclusión en la caída de volumen, aviso de 12 con el peso de trabajo anterior)** — `androidTest/...` (Base: `EntrenarSinDescargasTest`, `ProgresionPorRangoYCategoriaTest`; cubre: `QA-09`, `QA-12`, `QA-13`, `QA-15`–`QA-18`, `QA-20`). Se compila con `assembleDebugAndroidTest`; ejecutarlo requiere un dispositivo
- [x] `QA-21` (textos en las tres pantallas) y `QA-30` (documentación) no tienen un test de UI propio: los textos salen de un único formateador (T12) cubierto indirectamente por T18, y se verifica que no queda ninguna referencia a «Progresión positiva», «Mantenimiento», «Regresión», «en el tope» ni «Suma repeticiones» fuera de la rama de isométricos/al fallo en `app/src/main`

#### Fase 6 — Documentación (CA-53.19)
- [x] **T21: `domain_and_state_model.md`** — peso de trabajo, cinco clasificaciones, racha estricta (series planificadas, peso de trabajo, 2 o 3 series), contador de estancamiento, `weight_raised`, definición de sesión con avance; sin la clasificación de HU-10 ni la lectura por mayoría de HU-46
- [x] **T22: `interfaces_contract.md`** (flujos E, G y H: resumen, aviso de 12, Métricas, alerta con sus tres acciones) y **`requirements_specification.md`** (requisitos de clasificación, racha, alertas y métricas)
- [x] **T23: `architecture_blueprint.md` y `system_definition_document.md`** — sin la lectura por mayoría estricta ni las acciones correctivas escalonadas de meseta; **`coding-standards.md` §6.1** con los colores semánticos de las clasificaciones nuevas
