## Dev Agent Record — Dev-Rápido

### Debug Log

| # | Tipo | Descripción | Resolución |
|---|------|-------------|------------|
| 1 | Entorno | `./gradlew` falla con el `JAVA_HOME` del equipo (JDK 1.7): «Gradle 8.11.1 requires Java 1.8 or later». | Se exporta `JAVA_HOME` al JDK 17 de Eclipse Adoptium antes de cada comando de Gradle. Sin cambios en el proyecto. |
| 2 | Entorno | No hay dispositivo ni emulador (`adb` no disponible). | Los tests instrumentados (`androidTest`) se actualizaron y compilan (`compileDebugAndroidTestKotlin`), pero no se ejecutaron. |

### Completion Notes

- ⚡ Dev-Rápido: el implemento genérico «Máquina» se reemplaza por 19 máquinas específicas (ids 1–19, antes de Máquina Smith). Los 14 restantes se renumeran a 20–33, para 33 implementos sembrados. En los 21 ejercicios que admitían «Máquina», cada uno pasa a su máquina específica, una a una y en la misma posición, y se mantienen las 101 relaciones. *Remo Unilateral Polea Baja* pasa a llamarse **Remo Gironda Unilateral** y conserva su identidad. El plan por defecto toma los sugeridos de CA-52.04: Contractor, V-Squat, Barra en Hip Thrust y la máquina específica en cada puesto que sugería «Máquina». Se añade la acción «+ Nuevo implemento» en el formulario de creación de ejercicio: el diálogo «Nuevo implemento» valida en el dominio (`EquipmentNameValidator`) que el nombre sea obligatorio, tenga hasta 50 caracteres contados sobre el nombre normalizado y sea único sin distinguir mayúsculas, tildes ni espacios. El caso de uso `CreateEquipmentTypeUseCase` guarda el nombre normalizado, y el implemento nuevo queda al final de la lista y marcado. Los nombres de implemento se muestran con la regla de 2 líneas de HU-28 en el formulario, la ficha, el selector de la serie y el historial. No hay cambios de esquema (la base sigue en la versión 28) ni de formato de respaldo. La regla de carga (`ExternalLoadRule`) no cambia de lógica. Se actualizaron `domain_and_state_model.md`, `architecture_blueprint.md`, `interfaces_contract.md` y `requirements_specification.md`.
- 🧪 Cobertura QA: 18 de 26. Pendientes:
  - QA-05 (Alta): la preselección del sugerido usa el mecanismo de HU-41, que no cambia; el dato lo cubre `DefaultPlanTest`. Verificación manual.
  - QA-09 (Media): que la acción no aparezca fuera del formulario. El parámetro `onCreateNew` es opcional y solo lo pasa `CreateExerciseScreen`. Verificación manual.
  - QA-17 (Media): el render en 2 líneas lo resuelve `EntityNameText` (HU-28). Verificación visual.
  - QA-20 (Alta): cancelar el formulario conserva el implemento, porque ya está guardado al cerrar el diálogo. Sin test de UI instrumentado.
  - QA-23 (Alta): la progresión por par ejercicio–implemento es de HU-40 y no cambia de código. Verificación manual.
  - QA-24 (Alta): el historial, las métricas y el 1RM por par son de HU-40 y HU-42 y no cambian de código. Verificación manual.
  - QA-25 (Alta): el respaldo vuelca `equipment_type` completa sin cambios de código; `BackupRepositoryImplTest` sigue en verde. Verificación manual en el dispositivo.
  - QA-26 (Baja): la documentación se revisó a mano; la suite completa termina en verde.

### File List

| Acción | Archivo | Descripción |
|--------|---------|-------------|
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/seed/EquipmentCatalog.kt` | 33 implementos sin «Máquina»: 19 máquinas específicas (ids 1–19) y los otros 14 renumerados a 20–33. |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/seed/ExerciseCatalog.kt` | Reemplazo uno a uno en 21 ejercicios; ejercicio 36 renombrado a Remo Gironda Unilateral. |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/seed/DefaultPlan.kt` | Sugeridos de CA-52.04. |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/dao/EquipmentTypeDao.kt` | `insert(entity): Long` sin `REPLACE`; KDoc del orden con implementos creados. |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/repository/ExerciseRepository.kt` | `createEquipmentType(name): Result<Long>`. |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/repository/ExerciseRepositoryImpl.kt` | Implementación de `createEquipmentType`. |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/util/EquipmentNameValidator.kt` | Normalización, clave de comparación y validación del nombre (`EquipmentNameError`). |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/catalog/CreateEquipmentTypeUseCase.kt` | Crea el implemento con el nombre normalizado; `InvalidEquipmentNameException`. |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/catalog/CreateExerciseUiState.kt` | `NewEquipmentDialogState` y campo `newEquipmentDialog`. |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/catalog/CreateExerciseViewModel.kt` | Abrir, editar, crear (protegido contra doble toque) y cancelar el diálogo. |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/catalog/CreateExerciseScreen.kt` | `NewEquipmentDialog` y acción «+ Nuevo implemento». |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/catalog/components/EquipmentMultiSelector.kt` | Parámetro opcional `onCreateNew`; nombres con `EntityNameText`. |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/session/components/SetEquipmentSelector.kt` | Nombres de implemento en 2 líneas como máximo (HU-28). |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/history/ExerciseHistoryScreen.kt` | Nombres de implemento con `EntityNameText`. |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/rules/ExternalLoadRule.kt` | KDoc: Máquina de Dominadas Asistidas e implementos creados (sin cambio de lógica). |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/rules/RealLoadRule.kt` | KDoc sin la «Máquina» genérica (sin cambio de lógica). |
| Modificado | `Tension/app/src/main/res/values/strings.xml` | Textos del diálogo y de los mensajes de validación. |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/data/local/seed/ExerciseCatalogTest.kt` | Catálogo de 33 implementos, reemplazos, máquinas compartidas, Contractor, renombrado del 36. |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/data/local/seed/DefaultPlanTest.kt` | Sugeridos de CA-52.04 y ningún sugerido «Máquina». |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/rules/ExternalLoadRuleTest.kt` | Implementos creados y máquina de dominadas asistidas. |
| Creado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/util/EquipmentNameValidatorTest.kt` | Vacío, límites 49/50/51, normalización y duplicados. |
| Creado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/usecase/catalog/CreateEquipmentTypeUseCaseTest.kt` | Creación, rechazo sin escritura y fallo de almacenamiento. |
| Creado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/ui/catalog/CreateExerciseViewModelTest.kt` | Flujo del diálogo, doble toque, errores, edición y cancelación. |
| Modificado | `Tension/app/src/androidTest/java/com/estebancoloradogonzalez/tension/CatalogoSembradoTest.kt` | 33 implementos; sin «Máquina»; 19 máquinas antes de la Smith. |
| Modificado | `Tension/app/src/androidTest/java/com/estebancoloradogonzalez/tension/CargaRealPesoCorporalTest.kt` | Máquina de Dominadas Asistidas en lugar de «Máquina». |
| Modificado | `Tension/app/src/androidTest/java/com/estebancoloradogonzalez/tension/MiUnRmEstimadoTest.kt` | Máquina de Dominadas Asistidas en lugar de «Máquina». |
| Modificado | `Tension/app/src/androidTest/java/com/estebancoloradogonzalez/tension/EntrenarSinDescargasTest.kt` | Máquina Hack Squat y Máquina Contractor en lugar de «Máquina». |
| Modificado | `Tension/app/src/androidTest/java/com/estebancoloradogonzalez/tension/ProgresionPorEquipamientoTest.kt` | Máquina de Elevaciones Laterales en lugar de «Máquina». |
| Modificado | `docs/architecture/domain_and_state_model.md` | 33 implementos, relaciones por ejercicio, Remo Gironda Unilateral, sugeridos y creación de implementos. |
| Modificado | `docs/architecture/architecture_blueprint.md` | `equipment_type` con 33 filas y creación de implementos. |
| Modificado | `docs/architecture/interfaces_contract.md` | Nuevo `D5-T2` «Crear Implemento desde el Formulario de Ejercicio» y errores asociados. |
| Modificado | `docs/domain/definition/requirements_specification.md` | Implemento de cada ejercicio sin «Máquina»; nota de HU-52 y RF-62. |

### Revisión del diff

Herramienta: propia + revisor de estándares independiente

| # | Categoría | Hallazgo | Archivo | Resultado |
|---|-----------|----------|---------|-----------|
| 1 | estandares | KDoc agregado en español (§2.1 pide inglés) | `.../data/local/dao/EquipmentTypeDao.kt` | ✅ Aplicado |
| 2 | estandares | KDoc agregado en español (§2.1) | `.../data/local/seed/EquipmentCatalog.kt` | ✅ Aplicado |
| 3 | estandares | KDoc y comentario de Dominadas en español (§2.1) | `.../data/local/seed/ExerciseCatalog.kt` | ✅ Aplicado |
| 4 | estandares | KDoc de `isCaptureEnabled` en español (§2.1) | `.../domain/rules/ExternalLoadRule.kt` | ✅ Aplicado |
| 5 | estandares | KDoc agregado en español (§2.1) | `.../ui/catalog/components/EquipmentMultiSelector.kt` | ✅ Aplicado |
| 6 | estandares | Imports nuevos fuera del orden lexicográfico de ktlint (§3.2) | `.../ui/session/components/SetEquipmentSelector.kt` | ✅ Aplicado |
| 7 | estandares | Nombres de test y KDoc en español (§2.1) | `.../androidTest/.../CatalogoSembradoTest.kt` | ✅ Aplicado (nombres en inglés con formato `given_…_when_…_then_`) |
| 8 | estandares | Nombres sin el formato given/when/then (§5.3) | `.../androidTest/.../CatalogoSembradoTest.kt` | ✅ Aplicado (en snake case: D8 no admite espacios en nombres de método por debajo de API 30, y minSdk es 26) |
| 9 | estandares | Test nuevo sin separación Given/When/Then (§5.2) | `.../androidTest/.../CatalogoSembradoTest.kt` | ✅ Aplicado |
| 10 | estandares | Comentarios de sección en español (§2.1) | `.../test/.../ExerciseCatalogTest.kt` | ✅ Aplicado |
| 11 | estandares | Test renombrado sin formato given/when/then (§5.3) | `.../test/.../ExerciseCatalogTest.kt` | ✅ Aplicado |
| 12 | estandares | Siete tests sin separación Given/When/Then (§5.2) | `.../test/.../EquipmentNameValidatorTest.kt` | ✅ Aplicado |
| 13 | estandares | El test del ViewModel usa `StandardTestDispatcher` y no `TestCoroutineDispatcher` (§5.5) | `.../test/.../ui/catalog/CreateExerciseViewModelTest.kt` | — No aplicado en el código: `TestCoroutineDispatcher` está deprecado. **Resuelto en el estándar** (2026-12-18): §5.4 y §5.5 de `coding-standards.md` pasan a `StandardTestDispatcher`, así que el test cumple. |
| 14 | estandares | Comentario XML agregado en español (§2.1, pasada propia) | `Tension/app/src/main/res/values/strings.xml` | ✅ Aplicado |

### Ajustes posteriores al cierre (2026-12-18, a pedido del desarrollador)

- `docs/architecture/coding-standards.md`: §5.4 y §5.5 usan `StandardTestDispatcher` en lugar del deprecado `TestCoroutineDispatcher`; §5.3 documenta la excepción de nombres en `androidTest/` (snake case `given_…_when_…_then_`, porque D8 no admite espacios por debajo de API 30).
- `docs/domain/definition/requirements_specification.md`: la lista de ejercicios precargados (26, con nombres anteriores a HU-39) se reemplaza por el catálogo vigente de 39 ejercicios, generado desde el código: implementos, zonas principales y secundarias, y categoría.
- `docs/architecture/domain_and_state_model.md` (entidad `exercise`) e `interfaces_contract.md` (`D2-T3`): «37 ejercicios» pasa a 39.
- Tests que usaban «Máquina» como nombre de implemento pasan a la máquina específica que corresponde a su escenario: `OneRmRuleTest`, `RealLoadRuleTest`, `GetAllFilterOptionsUseCaseTest`, `GetFilterOptionsUseCaseTest`, `GetExerciseDetailUseCaseTest`, `GetExercisesUseCaseTest`, `GetTonnageByMuscleGroupUseCaseTest`, `GetOneRmListUseCaseTest`, `ExerciseHistoryViewModelTest` y `RegisterSetViewModelTest`. KDoc de `OneRmRule` con la máquina de dominadas asistidas.

### Métricas Dev-Rápido

- Tiempo sesión IA: 31 min
- Tareas manuales DoD: 0 min
- Tiempo total: 31 min
