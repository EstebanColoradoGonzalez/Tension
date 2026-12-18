## Dev Agent Record — Dev-Rápido

### Debug Log

| # | Tipo | Descripción | Resolución |
|---|------|-------------|------------|
| 1 | Tests instrumentados | Con la subida obligatoria, `ProgresionPorRangoYCategoriaTest` encadenaba sesiones al mismo peso tras 4 de 4 y una sesión 6-7-9 con el mismo peso: el registro ahora se rechaza y el cierre fallaría sin series | Se reescribieron como pruebas de HU-54: subida rechazada con el peso dominado y bajada obligatoria con «Peso ajustado» |
| 2 | Tests instrumentados | Las consultas SQL de `ProgresarSumandoRepeticionesTest` y `ProgresionPorEquipamientoTest` leían `prescribed_load_kg`, retirada del esquema | Se sustituyeron por la precarga del último peso y por la racha del par |
| 3 | Entorno | No hay dispositivo Android conectado | Instrumentados compilados con `assembleDebugAndroidTest`, sin ejecutar |

### Completion Notes

- ⚡ Dev-Rápido: HU-54 «Corregir el peso en el momento». La indicación de subir pasa a ser un estado persistido del par (`exercise_progression.raise_pending` y `mastered_weight_kg`, esquema 30 sin migración): se fija al llegar a 4 de 4 y solo se retira al cumplirse. Se muestra **sin número** («Es momento de subir el peso — tú eliges cuánto» o «…agregar lastre…») en el resumen, la lista de la sesión, el preview y el aviso de la última serie que completa la cuarta consolidación. Nueva regla pura `WeightCorrectionRule` con los dos primeros bloqueos por progresión, evaluados dentro de la transacción de `registerSet` y de `correctSet`:
  - **Subida obligatoria:** la primera serie del par debe superar el peso dominado. En peso corporal hace falta lastre con «Peso Añadido» antes.
  - **Bajada obligatoria:** si la serie 1 queda por debajo de 8 con carga externa, la segunda serie del mismo par debe bajar el peso.

  Ambos comparan en kg canónicos y el mensaje sale en la unidad de captura. El repositorio devuelve `SetSaveResult.Rejected` y el formulario muestra el mensaje junto al peso. El aviso de peso excesivo solo sale tras la serie 1. Una sesión en la que se aplicó la bajada es «Peso ajustado». Se retiraron `LoadIncrementResolver` (2.5 / 5 kg), la carga propuesta, «Bajar peso», «Ya toca subir el peso» y «Prueba subir 2.5 kg»: la progresión lenta propone las tres acciones de la alerta de estancamiento. La precarga, la lista y el preview muestran el último peso del par que preselecciona el formulario. La Máquina de Dominadas Asistidas y el peso corporal sin «Peso Añadido» no ganan indicación. Documentación actualizada en los seis documentos de CA-54.17.
- 🧪 Cobertura QA: 27/28; pendientes: "QA-28 (Baja): documentación, verificada por revisión y búsqueda de «2.5», «Subir carga», «Bajar peso», «Ya toca» y `LoadIncrementResolver`; sin test automatizable". Lo que cubren solo los instrumentados (lista y preview con el par preseleccionado en QA-01/QA-14, persistencia de la corrección en QA-17/QA-18/QA-19, racha a 0 tras el lastre en QA-21) quedó compilado y sin ejecutar por falta de dispositivo.

### File List

| Acción | Archivo | Descripción |
|--------|---------|-------------|
| Creado | `Tension/app/src/main/java/.../domain/rules/WeightCorrectionRule.kt` | Subida y bajada obligatorias, `appliedLowering`, `isRaiseStillPending`, `SetLoadViolation`, `SessionSet` |
| Creado | `Tension/app/src/main/java/.../domain/model/SetSaveResult.kt` | Resultado de guardar/corregir una serie: `Saved(notice)` / `Rejected(violation)` |
| Creado | `Tension/app/src/main/java/.../ui/components/RangeSignalHint.kt` | Texto único de la indicación para la lista de la sesión y el preview |
| Creado | `Tension/app/schemas/.../30.json` | Esquema 30 exportado por Room |
| Eliminado | `Tension/app/src/main/java/.../domain/rules/LoadIncrementResolver.kt` | Incremento 2.5 / 5 kg retirado |
| Modificado | `.../data/local/entity/ExerciseProgressionEntity.kt` | `raise_pending`, `mastered_weight_kg`; sin `prescribed_load_kg` ni `last_range_reading` |
| Modificado | `.../data/local/entity/SessionExerciseProgressionEntity.kt` | Sin `prescribed_load_kg` ni `range_reading` |
| Modificado | `.../data/local/dao/ExerciseSetDao.kt` | La ventana de corrección trae `is_to_technical_failure` |
| Modificado | `.../data/local/database/TensionDatabase.kt`, `Migrations.kt` | Esquema 30 sin migración (ADR-019) |
| Modificado | `.../data/local/dao/SessionExerciseDao.kt`, `PlanAssignmentDao.kt`, `SessionExerciseProgressionDao.kt` | Sin carga propuesta ni lectura de rango; preview invalidado por `exercise_progression`; sin columnas ni consultas que solo servían al incremento |
| Modificado | `.../data/repository/SessionRepositoryImpl.kt` | Restricciones en `registerSet`/`correctSet`, aviso con la serie 1, cierre con Peso ajustado e indicación pendiente/cumplida, lista y preview con el par preseleccionado |
| Modificado | `.../data/repository/AlertRepositoryImpl.kt` | Acciones sin incremento |
| Modificado | `.../data/repository/BackupRepositoryImpl.kt` | Comentario de claves retiradas (formato 19 sin cambio) |
| Modificado | `.../domain/rules/HypertrophyRangeRule.kt` | `readSession(weightLowered)`, señales sin «Bajar peso», `carriedSignal` con indicación pendiente, `setNotice` con M1 solo en la serie 1 y `RaiseDue` |
| Modificado | `.../domain/rules/ExternalLoadRule.kt` | `canEarnRaise` y constante de la Máquina de Dominadas Asistidas |
| Modificado | `.../domain/rules/ActionSignalRule.kt`, `PrefilledLoadRule.kt`, `SuggestedActionRule.kt`, `AlertNarrativeRule.kt` | Sin número, precarga = último peso, progresión lenta con las acciones de estancamiento |
| Modificado | `.../domain/model/ActionSignal.kt`, `SessionExerciseDetail.kt`, `SessionPreviewExercise.kt`, `SuggestedActionKind.kt` | Modelos sin carga propuesta |
| Modificado | `.../domain/repository/SessionRepository.kt`, `usecase/session/RegisterSetUseCase.kt`, `CorrectSetUseCase.kt`, `GetSessionSummaryUseCase.kt` | `SetSaveResult`; resumen sin número |
| Modificado | `.../domain/util/LoadDisplayMapper.kt`, `WeightConverter.kt` | Último peso; `formatForDisplay` («20 kg», «44.1 lb») |
| Modificado | `.../ui/session/RegisterSetViewModel.kt`, `RegisterSetUiState.kt`, `RegisterSetScreen.kt` | Rechazo → `weightViolation` en el estado; la pantalla escribe M2/M3/M4 junto al peso; textos M1 y `RaiseDue` |
| Modificado | `.../ui/session/ActiveSessionScreen.kt`, `ActiveSessionUiState.kt`, `ActiveSessionViewModel.kt`, `SessionSummaryScreen.kt` | Indicación sin número en su línea; resumen sin «Bajar peso» |
| Modificado | `.../ui/preview/SessionPreviewScreen.kt`, `SessionPreviewUiState.kt`, `SessionPreviewViewModel.kt` | El preview muestra la indicación del par |
| Modificado | `Tension/app/src/main/res/values/strings.xml` | M1–M6; retiro de «Ya toca…», «▼ Bajar peso», «Subir carga → X kg», «▲ subida» |
| Creado | `Tension/app/src/test/java/.../domain/rules/WeightCorrectionRuleTest.kt` | Restricciones con los datos de QA |
| Eliminado | `Tension/app/src/test/java/.../domain/rules/LoadIncrementResolverTest.kt` | Regla retirada |
| Modificado | `test/.../HypertrophyRangeRuleTest.kt`, `ExternalLoadRuleTest.kt`, `ActionSignalRuleTest.kt`, `AlertNarrativeRuleTest.kt`, `SuggestedActionRuleTest.kt`, `PrefilledLoadRuleTest.kt`, `LoadDisplayMapperTest.kt`, `WeightConverterTest.kt` | Reglas de HU-54 y formato del peso de los mensajes |
| Modificado | `test/.../RegisterSetUseCaseTest.kt`, `CorrectSetUseCaseTest.kt`, `GetSessionSummaryUseCaseTest.kt`, `GetSessionExercisesUseCaseTest.kt`, `GetSessionPreviewUseCaseTest.kt`, `ActiveSessionViewModelTest.kt`, `RegisterSetViewModelTest.kt` | Firmas y casos de rechazo |
| Creado | `Tension/app/src/androidTest/java/.../CorrectWeightInTheMomentTest.kt` | Instrumentado sobre base real |
| Modificado | `androidTest/.../ProgresarSumandoRepeticionesTest.kt`, `ProgresionPorRangoYCategoriaTest.kt`, `ProgresionPorEquipamientoTest.kt` | Adaptados a HU-54 |
| Modificado | `docs/architecture/domain_and_state_model.md`, `interfaces_contract.md`, `architecture_blueprint.md`, `coding-standards.md` | Esquema 30, restricciones, indicación sin número, D-07 retirada |
| Modificado | `docs/domain/definition/requirements_specification.md`, `system_definition_document.md` | RF-26/26a/26b/26c, RF-27; Restricción 2 reescrita |
| Creado | `docs/domain/stories/HU-54-corregir-peso-en-momento/refinamiento.md`, `dev-record.md` | Plan y registro |

### Revisión del diff

Herramienta: propia + revisor de estándares independiente — los 17 hallazgos que quedaron sin aplicar se aplicaron después, a pedido de la persona (2026-12-18)

| # | Categoría | Hallazgo | Archivo | Resultado |
|---|-----------|----------|---------|-----------|
| 1 | limpieza | `SessionExerciseForProgression.muscleGroup` y su subconsulta quedaron sin uso al retirar el incremento | `data/local/dao/SessionExerciseDao.kt` | ✅ Aplicado |
| 2 | limpieza | `getPrimaryMuscleGroupByExercise` quedó sin uso al retirar el incremento | `data/local/dao/SessionExerciseDao.kt` | ✅ Aplicado |
| 3 | duplicacion | `displayedPair` repite parte de `resolvePrefilledLoad` (carga externa y `PrefilledLoadRule`) | `data/repository/SessionRepositoryImpl.kt` | ✅ Aplicado (ajuste posterior): `lastWeightOfPair` es la única lectura del último peso del par para el formulario, la lista y el preview |
| 4 | estandares | Orden de imports (`ExerciseSetData`) | `data/repository/SessionRepositoryImpl.kt` | ✅ Aplicado |
| 5 | estandares | KDoc en español en `previousSetNotice` | `data/repository/SessionRepositoryImpl.kt` | ✅ Aplicado (ajuste posterior): KDoc traducido al inglés |
| 6 | estandares | `correctSet` lanza `IllegalStateException` si no hay ejercicio-en-sesión | `data/repository/SessionRepositoryImpl.kt` | ✅ Aplicado (ajuste posterior): la ventana de corrección trae `is_to_technical_failure` y `correctSet` ya no hace una segunda lectura ni lanza |
| 7 | estandares | KDoc en español en `registerSet` | `domain/repository/SessionRepository.kt` | ✅ Aplicado (ajuste posterior): KDoc traducido al inglés |
| 8 | estandares | KDoc en español de `rangeSignal` | `domain/model/SessionExerciseDetail.kt` | ✅ Aplicado (ajuste posterior): KDoc traducido al inglés |
| 9 | estandares | KDoc en español de `rangeSignal` | `ui/session/ActiveSessionUiState.kt` | ✅ Aplicado (ajuste posterior): KDoc traducido al inglés |
| 10 | estandares | Comentario en español | `domain/usecase/session/GetSessionSummaryUseCase.kt` | ✅ Aplicado (ajuste posterior): comentario traducido al inglés |
| 11 | estandares | KDoc en español | `domain/rules/ExternalLoadRule.kt` | ✅ Aplicado (ajuste posterior): líneas nuevas del KDoc traducidas al inglés |
| 12 | estandares | Constante `MAQUINA_DOMINADAS_ASISTIDAS` en español | `domain/rules/ExternalLoadRule.kt` | ✅ Aplicado (ajuste posterior): constante renombrada a `ASSISTED_PULL_UP_MACHINE` |
| 13 | estandares | El ViewModel usa `Context` para los mensajes | `ui/session/RegisterSetViewModel.kt` | ✅ Aplicado (ajuste posterior): el ViewModel expone `weightViolation` en el estado y `RegisterSetScreen` redacta el mensaje con `stringResource` |
| 14 | estandares | Nombres de test «resolve — … → …» | `test/.../ActionSignalRuleTest.kt` | ✅ Aplicado (given/when/then en los tres tocados) |
| 15 | estandares | Comentarios de escenario en español | `test/.../ActionSignalRuleTest.kt` | ✅ Aplicado (ajuste posterior): comentarios de los escenarios tocados traducidos al inglés |
| 16 | estandares | Trailing commas en helpers de 3 parámetros | `test/.../HypertrophyRangeRuleTest.kt` | ✅ Aplicado |
| 17 | estandares | Trailing commas en helper de 3 parámetros | `test/.../WeightCorrectionRuleTest.kt` | ✅ Aplicado |
| 18 | estandares | Orden de imports | `test/.../CorrectSetUseCaseTest.kt` | ✅ Aplicado |
| 19 | estandares | Comentarios en español | `test/.../GetSessionSummaryUseCaseTest.kt` | ✅ Aplicado (ajuste posterior): comentarios traducidos al inglés |
| 20 | estandares | Comentario en español | `test/.../ActiveSessionViewModelTest.kt` | ✅ Aplicado (ajuste posterior): comentario traducido al inglés |
| 21 | estandares | Identificador `rachaMancuernaAntes` en español | `androidTest/.../ProgresionPorEquipamientoTest.kt` | ✅ Aplicado (ajuste posterior): renombrada a `dumbbellStreakBefore` |
| 22 | estandares | Comentario en español | `androidTest/.../ProgresionPorEquipamientoTest.kt` | ✅ Aplicado (ajuste posterior): comentario traducido al inglés |
| 23 | estandares | Test nuevo sin given_/when_/then_ | `androidTest/.../ProgresionPorRangoYCategoriaTest.kt` | ✅ Aplicado |
| 24 | estandares | Nombre del test y variable `rechazada` en español | `androidTest/.../ProgresionPorRangoYCategoriaTest.kt` | ✅ Aplicado |
| 25 | estandares | KDoc de la clase y comentario nuevo en español | `androidTest/.../ProgresionPorRangoYCategoriaTest.kt` | ✅ Aplicado (ajuste posterior): la viñeta modificada del KDoc está en inglés |
| 26 | estandares | Clase `CorregirPesoEnMomentoTest` con nombre en español | `androidTest/.../CorregirPesoEnMomentoTest.kt` | ✅ Aplicado (ajuste posterior): clase renombrada a `CorrectWeightInTheMomentTest` |
| 27 | estandares | KDoc en español y trailing commas en los helpers | `androidTest/.../CorregirPesoEnMomentoTest.kt` | ✅ Aplicado |

### Verificación

`./gradlew :app:assembleDebug :app:lintDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest` → BUILD SUCCESSFUL. Tests unitarios: 1150/1150, 0 fallos. Tras aplicar los 17 hallazgos pendientes: el mismo comando en verde y 1151/1151 (nuevo caso de `WeightConverter.formatForDisplay`). Instrumentados compilados, sin ejecutar porque requieren dispositivo.

### Métricas Dev-Rápido

- Tiempo sesión IA: 38 min
- Tareas manuales DoD: 0 min
- Tiempo total: 38 min
