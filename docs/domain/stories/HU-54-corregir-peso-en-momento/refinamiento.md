## Refinamiento Técnico (Developer)
**Autor**: esteban.colorado | **Fecha**: 2026-12-18

---

### Contexto

**Arquitectura:** MVVM con capa de dominio explícita (ADR-05): UI → ViewModel → Use Case → Repository → DAO/Room. Las reglas son Kotlin puro en `domain/rules` (ADR-06). Durante la beta el esquema cambia sin migración (ADR-019, RN-11: instalación fresca).

**Feature análoga: `HU-53`, progresar es sumar repeticiones (agregada el 2026-12-18, `2168361` + `234a390`).** Es la historia más reciente y la que dejó en el código exactamente lo que esta reemplaza: la lectura única (`HypertrophyRangeRule.readSession`), la racha de consolidación por par, la subida numérica «estado intermedio hasta HU-54», «Bajar peso» por mayoría, el aviso en el momento (`setNotice`) y las acciones sin número de la alerta de estancamiento. Su recorrido es el de HU-54: regla pura + estado por par en `exercise_progression` + cierre en `SessionRepositoryImpl.evaluateProgression` + aviso en `registerSet` + resumen (`GetSessionSummaryUseCase`/`ActionSignalRule`/`SessionSummaryScreen`) + lista de la sesión + alertas + strings + instrumentado + documentación.

Candidatas descartadas por más antiguas: `HU-46` (2026-10-22, progresión por rango: origen de `HypertrophyRangeRule`, `last_range_reading` y el aviso en directo), `HU-47` (2026-10-23, corrección de la última serie: `CorrectSetUseCase`/`correctSet`, que aquí gana la validación) y `HU-31` (memoria del último peso, `PrefilledLoadRule`). De `HU-52` (más reciente que HU-46 pero sin lectura de sesión) solo se toma el nombre de la `Máquina de Dominadas Asistidas`.

#### Hallazgos que deciden el diseño

**1. La indicación de subir pasa a ser un estado persistido del par (CA-54.01, RN-2).** Hoy «subir» se deriva de `top_range_streak = 4`, que vuelve a 0 en cuanto una sesión no consolida. CA-54.01 exige que no desaparezca hasta cumplirse. `exercise_progression` gana:
- `raise_pending` (`INTEGER NOT NULL DEFAULT 0`): se fija al cierre cuando la racha del par llega a 4 y el par **puede ganar subida** (Hallazgo 6).
- `mastered_weight_kg` (`REAL`, nulable): el peso dominado (el de trabajo de esa cuarta consolidación; 0 en un par sin carga externa).

Se **cumple** al cierre: un par con carga externa que tuvo series en la sesión la cumplió por construcción (su primera serie solo se guarda por encima del dominado); un par sin carga externa la cumple si en la sesión hubo una serie con «Peso Añadido» y lastre > 0, y entonces su racha vuelve a 0 (CA-54.12). Mientras la sesión está en curso, la indicación de la lista y del preview se **deriva** (`raise_pending` y el par aún sin serie en la sesión / sin lastre registrado), así desaparece en cuanto se guarda la primera serie que la cumple (QA-06) sin escribir nada fuera del cierre.

**2. Dos restricciones al guardar o corregir una serie — una sola regla pura (CA-54.03, CA-54.05, CA-54.11, CA-54.13, CA-54.14).** Nueva `WeightCorrectionRule` en `domain/rules` que devuelve un `SetLoadViolation?`:
- **Subida obligatoria:** `raise_pending` del par y la serie es la **primera del par** en ese ejercicio-en-sesión → con carga externa, el peso debe ser mayor que el dominado (`RaiseRequired(masteredKg)`, M3); sin carga externa, solo se admite si antes en la sesión hubo lastre > 0 (`BallastRequired`, M4). Otro implemento no la hereda (RN-9); «Peso Añadido» es otro par, así que se guarda y es justamente lo que la cumple.
- **Bajada obligatoria:** la serie 1 del ejercicio-en-sesión tiene menos de 8 repeticiones, el par lleva carga externa y la serie que se guarda es la **segunda de ese mismo par** → el peso debe ser menor que el de la serie 1 (`LowerRequired(firstSetKg)`, M2). Si la segunda serie de la sesión es con otro implemento, no aplica a ella (CA-54.14); la tercera nunca se bloquea (CA-54.08); sin carga externa solo hay aviso (CA-54.12). Con «Peso Añadido» ambas comparan el lastre (CA-54.13).
- Comparación en kg canónicos con la tolerancia de 0.01 kg de `HypertrophyRangeRule` (CA-54.10): 45 lb = 20.41 kg > 20 kg; 55 lb = 24.95 kg < 25 kg.
- Isométricos y «al fallo técnico» quedan fuera (CA-54.16).

La regla la evalúa el repositorio **dentro de la transacción** de `registerSet` y de `correctSet` (como la ventana de HU-47): `registerSet` devuelve `SetSaveResult.Saved(notice)` o `SetSaveResult.Rejected(violation)` sin escribir nada, y `correctSet` igual. Es un resultado, no una excepción (coding-standards §4.4). El ViewModel muestra el mensaje en el campo de peso, conservando lo tecleado, con el peso en la **unidad de captura activa** y el redondeo de HU-30 («20 kg», «44.1 lb», «60 lb»).

**3. Aviso de peso excesivo solo por la primera serie (CA-54.04, CA-54.08, CA-54.12).** `setNotice` devuelve `LowerNextSet` solo si la serie guardada es la **serie 1** del ejercicio-en-sesión con menos de 8, con o sin carga externa (las dominadas también avisan). El formulario de la serie 2 ya repite el aviso de la serie anterior (`previousSetNotice`), así que se abre con M1 visible; al corregir la serie 1 a 8 o más, el aviso y el bloqueo desaparecen porque ambos se derivan de las series persistidas (CA-54.11).

**4. «Peso ajustado» por bajada obligatoria (CA-54.06, CA-54.15).** `readSession` recibe `weightLowered` (serie 1 del ejercicio-en-sesión del mismo par con menos de 8, con carga externa, y el par tiene una segunda serie, que por la restricción fue más baja). Precedencia: Primera sesión > **Peso ajustado** > Consolidación > Progresión > Sin avance, sin comparar con la sesión anterior; la racha queda en 0 y el último peso es la nueva base.

**5. Se retira todo número propuesto (CA-54.01, CA-54.02, CA-54.07, CA-54.09).**
- `LoadIncrementResolver` (2.5 / 5 kg) y `prescribeLoad` se eliminan. `exercise_progression.prescribed_load_kg`, `last_range_reading`, `session_exercise_progression.prescribed_load_kg` y `range_reading` se **retiran** del esquema (29 → 30, sin migración). El respaldo sigue en formato 19: la importación ya descarta las claves que la tabla no tiene (`BackupRepositoryImpl.columnsOf`), y las columnas nuevas toman su default.
- `RangeReading`, `readBelow`, `RangeSignal.Decrease`, `ActionSignal.DecreaseLoad` y la señal «▼ Bajar peso / Tú eliges cuánto» desaparecen. `SetRangeNotice.IncreaseDue`/`AddWeightDue` («Ya toca…») se reemplazan por `RaiseDue(addBallast)`: al guardar la **última serie del puesto** que completa la cuarta consolidación, «Es momento de subir el peso — tú eliges cuánto» / «…agregar lastre…»; las series anteriores con 12 conservan el aviso de HU-53.
- `ActionSignal.IncreaseLoad(targetKg, streak)` → `IncreaseLoad(streak)`; el resumen dice «▲ Es momento de subir el peso — tú eliges cuánto» (o «agregar lastre»). La rama heredada de `ActionSignalRule` que comparaba una carga prescrita se retira.
- **Precarga y lista (CA-54.07):** `PrefilledLoadRule.resolve` queda con la memoria (serie anterior del par en la sesión → última serie del par en su sesión cerrada más reciente). La lista de la sesión y el preview dejan de mostrar `MAX(prescribed_load_kg)` entre pares (la causa de la incoherencia) y muestran el peso que el formulario precargaría para el **par que el formulario preseleccionaría** (último implemento de la sesión → sugerido por el plan → último usado → primera opción), con la indicación/consolidación **de ese mismo par**. El preview gana la indicación, que hoy no muestra.
- Alerta de progresión lenta: propone las tres acciones de la de estancamiento (`SuggestedActionRule`), con las mismas condiciones; se retiran `INCREASE_LOAD_SLIGHTLY` («Prueba subir 2.5 kg…») y `SWITCH_TO_SLOT_ALTERNATIVE`, que solo usaba esa alerta.

**6. Quién puede ganar la indicación (CA-54.12, CA-54.16).** Un par del rango 8–12 con carga externa, o sin carga externa si el ejercicio admite «Peso Añadido» **y el implemento no es la Máquina de Dominadas Asistidas** (progresar ahí es quitar contrapeso). Hoy esa máquina recibe «añadir peso extra»: se corrige. Sin «Peso Añadido» (Fondos) no hay indicación ni bloqueo. Lo decide `ExternalLoadRule.canEarnRaise`, junto a las demás decisiones por nombre de implemento.

**7. ⚠️ Decisiones para validar con el PO.**
- **a. «Primera serie» de la subida = primera serie del par en la sesión.** Si se hace la serie 1 con Polea y la serie 2 con Mancuerna (pendiente), la serie 2 es la primera con Mancuerna y se exige subir (RN-9: cada implemento, sus reglas).
- **b. Bloqueo y botón Guardar.** Tras el rechazo el mensaje ocupa el error del campo de peso y Guardar queda deshabilitado hasta que se cambie el peso o el implemento (volver a guardar lo mismo sería rechazado igual). El botón sigue visible.
- **c. La lista y el preview muestran el peso del par preseleccionado**, no el mayor entre implementos. Un par sin historial muestra «Sin historial — establecer carga» aunque otro implemento sí lo tenga: es lo que precargará el formulario.
- **d. Respaldo formato 19 sin cambio.** Un respaldo exportado antes de HU-54 no trae `raise_pending`: al restaurarlo, un par en 4 de 4 queda sin indicación pendiente (beta, RN-11).

---

### Reutilización

| Componente | Decisión | Motivo |
|------------|----------|--------|
| `domain/rules/HypertrophyRangeRule` (HU-46/53) | Se reutiliza y ajusta | T4: `readSession` con `weightLowered`, `sessionSignal`/`carriedSignal` sobre racha e indicación pendiente, `setNotice` solo serie 1 y `RaiseDue`; se retiran `RangeReading`, `readBelow`, `Decrease`, `IncreaseDue`, `AddWeightDue` |
| `ExternalLoadRule` (HU-39/52) | Se reutiliza y amplía | T3: `canEarnRaise` (Hallazgo 6) junto a las demás decisiones por nombre de implemento |
| `WeightCorrectionRule` + `SetLoadViolation` | Se crea | T3: no hay regla que bloquee una serie por progresión (HU-46 definió que los avisos nunca bloqueaban); una sola regla para registrar y corregir (T7, T8), igual que `SetValuesRule` |
| `SetSaveResult` (modelo) | Se crea una vez | T7, T8, T10: lo devuelven `registerSet` y `correctSet` y lo leen sus dos use cases y el ViewModel |
| `SetValuesRule` (HU-47) | Se reutiliza sin cambios | T9: validaciones de valores, antes de la regla de progresión |
| `PrefilledLoadRule` (HU-31) | Se reutiliza y simplifica | T6: única precedencia del último peso, para el formulario **y** para la lista y el preview |
| `resolveEquipmentPreselection` / `resolvePrefilledLoad` (`SessionRepositoryImpl`) | Se reutilizan | T6: el par y el peso que muestran la lista y el preview son los del formulario |
| `ExerciseSetDao.getLastWeightForPair…`, `getSetsForSessionExercise`, `getLastHistoricalSetsForPair`, `getLastEquipmentTypeIdForExercise`, `PlanAssignmentDao.getSuggestedEquipmentForSession` | Se reutilizan | T6–T8: memoria del par, primera serie de la sesión, preselección |
| `ExerciseProgressionDao.getByPair` / `getAllByExercise` | Se reutilizan | T5, T7: indicación pendiente por par; cumplimiento del lastre sobre todos los pares sin carga |
| `ActionSignalRule`, `GetSessionSummaryUseCase`, `SessionSummaryScreen` | Se reutilizan y ajustan | T11, T13: señal sin número |
| `SuggestedActionRule` (acciones de estancamiento de HU-53) | Se reutiliza | T12: la progresión lenta propone las mismas tres acciones |
| `WeightConverter` (HU-30) | Se reutiliza y amplía | T10: `formatForDisplay(kg, unit)` para «20 kg» / «44.1 lb» en los mensajes |
| `previousSetNotice` / tarjeta de aviso de `RegisterSetScreen` | Se reutilizan | T10: M1 visible al abrir la serie 2 |
| Pista de indicación (`rangeHint` privada de `ActiveSessionScreen`) | Se extrae una vez a `ui/components/RangeSignalHint.kt` | T13: la usan la lista de la sesión y el preview |
| `LoadIncrementResolver` | Se retira | T5: sin consumidor tras CA-54.02 |

### Estándares aplicables

| Regla | Sección del estándar | Aplica a |
|-------|----------------------|----------|
| Código, KDoc y comentarios en inglés (los KDoc existentes en español se editan respetando el estilo del archivo); strings de UI en español en `res/values/strings.xml` | §2.1, §3.6 | Todas |
| Domain sin `android.*`/`androidx.*`; reglas puras en `domain/rules`, un archivo por regla, testeables con JUnit 4 sin emulador | §3.2, §4.1, §4.5 | T3, T4 |
| Use Case retorna resultado al ViewModel y las validaciones son un resultado, no una excepción no capturada; el ViewModel lo mapea a estado observable (error inline) | §4.4 | T7–T10 |
| ViewModel → Use Case → Repository; el ViewModel no accede a DAOs ni contiene reglas de negocio; la Screen no valida | §4.1, §3.5 | T10, T13 |
| Estados finitos con `sealed interface`; `data class` para modelos | §3.3 | T3, T4, T7 (`SetLoadViolation`, `SetSaveResult`, `SetRangeNotice`) |
| Constantes `SCREAMING_SNAKE_CASE` en `object`/`companion` | §2.5 | T3 |
| `!!` solo en tests; sin wildcards; trailing commas; `when` con 3+ ramas; ≤ 120 columnas | §3.1–§3.3 | Todas |
| Esquema sin migración en beta: subir `@Database(version)` y dejar constancia en el KDoc de `Migrations` (ADR-019); respaldo sin cambio de formato | Arquitectura (ADR-019), patrón de HU-51/HU-53 | T1 |
| Tests `given …, when …, then …` con Given/When/Then; reglas sin mocks; use cases con repositorios mockeados; ViewModels con `StandardTestDispatcher` | §5.2–§5.5 | T14–T19 |
| Cada regla con su archivo de tests (al borrar `LoadIncrementResolver` se borra su test) | §5.5 | T14 |
| Instrumentados en `snake_case` sin backticks (D8, minSdk 26) | §5.3 | T20 |
| Señales nunca solo por color: siempre con ícono/símbolo (▲, ◆) | §6.4 (RNF05) | T13 |
| Touch targets ≥ 48 dp (no se añaden controles nuevos) | §6.3 | T13 |

### Tareas de Implementación

#### Fase 1 — Datos (CA-54.01, CA-54.02, CA-54.17)
- [x] **T1: Esquema 29 → 30 sin migración: `exercise_progression` gana `raise_pending` (NOT NULL DEFAULT 0) y `mastered_weight_kg` (REAL nulable) y retira `prescribed_load_kg` y `last_range_reading`; `session_exercise_progression` retira `prescribed_load_kg` y `range_reading`; KDoc de `Migrations`; comentario de claves retiradas en `BackupRepositoryImpl`** — `data/local/entity/ExerciseProgressionEntity.kt`, `SessionExerciseProgressionEntity.kt`, `data/local/database/TensionDatabase.kt`, `Migrations.kt` (Base: T1 de HU-53)
- [x] **T2: Consultas: la lista de la sesión y el preview sin `MAX(prescribed_load_kg)` ni el estado de rango por subconsulta (lo resuelve el repositorio por par, Hallazgo 5); resumen por par sin `prescribed_load_kg`/`range_reading`** — `data/local/dao/SessionExerciseDao.kt`, `PlanAssignmentDao.kt`, `SessionExerciseProgressionDao.kt`, `ExerciseProgressionDao.kt`

#### Fase 2 — Dominio (CA-54.02 – CA-54.16)
- [x] **T3: `WeightCorrectionRule` (subida obligatoria, lastre obligatorio, bajada obligatoria; tolerancia kg) + `SetLoadViolation`; `ExternalLoadRule.canEarnRaise`** — `domain/rules/WeightCorrectionRule.kt` (nuevo), `domain/rules/ExternalLoadRule.kt` (Hallazgos 2, 6)
- [x] **T4: `HypertrophyRangeRule`: `readSession(…, weightLowered)`, `sessionSignal`/`carriedSignal` con indicación pendiente y `canEarnRaise`, `setNotice` (M1 solo en la serie 1, `RaiseDue` al completar la cuarta consolidación); se retiran `RangeReading`, `readBelow`, `Decrease`, `IncreaseDue`, `AddWeightDue`** — `domain/rules/HypertrophyRangeRule.kt` (Hallazgos 3, 4, 5)
- [x] **T5: Sin incrementos: borrar `LoadIncrementResolver`; `ActionSignal.IncreaseLoad(streak)` sin `DecreaseLoad`; `ActionSignalRule` sin carga prescrita** — `domain/rules/LoadIncrementResolver.kt`, `domain/model/ActionSignal.kt`, `domain/rules/ActionSignalRule.kt`
- [x] **T6: `PrefilledLoadRule` solo con la memoria del par; `SessionExerciseDetail`/`SessionPreviewExercise` con `lastWeightKg` y `rangeSignal` del par preseleccionado** — `domain/rules/PrefilledLoadRule.kt`, `domain/model/SessionExerciseDetail.kt`, `SessionPreviewExercise.kt`

#### Fase 3 — Repositorio y casos de uso
- [x] **T7: `SetSaveResult`; `registerSet` evalúa `WeightCorrectionRule` en la transacción antes de insertar y devuelve `Saved(notice)`/`Rejected(violation)`; aviso con la serie 1 y las series del par en la sesión; `RegisterSetUseCase`** — `domain/model/SetSaveResult.kt` (nuevo), `domain/repository/SessionRepository.kt`, `data/repository/SessionRepositoryImpl.kt`, `domain/usecase/session/RegisterSetUseCase.kt` (Hallazgos 2, 3)
- [x] **T8: `correctSet` con la misma regla dentro de su transacción (primera del par con subida pendiente; segunda del par tras una serie 1 bajo 8) y `CorrectSetUseCase` devuelve `SetSaveResult`** — `SessionRepositoryImpl.kt`, `CorrectSetUseCase.kt` (CA-54.11)
- [x] **T9: Cierre: `weightLowered` → Peso ajustado; `raise_pending`/`mastered_weight_kg` al llegar a 4 de 4 si `canEarnRaise`; cumplimiento (par con carga entrenado; lastre > 0 → pares sin carga con racha a 0); sin `prescribeLoad`; lista y preview con el par preseleccionado, su último peso y su indicación** — `SessionRepositoryImpl.kt` (`evaluateProgression`, `getSessionExercises`, `getSessionPreviewExercises`, `getRegisterSetInfo`) (Hallazgos 1, 4, 5)
- [x] **T10: `RegisterSetViewModel`: `Rejected` → mensaje M2/M3/M4 en el campo de peso con el peso en la unidad de captura activa (`WeightConverter.formatForDisplay`), sin navegar, conservando lo tecleado** — `ui/session/RegisterSetViewModel.kt`, `domain/util/WeightConverter.kt`
- [x] **T11: Resumen sin número y sin «Bajar peso»: señal desde la racha persistida del par y `canEarnRaise`** — `domain/usecase/session/GetSessionSummaryUseCase.kt`
- [x] **T12: Alerta de progresión lenta con las acciones de estancamiento; `AlertNarrativeRule.suggestedActionText` sin `incrementKg`; `SuggestedActionKind` sin `INCREASE_LOAD_SLIGHTLY`/`SWITCH_TO_SLOT_ALTERNATIVE`** — `domain/rules/SuggestedActionRule.kt`, `AlertNarrativeRule.kt`, `domain/model/SuggestedActionKind.kt`, `data/repository/AlertRepositoryImpl.kt` (CA-54.02)

#### Fase 4 — UI y textos (CA-54.01, CA-54.04, CA-54.09)
- [x] **T13: Pista compartida `RangeSignalHint` (indicación M5/M6 y «consolidando n de 4») en la lista de la sesión y en el preview; `LoadDisplayMapper` con el último peso; resumen con M5/M6 sin número; formulario con M1 y `RaiseDue`; strings nuevos (M1–M6) y retiro de «Ya toca…», «▼ Bajar peso», «Subir carga → X kg», «▲ subida», «▼ bajar peso»** — `ui/components/RangeSignalHint.kt` (nuevo), `ui/session/ActiveSessionScreen.kt`, `ActiveSessionViewModel.kt`, `ActiveSessionUiState.kt`, `ui/preview/SessionPreviewViewModel.kt`, `SessionPreviewUiState.kt`, `SessionPreviewScreen.kt`, `ui/session/SessionSummaryScreen.kt`, `RegisterSetScreen.kt`, `domain/util/LoadDisplayMapper.kt`, `res/values/strings.xml`

#### Fase 5 — Tests (CA-54.17)
- [x] **T14: `WeightCorrectionRuleTest` (nuevo): subida igual/menor/mayor en kg y lb, lastre, otro implemento, solo la primera del par; bajada igual/mayor/menor, segunda de otro implemento, tercera libre, sin carga externa, lastre; isométricos fuera. `ExternalLoadRuleTest`: `canEarnRaise`. Borrar `LoadIncrementResolverTest`** — `test/.../domain/rules/` (cubre: `QA-05`, `QA-06`, `QA-08`, `QA-09`, `QA-11`, `QA-16`, `QA-17`, `QA-20`, `QA-22`, `QA-23`, `QA-24`, `QA-25`, `QA-27`)
- [x] **T15: `HypertrophyRangeRuleTest`: Peso ajustado por bajada con precedencia y racha 0, primera sesión antes; M1 solo en la serie 1 (también sin carga), nada en las series 2-3; `RaiseDue` al completar la cuarta (3 y 2 series) y no si la última no llega a 12; señales sin `Decrease` y con indicación pendiente** — (cubre: `QA-07`, `QA-10`, `QA-11`, `QA-12`, `QA-13`, `QA-15`, `QA-21`, `QA-26`)
- [x] **T16: `ActionSignalRuleTest`, `GetSessionSummaryUseCaseTest`: subida/lastre sin número, sin «Bajar peso», asistida sin indicación** — (cubre: `QA-01`, `QA-03`, `QA-10`, `QA-22`)
- [x] **T17: `SuggestedActionRuleTest`, `AlertNarrativeRuleTest`: progresión lenta con acciones 1-2-3 según carga y alternativa, sin número** — (cubre: `QA-04`)
- [x] **T18: `PrefilledLoadRuleTest` (memoria del par), `LoadDisplayMapperTest`, `RegisterSetUseCaseTest`, `CorrectSetUseCase` (si tiene test), `RegisterSetViewModelTest` (rechazo → mensaje en kg y lb, sin navegar), `ActiveSessionViewModelTest`, `GetSessionExercisesUseCaseTest`, `GetSessionPreviewUseCaseTest`** — (cubre: `QA-05`, `QA-14`, `QA-16`)
- [x] **T19: Instrumentados adaptados a la retirada de la carga propuesta y de «Bajar peso»: `ProgresarSumandoRepeticionesTest`, `ProgresionPorRangoYCategoriaTest`, `ProgresionPorEquipamientoTest`** — `androidTest/...`
- [x] **T20: Instrumentado nuevo `CorregirPesoEnMomentoTest` sobre base real: indicación pendiente tras 4 de 4 y persistente, subida rechazada/aceptada, cumplimiento al cierre, bajada rechazada/aceptada y Peso ajustado, tercera libre, corrección con las mismas reglas, lastre en Dominadas (cumple y racha a 0), asistida sin indicación, otro implemento libre, precarga y lista con el último peso** — `androidTest/.../CorregirPesoEnMomentoTest.kt` (Base: `ProgresarSumandoRepeticionesTest`; cubre: `QA-01`, `QA-02`, `QA-05`–`QA-10`, `QA-12`, `QA-14`, `QA-17`–`QA-19`, `QA-21`, `QA-24`, `QA-26`). Se compila con `assembleDebugAndroidTest`; ejecutarlo requiere un dispositivo
- [x] `QA-28` (documentación) se verifica por revisión y con una búsqueda de «2.5», «Subir carga», «Bajar peso», «Ya toca» y `LoadIncrementResolver` en `app/src/main` y `docs/`

#### Fase 6 — Documentación (CA-54.17)
- [x] **T21: `domain_and_state_model.md`** — esquema 30; `raise_pending`/`mastered_weight_kg`; columnas retiradas; Peso ajustado por bajada; enums sin `RangeReading`; las dos restricciones al guardar o corregir
- [x] **T22: `interfaces_contract.md`** (E1, E2-T1, E2-T2, E4-T1, E5-T1, H2-T1: indicación sin número, restricciones con M2/M3/M4, aviso M1 solo en la serie 1, precarga del último peso, acciones de progresión lenta) y **`requirements_specification.md`**
- [x] **T23: `system_definition_document.md`** (Restricción 2 reescrita) y **`architecture_blueprint.md`** (sin `LoadIncrementResolver` ni D-07 con incremento; nota HU-54); **`coding-standards.md` §2.5** cambia el ejemplo `LOAD_INCREMENT_UPPER = 2.5`
