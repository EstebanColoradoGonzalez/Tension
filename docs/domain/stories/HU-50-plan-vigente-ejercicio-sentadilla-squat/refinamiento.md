## Refinamiento Técnico (Developer)
**Autor**: esteban.colorado | **Fecha**: 2026-11-03

---

### Contexto

**Arquitectura:** MVVM con capa de dominio explícita (ADR-05). La prepopulación vive en `data/local/seed` (ADR-11): `PrepopulateFacade` → `ExerciseSeeder` / `PlanSeeder` mapean a `ContentValues` los datos declarados en `ExerciseCatalog` y `DefaultPlan`, que son Kotlin puro y se verifican con tests JVM. La beta se valida sobre instalación fresca, sin migración (ADR-019).

**Feature análoga: `HU-41`, catálogo anatómico y plan alineado (implementada 2026-09-11, corregida en `b1de0f5` el 2026-09-30).** Es el último delta de **datos** sobre el plan por defecto y el catálogo: reordenó puestos (Aductores al primero), sustituyó un ejercicio del plan, dio de alta el ejercicio 38 con su asset y actualizó `DefaultPlanTest`, `ExerciseCatalogTest`, `SeedAssetsTest`, `domain_and_state_model.md` §6.1 y `architecture_blueprint.md`. HU-50 repite exactamente ese patrón.

Candidatas descartadas por más antiguas: `HU-29` (2026, renombrado *Tirón de Dorsales* → *Jalón al Pecho*; se reutiliza solo su criterio de renombrado, ya vigente en el código) y `HU-27` (origen del plan de 6 rutinas).

#### Hallazgos que deciden el diseño

1. **Es una historia solo de datos.** No hay esquema nuevo, ni DAO, ni use case, ni UI: cambian `DefaultPlan.ASSIGNMENTS` y `ExerciseCatalog.ALL`. `ExerciseSeeder` y `PlanSeeder` no se tocan — iteran los catálogos.
2. **Sin subida de versión de base de datos.** El esquema no cambia; la semilla solo se aplica en `onCreate()` (instalación fresca), que es el alcance declarado (RN-6, CA-50.08).
3. **Renombrado = cambiar solo el `name` del id 32.** Conserva id, `media_resource = remo_horizontal_polea`, implementos, zonas y dificultad. El historial (`exercise_set`, `exercise_progression`, `exercise_one_rm`) referencia por `exercise_id`, así que sigue atribuyéndose al mismo ejercicio (CA-50.08). Ninguna otra parte del código de producción nombra "Remo Horizontal" (verificado con búsqueda).
4. **Sentadilla Squat = id 39**, siguiente libre. Máquina; Cuádriceps (principal) + Glúteo Mayor (secundaria); `LEGS`; `LOW`; no peso corporal, `bodyWeightPercent = 0`; `media_resource = sentadilla_squat`. El asset ya existe y es PNG válido de 2528×1696 (misma resolución que `dominadas_barra_fija` y `remo_horizontal_polea`). Ya hay 39 PNG en la carpeta: hoy `SeedAssetsTest` falla por el huérfano; con el alta vuelve a verde.
5. **Conteos resultantes:** 39 ejercicios; `exercise_equipment` 100 → **101**; `exercise_muscle_zone` 87 → **89** (52 → **53** principales, 35 → **36** secundarias); Pierna 11 → **12**; dificultad 13 HIGH / 8 → **9** LOW / 17 MEDIUM; fuera del plan 8 → **9**.
6. **Implemento sugerido:** se conserva el vigente del código para cada asignación (no el de la documentación, que quedó desfasada tras `b1de0f5`: dice *Barra* para los press de banca y el código —y la tabla de `DefaultPlanTest`— dicen *Mancuerna*). La documentación se alinea al código.

#### ⚠️ Discrepancia en la historia — se sigue la tabla de CA-50.01

La lista narrativa de la Descripción declara **ocho** cambios de series, pero la tabla cerrada de CA-50.01 —la que el criterio declara como composición *exacta*— implica **nueve**: además de los ocho listados, **Elevación Lateral (lunes) pasa de 4 a 3 series** (hoy son 4 en `DefaultPlan.kt`, en `DefaultPlanTest` y en `domain_and_state_model.md`). El plan implementa la tabla (3 series). **Confirmado por el PO en la revisión del plan (2026-11-03): Elevación Lateral pasa a 3 series.**

#### Composición objetivo (CA-50.01) — `sortOrder` · `slot` · id · series · sugerido

| Rutina | Asignaciones |
|---|---|
| 1 Push Deltoides | 1·1 Press de Banca Inclinado (18) 3 Mancuerna · 2·1 Press Militar (34) 3 Barra · 3·2 Press de Banca Plano (19) **2** Mancuerna · 4·3 Elevación Lateral (10) **3** Mancuerna · 5·4 Aperturas (28) 3 Máquina |
| 2 Pull Dorsal | 1·1 Jalón al Pecho (25) **3** Polea · 2·1 Dominadas (35) **3** Barra Fija · 3·2 Remo Unilateral Polea Baja (36) 3 Polea · 4·3 Pull-Over (29) 3 Polea · 5·4 Curl Bayesian (4) 3 Mancuerna · 6·5 Curl Martillo (30) 3 Mancuerna · 7·6 Crunch Abdominal (3) 3 Polea |
| 3 Lower Cuádriceps | 1·1 Aductores (1) 3 Máquina · 2·2 Sentadilla Hack (24) **2** Máquina · 3·2 Prensa Inclinada (17) **2** Máquina · 4·3 Sentadilla Búlgara (22) 3 Mancuerna · 5·4 Extensión de Cuádriceps (11) **3** Máquina · 6·5 Elevación de Pantorrilla (9) 3 Máquina |
| 4 Push Tríceps | 1·1 Press de Banca Plano (19) 3 Mancuerna · 2·2 Extensión de Tríceps sobre Cabeza (13) **3** Mancuerna · 3·3 Press Francés (31) 3 Mancuerna · 4·4 Aperturas (28) 3 Máquina · 5·5 Pushdown (12) 3 Polea |
| 5 Pull Trapecios | 1·1 Remo T Inclinado (21) **2** Máquina · 2·2 Remo Gironda (32) 3 Polea · 3·3 Face Pull (14) 3 Polea · 4·3 Vuelos Posteriores (26) 3 Mancuerna · 5·4 Trapecios con Apoyo (38) 3 Mancuerna · 6·5 Curl de Predicador (8) 3 Mancuerna · 7·6 Crunch Abdominal (3) 3 Polea |
| 6 Lower Isquios | 1·1 Aductores (1) 3 Máquina · 2·2 Peso Muerto Rumano (16) **2** Mancuerna · 3·3 Hip Thrust (15) 3 Mancuerna · 4·4 Curl de Isquiotibiales Sentado (6) **3** Máquina · 5·5 Elevación de Pantorrilla (9) 3 Máquina |

Slots duales resultantes: R1 slot **1**, R2 slot 1, R3 slot **2**, R5 slot **3** (antes R1 slot 2, R3 slot 3, R5 slot 2). Mismos pares y mismos primarios.

---

### Reutilización

| Componente | Decisión | Motivo |
|------------|----------|--------|
| `data/local/seed/DefaultPlan.kt` (`pa(...)`, constantes de equipamiento) | Se reutiliza | T1 — solo cambian los datos de `ASSIGNMENTS` |
| `data/local/seed/ExerciseCatalog.kt` (`SeedExercise`, constantes de zonas/categorías) | Se reutiliza | T2, T3 — renombrado y alta como un registro más |
| `ExerciseSeeder`, `PlanSeeder`, `PrepopulateFacade` | Se reutiliza sin cambios | Iteran los catálogos; la alta y el nuevo orden entran solos |
| `assets/exercises/sentadilla_squat.png` | Se reutiliza (ya existe) | T3 — el asset lo aportó el PO |
| Helpers de test `routine()`, `slotsOf()`, `equipmentNamesOf()`, `zoneNamesOf()` | Se reutiliza | T4, T5 — los tests nuevos usan los mismos helpers |
| Mecanismo de elegibilidad por categoría (HU-46) y alternativas/asignación manual (HU-03/HU-43) | Se reutiliza sin cambios | CA-50.04/CA-50.09 se cumplen por datos (`LEGS`), sin código nuevo |
| — | No se crea ningún componente nuevo | Historia de datos |

### Estándares aplicables

| Regla | Sección del estándar | Aplica a |
|-------|----------------------|----------|
| Datos de dominio y seed en español; código, KDoc y comentarios en inglés (el código existente del seed tiene KDoc en español: se respeta el estilo del archivo al editar líneas existentes y los comentarios nuevos de una línea van con el nombre del ejercicio, igual que los vigentes) | §2.1 | T1, T2, T3 |
| Seed data en código Kotlin dentro de los Seeders/catálogos, versionado en Git | §3.6, §4.7 (ADR-11) | T1–T3 |
| Prepopulación vía `RoomDatabase.Callback.onCreate()` + Facade, transacción atómica — no se toca | §4.7 | — |
| Trailing commas; un argumento por línea si hay más de 2; línea ≤ 120 | §3.1 | T1–T5 |
| Sin wildcards en imports | §3.2 | T4, T5 |
| JUnit 4 en `test/` (JVM, sin emulador) | §5.1, §5.5 | T4–T6 |
| Tests nuevos con nombre `` `given …, when …, then …` `` y bloques Given/When/Then | §5.2, §5.3 | T4, T5 |
| `!!` solo en tests | §3.3 | T4, T5 |
| Choque con la feature análoga: los tests de HU-41 no siguen el formato `given/when/then`; los tests **existentes** solo se actualizan en sus valores, los **nuevos** siguen el estándar | §5.3 | T4, T5 |

---

### Tareas de Implementación

#### Fase 1 — Datos semilla

- [x] **T1: Recomponer `DefaultPlan.ASSIGNMENTS` con la composición de CA-50.01** — orden, slots y series de la tabla de arriba; implemento sugerido sin cambios; 35 asignaciones; 4 slots duales; comentario de cabecera del objeto actualizado con el delta de HU-50 — `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/seed/DefaultPlan.kt` (Base: delta de HU-41 en el mismo archivo)
- [x] **T2: Renombrar el id 32 a «Remo Gironda»** conservando id, implementos, zonas, categoría y `media_resource = remo_horizontal_polea`; comentario de renombrado como el de *Jalón al Pecho* (HU-29) — `.../seed/ExerciseCatalog.kt`
- [x] **T3: Alta de «Sentadilla Squat» (id 39)** — Máquina; Cuádriceps principal + Glúteo Mayor secundaria; `LEGS`; `LOW`; `media_resource = sentadilla_squat`; actualizar el KDoc del catálogo (39 ejercicios, Pierna 12, nueve fuera del plan) — `.../seed/ExerciseCatalog.kt` (Base: alta del id 38 en HU-41)

#### Fase 2 — Tests JVM

- [x] **T4: `DefaultPlanTest`** — composición de las seis rutinas (CA-50.01), tabla de 35 sugeridos con *Remo Gironda*, slots duales en sus nuevas posiciones `(1,1) (2,1) (3,2) (5,3)` con series 3/3/2/3 y mismos primarios (CA-50.05), nueve fuera del plan con el 39 (CA-50.07), y test nuevo: *Sentadilla Squat* sin asignaciones (CA-50.04) — `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/data/local/seed/DefaultPlanTest.kt` (cubre: QA-01, QA-02, QA-05, QA-06, QA-08, QA-10)
- [x] **T5: `ExerciseCatalogTest`** — 39 ejercicios; 89 relaciones-zona (53/36); 101 relaciones-equipamiento; tabla de zonas con *Remo Gironda* y *Sentadilla Squat*; tabla de equipamiento ampliada a 39; Pierna 12 y Jalón 18 con *Remo Gironda*; 9 LOW; tests nuevos: *Remo Gironda* conserva la identidad del 32 y no existe "Remo Horizontal" (CA-50.02), *Sentadilla Squat* con sus atributos (CA-50.03), y comparte zonas y dificultad con *Sentadilla Hack* (RN-5) — `.../seed/ExerciseCatalogTest.kt` (cubre: QA-03, QA-04, QA-08, QA-11 por la categoría)
- [x] **T6: `SeedAssetsTest`** — 39 PNG; `sentadilla_squat.png` presente y no huérfano (CA-50.06) — `.../seed/SeedAssetsTest.kt` (cubre: QA-07)

#### Fase 3 — Documentación (CA-50.10)

- [x] **T7: `docs/architecture/domain_and_state_model.md` §6.1** — `exercise` (39 filas) con filas de *Trapecios con Apoyo en Banco Inclinado* (faltaba) y *Sentadilla Squat*, *Remo Gironda* en la tabla y en notas de identidad; categorías (Jalón 18 con *Remo Gironda*, Pierna 12); `exercise_equipment` 101 y distribución por número de implementos; `exercise_muscle_zone` 89 (53/36); plan por defecto con la composición de CA-50.01 y sugeridos vigentes del código; slots duales en sus nuevas posiciones; fuera del plan (9).
- [x] **T8: `docs/architecture/architecture_blueprint.md`** — conteos del catálogo (39 / 89 / 101) en `DB-01` y en las dependencias de `PrepopulateFacade`.

#### Fase 4 — Verificación

- [ ] **T9: Build + suite JVM** — `./gradlew testDebugUnitTest` (y `assembleDebug`) en verde.
- [ ] **T10: Instrumentados** — `CatalogoSembradoTest` y `AjustarSesionDelDiaTest` usan invariantes (no conteos ni orden fijo): se ejecutan si hay dispositivo/emulador conectado; si no, queda declarado como verificación manual (QA-05, QA-07, QA-09, QA-10, QA-11 son de UI/instalación).

#### Cobertura QA

| Caso | Prioridad | Cobertura |
|---|---|---|
| QA-01, QA-02 | Alta | T4 (JVM) |
| QA-03 | Alta | T5 (JVM) |
| QA-04 | Alta | T5 (JVM) |
| QA-05 | Alta | T4 (sin asignación) + elegibilidad por categoría ya cubierta por tests de HU-46; el añadido en sesión es manual en dispositivo |
| QA-06 | Alta | T4 (JVM) |
| QA-07 | Media | T6 (asset ↔ `media_resource`); la visualización es manual |
| QA-08 | Alta | T4 + T5 (JVM) |
| QA-09 | Alta | No automatizable en este proyecto: la beta no tiene migración (ADR-019) y el historial se conserva por identidad del id 32 — verificado por T5 (id y asset intactos) |
| QA-10 | Alta | Sin código tocado en gestión del plan; regresión cubierta por la suite existente de use cases de plan |
| QA-11 | Media | T5 (categoría `LEGS`) + filtro por categoría de HU-46 ya probado |
| QA-12 | Baja | T7, T8 (revisión documental) |

### Medición

Sin `docs/cosmic/measurement-strategy.json` aprobada: la preparación de la medición en paralelo no se lanza (compuerta de strategy) y la medición queda para el cierre.
