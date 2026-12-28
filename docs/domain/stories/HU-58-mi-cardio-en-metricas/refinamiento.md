## Refinamiento Técnico (Developer)
**Autor**: esteban.colorado | **Fecha**: 2026-12-28

---

### Contexto

**Arquitectura:** MVVM con capa de dominio explícita (ADR-05): UI → ViewModel → Use Case → Repository → DAO/Room. Reglas en Kotlin puro en `domain/rules` (ADR-06). En beta el esquema cambia sin migración (ADR-019, instalación fresca).

**Feature análoga: `HU-57`, la bicicleta a mi medida (agregada el 2026-12-28, `287cd07`).** Es la más reciente y la que esta historia lee. Candidatas descartadas por más antiguas: `HU-56` (`b9a3bcd`), `HU-55` (`d91c510`) y `HU-48` (peso corporal en Métricas), de la que se toma cómo una sección de Métricas se actualiza sola.

#### Hallazgos que deciden el diseño

**1. Lo previsto se guarda; lo realizado se calcula (CA-58.02, CA-58.06).** Lo previsto depende de un plan que cambia, así que cada semana guarda su propia copia. Los minutos realizados salen de `session_cardio`, que ya existe.

**2. La semana se fija antes de que algo pueda cambiarla (CA-58.03, CA-58.06).** Con la aplicación cerrada no corre nada el lunes a las 00:00, pero tampoco cambia nada. Por eso basta con fijarla:
- al abrir la aplicación y al cruzar la medianoche, **antes** de cerrar la sesión que quedó de ayer;
- al consultar Métricas;
- justo antes de cada cambio que la afecta: cerrar una sesión, cambiar el tiempo o la bicicleta del plan, cambiar los días y eliminar una rutina o versión. Cubre el caso de un teléfono que duerme el domingo y despierta el lunes con la aplicación abierta.

Las semanas en que no se abrió la aplicación se fijan al volver, con el plan de ese momento, que es el mismo que tenían.

**3. Se guarda por rutina, no un total (CA-58.03).** El ajuste por intervalos reemplaza lo previsto de **una** rutina, y su tiempo del lunes puede no ser 20 min. Por cada rutina se guardan cuántos días tiene en la semana y sus segundos.

**4. El ajuste por intervalos se calcula al leer.** Sale de las sesiones cerradas con intervalos de esa semana, así que no puede quedar desfasado. Una rutina se ajusta como máximo tantas veces como días tenga asignados.

**5. La primera semana cuenta desde el día en que se abre la aplicación por primera vez (CA-58.11).** Es la única señal de instalación que existe.

**6. Las pesas no se tocan (CA-58.08).** Dos tablas nuevas que solo lee el cardio. Ninguna consulta de pesas ni de alertas cambia.

**7. ⚠️ Decisiones para validar con el PO.**
- **a. La evolución muestra también lo previsto de cada semana:** "45 de 45 min". El boceto solo dibuja los realizados, pero CA-58.10, CA-58.13, QA-07 y QA-14 piden comprobar lo previsto de semanas pasadas y sin esto no se vería en ninguna parte. Una semana sin bicicleta queda "0 de 45 min".
- **b. La sección va al final de Métricas,** después de los accesos a 1RM, volumen y tendencia, que también son de pesas.
- **c. Desde la décima sesión la etapa sigue diciendo "Ritmo completo".** La historia no define otro texto para la etapa con intervalos.
- **d. Lo previsto baja a 67 min al cerrar la sesión de intervalos,** no mientras está en curso, igual que sus minutos (CA-58.07).

---

### Reutilización

| Componente | Decisión | Motivo |
|------------|----------|--------|
| `CardioStageRule`, `IntervalsRule.TOTAL_SECONDS`, `CardioTimeFormatter.minutes` | Se reutilizan sin cambios | T2, T3, T6: tiempo de cada rutina, 17 min y minutos completos |
| `CardioRepository.observeCompletedCount` | Se reutiliza sin cambios | T4: la misma cifra que usa el aumento (CA-58.04) |
| `CurrentDateProvider` | Se reutiliza sin cambios | T3, T4: hoy y el cambio de día |
| `MetricSectionHeader`, `MetricListCard` | Se reutilizan sin cambios | T6 |
| `CardioDao`, `CardioRepository` | Se amplían | T3 |
| `BackupRepositoryImpl` (volcado por cursor) | Se amplía | T5: dos tablas en el orden y cambia el formato |
| `CardioWeekEntity`, `CardioWeekRoutineEntity` | Se crean | T1: nada guarda hoy lo previsto de una semana |
| `CardioWeekRule` | Se crea una vez | T3, T4: qué semanas faltan, lo previsto y la evolución. `AdherenceRule` mide sesiones de pesas |
| `CardioWeekWriter` | Se crea una vez | T3: lo usan cuatro repositorios dentro de su transacción, como `OneRmRecordWriter` |
| `CardioMetrics` (modelo) | Se crea | T4, T6 |
| `FixCardioWeekUseCase`, `GetCardioMetricsUseCase` | Se crean | T4 |
| `CardioMetricsSection` | Se crea | T6: `MetricsScreen.kt` ya es extenso |

Sin dependencias nuevas.

### Estándares aplicables

| Regla | Sección del estándar | Aplica a |
|-------|----------------------|----------|
| Código, KDoc y comentarios en inglés; textos en español en `strings.xml` | §2.1, §3.6 | Todas |
| Tablas y columnas como constantes de la entidad | §3.6 | T1 |
| Domain sin `android.*` ni `androidx.*`; interfaz de repositorio en Domain, implementación en Data | §3.2, §4.1 | T2–T4 |
| Casos de uso `{Acción}{Entidad}UseCase` con `operator fun invoke` | §2.3, §2.4 | T4 |
| Reglas puras, un archivo por regla con su archivo de tests | §4.5, §5.5 | T2, T7 |
| Funciones `suspend` con `Dispatchers.IO` | §4.3 | T3 |
| La Screen no decide ni calcula; `StateFlow` para estado; todo error se refleja como estado observable | §4.1, §4.2, §4.4 | T6 |
| Más de dos parámetros o elementos: uno por línea; 120 columnas; sin wildcards; `!!` solo en tests | §3.1–§3.3 | Todas |
| Márgenes 16 dp, tarjetas 12 dp | §6.3 | T6 |
| Estado nunca solo por color | §6.4 | T6: la barra siempre acompaña al texto |
| Tests `given…, when…, then…` con Given / When / Then separados; `StandardTestDispatcher`; instrumentados en snake_case | §5.2–§5.5 | T7–T9 |

**Choques con el código existente:**
- Los repositorios propagan excepciones en vez de devolver `Result` (§4.4). Se mantiene el contrato de `CardioRepository`, como en `HU-55` a `HU-57`; el ViewModel captura y lo muestra.
- `MetricsScreen` usa `collectAsState` y no `collectAsStateWithLifecycle` (§3.4). No se cambia: es de toda la pantalla y está fuera de la historia.

### Tareas de Implementación

#### Fase 1. Datos y dominio
- [x] **T1: Esquema 34.** `cardio_week` (lunes) y `cardio_week_routine` (rutina, días, segundos); constancia en el KDoc de `Migrations` — `CardioWeekEntity.kt`, `CardioWeekRoutineEntity.kt`, `TensionDatabase.kt`, `Migrations.kt` (Base: `SessionCardioEntity.kt`)
- [x] **T2: Regla y modelos.** `CardioWeekRule`: semanas por fijar, lo previsto de cada rutina, ajuste por intervalos, minutos y evolución — `domain/rules/CardioWeekRule.kt`, `domain/model/CardioMetrics.kt` (Base: `CardioStageRule.kt`)
- [x] **T3: Fijar la semana.** `CardioWeekWriter` y consultas; se llama antes de cada cambio del hallazgo 2 — `CardioWeekWriter.kt`, `CardioDao.kt`, `CardioRepository.kt`, `CardioRepositoryImpl.kt`, `SessionRepositoryImpl.kt`, `WeekDayRepositoryImpl.kt`, `RoutineRepositoryImpl.kt` (Base: `OneRmRecordWriter.kt`)
- [x] **T4: Casos de uso y arranque.** `FixCardioWeekUseCase` en `MainViewModel`, antes del cierre automático; `GetCardioMetricsUseCase` — `domain/usecase/cardio`, `MainViewModel.kt`
- [x] **T5: Respaldo formato 23.** El 22 se rechaza con su causa; los anteriores conservan la suya — `BackupRepositoryImpl.kt`, `strings.xml`

#### Fase 2. Interfaz
- [x] **T6: Sección Cardio.** Minutos de la semana con barra, sesiones, etapa, evolución y estado vacío; se actualiza sola al cerrar una sesión — `CardioMetricsSection.kt`, `MetricsScreen.kt`, `MetricsUiState.kt`, `MetricsViewModel.kt`, `CardioLabel.kt`, `strings.xml`

#### Fase 3. Pruebas
- [x] **T7: Unitarias de la regla,** `CardioWeekRuleTest` (cubre: QA-02, QA-03, QA-04, QA-06, QA-11, QA-12)
- [x] **T8: Unitarias de casos de uso, ViewModels y respaldo.** `GetCardioMetricsUseCaseTest`, `MetricsViewModelTest`, `MainViewModelTest` (la semana se fija antes del cierre automático), formato 23 (cubre: QA-01, QA-05, QA-10, QA-14)
- [x] **T9: Instrumentadas con base real,** `BicycleInMetricsTest` (cubre: QA-02 a QA-09 y QA-11 a QA-14)

Todos los casos de prioridad Alta quedan automatizados. El aspecto de la sección (QA-01, QA-10, QA-11) se revisa además en el emulador.

#### Fase 4. Documentación
- [x] **T10:** `domain_and_state_model.md` (esquema 34, tablas), `interfaces_contract.md` (Métricas, formato 23) y `architecture_blueprint.md` (regla nueva, nota de `HU-58`)
