## Refinamiento Técnico (Developer)
**Autor**: esteban.colorado | **Fecha**: 2026-12-17

---

### Contexto

**Arquitectura:** MVVM con capa de dominio explícita (ADR-05): UI → ViewModel → Use Case → Repository → DAO/Room. Las reglas son Kotlin puro en `domain/rules` (ADR-06). Durante la beta el esquema cambia sin migración (ADR-019, RN-7: instalación fresca).

**Feature análoga: `HU-48`, perfil sin nivel de experiencia (agregada el 2026-10-23, `680ce51`).** Es la historia de **retiro** más reciente. Su recorrido es el mismo que el de HU-51, pero a mayor escala:

- se borra el modelo de dominio;
- se borran la columna o tabla Room;
- se sube `@Database(version)` sin migración y `LAST_MIGRATED_VERSION` sigue en 19;
- se deja constancia en el KDoc de `Migrations`;
- el formato de respaldo **no** sube, porque la importación descarta claves que ya no son columnas;
- se retiran strings y UI;
- se ajustan los tests y la documentación.

Candidatas descartadas:

- **No son retiros:** `HU-49` (2026-10-30, agrega la carga real) y `HU-50` (2026-11-03, delta de datos del seed). Son posteriores, pero no retiran nada.
- **Por más antigua:** `HU-34`, que retiró `original_exercise_id` en la v16.

#### Hallazgos que deciden el diseño

**1. El esquema 27 → 28 se hace sin migración (ADR-019, RN-7).** Se borran:

- las entidades `DeloadEntity` y `DeloadFrozenVersionEntity` (tablas `deload` y `deload_frozen_version`);
- sus DAOs;
- la columna `session.deload_id` con su índice.

`LAST_MIGRATED_VERSION` sigue en 19. **Las migraciones históricas ≤ 19 de `Migrations.kt` no se tocan**: crean o alteran `deload` porque el esquema 19 la tenía, y las ejecuta `MigrationV16ToV19Test`. El KDoc de `Migrations` deja constancia de la subida. El `schemas/28.json` lo genera el build.

**2. El formato de respaldo NO sube (sigue en 19), igual que en HU-48.** Pasa lo siguiente:

- `deload` y `deload_frozen_version` salen de `TABLE_ORDER_INSERT` y del orden de borrado;
- el volcado por cursor pierde `session.deload_id` por sí solo;
- un archivo 19 anterior trae claves `deload*`: la importación ignora las tablas que no están en el orden y descarta `deload_id` como columna inexistente.

Restaurar respaldos anteriores queda fuera de alcance (RN-7). Solo se actualiza el comentario del mecanismo.

**3. La rotación siempre avanza (CA-51.07).** `closeSession` deja de tener tres ramas de descarga:

- el `routineCount` de las versiones congeladas;
- el contador de microciclos que no subía;
- el cierre de la descarga con el reinicio al 90%.

La rotación usa siempre el número de rutinas del plan y avanza la versión de cada rutina al completar el microciclo. Las demás lecturas dejan de consultar la descarga activa:

- `getCurrentRoutine` (preview y sesión del día) lee siempre `routine_current_version`;
- `startSession` ya no valida la versión congelada.

**4. Ningún peso es un porcentaje (CA-51.04).** Se retiran:

- la rama de `prefillLoad` que aplicaba `DeloadLoadRule.calculateDeloadLoad`, de modo que la precarga queda en `PrefilledLoadRule.resolve`, con la memoria HU-31 como única fuente;
- la rama de `LoadDisplayMapper` con «🔄 X kg»;
- el reinicio al 90% del cierre.

`DeloadLoadRule` se borra. El resto del motor nunca baja `prescribed_load_kg`, porque `prescribeLoad` devuelve la referencia o la referencia + incremento. Así, con el retiro, ningún cierre deja un peso inferior al último peso de trabajo. RN-6: no se recalibra nada más.

**5. Los filtros `deload_id IS NULL` desaparecen de las consultas** (la memoria del último peso, `previousTotalReps`, métricas, tendencias por grupo, sesiones por rutina y `SessionExerciseProgressionDao`). Las exclusiones en Kotlin (`filter { it.deloadId == null }` en métricas, 1RM y alertas) desaparecen con la columna. Con un historial sin descarga, los valores no cambian (CA-51.09).

**6. Lo que se retira del motor de alertas y señales (CA-51.02, CA-51.03):**

- **`DeloadNeedRule`, `countAffectedSlotsForDeload` y la evaluación al cierre:** no se emite ni se resuelve `ROUTINE_REQUIRES_DELOAD`.
- **`SuggestedActionKind.START_DELOAD` y `SuggestedActionTarget.DeloadManagement`:** se eliminan, junto con su rama en `SuggestedActionRule`.
- **Las funciones de descarga de `AlertNarrativeRule`:** se eliminan `deloadHeadline`, `deloadExplanation`, la acción y el texto de contexto en la caída de volumen.
- **El parámetro `isDeloadSession` de `AlertThresholdRule.tonnageLevel` y `isDeloadContextualized` del disparador de tonelaje:** se quitan.
- **`ActionSignal.ConsiderDeload` y `ActionSignal.DeloadSession`:** se eliminan, junto con los parámetros `routineRequiresDeload` e `isDeload` de `ActionSignalRule`.

Las demás alertas y señales no cambian (RN-6).

**7. Estado de progresión sin `IN_DELOAD` (CA-51.08).** Se retiran:

- `transitionToDeload` y `getAllInDeload`;
- el corto circuito de `ProgressionClassificationRule`;
- la rama de cierre que congelaba los pares;
- la etiqueta del historial.

**8. Los 9 bloqueos del plan y de los días se retiran (CA-51.05, CA-51.06).** Los casos de uso afectados son:

- `Create/Delete/ReorderRoutines`;
- `Create/DeleteRoutineVersion`;
- `Assign/UnassignExercise`;
- `AddAlternativeToSlot`;
- `UpdateRoutineWeekDays`.

Si `SessionRepository` solo se inyectaba para el guard, se quita la dependencia. `SessionRepository` pierde `activateDeload`, `getDeloadState`, `getDeloadIdBySessionId` y `hasActiveDeload`.

**9. UI (CA-51.01).** Se borran el paquete `ui/deload` (pantalla, ViewModel y UiState), la ruta `deload` y los dos accesos (Inicio y acción de alerta). También se retiran:

- la tarjeta de Inicio;
- el banner del preview;
- la insignia de sesión activa y la carga «🔄»;
- el chip «Descarga» del resumen, el historial y el detalle de sesión;
- la etiqueta «En Descarga»;
- el disparador `DeloadTrigger` del detalle de alerta;
- el color semántico `deloadActive`;
- los ~40 strings de descarga.

`BackupFileManager` y sus tests mencionan «Descargas», pero es la **carpeta de Descargas del sistema**, no la descarga del entrenamiento: no se toca.

**10. La fatiga acumulada se retira con la descarga (hallado al implementar).** `RoutineFatigueRule` (RF-30) tenía un solo consumidor: el parámetro `fatigueDetected` de `DeloadNeedRule`. No emitía ninguna alerta ni señal propia. Al retirar la evaluación de necesidad de descarga, la regla queda sin efecto observable. Por eso se retiran también:

- la regla y su test;
- `countDistinctSlots` y los contadores `regressionCount`/`exercisesWithRecords` del cierre;
- los cuatro métodos de DAO que solo usaba la descarga: `getExerciseIdsBySessionId`, `getAllWithPrescribedLoad`, `existsActiveByRoutine` y `getActiveAlertsByType`.

La documentación marca RF-30 como retirado por HU-51 y quita la «fatiga acumulada» de RNF-30, del SDD y del blueprint. ⚠️ **Decisión para validar con el PO:** RF-30 no figura en CA-51.11, pero sin descarga ya no tenía ningún efecto.

**11. ⚠️ Discrepancia en `qa.md` (QA-06, fila 2): se sigue la regla vigente de HU-31.** CA-51.04 y RN-3 piden que la precarga respete el peso digitado «según la memoria del último peso vigente (HU-31)», y RN-6 deja el resto del motor sin cambios. Pero HU-31 (`PrefilledLoadRule`) mantiene una prescripción *activa* mientras supere el último peso manejado.

En la fila 2, El Ejecutante baja por decisión propia a 110 kg con 120 kg prescritos (la referencia de la sesión anterior). La serie 2 precarga entonces **120 kg**, no 110 kg. Nunca precarga 66 kg ni 99 kg: ningún porcentaje llega al campo.

El cambio a «el último peso registrado manda» es exactamente CA-54.07 de la HU-54, que depende de esta historia. Por eso no se adelanta aquí. Las filas 1 (125 kg) y 3 (120 kg) se cumplen y las cubre `EntrenarSinDescargasTest`.

---

### Reutilización

| Componente | Decisión | Motivo |
|------------|----------|--------|
| `domain/rules/PrefilledLoadRule` (memoria HU-31) | Se reutiliza | T7: queda como única fuente de la precarga (RN-3) |
| `SessionRepositoryImpl.prescribeLoad` / `HypertrophyRangeRule` | Se reutiliza sin cambios | T7: ya nunca proponen menos que la referencia (Hallazgo 4) |
| Rotación existente (`RotationState`, `routine_current_version`) | Se reutiliza | T6: es la rama "no descarga" que ya existía; solo se borran las otras |
| Mecanismo de importación `columnsOf(db, table)` (HU-48) | Se reutiliza | T3: descarta `session.deload_id` de un archivo anterior sin subir el formato |
| `BackupRepositoryImplTest` (HU-48) | Se extiende | T19: verifica que el orden de respaldo ya no nombra tablas de descarga |
| Tests existentes de reglas, casos de uso y ViewModels | Se ajustan | T15–T21: se quitan los casos de descarga; los demás siguen igual (RN-6) |
| — | No se crea ningún componente de producción nuevo | Es una historia de retiro |

### Estándares aplicables

| Regla | Sección del estándar | Aplica a |
|-------|----------------------|----------|
| Código, KDoc y comentarios en inglés; strings de UI en español en `res/values/strings.xml` (los KDoc existentes en español se editan respetando el estilo del archivo) | §2.1, §3.6 | Todas |
| Domain sin `android.*` / `androidx.*`; reglas puras en `domain/rules` testeables con JUnit 4 | §3.2, §4.1, §4.5 | T8–T10 |
| ViewModel → Use Case → Repository; el ViewModel no accede a DAOs. Al retirar `GetDeloadStateUseCase`, los ViewModels no lo sustituyen por accesos directos | §4.1, §3.5 | T12, T13 |
| Screen: lambdas de navegación como parámetro; al retirar `onNavigateToDeloadManagement` se elimina de la firma y del NavHost | §3.4 | T13 |
| Repository interface en Domain e impl en Data: `SessionRepository` y su impl pierden los mismos 4 métodos | §4.1 | T5 |
| `!!` solo en tests (se elimina el `uiState.deloadState!!` de `HomeScreen`); sin wildcards; trailing commas; ≤ 120 columnas | §3.1–§3.3 | Todas |
| Tests `given …, when …, then …` con Given/When/Then; reglas sin mocks; use cases con repositorios mockeados (mockk) | §5.2–§5.4 | T15–T21 |
| Cada regla con su archivo de tests: al borrar `DeloadLoadRule` y `DeloadNeedRule` se borran sus tests | §5.5 | T15 |
| Colores semánticos como extensión del tema: se retira `deloadActive` (y su fila en §6.1 del estándar, CA-51.11) | §6.1 | T14, T25 |
| Instrumentados: nombres en `snake_case`, como en `CorrectLastSetTest` | §5.3 (convención del proyecto) | T22 |

### Tareas de Implementación

#### Fase 1 — Datos (CA-51.10, CA-51.07)
- [x] **T1: Borrar las entidades y los DAOs de descarga y quitar `session.deload_id` con su índice; esquema 27 → 28 sin migración** — `data/local/entity/DeloadEntity.kt`, `DeloadFrozenVersionEntity.kt`, `data/local/dao/DeloadDao.kt`, `DeloadFrozenVersionDao.kt` (borrados), `data/local/entity/SessionEntity.kt`, `data/local/database/TensionDatabase.kt`, `di/DatabaseModule.kt`, KDoc de `data/local/database/Migrations.kt` (Base: subida de HU-48)
- [x] **T2: Consultas sin descarga** — se quitan los filtros `deload_id IS NULL`, `deloadId`/`isDeload` de los DTO, `transitionToDeload`, `getAllInDeload`, `getPreDeloadAvgWeightForPair`, `getDeloadIdBySessionId`, `countDeloadSessions`, `getSessionIdsByDeloadId`, `hasSessionAfterDeload`, `countAffectedSlotsForDeload` y los KDoc que las nombran — `data/local/dao/ExerciseSetDao.kt`, `SessionDao.kt`, `SessionExerciseDao.kt`, `SessionExerciseProgressionDao.kt`, `ExerciseProgressionDao.kt`, `PlanAssignmentDao.kt`, `RoutineVersionDao.kt`, `entity/ExerciseProgressionEntity.kt`, `entity/SessionExerciseProgressionEntity.kt`
- [x] **T3: Respaldo sin tablas de descarga; formato 19 sin cambios** — `data/repository/BackupRepositoryImpl.kt` (Hallazgo 2)

#### Fase 2 — Repositorios y dominio (CA-51.02 – CA-51.09)
- [x] **T4: Modelos de dominio** — borrar `Deload.kt`, `DeloadState.kt` (con `ExerciseResetLoad`) y `DeloadHomeState.kt`; quitar `isDeload` de `ExerciseHistoryEntry`, `ExerciseSummaryItem` y `SessionDetailExercise`; quitar `ConsiderDeload`/`DeloadSession` de `ActionSignal`, `DeloadTrigger`/`isDeloadContextualized` de `AlertTriggerData`, `START_DELOAD` y `DeloadManagement`; quitar `routineRequiresDeload` de `SessionSummaryData`
- [x] **T5: `SessionRepository` sin descarga** — se quitan `activateDeload`, `getDeloadState`, `getDeloadIdBySessionId`, `hasActiveDeload` y `getResetLoadsForCompletedDeload`; `getCurrentRoutine` y `startSession` sin versión congelada — `domain/repository/SessionRepository.kt`, `data/repository/SessionRepositoryImpl.kt`
- [x] **T6: Cierre de sesión: rotación y microciclos siempre normales; clasificación y progresión sin rama de descarga; sin evaluación `ROUTINE_REQUIRES_DELOAD`** — `data/repository/SessionRepositoryImpl.kt` (Hallazgos 3, 6, 7)
- [x] **T7: Precarga y peso mostrado sin porcentajes** — `prefillLoad` en `SessionRepositoryImpl.kt`, aviso en directo sin la guarda `deloadId`, `domain/util/LoadDisplayMapper.kt` sin `isDeload`; borrar `domain/rules/DeloadLoadRule.kt` (Hallazgo 4)
- [x] **T8: Reglas** — borrar `DeloadNeedRule.kt` y `RoutineFatigueRule.kt` (Hallazgo 10); `ActionSignalRule`, `SuggestedActionRule`, `AlertNarrativeRule`, `AlertThresholdRule.tonnageLevel` y `ProgressionClassificationRule` sin descarga; KDoc sin la descarga en `HypertrophyRangeRule`, `OneRmRule`, `BodyWeightRule`, `RealLoadRule`, `OneRmRepository` y `TreeRepository` — `domain/rules/*`, `domain/repository/*`
- [x] **T9: Alertas y métricas** — `AlertRepositoryImpl` sin `buildDeloadTrigger`/`buildDeloadCausalAnalysis`, sin contexto de descarga en el tonelaje y sin filtros `isDeload`; `MetricsRepositoryImpl` sin filtro `deloadId` — `data/repository/AlertRepositoryImpl.kt`, `MetricsRepositoryImpl.kt`
- [x] **T10: Casos de uso** — borrar `domain/usecase/deload/` (`ActivateDeloadUseCase`, `GetDeloadStateUseCase`); quitar el guard `hasActiveDeload` de los 9 casos de uso del plan y de los días (y la dependencia `SessionRepository` donde solo servía al guard); `GetSessionSummaryUseCase` sin `isDeload`/`routineRequiresDeload` — `domain/usecase/plan/*`, `domain/usecase/routine/*`, `domain/usecase/session/GetSessionSummaryUseCase.kt`

#### Fase 3 — UI (CA-51.01, CA-51.03, CA-51.08)
- [x] **T11: Borrar la pantalla de gestión de descarga y su ruta** — `ui/deload/*` (borrado), `ui/navigation/NavigationRoutes.kt`, `ui/navigation/TensionNavHost.kt`
- [x] **T12: Inicio, preview y sesión activa** — tarjeta `DeloadStatusCard`, `deloadState`, `loadDeloadState`/`refreshDeloadState`; banner `DeloadBanner`, `isDeloadActive`/`deloadSessionsRemaining`; insignia, `isDeloadSession`/`deloadProgress` y `LoadText` sin descarga — `ui/home/*`, `ui/preview/*`, `ui/session/ActiveSession*.kt`
- [x] **T13: Resumen, alertas e historial** — chip y señales de `SessionSummaryScreen`; `SuggestedActionCard`, `AlertDetailScreen` y `AlertTypeLabel` sin acceso ni texto de descarga; `ExerciseHistoryScreen` y `SessionDetailScreen` sin «En Descarga»/«Descarga» — `ui/session/SessionSummaryScreen.kt`, `ui/alerts/*`, `ui/history/*`
- [x] **T14: Tema y strings** — `deloadActive` fuera de `Theme.kt`/`Color.kt`; strings `deload_*`, `home_deload_*`, `session_deload_badge`, `preview_deload_banner`, `alert_action_manage_deload`, `alert_type_routine_requires_deload` y `exercise_history_status_in_deload` fuera de `res/values/strings.xml`

#### Fase 4 — Tests (CA-51.11)
- [x] **T15: Borrar `DeloadLoadRuleTest`, `DeloadNeedRuleTest` y `RoutineFatigueRuleTest`**
- [x] **T16: `ActionSignalRuleTest`: sin `ConsiderDeload`/`DeloadSession`; una regresión con la rutina estancada da la señal vigente de regresión** — (cubre: `QA-05`)
- [x] **T17: `AlertNarrativeRuleTest`, `AlertThresholdRuleTest`, `SuggestedActionRuleTest`: sin textos ni acción de descarga; la caída de volumen conserva su explicación y ya no tiene contexto; el resto de los tipos mantiene su acción** — (cubre: `QA-03`, `QA-04`)
- [x] **T18: `ProgressionClassificationRuleTest`: sin `IN_DELOAD`; un par estancado queda en meseta** — (cubre: `QA-11`)
- [x] **T19: `LoadDisplayMapperTest`: nunca «🔄» ni 60%; se muestra la carga prescrita / último peso. `BackupRepositoryImplTest`: el orden de inserción y de borrado no contiene `deload`/`deload_frozen_version`** — (cubre: `QA-07`, `QA-13`)
- [x] **T20: Casos de uso del plan y de los días (`AddAlternativeToSlot`, `AssignExercise`, `UpdateRoutineWeekDays`, `CreateRoutine`): sin el caso de rechazo por descarga, con un caso que confirma que la operación se completa sin consultar la descarga** — (cubre: `QA-08`, `QA-09`)
- [x] **T21: `GetSessionSummaryUseCaseTest`, `HomeViewModelTest`, `ActiveSessionViewModelTest`: ajuste de firmas, sin estado de descarga** — (cubre: `QA-01`, `QA-05`, `QA-06`)
- [x] **T22: Instrumentados: `SessionRepositoryImpl` sin DAOs de descarga en los 6 tests que lo construyen; `TreeScenarioSeeder` y `CatalogoSembradoTest` sin tablas de descarga ni `deload_id`; en `ProgresionPorRangoYCategoriaTest` se retira `la_descarga_congela_el_conteo` (CA-46.18 deja de existir); nuevo instrumentado `EntrenarSinDescargasTest` (base real: la rotación avanza y el contador sube al completar un microciclo con la rutina estancada, la precarga de la serie 2 es el peso digitado y no existen las tablas `deload*` ni la columna `session.deload_id`)** — `androidTest/...` (Base: `CorrectLastSetTest`; cubre: `QA-06`, `QA-10`, `QA-13`). Se compila con `assembleDebugAndroidTest`; ejecutarlo requiere un dispositivo
- [x] `QA-01`, `QA-02` y `QA-12` no tienen un test propio. `QA-01` y `QA-02` (ausencia visual y de navegación) se verifican así: no queda ninguna referencia a `deload`/«descarga» del entrenamiento en `app/src/main` (salvo `BackupFileManager`, que es la carpeta del sistema), y la ruta y el paquete `ui/deload` no existen. `QA-12` se cumple por construcción: con un historial sin descarga, quitar un filtro que nunca excluía nada no cambia ningún valor (Hallazgo 5)

#### Fase 5 — Documentación (CA-51.11)
- [x] **T23: `domain_and_state_model.md`** — sin `deload`, `deload_frozen_version`, `session.deload_id`, `IN_DELOAD`, `DeloadStatus`, `ROUTINE_REQUIRES_DELOAD` ni la máquina de estados de la descarga
- [x] **T24: `architecture_blueprint.md`** — sin D-08 ni menciones a la descarga. **`interfaces_contract.md`** — sin flujo I, `ERR_WEEK_DAYS_DELOAD_ACTIVE`, la regla de una sola descarga activa, la versión congelada de B1 ni `DELOAD_RECOMMENDED` de E5
- [x] **T25: `requirements_specification.md`** (RF-30 y RF-37 a RF-40 marcados como retirados; RF-43, RF-54, RF-57, RNF-30 y el glosario sin descarga), **`system_definition_document.md`** (sin la Restricción 4 ni menciones) y **`coding-standards.md`** (sin el color de descarga)
