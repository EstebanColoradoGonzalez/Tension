## Dev Agent Record — Dev-Rápido

### Debug Log

| # | Tipo | Descripción | Resolución |
|---|------|-------------|------------|
| 1 | Entorno | `gradlew` arrancaba con `JAVA_HOME` en JDK 1.7: "Gradle 8.11.1 requires Java 1.8 or later". | Las corridas usaron `JAVA_HOME` = `C:\Program Files\Eclipse Adoptium\jdk-17.0.20.101-hotspot`, igual que en HU-48 a HU-50. No se cambió la configuración del equipo. |
| 2 | Test | `AlertNarrativeRuleTest` (*names the element it is about*) seguía comprobando `headlines[7]`, que era el titular de descarga retirado. | Se quitó esa aserción y el test quedó en verde. |
| 3 | Alcance | `RoutineFatigueRule` (RF-30) solo alimentaba `DeloadNeedRule`. | Se retiró con la descarga y RF-30 quedó marcado como retirado (Hallazgo 10). ⚠️ Lo debe validar el PO. |
| 4 | Discrepancia | En `qa.md`, QA-06 fila 2 (bajar a 110 kg con 120 kg prescritos) espera que se precargue 110 kg. La regla vigente de HU-31, que CA-51.04 y RN-6 mantienen, precarga 120 kg. | Se siguió HU-31. El cambio a "último peso registrado" es CA-54.07 de la HU-54 (Hallazgo 11). Nunca se precarga un porcentaje. |
| 5 | Entorno | No hay dispositivo ni emulador conectado (`adb devices` vacío). | Los instrumentados (`EntrenarSinDescargasTest` y los 7 ajustados) se compilan con `assembleDebugAndroidTest` pero no se ejecutaron. |
| 6 | Proceso | El revisor de estándares se cortó a mitad por el límite de uso de la cuenta. | Se retomó tras el reinicio del límite y entregó su resultado antes del build final. |

### Completion Notes

- ⚡ Dev-Rápido: se retiró por completo la gestión de descarga (HU-51). Esto incluye:
  - la detección "Toca bajar el ritmo" (`ROUTINE_REQUIRES_DELOAD`) y la acción "Activa la descarga";
  - la pantalla de gestión de descarga y su ruta;
  - la activación, las versiones congeladas y el estado `IN_DELOAD`;
  - los cálculos del 60% y del 90%;
  - la tarjeta de Inicio, el banner del preview, la insignia de la sesión activa, la carga "🔄", los chips y las señales del resumen;
  - los 9 bloqueos del plan y de los días de la semana;
  - las exclusiones por descarga en métricas, 1RM y alertas;
  - las tablas `deload`/`deload_frozen_version` y la columna `session.deload_id` (esquema 27 → 28 sin migración, ADR-019);
  - los datos del respaldo (el formato se queda en 19).
- La rotación y el contador de microciclos avanzan siempre, y la sesión del día usa siempre la versión vigente. La precarga solo aplica la memoria del último peso (HU-31). Ningún flujo calcula un peso como porcentaje de otro.
- La fatiga acumulada (RF-30), que solo alimentaba la recomendación de descarga, se retiró con ella. Queda pendiente de validación del PO.
- Documentación actualizada: `domain_and_state_model.md`, `architecture_blueprint.md`, `interfaces_contract.md`, `requirements_specification.md`, `system_definition_document.md` y `coding-standards.md`.
- 🔧 Verificación: `./gradlew assembleDebug lintDebug testDebugUnitTest assembleDebugAndroidTest` → BUILD SUCCESSFUL. 136 suites, 1105 tests, 0 fallos, 0 errores, 0 omitidos. Los tests instrumentados no se ejecutaron por falta de dispositivo.
- 🧪 Cobertura QA: 8/14. Pendientes:
  - **QA-01 (Alta):** ausencia visual, verificada por búsqueda. No queda ninguna referencia a la descarga de entrenamiento en `app/src/main` (solo la carpeta "Descargas" de `BackupFileManager`). El proyecto no automatiza el recorrido de pantallas.
  - **QA-02 (Alta):** sin pantalla ni ruta, verificado porque no existen `ui/deload` ni `DELOAD_MANAGEMENT`, ni sus accesos.
  - **QA-06 (Alta):** `EntrenarSinDescargasTest` cubre las filas 1 y 3, pero no se ejecutó por falta de dispositivo. La fila 2 sigue HU-31 (Debug Log #4).
  - **QA-10 (Alta):** `EntrenarSinDescargasTest` (rotación y contador) no se ejecutó por falta de dispositivo.
  - **QA-12 (Media):** se cumple por construcción. Quitar un filtro que nunca excluía nada no cambia ningún valor.
  - **QA-14 (Baja):** verificación documental de los 6 documentos más la suite en verde.

  Notas de cobertura:
  - QA-03: se prueba sobre los textos y la regla de acción, sin reproducir las variantes A/B/C de cierres.
  - QA-04: se prueba la caída de volumen; las demás familias siguen cubiertas por sus tests sin cambios.
  - QA-08: se prueban asignar y agregar una alternativa; las otras 6 operaciones perdieron la misma guarda.

### File List

| Acción | Archivo | Descripción |
|--------|---------|-------------|
| Modificado | `Tension/app/src/androidTest/java/com/estebancoloradogonzalez/tension/AjustarSesionDelDiaTest.kt` | Repositorio sin DAOs de descarga |
| Modificado | `Tension/app/src/androidTest/java/com/estebancoloradogonzalez/tension/CargaRealPesoCorporalTest.kt` | Repositorio sin DAOs de descarga |
| Modificado | `Tension/app/src/androidTest/java/com/estebancoloradogonzalez/tension/CatalogoSembradoTest.kt` | Sin tabla `deload` |
| Modificado | `Tension/app/src/androidTest/java/com/estebancoloradogonzalez/tension/CorrectLastSetTest.kt` | Repositorio sin DAOs de descarga |
| Modificado | `Tension/app/src/androidTest/java/com/estebancoloradogonzalez/tension/MiUnRmEstimadoTest.kt` | Repositorio sin DAOs de descarga |
| Modificado | `Tension/app/src/androidTest/java/com/estebancoloradogonzalez/tension/ProgresionPorEquipamientoTest.kt` | Repositorio sin DAOs de descarga |
| Modificado | `Tension/app/src/androidTest/java/com/estebancoloradogonzalez/tension/ProgresionPorRangoYCategoriaTest.kt` | Sin `la_descarga_congela_el_conteo`; versión vigente en lugar de la congelada |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/dao/AlertDao.kt` | Sin consultas que solo usaba la descarga |
| Eliminado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/dao/DeloadDao.kt` | DAO de descarga retirado |
| Eliminado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/dao/DeloadFrozenVersionDao.kt` | DAO de versiones congeladas retirado |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/dao/ExerciseProgressionDao.kt` | Sin `IN_DELOAD` ni lecturas masivas de la descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/dao/ExerciseSetDao.kt` | Memoria del último peso sin exclusión de descarga; sin promedio pre-descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/dao/PlanAssignmentDao.kt` | Sin conteo de slots afectados ni `countDistinctSlots` |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/dao/RoutineVersionDao.kt` | KDoc sin la descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/dao/SessionDao.kt` | Sin `deload_id` ni consultas de descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/dao/SessionExerciseDao.kt` | DTO y consultas sin `isDeload`/`deloadId` |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/dao/SessionExerciseProgressionDao.kt` | `previousTotalReps` sin exclusión de descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/database/Migrations.kt` | KDoc: esquema 28 sin migración (HU-51) |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/database/TensionDatabase.kt` | Esquema 27 → 28; sin entidades ni DAOs de descarga |
| Eliminado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/entity/DeloadEntity.kt` | Tabla `deload` retirada |
| Eliminado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/entity/DeloadFrozenVersionEntity.kt` | Tabla `deload_frozen_version` retirada |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/entity/ExerciseProgressionEntity.kt` | KDoc sin la descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/entity/SessionEntity.kt` | Sin `deload_id` ni su índice |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/entity/SessionExerciseProgressionEntity.kt` | KDoc sin la descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/repository/AlertRepositoryImpl.kt` | Sin disparador ni análisis de descarga; tonelaje sin contexto de descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/repository/BackupRepositoryImpl.kt` | Respaldo sin tablas de descarga; formato 19 sin cambios |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/repository/MetricsRepositoryImpl.kt` | Microciclos sin exclusión de descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/repository/SessionRepositoryImpl.kt` | Rotación y microciclos siempre normales; precarga solo HU-31; sin activación, estado ni evaluación de descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/repository/model/SessionSummaryData.kt` | Sin `routineRequiresDeload` |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/di/DatabaseModule.kt` | Sin providers de descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/model/ActionSignal.kt` | Sin `ConsiderDeload`/`DeloadSession` |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/model/AlertTriggerData.kt` | Sin `DeloadTrigger` ni `isDeloadContextualized` |
| Eliminado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/model/Deload.kt` | Modelo de descarga retirado |
| Eliminado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/model/DeloadHomeState.kt` | Estado de la tarjeta de Inicio retirado |
| Eliminado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/model/DeloadState.kt` | Estado de descarga y cargas de reinicio retirados |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/model/ExerciseHistoryEntry.kt` | Sin `isDeload` |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/model/ExerciseSummaryItem.kt` | Sin `isDeload` |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/model/SessionDetailExercise.kt` | Sin `isDeload` |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/model/SuggestedAction.kt` | Sin destino `DeloadManagement` |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/model/SuggestedActionKind.kt` | Sin `START_DELOAD` |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/repository/OneRmRepository.kt` | KDoc sin la descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/repository/SessionRepository.kt` | Sin los 4 métodos de descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/repository/TreeRepository.kt` | KDoc sin la descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/rules/ActionSignalRule.kt` | Sin señales de descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/rules/AlertNarrativeRule.kt` | Sin titular, explicación, acción ni contexto de descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/rules/AlertThresholdRule.kt` | `tonnageLevel` sin excepción de descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/rules/BodyWeightRule.kt` | KDoc sin la descarga |
| Eliminado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/rules/DeloadLoadRule.kt` | Cálculos del 60% y del 90% retirados |
| Eliminado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/rules/DeloadNeedRule.kt` | Detección «Toca bajar el ritmo» retirada |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/rules/HypertrophyRangeRule.kt` | KDoc sin la descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/rules/OneRmRule.kt` | KDoc sin la descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/rules/ProgressionClassificationRule.kt` | Sin corto circuito `IN_DELOAD` |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/rules/RealLoadRule.kt` | KDoc sin la descarga |
| Eliminado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/rules/RoutineFatigueRule.kt` | Fatiga acumulada retirada (solo alimentaba la descarga, Hallazgo 10) |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/rules/SuggestedActionRule.kt` | Sin rama `ROUTINE_REQUIRES_DELOAD` |
| Eliminado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/deload/ActivateDeloadUseCase.kt` | Caso de uso retirado |
| Eliminado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/deload/GetDeloadStateUseCase.kt` | Caso de uso retirado |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/plan/AddAlternativeToSlotUseCase.kt` | Sin bloqueo por descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/plan/AssignExerciseToVersionUseCase.kt` | Sin bloqueo por descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/plan/UnassignExerciseFromVersionUseCase.kt` | Sin bloqueo por descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/plan/UpdateRoutineWeekDaysUseCase.kt` | Sin bloqueo por descarga ni dependencia de `SessionRepository` |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/routine/CreateRoutineUseCase.kt` | Sin bloqueo por descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/routine/CreateRoutineVersionUseCase.kt` | Sin bloqueo por descarga ni dependencia de `SessionRepository` |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/routine/DeleteRoutineUseCase.kt` | Sin bloqueo por descarga ni dependencia de `SessionRepository` |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/routine/DeleteRoutineVersionUseCase.kt` | Sin bloqueo por descarga ni dependencia de `SessionRepository` |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/routine/ReorderRoutinesUseCase.kt` | Sin bloqueo por descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/session/GetSessionSummaryUseCase.kt` | Resumen sin señales de descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/util/LoadDisplayMapper.kt` | Carga mostrada sin «🔄» ni 60% |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/alerts/AlertDetailScreen.kt` | Sin acceso ni textos de descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/alerts/AlertTypeLabel.kt` | Sin «Toca bajar el ritmo» |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/alerts/SuggestedActionCard.kt` | Sin acceso directo a la descarga |
| Eliminado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/deload/DeloadManagementScreen.kt` | Pantalla de gestión de descarga retirada |
| Eliminado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/deload/DeloadManagementUiState.kt` | UiState retirado |
| Eliminado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/deload/DeloadManagementViewModel.kt` | ViewModel retirado |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/history/ExerciseHistoryScreen.kt` | Sin «En Descarga» ni chip «Descarga» |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/history/SessionDetailScreen.kt` | Sin etiqueta «Descarga» |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/home/HomeScreen.kt` | Sin tarjeta de descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/home/HomeUiState.kt` | Sin `deloadState` |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/home/HomeViewModel.kt` | Sin carga del estado de descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/navigation/NavigationRoutes.kt` | Sin ruta `deload` |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/navigation/TensionNavHost.kt` | Sin destino ni accesos a la descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/preview/SessionPreviewScreen.kt` | Sin banner «Modo Descarga» |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/preview/SessionPreviewUiState.kt` | Sin estado de descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/preview/SessionPreviewViewModel.kt` | Sin estado de descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/session/ActiveSessionScreen.kt` | Sin insignia ni color de descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/session/ActiveSessionUiState.kt` | Sin estado de descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/session/ActiveSessionViewModel.kt` | Sin estado de descarga; indicación de rango siempre visible |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/session/SessionSummaryScreen.kt` | Sin chip ni señales de descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/theme/Color.kt` | Sin color de descarga |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/theme/Theme.kt` | Sin `deloadActive` |
| Modificado | `Tension/app/src/main/res/values/strings.xml` | 38 strings de descarga retirados |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/data/repository/BackupRepositoryImplTest.kt` | Respaldo sin tablas de descarga y con todo lo demás (QA-13) |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/rules/ActionSignalRuleTest.kt` | Sin señales de descarga; regresión con la señal vigente (QA-05) |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/rules/AlertNarrativeRuleTest.kt` | Ningún texto propone descarga; caída de volumen sin contexto (QA-03, QA-04) |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/rules/AlertThresholdRuleTest.kt` | Tonelaje sin excepción de descarga (QA-04) |
| Eliminado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/rules/DeloadLoadRuleTest.kt` | Test de regla retirada |
| Eliminado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/rules/DeloadNeedRuleTest.kt` | Test de regla retirada |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/rules/ProgressionClassificationRuleTest.kt` | Sin `IN_DELOAD`; par estancado en meseta (QA-11) |
| Eliminado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/rules/RoutineFatigueRuleTest.kt` | Test de regla retirada |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/rules/SuggestedActionRuleTest.kt` | Seis familias; tipo retirado sin acción de descarga (QA-03) |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/usecase/plan/AddAlternativeToSlotUseCaseTest.kt` | Sin caso de bloqueo por descarga (QA-08) |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/usecase/plan/AssignExerciseToVersionUseCaseTest.kt` | Asignar nunca se rechaza por descarga (QA-08) |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/usecase/plan/UpdateRoutineWeekDaysUseCaseTest.kt` | Reasignación de días sin bloqueo (QA-09) |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/usecase/routine/CreateRoutineUseCaseTest.kt` | Ajuste de firma |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/usecase/session/GetSessionSummaryUseCaseTest.kt` | Regresión con la señal vigente (QA-05) |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/util/LoadDisplayMapperTest.kt` | Peso nunca como porcentaje (QA-07) |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/ui/home/HomeViewModelTest.kt` | Ajuste de firma |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/ui/session/ActiveSessionViewModelTest.kt` | Carga = último peso; rango siempre visible (QA-07) |
| Modificado | `docs/architecture/architecture_blueprint.md` | Sin D-08 ni descarga; RF-30 sin componente; v28 en ADR-019 |
| Modificado | `docs/architecture/coding-standards.md` | Sin color de descarga |
| Modificado | `docs/architecture/domain_and_state_model.md` | Sin entidades, estados ni máquina de la descarga; v28 |
| Modificado | `docs/architecture/interfaces_contract.md` | Sin flujo I, error de días, descarga única, versión congelada ni `DELOAD_RECOMMENDED` |
| Modificado | `docs/domain/definition/requirements_specification.md` | RF-30 y RF-37 a RF-40 retirados; RF-43/54/57, RNF-30 y glosario sin descarga |
| Modificado | `docs/domain/definition/system_definition_document.md` | Restricción 4 retirada; sin bucle de descarga ni fatiga acumulada |
| Creado | `Tension/app/schemas/com.estebancoloradogonzalez.tension.data.local.database.TensionDatabase/28.json` | Esquema 28 generado por el build |
| Creado | `Tension/app/src/androidTest/java/com/estebancoloradogonzalez/tension/EntrenarSinDescargasTest.kt` | Instrumentado nuevo: rotación, precarga y esquema sin descarga (QA-06, QA-10, QA-13) |
| Creado | `docs/domain/stories/HU-51-entrenar-sin-descargas/refinamiento.md` | Plan técnico |
| Modificado | `docs/domain/stories/HU-51-entrenar-sin-descargas/index.md` | Fases y métricas de tiempo |

### Revisión del diff

Herramienta: propia + revisor de estándares independiente (el revisor se retomó después de cortarse por el límite de uso de la cuenta; entregó antes del build final)

| # | Categoría | Hallazgo | Archivo | Resultado |
|---|-----------|----------|---------|-----------|
| 1 | limpieza | El KDoc de `rangeNotice` quedó partido a media frase después de quitar la descarga | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/repository/SessionRepositoryImpl.kt` | ✅ Aplicado |
| 2 | estandares | §2.1: KDoc editado en español | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/dao/ExerciseSetDao.kt` | — No aplicado: edita un KDoc/comentario existente escrito en español; se respeta el idioma del archivo («Estándares aplicables» de refinamiento.md, §2.1) |
| 3 | estandares | §2.1: KDoc editado en español | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/dao/RoutineVersionDao.kt` | — No aplicado: edita un KDoc/comentario existente escrito en español; se respeta el idioma del archivo («Estándares aplicables» de refinamiento.md, §2.1) |
| 4 | estandares | §2.1: KDoc editado en español | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/entity/ExerciseProgressionEntity.kt` | — No aplicado: edita un KDoc/comentario existente escrito en español; se respeta el idioma del archivo («Estándares aplicables» de refinamiento.md, §2.1) |
| 5 | estandares | §2.1: KDoc y comentarios editados en español | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/repository/SessionRepositoryImpl.kt` | — No aplicado: edita un KDoc/comentario existente escrito en español; se respeta el idioma del archivo («Estándares aplicables» de refinamiento.md, §2.1) |
| 6 | estandares | §2.1: KDoc editado en español | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/repository/TreeRepository.kt` | — No aplicado: edita un KDoc/comentario existente escrito en español; se respeta el idioma del archivo («Estándares aplicables» de refinamiento.md, §2.1) |
| 7 | estandares | §2.1: KDoc editado en español | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/session/GetSessionSummaryUseCase.kt` | — No aplicado: edita un KDoc/comentario existente escrito en español; se respeta el idioma del archivo («Estándares aplicables» de refinamiento.md, §2.1) |
| 8 | estandares | §2.1: comentario editado en español | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/home/HomeViewModel.kt` | — No aplicado: edita un KDoc/comentario existente escrito en español; se respeta el idioma del archivo («Estándares aplicables» de refinamiento.md, §2.1) |
| 9 | estandares | §2.1: KDoc editado en español | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/session/ActiveSessionUiState.kt` | — No aplicado: edita un KDoc/comentario existente escrito en español; se respeta el idioma del archivo («Estándares aplicables» de refinamiento.md, §2.1) |
| 10 | estandares | §3.1: `SessionSummaryData(...)` lleva 3 argumentos en una sola línea | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/repository/SessionRepositoryImpl.kt` | ✅ Aplicado |
| 11 | estandares | §3.1: `TonnageDropTrigger(...)` lleva 4 argumentos en una línea, dos veces | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/repository/AlertRepositoryImpl.kt` | ✅ Aplicado (se unificó en `emptyTonnageDropTrigger`) |
| 12 | estandares | §2.1: comentario nuevo en español | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/data/repository/BackupRepositoryImplTest.kt` | ✅ Aplicado |
| 13 | estandares | §2.1: comentarios nuevos en español | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/rules/ActionSignalRuleTest.kt` | ✅ Aplicado |
| 14 | estandares | §5.3: nombres de test renombrados que no siguen given/when/then | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/rules/ActionSignalRuleTest.kt` | ✅ Aplicado |
| 15 | estandares | §3.1: nombre de test de más de 120 columnas | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/rules/ActionSignalRuleTest.kt` | ✅ Aplicado |
| 16 | estandares | §3.1: nombre de test de más de 120 columnas | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/rules/ProgressionClassificationRuleTest.kt` | ✅ Aplicado |
| 17 | estandares | §5.2: test nuevo sin secciones Given/When/Then | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/rules/AlertNarrativeRuleTest.kt` | ✅ Aplicado |
| 18 | estandares | §3.1: llamadas con 5 argumentos en una línea | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/usecase/plan/AssignExerciseToVersionUseCaseTest.kt` | ✅ Aplicado |
| 19 | estandares | §2.1: comentarios nuevos o reescritos en español | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/usecase/session/GetSessionSummaryUseCaseTest.kt` | ✅ Aplicado |
| 20 | estandares | §2.1: comentario nuevo en español | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/util/LoadDisplayMapperTest.kt` | ✅ Aplicado |
| 21 | estandares | §5.3: nombres de test renombrados que no siguen given/when/then | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/util/LoadDisplayMapperTest.kt` | ✅ Aplicado |
| 22 | estandares | §3.1: nombre de test de más de 120 columnas | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/util/LoadDisplayMapperTest.kt` | ✅ Aplicado |
| 23 | estandares | §2.1: comentario nuevo en español | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/ui/session/ActiveSessionViewModelTest.kt` | ✅ Aplicado |
| 24 | estandares | §3.1: nombre de test de más de 120 columnas | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/ui/session/ActiveSessionViewModelTest.kt` | ✅ Aplicado |
| 25 | estandares | §5.2: test reescrito sin secciones Given/When/Then | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/ui/session/ActiveSessionViewModelTest.kt` | ✅ Aplicado |
| 26 | estandares | §3.1: llamadas con 3 y 6 argumentos en una línea | `Tension/app/src/androidTest/java/com/estebancoloradogonzalez/tension/EntrenarSinDescargasTest.kt` | ✅ Aplicado |

Revisar primero:
- `SessionRepositoryImpl.kt`: hallazgo #5 sin aplicar; además, el cierre de sesión y la rotación cambian.
- `TensionDatabase.kt`: migración de esquema 27 → 28 sin migración.
- `SessionEntity.kt`: esquema, se elimina la columna `deload_id`.
- `BackupRepositoryImpl.kt`: cambia el formato exportado del respaldo, que ya no lleva tablas de descarga.
- `ExerciseSetDao.kt`: hallazgo #2 sin aplicar.
- `RoutineVersionDao.kt`: hallazgo #3 sin aplicar.
- `ExerciseProgressionEntity.kt`: hallazgo #4 sin aplicar.
- `TreeRepository.kt`: hallazgo #6 sin aplicar.
- `GetSessionSummaryUseCase.kt`: hallazgo #7 sin aplicar.
- `HomeViewModel.kt`: hallazgo #8 sin aplicar.
- `ActiveSessionUiState.kt`: hallazgo #9 sin aplicar.

### Métricas Dev-Rápido

- Tiempo sesión IA: 35 min (129 min de reloj; se descuentan ~94 min de pausa por el límite de uso, a pedido del desarrollador)
- Tareas manuales DoD: 0 min
- Tiempo total: 35 min
