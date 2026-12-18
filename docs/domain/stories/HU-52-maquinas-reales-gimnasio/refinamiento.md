## Refinamiento Técnico (Developer)
**Autor**: esteban.colorado | **Fecha**: 2026-12-18

---

### Contexto

**Arquitectura:** MVVM con capa de dominio explícita (ADR-05), layer-first con agrupación por feature (ADR-08). La prepopulación vive en `data/local/seed` (ADR-11): `PrepopulateFacade` → `BaseDataSeeder` / `ExerciseSeeder` / `PlanSeeder` mapean a `ContentValues` los datos declarados en `EquipmentCatalog`, `ExerciseCatalog` y `DefaultPlan`, que son Kotlin puro verificable con tests JVM. La beta se valida sobre instalación fresca, sin migración (RN-9).

**Feature análoga (delta de catálogo y plan): `HU-50`, plan vigente y Sentadilla Squat (agregada 2026-11-03, `588530f`).** Es el último delta de datos sobre catálogo y plan: renombró un ejercicio conservando su id (Remo Horizontal → Remo Gironda), cambió `DefaultPlan.ASSIGNMENTS` y actualizó `ExerciseCatalogTest`, `DefaultPlanTest`, `domain_and_state_model.md` y `architecture_blueprint.md`. La parte de datos de HU-52 sigue ese patrón.

**Feature análoga (capacidad nueva con validación en el dominio): `HU-49`, carga real y porcentaje de peso corporal (agregada 2026-10-23, `16bdefc`).** Es la captura más reciente de un valor tecleado validado en el dominio: la regla pura (`RealLoadRule.parsePercent`) valida, el use case devuelve `Result`, el ViewModel mapea el fallo a estado y la UI pinta el mensaje junto al campo. Para la forma "diálogo con un nombre" se toma `CreateRoutineDialog` (`RoutineListScreen.kt`, 2026-05-10). El patrón de validador puro con error tipado se toma de `domain/util/WeightCaptureValidator`.

Candidatas descartadas por más antiguas: `HU-41` y `HU-39` (deltas de catálogo anteriores, que HU-50 ya replica), `CreateExerciseUseCase` (HU-03/HU-39: valida con `require` y excepciones, el patrón anterior a `Result`).

#### Hallazgos que deciden el diseño

1. **El id del implemento encoda el orden de la lista** (`EquipmentTypeDao.getAll()` ordena por `id`; `ExerciseOneRmDao` también). Para que las 19 máquinas ocupen el lugar de «Máquina», antes de Máquina Smith (CA-52.01), **se renumera el catálogo**: máquinas específicas = ids **1–19** en el orden de la tabla, Máquina Smith = **20**, Polea 21, Barra 22, Barra Fija 23, Mancuerna 24, Pesa Rusa 25, Banda Elástica 26, Peso Corporal 27, Peso Añadido 28, Barra EZ 29, TRX/Suspensión 30, Balón Medicinal 31, Rodillo de Abdomen 32, Paralelas/Dip Station 33. Las constantes de `EquipmentCatalog` cambian de valor pero no de nombre (salvo `MAQUINA`, que desaparece), así que `ExerciseCatalog`, `DefaultPlan` y los tests siguen refiriéndose por nombre.
2. **Los implementos creados quedan al final, en orden de creación, sin columna nueva.** `equipment_type.id` es `AUTOINCREMENT` y la semilla inserta ids explícitos hasta 33: SQLite asigna 34, 35… a los creados. El `ORDER BY id` existente ya da «sembrados en orden declarado + creados en orden de creación».
3. **Sin cambio de esquema ni de versión de base de datos** (sigue en 28). La unicidad del nombre «sin mayúsculas, tildes ni espacios sobrantes» no se puede expresar con un índice de SQLite sin columna derivada; con un solo usuario local basta validarla en el dominio contra la lista completa y blindar el doble toque (QA-08) en el ViewModel. Las migraciones históricas usan ids literales, no las constantes del catálogo: no se ven afectadas.
4. **Respaldo sin cambios** (CA-52.13). `BackupRepositoryImpl` ya vuelca y restaura `equipment_type` completa por cursor, con ids y nombres; un implemento creado viaja solo. El formato (v19) no cambia.
5. **La captura de carga ya se decide por nombre de implemento** (`ExternalLoadRule`): solo `Peso Corporal` y `Peso Añadido` tienen comportamiento especial. Un implemento creado cae en la rama general (CA-52.09) y la Máquina de Dominadas Asistidas, en un ejercicio de peso corporal, no habilita captura (CA-52.11). La unicidad normalizada impide crear otro «Peso Añadido» o «peso corporal». No hay cambio de código en la regla; solo su KDoc, que nombra la «Máquina» genérica.
6. **Progresión, historial y 1RM ya van por par ejercicio–implemento** (HU-40/HU-42). Las máquinas compartidas (CA-52.12) y los implementos creados (CA-52.13) no necesitan código nuevo.
7. **Legibilidad (CA-52.08, HU-28):** el componente `EntityNameText` (2 líneas + elipsis) ya existe, pero las casillas de `EquipmentMultiSelector`, los ítems de `SetEquipmentSelector` y las fichas de `ExerciseHistoryScreen` pintan el nombre con `Text` sin límite. Se cambian a `EntityNameText`.
8. **«+ Nuevo implemento» solo en Crear ejercicio** (RN-7, QA-09): `EquipmentMultiSelector` también lo usa el detalle del ejercicio; la acción entra como parámetro opcional (`onCreateNew: (() -> Unit)? = null`) y solo `CreateExerciseScreen` lo pasa.
9. **Reemplazo uno a uno en 21 ejercicios** (CA-52.02): Aductores(1), Crunch(3), Curl Isquios(6), Curl Predicador(8), Pantorrilla(9), Elevación Lateral(10), Extensión Cuádriceps(11), Hip Thrust(15), Prensa(17), Press Inclinado(18), Press Plano(19), Remo T(21), Hack(24), Jalón(25), Vuelos(26), Aperturas(28), Pull-Over(29), Remo Gironda(32), Press Militar(34), Dominadas(35), Sentadilla Squat(39). «Máquina» se reemplaza **en su misma posición** dentro de la lista de cada ejercicio; total de relaciones = 101.
10. **El ejercicio 36 se renombra a «Remo Gironda Unilateral»** conservando id, Polea, `media_resource`, zonas, categoría, dificultad y puesto (R2, sortOrder 3 / slot 2, 3 series). Mismo criterio que HU-50.

#### Asignación de sugeridos (CA-52.04)

| Rutina | Puesto | Antes | Después |
|---|---|---|---|
| 1 y 4 | Aperturas (28) | MAQUINA | MAQUINA_CONTRACTOR |
| 3 y 6 | Elevación de Pantorrilla de Pie (9) | MAQUINA | MAQUINA_V_SQUAT |
| 6 | Hip Thrust (15) | MANCUERNA | BARRA |
| 3 y 6 | Aductores (1) | MAQUINA | MAQUINA_ABDUCCION_ADUCCION |
| 3 | Sentadilla Hack (24) | MAQUINA | MAQUINA_HACK_SQUAT |
| 3 | Prensa Inclinada (17) | MAQUINA | MAQUINA_PRENSA_45 |
| 3 | Extensión de Cuádriceps (11) | MAQUINA | MAQUINA_FLEXO_EXTENSION |
| 6 | Curl de Isquiotibiales Sentado (6) | MAQUINA | MAQUINA_FLEXO_EXTENSION |
| 5 | Remo T Inclinado (21) | MAQUINA | MAQUINA_REMO_T |

El resto de las 35 asignaciones no cambia.

#### Diseño de «+ Nuevo implemento»

- **Dominio:** `EquipmentNameValidator` (`domain/util`, Kotlin puro + `java.text.Normalizer`, sin Android): `normalize()` (NFC, trim, espacios repetidos → uno), `comparisonKey()` (normalizado, sin diacríticos, minúsculas `Locale.ROOT`), `validate(input, existingNames): EquipmentNameError?` con `Blank`, `TooLong` (más de 50 sobre el normalizado), `Duplicate`. `CreateEquipmentTypeUseCase(name): Result<EquipmentType>`: lee los implementos vigentes, valida, inserta el nombre **normalizado**; un fallo de validación sale como `InvalidEquipmentNameException(error)` y uno de almacenamiento como el `Result` fallido del repositorio.
- **Datos:** `ExerciseRepository.createEquipmentType(name): Result<Long>` → `EquipmentTypeDao.insert(entity)` (sin `REPLACE`: `ABORT`); la excepción de almacenamiento se devuelve como `Result` fallido (§4.4).
- **UI:** `CreateExerciseUiState.newEquipmentDialog: NewEquipmentDialogState?` (`name`, `error: EquipmentNameError?`, `isCreating`). El ViewModel abre/cierra el diálogo, limpia el error al editar, ignora un segundo «Crear» mientras `isCreating` (QA-08), y al crear agrega el implemento al final de `equipmentTypes` y lo marca. Cancelar el formulario no borra lo creado (CA-52.10): el implemento ya está persistido. El error se guarda como tipo de dominio y la pantalla lo traduce con `stringResource`, así el ViewModel no necesita `Context` para estos mensajes.

---

### Reutilización

| Componente | Decisión | Motivo |
|------------|----------|--------|
| `data/local/seed/EquipmentCatalog.kt` (`SeedEquipmentType`, `byId`) | Se reutiliza | T1: cambian los datos y las constantes |
| `data/local/seed/ExerciseCatalog.kt`, `DefaultPlan.kt` (`pa(...)`) | Se reutiliza | T2, T3: solo datos |
| `BaseDataSeeder`, `ExerciseSeeder`, `PlanSeeder`, `PrepopulateFacade` | Se reutiliza sin cambios | Iteran los catálogos |
| `EquipmentTypeDao.getAll()` (`ORDER BY id`) | Se reutiliza sin cambios | El orden «sembrados + creados» sale solo (hallazgo 2) |
| `ExerciseRepository.getAllEquipmentTypes()` | Se reutiliza | T5: el use case valida contra esta lista |
| `ExerciseRepository` / `ExerciseRepositoryImpl` | Se extiende | T5: `createEquipmentType`; el repositorio que ya expone los implementos es el dueño natural |
| `BackupRepositoryImpl` (volcado por cursor de `equipment_type`) | Se reutiliza sin cambios | CA-52.13 (hallazgo 4) |
| `ExternalLoadRule` | Se reutiliza sin cambios de lógica | CA-52.09 / CA-52.11 (hallazgo 5); solo se actualiza su KDoc |
| `ui/components/TensionText.kt` → `EntityNameText` | Se reutiliza | T8: legibilidad de nombres en formulario, detalle, selector de serie e historial |
| `ui/catalog/components/EquipmentMultiSelector.kt` | Se extiende | T7: acción opcional `onCreateNew` al final |
| `CreateRoutineDialog` (`RoutineListScreen.kt`) | Se replica la forma | T7: `AlertDialog` + `OutlinedTextField` + `TextButton` Crear/Cancelar; `R.string.cancel` se reutiliza |
| `domain/util/WeightCaptureValidator` | Se replica el patrón | T4: validador `object` con error `sealed interface` |
| `EquipmentNameValidator` | Se crea | No hay normalización de nombres en el proyecto (búsqueda de `Normalizer`/`normaliz` sin resultados) |
| `CreateEquipmentTypeUseCase` | Se crea | No hay caso de uso que cree implementos: hasta HU-52 la tabla era cerrada |
| `NewEquipmentDialog` (composable privado de `CreateExerciseScreen.kt`) | Se crea | Diálogo propio del formulario; no hay otro diálogo de nombre con validación junto al campo |

### Estándares aplicables

| Regla | Sección del estándar | Aplica a |
|-------|----------------------|----------|
| Código, KDoc y comentarios en inglés; datos semilla y strings de UI en español | §2.1 | Todas las tareas |
| Nombres: `{Acción}{Entidad}UseCase`, funciones de DAO con prefijo de operación (`insert`), callbacks de Composable con prefijo `on` | §2.3, §2.4 | T5, T6, T7 |
| Strings visibles en `res/values/strings.xml` (español); mensajes de validación de dominio en inglés y en Kotlin puro | §3.6 | T4, T6, T7 |
| Domain no importa `android.*`, `androidx.*` ni `com.google.*` (`java.text.Normalizer` es JDK) | §3.2, §4.1 | T4, T5 |
| ViewModel no accede a DAOs: UI → ViewModel → Use Case → Repository → DAO | §4.1 | T5, T6 |
| Estado en `MutableStateFlow` privado expuesto como `StateFlow`; sin `mutableStateOf` en el ViewModel | §3.5, §4.2 | T6 |
| Repository devuelve `Result` y no lanza al use case; use case devuelve `Result`; ViewModel mapea a estado | §4.4 | T5, T6 |
| Screen sin lógica de negocio: la validación vive en el dominio | §4.1 | T6, T7 |
| `!!` solo en tests; `sealed interface` para estados finitos | §3.3 | T4, T6 |
| Touch target ≥ 48 dp; OutlinedTextField radio 4 dp; botones M3 | §6.3 | T7 |
| UI solo en español, un único `strings.xml` | §6.4 | T7 |
| Seed data en código Kotlin dentro de los catálogos/seeders; los datos creados por El Ejecutante van por CRUD en runtime, no como semilla | §4.7 | T1–T3, T5 |
| Tests JUnit 4 + mockk en `test/`, Given/When/Then, nombre `` `given …, when …, then …` `` | §5.1–§5.3 | T10–T13 |
| Use cases con repositorio mockeado; ViewModels con dispatcher de test y use cases mockeados | §5.4, §5.5 | T11, T12 |
| Formato: 4 espacios, ≤ 120 columnas, trailing commas, sin wildcards | §3.1, §3.2 | Todas |
| **Choque con el análogo:** `CreateExerciseViewModel` resuelve sus mensajes con `context.getString` en el ViewModel; el estándar §3.5 dice que el ViewModel no referencia `Context`. El código nuevo **no** sigue el análogo: el error viaja como tipo de dominio y la pantalla lo traduce. No se refactoriza lo existente (fuera de alcance). | §3.5 | T6 |

---

### Tareas de Implementación

#### Fase 1 — Catálogo y plan por defecto (datos)

- [x] **T1: Catálogo de 33 implementos.** Eliminar `MAQUINA`; declarar las 19 máquinas (ids 1–19, en el orden de CA-52.01) y renumerar los 14 restantes (20–33). Actualizar el KDoc (la tabla deja de ser cerrada: El Ejecutante puede crear implementos, que se agregan al final). — `data/local/seed/EquipmentCatalog.kt` (Base: HU-39/HU-50)
- [x] **T2: Reemplazo uno a uno en los 21 ejercicios y renombrado del 36 a «Remo Gironda Unilateral».** «Máquina» se sustituye en su misma posición; KDoc de Dominadas actualizado. — `data/local/seed/ExerciseCatalog.kt` (Base: HU-50 `588530f`)
- [x] **T3: Sugeridos del plan por defecto** según la tabla de CA-52.04; comentario del 36 renombrado; KDoc con la nota de HU-52. — `data/local/seed/DefaultPlan.kt` (Base: HU-50)

#### Fase 2 — Crear implemento (dominio y datos)

- [x] **T4: `EquipmentNameValidator` + `EquipmentNameError`** (`Blank`, `TooLong`, `Duplicate`; `MAX_LENGTH = 50`; `normalize`, `comparisonKey`, `validate`). — `domain/util/EquipmentNameValidator.kt` (Base: `WeightCaptureValidator`)
- [x] **T5: `CreateEquipmentTypeUseCase`** (devuelve `Result<EquipmentType>`; `InvalidEquipmentNameException`) + `ExerciseRepository.createEquipmentType(name): Result<Long>` + `ExerciseRepositoryImpl` + `EquipmentTypeDao.insert(entity): Long`; KDoc de `EquipmentTypeDao.getAll()` actualizado (la tabla ya no es cerrada). — `domain/usecase/catalog/CreateEquipmentTypeUseCase.kt`, `domain/repository/ExerciseRepository.kt`, `data/repository/ExerciseRepositoryImpl.kt`, `data/local/dao/EquipmentTypeDao.kt` (Base: `UpdateExerciseBodyWeightPercentUseCase`, `CreateExerciseUseCase`)

#### Fase 3 — Crear implemento (UI)

- [x] **T6: Estado y acciones del diálogo** en el formulario: `NewEquipmentDialogState`; `onNewEquipmentClicked`, `onNewEquipmentNameChanged`, `onConfirmNewEquipment` (protegido contra doble toque), `onDismissNewEquipment`; al crear, agregar el implemento al final y marcarlo. — `ui/catalog/CreateExerciseUiState.kt`, `ui/catalog/CreateExerciseViewModel.kt` (Base: `RoutineListViewModel` create dialog, `ExerciseDetailViewModel` HU-49)
- [x] **T7: Acción «+ Nuevo implemento» y diálogo «Nuevo implemento»**: parámetro opcional `onCreateNew` en `EquipmentMultiSelector` (acción secundaria al final, ≥ 48 dp); `NewEquipmentDialog` con título, campo «Nombre del implemento», mensaje bajo el campo, «Crear» y «Cancelar»; strings nuevos. — `ui/catalog/components/EquipmentMultiSelector.kt`, `ui/catalog/CreateExerciseScreen.kt`, `res/values/strings.xml` (Base: `CreateRoutineDialog`)
- [x] **T8: Legibilidad de nombres de implemento (HU-28)** con `EntityNameText` en las casillas (formulario y detalle), en los ítems/valor único del selector de serie y en las fichas/valor único del historial. — `EquipmentMultiSelector.kt`, `ui/session/components/SetEquipmentSelector.kt`, `ui/history/ExerciseHistoryScreen.kt`
- [x] **T9: KDoc de `ExternalLoadRule`** (la dominada asistida pasa a ser «Máquina de Dominadas Asistidas»; un implemento creado cae en la rama general). Sin cambio de lógica. — `domain/rules/ExternalLoadRule.kt`

#### Fase 4 — Pruebas

- [x] **T10: Tests de catálogo y plan** con los valores de HU-52: 33 implementos en orden y ids 1–33, ninguno «Máquina»; implementos por ejercicio (21 reemplazos, Pantorrilla = V-Squat + Smith, Hip Thrust = Barra + Hip Thrust + Mancuerna + Smith, máquinas compartidas, Vuelos sin Contractor); 101 relaciones; renombrado del 36 sin duplicado; sugeridos de CA-52.04 y resto del plan de HU-50 intacto. — `test/.../data/local/seed/ExerciseCatalogTest.kt`, `test/.../data/local/seed/DefaultPlanTest.kt` (cubre: QA-01, QA-02, QA-03, QA-04)
- [x] **T11: `EquipmentNameValidatorTest`**: vacío/espacios, 49/50/51 caracteres de D5, conteo sobre el normalizado (espacios al borde y dobles), duplicados por mayúsculas/tildes/espacios contra sembrados y creados, nombres parecidos y genérico «Máquina» aceptados, normalización guardada. — `test/.../domain/util/EquipmentNameValidatorTest.kt` (Base: `WeightCaptureValidatorTest`; cubre: QA-10, QA-11, QA-12, QA-13, QA-14, QA-16)
- [x] **T12: `CreateEquipmentTypeUseCaseTest`**: crea con el nombre normalizado y devuelve el implemento; no inserta si es inválido; propaga el fallo de almacenamiento. — `test/.../domain/usecase/catalog/CreateEquipmentTypeUseCaseTest.kt` (Base: `UpdateExerciseBodyWeightPercentUseCaseTest`; cubre: QA-06, QA-10–QA-13, QA-16)
- [x] **T13: `CreateExerciseViewModelTest`** (diálogo): abrir/crear deja el implemento al final y marcado sin desmarcar Mancuerna; doble «Crear» invoca el caso de uso una sola vez; error junto al campo y diálogo abierto; el error se limpia al editar; cancelar no crea nada y conserva la selección. — `test/.../ui/catalog/CreateExerciseViewModelTest.kt` (Base: tests de ViewModel en `test/.../ui/`; cubre: QA-06, QA-07, QA-08, QA-15, QA-21)
- [x] **T14: `ExternalLoadRuleTest`**: un implemento creado («Máquina Glúteo Patada», «Chaleco Lastrado») pide carga fuera de peso corporal y no la habilita dentro; Máquina de Dominadas Asistidas en Dominadas no captura. — `test/.../domain/rules/ExternalLoadRuleTest.kt` (cubre: QA-18, QA-19, QA-22)
- [x] **T15: Tests instrumentados** alineados con el catálogo nuevo (compilan; se ejecutan si hay dispositivo): `CatalogoSembradoTest` (33 implementos, ninguno «Máquina», creados al final) y los que usan `EquipmentCatalog.MAQUINA` pasan a la máquina específica del ejercicio que ejercitan (`CargaRealPesoCorporalTest`, `MiUnRmEstimadoTest`, `EntrenarSinDescargasTest`, `ProgresionPorEquipamientoTest`). — `androidTest/...` (cubre: QA-01, QA-22, QA-23)
- [ ] **T16: Suite completa en verde**: `testDebugUnitTest` + `assembleDebug` + `compileDebugAndroidTestKotlin`.

**Sin test automatizado en este proyecto** (verificación manual en instalación fresca): QA-05 (preselección en la sesión: el mecanismo de HU-41 no cambia y el dato lo cubre T10), QA-09 (ausencia de la acción fuera del formulario: el parámetro es opcional y solo lo pasa `CreateExerciseScreen`), QA-17 (render de 2 líneas, cubierto por `EntityNameText`), QA-20 (cancelar el formulario: el implemento ya está persistido), QA-23/QA-24 (progresión por par de HU-40/HU-42, sin cambio de código), QA-25 (respaldo: volcado por cursor sin cambio de código; `BackupRepositoryImplTest` sigue en verde).

#### Fase 5 — Documentación

- [x] **T17: `domain_and_state_model.md`**: 33 implementos sin «Máquina», relaciones ejercicio–implemento, *Remo Gironda Unilateral* en catálogo y categorías, sugeridos de CA-52.04, implementos creados por El Ejecutante (al final, en orden de creación, nombre normalizado y único). — `docs/architecture/domain_and_state_model.md`
- [x] **T18: `architecture_blueprint.md`**: `equipment_type` (33 filas) y creación de implementos; nota de `ExternalLoadRule` sin la «Máquina» genérica. — `docs/architecture/architecture_blueprint.md`
- [x] **T19: `interfaces_contract.md`**: opción «+ Nuevo implemento» del formulario de ejercicio, diálogo, validaciones y mensajes que desaparecen al editar; nota de `ExternalLoadRule`. — `docs/architecture/interfaces_contract.md`
- [x] **T20: `requirements_specification.md`**: implemento de cada ejercicio del catálogo sin «Máquina» y *Remo Gironda Unilateral*. — `docs/domain/definition/requirements_specification.md`
