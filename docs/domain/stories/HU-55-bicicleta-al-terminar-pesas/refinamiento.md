## Refinamiento Técnico (Developer)
**Autor**: esteban.colorado | **Fecha**: 2026-12-28

---

### Contexto

**Arquitectura:** MVVM con capa de dominio explícita (ADR-05): UI → ViewModel → Use Case → Repository → DAO/Room. Reglas en Kotlin puro en `domain/rules` (ADR-06). En beta el esquema cambia sin migración (ADR-019, instalación fresca).

**Feature análoga: `HU-54`, corregir el peso en el momento (agregada el 2026-12-18, `bc10bc9`).** Es la más reciente: regla pura + estado persistido + repositorio + sesión activa, preview y resumen + strings + instrumentado + documentación. Candidatas descartadas por más antiguas: `HU-43` (2026-09-11, `session_withdrawal`: tabla propia que cuelga de la sesión) y `HU-42` (2026-09-11, `OneRmRepository`: contrato de repositorio separado). De ellas se toma solo la forma de la entidad y del repositorio propio. **No hay análogo para el segundo plano:** el proyecto no tiene ningún servicio, notificación, sonido ni vibración.

#### Hallazgos que deciden el diseño

**1. El cardio vive en tablas propias, no en `plan_assignment` ni en `session_exercise` (CA-55.08, CA-55.09).** Tonelaje, volumen, RIR, progresión, 1RM, alertas, estado de la sesión y avance leen esas dos tablas y `exercise_set`. Si la bicicleta entrara ahí habría que excluirla en cada consulta, y olvidar una la haría contar en silencio. Con tablas propias el aislamiento es por construcción:

| Tabla | Contenido |
|---|---|
| `plan_cardio` | PK `routine_version_id` (una bicicleta por rutina), `exercise_id`, `cardio_type`, `planned_seconds`, `is_optional` |
| `session_cardio` | PK `session_id` (una por sesión), los mismos datos **copiados al iniciar la sesión** y `performed_seconds` (nulo = no hecha) |
| `cardio_countdown` | PK `session_id`, `started_at_elapsed_ms`, `boot_count`. Existe solo con la cuenta en marcha |

Borrar la sesión arrastra las dos últimas por `CASCADE`. La copia al iniciar sirve también a HU-56 y HU-57 (CA-56.12, CA-57.14).

**2. La cuenta es un instante de inicio, no un contador (CA-55.05, CA-55.14).** Se guarda `SystemClock.elapsedRealtime()`, que avanza con el teléfono dormido y no cambia con la hora del sistema, más `Settings.Global.BOOT_COUNT`. El tiempo restante se calcula siempre: si la aplicación muere, al volver es correcto; si ya se cumplió, se guarda completa; si cambió el arranque, la cuenta se perdió. Domain solo ve la interfaz `MonotonicClock`.

**3. Segundo plano con un servicio en primer plano.** `CardioCountdownService` mantiene un wake lock parcial acotado al tiempo restante y termina la cuenta. Tipo `specialUse` (la app se distribuye por APK, ADR-14). La notificación usa el cronómetro nativo descendente en un canal silencioso.

**4. El aviso final lo emite el servicio, no la notificación (CA-55.05, CA-55.15).** `ToneGenerator` por el canal de alarma + `Vibrator`, así llegan aunque las notificaciones estén denegadas. Pide foco de audio `MAY_DUCK` y lo suelta: la música baja de volumen durante el aviso y sigue. Algunas aplicaciones de podcast pausan esos segundos y se reanudan solas.

**5. La categoría Cardio no entra en ningún selector (CA-55.01, CA-55.12).** `MovementCategory.CARDIO` se añade al enum y los selectores pasan a `MovementCategory.STRENGTH`. Asignar, añadir y alternativa ya exigen igualdad con la categoría de la rutina, que nunca es Cardio: quedan cubiertos sin tocar esas consultas.

**6. ⚠️ Decisiones para validar con el PO.**
- **a. Medianoche con la cuenta en marcha.** El cierre automático de la sesión de ayer espera a que la cuenta termine; así no descarta minutos en silencio (CA-55.10). Después aplica la regla de siempre: con series cierra, sin series descarta.
- **b. Cerrar con la cuenta en marcha.** Primero aparece el diálogo de la bicicleta y luego el de cierre habitual. "Cerrar sin guardar la bicicleta" detiene la cuenta en ese momento, aunque después se cancele el cierre.
- **c. Conteos.** "N ejercicios" del plan y el avance de la sesión siguen contando solo pesas.
- **d. "Dificultad".** `exercise.progression_difficulty` es `NOT NULL`: la fila guarda el valor por defecto, pero ninguna pantalla lo muestra para Cardio y ningún cálculo lo lee.
- **e. Aviso de notificaciones.** "Una vez" se recuerda en `profile.countdown_notice_shown` (Room es la única persistencia, ADR-03).
- **f. Ficha de la bicicleta.** Es de solo lectura salvo la imagen, y no enlaza al historial de series.

---

### Reutilización

| Componente | Decisión | Motivo |
|------------|----------|--------|
| `MovementCategoryRule`, `ExerciseDao.getNotInVersion`, `getAddableExercises` | Se reutilizan sin cambios | T6: la igualdad de categoría ya excluye Cardio |
| `ExerciseCatalog`, `EquipmentCatalog`, `ExerciseSeeder`, `PlanSeeder` | Se reutilizan y amplían | T2, T3 |
| `BackupRepositoryImpl` (volcado por cursor) | Se reutiliza | T9: dos tablas más en el orden y formato 20 |
| `SessionRepositoryImpl.startSession` | Se amplía | T5: copia la bicicleta del plan en la misma transacción |
| `MainViewModel` (arranque y cambio de día) | Se reutiliza | T8, T15: ajusta la cuenta al abrir la aplicación |
| `IsometricChronometer` | No se toca ni se reutiliza | CA-55.16: cuenta hacia arriba, con rango mínimo y máximo, y vive en el ViewModel |
| `ExerciseImagePlaceholder`, `EntityNameText`, `MovementCategoryTag`, `TensionTopAppBar` | Se reutilizan | T11–T14 |
| `CardioRepository` | Se crea | T5: separado de `SessionRepository` (1991 líneas), como `OneRmRepository` |
| `CardioCountdownRule` | Se crea | T4: no hay regla de tiempo transcurrido ni de mínimo de registro |
| `MonotonicClock` | Se crea una vez | T5, T7, T10: `CurrentDateProvider` da la fecha, no tiempo monótono |
| `CardioTimeFormatter` | Se crea una vez | T7, T10–T14: "10:00", "05:00" y "15 min" en siete pantallas |
| `CardioLabel` y `CardioCards` (`ui/components`) | Se crean una vez | T11–T14: tipo, guía, tarjeta prevista (plan, preview, sesión) y bloque realizado (resumen, historial) |
| `CardioAlertPlayer`, `CardioCountdownLauncher` | Se crean una vez | T7, T10, T15: sin equivalente; HU-56 reutiliza el aviso en cada fase |

Sin dependencias nuevas: `LifecycleService` exigiría `lifecycle-service`, así que el servicio implementa `LifecycleOwner` con el `LifecycleRegistry` que el proyecto ya trae.

### Estándares aplicables

| Regla | Sección del estándar | Aplica a |
|-------|----------------------|----------|
| Código, KDoc y comentarios en inglés; datos y textos en español, estos últimos en `strings.xml` | §2.1, §3.6 | Todas |
| Domain sin `android.*` ni `androidx.*`; interfaz de repositorio en Domain, implementación en Data | §3.2, §4.1 | T4, T5 (`MonotonicClock`) |
| Reglas puras, un archivo por regla con su archivo de tests | §4.5, §5.5 | T4, T16 |
| ViewModel → Use Case → Repository; la Screen no decide | §4.1, §3.4, §3.5 | T8, T10–T15 |
| Sin `GlobalScope` ni `CoroutineScope` manual: toda corrutina en un scope con lifecycle | §4.2, §4.3 | T7 |
| `StateFlow` para estado y `SharedFlow` para eventos; `collectAsStateWithLifecycle()` | §3.4, §4.2 | T10 |
| ViewModel nuevo sin `Context` (los existentes lo inyectan: no se replica) | §3.5 | T10 |
| `sealed interface` para estados finitos; `!!` solo en tests; sin wildcards; 120 columnas | §3.1–§3.3 | Todas |
| Siembra en `onCreate` con Facade y transacción única | §4.7 | T3 |
| Áreas táctiles de 48 dp, márgenes 16 dp, tarjetas 12 dp; sin escalas `Display` | §6.2, §6.3 | T10–T14 |
| Estado nunca solo por color: "terminada" con ícono y texto | §6.4 | T11 |
| Tests `given…, when…, then…`; ViewModels con `StandardTestDispatcher`; instrumentados en snake_case | §5.2–§5.5 | T16–T18 |

### Tareas de Implementación

#### Fase 1. Datos y dominio
- [x] **T1: Esquema 31.** Entidades y DAOs de `plan_cardio`, `session_cardio` y `cardio_countdown`; `profile.countdown_notice_shown`; constancia en el KDoc de `Migrations`; DI — `data/local/entity`, `data/local/dao`, `TensionDatabase.kt`, `DatabaseModule.kt` (Base: `SessionWithdrawalEntity`)
- [x] **T2: Catálogo.** `MovementCategory.CARDIO` y `STRENGTH`; equipamiento 34 y ejercicio 40 "Bicicleta Estática"; imagen convertida a `assets/exercises/bicicleta_estatica.png` (Base: ejercicio 39, HU-50)
- [x] **T3: Plan por defecto.** `SeedCardio` y las cinco bicicletas de CA-55.02 — `DefaultPlan.kt`, `PlanSeeder.kt`
- [x] **T4: Modelos y reglas.** `CardioType`, `CardioPrescription`, `SessionCardio`, `CardioCountdownRule` (restante, mínimo 1 minuto, cuenta vencida o perdida), `CardioTimeFormatter`
- [x] **T5: `CardioRepository` y su implementación.** Iniciar, guardar, descartar, completar y ajustar al arranque, cada una en transacción; `startSession` copia la bicicleta del plan
- [x] **T6: Use cases.** Los del cardio; `CloseSessionUseCase` rechaza cerrar con la cuenta en marcha; `ResolveStaleSessionUseCase` espera a que termine; crear o cambiar un ejercicio a Cardio se rechaza; resumen y detalle incluyen el registro

#### Fase 2. Segundo plano
- [x] **T7: Servicio y avisos.** `CardioCountdownService`, `CardioCountdownLauncher`, `CardioAlertPlayer`, canal, permisos y manifiesto — `ui/cardio/`
- [x] **T8: Arranque.** `MainViewModel` ajusta la cuenta y relanza el servicio; `MainActivity` abre la cuenta desde la notificación
- [x] **T9: Respaldo formato 20.** `plan_cardio` y `session_cardio` en el orden; el 19 se rechaza con su causa. `cardio_countdown` no se exporta: solo vale en ese teléfono y ese arranque

#### Fase 3. Interfaz
- [x] **T10: Cuenta regresiva (pantalla nueva).** Anillo, guía, Iniciar, Detener, Guardar, Seguir pedaleando, permiso y aviso de notificaciones; ruta de navegación
- [x] **T11: Sesión activa.** Tarjeta al final y diálogos de cierre con la cuenta en marcha (CA-55.03, CA-55.10)
- [x] **T12: Preview y plan.** Tarjeta sin acciones (CA-55.03, CA-55.12)
- [x] **T13: Resumen e historial.** Bloque de cardio (CA-55.07)
- [x] **T14: Diccionario.** Ficha de solo lectura para Cardio; selectores sin Cardio (CA-55.01)
- [x] **T15: Inicio.** Aviso de minutos perdidos en "Hoy no entreno" (CA-55.11)

#### Fase 4. Pruebas
- [x] **T16: Unitarias de reglas, semilla y use cases** (cubre: QA-01, QA-02, QA-08, QA-09, QA-10, QA-11, QA-15, QA-17, QA-18, QA-19)
- [x] **T17: Unitarias de ViewModels y respaldo** (cubre: QA-04, QA-05, QA-06, QA-08, QA-10, QA-15, QA-16, QA-20, QA-22, QA-23)
- [x] **T18: Instrumentadas con base real**, `BicycleAfterWeightsTest` (cubre: QA-01, QA-02, QA-03, QA-12, QA-13, QA-14, QA-16, QA-17, QA-18, QA-19, QA-22, QA-23)

**No automatizable aquí:** QA-07 (prioridad Alta) y la parte física de QA-05, QA-18, QA-19 y QA-20 (pantalla bloqueada, música, sonido, vibración, apagado) piden un dispositivo real. QA-21 queda cubierta por los tests existentes de `RegisterSetViewModelTest`, sin cambios.

#### Fase 5. Documentación
- [x] **T19:** `domain_and_state_model.md`, `interfaces_contract.md`, `architecture_blueprint.md` y la mención de categorías y tablas donde corresponda
