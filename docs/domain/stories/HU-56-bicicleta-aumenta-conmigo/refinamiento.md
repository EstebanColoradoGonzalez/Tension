## Refinamiento Técnico (Developer)
**Autor**: esteban.colorado | **Fecha**: 2026-12-28

---

### Contexto

**Arquitectura:** MVVM con capa de dominio explícita (ADR-05): UI → ViewModel → Use Case → Repository → DAO/Room. Reglas en Kotlin puro en `domain/rules` (ADR-06). En beta el esquema cambia sin migración (ADR-019, instalación fresca).

**Feature análoga: `HU-55`, bicicleta al terminar las pesas (agregada el 2026-12-28, `d91c510`).** Es la más reciente y la que esta historia extiende: regla pura de tiempo, tablas propias, `CardioRepository`, servicio en primer plano, pantalla de la cuenta y respaldo. Candidata descartada por más antigua: `HU-54` (2026-12-18, `bc10bc9`).

#### Hallazgos que deciden el diseño

**1. Las sesiones completadas se cuentan, no se guardan (CA-56.03, CA-56.04, CA-56.13).** El número sale de `session_cardio`: sesiones cerradas, bicicleta no opcional y tiempo previsto cumplido. No hay contador que pueda desincronizarse, el cierre automático de medianoche también suma y el respaldo lo conserva sin una tabla nueva. No retrocede porque la aplicación solo elimina sesiones en curso, nunca cerradas.

**2. El plan guarda los dos tiempos de cada bicicleta (CA-56.01, CA-56.02).** `plan_cardio.planned_seconds` se reemplaza por:

| Columna | Contenido |
|---|---|
| `adaptation_seconds` | Tiempo en adaptación. Nulo = la rutina no tiene bicicleta en esa etapa (Rutina 2) |
| `full_pace_seconds` | Tiempo desde la sexta sesión completada |
| `allows_intervals` | 1 solo en la Rutina 1 |

**3. La sesión copia lo resuelto al iniciar (CA-56.12).** `session_cardio` recibe el tiempo de la etapa vigente y `allows_intervals` (la rutina los permite y hay 10 o más completadas). Lo que pase después no la cambia.

**4. Elegir intervalos es una marca, no un cambio del tiempo previsto (CA-56.05, CA-56.06).** `session_cardio.is_intervals` se escribe al pulsar **Iniciar**. Con la marca, el repositorio entrega tipo `INTERVALS` y 17:00 como previsto. Así todo lo de `HU-55` (cuenta, detener, cierre, resumen, historial) funciona sin tocarlo, y si la cuenta se descarta o se pierde se recupera la Zona 2 de 20 min.

**5. La fase se calcula, igual que el tiempo (CA-56.06, CA-56.11).** `IntervalsRule` responde fase, ronda y tiempo restante a partir de los segundos transcurridos. Si la aplicación muere, al volver es correcto. Son 18 fases y 17 cambios.

**6. El servicio avisa en cada cambio (CA-56.07).** `CardioCountdownService` espera hasta el siguiente cambio, actualiza la notificación y suena. El tiempo total restante lo sigue dibujando el cronómetro del sistema.

**7. ⚠️ Decisiones para validar con el PO.**
- **a. Aviso de fase distinto del final.** Un pitido y una vibración corta en cada cambio; tres al terminar, como hoy.
- **b. Cambio de etapa cerrado a medianoche.** Si la sexta o la décima se cierra sola al cambiar de día, suma, pero el aviso no se ve porque no hay resumen.
- **c. "Adaptación: 3 de 6"** aparece en la cuenta regresiva de cualquier rutina, también en las opcionales, aunque esas no sumen.
- **d. Intervalos detenidos antes de 1:00.** No se guarda nada y vuelve a aparecer el selector, con Zona 2 preseleccionada.
- **e. Avisos perdidos.** Si el sistema elimina el servicio, la fase es correcta al volver, pero los cambios ocurridos mientras tanto no suenan (mismo límite de `HU-55`).

---

### Reutilización

| Componente | Decisión | Motivo |
|------------|----------|--------|
| `CardioCountdownRule` | Se reutiliza sin cambios | T4, T7: la cuenta de 17:00 es una cuenta normal |
| `StopCardioUseCase`, `GetCardioProgressUseCase`, `GetCardioAtRiskUseCase`, `CloseSessionUseCase`, `ResolveStaleSessionUseCase` | Se reutilizan sin cambios | Leen el tiempo previsto ya resuelto (hallazgo 4) |
| `CardioRecordBlock` | Se reutiliza sin cambios | T10: muestra "Intervalos: 17:00 de 17:00" con el tipo nuevo |
| `CardioRepository`, `CardioDao` | Se amplían | T4 |
| `CardioAlertPlayer`, `CardioCountdownNotification`, `CardioCountdownService` | Se amplían | T6: aviso corto y texto de la fase |
| `CardioCard` | Se amplía | T8: texto "Desde ritmo completo" en lugar del tiempo |
| `CardioTimeFormatter` | Se reutiliza | T7: "0:20" y "10:50" |
| `BackupRepositoryImpl` (volcado por cursor) | Se reutiliza | T5: las columnas viajan solas; cambia el formato |
| `CardioStageRule` | Se crea una vez | T3, T4, T7, T9: etapa, tiempo por etapa y avance; no hay equivalente |
| `IntervalsRule` | Se crea una vez | T4, T6, T7: secuencia de fases; no hay equivalente |
| `PlanCardio` | Se crea | T4, T8: la bicicleta del plan puede existir sin estar disponible todavía |
| `GetAdaptationProgressUseCase` | Se crea | T7: el avance no pertenece a la sesión |

Sin dependencias nuevas.

### Estándares aplicables

| Regla | Sección del estándar | Aplica a |
|-------|----------------------|----------|
| Código, KDoc y comentarios en inglés; textos en español en `strings.xml` | §2.1, §3.6 | Todas |
| Tablas y columnas como constantes de la entidad | §3.6 | T1 |
| Domain sin `android.*` ni `androidx.*`; interfaz de repositorio en Domain, implementación en Data | §3.2, §4.1 | T3, T4 |
| Reglas puras, un archivo por regla con su archivo de tests | §4.5, §5.5 | T3, T11 |
| La Screen no decide: etapa, disponibilidad e intervalos llegan resueltos | §4.1, §3.4 | T7–T9 |
| Funciones `suspend` con `Dispatchers.IO` | §4.3 | T4 |
| `StateFlow` para estado, `SharedFlow` para eventos; ViewModel sin `Context` | §3.5, §4.2 | T7 |
| Más de dos parámetros o elementos: uno por línea; 120 columnas; sin wildcards; `!!` solo en tests | §3.1–§3.3 | Todas |
| Áreas táctiles de 48 dp, márgenes 16 dp, tarjetas 12 dp; sin escalas `Display` | §6.2, §6.3 | T7–T9 |
| Estado nunca solo por color: la fase va escrita | §6.4 | T7 |
| Tests `given…, when…, then…` con Given / When / Then separados; `StandardTestDispatcher`; instrumentados en snake_case | §5.2–§5.5 | T11–T13 |

**Choque con la feature análoga:** los repositorios existentes propagan excepciones en vez de devolver `Result` (§4.4). Se mantiene el contrato vigente de `CardioRepository`, como quedó anotado en `HU-55`, para no tener dos.

### Tareas de Implementación

#### Fase 1. Datos y dominio
- [x] **T1: Esquema 32.** Columnas nuevas de `plan_cardio` y `session_cardio`; constancia en el KDoc de `Migrations` — `data/local/entity/PlanCardioEntity.kt`, `SessionCardioEntity.kt`, `TensionDatabase.kt`, `Migrations.kt` (Base: esquema 31 de `HU-55`)
- [x] **T2: Plan por defecto.** Tiempos por etapa de CA-56.01, bicicleta de la Rutina 2 e intervalos solo en la Rutina 1 — `SeedCardio.kt`, `DefaultPlan.kt`, `PlanSeeder.kt`
- [x] **T3: Reglas y modelos.** `CardioStageRule` (etapas en 6 y 10, tiempo por etapa, etapa alcanzada en una sesión), `IntervalsRule` (fases, ronda, siguiente cambio), `CardioStage`, `CardioType.INTERVALS`, `PlanCardio` — `domain/rules`, `domain/model` (Base: `CardioCountdownRule.kt`)
- [x] **T4: Repositorio y use cases.** Conteo de completadas, bicicleta del plan según la etapa, copia resuelta en `startSession`, iniciar con o sin intervalos, etapa alcanzada en una sesión — `CardioDao.kt`, `CardioRepository.kt`, `CardioRepositoryImpl.kt`, `SessionRepositoryImpl.kt`, `domain/usecase/cardio`, `GetSessionSummaryUseCase.kt`
- [x] **T5: Respaldo formato 21.** El 20 se rechaza con su causa y el 19 conserva la suya — `BackupRepositoryImpl.kt`, `strings.xml`

#### Fase 2. Segundo plano
- [x] **T6: Avisos de fase.** Espera hasta el siguiente cambio, notificación con la fase y aviso corto — `CardioCountdownService.kt`, `CardioCountdownNotification.kt`, `CardioAlertPlayer.kt`

#### Fase 3. Interfaz
- [x] **T7: Cuenta regresiva.** "Adaptación: 3 de 6", selector Zona 2 / Intervalos, y fase, ronda y total — `CardioCountdownScreen.kt`, `CardioCountdownUiState.kt`, `CardioCountdownViewModel.kt`, `CardioLabel.kt`
- [x] **T8: Plan y preview.** "Desde ritmo completo" en el plan; el preview la omite hasta que esté disponible — `CardioCards.kt`, `PlanVersionDetail*`, `SessionPreviewViewModel.kt`
- [x] **T9: Resumen.** "Pasas a ritmo completo" y "Ya puedes elegir intervalos en la Rutina 1" — `SessionSummary.kt`, `SessionSummaryScreen.kt`
- [x] **T10: Textos** en `strings.xml` y comprobación del resumen y el historial con intervalos

#### Fase 4. Pruebas
- [x] **T11: Unitarias de reglas y semilla.** `CardioStageRuleTest`, `IntervalsRuleTest`, `DefaultPlanTest` (cubre: QA-01, QA-04, QA-05, QA-06, QA-09, QA-14)
- [x] **T12: Unitarias de use cases, ViewModels y respaldo.** Resumen, cuenta regresiva, preview, formato 21 (cubre: QA-02, QA-03, QA-05, QA-06, QA-08, QA-09, QA-11, QA-16)
- [x] **T13: Instrumentadas con base real,** `BicycleGrowsWithMeTest`, y ajuste de `BicycleAfterWeightsTest` a los tiempos por etapa (cubre: QA-01, QA-03, QA-04, QA-05, QA-06, QA-07, QA-08, QA-11, QA-12, QA-13, QA-15, QA-16)

**No automatizable aquí:** QA-10 (prioridad Alta) pide un dispositivo real: 17 minutos con pantalla bloqueada, sonido, vibración y música de otra aplicación. De QA-14 se automatiza el cálculo a los 6:10; el cierre forzado se prueba en el teléfono.

#### Fase 5. Documentación
- [x] **T14:** `domain_and_state_model.md` (esquema 32, columnas, semilla, enum), `interfaces_contract.md` (`E1-T5`, formato 21) y `architecture_blueprint.md` (reglas nuevas y ADR-024)
