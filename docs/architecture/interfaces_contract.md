# Contrato de Interfaces e Interacciones

> Este documento define los "puertos" de comunicación del sistema. Detalla estrictamente cómo el entorno interactúa con el sistema (entradas) y cómo el sistema responde (salidas). **Se mantiene agnóstico a la implementación visual**, enfocándose en la estructura de los datos, eventos, comandos y reglas de validación que gobiernan cada interacción.
>
> **Alcance:** 26 vistas distribuidas en 11 flujos funcionales. Cada vista define sus triggers de entrada (acciones del ejecutante o eventos del sistema), su payload de datos y su respuesta esperada.

---

## 1. Protocolos y Canales de Comunicación

*Define los canales a través de los cuales el sistema escucha y emite información.*

- **Canal Principal:** `Sistema de Input táctil de Android (gestos de toque, deslizamiento y selección sobre la interfaz de usuario compuesta con Jetpack Compose). El sistema opera exclusivamente en modo retrato (portrait). No existen canales de red, API REST, WebSockets ni CLI.`
- **Formato de Intercambio Base:** `UI Events + StateFlow. El ejecutante emite acciones discretas (Intent / UIEvent) desde la capa de presentación; el ViewModel las procesa y emite nuevo estado (UIState) como flujo reactivo hacia la capa de composición. El formato de persistencia interna es SQLite (Room). El formato de exportación/importación de datos es JSON con metadatos de versión.`
- **Canal Interno Nativo ↔ Web (HU-38):** `Único canal no-Compose del sistema. La pantalla del arbol (N1) aloja un WebView que renderiza el arbol en 3D desde un asset local empaquetado. La direccion nativo -> web usa WebView.evaluateJavascript e invoca window.tensionTree.setState(healthScore, stageCode) con exactamente dos parametros. La direccion web -> nativo usa un objeto @JavascriptInterface llamado TreeBridge con onReady() y onFailure(reason), y no transporta ningun dato de dominio. No es un canal de red: son dos motores dentro del mismo proceso sobre un archivo local, y la aplicacion no declara el permiso INTERNET.`
- **Autenticación y Autorización:** `Ninguna. La aplicación es de uso personal y opera en modo completamente local (100% offline). No existe autenticación de usuario, sesión de red, ni modelo de permisos de acceso a datos. El único permiso del sistema operativo requerido es almacenamiento externo (para backup/restore). En particular **no se declara el permiso `INTERNET`**, lo que hace imposible por sistema operativo que el WebView de N1 cargue contenido remoto.`

---

## 2. Catálogo de Triggers e Interacciones

*Por cada acción o evento que el sistema puede recibir, define el contrato exacto de entrada y salida. Organizado por flujo funcional.*

---

### 2.1. Módulo: `Flujo A — Onboarding`

---

#### `A1-T1`: Registrar Perfil del Ejecutante

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: toca el botón "Registrar" en la vista A1 (Registro de Perfil). Solo disponible al primer lanzamiento de la app sin perfil previo.`
- **Descripción:** El sistema valida los datos del formulario de perfil y, si son válidos, persiste el perfil del ejecutante junto con el primer registro de peso y el estado inicial de rotación. Navega a B1 (Home).

**Payload / Parámetros (Input):**

```json
{
  "weight_kg": "REAL > 0 // Obligatorio. Peso corporal inicial del ejecutante en kilogramos.",
  "height_m": "REAL > 0 // Obligatorio. Altura del ejecutante en metros."
}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `Perfil creado. Primer registro de peso creado. rotation_state inicializado con microcycle_position=1, microcycle_count=0. weekly_frequency por defecto = 6. Navegación automática a B1.`

```json
{
  "profile_id": 1,
  "weight_record_id": "INTEGER // ID del primer registro de peso creado",
  "navigation": "B1"
}
```

- **Estado de Error:** `Los campos inválidos se marcan con mensaje inline. El botón "Registrar" permanece deshabilitado. No se persiste ningún dato parcial.`

---

### 2.2. Módulo: `Flujo B — Inicio`

---

#### `B1-T1`: Iniciar Nueva Sesión

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: toca el botón "Iniciar Sesión" en la vista B1 (Home). Solo disponible si no hay sesión IN_PROGRESS existente y si el día de hoy tiene rutina resuelta.`
- **Descripción:** El sistema determina la rutina por el **día de la semana** — `week_day.routine_id` del día de hoy, sustituido por `daily_routine_override.routine_id` si existe una reasignación cuya fecha es hoy (`B1-T3`) —, resuelve su versión vigente, crea una nueva sesión con status `IN_PROGRESS`, crea una fila `session_exercise` por cada slot del plan de la rutina-versión asignada con el ejercicio primario de cada slot, y navega a E1.
- **Determinación sin propuesta:** si el día no tiene rutina asignada y no hay reasignación vigente, B1 presenta la tarjeta de **día de descanso** en lugar del botón de inicio, con la acción de reasignación como única vía para entrenar (`B1-T3`).
- **Día ya resuelto:** si existe una sesión cerrada con la fecha de hoy o el día está registrado en `day_skip`, B1 **no ofrece nada iniciable**. Presenta la sesión del siguiente día con rutina —saltando los de descanso— con el botón de inicio deshabilitado y la indicación de cuándo estará disponible. Ni el inicio, ni la reasignación temporal (`B1-T3`), ni la omisión (`B1-T5`) se ofrecen: es lo que impide ejecutar varias sesiones el mismo día. El preview (B2) aplica el mismo bloqueo.
- **Frontera con la rotación:** la reasignación se agota en la determinación. El inicio de sesión no distingue si la rutina vino del día o de la reasignación, y `rotation_state` no participa en esta resolución — su avance ocurre íntegramente en `E4-T1`.

**Payload / Parámetros (Input):**

```json
{}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `Nueva sesión creada. session.status = 'IN_PROGRESS'. session_exercise creados para cada slot del plan. Navegación a E1 con la sesión activa.`

```json
{
  "session_id": "INTEGER // ID de la sesión recién creada",
  "routine_version_id": "INTEGER // Determinado por week_day.routine_id del día de hoy, o por daily_routine_override si aplica",
  "week_day": "TEXT // Dominio cerrado WeekDay: día de hoy",
  "routine_name": "TEXT",
  "version_number": "INTEGER",
  "is_temporary_override": "INTEGER // 0 = relación permanente del día, 1 = reasignación temporal vigente",
  "navigation": "E1"
}
```

---

#### `B1-T2`: Reanudar Sesión Existente

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: toca el botón "Reanudar Sesión" en la vista B1. Solo visible si existe una sesión con status = 'IN_PROGRESS' (crash recovery).`
- **Descripción:** El sistema localiza la sesión activa existente y navega a E1 con su estado parcial intacto. No crea datos nuevos.

**Payload / Parámetros (Input):**

```json
{}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `Navegación a E1 con la sesión activa reanudada. Todos los datos previos (series registradas, ejercicios finalizados) están intactos.`

```json
{
  "session_id": "INTEGER // ID de la sesión activa existente",
  "navigation": "E1"
}
```

---

#### `B1-T3`: Reasignar Temporalmente la Rutina de Hoy

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: toca "Hacer otra rutina hoy" en la tarjeta de sesión propuesta de B1 o en B2 (Preview), o "Entrenar de todas formas" en la tarjeta de día de descanso. Abre un selector sobre la pantalla actual — no hay ruta nueva. Solo disponible si NO existe sesión con status = 'IN_PROGRESS'.`
- **Descripción:** El ejecutante elige una rutina distinta a la que su día tiene asignada y confirma. El sistema persiste la reasignación en `daily_routine_override` (fila única) con la fecha de hoy. La propuesta de B1 y B2 se recompone con la rutina elegida y su versión vigente; la relación permanente `week_day.routine_id` **no se modifica**.
- **Opciones ofrecidas:** toda rutina cuya versión vigente tenga al menos un ejercicio asignado, no solo las que tienen día. La rutina que ya correspondía a hoy se marca como *actual* y **no se excluye** — elegirla es válido y su comportamiento es idéntico a no reasignar.
- **Alcance temporal:** la reasignación aplica únicamente a ese día. No se borra al cerrar la sesión: deja de honrarse cuando su `date` no coincide con la fecha de hoy.

**Payload / Parámetros (Input):**

```json
{
  "routine_id": "INTEGER // Rutina elegida en el selector"
}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `daily_routine_override actualizado con date = hoy y la rutina elegida. La propuesta de B1/B2 se recompone. rotation_state NO se modifica. week_day NO se modifica.`

```json
{
  "week_day": "TEXT // Día de hoy — conserva su relación permanente intacta",
  "routine_id": "INTEGER // Rutina que se ejecutará hoy",
  "routine_version_id": "INTEGER // Versión vigente de la rutina reasignada",
  "is_temporary_override": 1,
  "navigation": "ninguna — se resuelve sobre la pantalla actual"
}
```

- **Estado de Error:** `ERR_REASSIGN_SESSION_ACTIVE` — se intenta reasignar con una sesión ya iniciada. La rutina queda fijada al iniciar la sesión.

---

#### `B1-T4`: Deshacer Reasignación Temporal

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: toca "Deshacer" en la tarjeta de sesión propuesta de B1 o en B2, visible solo cuando hay una reasignación vigente y no hay sesión iniciada.`
- **Descripción:** El sistema borra la fila de `daily_routine_override` y el día vuelve a proponer la rutina de su relación permanente. Es la contrapartida explícita de `B1-T3`; la reversión por cambio de día ocurre igualmente sin esta acción.

**Payload / Parámetros (Input):**

```json
{}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `daily_routine_override vacía. La propuesta de B1/B2 vuelve a week_day.routine_id del día de hoy. rotation_state NO se modifica.`

```json
{
  "week_day": "TEXT // Día de hoy",
  "routine_id": "INTEGER | null // Rutina permanente del día; null si es día sin rutina asignada",
  "is_temporary_override": 0,
  "navigation": "ninguna"
}
```

---

#### `B1-T5`: Omitir el Día

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: toca "Hoy no entreno" en B1. Se muestra mientras el día no esté resuelto, tanto en la tarjeta de sesión propuesta como en la de reanudar sesión.`
- **Descripción:** El ejecutante declara que hoy no entrena. El sistema registra la fecha en `day_skip` (fila única) y el día queda resuelto: B1 pasa a informar qué toca el siguiente día con rutina, sin permitir iniciarlo.
- **Es la única forma de cancelar el día.** Si hay una sesión `IN_PROGRESS` **sin series**, la acción la descarta: se abrió y no se entrenó nada, y dejarla viva bloquearía el inicio de las siguientes.
- **Se bloquea con la primera serie.** La acción se presenta **deshabilitada** —no ausente— en cuanto la sesión tiene al menos una fila en `exercise_set`, indicando que la salida es reanudar y cerrar como `INCOMPLETE`. A partir de ahí hubo entrenamiento real y cancelarlo lo borraría.
- **No crea sesión.** Cancelar un día es exactamente no haber entrenado: no aparece en el historial, no cuenta en `countSessionsInWeek` y no actualiza la última fecha de ejecución de ninguna rutina.
- **La rotación no se toca.** No hubo sesión, así que `rotation_state` no avanza y el conteo de microciclos no cambia.
- **Caducidad:** la omisión solo se honra el día de su fecha. Al cambiar el día deja de aplicar sin borrado programado, igual que la reasignación temporal.

**Payload / Parámetros (Input):**

```json
{}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `day_skip con date = hoy. La sesión IN_PROGRESS sin series, si la había, se borra. No se crea ninguna. rotation_state NO se modifica.`

```json
{
  "week_day": "TEXT // Día de hoy",
  "day_outcome": "SKIPPED",
  "upcoming_week_day": "TEXT // Siguiente día con rutina, saltando los de descanso",
  "upcoming_routine_name": "TEXT",
  "navigation": "ninguna"
}
```

- **Estado de Error:** `ERR_SKIP_SESSION_HAS_SETS` — se intenta cancelar el día con series ya registradas. Esa sesión se resuelve cerrándola.

---

#### `B1-T7`: Resolver la Sesión del Día Anterior (automático)

- **Tipo de Trigger (Entrada):** `Automático: al arrancar la aplicación y al cruzar la medianoche local con la aplicación abierta. Sin intervención del ejecutante.`
- **Descripción:** Una sesión `IN_PROGRESS` cuya `date` es anterior a hoy pertenece a un día que terminó y no puede continuarse; mientras siga viva tapa la propuesta del día nuevo con la tarjeta de reanudar. El sistema hace por el ejecutante lo que él habría hecho:
  - **Con al menos una serie registrada:** se ejecuta el protocolo completo de `E4-T1` y la sesión queda `INCOMPLETE`. Conserva su `date` original — el día que sí se entrenó —, de modo que la adherencia la cuenta donde corresponde y la rotación avanza como en cualquier cierre.
  - **Sin ninguna serie:** se borra. No hubo entrenamiento, así que no llega al historial, no cuenta como adherencia y la rotación no avanza.
- **El día no entrenado no deja registro.** Su ausencia de sesión ya es lo que leen el historial, la adherencia (`countSessionsInWeek`) y la alerta de inactividad (`ROUTINE_INACTIVITY`). No se escribe nada en `day_skip` para días pasados: esa tabla es de fila única y solo describe el día en curso.
- **Limitación declarada:** con la aplicación cerrada no se ejecuta nada. Android no ofrece un temporizador fiable en segundo plano para esto y no se añade uno: el barrido ocurre en cuanto la aplicación vuelve a abrirse, y el resultado observable es el mismo porque el ejecutante solo ve la aplicación cuando la abre.
- **El árbol de entrenamiento se recalcula después de este barrido, nunca antes** (`N1-T1`). El barrido cierra la sesión de ayer **conservando su `date` original**; recalcular primero leería una fecha de último entrenamiento desactualizada y marchitaría el árbol de alguien que sí entrenó. El orden es secuencial dentro de la misma corrutina, no una coincidencia entre dos observadores.

**Payload / Parámetros (Input):**

```json
{}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `Ninguna sesión IN_PROGRESS de un día anterior. B1 propone la sesión del día en curso.`

```json
{
  "resolved_session_id": "INTEGER | null // Sesión resuelta, o null si no había ninguna",
  "resolution": "TEXT | null // 'CLOSED_AS_INCOMPLETE' o 'DISCARDED'",
  "navigation": "ninguna"
}
```

- **Modo de fallo:** el barrido es *best-effort*. Si falla, la sesión sigue en curso y el ejecutante puede reanudarla y cerrarla a mano; no se interrumpe el arranque.

---

#### `B1-T6`: Deshacer la Omisión del Día

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: toca "Sí voy a entrenar" en la tarjeta del día resuelto de B1. Visible solo cuando el día se resolvió por omisión, no por haber entrenado.`
- **Descripción:** Borra la fila de `day_skip` y el día vuelve a proponer su sesión. No existe contrapartida para un día resuelto por entrenamiento: una sesión cerrada no se reabre.

**Payload / Parámetros (Input):**

```json
{}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `day_skip vacía. B1 vuelve a proponer la sesión del día.`

```json
{
  "week_day": "TEXT // Día de hoy",
  "day_outcome": null,
  "navigation": "ninguna"
}
```

---

#### `B1-T8`: Abrir el Árbol de Entrenamiento

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: toca la tarjeta "Tu árbol" de B1, ubicada debajo de la tarjeta de sesión del día.`
- **Descripción:** Navega a la pantalla dedicada del árbol (`N1`). La tarjeta **se compone siempre** — es la única de B1 sin condición de visibilidad, porque el árbol existe desde antes de la primera sesión, aunque sea como semilla — y refleja el estado actual mediante el ícono de su etapa teñido según la salud, más una línea de texto que cambia con el estado. La tarjeta es **nativa de forma permanente**: nunca renderiza contenido web, para no penalizar el arranque de B1 (RNF01).
- **Precondiciones:** Ninguna. Está disponible con sesión activa, con el día resuelto y en día de descanso.
- **Efecto sobre el estado del sistema:** Ninguno. La navegación no escribe nada; el recálculo lo dispara la pantalla de destino (`N1-T1`).

**Payload / Parámetros (Input):**

```json
{}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `Navegación a N1. Ruta nueva, sin pestaña propia en la barra de navegación inferior.`

```json
{
  "growth_stage": "TEXT // SEED | SPROUT | YOUNG | MATURE — gobierna la FORMA del ícono",
  "health_score": "INTEGER // 0-100 — gobierna el COLOR del ícono",
  "navigation": "N1"
}
```

---

### 2.3. Módulo: `Flujo C — Perfil del Ejecutante`

---

#### `C1-T1`: Actualizar Perfil del Ejecutante

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: toca el botón "Guardar" en la vista C1 (Perfil del Ejecutante). Solo disponible si hay cambios válidos respecto al perfil actual (dirty state).`
- **Descripción:** El sistema valida los campos modificados. Si el peso cambió, crea un nuevo registro en `weight_record`. Actualiza `profile` con los valores modificados.

**Payload / Parámetros (Input):**

```json
{
  "weight_kg": "REAL > 0 // Opcional. Nuevo peso corporal. Si difiere del actual, genera nuevo weight_record.",
  "height_m": "REAL > 0 // Opcional. Nueva altura."
}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `Perfil actualizado. Si peso cambió: nuevo weight_record creado con fecha actual. Retorno a C1 con datos actualizados. Botón "Guardar" vuelve a estado deshabilitado (no dirty).`

```json
{
  "profile_updated": true,
  "weight_record_created": "BOOLEAN // true si weight_kg cambió"
}
```

---

#### `C2-T1`: Consultar Historial de Peso Corporal

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: toca "Ver historial de peso" en C1. Transición de lectura.`
- **Descripción:** El sistema recupera todos los registros de `weight_record` ordenados cronológicamente de más reciente a más antiguo y los presenta en C2.

**Payload / Parámetros (Input):**

```json
{}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `Lista de registros de peso, ordenada descendente por fecha.`

```json
{
  "records": [
    {
      "id": "INTEGER",
      "weight_kg": "REAL",
      "date": "TEXT // ISO 8601",
      "is_initial_record": "BOOLEAN // true para el registro más antiguo"
    }
  ]
}
```

---

### 2.4. Módulo: `Flujo D — Catálogo (Diccionario y Plan)`

---

#### `D1-T1`: Filtrar Diccionario de Ejercicios

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: selecciona un valor en los dropdowns de filtro de la vista D1. El filtro se aplica en tiempo real al cambiar cualquier dropdown.`
- **Descripción:** El sistema consulta `exercise` con sus dos relaciones N:M —`exercise_muscle_zone` y `exercise_equipment`— aplicando los filtros activos. Devuelve la lista filtrada. El filtro por equipamiento coincide si **alguna** de las opciones que el ejercicio admite es la filtrada, no si es «la» suya: desde HU-39 un ejercicio declara una lista.

**Payload / Parámetros (Input):**

```json
{
  "equipment_type_id": "INTEGER | null // null = sin filtro de equipo ('Todos')",
  "muscle_zone_id": "INTEGER | null // null = sin filtro de zona ('Todos')"
}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `Lista de ejercicios que cumplen TODOS los filtros activos.`

```json
{
  "exercises": [
    {
      "id": "INTEGER",
      "name": "TEXT",
      "equipment_types": ["TEXT"] ,
      "muscle_zones": ["TEXT"],
      "is_custom": "BOOLEAN",
      "is_bodyweight": "BOOLEAN",
      "is_isometric": "BOOLEAN",
      "is_to_technical_failure": "BOOLEAN",
      "media_resource": "TEXT | null"
    }
  ],
  "total_count": "INTEGER // Total en diccionario (sin filtro)",
  "filtered_count": "INTEGER // Ejercicios que cumplen el filtro"
}
```

---

#### `D2-T1`: Consultar Detalle de Ejercicio

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: toca un ejercicio en D1, D4, E1 o F3 para ver su ficha completa.`
- **Descripción:** El sistema recupera los datos completos del ejercicio seleccionado incluyendo **todos** los implementos que admite, sus zonas musculares **con jerarquía** y la ruta de media visual.
- **Las zonas se presentan en dos bloques visiblemente distintos** (HU-41): *Zona principal* —la que ejecuta el movimiento— primero y destacada, y *Zonas secundarias* —las que asisten— después y en menor peso visual. Un ejercicio tiene al menos una principal y puede no tener ninguna secundaria; en ese caso el bloque muestra «Ninguna» en lugar de desaparecer, para que la ficha no cambie de forma según el ejercicio.
- **La jerarquía es editable desde la ficha**, con el mismo patrón que el equipamiento, la imagen y la dificultad: **persiste al instante, sin botón de guardar**. Un intento rechazado —quedarse sin principal, o poner una zona en los dos campos— **no escribe nada**, así que el campo vuelve a lo que había y el error aparece junto a él.

**Payload / Parámetros (Input):**

```json
{
  "exercise_id": "INTEGER // Obligatorio. ID del ejercicio a mostrar."
}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `Datos completos del ejercicio.`

```json
{
  "id": "INTEGER",
  "name": "TEXT",
  "equipment_types": ["TEXT"] ,
  "equipment_types_with_sets": ["INTEGER"] ,
  "muscle_zones": ["TEXT"],
  "is_custom": "BOOLEAN",
  "is_bodyweight": "BOOLEAN",
  "is_isometric": "BOOLEAN",
  "is_to_technical_failure": "BOOLEAN",
  "media_resource": "TEXT | null // Ruta asset o archivo. null = mostrar placeholder",
  "progression_difficulty": "TEXT ['LOW','MEDIUM','HIGH'] // Dificultad de progresión. Nunca null.",
  "effective_plateau_threshold": "INTEGER // Derivado, no persistido: techo(umbral base del perfil x multiplicador de la dificultad). Se muestra como 'Se considerará estancado tras N sesiones sin sumar repeticiones' (HU-53).",
  "body_weight_percent": "INTEGER // 0-100 (HU-49). Porcentaje del peso corporal que el ejercicio mueve. Nunca null."
}
```

> `equipment_types` son **todas** las opciones que el ejercicio admite, en el orden del catálogo, y `equipment_types_with_sets` los identificadores de las que ya tienen series registradas — las que la ficha marca con candado y no se pueden retirar (`D2-T3`).

> **HU-49 — «Peso corporal movido».** La ficha muestra el porcentaje en un campo numérico con sufijo **%** y botón **Guardar** — a diferencia de la dificultad, **no persiste al instante**: guardar reescribe el historial del ejercicio. Solo se acepta un **entero de 0 a 100** (CA-49.05): un valor fuera de rango, decimal o vacío muestra en línea «Introduce un número entero entre 0 y 100», deshabilita Guardar y no escribe nada. `UpdateExerciseBodyWeightPercentUseCase` valida y `ExerciseRepository.updateBodyWeightPercent` guarda y **reconstruye el 1RM de todos los pares del ejercicio** en una sola transacción (CA-49.08); el tonelaje no necesita nada, porque se calcula al leer. Al guardar aparece el snackbar «Peso corporal movido actualizado». El campo **no se muestra en ejercicios isométricos** (CA-49.07).

> **HU-46.** La ficha muestra la **categoría de movimiento** (Empuje / Jalón / Pierna) con un selector que persiste al instante, igual que la dificultad. Un ejercicio **sin** asignaciones en el plan cambia libremente (CA-46.14). Uno asignado —como puesto o como alternativa, en cualquier versión— a rutinas de otra categoría **no cambia**: `UpdateExerciseMovementCategoryUseCase` devuelve `ConflictsWithPlan(routineNames)` y la pantalla lo presenta en un diálogo que nombra esas rutinas. El selector vuelve solo, porque nada se escribió.

---

#### `D2-T2`: Editar Dificultad de Progresión del Ejercicio

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: selecciona una opción del selector segmentado de dificultad de progresión en D2.`
- **Descripción:** El sistema persiste `exercise.progression_difficulty` de inmediato, sin botón de guardado — mismo patrón que el cambio de imagen del ejercicio. El umbral efectivo mostrado en la ficha se recalcula en vivo. El contador acumulado de sesiones sin progresión **no** se reinicia: el cambio se aplica en la siguiente evaluación de progresión.

**Payload / Parámetros (Input):**

```json
{
  "exercise_id": "INTEGER // Obligatorio.",
  "progression_difficulty": "TEXT ['LOW','MEDIUM','HIGH'] // Obligatorio. Dominio cerrado."
}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `exercise.progression_difficulty actualizado. D2 refleja la opción seleccionada y el nuevo umbral efectivo.`

---

#### `D2-T3`: Editar Equipamiento Admitido del Ejercicio

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: marca o desmarca una casilla de la lista de equipamiento admitido en D2.`
- **Descripción:** El sistema persiste la relación `exercise_equipment` de inmediato, **sin botón de guardado** — mismo patrón que el cambio de imagen (`D2-T2`) y el de dificultad de progresión. Marcar añade la fila; desmarcar **valida antes de escribir** y, si el motivo lo impide, no escribe nada y la casilla vuelve a su sitio, porque el estado se deriva del flujo de Room y ese flujo no cambió.
- **Aplica igual** a los 39 ejercicios seed de pesas y a los creados por el ejecutante.

**Payload / Parámetros (Input):**

```json
{
  "exercise_id": "INTEGER // Obligatorio.",
  "equipment_type_id": "INTEGER // Obligatorio. FK válida a equipment_type.",
  "action": "TEXT ['ADD', 'REMOVE'] // Determinado por el estado de la casilla."
}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `exercise_equipment actualizado. D2 refleja la lista nueva, su contador y sus candados.`
- **Estado de Error (última opción):** `ERR_EQUIPMENT_REQUIRED. No se persiste. Mensaje inline al pie de la lista: el atributo es obligatorio y no admite lista vacía.`
- **Estado de Error (con historial):** `ERR_EQUIPMENT_HAS_SETS. No se persiste. Mensaje inline que nombra el implemento: existen series registradas con él, y una serie ya escrita no puede quedar apuntando a un equipamiento que el ejercicio dejó de admitir.`

> La comprobación de la última opción va **antes** que la del historial: con una sola opción el motivo es que quedaría vacía, y anunciar el historial cuando el problema es otro haría buscar donde no está.

---

#### `D5-T1`: Crear Ejercicio Personalizado

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: toca el botón "Crear" en D5 (Crear Ejercicio) con datos válidos.`
- **Descripción:** El sistema valida la unicidad de `name` —el nombre es único **por sí solo** desde HU-39: el implemento no forma parte de la identidad del ejercicio— y persiste el nuevo ejercicio con `is_custom = 1`. Crea las entradas correspondientes en `exercise_muscle_zone` y en `exercise_equipment`, en la misma transacción. Si se seleccionó imagen, la copia al almacenamiento interno.
- **El equipamiento se elige en una lista de casillas** con todos los tipos de equipamiento —los 35 del catálogo en su orden declarado y, después, los creados por el ejecutante en orden de creación (HU-52)—, con un contador de seleccionados al pie. Al final de la lista, la acción **«+ Nuevo implemento»** crea un implemento que no esté en ella (`D5-T2`). Se exige **al menos uno** para poder guardar, y el botón permanece deshabilitado mientras la selección esté vacía.
- **Las zonas musculares se eligen en dos campos separados** (HU-41): *Zonas principales*, obligatorio, y *Zonas secundarias*, opcional. Cada uno lista lo ya elegido como filas con acción de quitar, más un botón **«+ Añadir zona»** que abre un diálogo con las **33 zonas agrupadas por sus 14 grupos musculares**, en orden anatómico y con buscador. Son dos campos y no una lista única con marca porque **la obligatoriedad se lee donde se incumple**: el aviso de «al menos una principal» vive en el campo que lo exige, y con 33 zonas un error al pie del formulario quedaría lejos del sitio donde hay que arreglarlo.
- **Una zona no puede ser principal y secundaria a la vez.** El diálogo muestra las ya elegidas en el otro campo marcadas y no seleccionables —esconderlas dejaría al ejecutante buscando una zona que parece no existir— y la clave primaria de `exercise_muscle_zone` hace el estado contradictorio irrepresentable.
- El botón de guardar permanece **deshabilitado** mientras no haya al menos una zona principal.

**Payload / Parámetros (Input):**

```json
{
  "name": "TEXT // Obligatorio. No vacío. Único por sí solo en el catálogo.",
  "equipment_type_ids": ["INTEGER"] ,
  "primary_muscle_zone_ids": ["INTEGER"] // Obligatorio. Al menos una. Sin intersección con las secundarias.,
  "secondary_muscle_zone_ids": ["INTEGER"] // Opcional. Puede venir vacía.,
  "is_bodyweight": "BOOLEAN // Opcional. Default false.",
  "is_isometric": "BOOLEAN // Opcional. Default false. Si true, is_bodyweight debe ser true.",
  "is_to_technical_failure": "BOOLEAN // Opcional. Default false. Si true, is_bodyweight debe ser true. Mutuamente excluyente con is_isometric.",
  "progression_difficulty": "TEXT ['LOW','MEDIUM','HIGH'] // Opcional. Default 'MEDIUM', preseleccionado en el formulario.",
  "image_uri": "TEXT | null // Opcional. URI de galería del dispositivo. null = sin imagen."
}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `Ejercicio creado. Navegación de retorno a D1. El ejercicio aparece en el diccionario con badge 'Personalizado'.`

> **Invocable desde la sesión activa (HU-43).** `E1-T2` abre **este mismo formulario**, con los mismos campos y las mismas validaciones, pasándole la sesión de origen. Lo único que cambia es la etiqueta del botón —«Guardar y añadir»— y qué ocurre al guardar: el ejercicio queda en el Diccionario **y** añadido a la sesión, en un solo gesto.
>
> **El destino es asimétrico y deliberado:** el ejercicio **no entra al plan**, pero **sí queda en el Diccionario**, disponible para asignarlo más adelante si resulta que merece un puesto fijo. Permanece allí aunque la sesión se cierre, se abandone o el ejercicio se retire de ella — así un descubrimiento del día no se pierde. Por eso la creación y el añadido **no comparten transacción**: envolverlos produciría justo el resultado prohibido, un ejercicio creado que se desvanece si el añadido falla.

```json
{
  "exercise_id": "INTEGER // ID del ejercicio creado",
  "navigation": "D1"
}
```

- **Estado de Error (unicidad):** `ERR_EXERCISE_NAME_DUPLICATE. Snackbar con mensaje de error. No se persiste el ejercicio. El formulario permanece con los datos ingresados.`
- **Estado de Error (equipamiento vacío):** `ERR_EQUIPMENT_REQUIRED. Error inline en el campo de equipamiento. El botón de guardar permanece deshabilitado mientras la selección esté vacía.`

> `equipment_type_ids` es obligatorio y no vacío. Los identificadores repetidos se colapsan.

> **HU-46.** Nuevo campo **obligatorio** `movement_category` (Empuje / Jalón / Pierna), con selector segmentado de 48 dp **sin preselección** (CA-46.13). Guardar sin elegirla no persiste nada y muestra «Elige la categoría: Empuje, Jalón o Pierna». El botón no se deshabilita por la categoría, para que el mensaje llegue. **Invocado desde la sesión** (`E1-T2`, CA-46.11), la categoría llega **fijada y deshabilitada** con la línea «Categoría del día». `CreateAndAddExerciseToSessionUseCase` la toma de la sesión y no del formulario.

---

#### `D5-T2`: Crear Implemento desde el Formulario de Ejercicio

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: toca «+ Nuevo implemento» al final de la lista de casillas de equipamiento de D5, escribe el nombre en el diálogo «Nuevo implemento» y toca «Crear».`
- **Descripción (HU-52):** Sin un implemento genérico «Máquina», una máquina que no está en el catálogo se crea en el momento en lugar de registrar con un implemento equivocado. La acción **«+ Nuevo implemento»** va al final de la lista de casillas, con estilo de acción secundaria (área táctil ≥ 48 dp), y abre un diálogo con el título **«Nuevo implemento»**, un campo de texto **«Nombre del implemento»** y los botones **«Crear»** y **«Cancelar»**. El sistema valida el nombre en la capa Domain (`CreateEquipmentTypeUseCase` → `EquipmentNameValidator`) y persiste una fila nueva en `equipment_type` con el nombre **normalizado**: sin espacios al inicio ni al final y con los espacios repetidos reducidos a uno.
- **Solo existe en el formulario de creación de ejercicio** (D5, también cuando se abre desde la sesión activa con `E1-T2`, porque es el mismo formulario). La ficha del ejercicio (`D2-T3`) reutiliza la misma lista de casillas **sin** la acción, y ninguna otra pantalla la ofrece. Editar o eliminar implementos queda fuera del alcance.
- **Al crear**, el diálogo se cierra y el implemento aparece **al final de la lista, marcado** en el ejercicio que se está creando, sin tocar el resto de la selección; el ejecutante puede seguir marcando o desmarcando y guarda el ejercicio con las reglas de `D5-T1`. El implemento recibe el siguiente id autoincremental, así que en adelante se lista después de los 35 sembrados, en orden de creación, y queda disponible para cualquier ejercicio.
- **El implemento ya está persistido** cuando se cierra el diálogo: cancelar después la creación del ejercicio lo conserva. **«Cancelar» en el diálogo no crea nada** y deja la selección como estaba. Un segundo «Crear» mientras la creación está en curso se ignora (los botones se deshabilitan).
- **Comportamiento de carga:** como cualquier implemento sin comportamiento especial (`ExternalLoadRule`, ver `E2-T1`): pide carga externa en un ejercicio que no es de peso corporal y no habilita la captura en uno que sí lo es. Nunca adquiere el comportamiento de «Peso Corporal» ni de «Peso Añadido», porque la unicidad impide repetir esos nombres. Su historial, progresión, métricas y 1RM van por par ejercicio–implemento como los de cualquier otro, y el respaldo lo incluye y la restauración lo recupera con su nombre.

**Payload / Parámetros (Input):**

```json
{
  "name": "TEXT // Obligatorio. Se normaliza (trim y espacios repetidos reducidos a uno) antes de validar y guardar. Hasta 50 caracteres contados sobre el nombre normalizado. Único frente a todos los implementos, sembrados y creados, sin distinguir mayúsculas, tildes ni espacios sobrantes."
}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `Fila nueva en equipment_type con el nombre normalizado. El diálogo se cierra y la casilla nueva aparece al final de la lista de D5, marcada.`

```json
{
  "equipment_type_id": "INTEGER // Siguiente id autoincremental (36 en adelante)",
  "name": "TEXT // Nombre normalizado, tal como se guarda y se muestra"
}
```

- **Estado de Error (nombre vacío):** `ERR_EQUIPMENT_NAME_REQUIRED. No se persiste. Mensaje bajo el campo: «Escribe el nombre del implemento». El diálogo sigue abierto.`
- **Estado de Error (nombre largo):** `ERR_EQUIPMENT_NAME_TOO_LONG. El nombre normalizado supera 50 caracteres (con 50 exactos sí se crea). No se persiste. Mensaje bajo el campo: «El nombre no puede superar 50 caracteres». El diálogo sigue abierto.`
- **Estado de Error (nombre repetido):** `ERR_EQUIPMENT_NAME_DUPLICATE. Ya existe un implemento con el mismo nombre ignorando mayúsculas, tildes y espacios sobrantes ("maquina  contractor", "MÁQUINA CONTRACTOR" o " Máquina Contractor " frente a "Máquina Contractor"). No se persiste. Mensaje bajo el campo: «Ese implemento ya existe». El diálogo sigue abierto.`
- **Estado de Error (almacenamiento):** `No se persiste. Mensaje bajo el campo: «No se pudo crear el implemento. Inténtalo de nuevo.». El diálogo sigue abierto.`

> Los mensajes de error **desaparecen en cuanto el ejecutante edita el campo**. No se restringe crear un implemento con un nombre genérico: el ejecutante decide cómo lo nombra. El nombre se muestra según la regla de legibilidad de HU-28 (hasta 2 líneas antes de la elipsis) en el formulario, en la ficha del ejercicio, en el selector de implemento de la serie y en el historial.

---

#### `D3-T1`: Consultar Plan de Entrenamiento

> **Conteo de ejercicios:** la cifra que acompaña a cada versión cuenta **slots**, no asignaciones. Un slot dual son dos ejercicios que se alternan y **un** ejercicio de la sesión: o se hace uno o se hace el otro. Es la misma unidad que usan el preview de sesión y la creación de `session_exercise` al iniciar.


- **Tipo de Trigger (Entrada):** `Evento de sistema: carga de la vista D3 (Plan de Entrenamiento) al acceder desde la pestaña "Plan".`
- **Descripción:** El sistema recupera todas las rutinas con sus versiones y el conteo de ejercicios por versión, ordenadas por `sort_order`.

**Payload / Parámetros (Input):**

```json
{}
```

**Respuesta / Salida (Output Esperado):**

```json
{
  "routines": [
    {
      "id": "INTEGER",
      "name": "TEXT",
      "sort_order": "INTEGER",
      "versions": [
        {
          "routine_version_id": "INTEGER",
          "version_number": "INTEGER",
          "exercise_count": "INTEGER"
        }
      ]
    }
  ]
}
```

> **HU-46.** Cada rutina muestra su **categoría** como etiqueta, independiente de su nombre libre (CA-46.09). En el plan por defecto: Rutinas 1 y 4 → Empuje, 2 y 5 → Jalón, 3 y 6 → Pierna.

---

#### `D4-T1`: Consultar Detalle de Versión del Plan

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: selecciona una rutina-versión en D3.`
- **Descripción:** El sistema recupera los ejercicios asignados a la `routine_version_id` seleccionada, agrupados por `slot` y ordenados por `sort_order`.

**Payload / Parámetros (Input):**

```json
{
  "routine_version_id": "INTEGER // Obligatorio."
}
```

**Respuesta / Salida (Output Esperado):**

```json
{
  "routine_name": "TEXT",
  "version_number": "INTEGER",
  "slots": [
    {
      "slot": "INTEGER",
      "sort_order": "INTEGER",
      "sets": "INTEGER",
      "reps": "TEXT // '8-12', 'TO_TECHNICAL_FAILURE' o '30-45_SEC'",
      "exercises": [
        {
          "exercise_id": "INTEGER",
          "name": "TEXT",
          "equipment_type": "TEXT",
          "muscle_zones": ["TEXT"],
          "is_bodyweight": "BOOLEAN",
          "is_isometric": "BOOLEAN",
          "is_to_technical_failure": "BOOLEAN"
        }
      ]
    }
  ]
}
```

> **HU-46.** La cabecera muestra la categoría de la rutina. Los selectores de **asignar ejercicio** y de **alternativa de un puesto** solo ofrecen ejercicios de esa categoría: `ExerciseDao.getNotInVersion` filtra por la categoría de la rutina de la versión. `AssignExerciseToVersionUseCase` y `AddAlternativeToSlotUseCase` **rechazan** cualquier asignación de otra categoría que llegue por la ruta de datos (CA-46.12).

---

#### `D4-T2`: Desasignar Ejercicio (Slot) del Plan

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: toca el ícono de eliminar en una fila de ejercicio en D4. Requiere confirmación. Solo disponible si no hay sesión activa de esa versión.`
- **Descripción:** El sistema elimina todas las entradas de `plan_assignment` que pertenecen al mismo `slot` en la `routine_version_id`. No elimina el ejercicio del diccionario ni afecta su historial.

**Payload / Parámetros (Input):**

```json
{
  "routine_version_id": "INTEGER",
  "slot": "INTEGER // Todas las alternativas del slot se eliminan."
}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `Slot eliminado. Vista D4 actualizada sin el slot.`

---

#### `D4-T3`: Ajustar la Bicicleta de una Rutina (HU-57)

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: menú ⋮ de la bicicleta en D4, o la bicicleta en la hoja de asignar. Disponible también con una sesión en curso de esa versión: la sesión conserva la bicicleta con la que empezó (CA-57.14).`
- **Qué muestra la tarjeta:** el tiempo con «Tiempo propio» o «Tiempo automático». Si la rutina espera el ritmo completo, solo «Desde ritmo completo».
- **Editar tiempo:** de 5 a 60 min en pasos de 5. Se usa desde la siguiente sesión y ningún cambio de etapa lo altera (CA-57.01, CA-57.02). En la Rutina 2 la bicicleta queda disponible aunque siga la adaptación (CA-57.03).
- **Volver al tiempo automático:** solo si la bicicleta es del plan por defecto y tiene tiempo propio (CA-57.04).
- **Asignar:** la hoja de asignar ofrece la bicicleta al final, en rutinas de cualquier categoría y solo si la rutina no tiene una. Queda con 15 min como tiempo propio, Zona 2 y no opcional, sin pedir series ni implemento (CA-57.05, CA-57.11). La hoja de alternativas nunca la ofrece (CA-57.12).
- **Retirar:** pide confirmación y conserva los registros anteriores. Si se vuelve a asignar, no recupera el tiempo automático (CA-57.07).
- **Estado de Error:** `Snackbar «No se pudo cambiar la bicicleta. Inténtalo de nuevo.»`

---

#### `D6-T1a`: Editar el Equipamiento Sugerido de una Asignación

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: toca el renglón del implemento sugerido de una asignación en D4 y confirma otro en el diálogo.`
- **Descripción:** El sistema fija `plan_assignment.suggested_equipment_type_id` (HU-41). El selector ofrece **solo los implementos que el ejercicio admite**, resueltos al abrir el diálogo y no al pintar la lista: el ejercicio pudo ganar o perder opciones desde entonces. La capa Domain vuelve a comprobarlo antes de escribir.
- **No se propaga al puesto**, a diferencia de series y repeticiones: las alternativas de un puesto dual comparten prescripción pero no implemento, porque son ejercicios distintos con opciones distintas. Cada uno se edita por separado desde su propio renglón.

**Payload / Parámetros (Input):**

```json
{
  "routine_version_id": "INTEGER // Obligatorio.",
  "exercise_id": "INTEGER // Obligatorio.",
  "equipment_type_id": "INTEGER // Obligatorio. Debe pertenecer a exercise_equipment del ejercicio."
}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `Sugerencia actualizada. D4 repinta el renglón.`
- **Estado de Error:** `ERR_SUGGESTION_NOT_ADMITTED` — el implemento no está entre los que el ejercicio admite. No se escribe nada.

---

#### `D6-T1`: Crear o Editar Rutina

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: toca el botón de guardar en D6 (Crear/Editar Rutina).`
- **Descripción:** Para creación: persiste nueva `routine` con `sort_order = MAX(sort_order) + 1` y crea una `routine_version` con `version_number = 1` y su `routine_current_version` inicial. Para edición: actualiza `routine.name`.

**Payload / Parámetros (Input):**

```json
{
  "routine_id": "INTEGER | null // null = crear nueva. ID válido = editar existente.",
  "name": "TEXT // Obligatorio. Max 50 caracteres. UNIQUE."
}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito (creación):** `Rutina creada con versión 1. routine_current_version inicializada con current_version_number=1. Retorno a D3.`
- **Estado de Éxito (edición):** `Nombre actualizado. Retorno a D3.`

> **HU-46.** Crear y editar rutina incluyen la **categoría obligatoria**, sin preselección al crear (CA-46.13). Cambiar la categoría de una rutina con ejercicios asignados de otra categoría **se impide**: `UpdateRoutineMovementCategoryUseCase` devuelve los nombres de esos ejercicios y el diálogo los muestra bajo el selector (CA-46.14). La categoría se comprueba **antes** que el nombre, así que un conflicto no deja un renombrado a medias.

---

#### `D6-T2`: Asignar Días de la Semana a una Rutina

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: toca el control de días en la fila de una rutina, dentro de la gestión del plan (D6). Abre un selector múltiple de los 7 días sobre la pantalla actual.`
- **Descripción:** El ejecutante marca los días que ejecutan esa rutina y confirma. El sistema fija `week_day.routine_id` de cada día seleccionado a esa rutina, y libera los días que la rutina tenía y ya no están marcados. Es la edición **permanente** de la relación, distinta de la reasignación temporal de una sesión (`B1-T3`).
- **Cardinalidad:** una rutina puede ocupar **varios días**; un día ocupa **una sola rutina**. Marcar un día que pertenece a otra rutina lo **mueve**: aquella rutina lo pierde. El selector lo advierte antes de confirmar.
- **Días liberados:** un día que deja de tener rutina queda de descanso y así se presenta en el plan y en el inicio.

**Payload / Parámetros (Input):**

```json
{
  "routine_id": "INTEGER // Rutina cuyos días se están fijando",
  "week_days": "TEXT[] // Dominio cerrado WeekDay. Vacío deja la rutina sin días"
}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `week_day actualizado en una transacción. Los días marcados apuntan a la rutina; los que la rutina tenía y no fueron marcados quedan en NULL. rotation_state NO se modifica. daily_routine_override NO se modifica.`

```json
{
  "routine_id": "INTEGER",
  "week_days": "TEXT[] // Días que ejecutan la rutina tras el cambio",
  "released_week_days": "TEXT[] // Días que quedaron de descanso",
  "navigation": "ninguna — se resuelve sobre la pantalla actual"
}
```

---

### 2.5. Módulo: `Flujo E — Sesión Activa`

---

#### `E1-T1`: Intercambiar Alternativa de Ejercicio (Swap)

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: toca el ícono de intercambio (⇄) en un ejercicio con estado 'No Iniciado' que tiene múltiples alternativas en su slot. Despliega bottom sheet con las alternativas disponibles.`
- **Descripción:** El sistema actualiza `session_exercise.exercise_id` al ejercicio alternativo seleccionado. La fila no conserva rastro del ejercicio anterior: la alternativa no es una desviación del plan, es una de sus opciones declaradas. Solo posible con 0 series registradas. Desde HU-34 es el **único** mecanismo de cambio de ejercicio durante la sesión.

**Payload / Parámetros (Input):**

```json
{
  "session_exercise_id": "INTEGER",
  "new_exercise_id": "INTEGER // Obligatorio. Debe pertenecer al mismo slot en plan_assignment."
}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `session_exercise.exercise_id actualizado. Vista E1 refleja el nuevo ejercicio seleccionado. La carga objetivo se recalcula para el nuevo ejercicio.`

> **HU-43 no lo sustituye.** El ajuste de la sesión —`E1-T2` y `E1-T3`— resuelve una necesidad distinta: entrenar algo que el plan no trajo. El intercambio de alternativa sigue siendo el único mecanismo para cambiar **dentro de un puesto**, y solo los ejercicios del plan tienen puesto. Un ejercicio añadido queda fuera de esa estructura y por tanto **no ofrece este trigger**.

---

#### `E1-T2`: Añadir Ejercicio a la Sesión

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: toca «+ Añadir ejercicio» al final de la lista de E1 y elige un ejercicio del Diccionario, o crea uno nuevo con D5-T1 desde la misma hoja.`
- **Descripción:** El sistema inserta un `session_exercise` con `is_extra = 1` en la sesión en curso. El ejercicio entra **al final** de la lista y **sin puesto**: queda fuera de la estructura de `slot` y, en consecuencia, sin alternativas intercambiables. No lo elige el ejecutante — es lo que implica no venir del plan.

  **El ajuste es temporal.** El plan por defecto no se modifica en ningún punto de esta cadena: ni la composición, ni el orden, ni los puestos, ni las alternativas. La siguiente sesión de esa misma rutina vuelve a proponer su composición original.

  **Prescripción por defecto: 3 series de 8 a 12 repeticiones**, por el enfoque de hipertrofia del sistema, y la misma para un ejercicio del Diccionario y para uno creado en el momento. El rango se ajusta al modo del ejercicio con la misma regla que el plan: los isométricos en segundos (`30-45_SEC`) y los de fallo técnico sin límite superior (`TO_TECHNICAL_FAILURE`). Se **persiste** en `session_exercise.prescribed_sets` y `prescribed_reps` en lugar de derivarse en cada consulta, de modo que la regla decide una vez y la fila queda diciendo con qué se comprometió el ejecutante.

  **Un ejercicio que ya está en la sesión no se puede añadir otra vez.** Entrenar el mismo movimiento con otro implemento se resuelve con el selector de equipamiento de `E2-T1`, no duplicando el ejercicio. La hoja de selección los muestra **atenuados y etiquetados**, no ocultos: esconderlos dejaría buscando algo que sí existe.

  **Reponer es añadir.** No hay trigger de reposición: un ejercicio retirado vuelve por este mismo camino, eligiéndolo del Diccionario, y vuelve **al final de la lista y con la prescripción por defecto**, no a su puesto ni a la prescripción que el plan le daba.

- **Precondición:** la sesión está `IN_PROGRESS`. Después de cerrarla la acción no existe.

**Payload / Parámetros (Input):**

```json
{
  "session_id": "INTEGER",
  "exercise_id": "INTEGER // Obligatorio. No puede estar ya en la sesión."
}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `session_exercise creado con is_extra = 1. E1 lo muestra al final de la lista, con su marca de añadido, sin número de puesto y sin ícono de intercambio. El presupuesto de retiro sube en uno.`
- **Estados de Error:** `ERR_EXERCISE_ALREADY_IN_SESSION`, `ERR_SESSION_NOT_IN_PROGRESS`.

> **HU-46.** El listado y la búsqueda muestran **solo** los ejercicios de la **categoría del día**, que es la de la rutina de la sesión, también cuando esa rutina llegó por una reasignación temporal (CA-46.09, CA-46.10). La hoja dice «Solo ejercicios de {categoría}», y su estado vacío, «Ningún ejercicio de {categoría} coincide.». Se conservan las reglas de HU-43. `addExerciseToSession` rechaza otra categoría dentro de su transacción. La cabecera de `E1` lleva la etiqueta de la categoría.

> **HU-54 — peso e indicación de cada ejercicio en `E1` y en el preview `B2` (CA-54.01, CA-54.07).** Cada ejercicio muestra **el último peso registrado** con el par que el formulario de serie preseleccionaría —último implemento de la sesión, sugerido por el plan, último usado o primera opción—, que es exactamente el que el formulario precarga: la lista, el preview y el formulario nunca muestran pesos distintos. Ya no se muestra el mayor peso propuesto entre implementos. Debajo, en su propia línea, la indicación **de ese mismo par**: «▲ Es momento de subir el peso — tú eliges cuánto» (o «▲ Es momento de agregar lastre — tú eliges cuánto» sin carga externa) mientras la subida esté pendiente y sin cumplir en la sesión en curso, o «· consolidando 1 de 2». Ningún peso sugerido ni incremento: desaparecen «▼ bajar peso» y «▲ subida». La indicación se retira de la lista y del preview en cuanto se guarda la primera serie que la cumple. Isométricos, al fallo y pares que no pueden ganar una subida (peso corporal sin «Peso Añadido», Máquina de Dominadas Asistidas) no llevan indicación.

---

#### `E1-T3`: Retirar Ejercicio de la Sesión

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: abre el menú contextual (⋮) de un ejercicio en E1 y toca «Retirar de la sesión». Confirma en el diálogo.`
- **Descripción:** El sistema **borra** la fila de `session_exercise`. Con 0 series no hay nada inmutable que destruir, y el borrado saca al ejercicio de golpe del cierre, de la clasificación, del tonelaje y del historial. Si el ejercicio lo trajo el plan, el retiro queda registrado en `session_withdrawal` **antes** del borrado y en la misma transacción; si era un añadido, quitarlo es *deshacer* y no deja constancia.

  **Presupuesto — uno entra, uno puede salir (CA-43.04):** se pueden retirar tantos ejercicios del plan como ejercicios se hayan añadido. Sin ningún añadido no se puede retirar nada, y la acción se presenta **deshabilitada con su causa**.

  **Invariante (CA-43.05):** el número de añadidos **nunca** queda por debajo del de retirados. De ahí que deshacer un añadido exija reponer primero el ejercicio que su incorporación permitió retirar, y que el mensaje lo **nombre**. El nombre siempre existe: el veredicto negativo implica que queda al menos un retiro sin reponer.

  **Nada con series registradas se retira (CA-43.06),** ni del plan ni añadido, y por la misma razón: la serie es inmutable y fuente de verdad histórica, así que retirar el ejercicio implicaría borrar registros. La causa de las series se evalúa **antes** que la del presupuesto — es la única que no se levanta añadiendo nada.

- **Precondición:** la sesión está `IN_PROGRESS` y el ejercicio tiene 0 series.
- **Presentación:** la acción se muestra siempre; cuando no se puede ejecutar aparece deshabilitada con la causa como línea de apoyo. Decirlo antes de tocar es lo que convierte la restricción en explicación.

**Payload / Parámetros (Input):**

```json
{
  "session_exercise_id": "INTEGER"
}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `Fila de session_exercise eliminada. Si era del plan, session_withdrawal registra el retiro. E1 refleja la lista sin el ejercicio y recalcula el presupuesto.`
- **Estados de Error:** `ERR_WITHDRAW_HAS_SETS`, `ERR_WITHDRAW_BUDGET_EXHAUSTED`, `ERR_WITHDRAW_BREAKS_INVARIANT`, `ERR_SESSION_NOT_IN_PROGRESS`.

---

#### `E1-T4`: Corregir la Última Serie Registrada (HU-47)

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: toca «✎ Corregir» bajo el nombre del ejercicio en E1.`
- **Descripción:** Abre `E2` en **modo corrección** (`E2-T2`) sobre la serie más recientemente registrada de la sesión. La acción es una sub-acción de la tarjeta, no una entrada del menú (⋮): la corrección es para el error que se nota **en ese momento** y tiene que verse sin buscarla.

  **La ventana es una sola y global.** Solo la tarjeta del ejercicio que posee la **última serie registrada de toda la sesión** muestra la acción. Nunca aparece en dos tarjetas a la vez (CA-47.07). Al registrar cualquier serie —del mismo ejercicio o de otro— la acción se mueve a ese ejercicio y la serie anterior queda inmutable para siempre (CA-47.02).

  **La ventana se deriva, no se guarda.** Es la fila de `exercise_set` con el `id` más alto entre las de la sesión, y solo mientras la sesión está `IN_PROGRESS`. Por eso sobrevive a un cierre inesperado de la aplicación (CA-47.10) y desaparece al cerrar la sesión (CA-47.08).

  Fuera de la ventana **no hay mensaje de "no se puede"**: la acción simplemente no existe.

- **Precondición:** la sesión está `IN_PROGRESS` y el ejercicio posee la última serie registrada de la sesión.

---

#### `E1-T5`: Bicicleta y Cuenta Regresiva (HU-55, HU-56, HU-57)

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: toca la tarjeta de la bicicleta en E1, o la notificación de la cuenta en marcha. Navega a cardio-countdown/{sessionId}.`
- **Descripción:** La tarjeta va **siempre al final** de los ejercicios, con su tiempo, su tipo y «Opcional» si aplica, y sin series, repeticiones, peso ni RIR. El avance de la sesión cuenta solo las pesas. No se bloquea hacerla antes. En el preview (`B2`) la misma tarjeta es de solo lectura; en el plan (`D4`) se edita (`D4-T3`).
- **Iniciar:** pide el permiso de notificaciones si falta (Android 13 o superior) y arranca la cuenta **sea cual sea la respuesta**. Sin notificaciones, lo informa una única vez.
- **Etapas (HU-56):** el tiempo lo fijan las sesiones de bicicleta completadas, no las semanas: adaptación de 0 a 5, ritmo completo desde 6 e intervalos en la Rutina 1 desde 10. Suma una sesión cerrada cuya bicicleta no es opcional y llegó al tiempo previsto. En adaptación la pantalla muestra «Adaptación: 3 de 6». La sesión copia los tiempos al iniciar y los conserva.
- **Rutina 2 en adaptación (HU-56):** el plan (`D4`) muestra la bicicleta con «Desde ritmo completo»; el preview y la sesión no la incluyen.
- **Añadirla solo hoy (HU-57):** si la sesión no tiene bicicleta, la hoja de añadir (`E1-T2`) la ofrece al final con la etiqueta «Cardio», sea cual sea la categoría del día. Queda con 15 min, Zona 2 y «Solo hoy»; el plan no cambia, no suma para el aumento y no habilita retirar pesas. El menú de la tarjeta permite **Quitar**; con la cuenta en marcha o con tiempo registrado aparece deshabilitado con su causa.
- **Tiempo propio (HU-57):** la sesión no ofrece intervalos. Suma igual que el tiempo automático si la bicicleta no es opcional.
- **Elegir intervalos (HU-56):** antes de iniciar, si la sesión los ofrece, un selector permite **Zona 2 (20 min)**, preseleccionada, o **Intervalos (17 min)**. Con la cuenta en marcha desaparece. Si la cuenta se detiene antes de 1:00, vuelve con Zona 2.
- **Intervalos en marcha (HU-56):** 3:00 suaves, 8 rondas de 0:30 rápidos y 1:00 muy lentos, y 2:00 suaves. La pantalla muestra la fase, su tiempo restante, «Ronda 3 de 8» y el total restante. Cada cambio suena y vibra una vez, también con el teléfono bloqueado; el final, tres. La notificación muestra la fase y el tiempo total restante.
- **Detener, desde 1:00:** pregunta «¿Terminar con 10:00?» y la cuenta sigue mientras decide. **Guardar** registra el tiempo que llevaba al pulsar Detener; **Seguir pedaleando** no cambia nada. Si la cuenta llega a 00:00 con la pregunta abierta, la pregunta se cierra y se guarda el tiempo completo.
- **Detener, antes de 1:00:** no guarda nada y la bicicleta queda disponible para iniciarla de nuevo.
- **Al llegar a 00:00:** suena, vibra, guarda el tiempo completo y queda terminada, también con el teléfono bloqueado.
- **Al reabrir la aplicación:** la cuenta aparece con el tiempo correcto; si ya se cumplió, terminada; si el teléfono se reinició, disponible para empezar de nuevo.
- **Cerrar la sesión con la cuenta en marcha:** antes del diálogo de cierre pide **Guardar 6:00** o **Seguir pedaleando**; con menos de un minuto, **Cerrar sin guardar la bicicleta** o **Seguir pedaleando**. Sin series de pesas el cierre sigue deshabilitado, como siempre.
- **«Hoy no entreno» (`B1-T5`) con bicicleta registrada o en marcha:** avisa «Perderás 10:00 de bicicleta: sin una serie de pesas la sesión no se guarda», con **Descartar** y **Volver a la sesión**. Una sesión sin series que queda abierta hasta otro día se descarta con sus minutos, sin aviso.
- **Resumen e historial:** bloque «Cardio» aparte de las pesas, «Zona 2: 10:00 de 15:00» o «Intervalos: 17:00 de 17:00». Si no se hizo, no aparece. El resumen de la sesión que alcanza una etapa añade «Pasas a ritmo completo» o «Ya puedes elegir intervalos en la Rutina 1» (HU-56); este último, solo si el plan vigente los ofrece: no aparece si la Rutina 1 tiene tiempo propio o no tiene bicicleta (CA-57.09).
- **Estado de Error:** `La sesión ya no está en curso: la cuenta no arranca y un Snackbar lo indica.`

---

#### `E2-T1`: Registrar Serie de Ejercicio

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: completa el formulario E2 (Registro de Serie) y toca el botón de confirmar.`
- **Descripción:** El sistema valida los datos y persiste un nuevo `exercise_set`. Asigna automáticamente `set_number = COUNT(series previas del ejercicio en la sesión) + 1`. Si es la primera serie **del par `(ejercicio, equipamiento)`**, crea su `exercise_progression` si no existe: un ejercicio entrenado con tres implementos mantiene tres estados de progresión independientes (CA-40.01).

  El **valor precargado** en el campo de peso es **el último peso registrado** con el par `(ejercicio, equipamiento)` (HU-54, CA-54.07): (1) el peso de la serie anterior **del mismo par** en la sesión actual, (2) el peso de la última serie **del mismo par** en su sesión cerrada más reciente, (3) campo vacío (`PrefilledLoadRule`). Hasta HU-54 una carga prescrita por el motor iba primero; desde entonces el sistema **no calcula ni guarda un peso propuesto mayor que el último registrado** (CA-54.02). Tras una primera serie por debajo de 8, el formulario de la segunda se abre con el peso de la primera, listo para bajarlo. La memoria se resuelve sobre el **ejercicio efectivamente ejecutado** (`session_exercise.exercise_id`). El valor precargado es siempre editable.

  **Al cambiar de implemento en el selector, el peso precargado y la unidad se recalculan para el par nuevo.** Si el par no tiene historial, el campo queda **vacío**: nunca se hereda el peso de otro equipamiento, porque es el peso de otra cosa. El recálculo se cancela en cuanto el ejecutante toca el campo — una sugerencia que llega tarde y pisa lo ya tecleado impondría en vez de sugerir.

  La sesión anterior de un par es la sesión cerrada más reciente **en la que ese par se entrenó**, no la última sesión del ejercicio: una sesión hecha solo con polea no es la sesión anterior del par mancuerna, y tratarla como tal dejaría a la mancuerna sin término de comparación.

  El formulario E2 ofrece un **selector de unidad de captura** (`Kg` / `Lb`) junto al campo de peso, más controles de incremento y decremento cuyo paso depende de la unidad activa (0.5 Kg en kilogramos, 1 lb en libras). El selector se preselecciona con la unidad de la última serie registrada **del mismo par** —la unidad es la etiqueta de la máquina, y dos implementos son dos máquinas— y se oculta cuando no hay carga externa que capturar. La conversión a kilogramos ocurre en la capa de presentación antes de invocar el trigger: `weight_kg` llega **siempre en la unidad canónica**.

  El formulario ofrece además un **selector de equipamiento**, situado sobre el campo de peso porque lo gobierna. Está limitado a los implementos que el ejercicio admite (`exercise_equipment`) y **desde HU-41 su preselección sigue tres niveles**, en orden: (1) el implemento de la última serie registrada **de este ejercicio en esta sesión** —el último cambio manda—, (2) el **equipamiento sugerido por el plan** para ese puesto, si el ejercicio tiene asignación en la versión de rutina de la sesión y la sugerencia sigue admitida, y (3) CA-39.04 sin cambios: el último implemento usado en cualquier sesión y, si nunca se usó, la primera opción admitida. Cada nivel comprueba que el candidato **siga admitido**, o el selector nacería con un valor que no está entre sus opciones.

  **Un rótulo bajo el selector dice de dónde viene la preselección**: *sugerido por el plan* en el nivel 2 y *último implemento usado* en el 1 y el 3. En el nivel 3 con la primera opción admitida no hay rótulo: es el estado más común de un ejercicio nuevo y no hay nada que explicar. El rótulo **desaparece en cuanto el ejecutante elige a mano**: a partir de ahí el implemento es suyo y un aviso que siguiera diciendo «sugerido por el plan» sería falso. La sugerencia sugiere, no impone. Cuando el ejercicio admite **una sola** opción se presenta resuelto, como etiqueta y sin interacción: un control que se puede tocar para no elegir nada informa menos que un texto. El equipamiento es **obligatorio** y dos series del mismo ejercicio en la misma sesión pueden llevar implementos distintos. La serie sigue siendo inmutable tras su creación —con la única excepción acotada de `E2-T2`, la última serie de la sesión en curso— y el equipamiento registrado no se corrige nunca, tampoco ahí.

  **Efecto colateral persistido, sin nada visible (HU-42).** Si la serie es la **de referencia** —exactamente 10 repeticiones, RIR exactamente 1, sobre carga externa y con peso mayor que 0—, el sistema calcula `1RM = Peso / [1.0278 − (0.0278 × Reps)]`, que a 10 repeticiones equivale a `Peso × 1.3337`, y lo persiste en `exercise_one_rm` para el **par** de la serie, **solo si supera el valor guardado**. El cálculo corre **dentro de la misma transacción** que inserta la serie, y no como un paso posterior best-effort al modo del árbol (`N1-T1`): el 1RM es un récord acumulado que no se puede reconstruir —no hay retro-cálculo y el respaldo lo restaura sin recalcularlo—, así que una escritura perdida sería un máximo perdido para siempre. E2 **no cambia**: no se avisa, no se navega y no se muestra el resultado; el ejecutante lo consulta en `O1` cuando quiere. Nada de lo que este trigger decide depende del 1RM, que se escribe y no se lee.

  **Desde HU-49 el 1RM es de carga real y se reconstruye** (CA-49.02). Si la serie tiene 10 repeticiones y RIR 1, el sistema reconstruye el récord del par desde todas sus series de referencia (`OneRmRecordWriter`): carga real = carga externa persistida + peso corporal vigente en la fecha de la sesión × porcentaje del ejercicio, si el implemento suma peso corporal. Califica si la carga real es mayor que 0 y el implemento captura carga externa o suma peso corporal: `Peso Corporal` y `Barra Fija` producen 1RM, `Peso Añadido` cuenta cuerpo + lastre, la dominada asistida en `Máquina de Dominadas Asistidas` sigue sin 1RM (CA-49.07). El récord guarda la **fecha** de la sesión que lo alcanzó (`achieved_on`; en empate, la más antigua). **La serie persiste la carga externa tecleada, y la carga precargada sigue siendo externa** (CA-49.09).

  **El implemento decide si hay carga externa que capturar** (`ExternalLoadRule`), y lo decide él y no solo la marca del ejercicio: `Peso Corporal` registra 0 en cualquier ejercicio; `Peso Añadido` es lo único que habilita la captura sobre un ejercicio de peso corporal, y exige un valor **estrictamente mayor que 0** porque representa exclusivamente la carga externa; sobre un ejercicio de peso corporal, `Barra Fija` —la dominada estricta— y `Máquina de Dominadas Asistidas` —la asistida (HU-52; antes, la `Máquina` genérica), cuya carga es un contrapeso que **resta** esfuerzo y que registrado como peso invertiría el significado del dato— registran 0. Sobre cualquier otro ejercicio, una máquina sí es carga. Un implemento creado por el ejecutante (`D5-T2`) se comporta igual que cualquier implemento sin comportamiento especial: pide carga fuera del peso corporal y no la habilita dentro. Cuando la captura está deshabilitada, el campo de peso permanece visible y bloqueado en 0 y el selector de unidad se oculta.

**Payload / Parámetros (Input):**

```json
{
  "session_exercise_id": "INTEGER // Obligatorio.",
  "weight_kg": "REAL [0, 500] // Obligatorio. Valor canónico en kilogramos, ya convertido desde capture_unit. 0 para ejercicios de peso corporal e isométricos.",
  "reps": "INTEGER >= 1 // Obligatorio. Para isométricos: segundos sostenidos.",
  "rir": "INTEGER [0, 1, 2] // Obligatorio. Reserva de esfuerzo percibida.",
  "capture_unit": "TEXT ['KG', 'LB'] // Obligatorio. Unidad en la que el ejecutante capturó el valor. Se persiste para preseleccionar el selector y mostrarla en el detalle de la serie. Se fuerza a 'KG' cuando no hay carga externa.",
  "equipment_type_id": "INTEGER // Obligatorio. FK válida a equipment_type y presente en exercise_equipment del ejercicio. Sin valor por defecto: es el dato que la serie existe para registrar."
}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `exercise_set creado. set_number asignado automáticamente. Estado del session_exercise pasa a 'IN_EXECUTION' si es la primera serie. Retorno a E1 con el estado actualizado.`

```json
{
  "exercise_set_id": "INTEGER",
  "set_number": "INTEGER",
  "navigation": "E1"
}
```

- **Estado de Error:** `Valores fuera de rango no se persisten. El formulario muestra error inline en el campo inválido. El botón de confirmar permanece deshabilitado. La validación del peso se evalúa siempre sobre el valor ya convertido a kilogramos, nunca sobre el valor capturado: no numérico, negativo o superior a 500 Kg equivalentes. El mensaje de máximo expresa el límite en la unidad activa (500 Kg / 1102.3 lb).`
- **Estado de Error (sin equipamiento):** `ERR_EQUIPMENT_REQUIRED. No se persiste. El botón de confirmar permanece deshabilitado mientras no haya implemento elegido.`
- **Estado de Error (lastre en cero):** `ERR_VALIDATION_WEIGHT. Con 'Peso Añadido' un lastre de 0 no es lastre: error inline en el campo de peso y nada se persiste.`
- **Estado de Error (subida obligatoria, HU-54):** `ERR_RAISE_REQUIRED. El par tiene pendiente la indicación de subir y esta es su primera serie en el ejercicio-en-sesión, con un peso igual o menor que el dominado. No se persiste nada. Mensaje junto al campo de peso, que conserva lo tecleado: «Ya dominaste X: sube el peso para registrar esta serie».`
- **Estado de Error (lastre obligatorio, HU-54):** `ERR_BALLAST_REQUIRED. Par sin carga externa con la indicación pendiente y sin una serie previa con «Peso Añadido» y lastre > 0 en la sesión. No se persiste nada. «Ya dominas tu peso corporal: agrega lastre con «Peso Añadido» para registrar esta serie».`
- **Estado de Error (bajada obligatoria, HU-54):** `ERR_LOWER_REQUIRED. La serie 1 del ejercicio-en-sesión quedó por debajo de 8 con carga externa y esta es la segunda serie de ese mismo par, con un peso igual o mayor. No se persiste nada. «Baja el peso: en la primera serie no llegaste a 8 repeticiones con X».`

> **HU-54 — las dos restricciones (`WeightCorrectionRule`).** Son los dos primeros bloqueos por progresión del sistema (HU-46 había definido que los avisos nunca bloquean). Se evalúan en el repositorio, **dentro de la transacción** que escribiría la serie, contra las series ya persistidas; el resultado vuelve como `SetSaveResult.Rejected` y no como excepción. Comparan la carga real en kilogramos con tolerancia de 0.01 kg, sea cual sea la unidad de captura de cada peso (CA-54.10: 45 lb = 20.41 kg > 20 kg; 55 lb = 24.95 kg < 25 kg), y X se muestra en la unidad de captura activa con el redondeo de HU-30 («20 kg», «44.1 lb», «60 lb»). Cada implemento lleva sus reglas (CA-54.14): la subida es por par, y si la segunda serie de la sesión es con otro implemento la bajada no aplica a ella. La tercera serie nunca se bloquea. Isométricos y al fallo técnico quedan fuera (CA-54.16). La subida se **cumple** con la primera serie del par por encima del dominado —o, sin carga externa, con una serie con «Peso Añadido» y lastre > 0—, y el cierre de esa sesión la retira. Tras el rechazo el botón de confirmar sigue visible y se habilita al cambiar el peso o el implemento.

> Al cambiar de implemento, el campo de peso se ajusta a lo que ese implemento significa: pasando a uno sin carga externa se fija en 0, y pasando a `Peso Añadido` se **limpia** en vez de heredar, porque lo anterior era el peso de otra cosa y no un lastre.

> **HU-46/HU-54/HU-60 — aviso en directo (CA-46.05, CA-54.04, CA-60.03).** `registerSet` devuelve, dentro de `SetSaveResult.Saved`, un `SetRangeNotice` calculado sobre la serie **persistida**, las series del ejercicio-en-sesión y la racha del par anterior a la sesión. Usa el mismo cálculo que el cierre, así que no pueden contradecirse:
> - menos de 8 **en la serie 1** del ejercicio-en-sesión → «No llegaste a 8 repeticiones: este peso es demasiado alto. Baja el peso para la siguiente serie», con o sin carga externa; en las series 2 y 3, nada (CA-54.08);
> - 12 o más en la **primera serie del par** y la sesión queda en 1 de 2 (sin racha, primera sesión del par u otro peso) → «12 repeticiones en la primera serie: esta sesión cuenta para subir el peso (1 de 2)»;
> - 12 o más en la primera serie del par y la sesión completa la cuenta → «12 repeticiones en la primera serie: en la próxima sesión toca subir el peso (2 de 2)», o «…toca agregar lastre (2 de 2)» sin carga externa;
> - 12 o más en las demás series, o entre 8 y 11 → nada.
>
> Con varios implementos, cada uno avisa por **su** primera serie (CA-60.12). Si la subida pendiente de un par sin carga externa ya se cumplió en la sesión con «Peso Añadido», su primera serie no avisa: la cuenta vuelve a 0 al cerrar.
>
> No hay aviso en isométricos ni en ejercicios al fallo técnico (fuera del rango, CA-53.17), y los avisos de 12 no se dan en pares que no pueden ganar una subida (peso corporal sin «Peso Añadido», Máquina de Dominadas Asistidas). El aviso **no bloquea ni modifica** la serie; lo que bloquea son las restricciones de arriba. La pantalla vuelve a `E1` al guardar, así que el aviso viaja como resultado de navegación y se muestra en el `Snackbar` de la sesión activa. El formulario de la serie siguiente lo repite en una tarjeta sobre el formulario.

---

#### `E2-T2`: Corregir la Última Serie Registrada (HU-47)

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: en E2 abierto en modo corrección (desde E1-T4), cambia uno o varios valores y toca Confirmar.`
- **Descripción:** Es el **mismo formulario** de `E2-T1` (ruta `register-set/{id}?correction=true`), con estas diferencias:
  - **Precarga y título.** Viene precargado con los valores **registrados** de la serie —peso en su unidad de captura, repeticiones o segundos sostenidos, RIR— y el título dice «Corregir serie N». Una tarjeta muestra lo registrado.
  - **Implemento.** Se presenta como **opción única, resuelto y sin interacción**, con el rótulo de que no se corrige. La serie cuenta siempre para el par con el que se registró: cambiarlo sería reclasificar, no corregir (CA-47.03).
  - **Isométricos.** Los segundos se corrigen **tecleándolos** en el campo «Segundos sostenidos», no con el cronómetro: se corrige un número ya registrado.
  - **Fuera del formulario.** El ejercicio, el número de serie, la fecha, el módulo y la versión no aparecen.

  **Mismas validaciones que el registro (CA-47.06).** Lo garantiza una sola regla de dominio, `SetValuesRule`, que usan los dos triggers:
  - peso en `[0, 500]` kg canónicos;
  - `Peso Añadido` > 0;
  - repeticiones o segundos ≥ 1;
  - RIR en `{0, 1, 2}`.

  El formulario aplica los mismos mensajes, la misma compuerta del botón y el mismo teclado numérico. Sin carga externa, la serie se persiste en 0 kg y `KG`, como al registrarla.

  **Persistencia — una transacción:**
  1. Relee la ventana. Si la serie ya no es la última de la sesión en curso, no escribe nada (`ERR_SET_NOT_CORRECTABLE`).
  2. Actualiza **solo** `weight_kg`, `reps`, `rir` y `capture_unit`. No cambia `set_number`, implemento ni sesión, así que el número de series, el estado de los ejercicios y la completitud no varían (CA-47.05).
  3. **Reconstruye el 1RM del par** desde sus series que califican, sobre su **carga real** y con su fecha (HU-49, `OneRmRecordWriter`), o borra la fila si ya no queda ninguna. El récord **puede bajar**: el objetivo es el dato fiel (CA-47.11).

  El resto de derivados —resumen post-sesión, detalle de sesión pasada, KPIs, tonelaje y aviso de la serie anterior— se lee de `exercise_set` al consultarse. Por eso el historial queda **como si el error nunca hubiera existido**, sin "valor original + corrección" (CA-47.12).

  Tras confirmar, vuelve a `E1` con la confirmación breve «Serie N corregida» en el `Snackbar`, y la ventana **sigue abierta** sobre esa misma serie (CA-47.04). Cancelar vuelve sin cambios.

**Payload / Parámetros (Input):**

```json
{
  "session_exercise_id": "INTEGER // Obligatorio. El dueño de la ventana.",
  "set_id": "INTEGER // Obligatorio. La serie que el formulario cargó; debe seguir siendo la última de la sesión.",
  "weight_kg": "REAL [0, 500] // Valor canónico, ya convertido desde capture_unit.",
  "reps": "INTEGER >= 1 // Para isométricos: segundos sostenidos.",
  "rir": "INTEGER [0, 1, 2]",
  "capture_unit": "TEXT ['KG', 'LB'] // Se fuerza a 'KG' cuando no hay carga externa."
}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `exercise_set actualizado y 1RM del par reconstruido. Retorno a E1 con «Serie N corregida».`
- **Estado de Error (validación):** `Igual que E2-T1: error inline y nada se persiste.`
- **Estado de Error (restricción de peso, HU-54, CA-54.11):** `ERR_RAISE_REQUIRED, ERR_BALLAST_REQUIRED o ERR_LOWER_REQUIRED, con los mismos mensajes y condiciones que E2-T1, sobre la serie corregida y las anteriores a ella en el ejercicio-en-sesión. No se escribe nada. Corregir la serie 1 a 8 o más antes de registrar la segunda retira el aviso y el bloqueo de esta; corregirla de 8 o más a menos de 8 los activa, porque ambos se derivan de las series persistidas.`
- **Estado de Error (ventana cerrada):** `ERR_SET_NOT_CORRECTABLE. Se registró otra serie o se cerró la sesión mientras el formulario estaba abierto. No se persiste nada y se vuelve a E1 sin mensaje.`

---

#### `E4-T1`: Cerrar Sesión

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: confirma el cierre en el diálogo E4 (Confirmación de Cierre de Sesión). La confirmación está deshabilitada mientras la sesión no tenga ninguna serie registrada.`
- **Precondición — al menos una serie:** cerrar da por terminado lo entrenado, y sin ninguna fila en `exercise_set` no hay nada que terminar. La sesión permanece `IN_PROGRESS` y es reanudable; para resolver el día sin entrenar, la vía es `B1-T5`.
- **Descripción:** El sistema ejecuta el protocolo de cierre de sesión: (1) finaliza todos los `session_exercise` no finalizados, (2) calcula tonelaje, (3) ejecuta el motor de reglas **por cada par `(ejercicio, equipamiento)` entrenado** (comparación histórica del par, clasificación del par, actualización de su `exercise_progression`, carga del par según la progresión por rango 8–12, HU-46), (4) consolida la lectura del ejercicio y evalúa mesetas y alertas, (5) actualiza `rotation_state`, (6) determina el status de sesión, (7) navega a E5.

  **La unidad de comparación es el par.** Una sesión con mancuerna y polea del mismo ejercicio produce **dos** evaluaciones independientes, cada una contra el histórico de su implemento. Estrenar uno no tiene contra qué compararse: su clasificación es `FIRST_SESSION` («Primera sesión», HU-53; `NULL` en isométricos y al fallo) y **nunca una regresión**, su contador arranca en 0 y el estado del otro par no se altera.

  **La consolidación por ejercicio se deriva, no se persiste como estado.** La clasificación de cada par se guarda en `session_exercise_progression`; `session_exercise.progression_classification` guarda la **consolidada**, con el orden `CONSOLIDATION > PROGRESSION > POSITIVE_PROGRESSION > NO_PROGRESS > MAINTENANCE > REGRESSION > WEIGHT_ADJUSTED > FIRST_SESSION > NULL` (HU-53). Eso hace verdadera la disyunción de CA-40.04 —el ejercicio avanza si alguno de sus pares avanzó— y es lo que consumen la tasa de progresión (`G1-T1`), la tendencia por grupo muscular (`G3-T1`) y la alerta `LOW_PROGRESSION_RATE`, todas con la misma definición de **sesión con avance**: cuentan `PROGRESSION`, `CONSOLIDATION` y `POSITIVE_PROGRESSION`; `FIRST_SESSION` y `WEIGHT_ADJUSTED` son neutras y no entran ni en el numerador, ni en el denominador, ni en el mínimo de 3 sesiones (CA-53.10, CA-53.12).

  **La meseta se declara por conjunción:** el ejercicio entra en meseta —y se emite `PLATEAU`— solo cuando **todos** sus pares han alcanzado el umbral efectivo. Un implemento todavía en progresión desmiente la meseta.

  **Los ejercicios añadidos cuentan para la completitud (HU-43).** El status se decide comparando ejercicios finalizados contra ejercicios de la sesión, y un añadido es un `session_exercise` más: haberlo añadido es haberlo comprometido. Un añadido sin ninguna serie deja la sesión en `INCOMPLETE` aunque todo lo que trajo el plan esté completo. La vía para no penalizar la completitud es **retirarlo antes de cerrar** (`E1-T3`), cuando la invariante lo permita. Un ejercicio **retirado** no se considera en ningún término de esa comparación: su fila ya no existe.

  **El ajuste no altera la rotación.** `rotation_state` avanza exactamente igual que en una sesión sin ajustar, y el conteo de microciclos tampoco cambia. Las series de los ejercicios añadidos entran en el motor de progresión, el tonelaje, los KPIs y el 1RM **como cualquier otra**: ninguna consulta de agregación filtra por `is_extra`.

**Payload / Parámetros (Input):**

```json
{
  "session_id": "INTEGER",
  "close_as": "TEXT // 'COMPLETED' si todos los ejercicios están finalizados; 'INCOMPLETE' si hay ejercicios sin finalizar. Determinado por el sistema, confirmado por el ejecutante."
}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `session.status actualizado. Todas las exercise_progression actualizadas. Alertas generadas si aplica. rotation_state avanzado. Navegación automática a E5.`

```json
{
  "session_status": "TEXT // 'COMPLETED' o 'INCOMPLETE'",
  "tonnage_total": "REAL // Σ (carga real × reps) de todas las series (HU-49): carga real = weight_kg + peso corporal vigente en la fecha × body_weight_percent / 100, si el ejercicio no es isométrico y el implemento suma peso corporal (RealLoadRule)",
  "exercise_summaries": [
    {
      "exercise_id": "INTEGER",
      "name": "TEXT",
      "is_extra": "BOOLEAN // true = añadido a aquella sesión, no traído por el plan (HU-43).",
      "progression_classification": "TEXT | null",
      "action_signal": "TEXT // 'INCREASE_LOAD' (sin peso, HU-54), 'MAINTAIN', 'NO_HISTORY', 'MASTERED'"
    }
  ],
  "navigation": "E5"
}
```

> **HU-53/HU-60 — lectura única de la sesión.** El motor de reglas por par lee cada sesión de los ejercicios del rango 8–12 con `HypertrophyRangeRule.readSession`, contra la sesión anterior **del mismo par**, y aplica la primera clasificación que se cumple:
> 1. **Primera sesión** — el par no tiene sesión anterior.
> 2. **Peso ajustado** — el **peso de trabajo** (el de la primera serie del par) bajó; es la nueva base y cuenta 1 de 2 si esa serie llegó a 12.
> 3. **Consolidación n de 2** — 12 o más en la **primera serie** del par, sin importar las demás ni las que falten por completar. La racha sigue con el mismo peso, empieza en 1 con otro y se topa en 2. Un puesto de 2 o de 3 series suma a la misma racha.
> 4. **Progresión** — el peso subió, o alguna posición común, hecha con el mismo peso en ambas sesiones, ganó repeticiones.
> 5. **Sin avance** — ninguna de las anteriores.
>
> La caída de repeticiones dentro de la sesión, el peso medio, las repeticiones totales y el RIR no intervienen. El cierre persiste en `exercise_progression` la racha y su peso de trabajo; en `session_exercise_progression`, la clasificación, la racha y `weight_raised`. El contador de estancamiento suma solo con «Sin avance» y se reinicia con cualquier otra clasificación.
>
> **HU-54.** Una sesión en la que se aplicó la bajada obligatoria (serie 1 del par bajo 8 con carga externa y una segunda serie del par) es **Peso ajustado** sin compararla con la anterior (CA-54.06), no cuenta para subir y deja como base el último peso registrado (CA-60.09); precedencia: Primera sesión > Peso ajustado > Consolidación > Progresión > Sin avance. Al llegar a 2 de 2 en un par que puede ganarla, el cierre fija `raise_pending` y `mastered_weight_kg`; el cierre de la sesión en que se cumple la retira (y sin carga externa devuelve a 0 la racha del par sin lastre). **No se calcula ningún peso propuesto**: se retiraron el incremento por grupo muscular (2.5 / 5 kg) y la lectura por mayoría bajo 8. Los isométricos y los ejercicios al fallo técnico no se evalúan por rango: conservan su clasificación por totales, sin RIR, y su racha queda congelada.

---

#### `E5-T1`: Consultar Resumen Post-Sesión

- **Tipo de Trigger (Entrada):** `Evento de sistema: navegación automática desde E4 tras cierre exitoso de sesión.`
- **Descripción:** El sistema presenta el resumen calculado durante el cierre de sesión. Vista de solo lectura.

  **Desde HU-49 el tonelaje es de carga real** (CA-49.01): cada serie pesa su carga externa más el peso corporal vigente en la fecha de la sesión × el porcentaje del ejercicio, si no es isométrico y el implemento suma peso corporal (`RealLoadRule`). Es la misma cifra del historial y el detalle de sesión (`F1`, `F2`) y del tonelaje semanal de `G1`. **La serie sigue mostrando la carga tecleada**; solo el tonelaje cambia.

  **Desde HU-40 el resumen presenta un renglón por implemento efectivamente usado**, con la clasificación y la señal de ese par. Con un solo implemento el renglón se colapsa en la línea del ejercicio y la pantalla es **idéntica** a la anterior a esta historia (CA-40.08). La clasificación que acompaña al nombre del ejercicio es la **consolidada**.

**Payload / Parámetros (Input):**

```json
{
  "session_id": "INTEGER // ID de la sesión recién cerrada."
}
```

**Respuesta / Salida (Output Esperado):**

```json
{
  "session_status": "TEXT",
  "date": "TEXT",
  "routine_name": "TEXT",
  "version_number": "INTEGER",
  "tonnage_total": "REAL",
  "exercises_completed": "INTEGER",
  "exercises_total": "INTEGER",
  "exercise_summaries": [
    {
      "exercise_id": "INTEGER",
      "name": "TEXT",
      "progression_classification": "TEXT | null // Lectura CONSOLIDADA del ejercicio (CA-40.04). Rango 8–12: FIRST_SESSION | WEIGHT_ADJUSTED | CONSOLIDATION | PROGRESSION | NO_PROGRESS (HU-53)",
      "consolidation_streak": "INTEGER | null // El «n de 2» de una CONSOLIDATION (HU-60)",
      "action_signal": "TEXT",
      "is_mastered": "BOOLEAN // true para isométricos dominados",
      "pairs": [
        {
          "equipment_type_id": "INTEGER",
          "equipment_type_name": "TEXT",
          "progression_classification": "TEXT | null // FIRST_SESSION al estrenar el implemento (null en isométricos y al fallo), jamás una regresión",
          "consolidation_streak": "INTEGER | null // El «n de 2» de una CONSOLIDATION del par (HU-60)",
          "action_signal": "TEXT",
          "avg_weight_kg": "REAL",
          "completed_sets": "INTEGER"
        }
      ]
    }
  ]
}
```

> **HU-53.** Cada ejercicio del rango 8–12 (o cada par, con varios implementos) muestra una sola clasificación con ícono: «▲ Progresión», «◆ Consolidación n de 2», «↓ Peso ajustado», «● Sin avance» o «○ Primera sesión». Desaparecen «Progresión positiva», «Mantenimiento», «Regresión» y las señales que derivaban de ellas («Suma repeticiones antes de subir peso», «Mantener carga»). Debajo va la señal de rango:
> - «Consolidando — sesión 1 de 2 con 12 en la primera serie», también en una Primera sesión o un Peso ajustado que cuentan (CA-60.05);
> - «▲ Es momento de subir el peso — tú eliges cuánto» con 2 de 2, **sin ningún peso ni incremento** y sin «Consolidando…» (HU-54, CA-54.01);
> - «▲ Es momento de agregar lastre — tú eliges cuánto», para un par sin carga externa que admite «Peso Añadido» (CA-54.12);
> - «● Mantener — dentro del rango 8–12».
>
> **Desaparece «▼ Bajar peso / Tú eliges cuánto» (HU-54, CA-54.06):** el peso excesivo se corrige en el momento, y esa sesión se lee «↓ Peso ajustado». Sin lectura de rango (isométricos, al fallo, peso corporal sin «Peso Añadido», Máquina de Dominadas Asistidas) se conserva la señal de siempre. Con varios implementos, cada renglón de par lleva su propia señal.

---

### 2.6. Módulo: `Flujo F — Historial`

---

#### `F1-T1`: Consultar Historial de Sesiones

- **Tipo de Trigger (Entrada):** `Evento de sistema: carga de la vista F1 (Historial de Sesiones).`
- **Descripción:** El sistema recupera todas las sesiones cerradas (`status != 'IN_PROGRESS'`) ordenadas cronológicamente descendente.

**Payload / Parámetros (Input):**

```json
{}
```

**Respuesta / Salida (Output Esperado):**

```json
{
  "sessions": [
    {
      "id": "INTEGER",
      "date": "TEXT",
      "routine_name": "TEXT",
      "version_number": "INTEGER",
      "status": "TEXT // 'COMPLETED' o 'INCOMPLETE'",
      "tonnage_total": "REAL // Calculado: Σ (carga real × reps) (HU-49)"
    }
  ]
}
```

---

#### `F2-T1`: Consultar Detalle de Sesión Pasada

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: toca una sesión en F1.`
- **Descripción:** El sistema recupera la sesión completa con sus ejercicios y series. Refleja el ejercicio que realmente se ejecutó — el del plan, la alternativa del slot si el ejecutante la intercambió (HU-26), o uno **añadido** a aquella sesión (HU-43) — y, por cada serie, **con qué implemento** se ejecutó. El implemento se presenta en su propia línea bajo el peso, las repeticiones y el RIR: dos series del mismo ejercicio en la misma sesión pueden llevar implementos distintos, y la diferencia tiene que verse de un barrido. El tonelaje del ejercicio suma todas las series, cualquiera que fuera el implemento.

**Payload / Parámetros (Input):**

```json
{
  "session_id": "INTEGER"
}
```

**Respuesta / Salida (Output Esperado):**

```json
{
  "session_id": "INTEGER",
  "date": "TEXT",
  "routine_name": "TEXT",
  "version_number": "INTEGER",
  "status": "TEXT",
  "tonnage_total": "REAL",
  "withdrawn_exercise_names": ["TEXT"],
  "exercises": [
    {
      "exercise_id": "INTEGER",
      "name": "TEXT",
      "progression_classification": "TEXT | null",
      "sets": [
        {
          "set_number": "INTEGER",
          "weight_kg": "REAL",
          "reps": "INTEGER",
          "rir": "INTEGER",
          "capture_unit": "TEXT ['KG', 'LB'] // Única ubicación de la app donde la unidad de captura se presenta. Cuando es 'LB', el detalle añade el valor original en libras bajo el valor en kilogramos. El tonelaje y todos los agregados permanecen en kilogramos.",
          "equipment_type": "TEXT // Implemento con el que se ejecutó la serie. Nunca null."
        }
      ]
    }
  ]
}
```

---

#### `F3-T1`: Consultar Historial de Ejercicio

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: navega a F3 desde D2, E5, F2, G1 o H2 con un ejercicio específico.`
- **Descripción:** El sistema recupera los registros históricos del ejercicio **segmentados por implemento**: una entrada por sesión **y por implemento**, de modo que una sesión en la que se usaron mancuerna y polea produce dos entradas con la misma fecha, cada una con su propio promedio de peso. La segmentación ocurre en la agregación de la consulta y no en la presentación, porque los promedios se calculan ahí: agrupar solo por sesión mezclaría el peso de los dos implementos antes de que el dato saliera de la base. **Una serie de un implemento nunca se presenta en la misma serie temporal de comparación de peso que la de otro.**

  `equipment_options` son los implementos con los que el ejercicio se ha entrenado **de verdad**, no los que admite: un ejercicio que admite varios pero se ha hecho con uno solo muestra ese uno como etiqueta, sin selector vacío ni agrupaciones sin datos. Con más de uno, la pantalla ofrece el selector y `history` y `load_trend` corresponden **únicamente** al implemento seleccionado.

**Payload / Parámetros (Input):**

```json
{
  "exercise_id": "INTEGER // Obligatorio."
}
```

**Respuesta / Salida (Output Esperado):**

```json
{
  "exercise_id": "INTEGER",
  "name": "TEXT",
  "progression_status": "TEXT // Estado actual: 'NO_HISTORY', 'IN_PROGRESSION', 'IN_PLATEAU', 'MASTERED'",
  "sessions_without_progression": "INTEGER",
  "equipment_options": ["TEXT"] ,
  "selected_equipment": "TEXT | null // El implemento de la lectura. null solo cuando no hay historial.",
  "history": [
    {
      "session_id": "INTEGER",
      "date": "TEXT",
      "routine_name": "TEXT",
      "version_number": "INTEGER",
      "equipment_type": "TEXT // Implemento de las series que promedia esta entrada.",
      "weight_kg_avg": "REAL",
      "reps_avg": "REAL",
      "rir_avg": "REAL",
      "tonnage": "REAL",
      "progression_classification": "TEXT | null"
    }
  ],
  "load_trend": [
    {
      "date": "TEXT",
      "weight_kg": "REAL // Peso máximo registrado en esa sesión para este ejercicio"
    }
  ]
}
```

---

### 2.7. Módulo: `Flujo G — Métricas y KPIs`

---

#### `G1-T1`: Consultar Panel de Métricas (KPIs)

- **Tipo de Trigger (Entrada):** `Evento de sistema: carga de la vista G1 (Panel de Métricas).`
- **Descripción:** El sistema calcula los 4 KPIs principales para todos los ejercicios y rutinas del ejecutante y los entrega como indicadores autoexplicativos: etiqueta, valor, unidad, descripción, período y estado.

  **Desde HU-40, los indicadores que comparan peso entre sesiones se calculan por par `(ejercicio, equipamiento)` y se consolidan por ejercicio; ninguno cambia de fórmula, cambia la unidad de comparación.** La **tasa de progresión** consume la clasificación consolidada que el cierre de sesión ya persiste, de modo que alternar implementos no la diluye. La **velocidad de carga** traza su pendiente sobre cada par por separado —entre 20 Kg de polea y 12 de mancuerna no hay pendiente, hay dos magnitudes distintas— y se informa la **mayor** de ellas, con el `session_count` de ese par: es la traducción numérica de la disyunción de CA-40.04, porque promediarlas dejaría que un implemento parado borrase a uno que avanza. El **tonelaje total** y el volumen por grupo muscular **no se segmentan**: el volumen es volumen.

**Payload / Parámetros (Input):**

```json
{
  "period_weeks": "INTEGER // Ventana de la tasa de progresión y de la velocidad de carga. Default: 4 semanas.",
  "rir_session_limit": "INTEGER // Ventana del RIR promedio, en sesiones. Default: 2."
}
```

**Respuesta / Salida (Output Esperado):**

```json
{
  "progression_rates": [
    {
      "exercise_id": "INTEGER",
      "exercise_name": "TEXT",
      "rate_pct": "REAL // % de sesiones con avance (PROGRESSION, CONSOLIDATION, POSITIVE_PROGRESSION) sobre las no neutras del período",
      "observations": "INTEGER // Clasificaciones sobre las que se calculó. Evidencia de suficiencia, no entra en el cálculo",
      "label": "TEXT // 'Tasa de progresión'",
      "unit": "TEXT // 'PERCENTAGE'",
      "description": "TEXT // 'Sesiones con avance' (HU-53): progresión o consolidación sobre las sesiones no neutras",
      "period": "TEXT // 'últimas N semanas'",
      "state": "TEXT // 'AVAILABLE' | 'INSUFFICIENT' | 'NOT_APPLICABLE'",
      "requirement": {
        "kind": "TEXT // 'EXERCISE_OBSERVATIONS'. Solo cuando state = 'INSUFFICIENT'",
        "available": "INTEGER",
        "needed": "INTEGER"
      }
    }
  ],
  "load_velocity": [
    {
      "exercise_id": "INTEGER",
      "exercise_name": "TEXT",
      "kg_per_session": "REAL // (peso_actual - peso_inicial) / sesiones_intermedias",
      "session_count": "INTEGER // Sesiones sobre las que se calculó. Evidencia de suficiencia",
      "label": "TEXT // 'Velocidad de carga'",
      "unit": "TEXT // 'KILOGRAM_PER_SESSION'",
      "description": "TEXT // 'Carga que sumas de media en cada sesión'",
      "period": "TEXT // 'últimas N semanas'",
      "state": "TEXT // 'NOT_APPLICABLE' en ejercicios de peso corporal e isométricos",
      "requirement": {
        "kind": "TEXT // 'EXERCISE_SESSIONS'",
        "available": "INTEGER",
        "needed": "INTEGER"
      }
    }
  ],
  "rir_averages": [
    {
      "routine_id": "INTEGER",
      "routine_name": "TEXT",
      "rir_avg": "REAL",
      "interpretation": "TEXT // 'OPTIMAL' (≈1), 'TOO_LOW' (<0.5), 'TOO_HIGH' (>1.8)",
      "recorded_sets": "INTEGER // Series con RIR registrado en la ventana. Evidencia de suficiencia",
      "label": "TEXT // 'RIR promedio por módulo'",
      "unit": "TEXT // 'RIR'",
      "description": "TEXT // 'Repeticiones que te quedaban en reserva al terminar cada serie'",
      "period": "TEXT // 'últimas N sesiones'",
      "state": "TEXT",
      "requirement": {
        "kind": "TEXT // 'ROUTINE_SETS'",
        "available": "INTEGER",
        "needed": "INTEGER"
      }
    }
  ],
  "adherence": {
    "completed_this_week": "INTEGER",
    "planned_this_week": "INTEGER",
    "adherence_pct": "REAL",
    "label": "TEXT // 'Adherencia semanal'",
    "unit": "TEXT // 'PERCENTAGE'",
    "description": "TEXT // 'N de M sesiones completadas'",
    "period": "TEXT // 'semana actual'",
    "state": "TEXT",
    "requirement": {
      "kind": "TEXT // 'WEEKLY_TARGET'",
      "available": "INTEGER",
      "needed": "INTEGER"
    }
  },
  "microcycle_count": "INTEGER"
}
```

**Agrupación en secciones (CA-35.02):** `ADHERENCIA` (adherencia semanal), `INTENSIDAD` (RIR promedio por módulo), `PROGRESIÓN` (tasa de progresión y velocidad de carga) y, desde HU-48, `PESO CORPORAL`.

**Sección `PESO CORPORAL` (HU-48):** complemento del tonelaje, nunca métrica en sí misma. Ningún componente del motor de decisión la lee. Usa el mismo `period_weeks` que `PROGRESIÓN`, con el mismo selector:

```json
{
  "body_weight": {
    "current_weight_kg": "REAL // Último registro de weight_record (date DESC, id DESC). Unidad 'BODY_WEIGHT', un decimal",
    "recorded_on": "TEXT // Fecha ISO de ese registro. Se muestra 'Registrado el dd/MM/yyyy'",
    "variation_kg": "REAL | null // Peso actual menos el vigente al inicio del período (registro más reciente con fecha <= inicio). null = 'Sin datos suficientes' (sin referencia, o la referencia es el propio peso actual). Un 0.0 calculado es un valor real",
    "bmi": "REAL // peso actual / altura². Dato secundario SIN categoría ni valoración. Unidad 'BMI' (kg/m²), un decimal",
    "days_since_last_record": "INTEGER",
    "is_stale": "BOOLEAN // > 30 días. Nota informativa en la sección: no es una alerta, no va al Centro de Alertas ni notifica",
    "weight_points": "[{date, weight_kg}] // Un punto por registro dentro del período",
    "weekly_tonnage": "[{week_start, tonnage_kg}] // Un punto por semana ISO (lunes a domingo) con sesiones cerradas dentro del período; suma el tonelaje de sesión del sistema. Semana sin sesiones = sin punto, nunca cero"
  }
}
```

La sección se omite solo sin perfil. Sin sesiones en el período, el gráfico muestra la línea de peso y comunica que no hay tonelaje.

**Accesos a las pantallas de detalle:** bajo las secciones, `G1` presenta tres entradas hermanas —`G1-T4` (1RM estimado), `G2-T1` (volumen por grupo muscular) y `G3-T1` (tendencia de progresión)—, compuestas con el mismo elemento para que no puedan divergir. Ninguna de las tres añade pestaña a la barra de navegación inferior.

- **Sección Cardio (HU-58):** al final del panel, después de las pesas. Minutos de la semana frente a lo previsto («50 de 70 min») con barra, «7 sesiones completadas», la etapa («Adaptación» o «Ritmo completo») y los minutos de cada semana desde la primera con bicicleta. Se actualiza sola al cerrar una sesión; la sesión en curso no suma (CA-58.07).
  - Sin nada previsto en la semana, solo «5 min», sin barra (CA-58.10). Sin bicicletas registradas, «Aún no tienes sesiones de bicicleta» (CA-58.09).
  - Lo previsto se fija al empezar la semana y no cambia, salvo el ajuste por intervalos al cerrar la sesión: su rutina pasa a 17 min (CA-58.03, CA-58.06). No genera alertas ni afecta a la adherencia (CA-58.08).

---

#### `G1-T5`: Registro Rápido de Peso Corporal

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: toca "Registrar peso" en la sección PESO CORPORAL de G1, o el acceso de la nota de peso desactualizado, y luego "Guardar" en el diálogo.`
- **Descripción:** El diálogo abre con un único campo de peso en Kg, precargado con el último peso, y teclado numérico. Al guardar crea **la misma entrada** de `weight_record` que actualizar el peso desde `C1-T1` (`UpdateWeightUseCase`), con fecha de hoy. El peso actual pasa a ser ese valor y la sección se recalcula de inmediato. "Cancelar" cierra el diálogo sin escribir. Se puede repetir: cada guardado crea una entrada nueva.

**Payload / Parámetros (Input):**

```json
{
  "weight_kg": "REAL > 0 // Obligatorio. Mismo criterio y mismo mensaje inline que el peso del perfil. 'Guardar' deshabilitado mientras sea inválido."
}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `Nuevo weight_record con fecha actual. Snackbar "Peso registrado". La sección PESO CORPORAL muestra el nuevo peso, su fecha, la variación, el gráfico y el IMC.`
- **Estado de Error:** `ERR_VALIDATION_PROFILE inline bajo el campo. No se persiste nada.`

---

#### `G1-T4`: Abrir el 1RM Estimado

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: toca la entrada "1RM estimado" en G1.`
- **Descripción:** Navega a `O1`. **La entrada se compone siempre**, incluso sin ninguna sesión registrada y sin ninguna serie que haya calificado: el estado vacío lo resuelve la pantalla de destino, no este trigger. Condicionar la entrada a que haya datos obligaría a `G1` a consultar el 1RM para decidir si se dibuja, que es precisamente la lectura que la frontera de HU-42 no admite.
- **Área táctil:** al menos 48 × 48 dp (RNF06).
- **Sin efecto de estado:** no escribe, no calcula y no altera ningún KPI. La entrada **no** se añade a `B1` (Inicio) ni a la barra de navegación inferior.

**Payload / Parámetros (Input):**

```json
{}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `Navegación a O1. Ningún cambio de estado del sistema.`

```json
{
  "navigation": "O1"
}
```

---

#### `G2-T1`: Consultar Volumen por Grupo Muscular

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: toca "Volumen por Grupo Muscular" en G1.`
- **Descripción:** El sistema calcula el tonelaje acumulado y la distribución de volumen del microciclo seleccionado, más la evolución del tonelaje a lo largo de todos los microciclos.
- **Tonelaje de carga real (HU-49, CA-49.01).** El tonelaje por grupo y su evolución usan la carga real de cada serie, con el peso corporal vigente en la fecha de su sesión (CA-49.06). Lo mismo vale para la Tendencia (`G3-T1`) y para la alerta `TONNAGE_DROP` (evaluación al cerrar y detalle `H2-T1`, RF-57). La distribución de volumen (series por zona) no cambia.
- **Todas las zonas del ejercicio cuentan, principales y secundarias, sin ponderación** (HU-41). La jerarquía es informativa para el ejecutante, no un peso de cálculo: una serie de un ejercicio de tres zonas aporta su tonelaje **íntegro** a cada uno de los tres grupos. Es la misma agregación de antes de HU-41 — lo que cambió es que las zonas son más finas. **El eje sigue siendo los 14 grupos musculares**, que no cambian: la granularidad fina cabe íntegra dentro de ellos y ningún KPI cambió de definición.

**Payload / Parámetros (Input):**

```json
{
  "microcycle_number": "INTEGER // Microciclo consultado. Default: el último registrado."
}
```

**Respuesta / Salida (Output Esperado):**

```json
{
  "sessions_in_selected_microcycle": "INTEGER // Evidencia de suficiencia del tonelaje y de la distribución",
  "tonnage_by_group": {
    "label": "TEXT // 'Tonelaje por grupo muscular'",
    "unit": "TEXT // 'KILOGRAM'",
    "description": "TEXT // 'Peso total que levantaste en cada grupo'",
    "period": "TEXT // 'microciclo N'",
    "state": "TEXT // 'INSUFFICIENT' cuando el microciclo no tiene ninguna sesión",
    "requirement": {
      "kind": "TEXT // 'MICROCYCLE_SESSIONS'",
      "available": "INTEGER",
      "needed": "INTEGER"
    },
    "items": [
      {
        "muscle_group": "TEXT",
        "tonnage_kg": "REAL // Cero legítimo cuando el grupo no se entrenó en un microciclo con sesiones"
      }
    ]
  },
  "volume_distribution": {
    "label": "TEXT // 'Distribución de volumen'",
    "unit": "TEXT // 'PERCENTAGE'",
    "description": "TEXT // 'Reparto de tus series entre las zonas de cada grupo'",
    "period": "TEXT // 'microciclo N'",
    "state": "TEXT",
    "items": [
      {
        "muscle_zone": "TEXT",
        "muscle_group": "TEXT",
        "pct_of_routine": "REAL"
      }
    ]
  },
  "tonnage_evolution": {
    "label": "TEXT // 'Evolución del tonelaje'",
    "unit": "TEXT // 'KILOGRAM'",
    "description": "TEXT // 'Peso total levantado en cada microciclo'",
    "period": "TEXT // 'todos los microciclos'",
    "state": "TEXT // 'INSUFFICIENT' por debajo de 2 microciclos",
    "requirement": {
      "kind": "TEXT // 'COMPLETE_MICROCYCLES'",
      "available": "INTEGER",
      "needed": "INTEGER"
    },
    "series": [
      {
        "microcycle_number": "INTEGER",
        "tonnage_by_group": "MAP<TEXT, REAL>"
      }
    ]
  }
}
```

**Gráfica (CA-35.06):** el eje Y se rotula con la unidad (`kg`), el eje X con su significado (`microciclo`) y cada punto con la etiqueta `mcN`. Las series y las etiquetas de eje toman su color del tema, con paleta propia para claro y oscuro.

---

#### `G3-T1`: Consultar Tendencia de Progresión por Grupo Muscular

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: toca "Tendencia de Progresión" en G1.`
- **Descripción:** El sistema evalúa la trayectoria de tonelaje y tasa de progresión de cada grupo muscular en los últimos microciclos completos.
- **Todas las zonas del ejercicio cuentan, principales y secundarias, sin ponderación** (HU-41). La jerarquía es informativa para el ejecutante, no un peso de cálculo: una serie de un ejercicio de tres zonas aporta su tonelaje **íntegro** a cada uno de los tres grupos. Es la misma agregación de antes de HU-41 — lo que cambió es que las zonas son más finas. **El eje sigue siendo los 14 grupos musculares**, que no cambian: la granularidad fina cabe íntegra dentro de ellos y ningún KPI cambió de definición.
- La alerta `TONNAGE_DROP` sigue evaluándose **sobre los mismos grupos**, con la misma ventana y el mismo umbral. Lo que HU-41 sí corrigió es el grupo al que se atribuye una caída: hasta entonces se elegía con `LIMIT 1` **sin orden**, correcto solo por casualidad porque casi todo ejercicio tenía una zona. Ahora es el de su **primera zona principal**, y por tanto determinista.

**Payload / Parámetros (Input):**

```json
{}
```

**Respuesta / Salida (Output Esperado):**

```json
{
  "label": "TEXT // 'Tendencia por grupo muscular'",
  "description": "TEXT // 'Hacia dónde va tu tonelaje y tu progresión en cada grupo'",
  "period": "TEXT // 'últimos N microciclos completos'",
  "evaluated_microcycles": "INTEGER // Ventana efectiva de clasificación",
  "state": "TEXT // 'INSUFFICIENT' por debajo de 4 microciclos completos",
  "requirement": {
    "kind": "TEXT // 'COMPLETE_MICROCYCLES'",
    "available": "INTEGER",
    "needed": "INTEGER"
  },
  "trends": [
    {
      "muscle_group": "TEXT",
      "classification": "TEXT // 'ASCENDING', 'STABLE', 'DECLINING'"
    }
  ]
}
```

---

#### Estados de un indicador y suficiencia de datos

Todo indicador de analítica se presenta en exactamente uno de tres estados, mutuamente excluyentes:

| Estado | Significado | Presentación |
| --- | --- | --- |
| `AVAILABLE` | El indicador se calculó. El valor puede ser cero de forma legítima | Valor con su unidad, en la tipografía dominante de la tarjeta |
| `INSUFFICIENT` | No hay historial suficiente para calcularlo | Marcador neutro más la frase de qué falta y cuánto. **Nunca** un cero ni un guion |
| `NOT_APPLICABLE` | El indicador no aplica al elemento — carga externa en ejercicios de peso corporal o isométricos | "No aplica" |

**El cero calculado y el dato ausente son estados distintos** (CA-35.07): un grupo muscular sin entrenar dentro de un microciclo con sesiones vale `0 kg`; un microciclo sin ninguna sesión no vale cero, declara qué le falta.

Los umbrales de suficiencia no son una calibración nueva: cada uno transcribe la guarda que la regla de cálculo correspondiente ya ejecutaba antes de devolver `0.0`. Viven en `MetricSufficiencyRules` y esta tabla es su transcripción.

| Indicador | Guarda de la regla de cálculo | Evidencia propagada | Mínimo |
| --- | --- | --- | :---: |
| Tasa de progresión | `ProgressionRateRule`: `totalCount == 0` | `observations` | 1 |
| Velocidad de carga | `LoadVelocityRule`: `sessionCount <= 1` | `session_count` | 2 |
| RIR promedio | `AvgRirRule`: lista de valores vacía | `recorded_sets` | 1 |
| Adherencia semanal | `AdherenceRule`: `plannedSessions == 0` | `planned_this_week` | 1 |
| Tonelaje por grupo | Microciclo sin sesiones | `sessions_in_selected_microcycle` | 1 |
| Distribución de volumen | `VolumeDistributionRule`: `totalSets == 0` | `sessions_in_selected_microcycle` | 1 |
| Evolución del tonelaje | Serie de un solo punto | `microcycle_count` | 2 |
| Tendencia por grupo | `GetMuscleGroupTrendUseCase`: `< 4` microciclos completos | microciclos completos | 4 |

**Unidad de presentación.** El kilogramo es la unidad de toda carga y todo tonelaje agregado de la analítica, con independencia de la unidad de captura (`exercise_set.capture_unit`, HU-30). La conversión solo interviene en captura y en el detalle de sesión pasada; ningún agregado de este flujo pasa por ella. El símbolo se escribe `kg`.

---

### 2.8. Módulo: `Flujo H — Alertas`

---

#### `H1-T1`: Consultar Centro de Alertas

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: toca el badge de alertas en B1.`
- **Descripción:** El sistema recupera todas las alertas activas (`is_active = 1`) ordenadas por nivel de severidad descendente (CRISIS primero).

**Payload / Parámetros (Input):**

```json
{}
```

**Respuesta / Salida (Output Esperado):**

```json
{
  "active_alerts": [
    {
      "id": "INTEGER",
      "type": "TEXT",
      "level": "TEXT // 'CRISIS', 'HIGH_ALERT', 'MEDIUM_ALERT'",
      "entity_name": "TEXT // Nombre del ejercicio, rutina o grupo muscular afectado",
      "message": "TEXT // Frase en lenguaje natural: qué se detectó y sobre qué elemento, con la cifra que lo originó. Sin identificadores internos ni terminología del motor",
      "created_at": "TEXT"
    }
  ],
  "total_count": "INTEGER"
}
```

---

#### `H2-T1`: Consultar Detalle de Alerta

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: toca una alerta en H1.`
- **Descripción:** El sistema recupera el detalle completo de la alerta, recalcula dinámicamente los datos que la dispararon, redacta la explicación causal y resuelve la acción sugerida. **Toda alerta lleva acción sugerida**: ninguna se limita a describir el problema.

  **`TONNAGE_DROP` recalcula los tonelajes con carga real** (HU-49): los valores que el detalle muestra son los mismos que dispararon la alerta al cerrar la sesión, ambos sobre `RealLoadRule`.

  **`PLATEAU` identifica qué implementos están estancados** (CA-40.05). Se derivan de los contadores vigentes de los pares del ejercicio en lugar de persistirse con la alerta: entre que se emite y se lee, los contadores pueden moverse, y lo que hay que enseñar es el estado de hoy. Con un solo implemento estancado el bloque no se presenta y el texto es el de siempre. El contador que la narrativa cita es el **mayor** entre los pares: la meseta del ejercicio es una conjunción, así que se alcanza cuando el último par cruza el umbral.

**Payload / Parámetros (Input):**

```json
{
  "alert_id": "INTEGER"
}
```

**Respuesta / Salida (Output Esperado):**

```json
{
  "alert_id": "INTEGER",
  "type": "TEXT",
  "level": "TEXT",
  "entity_name": "TEXT",
  "message": "TEXT",
  "trigger_data": {
    "stalled_pairs": [
      {
        "equipment_type_name": "TEXT // Solo en PLATEAU. Los implementos que alcanzaron el umbral efectivo",
        "sessions_without_progression": "INTEGER"
      }
    ]
  },
  "causal_analysis": "TEXT // Explicación en lenguaje natural. Cuando el umbral depende de la dificultad del ejercicio, justifica por qué el sistema esperó lo que esperó. En PLATEAU con más de un implemento estancado, los nombra: una meseta sin la entidad concreta que la origina no es accionable",
  "suggested_actions": [
    {
      "kind": "TEXT // Acción concreta resuelta por el motor",
      "text": "TEXT // Redacción de lo que el ejecutante puede hacer",
      "target": "OBJECT | null // Destino del acceso directo. null cuando la acción no es navegable (revisar técnica, dejar repeticiones en reserva)"
    }
  ]
}
```

> **HU-53 — alerta de estancamiento (CA-53.08, CA-53.16).** `suggested_actions` nunca está vacía. Las demás familias proponen una acción; `PLATEAU` propone hasta tres, numeradas y en este orden, sin ningún peso numérico ni incremento:
> 1. «Revisar descanso, técnica y esfuerzo (RIR) en las series.» — sin destino;
> 2. «Bajar el peso un escalón y volver a construir de 8 a 12 repeticiones.» — sin destino; se omite si el par estancado no lleva carga externa;
> 3. «Cambiar a la alternativa del puesto.» — destino `TrainingPlan`, acceso «Cambiar a la alternativa →»; solo si el puesto tiene alternativa.
>
> **HU-54 — progresión lenta sin número (CA-54.02).** `LOW_PROGRESSION_RATE` propone **las mismas tres acciones** que `PLATEAU`, con las mismas condiciones —la 2 se omite sin carga externa y la 3 si el puesto no tiene alternativa—, también en nivel de crisis. Se retiran «Prueba subir 2.5 kg…» y el cambio de alternativa como acción única: ninguna alerta sugiere un peso ni un incremento.
>
> El titular de `PLATEAU` es «Llevas N sesiones con X kg sin sumar repeticiones en ninguna serie», con el peso de trabajo del par en su unidad de captura (kg o lb, HU-30), o «Llevas N sesiones con tu peso corporal sin sumar repeticiones en ninguna serie» sin carga externa. Reemplazan a las acciones correctivas escalonadas (extender repeticiones antes de subir carga, cambiar a la alternativa, rotar la versión). La alerta se resuelve sola en cuanto el contador se reinicia.
>
> **HU-53 — caída de volumen (CA-53.11).** Al evaluar `TONNAGE_DROP` —al cerrar y en este detalle— los pares que en el microciclo evaluado subieron el peso de trabajo (`weight_raised = 1`) o tuvieron un «Peso ajustado», y los del rango 8–12 que bajaron el peso después de la primera serie (CA-60.08), no entran en la comparación de ninguno de los dos microciclos. Umbrales y niveles sin cambio.

**Destinos posibles de `suggested_actions[].target`** — todos reutilizan rutas existentes, no se crean pantallas nuevas:

| Destino | Ruta | Se propone cuando |
| --- | --- | --- |
| `ExerciseHistory` | `exercise-history/{exerciseId}` | La acción es sobre un ejercicio concreto. Desde HU-54 ninguna familia lo propone (la progresión lenta ya no sugiere subir carga); el destino se conserva |
| `TrainingPlan` | `training-plan` | La acción es sobre la composición o el volumen del plan (cambiar por la alternativa del puesto, ajustar volumen, retomar el módulo) |

---

#### Umbrales, ventanas y justificación de las cinco familias

Los valores viven en un único punto del código, `AlertThresholdRule`. Esta tabla es su transcripción.

| Familia | Alerta | Crisis | Ventana | Justificación |
| --- | --- | --- | --- | --- |
| **Tasa de progresión** | Ponderada por dificultad del ejercicio | Ponderada por dificultad | 6 semanas, mínimo 3 sesiones clasificadas | Cuatro semanas no distinguen una racha mala de un estancamiento. El mínimo de observaciones evita que una tasa calculada sobre una o dos sesiones se trate como tendencia |
| **RIR fuera de rango** | RIR promedio < 0.5 o > 1.8 | — (nivel único) | 3 sesiones consecutivas | Con dos sesiones, una jornada de mal sueño ya bastaba para disparar. Sobre los umbrales, ver la nota de escala más abajo |
| **Adherencia semanal** | < 60% durante 2 semanas consecutivas | < 60% durante 3+ semanas | Semanal, mirando 4 semanas atrás | Una semana mala no es un problema de adherencia; es una semana mala |
| **Caída de tonelaje** | Caída > 15% | Caída > 25% | 2 microciclos consecutivos | El 10% anterior cabía dentro de la fluctuación normal entre microciclos |
| **Inactividad por módulo** | > 14 días naturales | > 21 días naturales | Días naturales | A los 10 días aún no hay pérdida de adaptación que reportar |

**Ponderación de la tasa de progresión por dificultad del ejercicio.** La dificultad es el atributo `exercise.progression_difficulty` introducido en HU-32. Un ejercicio difícil de progresar no se juzga con la vara de uno fácil:

| Dificultad | Umbral de alerta | Umbral de crisis |
| --- | :---: | :---: |
| `LOW` | < 40% | < 20% |
| `MEDIUM` | < 35% | < 15% |
| `HIGH` | < 25% | < 10% |

**Nota de escala en la familia RIR.** El criterio de origen de HU-33 fijaba la condición en `RIR promedio < 1.5 o > 3.5`, valores propios de una escala de RIR 0–5. En este sistema el RIR se captura en escala **0–2** (`RegisterSetUseCase` valida `rir in 0..2`). Aplicados literalmente, `> 3.5` sería inalcanzable —la mitad de "estímulo insuficiente" de la familia dejaría de emitir en silencio— y `< 1.5` cubriría el rango de trabajo normal, disparando en casi toda rutina. Se conservan por tanto los umbrales `0.5` y `1.8`, que son los calibrados contra la escala real, y de la revisión se aplica el cambio que sí corresponde al criterio: la ampliación de la ventana de 2 a 3 sesiones consecutivas.

**Ventana incompleta.** Cuando no existe historial suficiente para completar la ventana de una familia, esa familia no evalúa y **no** se emite ninguna alerta de datos insuficientes.

---

### 2.9. Módulo: `Flujo J — Ajustes y Respaldo`

---

#### `J1-T1`: Actualizar Frecuencia Semanal Objetivo

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: selecciona un nuevo valor en el selector de frecuencia semanal en J1.`
- **Descripción:** El sistema actualiza `profile.weekly_frequency`. El cambio afecta inmediatamente el cálculo del Índice de Adherencia.

**Payload / Parámetros (Input):**

```json
{
  "weekly_frequency": "INTEGER [4, 5, 6] // Obligatorio."
}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `profile.weekly_frequency actualizado. Vista J1 refleja el nuevo valor seleccionado.`

---

#### `J1-T2`: Actualizar Umbral Base de Estancamiento

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: toca los controles − / + del umbral base de estancamiento en la sección Entrenamiento de J1.`
- **Descripción:** El sistema actualiza `profile.plateau_base_threshold` en pasos de 1 dentro del rango 3 a 15. Los controles se deshabilitan en los extremos del rango. El desglose por dificultad (Baja / Media / Alta) se recalcula en vivo. El cambio rige desde la siguiente evaluación de progresión: **no** recalcula estados ya asignados ni reinicia contadores acumulados.

**Payload / Parámetros (Input):**

```json
{
  "plateau_base_threshold": "INTEGER [3..15] // Obligatorio. Default 10 (HU-46; antes 5)."
}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `profile.plateau_base_threshold actualizado. J1 refleja el nuevo valor y el desglose recalculado: Baja x1, Media x1.5 y Alta x2, redondeando hacia arriba.`

- **Estado de Error (fuera de rango):** `El valor se rechaza en la capa de dominio, no se persiste y J1 muestra el mensaje "El umbral debe estar entre 3 y 15".`

> **HU-46.** El valor por defecto en una instalación nueva es **10** (antes 5), con desglose Baja → 10 · Media → 15 · Alta → 20. El rango sigue siendo 3 a 15 y los multiplicadores no cambian (CA-46.07).

---

#### `J2-T1`: Exportar Respaldo (Backup)

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: toca "Exportar datos" en J2 tras leer la advertencia de contenido no cifrado.`
- **Descripción:** El sistema serializa todos los datos de la base de datos local en formato JSON con metadatos de versión y genera un archivo de backup en el almacenamiento del dispositivo. El proceso debe completarse en menos de 10 segundos para historial de hasta 2 años.
- **Formato `schemaVersion: 23` desde HU-58.** El respaldo lleva `cardio_week` y `cardio_week_routine`: lo previsto de cada semana (CA-58.13). Un respaldo 22 se rechaza diciendo que no registra los minutos previstos de cada semana.
- **Formato `schemaVersion: 22` desde HU-57.** `plan_cardio` lleva el tiempo propio y `session_cardio`, si la bicicleta se añadió solo a esa sesión (CA-57.16). Un respaldo 21 se rechaza diciendo que no registra los tiempos propios de bicicleta.
- **Formato `schemaVersion: 21` desde HU-56.** `plan_cardio` lleva el tiempo de cada etapa. Las sesiones completadas no viajan aparte: se cuentan desde `session_cardio` (CA-56.13). Un respaldo 20 se rechaza diciendo que no registra los tiempos de cada etapa.
- **Formato `schemaVersion: 20` desde HU-55.** Además de lo anterior, el respaldo lleva `plan_cardio` y `session_cardio`: la bicicleta de cada rutina y su registro por sesión, con tipo, tiempo realizado y previsto (CA-55.17). Un respaldo 19 se rechaza diciendo que no registra la bicicleta. `cardio_countdown` no se exporta: solo significa algo en ese teléfono y ese arranque.
- **Formato `schemaVersion: 19` desde HU-49.** Además de lo anterior, el respaldo lleva `exercise.body_weight_percent` y `exercise_one_rm.achieved_on`, que viajan solas porque el volcado es por cursor (CA-49.10). Un respaldo **18** se rechaza con un mensaje propio: no registra el peso corporal movido ni la fecha de cada 1RM, y ninguno de los dos se deriva (el porcentaje es una decisión; la fecha es `NOT NULL`). El 17 conserva su mensaje (sin categoría de movimiento, HU-46).
- **Formato `schemaVersion: 16` desde HU-42.** El respaldo incluye `exercise_one_rm` —el 1RM de cada par `(ejercicio, equipamiento)`—, que entra al volcado detrás de `exercise` y de `equipment_type`, como sus claves foráneas exigen. El formato 15 de HU-41 ya incluía el catálogo de zonas con su orden, la **jerarquía principal/secundaria** de cada ejercicio y el **equipamiento sugerido** de cada asignación del plan.
- **Los formatos anteriores se rechazan**, el 15 incluido, y con un mensaje que nombra su causa propia: no lleva el 1RM. El 1RM es un **récord acumulado**, no un derivado reconstruible —recalcularlo desde las series podría perder un máximo alcanzado en una serie ya purgada o restaurada parcialmente—, y CA-42.08 exige que el respaldo lo reproduzca **sin recalcularlo**. Aceptar un v15 dejaría la vista de `O1` vacía sobre un historial lleno de series que sí calificaron. Los formatos más antiguos siguen cayendo por lo primero que les falta: el equipamiento de las series (CA-39.12).

**Payload / Parámetros (Input):**

```json
{}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `Archivo JSON generado con todos los datos. Metadatos incluyen versión del esquema (16) y fecha de exportación. Opciones para compartir el archivo vía apps del sistema.`
- **Ampliación de HU-39:** el respaldo incluye `exercise_equipment` —las opciones de equipamiento de cada ejercicio— y el `equipment_type_id` de cada fila de `exercise_set`, que viaja con el resto de sus columnas. La tabla se inserta después de `exercise` y de `equipment_type`, como su clave foránea exige.
- **Ampliación de HU-40:** el respaldo incluye la **progresión de cada par** —estado, contador de sesiones sin progresión, racha y, desde HU-54, indicación de subida pendiente y peso dominado de cada `(ejercicio, equipamiento)`; la carga prescrita se retiró en HU-54 y la importación descarta esa clave si llega— y la tabla `session_exercise_progression` con la clasificación por implemento de cada sesión. Esta última se inserta después de `session_exercise` y de `equipment_type`. Un respaldo restaurado reproduce el estado del motor **par por par, sin recalcularlo**.
- **Ampliación de HU-42:** el respaldo incluye `exercise_one_rm`. Un respaldo restaurado reproduce los récords **tal cual, sin recalcularlos** desde el historial. Un archivo del formato vigente al que le falte la tabla se rechaza por incompleto, igual que si le faltara cualquier otra.

```json
{
  "file_path": "TEXT // Ruta del archivo generado",
  "file_size_kb": "INTEGER",
  "schema_version": 16,
  "export_date": "TEXT // ISO 8601",
  "record_counts": {
    "sessions": "INTEGER",
    "exercise_sets": "INTEGER",
    "alerts": "INTEGER"
  }
}
```

- **Estado de Error:** `Indicador de error con mensaje. Los datos originales permanecen intactos.`

> **HU-46.** Formato **18**. Viajan la categoría de ejercicios y rutinas y el conteo hacia la subida, sin tabla nueva: el mecanismo vuelca columnas por cursor (CA-46.19).

---

#### `J3-T1`: Importar Respaldo (Restore)

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: selecciona un archivo de backup, lo valida y confirma explícitamente el reemplazo de todos los datos actuales en J3.`
- **Descripción:** El sistema valida el formato y la versión del esquema del archivo. Si es válido y el ejecutante confirma, reemplaza todos los datos actuales con los del backup. Si el proceso falla, ejecuta rollback automático preservando los datos originales. El proceso debe completarse en menos de 10 segundos.

**Payload / Parámetros (Input):**

```json
{
  "file_uri": "TEXT // URI del archivo de backup seleccionado desde el sistema de archivos.",
  "confirmed": "BOOLEAN // Obligatorio: true. El ejecutante debe confirmar explícitamente el reemplazo."
}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `Todos los datos restaurados. Navegación a B1 con los datos del backup. El sistema opera con el estado restaurado.`

```json
{
  "restored_schema_version": "INTEGER",
  "navigation": "B1"
}
```

- **Estado de Error (formato inválido):** `Mensaje de error al validar. No se ejecuta la restauración. Los datos actuales no se alteran.`
- **Estado de Error (fallo durante restauración):** `Rollback automático. Los datos originales se preservan. Mensaje de error al ejecutante.`
- **Compatibilidad de formato:** `Se acepta ÚNICAMENTE el formato vigente (14). Todo formato anterior se rechaza por completo con un mensaje explícito, en lugar de importarse parcialmente.`
- **Estado de Error (formato anterior):** `ERR_BACKUP_NO_EQUIPMENT. El mensaje nombra la causa: el respaldo se generó con una versión anterior y no incluye el equipamiento de las series ni la progresión por par, de modo que no puede restaurarse. Nada se importa.`
- **Estado de Error (formato posterior):** `ERR_BACKUP_VERSION_UNSUPPORTED. Un respaldo de un build más nuevo no tiene esa causa concreta y se rechaza por número de versión, que es lo único que se sabe de él.`

> **Por qué el rechazo es total.** Hasta HU-38 se aceptaban los formatos 11 y 8 porque lo que les faltaba era derivable: `tree_state` se reconstruye entero desde el historial restaurado (`N1-T1`), así que restaurar sin él nunca dejaba un estado inválido. **El equipamiento de la serie no se deriva de nada**: un respaldo anterior no dice con qué implemento se hizo cada serie, y `exercise_set.equipment_type_id` es `NOT NULL`. Aceptarlo exigiría inventar un valor por serie, que es exactamente la importación parcial que HU-39 prohíbe. Con el rechazo, los caminos de importación de v8 y v11/v12 se retiraron del código: importación inalcanzable es una promesa que la aplicación ya no cumple.
>
> **El formato 13 se rechaza por el mismo argumento.** Su `exercise_progression` está claveada solo por `exercise_id` y no dice con qué implemento se acumuló cada estado. Ahora `equipment_type_id` es `NOT NULL` y encabeza la clave primaria junto a `exercise_id`, así que aceptarlo obligaría a inventar un implemento por fila — y la restauración tiene que reproducir el estado del motor par por par **sin recalcularlo**.

> **HU-46.** Se acepta solo el formato 18. Un respaldo 17 se rechaza con un mensaje propio: no registra la categoría de movimiento, que es una decisión y no un cálculo. La importación de respaldos anteriores queda fuera de alcance (CA-46.19).

---

### 2.10. Módulo: `Flujo N — Árbol de Entrenamiento`

*Flujo de una sola pantalla, alcanzable exclusivamente desde `B1-T8`. **No produce efectos sobre ningún otro contenedor:** no altera la determinación de sesión, no genera alertas, no modifica ningún KPI y ningún componente del motor de decisión lee su estado. Es la excepción de alcance declarada en ADR-020 — puramente visual y de dependencia unidireccional. **Desde HU-38** la pantalla presenta el árbol como modelo tridimensional con una representación nativa de respaldo, y gana la única interacción de cámara del sistema (`N1-T3`); ninguna de las dos cosas amplía la frontera: el estado que se presenta y su origen no cambiaron (ver ADR-021).*

---

#### `N1-T1`: Recalcular y Mostrar el Estado del Árbol

- **Tipo de Trigger (Entrada):** `Automático: al componerse N1. También se dispara al cerrar una sesión (E4-T1), en cada emisión del cambio de día —después de B1-T7— y tras restaurar un respaldo (J3-T1).`
- **Descripción:** Deriva las dos dimensiones del árbol del historial de sesiones y las persiste antes de presentarlas. **Recalcular antes de observar** es lo que garantiza que lo mostrado nunca sea un valor rancio, aunque la aplicación llevara horas abierta sin cruzar la medianoche.
  - **Etapa (la forma):** por total de sesiones `COMPLETED` e `INCOMPLETE` — Semilla 0 · Brote 1–9 · Joven 10–29 · Maduro 30+. **Nunca retrocede** cualquiera que sea la salud.
  - **Salud (el color):** por días naturales `d` desde la última sesión — `d ≤ 2` → 100 · `2 < d < 14` → descenso lineal · `d ≥ 14` → 0. El corte de 14 se alinea con el umbral de crisis de `ROUTINE_INACTIVITY`, que mide inactividad **por rutina** frente a la medida **global** del árbol: son complementarias y no se acoplan.
- **Qué cuenta como entrenamiento:** sesiones `COMPLETED` e `INCOMPLETE`; **no** las `IN_PROGRESS`. Los días registrados en `day_skip` **no protegen al árbol** — omitir un día lo marchita igual que no abrir la aplicación. Una sesión reasignada temporalmente (`B1-T3`) cuenta como cualquier otra: al árbol le da igual **qué** rutina se entrenó.
- **Sin historial:** la etapa es Semilla y **no se presenta conteo de días** — no hay referencia contra la cual contar, y la salud se muestra en 100 para no castigar a quien todavía no ha tenido oportunidad de entrenar.
- **Modo de fallo:** *best-effort*. Si el recálculo falla, se presenta lo último persistido, que sigue siendo una lectura válida del historial; la pantalla nunca queda vacía y el fallo no interrumpe el cierre de sesión ni el arranque. El cálculo no bloquea la interfaz (RNF01).
- **Dos representaciones del mismo estado (HU-38):** El estado que este trigger produce **no cambió**. Lo que cambió es que la pantalla lo dibuja de dos formas posibles, y la elección no la hace el ejecutante ni el dominio:
  - **Modelo 3D** (por defecto) — WebView con Three.js empaquetado, rotable, con interpolación continua entre estados de salud.
  - **Ícono vectorial nativo** (fallback **permanente**) — la representación de HU-37, cuando el WebView no está disponible, su versión es anterior a la mínima soportada o el render falla.

  La sustitución es **silenciosa y sin mensaje de error**: el ícono está presente desde el primer instante y el modelo 3D aparece encima con un fundido cuando reporta su primer fotograma. La pantalla nunca queda en blanco y el puntaje, los días y el mensaje contextual se presentan igual en ambos casos. **La tarjeta de Inicio (`B1-T8`) es siempre nativa** — nunca aloja un WebView (RNF01).
- **Contrato del puente nativo ↔ web (HU-38):**

  | Dirección | Mecanismo | Firma | Comportamiento ante fallo |
  | --- | --- | --- | --- |
  | Nativo → Web | `WebView.evaluateJavascript` | `window.tensionTree.setState(healthScore: Int 0-100, stageCode: 'SEED'\|'SPROUT'\|'YOUNG'\|'MATURE')` | Un código de etapa desconocido cae en `SEED`, igual que `TreeGrowthStage.fromCode`. Una excepción dentro del render se reporta como `onFailure`. |
  | Web → Nativo | Objeto `@JavascriptInterface` `TreeBridge` | `onReady()` · `onFailure(reason: String)` | `onReady` habilita el modelo 3D. `onFailure` — incluso después de `onReady`, si muere el proceso de render — devuelve la pantalla al ícono nativo. `reason` es diagnóstico y **no se presenta al ejecutante**. |

  El puente **no transporta datos de dominio** en dirección web → nativo: el código web no devuelve información al sistema, solo dos señales sobre la disponibilidad del render. La calidad de render y el tema claro/oscuro **no** viajan por `setState`: entran como *query string* al cargar el asset, porque son propiedades del dispositivo y del sistema y se fijan una vez. Si `onReady` no llega dentro del margen previsto, el fallback se activa por timeout — es la última red, para los fallos que ni el WebView ni el JavaScript alcanzaron a reportar.

**Payload / Parámetros (Input):**

```json
{}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `N1 presenta el árbol en el área principal, su etapa, el puntaje de salud, los días desde el último entrenamiento y un mensaje contextual.`

```json
{
  "growth_stage": "TEXT // SEED | SPROUT | YOUNG | MATURE",
  "health_score": "INTEGER // 0-100",
  "days_since_last_session": "INTEGER | null // null = sin historial; entonces la línea de días no se presenta",
  "navigation": "ninguna"
}
```

---

#### `N1-T2`: Volver a Inicio

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: retroceso nativo de la barra superior de N1.`
- **Descripción:** **Única acción de navegación de la pantalla.** N1 no tiene formularios, ni modales, ni acciones destructivas: aquí no se decide nada, solo se mira.

**Payload / Parámetros (Input):**

```json
{}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `Navegación a B1. Ningún cambio de estado del sistema.`

```json
{
  "navigation": "B1"
}
```

#### `N1-T3`: Rotar la Cámara del Árbol

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: arrastre de un dedo o pinza de dos dedos sobre el área del árbol en N1. Solo disponible con el modelo 3D presente — con el fallback nativo el área no es interactiva.`
- **Descripción:** Mueve la cámara alrededor del árbol. **No produce ningún efecto de estado**: no escribe, no navega y no altera lo que la pantalla presenta. Es la única interacción nueva que HU-38 introduce en todo el sistema.
  - **Arrastre horizontal:** órbita alrededor del eje del árbol, **sin límite** — girar en redondo no pierde nada de vista.
  - **Arrastre vertical:** elevación, **acotada** entre −10° y +55°. Ni por debajo del suelo ni cenital.
  - **Pinza:** zoom, **acotado** a una banda proporcional al encuadre de la etapa. El extremo cercano queda muy por encima del radio de la copa, de modo que **la cámara no puede atravesar el árbol**.
  - **Paneo:** **no existe.** El objetivo de la cámara es fijo en el eje del árbol. Un paneo acotado y un paneo ausente son indistinguibles para el ejecutante, y el ausente no puede tener un defecto de límites.
- **Aislamiento del gesto:** El arrastre **no propaga scroll** ni al documento web —barras ocultas, scroll bloqueado— ni a la pantalla nativa, que además no tiene contenedor desplazable.
- **Persistencia de la cámara:** **ninguna, por construcción.** El estado de la cámara vive en el WebView, el WebView se destruye al salir de la pantalla y al volver se crea uno nuevo. **Al reentrar, la cámara está en su posición inicial** porque no hay nada que sobreviva, no porque se reinicie.

**Payload / Parámetros (Input):**

```json
{}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `La cámara se desplaza dentro de sus límites. Ningún cambio de estado del sistema, ninguna navegación, ninguna escritura.`

```json
{
  "navigation": "ninguna",
  "state_change": "ninguno"
}
```

---

### 2.11. Módulo: `Flujo O — 1RM Estimado`

*Flujo de una sola pantalla, alcanzable exclusivamente desde `G1-T4`. **No produce efectos sobre ningún otro contenedor:** no escribe nada, no genera alertas, no modifica ningún KPI y ningún componente del motor de decisión lee su estado. Sigue el modelo de aislamiento que ADR-020 declaró para el árbol, con una diferencia que conviene tener presente: el valor que presenta **no es derivable en caliente**, se acumula al registrar cada serie (`E2-T1`) y por eso el respaldo lo transporta en lugar de recalcularlo. La corrección de la última serie (`E2-T2`) lo reconstruye para el par corregido desde sus series que califican, y puede bajar.*

---

#### `O1-T1`: Consultar el 1RM Estimado

- **Tipo de Trigger (Entrada):** `Automático: al componerse O1.`
- **Descripción:** Presenta el 1RM de cada par `(ejercicio, equipamiento)` que tiene récord, **una tarjeta por ejercicio** y en orden **alfabético** por nombre. No recalcula nada: el récord ya está persistido —reconstruido desde las series de referencia sobre su **carga real** (HU-49)—, así que aquí solo se lee.
  - **Solo lo entrenado, y solo lo que califica.** La lista son exactamente las filas de `exercise_one_rm`. Un ejercicio del Diccionario sin ninguna serie no aparece; un ejercicio entrenado cuyas series nunca cumplieron la condición tampoco; y un implemento entrenado sin serie que califique **no se presenta como opción**, aunque otro implemento del mismo ejercicio sí tenga valor. **Nunca se muestra un cero ni un guion:** si no hay dato, no hay fila.
  - **Implementos dentro de la tarjeta.** Se presentan en el orden declarado del catálogo de equipamiento, el mismo de `D5-T1`. El primero queda activo al abrir. Un ejercicio con **un solo** implemento con récord lo presenta como etiqueta no interactiva y muestra su valor directamente, sin exigir selección.
  - **Doble unidad siempre.** El valor se presenta en kilogramos **y** en libras a la vez, sin conmutador, con el factor vigente del sistema (0.45359237). La presentación **no depende** de la `capture_unit` con la que se registró la serie.
  - **Fuerza relativa (HU-49, CA-49.03).** Bajo el valor en Kg y Lb: «N.NN× tu peso corporal» —1RM ÷ peso corporal vigente en la fecha en que se alcanzó el récord, dos decimales, sin unidad— y, en texto secundario, «con X kg el DD/MM/AAAA». Se calcula al leer (`OneRmRule.relativeStrength`); sin peso registrado para esa fecha, no se muestra. No se presentan las repeticiones de la serie.
- **Estado vacío:** cuando no hay ninguna fila —sin sesiones, o con sesiones cuyas series nunca calificaron— la pantalla **enuncia la condición de cálculo** (10 repeticiones con RIR 1) en lugar de dejar una lista en blanco. El vacío real se distingue de la carga: el mensaje no se presenta antes de saber si hay datos.

**Payload / Parámetros (Input):**

```json
{}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `O1 presenta una tarjeta por ejercicio con récord, con sus implementos y el valor del activo.`

```json
{
  "exercises": [
    {
      "exercise_id": "INTEGER",
      "exercise_name": "TEXT",
      "equipment": [
        {
          "equipment_type_id": "INTEGER",
          "equipment_type_name": "TEXT",
          "one_rm_kg": "REAL // Canónico. Las libras se derivan en presentación.",
          "achieved_on": "TEXT // YYYY-MM-DD. Fecha de la sesión que fijó el récord (HU-49).",
          "body_weight_kg": "REAL | null // Peso corporal vigente en achieved_on.",
          "relative_strength": "REAL | null // one_rm_kg ÷ body_weight_kg. null sin peso vigente."
        }
      ]
    }
  ],
  "navigation": "ninguna"
}
```

---

#### `O1-T2`: Seleccionar Implemento dentro de una Tarjeta

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: toca un chip de implemento en una tarjeta de O1. Solo disponible cuando el ejercicio tiene dos o más implementos con récord.`
- **Descripción:** Cambia el valor que la tarjeta muestra, **en su sitio**. No navega, no escribe y no recompone la lista: un ejercicio sigue siendo una tarjeta y la lista no se multiplica por implemento. La selección es estado de presentación y **no se persiste**; al volver a entrar, cada tarjeta arranca de nuevo en su primer implemento.

**Payload / Parámetros (Input):**

```json
{
  "exercise_id": "INTEGER",
  "equipment_type_id": "INTEGER"
}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `La tarjeta presenta el 1RM del par elegido. Ningún cambio de estado del sistema, ninguna navegación, ninguna escritura.`

```json
{
  "navigation": "ninguna",
  "state_change": "ninguno"
}
```

---

#### `O1-T3`: Volver a Métricas

- **Tipo de Trigger (Entrada):** `Acción del ejecutante: retroceso nativo de la barra superior de O1.`
- **Descripción:** **Única acción de navegación de la pantalla.** O1 no tiene formularios, ni modales, ni acciones destructivas: aquí no se decide nada, solo se mira.

**Payload / Parámetros (Input):**

```json
{}
```

**Respuesta / Salida (Output Esperado):**

- **Estado de Éxito:** `Navegación a G1. Ningún cambio de estado del sistema.`

```json
{
  "navigation": "G1"
}
```

---

---

## 3. Manejo de Errores y Excepciones

*Define la estructura estandarizada que el sistema devolverá cuando una interacción falle, y los códigos específicos de error.*

### 3.1. Estructura Estándar de Error

*Formato unificado presentado al ejecutante en caso de fallo, sin importar el trigger.*

```json
{
  "error_code": "TEXT // Código interno del error (ver §3.2)",
  "message": "TEXT // Mensaje legible en español para mostrar al ejecutante",
  "field": "TEXT | null // Campo específico que falló la validación (para errores de formulario). null para errores de sistema."
}
```

### 3.2. Diccionario de Códigos de Error

| **Código de Error** | **Escenario de Fallo** | **Acción Sugerida (para la capa de presentación)** |
| --- | --- | --- |
| `ERR_VALIDATION_WEIGHT` | Peso ingresado es < 0 o no es un número válido | Mostrar error inline bajo el campo. Deshabilitar botón de confirmar. |
| `ERR_VALIDATION_REPS` | Repeticiones ingresadas son < 1 o no son entero válido | Mostrar error inline bajo el campo. Deshabilitar botón de confirmar. |
| `ERR_VALIDATION_RIR` | RIR no está en el rango [0, 2] | Mostrar error inline. El selector de chips RIR previene este estado; solo ocurre en entrada manual. |
| `ERR_RAISE_REQUIRED` | La primera serie de un par con la subida pendiente lleva un peso igual o menor que el dominado (`E2-T1`, `E2-T2`, HU-54) | No se persiste. Mensaje junto al campo de peso, que conserva lo tecleado: «Ya dominaste X: sube el peso para registrar esta serie», con X en la unidad de captura activa. |
| `ERR_BALLAST_REQUIRED` | La primera serie de un par sin carga externa con la subida pendiente llega sin lastre previo en la sesión (`E2-T1`, `E2-T2`, HU-54) | No se persiste. «Ya dominas tu peso corporal: agrega lastre con «Peso Añadido» para registrar esta serie». |
| `ERR_LOWER_REQUIRED` | La segunda serie de un par tras una serie 1 por debajo de 8 con carga externa no baja el peso (`E2-T1`, `E2-T2`, HU-54) | No se persiste. «Baja el peso: en la primera serie no llegaste a 8 repeticiones con X». |
| `ERR_VALIDATION_PROFILE` | Peso o altura ≤ 0 | Mostrar error inline bajo el campo afectado. |
| `ERR_SESSION_ALREADY_ACTIVE` | Se intenta iniciar una sesión cuando ya existe una `IN_PROGRESS` | Mostrar la tarjeta "Reanudar Sesión" en B1. Deshabilitar "Iniciar Sesión". |
| `ERR_REASSIGN_SESSION_ACTIVE` | Se intenta reasignar temporalmente la rutina (`B1-T3`) con una sesión `IN_PROGRESS` | La acción no se compone con sesión activa: B1 muestra "Reanudar Sesión", que no la aloja, y E1 no la ofrece. Si llega a la capa de datos, mostrar Snackbar: la rutina queda fijada al iniciar la sesión. |
| `ERR_SKIP_SESSION_HAS_SETS` | Se intenta cancelar el día (`B1-T5`) con al menos una serie registrada | B1 ya presenta la acción deshabilitada con el motivo. Si llega a la capa de datos, mostrar Snackbar: reanudar la sesión y cerrarla como incompleta. |
| `ERR_CLOSE_WITHOUT_SETS` | Se intenta cerrar (`E4-T1`) una sesión sin ninguna serie | E4 ya presenta el botón de confirmar deshabilitado con el motivo. Si llega a la capa de datos, mostrar Snackbar: cancelar el día desde B1. |
| `ERR_EXERCISE_NOT_IN_DICT` | Se intenta registrar un ejercicio que no existe en `exercise` | Estado inválido — previsto por la arquitectura. Log de error interno. |
| `ERR_DEASSIGN_SESSION_ACTIVE` | Se intenta desasignar un ejercicio del plan con sesión activa de esa versión | Deshabilitar el botón de eliminar en D4. Mostrar tooltip explicativo. |
| `ERR_BACKUP_FORMAT_INVALID` | El archivo de backup seleccionado no tiene el formato JSON esperado o está corrupto | Mostrar mensaje de error en J3. No ejecutar restauración. |
| `ERR_BACKUP_VERSION_UNSUPPORTED` | La versión del esquema del backup es incompatible con la versión actual | Mostrar mensaje de error con la versión detectada. No ejecutar restauración. |
| `ERR_EXERCISE_NAME_DUPLICATE` | Se intenta crear un ejercicio con un nombre ya existente | Mostrar error en D5 vía Snackbar. Desde HU-39 el nombre es único **por sí solo**: el implemento no forma parte de la identidad del ejercicio, así que un nombre repetido con otro equipamiento tampoco se admite. |
| `ERR_PRIMARY_ZONE_REQUIRED` | Se intenta guardar un ejercicio sin ninguna zona muscular principal (`D5-T1`, `D2-T1`) | El botón de guardar ya está deshabilitado sin principales. Si llega a la capa de datos, mostrar error inline **en el campo de zonas principales**, que es donde se incumple: «Elige al menos una zona principal». Las secundarias son opcionales. |
| `ERR_ZONE_IN_BOTH_LISTS` | Se intenta poner una zona como principal y secundaria del mismo ejercicio (`D5-T1`, `D2-T1`) | El diálogo ya la ofrece marcada y no seleccionable. Si llega a la capa de datos, mostrar error inline: la clave primaria de `exercise_muscle_zone` hace el estado irrepresentable, así que el rechazo protege el mensaje, no el dato. |
| `ERR_SUGGESTION_NOT_ADMITTED` | Se intenta fijar como equipamiento sugerido del plan uno que el ejercicio no admite (`D6-T1a`, `D4-T2`) | El selector solo ofrece las opciones admitidas. Si llega a la capa de datos, rechazar sin escribir y nombrar el implemento y el ejercicio. |
| `ERR_SUGGESTION_REQUIRED` | Se intenta asignar un ejercicio al plan sin elegir equipamiento sugerido (`D4-T2`) | El botón de asignar ya está deshabilitado sin sugerencia. La columna es `NOT NULL`: no se persiste la asignación sin ella. |
| `ERR_EQUIPMENT_SUGGESTED_BY_PLAN` | Se intenta retirar de un ejercicio una opción de equipamiento que alguna asignación del plan tiene como sugerencia (`D2-T1`) | Impedir mientras esa asignación exista, y **nombrar la rutina**: un «no se puede» sin decir dónde obliga a buscar a mano. Se comprueba después de la última opción y de las series registradas, por orden de coste de reparación. |
| `ERR_EQUIPMENT_REQUIRED` | Se intenta guardar un ejercicio sin equipamiento (`D5-T1`), retirar la última opción de uno existente (`D2-T3`) o registrar una serie sin implemento (`E2-T1`) | El botón correspondiente ya está deshabilitado con la selección vacía. Si llega a la capa de datos, mostrar error inline en el campo de equipamiento: el atributo es obligatorio y no admite lista vacía. |
| `ERR_EQUIPMENT_HAS_SETS` | Se intenta retirar de un ejercicio un equipamiento con el que ya hay series registradas (`D2-T3`) | La casilla se presenta con candado. Mostrar mensaje inline que nombra el implemento: la serie es inmutable y no puede quedar apuntando a un equipamiento que el ejercicio dejó de admitir. |
| `ERR_EQUIPMENT_NAME_REQUIRED` | Se intenta crear un implemento con el nombre vacío o solo con espacios (`D5-T2`) | Mostrar «Escribe el nombre del implemento» bajo el campo, sin cerrar el diálogo. Desaparece al editar el campo. |
| `ERR_EQUIPMENT_NAME_TOO_LONG` | Se intenta crear un implemento cuyo nombre normalizado supera 50 caracteres (`D5-T2`) | Mostrar «El nombre no puede superar 50 caracteres» bajo el campo, sin cerrar el diálogo. Desaparece al editar el campo. |
| `ERR_EQUIPMENT_NAME_DUPLICATE` | Se intenta crear un implemento con el nombre de otro ya existente, sembrado o creado, ignorando mayúsculas, tildes y espacios sobrantes (`D5-T2`) | Mostrar «Ese implemento ya existe» bajo el campo, sin cerrar el diálogo. Desaparece al editar el campo. |
| `ERR_BACKUP_NO_EQUIPMENT` | El respaldo seleccionado se generó con un formato anterior a 13 y no incluye el equipamiento de las series | Mostrar mensaje explícito en J3 nombrando la causa. No ejecutar restauración, ni total ni parcial. |

---

## 4. Limitaciones y Restricciones de Interfaz

*Define las barreras de protección de las interfaces para evitar abusos o inconsistencias sistémicas.*

- **Sesión única concurrente:** `El sistema solo permite una sesión con status = 'IN_PROGRESS' en cualquier momento. Si existe una sesión activa, el botón "Iniciar Sesión" en B1 se reemplaza por el botón "Reanudar Sesión". No es posible crear una nueva sesión sin cerrar la activa.`
- **Tamaño mínimo de elemento interactivo:** `Todo elemento táctil (botón, campo, fila de lista, chip) debe tener un área de toque mínima de 48 × 48 dp (RNF-06). Los elementos visualmente más pequeños amplían su área de toque mediante padding invisible.`
- **Un día, una rutina:** `week_day.routine_id apunta a una rutina o a ninguna. Una rutina puede ocupar varios días de la semana; un día no puede ejecutar dos rutinas. Asignar a una rutina un día que pertenecía a otra lo traslada, y la rutina de origen lo pierde.`
- **Ninguna sesión sobrevive a su día:** `Una sesion IN_PROGRESS de un dia anterior se resuelve automaticamente (B1-T7) al arrancar la aplicacion o al cruzar la medianoche con ella abierta. No es posible reanudar la sesion de ayer.`
- **Una sesión por día:** `Un día se resuelve una sola vez, al cerrar una sesión con esa fecha o al cancelarlo. Resuelto, ni B1 ni B2 ofrecen iniciar nada hasta que llegue el siguiente día con rutina. No existe forma de ejecutar dos sesiones en la misma jornada.`
- **Reasignación única y temporal:** `Solo puede existir una fila en daily_routine_override. La reasignación aplica al día de su fecha y a ninguno más: no se ofrece reasignar por adelantado ni para varios días. Cambiar de forma permanente qué rutina corresponde a qué día no está expuesto en ninguna interfaz.`
- **Reasignación no disponible con sesión iniciada:** `La acción de reasignación vive en la tarjeta de sesión propuesta y en la de día de descanso, ninguna de las cuales se compone cuando existe una sesión IN_PROGRESS. No se presenta deshabilitada: no existe en ese estado.`
- **Tiempo máximo de ejecución de Backup/Restore:** `El proceso de exportación e importación de datos debe completarse en menos de 10 segundos para un historial de hasta 2 años (estimado: ~35,000 registros en exercise_set, base de datos < 5 MB) (RNF-18).`
- **Inmutabilidad de sesiones cerradas:** `Las sesiones con status = 'COMPLETED' o 'INCOMPLETE' no tienen ningún trigger de edición disponible. F2 (Detalle de Sesión Pasada) es estrictamente de solo lectura. Ninguna interfaz expone acciones de modificación retroactiva de series ya registradas.`
- **Ventana de corrección única (HU-47):** `Mientras la sesión está IN_PROGRESS, a lo sumo una serie es corregible: la más recientemente registrada de toda la sesión (E1-T4, E2-T2). Registrar cualquier serie mueve la ventana y la anterior queda inmutable; cerrar la sesión la cierra para siempre. Solo se corrigen peso, repeticiones/segundos, RIR y unidad de captura.`
- **Restricción de navegación durante sesión activa:** `Cuando el flujo E (Sesión Activa) está en curso, la barra de navegación global (Bottom Navigation) se oculta completamente. El único canal de salida del flujo de sesión es E4 (Confirmación de Cierre). No existe ningún trigger que permita abandonar la sesión sin cerrarla formalmente.`
- **Restricción de orientación:** `La interfaz opera exclusivamente en orientación vertical (portrait). El sistema no soporta modo horizontal (landscape). Si el dispositivo se rota, la vista se mantiene en portrait (RNF-07).`
- **El árbol no decide nada:** `N1 es de solo lectura y su estado no alimenta ninguna decision del sistema. Ningun componente del motor de decision —prescripcion de carga, cuenta para subir el peso, meseta, regresion, rotacion ciclica— lee el puntaje ni la etapa; el arbol no genera alertas ni modifica ROUTINE_INACTIVITY o LOW_ADHERENCE, y la adherencia semanal se calcula exactamente igual. La dependencia es unidireccional: el arbol lee del historial y nada del sistema lee del arbol (ADR-020).`
- **El WebView del árbol no sale de su archivo local:** `El WebView de N1 carga exclusivamente assets/tree/tree.html, empaquetado en el APK. Toda navegacion se rechaza en shouldOverrideUrlLoading y las cargas de red estan bloqueadas, pero la garantia de fondo no es esa: la aplicacion no declara el permiso INTERNET, de modo que la imposibilidad de alcanzar contenido remoto la impone el sistema operativo y no la configuracion. Three.js y el HTML viajan dentro del APK, sin CDN ni descarga en tiempo de ejecucion (RNF-09, ADR-021).`
- **La tarjeta de Inicio nunca aloja un WebView:** `B1-T8 presenta el arbol como icono vectorial nativo de forma permanente, tambien despues de HU-38. Es una restriccion de rendimiento (RNF-01), no una limitacion provisional: el WebView vive exclusivamente dentro de N1.`
- **El presupuesto de render manda sobre la fidelidad visual:** `Si el dispositivo no completa la carga y el render inicial del arbol 3D en menos de 1 segundo, o no sostiene la fluidez del gesto, el sistema degrada los graficos por codigo -sombras, luego esferas de la copa, luego segmentos del tronco, luego poligonos por primitiva- hasta cumplirlo. La degradacion es automatica y no se ofrece como ajuste al ejecutante. Ante conflicto entre fluidez y fidelidad, gana la fluidez (CA-38.06).`
- **La representación nativa del árbol no se elimina:** `El icono vectorial de HU-37 se conserva en el codigo de forma permanente como fallback de N1. Un dispositivo sin WebView, con WebView desactualizado o incapaz de renderizar contenido 3D presenta el icono sin mensaje de error, sin pantalla en blanco y sin perder ninguna informacion de la pantalla (CA-38.05, RNF-20).`
- **El árbol no tiene pestaña propia:** `N1 es una ruta nueva alcanzable solo desde la tarjeta de B1 (B1-T8). No se añade a la barra de navegacion inferior, que permanece visible durante la pantalla.`
- **Un tipo, un implemento:** `El catálogo equipment_type no admite valores compuestos ni disyunciones: cada fila nombra un implemento y no una alternativa entre varios. La alternativa vive en exercise_equipment —los implementos que el ejercicio admite— y la elección en exercise_set.equipment_type_id. Los agarres no son equipamiento: cuerda y barra en V son Polea, salvo «Polea con Cuerda» en el Pull-Over, donde la cuerda cambia el peso que se mueve (HU-59). Tampoco hay un implemento genérico: desde HU-52 no existe «Máquina» y cada máquina se nombra por lo que es. La única interfaz para crear tipos de equipamiento es «+ Nuevo implemento» del formulario de creación de ejercicio (D5-T2), con nombre normalizado, de hasta 50 caracteres y único sin distinguir mayúsculas, tildes ni espacios sobrantes; no existe interfaz para renombrar ni eliminar tipos.`
- **Ningún ejercicio sin equipamiento:** `Todo ejercicio declara al menos un implemento admitido, en la creación y en la edición. La validación vive en la capa Domain, la interfaz deshabilita el guardado con la selección vacía y la relación no se puede dejar vacía retirando opciones una a una.`
- **El equipamiento de la serie no se corrige:** `exercise_set es inmutable tras su creación —salvo la ventana de HU-47, que solo abre peso, repeticiones, RIR y unidad—, y el implemento registrado no es la excepción en ningún caso. Ninguna interfaz expone su edición. Por eso tampoco se puede retirar de un ejercicio un implemento con el que ya se registró una serie: la fila quedaría apuntando a algo que el ejercicio dejó de admitir.`
- **Idioma único:** `Toda la interfaz opera exclusivamente en español. No existe selector de idioma ni soporte para internacionalización (RNF-08).`
