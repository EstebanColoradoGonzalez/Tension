## Refinamiento Técnico (Developer)
**Autor**: esteban.colorado | **Fecha**: 2026-12-28

---

### Contexto

**Arquitectura:** MVVM con capa de dominio explícita (ADR-05): UI → ViewModel → Use Case → Repository → DAO/Room. Reglas en Kotlin puro en `domain/rules` (ADR-06). En beta el esquema cambia sin migración (ADR-019, instalación fresca).

**Feature análoga: `HU-56`, la bicicleta aumenta conmigo (agregada el 2026-12-28, `b9a3bcd`).** Es la más reciente y la que esta historia extiende. Candidatas descartadas por más antiguas: `HU-55` (`d91c510`), de la que también se toma la tarjeta y el cierre, y `HU-43` (ajuste de la sesión), de la que se toma la hoja de añadir.

#### Hallazgos que deciden el diseño

**1. El tiempo propio es una columna aparte (CA-57.01, CA-57.02, CA-57.04).** `plan_cardio.custom_seconds`, nulo mientras el tiempo es automático. Los tiempos por etapa no se tocan: volver al automático es borrar el valor.

**2. Una bicicleta asignada por El Ejecutante no tiene tiempos por etapa (CA-57.05).** `full_pace_seconds` pasa a aceptar nulo. Nulo significa "no hay tiempo automático al cual volver", y de ahí sale si se ofrece la opción. No hace falta otra marca.

**3. La bicicleta de hoy es una marca en la sesión (CA-57.06, CA-57.08).** `session_cardio.is_session_only`. El conteo de completadas la excluye. Como vive en `session_cardio`, no cuenta como ejercicio añadido y no habilita retirar pesas (CA-57.12).

**4. Cambiar el plan con la sesión en curso ya es seguro (CA-57.14).** La sesión copia la bicicleta al iniciar. Por eso estos cambios **no** llevan el bloqueo por sesión activa que sí tienen los ejercicios de pesas.

**5. La regla de categorías no se abre, se agrega otra (CA-57.05, CA-57.12).** Si `MovementCategoryRule.isAssignable` aceptara Cardio, la bicicleta podría entrar en `plan_assignment`, como puesto o alternativa, y contaría en las estadísticas de pesas. Se deja igual y se agrega una regla propia para Cardio, que solo usan los casos de uso de la bicicleta.

**6. El aviso de intervalos mira el plan vigente (CA-57.09).** Se muestra solo si la versión vigente de alguna rutina ofrece intervalos sin tiempo propio. Hoy solo puede ser la Rutina 1.

**7. ⚠️ Defecto existente que bloquea QA-14: hoy no se puede asignar ningún ejercicio de pesas desde el plan.** Al abrir la hoja, `PlanVersionDetailViewModel.onFabClick` no carga los implementos de cada ejercicio. Sin implemento sugerido, el botón **Asignar** nunca se habilita. La hoja de alternativas sí los carga. Se corrige en T6 porque es el mismo flujo de CA-57.05.

**8. ⚠️ Decisiones para validar con el PO.**
- **a. Etiqueta "Tiempo automático"** en el plan cuando no hay tiempo propio. El detalle de interfaz pide mostrar si es propio o automático, pero no define el texto.
- **b. Asignar la bicicleta es directo:** se toca y queda con 15 min, sin el paso de series y repeticiones.
- **c. Retirar del plan pide confirmación** y avisa que, al volver a asignarla, tendrá 15 min como tiempo propio, porque el automático se pierde (QA-08).
- **d. Quitar la de hoy no pide confirmación:** no hay nada que perder. Cuando no se puede, el menú muestra la causa.
- **e. "Adaptación: 3 de 6"** se sigue mostrando en la cuenta de cualquier bicicleta, también con tiempo propio o añadida hoy, como quedó en `HU-56`.
- **f. Sin buscador al asignar en el plan.** El boceto dibuja uno común, pero la hoja del plan no lo tiene hoy y ningún criterio lo pide. En la sesión ya existe.

---

### Reutilización

| Componente | Decisión | Motivo |
|------------|----------|--------|
| `CardioCountdownRule`, `CardioCountdownService`, `CardioTimeFormatter` | Se reutilizan sin cambios | T10: ya admiten 60:00 |
| `GetPlanCardioUseCase`, `StopCardioUseCase`, `CloseSessionUseCase`, `CardioRecordBlock` | Se reutilizan sin cambios | Leen la prescripción ya resuelta |
| `CardioStageRule` | Se amplía | T2, T3: el tiempo propio manda y desactiva los intervalos |
| `CardioRepository`, `CardioDao` | Se amplían | T3 |
| `MovementCategoryRule` | Se amplía con una función | T2: `isAssignable` no cambia |
| `GetAddableExercisesUseCase`, `AddExerciseSheet` | Se amplían | T4, T7: la bicicleta al final de la lista |
| `CardioCard` | Se amplía | T6, T7: nota y menú |
| `BackupRepositoryImpl` (volcado por cursor) | Se reutiliza | T5: las columnas viajan solas; cambia el formato |
| `CustomCardioTimeRule` | Se crea una vez | T3, T4, T6: 5 a 60 en pasos de 5, y 15 por defecto; no hay equivalente |
| `CardioExercise` (modelo) | Se crea una vez | T3, T6, T7: la bicicleta como opción al asignar y al añadir |
| `CardioOverflowMenu` | Se crea una vez | T6, T7: el menú ⋮ existente es privado y depende de un ejercicio de pesas |
| Seis casos de uso en `domain/usecase/cardio` | Se crean | T4: una acción cada uno |

Sin dependencias nuevas.

### Estándares aplicables

| Regla | Sección del estándar | Aplica a |
|-------|----------------------|----------|
| Código, KDoc y comentarios en inglés; textos en español en `strings.xml` | §2.1, §3.6 | Todas |
| Tablas y columnas como constantes de la entidad | §3.6 | T1 |
| Domain sin `android.*` ni `androidx.*`; interfaz de repositorio en Domain, implementación en Data | §3.2, §4.1 | T2–T4 |
| Casos de uso `{Acción}{Entidad}UseCase` con `operator fun invoke` | §2.3, §2.4 | T4 |
| Reglas puras, un archivo por regla con su archivo de tests | §4.5, §5.5 | T2, T8 |
| La Screen no decide: qué opciones tiene el menú llega resuelto | §4.1, §3.4 | T6, T7 |
| Funciones `suspend` con `Dispatchers.IO` | §4.3 | T3 |
| `StateFlow` para estado; todo error se refleja como estado observable | §3.5, §4.2, §4.4 | T6, T7 |
| Más de dos parámetros o elementos: uno por línea; 120 columnas; sin wildcards; `!!` solo en tests | §3.1–§3.3 | Todas |
| Áreas táctiles de 48 dp, márgenes 16 dp, tarjetas 12 dp | §6.3 | T6, T7 |
| Estado nunca solo por color | §6.4 | T6, T7 |
| Tests `given…, when…, then…` con Given / When / Then separados; `StandardTestDispatcher`; instrumentados en snake_case | §5.2–§5.5 | T8–T10 |

**Choques con el código existente:**
- Los repositorios propagan excepciones en vez de devolver `Result` (§4.4). Se mantiene el contrato de `CardioRepository`, como en `HU-55` y `HU-56`.
- `PlanVersionDetailViewModel` y `ActiveSessionViewModel` reciben `Context` (§3.5). No se retira aquí, pero el código nuevo no lo usa: los mensajes salen como recurso y los resuelve la pantalla.
- Los `catch (_: Exception)` del plan ocultan los fallos (§4.4). En las acciones de la bicicleta se muestra un mensaje.

### Tareas de Implementación

#### Fase 1. Datos y dominio
- [x] **T1: Esquema 33.** `plan_cardio.custom_seconds`, `full_pace_seconds` acepta nulo, `session_cardio.is_session_only`; constancia en el KDoc de `Migrations` — `PlanCardioEntity.kt`, `SessionCardioEntity.kt`, `TensionDatabase.kt`, `Migrations.kt` (Base: esquema 32 de `HU-56`)
- [x] **T2: Reglas y modelos.** `CustomCardioTimeRule`; `CardioStageRule` con tiempo propio; compatibilidad de Cardio con cualquier rutina; `PlanCardio` (propio, puede volver al automático), `SessionCardio` (solo hoy, se puede quitar), `CardioExercise` — `domain/rules`, `domain/model` (Base: `CardioStageRule.kt`)
- [x] **T3: Repositorio.** Definir y borrar el tiempo propio, asignar y retirar del plan, añadir y quitar de la sesión, bicicletas disponibles para cada caso, conteo sin las de solo hoy y aviso de intervalos según el plan; copia al iniciar la sesión — `CardioDao.kt`, `CardioRepository.kt`, `CardioRepositoryImpl.kt`, `SessionRepositoryImpl.kt`
- [x] **T4: Casos de uso.** `SetCustomCardioTimeUseCase`, `ResetCardioTimeUseCase`, `AssignCardioToRoutineUseCase`, `RemoveCardioFromRoutineUseCase`, `AddCardioToSessionUseCase`, `RemoveCardioFromSessionUseCase`; `GetAddableExercisesUseCase` incluye la bicicleta — `domain/usecase/cardio`, `domain/usecase/session`
- [x] **T5: Respaldo formato 22.** El 21 se rechaza con su causa; el 20 conserva la suya — `BackupRepositoryImpl.kt`, `strings.xml`

#### Fase 2. Interfaz
- [x] **T6: Plan.** Tarjeta con "Tiempo propio" o "Tiempo automático" y menú; diálogo de tiempo; confirmación de retiro; bicicleta en la hoja de asignar, no en la de alternativas; corrección del hallazgo 7 — `PlanVersionDetailScreen.kt`, `PlanVersionDetailUiState.kt`, `PlanVersionDetailViewModel.kt`, `CardioCards.kt`, `CardioLabel.kt`
- [x] **T7: Sesión.** Bicicleta en la hoja de añadir con su etiqueta "Cardio", "Solo hoy" y **Quitar** — `ActiveSessionScreen.kt`, `ActiveSessionUiState.kt`, `ActiveSessionViewModel.kt`, `AddExerciseSheet.kt`, `strings.xml`

#### Fase 3. Pruebas
- [x] **T8: Unitarias de reglas.** `CustomCardioTimeRuleTest`, ampliación de `CardioStageRuleTest` y de la regla de categorías (cubre: QA-01, QA-02, QA-04, QA-10, QA-14)
- [x] **T9: Unitarias de casos de uso, ViewModels y respaldo.** `PlanVersionDetailViewModelTest` (nuevo; incluye que asignar un ejercicio de pesas vuelve a funcionar), `ActiveSessionViewModelTest`, `GetAddableExercisesUseCaseTest`, `CardioCountdownViewModelTest`, formato 22 (cubre: QA-01, QA-05, QA-06, QA-07, QA-12, QA-13, QA-14, QA-17, QA-18)
- [x] **T10: Instrumentadas con base real,** `BicycleMyWayTest` (cubre: QA-02 a QA-16 y QA-18)

**No automatizable aquí:** la parte de QA-17 (prioridad Media) que pide un teléfono real bloqueado durante una hora. Sí se automatiza que la cuenta empieza en 60:00 y guarda 60:00.

#### Fase 4. Documentación
- [x] **T11:** `domain_and_state_model.md` (esquema 33, columnas), `interfaces_contract.md` (`D4`, `E1`, `E1-T5`, formato 22) y `architecture_blueprint.md` (regla nueva, nota de `HU-57`)
