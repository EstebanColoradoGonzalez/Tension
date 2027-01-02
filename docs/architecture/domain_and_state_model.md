# Modelo de Dominio y Estado

> Este documento define la arquitectura estructural de la memoria del sistema y el ciclo de vida de sus entidades. Actúa simultáneamente como Modelo Entidad-Relación, Diccionario de Datos y Máquina de Estados. Se utiliza una sintaxis declarativa (pseudo-código estilo Prisma/TypeScript) para definir las estructuras, utilizando los comentarios inline como el diccionario de datos.
>
> **Versión de esquema:** 34 (migraciones registradas: v1 → v2 → … → v18 → v19). **Ni v20, ni v21, ni v22, ni v23, ni v24, ni v25 tienen migración**: v20 (HU-39) retira `exercise.equipment_type_id`, introduce `exercise_equipment` y añade `exercise_set.equipment_type_id`; v21 (HU-40) reclave `exercise_progression` por el par `(exercise_id, equipment_type_id)` e introduce `session_exercise_progression`; v22 (HU-41) añade `muscle_zone.sort_order`, `exercise_muscle_zone.is_primary` y `plan_assignment.suggested_equipment_type_id`; v23 (HU-42) introduce `exercise_one_rm`; v24 (HU-43) añade `session_exercise.is_extra`, `prescribed_sets` y `prescribed_reps`, e introduce `session_withdrawal`; v25 (HU-46) añade `exercise.movement_category` y `routine.movement_category` —`NOT NULL` y sin default—, el conteo hacia la subida en `exercise_progression` (`top_range_streak`, `top_range_weight_kg`, `last_range_reading`) y en `session_exercise_progression` (`range_reading`, `top_range_streak`), y sube a 10 el default de `profile.plateau_base_threshold`; v26 (HU-48) retira `profile.experience_level`; v27 (HU-49) añade `exercise.body_weight_percent` (default 0) y `exercise_one_rm.achieved_on` (`NOT NULL`, sin default); v28 (HU-51) retira las tablas `deload` y `deload_frozen_version` y la columna `session.deload_id`, sin migración; v29 (HU-53) añade `session_exercise_progression.weight_raised` (`NOT NULL`, default 0), sin migración; v30 (HU-54) añade `exercise_progression.raise_pending` (`NOT NULL`, default 0) y `exercise_progression.mastered_weight_kg`, y retira `exercise_progression.prescribed_load_kg`, `exercise_progression.last_range_reading`, `session_exercise_progression.prescribed_load_kg` y `session_exercise_progression.range_reading`, sin migración: el sistema deja de proponer pesos y desaparece «Bajar peso»; v31 (HU-55) añade `plan_cardio`, `session_cardio`, `cardio_countdown` y `profile.countdown_notice_shown` (`NOT NULL`, default 0), sin migración; v32 (HU-56) reemplaza `plan_cardio.planned_seconds` por `adaptation_seconds` y `full_pace_seconds`, y añade `plan_cardio.allows_intervals`, `session_cardio.allows_intervals` y `session_cardio.is_intervals`, sin migración; v33 (HU-57) añade `plan_cardio.custom_seconds` y `session_cardio.is_session_only`, y `plan_cardio.full_pace_seconds` pasa a aceptar nulo, sin migración; v34 (HU-58) introduce `cardio_week` y `cardio_week_routine`, sin migración. La excepción documentada a RNF19 (ADR-019) resuelve estos cambios sobre instalación fresca. Una base anterior no puede abrir el build vigente — el reinicio lo realiza el ejecutante desinstalando y reinstalando, no la aplicación, y el historial anterior se pierde como consecuencia aceptada.
>
> El código declara la frontera en `Migrations.LAST_MIGRATED_VERSION` (**19**): por debajo de ella la cadena de migraciones es continua y sin huecos, y el salto de ahí a la versión del esquema es la excepción de ADR-019, que sube historia por historia de forma deliberada. Las migraciones `16→17`, `17→18` y `18→19`, ausentes durante tres versiones, se repusieron después de dejar la aplicación incapaz de abrir cualquier base existente.

---

## 1. Convenciones Base (Dominios Universales)

*Normas absolutas aplicadas en el almacenamiento y manejo de la información en todo el sistema para garantizar la homeostasis de los datos.*

- **Manejo de Tiempos y Fechas:** `Todas las fechas se almacenan como TEXT en formato ISO 8601. Fechas simples usan "YYYY-MM-DD"; marcas de tiempo completas usan "YYYY-MM-DDTHH:MM:SS". Ningún valor de fecha se almacena como INTEGER epoch ni como tipo nativo de la base de datos.`
- **Manejo de Estados Lógicos (Booleanos):** `El motor de persistencia (SQLite) no tiene tipo BOOLEAN nativo. Todos los valores lógicos binarios se almacenan como INTEGER NOT NULL con DEFAULT 0, donde 0 = false y 1 = true. Ninguna columna lógica admite NULL — un valor nulo en una columna booleana es un estado inválido.`
- **Manejo de Valores de Alta Precisión (Peso en Kg):** `Los valores de peso corporal y carga de ejercicio se almacenan como REAL (punto flotante de 64 bits). El incremento mínimo del sistema es 0.5 Kg, por lo que la precisión de REAL es suficiente sin recurrir a enteros escalados. Los valores calculados derivados (tonelaje, promedios, tendencias) NO se persisten — se computan en la capa de aplicación a partir de los datos base en cada consulta. **La única excepción es `exercise_one_rm.one_rm_kg`**, y lo es porque no es un agregado sino un **récord**: el máximo histórico de las series que califican. Recalcularlo desde `exercise_set` podría perder un máximo alcanzado en una serie ya purgada o restaurada parcialmente, y por eso el respaldo lo restaura en lugar de recalcularlo (HU-42, CA-42.08). **La carga real de una serie (HU-49) tampoco se persiste:** `exercise_set.weight_kg` sigue guardando la carga externa tecleada, y la carga real (carga externa + peso corporal vigente en la fecha de la sesión × `exercise.body_weight_percent` / 100, si el ejercicio no es isométrico y el implemento suma peso corporal — `RealLoadRule`) se calcula en cada lectura del tonelaje y en cada reconstrucción del 1RM.`
- **Kilogramo como Unidad Canónica:** `El kilogramo es la única unidad de almacenamiento, cálculo, agregación y comparación del sistema. El ejecutante puede capturar la carga de cada ejercicio en libras (exercise_set.capture_unit), pero esa unidad es exclusivamente una preferencia de captura y presentación: la conversión a kilogramos ocurre en la frontera de captura, con el factor fijo 1 lb = 0.45359237 kg y 2 decimales de precisión. El valor convertido NO se redondea al múltiplo de 0.5 Kg — el incremento del sistema rige los controles de ajuste, no la precisión del dato. Ninguna regla del motor, consulta agregada ni métrica consulta la unidad de captura; solo el detalle de la serie individual la muestra.`
- **Convenciones de Nomenclatura de Esquema:** `Nombres de tablas y columnas en snake_case en inglés (ej: routine_version, exercise_id). Claves primarias autoincrement: id INTEGER PRIMARY KEY AUTOINCREMENT. Claves foráneas: sufijo _id para referencias a PKs enteras. Datos de catálogo (seed) usan ON DELETE RESTRICT; datos transaccionales usan ON DELETE CASCADE donde aplica.`
- **Cardinalidad de Instancias:** `El sistema es single-user. Las tablas profile, rotation_state, daily_routine_override, day_skip y tree_state son de fila única (id = 1 siempre). Todas las demás tablas crecen indefinidamente con el historial del ejecutante.`

---

## 2. Esquema de Estructuras y Diccionario Integrado

*Inventario ontológico del sistema. Cada bloque model define una entidad, sus propiedades y su semántica. Los comentarios inline actúan como el Diccionario de Datos estricto.*

```
// ==========================================
// ENTIDAD: routine
// PROPÓSITO: Rutina de entrenamiento definida por el ejecutante.
// Unidad organizativa del plan. El ejecutante crea las que necesite
// con el nombre y orden que prefiera.
// ==========================================
model routine {
  id          INTEGER  @id @autoincrement           // PK. Identificador único.
  name        TEXT     @unique @notNull             // Nombre libre: "Pull + Abs", "Pierna", "Push". Obligatorio. Sin duplicados. Desde HU-46 NO codifica la categoría: esa es `movement_category`.
  movement_category TEXT @notNull @enum(MovementCategory) // Empuje / Jalón / Pierna (HU-46). Obligatoria y SIN default (CA-46.13). Es la CATEGORÍA DEL DÍA de toda sesión de esta rutina: acota qué ejercicios puede añadir la sesión (CA-46.10) y qué ejercicios y alternativas admite el plan (CA-46.12). No puede cambiar a una distinta de la de sus ejercicios asignados (CA-46.14).
  sort_order  INTEGER  @notNull @check(">= 1")      // Posición en la rotación cíclica. 1-based. Determina el orden de ejecución dentro del microciclo.
  created_at  TEXT     @notNull                     // Fecha de creación ISO 8601. Inmutable tras la creación.
}

// ==========================================
// ENTIDAD: muscle_zone
// PROPÓSITO: Catálogo de 33 zonas musculares con granularidad
// anatómica (HU-41). Clasifican cada ejercicio y permiten la
// agregación de KPIs por grupo muscular. Tabla cerrada y sembrada:
// no existe interfaz para crear zonas.
// ==========================================
model muscle_zone {
  id            INTEGER  @id @autoincrement         // PK. Identificador único. Las 17 zonas que sobrevivieron a HU-41 conservan el suyo, renombradas o no; las 16 nuevas ocupan 21-36; los ids 4, 7 y 19 quedaron libres al retirarse "Espalda Media", "Hombro" y "Antebrazo", y NO se reutilizan.
  name          TEXT     @unique @notNull           // Nombre específico de la zona: "Pectoral Superior", "Deltoides Lateral", "Tríceps — Cabeza Larga". 33 valores seed.
  muscle_group  TEXT     @notNull                   // Grupo muscular padre para agregación de KPIs: "Pecho", "Espalda", "Abdomen", "Hombro", "Tríceps", "Bíceps", "Cuádriceps", "Isquiotibiales", "Glúteos", "Aductores", "Abductores", "Gemelos", "Antebrazo", "Cuello". Siguen siendo 14: la granularidad fina de HU-41 cabe íntegra dentro de ellos y ningún KPI cambió de eje.
  sort_order    INTEGER  @notNull                   // Orden declarado por el catálogo, que es el que el selector presenta: los 14 grupos en orden anatómico y, dentro de cada uno, las zonas de mayor a menor. Existe porque el id no puede encodarlo — encoda la historia del catálogo, ya que un renombrado conserva el suyo. Sin default (ADR-019).
}

// ==========================================
// ENTIDAD: equipment_type
// PROPÓSITO: Catálogo de tipos de equipamiento atómicos: 35
// sembrados y los que cree el ejecutante (HU-52).
// Un tipo, un implemento: el catálogo no admite disyunciones
// ("Mancuerna o Polea" describía una alternativa, no un
// implemento) ni un implemento genérico: desde HU-52 no existe
// "Máquina", cada máquina se nombra por lo que es. Referenciado
// desde dos sitios: los implementos que un ejercicio admite
// (exercise_equipment) y el implemento con el que se ejecutó
// una serie (exercise_set).
//
// Ya no es una tabla cerrada (HU-52): el ejecutante puede crear
// un tipo desde el formulario de creación de ejercicio
// (CreateEquipmentTypeUseCase). Editar o eliminar tipos queda
// fuera del alcance.
// ==========================================
model equipment_type {
  id    INTEGER  @id @autoincrement                 // PK. Identificador único. **Encoda el orden de presentación** de la lista de casillas del formulario de ejercicio (`ORDER BY id`): los 35 sembrados llevan ids explícitos 1-35 en el orden declarado del catálogo (`data/local/seed/EquipmentCatalog.kt`), y los que crea el ejecutante reciben el siguiente id autoincremental (36, 37…), así que quedan al final, en orden de creación. Sin columna de orden ni cambio de esquema (sigue en v28).
  name  TEXT     @unique @notNull                   // Nombre del tipo: "Máquina Hack Squat", "Máquina Contractor", "Máquina Smith", "Polea", "Barra", "Mancuerna", "Peso Corporal", "Peso Añadido", etc. 35 valores seed. Los agarres no son equipamiento: cuerda y barra en V son "Polea", salvo "Polea con Cuerda" en el Pull-Over, donde la cuerda cambia el peso que se mueve (HU-59). Un nombre creado por el ejecutante se guarda **normalizado** (sin espacios al inicio ni al final y con los espacios repetidos reducidos a uno), con hasta 50 caracteres, y es **único sin distinguir mayúsculas, tildes ni espacios sobrantes** frente a sembrados y creados; la unicidad la valida la capa Domain (`EquipmentNameValidator`) contra la lista completa, y no un índice de SQLite, que no podría expresarla sin columna derivada.
}

// ==========================================
// ENTIDAD: exercise
// PROPÓSITO: Catálogo de ejercicios del sistema.
// Contiene 40 ejercicios precargados (seed) y se extiende
// con ejercicios creados por el ejecutante (RF-62).
// Agnóstico de rutina — se asigna libremente al plan.
// Entidad central: referenciada por plan, sesiones,
// registros de series, progresión y alertas.
//
// El equipamiento NO es un atributo del ejercicio (HU-39):
// el ejercicio declara la lista de implementos que admite en
// exercise_equipment, y la serie declara cuál se usó. Con ello
// el nombre dejó de formar clave compuesta con el equipamiento
// y el mismo movimiento con distintos implementos es UN
// ejercicio con varias opciones, no varios ejercicios.
// ==========================================
model exercise {
  id                       INTEGER  @id @autoincrement                  // PK. Identificador único.
  name                     TEXT     @unique @notNull                    // Nombre del ejercicio: "Elevación Lateral", "Dominadas". **Único por sí solo**: el implemento no forma parte de la identidad del ejercicio.
  is_bodyweight            INTEGER  @notNull @default(0)               // Booleano. 1 = peso corporal (Peso = 0 Kg). Progresión por repeticiones totales. Desde HU-46 la señal de rango se decide por la CARGA EXTERNA del implemento (ExternalLoadRule), no por esta marca: un par sin carga externa nunca queda sujeto a la bajada obligatoria y solo recibe la indicación «Es momento de agregar lastre» si el ejercicio admite «Peso Añadido» y el implemento no es la Máquina de Dominadas Asistidas (CA-46.15, CA-54.12).
  is_isometric             INTEGER  @notNull @default(0)               // Booleano. 1 = isométrico (Plancha, Plancha Lateral). Progresión por segundos (rango 30-45s). "Dominado" al ≥ 45s en todas las series.
  is_to_technical_failure  INTEGER  @notNull @default(0)               // Booleano. 1 = sin límite superior de repeticiones (solo Flexiones). Mutuamente excluyente con is_isometric.
  is_custom                INTEGER  @notNull @default(0)               // Booleano. 1 = creado por el ejecutante (RF-62). 0 = seed precargado.
  media_resource           TEXT     @optional                          // Para seed: nombre del asset PNG empaquetado (ej: "press_de_banca_maquina"). Para custom: ruta absoluta al archivo de imagen en almacenamiento interno. NULL si no se ha asociado imagen.
  movement_category        TEXT     @notNull @enum(MovementCategory)    // Empuje / Jalón / Pierna (HU-46). UNA sola por ejercicio, obligatoria y SIN default (CA-46.13). Todo lo que trabaja abdomen es PULL. Editable desde el Diccionario salvo que el ejercicio esté asignado a rutinas de otra categoría (CA-46.14). Creado desde la sesión, hereda la categoría del día y no se puede cambiar en el formulario (CA-46.11).
  progression_difficulty   TEXT     @notNull @default("MEDIUM")        // Capacidad intrínseca de progresión del ejercicio. Ver Enum ProgressionDifficulty. Multiplica el umbral base de meseta. Editable por el ejecutante desde el Diccionario. Ningún ejercicio queda sin clasificar: el valor por defecto es MEDIUM, tanto en el seed como en los creados manualmente.
  body_weight_percent      INTEGER  @notNull @default(0) @check(">= 0 AND <= 100") // Porcentaje del peso corporal que el ejercicio mueve (HU-49). Entero 0-100. Seed: Dominadas 100, Sentadilla Búlgara 85, Zancadas (Lunges) 85, Crunch Abdominal 35, resto 0; los creados por el ejecutante nacen en 0. Editable desde el Diccionario (D2-T1) con guardado explícito. Es una propiedad física del movimiento: cambiarlo recalcula el tonelaje (al leer) y reconstruye el 1RM de todos los pares del ejercicio (CA-49.08). No lo lee ninguna regla del motor de decisión (CA-49.09).
  // CONSTRAINT ÚNICO: UNIQUE(name, equipment_type_id) — clave natural compuesta.
  // CONSTRAINT: is_isometric=1 implica is_bodyweight=1. is_to_technical_failure=1 implica is_bodyweight=1.
}

// ==========================================
// ENTIDAD: exercise_muscle_zone
// PROPÓSITO: Tabla de unión N:M entre exercise y muscle_zone,
// con la jerarquía de la relación (HU-41). Un ejercicio trabaja
// 1+ zonas principales y 0+ secundarias. Crítica para KPIs de
// tonelaje por grupo muscular y distribución de volumen.
// ==========================================
model exercise_muscle_zone {
  exercise_id     INTEGER  @fk(exercise.id) @notNull     // FK → exercise. ON DELETE RESTRICT. Parte de PK compuesta.
  muscle_zone_id  INTEGER  @fk(muscle_zone.id) @notNull  // FK → muscle_zone. ON DELETE RESTRICT. Parte de PK compuesta.
  is_primary      INTEGER  @notNull                      // 1 si la zona ejecuta el movimiento, 0 si solo asiste. Criterio biomecánico. Sin default (ADR-019): un default permitiría escribir una relación sin declarar su jerarquía. INFORMATIVA, NO PONDERADORA: para tonelaje y volumen cuentan todas las zonas por igual (CA-41.04).
  // PK COMPUESTA: (exercise_id, muscle_zone_id). Es la que hace
  // IRREPRESENTABLE que una zona sea principal y secundaria del
  // mismo ejercicio (CA-41.09): una zona es una fila, y la fila
  // lleva un solo valor de is_primary. No hace falta validarlo.
}

// ==========================================
// ENTIDAD: exercise_equipment
// PROPÓSITO: Tabla de unión N:M entre exercise y equipment_type.
// Los implementos con los que el ejercicio se puede hacer.
// Obligatoria y no vacía: ningún ejercicio puede existir sin al
// menos un implemento admitido. Es la lista que el selector del
// formulario de serie ofrece, y la que acota qué puede llegar a
// escribirse en exercise_set.equipment_type_id.
//
// No se puede retirar un implemento con el que ya se registró
// una serie: la serie es inmutable y no puede quedar apuntando
// a algo que el ejercicio dejó de admitir.
// ==========================================
model exercise_equipment {
  exercise_id        INTEGER  @fk(exercise.id) @notNull        // FK → exercise. ON DELETE RESTRICT. Parte de PK compuesta.
  equipment_type_id  INTEGER  @fk(equipment_type.id) @notNull  // FK → equipment_type. ON DELETE RESTRICT. Parte de PK compuesta.
  // PK COMPUESTA: (exercise_id, equipment_type_id).
  // CONSTRAINT DE DOMINIO (capa Domain): COUNT(*) por exercise_id >= 1.
}

// ==========================================
// ENTIDAD: routine_version
// PROPÓSITO: Versión de una rutina del plan.
// Las versiones rotan dentro de cada rutina (V1→V2→V1…)
// para diversificar el estímulo. El ejecutante define
// cuántas versiones tiene cada rutina.
// ==========================================
model routine_version {
  id              INTEGER  @id @autoincrement               // PK. Identificador único.
  routine_id      INTEGER  @fk(routine.id) @notNull        // FK → routine. ON DELETE CASCADE. La versión desaparece si se elimina la rutina.
  version_number  INTEGER  @notNull @check(">= 1")          // Número de versión: 1, 2, 3... Único por rutina.
  // CONSTRAINT: UNIQUE(routine_id, version_number).
}

// ==========================================
// ENTIDAD: plan_assignment
// PROPÓSITO: Define qué ejercicios componen cada
// combinación rutina-versión, con series, repeticiones
// y orden sugerido. Es el "Plan de Entrenamiento" en
// forma relacional — la receta consultada al iniciar sesión.
// ==========================================
model plan_assignment {
  routine_version_id  INTEGER  @fk(routine_version.id) @notNull  // FK → routine_version. ON DELETE CASCADE. Parte de PK compuesta.
  exercise_id         INTEGER  @fk(exercise.id) @notNull         // FK → exercise. ON DELETE RESTRICT. Parte de PK compuesta. Un ejercicio no puede duplicarse en la misma versión.
  sets                INTEGER  @notNull @check("> 0")             // Series prescritas. Siempre 4 en la implementación actual.
  reps                TEXT     @notNull                           // Rango de repeticiones: "8-12", "TO_TECHNICAL_FAILURE" (Flexiones), "30-45_SEC" (isométricos). Validado en capa Domain.
  sort_order          INTEGER  @notNull @default(0)              // Orden sugerido de ejecución dentro de la versión. 1-based. Orientativo, no restrictivo.
  slot                INTEGER  @notNull @default(0)              // Número de puesto (slot). Múltiples ejercicios con el mismo slot son alternativas equivalentes para ese puesto. Añadido en v12, corregido en v13.
  suggested_equipment_type_id INTEGER @fk(equipment_type.id) @notNull // FK → equipment_type. ON DELETE RESTRICT. Implemento que el plan sugiere para este puesto (HU-41). OBLIGATORIO: ninguna asignación existe sin él, ni al sembrar ni al asignar a mano (CA-41.07, CA-41.08). Debe estar entre los implementos que el ejercicio admite en exercise_equipment; la invariante se valida en la capa Domain y NO con una FK compuesta, porque RESTRICT sobre una tabla que la ficha del ejercicio edita en caliente convertiría un rechazo explicado en una excepción de SQLite. Cada ejercicio de un puesto dual lleva el suyo: comparten puesto, series y repeticiones, no implemento. Índice propio. Sin default (ADR-019).
  // PK COMPUESTA: (routine_version_id, exercise_id).
}

// ==========================================
// ENTIDAD: profile
// PROPÓSITO: Datos del ejecutante y su configuración.
// Tabla de fila única — sistema single-user.
// Se crea al completar el onboarding y se actualiza
// desde las vistas de Perfil y Ajustes.
// Sin nivel de experiencia desde el esquema 26 (HU-48): no tenía
// ningún consumidor. Retirado sin migración (ADR-019).
// El peso corporal actual NO se almacena aquí —
// se obtiene del registro más reciente en weight_record.
// ==========================================
model profile {
  id                INTEGER  @id @default(1) @check("= 1")                       // Siempre 1. Garantiza fila única.
  height_m          REAL     @notNull @check("> 0")                               // Altura en metros. Inmutable en la práctica (raramente cambia).
  weekly_frequency  INTEGER  @notNull @default(6) @check(">= 4 AND <= 6")         // Objetivo de sesiones semanales: 4, 5 o 6. Denominador del KPI de Adherencia.
  countdown_notice_shown INTEGER @notNull @default(0)                              // HU-55. Booleano. 1 = ya se informó, una sola vez, que sin notificaciones no se ve el tiempo restante fuera de la aplicación (CA-55.15).
  plateau_base_threshold INTEGER @notNull @default(10) @check(">= 3 AND <= 15")    // Parámetro del sistema. Por defecto 10 desde HU-46 (antes 5: un umbral bajo generaba falsas alertas de meseta, CA-46.07). Sesiones consecutivas sin progresión que definen la meseta antes de aplicar la dificultad del ejercicio. Modela el ritmo de la persona (metabolismo, genética, condición corporal). Configurable desde Ajustes. Su cambio rige desde la siguiente evaluación: no recalcula estados de progresión ya asignados.
  created_at        TEXT     @notNull                                             // Fecha de creación del perfil ISO 8601. Inmutable.
}

// ==========================================
// ENTIDAD: weight_record
// PROPÓSITO: Historial de registros de peso corporal.
// Cada actualización desde el Perfil genera un nuevo
// registro — los anteriores no se sobrescriben ni eliminan.
// El peso actual = registro más reciente (ORDER BY date DESC, id DESC LIMIT 1):
// varios registros del mismo día se desempatan por id (HU-48).
// Peso VIGENTE en una fecha (HU-49, CA-49.06): el registro más reciente
// con date <= esa fecha, con el mismo desempate. Es el que completa la
// carga real de las series de esa fecha y el que divide el 1RM en la
// fuerza relativa. Un registro nuevo no reescribe el pasado.
// También lo alimenta el registro rápido de Métricas (G1-T5), que
// crea la misma entrada que actualizar el peso desde el Perfil.
// ==========================================
model weight_record {
  id         INTEGER  @id @autoincrement        // PK. Identificador único.
  weight_kg  REAL     @notNull @check("> 0")    // Peso registrado en Kg. Estrictamente positivo.
  date       TEXT     @notNull                  // Fecha del registro ISO 8601. Indexada para consulta cronológica descendente.
}

// ==========================================
// ENTIDAD: session
// PROPÓSITO: Sesión de entrenamiento — ejecución de una
// combinación rutina-versión en una fecha.
// Entidad transaccional central. Ciclo de vida:
// IN_PROGRESS → COMPLETED o INCOMPLETE.
// Una vez cerrada es inmutable.
// Solo puede existir una sesión IN_PROGRESS a la vez.
// ==========================================
model session {
  id                  INTEGER  @id @autoincrement                      // PK. Identificador único.
  routine_version_id  INTEGER  @fk(routine_version.id) @notNull       // FK → routine_version. ON DELETE RESTRICT. Rutina y versión ejecutada. Determinada por la rotación al iniciar.
  date                TEXT     @notNull                                // Fecha de la sesión ISO 8601 ("YYYY-MM-DD").
  status              TEXT     @notNull @default("IN_PROGRESS")        // Estado del ciclo de vida. Ver Enum SessionStatus.
  // El tonelaje total no se almacena — se calcula: SUM(exercise_set.weight_kg * exercise_set.reps).
}

// ==========================================
// ENTIDAD: session_exercise
// PROPÓSITO: Ejercicio dentro de una sesión activa.
// Vincula sesión con el ejercicio ejecutado, sea el del
// plan o la alternativa del slot que el ejecutante haya
// intercambiado (HU-26).
// El estado (No Iniciado / En Ejecución / Completado) se
// deriva: is_finalized=1 → Completado; 0 series → No Iniciado;
// ≥1 serie sin finalizar → En Ejecución.
// ==========================================
model session_exercise {
  id                        INTEGER  @id @autoincrement                       // PK. Identificador único.
  session_id                INTEGER  @fk(session.id) @notNull                // FK → session. ON DELETE CASCADE. La sesión es el contenedor; sus ejercicios se eliminan con ella.
  exercise_id               INTEGER  @fk(exercise.id) @optional              // FK → exercise. Ejercicio efectivamente ejecutado: el del plan o la alternativa del slot. ON DELETE RESTRICT.
  is_finalized              INTEGER  @notNull @default(0)                    // Booleano. 1 = ejercicio finalizado (explícitamente o al cerrar sesión). Determina estado Completado.
  pending_selection         INTEGER  @notNull @default(0)                    // Columna legacy. Siempre 0. Mantenida por compatibilidad de esquema (v12).
  slot                      INTEGER  @notNull @default(0)                    // Número de puesto (slot) correspondiente a plan_assignment.slot. Permite identificar alternativas disponibles. Sin significado cuando is_extra = 1.
  progression_classification TEXT    @optional                               // Clasificación CONSOLIDADA del ejercicio al cierre (ProgressionConsolidationRule). Rango 8–12: "FIRST_SESSION", "WEIGHT_ADJUSTED", "CONSOLIDATION", "PROGRESSION", "NO_PROGRESS" (HU-53). Isométricos y al fallo: "POSITIVE_PROGRESSION", "MAINTENANCE", "REGRESSION", o NULL sin historial previo. Es lo que leen la progresión lenta, Métricas y la tendencia por grupo. Ver Enum ProgressionClassification.
  is_extra                  INTEGER  @notNull @default(0)                    // Booleano (v24, HU-43). 1 = añadido por el ejecutante a la sesión en curso; 0 = traído por el plan. Marca para ORDENAR (los añadidos van al final), SEÑALAR y CONTAR el presupuesto de retiro. **Nunca para excluir**: las series del añadido cuentan para progresión, tonelaje, KPIs y 1RM como cualquier otra (CA-43.08).
  prescribed_sets           INTEGER  @optional                               // Series propias del añadido (v24, HU-43). NULL en las filas del plan: las suyas viven en plan_assignment. 3 por defecto (CA-43.03).
  prescribed_reps           TEXT     @optional                               // Rango propio del añadido (v24, HU-43). NULL en las filas del plan. Mismo vocabulario que plan_assignment.reps: "8-12", "30-45_SEC", "TO_TECHNICAL_FAILURE" — ajustado al modo del ejercicio.
  // CONSTRAINT: UNIQUE(session_id, exercise_id). Desde HU-43 también impide añadir dos veces el mismo ejercicio a la sesión (CA-43.01).
  // INTEGRIDAD: el intercambio por la alternativa del slot solo es posible con 0 series registradas.
  // INTEGRIDAD (v24, HU-43): un ejercicio añadido no ocupa puesto, y por tanto no tiene
  // alternativas intercambiables. Toda expresión que dependa de `slot` —el LEFT JOIN a
  // plan_assignment y el conteo de alternativas del puesto— va guardada por is_extra = 0:
  // los puestos del plan empiezan también en 0, así que sin la guarda el añadido heredaría
  // en silencio las series y las alternativas del primer puesto.
  // INTEGRIDAD (v24, HU-43): retirar un ejercicio BORRA su fila, y solo es posible con 0
  // series registradas. El retiro de un ejercicio del plan deja constancia en
  // session_withdrawal; quitar un añadido es deshacer y no deja ninguna.
  // NOTA (v16, HU-34): original_exercise_id se retiró junto con la sustitución por
  // grupo muscular, su único escritor. La fila ya no distingue plan de ejecutado.
}

// ==========================================
// ENTIDAD: session_withdrawal
// PROPÓSITO: Retiro temporal de un ejercicio del plan
// en una sesión concreta (v24, HU-43).
// El ejercicio retirado se BORRA de session_exercise
// —tiene 0 series, así que no se destruye nada
// inmutable, y el borrado lo saca de golpe del cierre,
// la clasificación, el tonelaje y el historial—, pero
// el retiro en sí debe sobrevivir: sostiene la
// invariante de CA-43.05 y da nombre al aviso del
// historial (CA-43.08).
// ==========================================
model session_withdrawal {
  id                        INTEGER  @id @autoincrement                      // PK. Identificador único.
  session_id                INTEGER  @fk(session.id) @notNull                // FK → session. ON DELETE CASCADE: el retiro es un dato de la sesión y desaparece con ella.
  exercise_id               INTEGER  @fk(exercise.id) @notNull               // FK → exercise. ON DELETE RESTRICT. Índice propio.
  // CONSTRAINT: UNIQUE(session_id, exercise_id).
  // INTEGRIDAD: solo se escribe al retirar un ejercicio que trajo el plan. Un ejercicio
  // del plan solo puede retirarse una vez por sesión, porque si vuelve, vuelve como añadido
  // (is_extra = 1) y quitarlo entonces es deshacer, no retirar. De ahí que el índice único
  // se sostenga.
  // INVARIANTE (CA-43.05): COUNT(session_exercise WHERE is_extra = 1) >= COUNT(session_withdrawal),
  // por sesión y en todo momento. Reponer NO borra la fila: la aritmética depende de que
  // siga contada. Lo que deja de estar pendiente es el aviso, no el retiro.
}

// ==========================================
// ENTIDAD: exercise_set
// PROPÓSITO: Serie individual — unidad atómica de datos.
// Corresponde al concepto "Log" del dominio.
// Inmutable tras su creación. Cada serie se registra
// exactamente una vez.
// EXCEPCIÓN ACOTADA (HU-47): la última serie registrada
// de la sesión IN_PROGRESS admite corrección de weight_kg,
// reps, rir y capture_unit. La ventana se DERIVA (mayor id
// de la sesión en curso), no se guarda: sin columna nueva.
// equipment_type_id, set_number y session_exercise_id
// nunca cambian. Sesión cerrada => inmutable, sin excepción.
// ==========================================
model exercise_set {
  id                   INTEGER  @id @autoincrement                              // PK. Identificador único.
  session_exercise_id  INTEGER  @fk(session_exercise.id) @notNull              // FK → session_exercise. ON DELETE CASCADE. La serie pertenece al ejercicio-en-sesión.
  set_number           INTEGER  @notNull @check(">= 1")                         // Número secuencial de la serie: 1, 2, 3, 4... Asignado automáticamente. Único por session_exercise.
  weight_kg            REAL     @notNull @check(">= 0")                         // Peso en Kg. 0 para ejercicios de peso corporal e isométricos. Obligatorio.
  reps                 INTEGER  @notNull @check(">= 1")                         // Repeticiones completadas. Para isométricos: segundos sostenidos. Mínimo 1. Mismo tipo de dato — la interpretación depende de exercise.is_isometric.
  rir                  INTEGER  @notNull @check(">= 0 AND <= 2")                // Repeticiones en Reserva (RIR). Escala entera [0, 2]. 0 = fallo técnico alcanzado. 2 = reserva moderada.
  capture_unit         TEXT     @notNull @default("KG")                          // Unidad en la que el ejecutante capturó el peso. Ver Enum WeightUnit. Preferencia de presentación únicamente: weight_kg ya viene convertido y es el valor canónico. Siempre "KG" para ejercicios de peso corporal e isométricos. Se preselecciona a partir de la última serie registrada del mismo ejercicio.
  equipment_type_id    INTEGER  @fk(equipment_type.id) @notNull                 // FK → equipment_type. ON DELETE RESTRICT. Implemento efectivamente usado en esta serie. **Obligatorio y sin valor por defecto**: el cambio de esquema es por instalación fresca, así que no hay fila previa que rellenar, y un default permitiría escribir una serie sin el único dato que HU-39 existe para capturar. Debe estar entre los implementos que el ejercicio admite (exercise_equipment). Dos series del mismo ejercicio en la misma sesión pueden llevar implementos distintos. Se preselecciona con el de la última serie registrada del mismo ejercicio, y con la primera opción admitida si no hay ninguna.
  // CONSTRAINT: UNIQUE(session_exercise_id, set_number).
  // REGLA DE DOMINIO (ExternalLoadRule): el implemento decide si hay carga externa que capturar. "Peso Corporal" registra 0; "Peso Añadido" es lo único que habilita la captura sobre un ejercicio de peso corporal y exige > 0; sobre un ejercicio de peso corporal, "Barra Fija" (dominada estricta) y "Máquina de Dominadas Asistidas" (asistida, cuyo contrapeso RESTA esfuerzo) registran 0. Un implemento creado por el ejecutante (HU-52) se comporta como cualquier implemento sin comportamiento especial: captura carga externa fuera del peso corporal y no la habilita dentro.
  // RESTRICCIONES DE PESO AL GUARDAR O CORREGIR (HU-54, WeightCorrectionRule) — las dos primeras que bloquean una serie; solo en el rango 8–12 (no isométricos ni al fallo), comparando la carga real en Kg con tolerancia 0.01:
  //   · Subida obligatoria: con `exercise_progression.raise_pending` del par, la PRIMERA serie del par en el ejercicio-en-sesión solo se guarda con un peso MAYOR que `mastered_weight_kg` («Ya dominaste X: sube el peso para registrar esta serie»). En un par sin carga externa solo se guarda si antes, en el mismo ejercicio-en-sesión, hubo una serie con «Peso Añadido» y lastre > 0 («Ya dominas tu peso corporal: agrega lastre con «Peso Añadido» para registrar esta serie»). Otro implemento no la hereda (CA-54.14).
  //   · Bajada obligatoria: si la serie 1 del ejercicio-en-sesión quedó por debajo de 8 repeticiones con carga externa, la SEGUNDA serie de ese mismo par solo se guarda con un peso MENOR («Baja el peso: en la primera serie no llegaste a 8 repeticiones con X»). La tercera nunca se bloquea; sin carga externa solo hay aviso.
  //   Una serie que no las cumple NO se escribe; la corrección de HU-47 aplica las mismas (CA-54.11). X se presenta en la unidad de captura activa (HU-30).
}

// ==========================================
// ENTIDAD: exercise_progression
// PROPÓSITO: Estado persistente de progresión e indicación
// de subida de cada PAR (ejercicio, equipamiento). Se crea
// al registrar la primera serie del par. Se actualiza
// automáticamente al cierre de cada sesión por el motor de
// reglas.
// La unidad de comparación es el par y no el ejercicio
// porque el peso no es comparable entre implementos: la
// tensión de una polea, la estabilización de una mancuerna
// y la trayectoria guiada de una máquina dan cargas
// efectivas distintas para el mismo esfuerzo, y compararlas
// entre sí lee un cambio de implemento como una regresión.
// Ciclo de vida: NO_HISTORY → IN_PROGRESSION ⇄ IN_PLATEAU
// (o MASTERED para isométricos).
// ==========================================
model exercise_progression {
  exercise_id                  INTEGER  @fk(exercise.id)                              // PK compuesta y FK → exercise. ON DELETE RESTRICT.
  equipment_type_id            INTEGER  @fk(equipment_type.id)                        // PK compuesta y FK → equipment_type. ON DELETE RESTRICT. Sin default: el esquema cambia por instalación fresca (ADR-019) y un default permitiría un estado de progresión sin el implemento que lo identifica. Índice propio: no encabeza la PK.
  status                       TEXT     @notNull @default("NO_HISTORY")               // Estado actual del ciclo de vida DEL PAR. Ver Enum ExerciseProgressionStatus.
  sessions_without_progression INTEGER  @notNull @default(0) @check(">= 0")           // Contador de sesiones consecutivas sin progresión DEL PAR. Desde HU-53 se incrementa SOLO con NO_PROGRESS (ninguna serie ganó repeticiones y no hubo consolidación) —con MAINTENANCE o REGRESSION en isométricos y al fallo— y se resetea a 0 con cualquier otra clasificación: PROGRESSION (incluida una subida), CONSOLIDATION o WEIGHT_ADJUSTED. FIRST_SESSION no lo toca. Umbral de meseta: umbral efectivo = techo(profile.plateau_base_threshold × multiplicador de exercise.progression_difficulty) — la dificultad sigue siendo del EJERCICIO, porque es una propiedad del movimiento, y solo se compara contra el contador de cada par. Con la base por defecto (10, desde HU-46): 10 sesiones para dificultad LOW, 15 para MEDIUM y 20 para HIGH. El contador es agnóstico del umbral — acumula siempre y solo se compara al cierre — de modo que cambiar la dificultad reevalúa la condición sin descartar lo acumulado.
  top_range_streak             INTEGER  @notNull @default(0) @check(">= 0")           // HU-53, HU-60. Cuenta del PAR para subir: sesiones consecutivas con 12 o más repeticiones en la PRIMERA SERIE del par, CON EL MISMO PESO. Se topa en 2; a las 2 se indica subir (CA-60.02). Vuelve a 0 con una primera serie por debajo de 12 o con la bajada obligatoria, y empieza en 1 con otro peso, mayor o menor (CA-60.06). Primera sesión y Peso ajustado también pueden dejarla en 1 (CA-60.04). Las demás series, las planificadas sin completar y el número de series del puesto no intervienen (CA-60.10). Una sesión sin series del par no la toca. Persistido, no derivado.
  top_range_weight_kg          REAL     @optional                                     // HU-53, HU-60. Peso de trabajo que sostiene la racha: el de la PRIMERA serie del par (RN-3). NULL sin racha.
  raise_pending                INTEGER  @notNull @default(0)                          // HU-54. Booleano. 1 = la indicación de subir el peso está PENDIENTE para el par (CA-54.01). La fija el cierre que lleva la racha a 2 de 2, solo en un par que puede ganarla (`ExternalLoadRule.canEarnRaise`: con carga externa, o sin ella si el ejercicio admite «Peso Añadido» y el implemento no es la Máquina de Dominadas Asistidas). NO se retira porque una sesión posterior no cuente: solo la retira el cierre de la sesión en que se CUMPLIÓ —con carga externa, la primera serie del par por encima de `mastered_weight_kg`; sin carga externa, una serie con «Peso Añadido» y lastre > 0, que además devuelve a 0 la racha del par sin lastre (CA-54.12)—. Mientras está fijada, la primera serie del par en una sesión solo se guarda por encima del peso dominado (CA-54.03). Nunca se calcula ni se guarda un peso propuesto (CA-54.02).
  mastered_weight_kg           REAL     @optional                                     // HU-54. Peso dominado: el peso de trabajo de la sesión que completó la cuenta y fijó `raise_pending`. 0 en un par sin carga externa. NULL si el par nunca dominó un peso.
  // CONSTRAINT: PRIMARY KEY(exercise_id, equipment_type_id).
  // LECTURA CONSOLIDADA (ProgressionConsolidationRule), NO PERSISTIDA: el ejercicio progresa si ALGUNO de sus pares progresó (disyunción) y entra en meseta solo si TODOS alcanzaron el umbral efectivo (conjunción). No existe fila consolidada: se deriva en cada evaluación, así que no hay copia que pueda desincronizarse.
}

// ==========================================
// ENTIDAD: session_exercise_progression
// PROPÓSITO: Clasificación de progresión de cada PAR
// (ejercicio-en-sesión, equipamiento) en una sesión concreta.
// Es un hecho fechado e inmutable, no un estado.
// session_exercise.progression_classification guarda la
// lectura CONSOLIDADA del ejercicio —lo que consumen los KPIs,
// la tasa de progresión y las alertas—; esta tabla guarda lo
// que hizo cada implemento por separado, que es lo que el
// resumen post-sesión presenta como un renglón por par.
// ==========================================
model session_exercise_progression {
  session_exercise_id       INTEGER  @fk(session_exercise.id)   // PK compuesta y FK → session_exercise. ON DELETE CASCADE: una sesión descartada ya arrastra sus exercise_set por la misma vía, y esta fila es del mismo orden de dato que una serie.
  equipment_type_id         INTEGER  @fk(equipment_type.id)     // PK compuesta y FK → equipment_type. ON DELETE RESTRICT. Índice propio.
  progression_classification TEXT    @optional                  // Clasificación del par en ese cierre. Rango 8–12: FIRST_SESSION cuando el par no tiene sesión anterior, jamás una regresión. Isométricos y al fallo: NULL sin historial. Es la que muestran el resumen y el historial del ejercicio. Ver Enum ProgressionClassification.
  top_range_streak          INTEGER  @optional                  // HU-53, HU-60. Racha del par TRAS ese cierre: el «n de 2» de «Consolidación n de 2» —también 1 en una Primera sesión o un Peso ajustado que cuentan—, y con 2 la indicación «Es momento de subir el peso — tú eliges cuánto» del resumen (HU-54, sin número). NULL si la regla del rango no leyó el par (isométricos y al fallo): el resumen conserva entonces la señal de siempre.
  weight_raised             INTEGER  @notNull @default(0)       // HU-53. 1 si ese cierre subió el peso de trabajo del par frente a su sesión anterior. Con WEIGHT_ADJUSTED, decide qué pares quedan fuera de la comparación de TONNAGE_DROP de ese microciclo (CA-53.11). También quedan fuera los del rango 8–12 con alguna serie más ligera que la primera; eso se deduce de `exercise_set` (CA-60.08).
  // CONSTRAINT: PRIMARY KEY(session_exercise_id, equipment_type_id).
}

// ==========================================
// ENTIDAD: rotation_state
// PROPÓSITO: Estado completo de la rotación cíclica y
// conteo de microciclos. Tabla de fila única.
// Persiste la posición en el plan de forma inmune a
// ausencias del ejecutante — nunca se reinicia por el
// paso del tiempo.
// ==========================================
model rotation_state {
  id                  INTEGER  @id @default(1) @check("= 1")         // Siempre 1. Garantiza fila única.
  microcycle_position INTEGER  @notNull @default(1) @check(">= 1")   // Posición actual en la secuencia de rutinas: 1 a N (N = total de rutinas). Determina qué rutina toca. Avanza tras cada cierre de sesión; vuelve a 1 al completar la última.
  microcycle_count    INTEGER  @notNull @default(0) @check(">= 0")   // Número de microciclos completados. Incrementa al cerrar la sesión de la última posición.
}

// ==========================================
// ENTIDAD: routine_current_version
// PROPÓSITO: Persiste la versión actual de cada rutina
// para el microciclo en curso. Reemplaza columnas fijas
// del modelo anterior para soportar número dinámico de rutinas.
// ==========================================
model routine_current_version {
  routine_id              INTEGER  @id @fk(routine.id)                      // PK y FK → routine. ON DELETE CASCADE.
  current_version_number  INTEGER  @notNull @default(1) @check(">= 1")      // Versión de la rutina en curso para el microciclo actual. Rota V1→V2→…→VN→V1 al inicio de cada nuevo microciclo.
}

// ==========================================
// ENTIDAD: week_day
// PROPÓSITO: Día de la semana como entidad del dominio y
// su relación permanente con la rutina que le corresponde.
// Tabla de exactamente 7 filas que no crece: es un dominio
// cerrado, no un catálogo extensible.
// Es quien determina la rutina propuesta. rotation_state
// conserva su rol de avanzar posición y contar microciclos,
// pero deja de indexar la rutina.
// ==========================================
model week_day {
  id          INTEGER  @id @check("BETWEEN 1 AND 7")   // Número ISO-8601 del día: 1 = lunes … 7 = domingo. Coincide con java.time.DayOfWeek.getValue(), de modo que resolver "hoy" a su fila es una lectura directa.
  code        TEXT     @notNull @unique @enum(WeekDay) // Valor del dominio cerrado WeekDay. Las etiquetas ("Lunes", "LUN") son presentación y no se almacenan.
  routine_id  INTEGER  @nullable @fk(routine.id)       // FK → routine. ON DELETE SET NULL. Relación permanente día → rutina. NULL = día registrado sin rutina asignada; es el caso del domingo, y el de cualquier día cuya rutina se borre. El día es el dueño de la relación: apunta a una rutina o a ninguna, nunca a dos. Por eso una rutina SÍ puede ocupar varios días, y asignarle un día que pertenecía a otra rutina lo MUEVE. Editable desde la gestión del plan (`D6-T2`).
}

// ==========================================
// ENTIDAD: daily_routine_override
// PROPÓSITO: Reasignación temporal de la rutina de un día.
// Tabla de fila única. Capa de conveniencia sobre la
// determinación por día: nunca altera rotation_state.
// ==========================================
model daily_routine_override {
  id          INTEGER  @id @default(1) @check("= 1")   // Siempre 1. Garantiza fila única: solo puede existir una reasignación vigente.
  date        TEXT     @notNull @format("YYYY-MM-DD")  // Día ISO al que aplica la reasignación. Es lo que la vuelve temporal: la fila solo se honra cuando coincide con la fecha de hoy. La reversión es semántica, no un borrado programado.
  routine_id  INTEGER  @notNull @fk(routine.id)        // FK → routine. ON DELETE CASCADE. Rutina que se ejecutará hoy en lugar de la del día.
}

// ==========================================
// ENTIDAD: day_skip
// PROPÓSITO: Día que el ejecutante resolvió sin entrenar.
// Tabla de fila única. NO crea session: omitir un día es
// exactamente no haber entrenado, de modo que no aparece
// en el historial, no cuenta como adherencia y no
// silencia la alerta de inactividad.
// ==========================================
model day_skip {
  id    INTEGER  @id @default(1) @check("= 1")   // Siempre 1. Garantiza fila única: solo interesa el día en curso.
  date  TEXT     @notNull @format("YYYY-MM-DD")  // Día ISO omitido. Solo se honra cuando coincide con hoy, así que caduca sola al cambiar el día. Misma mecánica de caducidad que daily_routine_override.
}

// ==========================================
// ENTIDAD: tree_state
// PROPÓSITO: Estado visual del árbol de entrenamiento.
// Tabla de fila única. Dos dimensiones ortogonales: la etapa
// expresa el historial acumulado y la salud expresa la
// recencia del último entrenamiento. Un árbol maduro puede
// estar marchito y un brote puede estar sano.
// FUNCIONALIDAD PURAMENTE VISUAL Y AISLADA: se deriva de
// session y ningún componente de decisión, alerta o KPI lee
// esta tabla. La dependencia es unidireccional.
// ==========================================
model tree_state {
  id                INTEGER  @id @default(1) @check("= 1")           // Siempre 1. Garantiza fila única: el árbol es uno solo.
  health_score      INTEGER  @notNull @check(">= 0 AND <= 100")      // Salud 0–100 por días transcurridos: d <= 2 → 100; 2 < d < 14 → descenso lineal; d >= 14 → 0. El corte de 14 coincide con el umbral de crisis de ROUTINE_INACTIVITY.
  growth_stage      TEXT     @notNull @enum(TreeGrowthStage)         // Etapa por sesiones acumuladas. No retrocede porque el conteo no baja, no por un máximo persistido.
  last_session_date TEXT     @nullable @format("YYYY-MM-DD")         // Fecha de la última sesión COMPLETED o INCOMPLETE. NULL = sin historial, y es la señal única del caso Semilla. Los días transcurridos se derivan de aquí al leer, nunca se persisten: un entero guardado ayer es rancio hoy.
  calculated_at     TEXT     @notNull @format("YYYY-MM-DD")          // Fecha del último recálculo. Hace auditable el orden respecto al barrido de cierre automático del cambio de día.
}

// ==========================================
// ENTIDAD: exercise_one_rm
// PROPÓSITO: 1RM estimado del par (ejercicio, equipamiento).
// Existe mientras alguna serie del par cumple la condición
// de referencia —exactamente 10 repeticiones con RIR
// exactamente 1, sobre una CARGA REAL mayor que 0 (HU-49)— y
// guarda el máximo histórico de esas series con su fecha.
// Toda escritura RECONSTRUYE el par desde sus series de
// referencia (OneRmRecordWriter): al registrar una serie, al
// corregir la última (HU-47), al cambiar el porcentaje del
// ejercicio (CA-49.08) y al registrar un peso corporal (solo
// los pares con series de referencia desde esa fecha). LA TABLA ES LA
// LISTA: sus filas son exactamente lo que la vista muestra,
// así que un par sin serie que califique no existe aquí y no
// se presenta ni con cero ni con guion.
// FUNCIONALIDAD PURAMENTE VISUAL Y AISLADA: se deriva de
// exercise_set y ningún componente de decisión, alerta o KPI
// lee esta tabla. La dependencia es unidireccional, igual que
// la de tree_state.
// ==========================================
model exercise_one_rm {
  exercise_id       INTEGER  @notNull @relation(exercise.id, onDelete: RESTRICT)        // PK compuesta. El ejercicio del par.
  equipment_type_id INTEGER  @notNull @relation(equipment_type.id, onDelete: RESTRICT)  // PK compuesta. El implemento del par: 20 Kg en polea y 20 Kg en mancuerna no son la misma fuerza, así que un solo número por ejercicio mezclaría magnitudes incomparables.
  one_rm_kg         REAL     @notNull @check("> 0")                                     // El récord, en kilogramos. Fórmula 1RM = Carga real / [1.0278 − (0.0278 × Reps)], que a 10 repeticiones es Carga real × 1.3337 (HU-49: con Peso Corporal o Barra Fija la carga real es el peso corporal × porcentaje; con Peso Añadido, cuerpo + lastre; la dominada asistida en Máquina de Dominadas Asistidas sigue sin 1RM). Una serie nueva nunca lo baja; reescribir el historial (corrección, cambio de porcentaje) sí puede bajarlo.
  achieved_on       TEXT     @notNull @format("YYYY-MM-DD")                             // Fecha de la sesión de la serie que fijó el récord (HU-49, CA-49.02). En empate, la más antigua. La fuerza relativa = one_rm_kg ÷ peso corporal vigente en esta fecha (CA-49.03), calculada al leer y nunca persistida.
}

// ==========================================
// ENTIDADES: plan_cardio, session_cardio, cardio_countdown
// PROPÓSITO: La bicicleta que cierra la sesión (HU-55).
// Viven FUERA de plan_assignment y session_exercise a
// propósito: toda estadística de pesas —tonelaje, volumen,
// RIR, progresión, 1RM, alertas, estado de la sesión,
// árbol— lee esas tablas, así que el cardio no puede
// alterarla ni por olvido (CA-55.08, CA-55.09).
// ==========================================
model plan_cardio {
  routine_version_id INTEGER  @id @fk(routine_version.id)  // PK: a lo sumo una bicicleta por rutina. ON DELETE CASCADE.
  exercise_id        INTEGER  @notNull @fk(exercise.id)    // ON DELETE RESTRICT.
  cardio_type        TEXT     @notNull                     // Ver Enum CardioType.
  adaptation_seconds INTEGER  @optional                    // HU-56. Tiempo en adaptación. NULL = la rutina no tiene bicicleta hasta el ritmo completo (Rutina 2).
  full_pace_seconds  INTEGER  @optional                    // HU-56. Tiempo desde la sexta sesión completada. NULL = la asignó el ejecutante: no hay tiempo automático al cual volver (HU-57, CA-57.05).
  is_optional        INTEGER  @notNull @default(0)         // Booleano. Omitirla nunca tiene consecuencias; una opcional no suma como completada (CA-56.03).
  allows_intervals   INTEGER  @notNull @default(0)         // HU-56. Booleano. 1 solo en la Rutina 1 (CA-56.05).
  custom_seconds     INTEGER  @optional                    // HU-57. Tiempo propio, de 300 a 3600 en pasos de 300. Manda sobre las etapas y desactiva los intervalos. NULL = tiempo automático.
}

model session_cardio {
  session_id         INTEGER  @id @fk(session.id)          // PK: a lo sumo una por sesión. ON DELETE CASCADE.
  exercise_id        INTEGER  @notNull @fk(exercise.id)    // ON DELETE RESTRICT.
  cardio_type        TEXT     @notNull                     // Copiado de plan_cardio al INICIAR la sesión, igual que los dos siguientes:
  planned_seconds    INTEGER  @notNull                     // cambiar el plan después no altera lo que la sesión tenía previsto.
  is_optional        INTEGER  @notNull @default(0)
  performed_seconds  INTEGER  @optional                    // Tiempo real, desde 60. NULL = no se hizo (CA-55.07, CA-55.13).
  allows_intervals   INTEGER  @notNull @default(0)         // HU-56. Resuelto al INICIAR: la rutina los permite y hay 10 o más completadas (CA-56.12).
  is_intervals       INTEGER  @notNull @default(0)         // HU-56. 1 = se eligieron intervalos: tipo INTERVALS y 1020 s previstos. cardio_type y planned_seconds conservan lo del plan.
  is_session_only    INTEGER  @notNull @default(0)         // HU-57. 1 = la añadió el ejecutante solo a esta sesión: no suma como completada (CA-57.08).
  // Sesiones completadas (HU-56): NO se guardan, se cuentan. Sesión cerrada, bicicleta del plan, no opcional y tiempo previsto cumplido.
  // Etapas (CardioStageRule): 0-5 adaptación, 6-9 ritmo completo, 10+ ritmo completo con intervalos. No retroceden.
}

model cardio_countdown {
  session_id            INTEGER  @id @fk(session_cardio.session_id)  // La fila existe SOLO mientras la cuenta corre. ON DELETE CASCADE.
  started_at_elapsed_ms INTEGER  @notNull                            // Instante de inicio en el reloj monótono del teléfono. El restante se calcula, nunca se guarda (CA-55.14).
  boot_count            INTEGER  @notNull                            // Arranque del teléfono: si cambió, la cuenta se perdió.
  // No viaja en el respaldo: solo significa algo en ese teléfono y ese arranque.
}

// HU-58. Lo previsto de cada semana, fijado al empezar y sin cambios después (CA-58.06).
// Lo realizado NO se guarda: se suma desde session_cardio de las sesiones cerradas.
model cardio_week {
  week_start         TEXT     @id                          // Lunes de la semana, YYYY-MM-DD. La fila existe aunque no haya nada previsto (CA-58.10).
}

model cardio_week_routine {
  week_start         TEXT     @id @fk(cardio_week.week_start)  // PK compuesta con routine_id. ON DELETE CASCADE.
  routine_id         INTEGER  @id                          // SIN FK a routine: eliminar la rutina no cambia lo que la semana ya previó.
  day_count          INTEGER  @notNull                     // Días de la semana asignados a la rutina. En la semana de instalación, solo desde ese día (CA-58.11).
  planned_seconds    INTEGER  @notNull                     // Tiempo de su bicicleta en cada uno: el propio o el de la etapa del momento.
  // Solo bicicletas no opcionales. Los intervalos no se escriben aquí: al leer, cada sesión cerrada
  // con intervalos cambia un día de su rutina por 1020 s (CardioWeekRule, CA-58.03).
}

// ==========================================
// ENTIDAD: alert
// PROPÓSITO: Alertas generadas por el motor de reglas.
// Informativas y no bloqueantes. Se generan al cierre
// de cada sesión. Se resuelven automáticamente cuando
// la condición que las disparó deja de cumplirse.
// El historial de alertas resueltas se conserva (is_active = 0).
// ==========================================
model alert {
  id           INTEGER  @id @autoincrement         // PK. Identificador único.
  type         TEXT     @notNull                   // Tipo de alerta. Ver Enum AlertType.
  level        TEXT     @notNull                   // Nivel de severidad. Ver Enum AlertLevel.
  exercise_id  INTEGER  @fk(exercise.id) @optional // FK → exercise. Poblado para tipos PLATEAU y LOW_PROGRESSION_RATE. NULL en otros tipos. ON DELETE RESTRICT.
  routine_id   INTEGER  @fk(routine.id) @optional  // FK → routine. Poblado para tipos RIR_OUT_OF_RANGE, ROUTINE_INACTIVITY. NULL en otros tipos. ON DELETE CASCADE.
  muscle_group TEXT     @optional                  // Grupo muscular afectado. Poblado solo para tipo TONNAGE_DROP. Valores: los 14 grupos definidos en muscle_zone.muscle_group.
  message      TEXT     @notNull                   // Frase en lenguaje natural compuesta en el momento de la emisión (HU-33): dice qué se detectó y sobre qué elemento, sin identificadores ni terminología del motor. Ej.: "Elevación Lateral lleva 10 sesiones sin subir carga", "No has entrenado Pull desde hace 16 días". La explicación ampliada y la acción sugerida no se persisten: se recomponen en lectura.
  is_active    INTEGER  @notNull @default(1)       // Booleano. 1 = alerta vigente; 0 = resuelta automáticamente. Las resueltas se conservan como histórico.
  created_at   TEXT     @notNull                   // Fecha de generación ISO 8601.
  resolved_at  TEXT     @optional                  // Fecha de resolución automática ISO 8601. NULL mientras está activa.
}
```

---

## 3. Matriz de Relaciones y Topología

*Define explícitamente las reglas de existencia, dependencia y cardinalidad entre las entidades, así como el comportamiento de las eliminaciones.*

| **Entidad Origen** | **Cardinalidad** | **Entidad Destino** | **Verbo / Naturaleza** | **Regla de Integridad (Comportamiento en Cascada)** |
| --- | :---: | --- | --- | --- |
| `routine` | `1 : N` | `routine_version` | "Tiene versiones" | CASCADE: si se elimina una rutina, sus versiones se eliminan. |
| `routine` | `1 : 1` | `routine_current_version` | "Tiene versión actual" | CASCADE: si se elimina la rutina, se elimina su estado de versión. |
| `routine` | `1 : N` | `week_day` | "Es la rutina de días" | SET NULL: si se elimina la rutina, el día queda registrado sin rutina asignada. El día nunca se elimina — la tabla tiene 7 filas fijas. La cardinalidad es `1 : N` en sentido estricto: una rutina puede ejecutarse varios días de la semana, y un día ejecuta como máximo una rutina. |
| `routine` | `1 : 1` | `daily_routine_override` | "Es reasignada temporalmente" | CASCADE: si se elimina la rutina reasignada, la reasignación desaparece con ella. |
| `exercise` | `N : M` | `equipment_type` | "Admite implementos" | Resuelta por `exercise_equipment`. RESTRICT en ambos lados: ningún ejercicio ni tipo de equipamiento se puede eliminar si existe la relación. La relación es **obligatoria y no vacía**: un ejercicio admite uno o más implementos, nunca cero. Sustituye a la `1 : N` de `equipment_type` → `exercise` que existía hasta HU-39. |
| `equipment_type` | `1 : N` | `exercise_set` | "Es el implemento de series" | RESTRICT: no se puede eliminar un tipo de equipamiento con el que se haya registrado una serie. Es la otra mitad del cambio de HU-39: el equipamiento dejó de ser identidad del catálogo y pasó a ser un dato del registro. |
| `exercise` | `N : M` | `muscle_zone` | "Trabaja zonas" | Resuelta por `exercise_muscle_zone`, que desde HU-41 califica la relación como **principal** o **secundaria**. RESTRICT en ambos lados: ningún ejercicio ni zona se puede eliminar si existe la relación. |
| `equipment_type` | `1 : N` | `plan_assignment` | "Es sugerido en asignaciones" | RESTRICT: un tipo de equipamiento no se puede eliminar mientras el plan lo sugiera. La misma restricción, en la capa Domain, impide retirar del ejercicio una opción que alguna asignación sugiere (CA-41.08). |
| `routine_version` | `1 : N` | `plan_assignment` | "Prescribe ejercicios" | CASCADE: si se elimina una versión, sus asignaciones se eliminan. |
| `exercise` | `1 : N` | `plan_assignment` | "Es asignado en versiones" | RESTRICT: un ejercicio no se puede eliminar si está asignado al plan. |
| `routine_version` | `1 : N` | `session` | "Es ejecutada en sesiones" | RESTRICT: una rutina-versión no se puede eliminar si tiene sesiones asociadas. |
| `session` | `1 : N` | `session_exercise` | "Contiene ejercicios" | CASCADE: si se elimina una sesión, sus ejercicios-en-sesión se eliminan. |
| `exercise` | `1 : N` | `session_exercise (exercise_id)` | "Es ejecutado en sesiones" | RESTRICT: un ejercicio no se puede eliminar si tiene registros en sesiones. |
| `session_exercise` | `1 : N` | `exercise_set` | "Registra series" | CASCADE: si se elimina un ejercicio-en-sesión, sus series se eliminan. |
| `exercise` | `1 : N` | `exercise_progression` | "Tiene un estado de progresión por implemento" | RESTRICT: el estado de progresión es inseparable del ejercicio. Se crea al primer registro **del par**. Un ejercicio entrenado con tres implementos mantiene tres estados independientes. |
| `equipment_type` | `1 : N` | `exercise_progression` | "Segmenta el estado de progresión" | RESTRICT: un tipo de equipamiento no se puede eliminar si algún par lo referencia. |
| `session_exercise` | `1 : N` | `session_exercise_progression` | "Clasifica por implemento" | CASCADE: si se elimina un ejercicio-en-sesión, sus clasificaciones por par se eliminan, igual que sus series. |
| `equipment_type` | `1 : N` | `session_exercise_progression` | "Segmenta la clasificación de la sesión" | RESTRICT: un tipo de equipamiento no se puede eliminar si alguna clasificación lo referencia. |
| `exercise` | `1 : N` | `alert (exercise_id)` | "Genera alertas de progresión" | RESTRICT: un ejercicio no se puede eliminar si tiene alertas asociadas. |
| `routine` | `1 : N` | `alert (routine_id)` | "Genera alertas de rutina" | CASCADE: si se elimina una rutina, sus alertas se eliminan. |
| `exercise` | `1 : N` | `exercise_one_rm` | "Acumula un récord por implemento" | RESTRICT: un ejercicio no se puede eliminar si tiene algún 1RM registrado. |
| `equipment_type` | `1 : N` | `exercise_one_rm` | "Identifica el par del récord" | RESTRICT: un tipo de equipamiento no se puede eliminar si algún 1RM lo referencia. |
| `routine_version` | `1 : 0..1` | `plan_cardio` | "Cierra con cardio" | CASCADE: si se elimina una versión, su bicicleta se elimina (HU-55). |
| `session` | `1 : 0..1` | `session_cardio` | "Registra su cardio" | CASCADE: descartar una sesión elimina sus minutos (CA-55.11). |
| `session_cardio` | `1 : 0..1` | `cardio_countdown` | "Tiene una cuenta en marcha" | CASCADE: sin sesión no queda ninguna cuenta corriendo. |
| `cardio_week` | `1 : N` | `cardio_week_routine` | "Tenía previsto" | CASCADE (HU-58). Las rutinas se guardan por id, sin relación con `routine`. |
| `exercise` | `1 : N` | `plan_cardio`, `session_cardio` | "Es el cardio de" | RESTRICT, igual que en las asignaciones. |
| `exercise_set` | `—` | `exercise_one_rm` | **Sin relación declarada** | `exercise_one_rm` no apunta a la serie que lo produjo. La dependencia es de **lectura** —el récord se calcula al persistir la serie— y no de integridad: una FK haría que borrar la serie arrastrara un máximo que, sin retro-cálculo, ya no se podría reconstruir. La dirección es única, como en `tree_state`: el 1RM lee del historial y ninguna entidad del sistema lee del 1RM. |
| `session` | `1 : N` | `session_withdrawal` | "Registra retiros temporales" | CASCADE: si se elimina una sesión, sus retiros se eliminan. El retiro es un dato de la sesión, del mismo orden que una serie. |
| `exercise` | `1 : N` | `session_withdrawal` | "Fue retirado de sesiones" | RESTRICT: un ejercicio no se puede eliminar si alguna sesión registra haberlo retirado. |
| `plan_assignment` | `—` | `session_withdrawal` | **Sin relación declarada** | El retiro **no toca el plan**. `session_withdrawal` no apunta a la asignación retirada, y no podría: el ajuste es temporal y el plan por defecto queda intacto (CA-43.08). La siguiente sesión de esa rutina vuelve a proponer su composición original. |
| `tree_state` | `—` | `—` | **Sin relaciones** | `tree_state` no declara ninguna clave foránea. Se **deriva** de `session` por cálculo, no por referencia: la dependencia es de lectura y no de integridad, y una FK a `session` la convertiría en integridad haciendo que borrar una sesión arrastrara el árbol. La dirección es única — el árbol lee del historial y ninguna entidad del sistema lee del árbol. |

---

## 4. Dominios Cerrados (Enums y Catálogos)

*Conjuntos de valores estáticos predefinidos que limitan la entrada de datos, previniendo la entropía y asegurando la consistencia semántica. Implementados como TEXT con CHECK constraint en el esquema y como enum class en la capa de aplicación.*

```
enum SessionStatus {
  IN_PROGRESS  // Sesión iniciada. El ejecutante está registrando series. Solo puede existir una a la vez.
  COMPLETED    // Sesión cerrada como completada. Todas las series de todos los ejercicios fueron registradas. Inmutable.
  INCOMPLETE   // Sesión cerrada sin completar todos los ejercicios. Los datos parciales se conservan. Inmutable.
}

enum ProgressionClassification {
  // HU-53 — lectura única de la sesión de los ejercicios del rango 8–12 (HypertrophyRangeRule.readSession).
  // Se compara con la sesión anterior del MISMO par y se aplica la primera que se cumpla:
  FIRST_SESSION    // Primera sesión: el par no tiene sesión anterior. Neutra.
  WEIGHT_ADJUSTED  // Peso ajustado: el peso de trabajo (el de la primera serie del par, HU-60; con la bajada obligatoria, el último registrado) bajó, lo decida El Ejecutante, o se aplicó la bajada obligatoria de HU-54 en la sesión —en ese caso sin compararla con la anterior (CA-54.06)—. Neutra; es la nueva base de comparación. La racha queda en 1 si la primera serie llegó a 12, y en 0 si no o si hubo bajada obligatoria (CA-60.06, CA-60.09). Precedencia: FIRST_SESSION > WEIGHT_ADJUSTED > CONSOLIDATION > PROGRESSION > NO_PROGRESS.
  CONSOLIDATION    // Consolidación n de 2: 12 o más repeticiones en la PRIMERA SERIE del par, sin importar las demás (HU-60). Cuenta como avance.
  PROGRESSION      // Progresión: el peso de trabajo subió, o alguna posición común, hecha con el mismo peso en ambas sesiones, ganó repeticiones, aunque otra haya perdido. Cuenta como avance.
  NO_PROGRESS      // Sin avance: ninguna de las anteriores. Suma al contador de estancamiento.
  // La caída de repeticiones dentro de la sesión (12→10→9) nunca interviene, ni el peso medio, ni las repeticiones totales, ni el RIR (CA-53.18).
  // Isométricos y ejercicios al fallo técnico (fuera del rango, CA-53.17) conservan su lectura por segundos/repeticiones totales, sin RIR:
  POSITIVE_PROGRESSION  // Progresando: más segundos/repeticiones totales (o más carga, al fallo con carga).
  MAINTENANCE           // Manteniendo: los mismos totales con la misma carga.
  REGRESSION            // Regresando: menos totales, o menos carga al fallo con carga.
  // NULL solo en isométricos y al fallo sin historial previo.
  // SESIÓN CON AVANCE (progresión lenta, Métricas, tendencia por grupo): PROGRESSION, CONSOLIDATION, POSITIVE_PROGRESSION.
  // NEUTRAS (fuera del numerador, del denominador y del mínimo de la ventana): FIRST_SESSION, WEIGHT_ADJUSTED (RN-9).
}

enum ProgressionDifficulty {
  LOW     // Dificultad baja (×1). Compuestos multiarticulares pesados de tren inferior y de empuje o tracción pesada: prensa inclinada, sentadilla hack, peso muerto rumano, press de banca, press militar, remo T, hip thrust.
  MEDIUM  // Dificultad media (×1.5). Valor por defecto de toda la entidad: aplica al resto del catálogo seed y a todo ejercicio creado por el ejecutante que no declare otra cosa.
  HIGH    // Dificultad alta (×2). Aislamiento de zonas musculares pequeñas, donde el salto mínimo disponible representa un porcentaje alto de la carga habitual: elevaciones laterales, curls, extensiones de tríceps, face pull, vuelos posteriores, aperturas.
}

enum ExerciseProgressionStatus {
  NO_HISTORY    // Estado inicial. El ejercicio se ha ejecutado 0 o 1 vez. Sin base de comparación suficiente.
  IN_PROGRESSION // El par avanza o ajustó el peso: su contador de estancamiento está por debajo del umbral. Estado saludable.
  IN_PLATEAU    // El contador de sesiones consecutivas Sin avance (ninguna serie sumó repeticiones) alcanzó el umbral efectivo del ejercicio (HU-53). La alerta propone revisar descanso/técnica/RIR, bajar el peso un escalón y cambiar a la alternativa del puesto.
  MASTERED      // Estado terminal exclusivo para ejercicios isométricos. Todas las series prescritas alcanzaron ≥ 45 segundos. El ejercicio ya no ofrece estímulo progresivo suficiente en su variante actual.
}

enum WeekDay {
  MONDAY     // Lunes. id = 1.
  TUESDAY    // Martes. id = 2.
  WEDNESDAY  // Miércoles. id = 3.
  THURSDAY   // Jueves. id = 4.
  FRIDAY     // Viernes. id = 5.
  SATURDAY   // Sábado. id = 6.
  SUNDAY     // Domingo. id = 7. En el plan predeterminado queda registrado como día SIN rutina asignada (week_day.routine_id = NULL). No es ausencia de día: el descanso es un concepto visible, y el modelo admite asignarle rutina en el futuro sin cambiar de forma.
  // El identificador de cada valor es su número ISO-8601, idéntico a java.time.DayOfWeek. Las etiquetas de presentación no viven en la base de datos.
  // La relación de cada día con su rutina es editable por el ejecutante desde la gestión del plan; los siete valores del dominio, no.
}

enum MovementCategory {
  PUSH  // Empuje. Press, aperturas, elevaciones laterales, extensiones de tríceps.
  PULL  // Jalón. Remos, jalones, dominadas, curls, trapecio y TODO lo que trabaja abdomen (RN-10).
  LEGS  // Pierna. Categoría completamente aislada de las otras dos.
  CARDIO  // Cardio (HU-55). Solo la Bicicleta Estática. No es elegible como categoría: crear o cambiar un ejercicio a Cardio se rechaza (`MovementCategory.STRENGTH` son las tres anteriores). Ninguna rutina es de Cardio, pero la bicicleta puede cerrar cualquiera (HU-57).
  // HU-46. Una sola por ejercicio y por rutina. La compatibilidad es igualdad estricta (MovementCategoryRule).
  // Las etiquetas «Empuje», «Jalón», «Pierna» son presentación y no se almacenan.
}

enum CardioType {
  ZONE_2     // "Zona 2". 75 a 85 RPM, resistencia baja a media.
  EASY       // "Suave". Ritmo cómodo, resistencia baja, esfuerzo 6 de 10.
  VERY_EASY  // "Muy suave". Pedaleo muy ligero para soltar las piernas.
  INTERVALS  // "Intervalos". HU-56. Lo elige el ejecutante; nunca está en plan_cardio ni en session_cardio.cardio_type: sale de is_intervals = 1.
  // HU-55. Es guía en pantalla, no un dato que el ejecutante reporte: resistencia, RPM y esfuerzo no se registran (RN-3).
}

enum WeightUnit {
  KG  // Kilogramos. Unidad canónica y valor por defecto. Paso de captura de los controles de ajuste: 0.5 Kg.
  LB  // Libras. Unidad alternativa de captura para implementos rotulados en libras. Paso de captura: 1 lb. El valor se convierte a kilogramos antes de persistirse (factor 0.45359237, 2 decimales).
}

enum TreeGrowthStage {
  SEED    // Semilla. 0 sesiones registradas. Estado de partida: no se muestra conteo de días porque no hay referencia contra la cual contar.
  SPROUT  // Brote. De 1 a 9 sesiones.
  YOUNG   // Joven. De 10 a 29 sesiones.
  MATURE  // Maduro/Florecido. 30 sesiones o más.
}

enum RepsMode {
  STANDARD           // "8-12" — rango estándar de repeticiones para la mayoría de ejercicios. Se aplica la lectura única de HU-53: progresar es sumar repeticiones en cualquier serie; consolidar es 12 o más en la primera serie (HU-60), y 2 sesiones seguidas con el mismo peso dejan pendiente la indicación de subir, sin número, hasta cumplirla (HU-54). Desde HU-54 la primera serie que no llega a 8 obliga a bajar el peso en la segunda serie del mismo par, y esa sesión es «Peso ajustado».
  TO_TECHNICAL_FAILURE // "TO_TECHNICAL_FAILURE" — sin límite superior. Solo para Flexiones (is_to_technical_failure=1). Progresión por repeticiones totales.
  ISOMETRIC_SECONDS  // "30-45_SEC" — rango en segundos para ejercicios isométricos (is_isometric=1). Progresión por segundos sostenidos.
}

enum AlertType {
  PLATEAU                   // Ejercicio en estado de meseta: alcanzó su umbral efectivo de sesiones sin progresión. Entidad afectada: exercise_id.
  LOW_PROGRESSION_RATE      // Tasa de progresión del ejercicio < 40% (MEDIUM_ALERT) o < 20% (CRISIS) en 4 semanas. Entidad: exercise_id.
  RIR_OUT_OF_RANGE          // RIR promedio de la rutina < 0.5 (riesgo fatiga) o > 1.8 (carga conservadora) durante 2+ sesiones. Entidad: routine_id.
  LOW_ADHERENCE             // Adherencia semanal < 60%. Sin entidad específica — alerta global.
  TONNAGE_DROP              // Tonelaje del grupo muscular cayó > 10% (MEDIUM_ALERT) o > 20% (CRISIS) respecto al microciclo anterior. Entidad: muscle_group.
  ROUTINE_INACTIVITY        // Sin ejecutar una rutina > 10 días (MEDIUM_ALERT) o > 14 días (CRISIS). Entidad: routine_id.
}

enum AlertLevel {
  CRISIS       // Condición crítica que requiere acción inmediata. Ej: tasa de progresión < 20%, inactividad > 14 días.
  HIGH_ALERT   // Condición grave que requiere atención pronta. Ej: meseta activa.
  MEDIUM_ALERT // Condición informativa que merece seguimiento. Ej: tasa de progresión < 40%, inactividad > 10 días.
}

enum MuscleGroup {
  Pecho          // Agrupa: Pecho Medio, Pecho Superior, Pecho Inferior.
  Espalda        // Agrupa: Espalda Media, Dorsal Ancho, Espalda Alta, Trapecio, Espalda Baja.
  Abdomen        // Zona única. Sin subdivisión.
  Hombro         // Zona única. Sin subdivisión.
  Tríceps        // Zona única. Sin subdivisión.
  Bíceps         // Zona única. Sin subdivisión.
  Cuádriceps     // Zona única. Sin subdivisión.
  Isquiotibiales // Zona única. Sin subdivisión.
  Glúteos        // Zona única. Sin subdivisión.
  Aductores      // Zona única. Sin subdivisión.
  Abductores     // Zona única. Sin subdivisión.
  Gemelos        // Zona única. Sin subdivisión.
  Antebrazo      // Zona única. Sin subdivisión.
  Cuello         // Zona única. Sin subdivisión.
}
```

---

## 5. Máquina de Estados (Ciclos de Vida)

*Para las entidades que mutan con el tiempo, define estrictamente los estados posibles y las transiciones legales.*

### 5.1. Ciclo de Vida de: `session`

- **Antes del Nacimiento (determinación):** la rutina de la sesión se resuelve por el día de la semana — `week_day.routine_id` del día de hoy — sustituida por `daily_routine_override.routine_id` cuando existe una reasignación cuya `date` es hoy. Si la resolución no arroja rutina, el día es de descanso y no nace ninguna sesión.
- **Día resuelto (nacimiento bloqueado):** un día se resuelve al cerrar una sesión con esa fecha o al registrarlo en `day_skip`. Resuelto, **no nace ninguna sesión más ese día**: es lo que impide ejecutar la misma rutina varias veces en la misma jornada. La interfaz informa qué toca el siguiente día con rutina, sin permitir iniciarlo.
- **Cierre condicionado:** cerrar exige **al menos una fila en `exercise_set`**. Sin ninguna no hay nada que terminar, y persistirla como `INCOMPLETE` la haría contar en la adherencia y silenciar la inactividad de su rutina. La sesión permanece `IN_PROGRESS` y es reanudable: el ejecutante puede salir y volver.
- **Muerte prematura (cancelación del día):** la única salida de una sesión `IN_PROGRESS` sin series es cancelar el día (`B1-T5`), que la **borra** y registra la fecha en `day_skip`. **No avanza `rotation_state`** — no hubo sesión que contar. Con una sola serie registrada la cancelación deja de estar disponible: lo entrenado se conserva cerrando como `INCOMPLETE`.
- **Cierre automático al cambiar el día:** una sesión `IN_PROGRESS` cuya `date` es anterior a hoy pertenece a un día que terminó y no puede continuarse. El sistema la resuelve por el ejecutante: **con al menos una serie** la cierra con el protocolo completo y queda `INCOMPLETE`, conservando su `date` original —el día que sí se entrenó—; **sin ninguna serie** la borra. El barrido corre al abrir la app y al cruzar la medianoche con la app abierta. El día no entrenado **no deja registro propio**: su ausencia de sesión ya es lo que leen el historial, la adherencia y la alerta de inactividad. La reasignación se agota en la determinación: `session` no guarda de dónde vino la rutina, y `rotation_state` no participa en esta resolución. Es la frontera por la que la reasignación temporal no puede alterar la rotación cíclica.
- **Lectura posterior sin efecto (árbol de entrenamiento):** cerrar una sesión dispara el recálculo de `tree_state`, y el barrido del cambio de día lo dispara **después** de resolver la sesión rancia, nunca antes — el barrido conserva la `date` original, y recalcular primero leería una fecha de último entrenamiento desactualizada. El recálculo **no altera `session` ni ninguna de sus transiciones**: es una lectura agregada del historial, es best-effort y su fallo no impide el cierre.
- **Estado Inicial (Nacimiento):** `IN_PROGRESS` — se asigna al crear la sesión.
- **Estados Finales (Terminación):** `COMPLETED`, `INCOMPLETE` — una vez alcanzados, la sesión y todos sus datos son **inmutables**.
- **Ventana de corrección (HU-47):** mientras la sesión está `IN_PROGRESS`, su última serie registrada —la de mayor `id` entre las de la sesión— es corregible en peso, repeticiones, RIR y unidad. Registrar otra serie la mueve, y la transición a `COMPLETED`/`INCOMPLETE` la cierra. Corregir no altera el estado de la sesión, el de sus ejercicios ni su completitud. Reconstruye el 1RM del par corregido. Desde HU-54 la corrección cumple las mismas restricciones de peso que el registro: si no las cumple, no se escribe nada.

| **Estado Origen** | **Evento / Trigger** | **Estado Destino** | **Condiciones / Validaciones Previas** |
| --- | --- | --- | --- |
| `IN_PROGRESS` | El ejecutante cierra la sesión habiendo completado todos los ejercicios | `COMPLETED` | Todos los ejercicios de la sesión tienen `is_finalized = 1`. |
| `IN_PROGRESS` | El ejecutante cierra la sesión sin completar todos los ejercicios | `INCOMPLETE` | Al menos un ejercicio no tiene `is_finalized = 1`. Los datos parciales se conservan. |
| `IN_PROGRESS` | La app se cierra inesperadamente (crash) | `IN_PROGRESS` (persiste) | El estado se mantiene. Al reabrir, se detecta la sesión activa y se ofrece reanudarla. |

### 5.2. Ciclo de Vida de: `exercise` (estado dentro de una sesión — `session_exercise`)

- **Estado Inicial (Nacimiento):** `NOT_STARTED` — al crear la sesión, todos los ejercicios se crean con 0 series y `is_finalized = 0`.
- **Estado Final (Terminación):** `COMPLETED` — una vez finalizado, no acepta más series.
- **Nota:** Este ciclo de vida es derivado — no existe una columna de estado explícita; se calcula a partir de `is_finalized` y el conteo de series.

| **Estado Origen** | **Evento / Trigger** | **Estado Destino** | **Condiciones / Validaciones Previas** |
| --- | --- | --- | --- |
| `NOT_STARTED` | El ejecutante registra la primera serie del ejercicio | `IN_EXECUTION` | La serie cumple: weight_kg ≥ 0, reps ≥ 1, rir ∈ [0,2]. |
| `IN_EXECUTION` | El ejecutante registra más series del ejercicio | `IN_EXECUTION` | Cada serie adicional cumple las mismas restricciones. |
| `IN_EXECUTION` | El ejecutante finaliza el ejercicio explícitamente | `COMPLETED` | `is_finalized` se establece a 1. No se permiten más series. |
| `NOT_STARTED` / `IN_EXECUTION` | El ejecutante cierra la sesión | `COMPLETED` | Todos los ejercicios no finalizados se marcan `is_finalized = 1` automáticamente al cerrar. |

### 5.3. Ciclo de Vida de: `exercise_progression`

**El ciclo de vida es del par `(ejercicio, equipamiento)`, no del ejercicio.** Cada implemento recorre estos estados por su cuenta y contra su propio histórico. La lectura del ejercicio se **deriva** de sus pares con `ProgressionConsolidationRule` y no se persiste:

- **Progresa** si **alguno** de sus pares progresó — disyunción. Es lo que impide que alternar implementos diluya la progresión general.
- **Entra en meseta** solo si **todos** sus pares alcanzaron el umbral efectivo — conjunción. Es lo que impide declarar una meseta que un implemento desmiente.

La clasificación consolidada de cada sesión se persiste en `session_exercise.progression_classification` con el orden `CONSOLIDATION > PROGRESSION > POSITIVE_PROGRESSION > NO_PROGRESS > MAINTENANCE > REGRESSION > WEIGHT_ADJUSTED > FIRST_SESSION > NULL` (HU-53): un par con avance basta, las neutras solo quedan si todos los pares lo son, y estrenar un implemento es `FIRST_SESSION` (o `NULL` en isométricos), nunca una regresión.

- **Estado Inicial (Nacimiento):** `NO_HISTORY` — se crea al registrar la primera serie **del par**.
- **Estado Final (Terminación):** `MASTERED` — exclusivo para ejercicios isométricos. Una vez alcanzado, no retrocede.

| **Estado Origen** | **Evento / Trigger** | **Estado Destino** | **Condiciones / Validaciones Previas** |
| --- | --- | --- | --- |
| `NO_HISTORY` | Se cierra una sesión con ≥ 2 registros históricos **del par** | `IN_PROGRESSION` o `IN_PLATEAU` | Con al menos 2 sesiones del mismo par, el motor puede calcular progresión. Aplica la clasificación correspondiente. Una sesión en la que el ejercicio se entrenó **solo con otro implemento** no cuenta como sesión anterior del par. |
| `IN_PROGRESSION` | Se cierra sesión con `PROGRESSION`, `CONSOLIDATION` o `WEIGHT_ADJUSTED` (`POSITIVE_PROGRESSION` fuera del rango) | `IN_PROGRESSION` | `sessions_without_progression` se resetea a 0 (CA-53.07). |
| `IN_PROGRESSION` | Se cierra sesión con `NO_PROGRESS` (`MAINTENANCE` o `REGRESSION` fuera del rango) | `IN_PROGRESSION` o `IN_PLATEAU` | `sessions_without_progression` **del par** se incrementa. Si alcanza el umbral efectivo del ejercicio → el par transita a `IN_PLATEAU`. El umbral efectivo se compone en cada evaluación, de modo que cambiar la dificultad del ejercicio o el umbral base reevalúa la condición sin reiniciar el contador ni recalcular estados ya asignados. **El ejercicio no se declara en meseta —ni se emite la alerta `PLATEAU`— hasta que todos sus pares alcanzan el umbral.** |
| `IN_PLATEAU` | Se cierra sesión con `PROGRESSION`, `CONSOLIDATION` o `WEIGHT_ADJUSTED` (`POSITIVE_PROGRESSION` fuera del rango) | `IN_PROGRESSION` | `sessions_without_progression` se resetea a 0. La meseta y su alerta se resuelven solas (CA-53.08). |
| `IN_PLATEAU` | Se cierra sesión con `NO_PROGRESS` (`MAINTENANCE` o `REGRESSION` fuera del rango) | `IN_PLATEAU` | `sessions_without_progression` continúa acumulando. La alerta `PLATEAU` ya emitida propone sus tres acciones, sin pesos numéricos (CA-53.08). |
| `IN_EXECUTION` (isométrico) | Se cierra sesión con todas las series ≥ 45 segundos | `MASTERED` | Solo para ejercicios con `is_isometric = 1`. Estado terminal: el ejercicio no ofrece más estímulo progresivo en su variante actual. |

---

## 6. Datos Semilla y Retención (Termodinámica del Dato)

### 6.1. Condiciones de Inicialización (Big Bang)

*Registros que deben existir en el momento cero del despliegue, antes de la primera interacción del ejecutante.*

- **`muscle_zone` (33 filas):** Catálogo completo de zonas musculares precargado, con granularidad anatómica desde HU-41. Definido en `data/local/seed/MuscleZoneCatalog.kt`. El `sort_order` es la posición declarada y gobierna el orden del selector; el `id` encoda la historia del catálogo, no el orden. Valores:

  | sort_order | id | name | muscle_group | origen |
  |:---:|:---:|------|--------------|--------|
  | 1 | 2 | Pectoral Superior | Pecho | renombrada desde *Pecho Superior* |
  | 2 | 1 | Pectoral Medio | Pecho | renombrada desde *Pecho Medio* |
  | 3 | 3 | Pectoral Inferior | Pecho | renombrada desde *Pecho Inferior* |
  | 4 | 21 | Pectoral Mayor | Pecho | nueva |
  | 5 | 22 | Deltoides Anterior | Hombro | nueva |
  | 6 | 23 | Deltoides Lateral | Hombro | nueva |
  | 7 | 24 | Deltoides Posterior | Hombro | nueva |
  | 8 | 25 | Manguito Rotador | Hombro | nueva |
  | 9 | 5 | Dorsal Ancho | Espalda | existente |
  | 10 | 16 | Espalda Alta | Espalda | existente |
  | 11 | 17 | Trapecio | Espalda | existente |
  | 12 | 26 | Trapecio Superior | Espalda | nueva |
  | 13 | 27 | Trapecio Inferior | Espalda | nueva |
  | 14 | 28 | Romboides | Espalda | nueva |
  | 15 | 18 | Erectores Espinales | Espalda | renombrada desde *Espalda Baja* |
  | 16 | 9 | Bíceps Braquial | Bíceps | renombrada desde *Bíceps* |
  | 17 | 29 | Bíceps — Cabeza Larga | Bíceps | nueva |
  | 18 | 30 | Bíceps — Cabeza Corta | Bíceps | nueva |
  | 19 | 8 | Tríceps Braquial | Tríceps | renombrada desde *Tríceps* |
  | 20 | 31 | Tríceps — Cabeza Larga | Tríceps | nueva |
  | 21 | 32 | Tríceps — Cabeza Lateral | Tríceps | nueva |
  | 22 | 33 | Tríceps — Cabeza Medial | Tríceps | nueva |
  | 23 | 34 | Braquial | Antebrazo | nueva |
  | 24 | 35 | Braquiorradial | Antebrazo | nueva |
  | 25 | 6 | Recto Abdominal | Abdomen | renombrada desde *Abdomen* |
  | 26 | 36 | Oblicuos | Abdomen | nueva |
  | 27 | 10 | Cuádriceps | Cuádriceps | existente |
  | 28 | 11 | Isquiotibiales | Isquiotibiales | existente |
  | 29 | 15 | Glúteo Mayor | Glúteos | renombrada desde *Glúteos* |
  | 30 | 12 | Aductores | Aductores | existente |
  | 31 | 13 | Abductores | Abductores | existente — **sin ejercicio seed** |
  | 32 | 14 | Gastrocnemio | Gemelos | renombrada desde *Gemelos* |
  | 33 | 20 | Cuello | Cuello | existente — **sin ejercicio seed** |

  *Tres zonas se retiraron en HU-41 por quedar cubiertas por otras más específicas, y sus identificadores quedan libres sin reutilizarse:* `4 Espalda Media` (cubierta por trapecio, romboides y espalda alta), `7 Hombro` (por los tres deltoides y el manguito rotador) y `19 Antebrazo` (por braquial y braquiorradial). *`Abductores` y `Cuello` se conservan sin ejercicio* para que el ejecutante pueda catalogar ejercicios propios de esas zonas. *`Core` no se crea:* no es un músculo sino una región, y los movimientos anti-rotación se catalogan por `Oblicuos` y `Recto Abdominal`.

- **`equipment_type` (35 filas):** Catálogo completo de tipos **atómicos** precargado. Definido en `data/local/seed/EquipmentCatalog.kt`. El identificador es la posición declarada (HU-52 renumeró el catálogo para que las 19 máquinas específicas ocupen el lugar de la antigua `Máquina`, antes de `Máquina Smith`):

  | id | Nombre | Origen |
  |----|--------|--------|
  | 1 | Máquina Dual de Abducción y Aducción | nuevo en HU-52 |
  | 2 | Máquina Hack Squat | nuevo en HU-52 |
  | 3 | Máquina Prensa de 45° | nuevo en HU-52 |
  | 4 | Máquina Flexo-Extensión de Pierna Dual | nuevo en HU-52 |
  | 5 | Máquina Remo T | nuevo en HU-52 |
  | 6 | Máquina V-Squat | nuevo en HU-52 |
  | 7 | Máquina Contractor | nuevo en HU-52 |
  | 8 | Máquina de Vuelos Posteriores | nuevo en HU-52 |
  | 9 | Máquina de Crunch Abdominal | nuevo en HU-52 |
  | 10 | Máquina de Curl Predicador | nuevo en HU-52 |
  | 11 | Máquina de Elevaciones Laterales | nuevo en HU-52 |
  | 12 | Máquina Hip Thrust | nuevo en HU-52 |
  | 13 | Máquina de Press Inclinado | nuevo en HU-52 |
  | 14 | Máquina de Press de Pecho | nuevo en HU-52 |
  | 15 | Máquina de Press de Hombro | nuevo en HU-52 |
  | 16 | Máquina de Jalón al Pecho | nuevo en HU-52 |
  | 17 | Máquina de Pull-Over | nuevo en HU-52 |
  | 18 | Máquina de Remo Sentado | nuevo en HU-52 |
  | 19 | Máquina de Dominadas Asistidas | nuevo en HU-52 |
  | 20 | Máquina Smith | nuevo en HU-39 |
  | 21 | Polea | existente |
  | 22 | Polea con Cuerda | nuevo en HU-59 — solo Pull-Over |
  | 23 | Barra | renombrado desde *Barra de Pesas* |
  | 24 | Barra Fija | existente |
  | 25 | Mancuerna | existente (singular) |
  | 26 | Pesa Rusa | renombrado desde *Kettlebell* |
  | 27 | Banda Elástica | existente |
  | 28 | Peso Corporal | renombrado desde *Cuerpo* |
  | 29 | Peso Añadido | nuevo en HU-39 |
  | 30 | Barra EZ | existente — sin ejercicio seed |
  | 31 | TRX/Suspensión | existente — sin ejercicio seed |
  | 32 | Balón Medicinal | existente — sin ejercicio seed |
  | 33 | Rodillo de Abdomen | existente — sin ejercicio seed |
  | 34 | Paralelas/Dip Station | existente — sin ejercicio seed |
  | 35 | Bicicleta Estática | nuevo en HU-55 |

  *HU-39 retiró 10 tipos por compuestos, duplicados o por no constituir maquinaria independiente:* `Mancuernas` (plural, colapsado en *Mancuerna*), `Pesa`, `Máquina Multiestación` (subsumido entonces en *Máquina*), `Polea con Cuerda` y `Polea con Barra en V` (son agarres, no equipamiento), `Mancuerna o Polea`, `Mancuerna o Polea o Barra`, `Barra o Mancuernas`, `Mancuernas o Polea` y `Mancuerna o Pesa Rusa`. **Ningún tipo del catálogo expresa una disyunción: un tipo, un implemento.**

  *HU-59 recupera `Polea con Cuerda`, solo para el Pull-Over.* Un agarre es implemento únicamente cuando cambia el peso que se mueve: con la barra el ejecutante movía 70 u 80 lb y con la cuerda mueve 50 o 60 lb. Así cada agarre tiene su propio historial, racha y 1RM. `Polea` conserva su nombre y es la opción para hacerlo con barra. En los demás ejercicios la cuerda sigue siendo `Polea`. Los tipos desde `Barra` suben una posición.

  *HU-52 retiró el implemento genérico `Máquina`* (id 1 hasta entonces): con la progresión por par ejercicio–implemento (HU-40) mezclaba en un mismo historial máquinas con palancas y pilas de peso distintas. Lo reemplazan las **19 máquinas específicas** del gimnasio del ejecutante (ids 1-19), y los otros 14 tipos conservan nombre y orden con ids 20-33. Una máquina puede servir a varios ejercicios: `Máquina Flexo-Extensión de Pierna Dual` sirve a *Extensión de Cuádriceps* y a *Curl de Isquiotibiales Sentado*, y `Máquina V-Squat` a *Sentadilla Squat* y a *Elevación de Pantorrilla de Pie*; cada ejercicio conserva su propio historial, progresión y 1RM con ella (par ejercicio–implemento). La `Máquina Contractor` no sirve para vuelos posteriores: *Vuelos Posteriores (Pájaros)* usa la `Máquina de Vuelos Posteriores`.

  *Los cinco últimos nacen sin ejercicio seed y quedan disponibles para los ejercicios que cree el ejecutante.*

  *Implementos creados por el ejecutante (HU-52).* La tabla ya no es cerrada: desde el formulario de **creación** de ejercicio («+ Nuevo implemento») el ejecutante puede crear un tipo. Recibe el siguiente id autoincremental (36, 37…), así que se lista después de los 35 sembrados, en orden de creación; el nombre se guarda normalizado (sin espacios al inicio ni al final y con los espacios repetidos reducidos a uno), con hasta 50 caracteres, y es único sin distinguir mayúsculas, tildes ni espacios sobrantes frente a sembrados y creados (`EquipmentNameValidator`). Queda disponible para cualquier ejercicio desde que se crea, se conserva aunque se cancele el ejercicio desde el que se creó, y se respalda y restaura con su nombre como el resto de `equipment_type` (formato de respaldo sin cambios). Para la captura de carga se comporta como cualquier implemento sin comportamiento especial (`ExternalLoadRule`): pide carga fuera del peso corporal y no la habilita dentro; la normalización impide crear otro `Peso Corporal` o `Peso Añadido`. Editar o eliminar implementos queda fuera del alcance.

- **`exercise` (39 filas):** Catálogo base de ejercicios precargados con sus flags correspondientes y los implementos que admiten. Definido en `data/local/seed/ExerciseCatalog.kt`:

  | name | equipamientos admitidos | is_bodyweight | is_isometric | is_to_technical_failure |
  |------|-------------------------|:---:|:---:|:---:|
  | Aductores | Máquina Dual de Abducción y Aducción, Polea, Banda Elástica | 0 | 0 | 0 |
  | Cruce de Polea Alta | Polea | 0 | 0 | 0 |
  | Crunch Abdominal | Peso Corporal, Polea, Máquina de Crunch Abdominal | 0 | 0 | 0 |
  | Curl Bayesian en Banco Inclinado | Polea, Mancuerna | 0 | 0 | 0 |
  | Curl de Concentración | Mancuerna, Polea | 0 | 0 | 0 |
  | Curl de Isquiotibiales Sentado | Máquina Flexo-Extensión de Pierna Dual | 0 | 0 | 0 |
  | Curl de Martillo Cruzado | Mancuerna, Polea | 0 | 0 | 0 |
  | Curl de Predicador | Barra, Mancuerna, Máquina de Curl Predicador, Polea | 0 | 0 | 0 |
  | Elevación de Pantorrilla de Pie | Máquina V-Squat, Máquina Smith | 0 | 0 | 0 |
  | Elevación Lateral | Mancuerna, Polea, Máquina de Elevaciones Laterales | 0 | 0 | 0 |
  | Extensión de Cuádriceps | Máquina Flexo-Extensión de Pierna Dual | 0 | 0 | 0 |
  | Extensión de Tríceps (Pushdown) | Polea | 0 | 0 | 0 |
  | Extensión de Tríceps sobre Cabeza | Mancuerna, Barra, Polea | 0 | 0 | 0 |
  | Face Pull | Polea, Banda Elástica | 0 | 0 | 0 |
  | Hip Thrust | Barra, Máquina Hip Thrust, Mancuerna, Máquina Smith | 0 | 0 | 0 |
  | Peso Muerto Rumano | Barra, Mancuerna, Máquina Smith | 0 | 0 | 0 |
  | Prensa Inclinada | Máquina Prensa de 45° | 0 | 0 | 0 |
  | Press de Banca Inclinado | Barra, Mancuerna, Máquina de Press Inclinado, Máquina Smith | 0 | 0 | 0 |
  | Press de Banca Plano | Barra, Mancuerna, Máquina de Press de Pecho, Máquina Smith | 0 | 0 | 0 |
  | Press Pallof | Polea, Banda Elástica | 0 | 0 | 0 |
  | Remo T Inclinado | Barra, Máquina Remo T | 0 | 0 | 0 |
  | Sentadilla Búlgara | Peso Corporal, Mancuerna, Barra, Máquina Smith | 0 | 0 | 0 |
  | Sentadilla Sumo | Mancuerna, Pesa Rusa, Barra, Polea | 0 | 0 | 0 |
  | Sentadilla Hack | Máquina Hack Squat, Barra | 0 | 0 | 0 |
  | Jalón al Pecho | Polea, Máquina de Jalón al Pecho | 0 | 0 | 0 |
  | Vuelos Posteriores (Pájaros) | Mancuerna, Polea, Máquina de Vuelos Posteriores | 0 | 0 | 0 |
  | Remo al Mentón | Barra, Polea, Mancuerna | 0 | 0 | 0 |
  | Aperturas | Mancuerna, Polea, Máquina Contractor | 0 | 0 | 0 |
  | Pull-Over | Mancuerna, Polea, Polea con Cuerda, Barra, Máquina de Pull-Over | 0 | 0 | 0 |
  | Curl Martillo | Mancuerna, Polea | 0 | 0 | 0 |
  | Press Francés | Barra, Mancuerna, Polea | 0 | 0 | 0 |
  | Remo Gironda | Barra, Mancuerna, Polea, Máquina de Remo Sentado | 0 | 0 | 0 |
  | Zancadas (Lunges) | Peso Corporal, Mancuerna, Barra, Máquina Smith | 0 | 0 | 0 |
  | Press Militar | Barra, Mancuerna, Máquina de Press de Hombro, Máquina Smith | 0 | 0 | 0 |
  | Dominadas | Barra Fija, Máquina de Dominadas Asistidas, Peso Añadido | **1** | 0 | 0 |
  | Remo Gironda Unilateral | Polea | 0 | 0 | 0 |
  | Remo Unilateral Polea Alta | Polea | 0 | 0 | 0 |
  | Trapecios con Apoyo en Banco Inclinado | Mancuerna, Barra, Máquina Smith | 0 | 0 | 0 |
  | Sentadilla Squat | Máquina V-Squat | 0 | 0 | 0 |
  | Bicicleta Estática | Bicicleta Estática | 0 | 0 | 0 |

  *Notas de identidad:* `Jalón al Pecho` es el mismo ejercicio antes llamado "Tirón de Dorsales" — renombrado en HU-29. **HU-39 renombró ocho** para quitarles el implemento del nombre, que dejó de ser parte de su identidad: *Elevación de Pantorrilla en Máquina de Pie* → **Elevación de Pantorrilla de Pie**, *Extensión de Tríceps en Polea (Pushdown)* → **Extensión de Tríceps (Pushdown)**, *Extensión de Tríceps por encima de la Cabeza* → **Extensión de Tríceps sobre Cabeza**, *Sentadilla de Zumo* → **Sentadilla Sumo**, *Vuelos Posteriores* → **Vuelos Posteriores (Pájaros)**, *Zancadas* → **Zancadas (Lunges)**, *Remo Unilateral en Polea Baja* → **Remo Unilateral Polea Baja** y *Remo Unilateral en Polea Alta* → **Remo Unilateral Polea Alta**. Cada renombrado conserva su identificador, su recurso visual, su clasificación muscular y su historial — el asset **no** se renombra, igual que en HU-29. **HU-50 renombró** *Remo Horizontal* → **Remo Gironda**, el nombre de uso de El Ejecutante para ese movimiento: mismo id (32), mismos implementos y zonas, mismo `media_resource` (`remo_horizontal_polea`) y mismo historial — no hay ejercicio duplicado. **HU-52 renombró** *Remo Unilateral Polea Baja* → **Remo Gironda Unilateral**, con el mismo criterio: mismo id (36), mismo implemento (`Polea`), mismo `media_resource`, mismas zonas, categoría (Jalón) y dificultad, mismo puesto en el plan (Rutina 2, segundo puesto, 3 series) — no hay ejercicio duplicado.

  *HU-41 añadió el ejercicio 38, `Trapecios con Apoyo en Banco Inclinado`* —`Mancuerna`, `Barra` y `Máquina Smith`, dificultad media— para el cuarto puesto del viernes, del que sale *Remo Unilateral Polea Alta*. Es la única alta del catálogo desde HU-29. Su `media_resource` es `trapecios_con_apoyo_banco_inclinado_mancuernas`, **sin el «en»** que el nombre sí lleva: manda el archivo, y el asset no se renombra.

  *HU-50 añadió el ejercicio 39, `Sentadilla Squat`* —la sentadilla en máquina de sentadilla— con `Máquina` como único implemento (desde HU-52, `Máquina V-Squat`), **Cuádriceps** (principal) y **Glúteo Mayor** (secundaria), categoría **Pierna**, dificultad **baja**, sin peso corporal y `media_resource = sentadilla_squat`. Hereda la catalogación muscular y la dificultad de su hermana `Sentadilla Hack`. **No entra al plan por defecto**: queda en el Diccionario, elegible como alternativa de slot o para asignación manual en sesiones de Pierna.

  *HU-55 añadió el ejercicio 40, `Bicicleta Estática`*, el único de categoría **Cardio**: implemento `Bicicleta Estática`, **sin zonas musculares** y con `media_resource = bicicleta_estatica`. Es la única excepción a «todo ejercicio tiene una zona principal»: una zona sumaría su tiempo al volumen de pesas. Su `progression_difficulty` guarda el valor por defecto porque la columna es obligatoria, pero no significa nada y la ficha no la muestra.

  *`Dominadas` es el único ejercicio seed de peso corporal.* De sus tres implementos, solo `Peso Añadido` habilita la captura de carga: `Barra Fija` es la dominada estricta con el propio peso y `Máquina de Dominadas Asistidas` es la asistida, cuyo contrapeso resta esfuerzo (ver `ExternalLoadRule`).

  *Peso corporal movido (HU-49, CA-49.04).* `body_weight_percent` sembrado: **Dominadas 100**, **Sentadilla Búlgara 85**, **Zancadas (Lunges) 85**, **Crunch Abdominal 35**; el resto 0. Declarado en `ExerciseCatalog.kt` y verificado por `ExerciseCatalogTest` contra la tabla de la historia. Implementos que suman peso corporal (`RealLoadRule`): Peso Corporal, Barra Fija, Peso Añadido, Mancuerna, Barra, Barra EZ, Máquina Smith, Pesa Rusa, Balón Medicinal, Paralelas/Dip Station y Rodillo de Abdomen; no suman las 19 máquinas específicas (incluida la Máquina de Dominadas Asistidas), Polea, Banda Elástica, TRX/Suspensión ni los implementos creados por el ejecutante (la lista es de inclusión).

  *Categoría de movimiento (HU-46, CA-46.08).* Cada ejercicio seed lleva **una sola** categoría, declarada en `ExerciseCatalog.kt` y verificada por `ExerciseCatalogTest` contra la tabla de la historia (no contra el código). Todo lo que trabaja el abdomen es Jalón:

  | Categoría | Ejercicios |
  |---|---|
  | **Empuje** (9) | Press de Banca Plano, Press de Banca Inclinado, Press Militar, Aperturas, Cruce de Polea Alta, Elevación Lateral, Extensión de Tríceps (Pushdown), Extensión de Tríceps sobre Cabeza, Press Francés |
  | **Jalón** (18) | Jalón al Pecho, Dominadas, Remo T Inclinado, Remo Gironda, Remo Gironda Unilateral, Remo Unilateral Polea Alta, Pull-Over, Face Pull, Vuelos Posteriores (Pájaros), Trapecios con Apoyo en Banco Inclinado, Remo al Mentón, Curl Martillo, Curl Bayesian en Banco Inclinado, Curl de Predicador, Curl de Concentración, Curl de Martillo Cruzado, Crunch Abdominal, Press Pallof |
  | **Pierna** (12) | Sentadilla Hack, Prensa Inclinada, Sentadilla Búlgara, Sentadilla Sumo, Zancadas (Lunges), Extensión de Cuádriceps, Curl de Isquiotibiales Sentado, Peso Muerto Rumano, Hip Thrust, Aductores, Elevación de Pantorrilla de Pie, Sentadilla Squat |

- **`exercise_equipment` (103 filas):** Los implementos que cada uno de los 40 ejercicios seed admite, según la tabla anterior. Ningún ejercicio queda con la lista vacía. 9 ejercicios admiten un solo implemento, 10 admiten dos, 11 admiten tres, 9 admiten cuatro y el Pull-Over admite cinco (HU-59). De los 35 tipos del catálogo, 30 tienen al menos un ejercicio y 5 nacen sin ninguno. HU-52 reemplazó `Máquina` uno a uno, en la misma posición de la lista, en los 21 ejercicios que la admitían, así que el total y la distribución no cambiaron.
- **`exercise_muscle_zone` (89 filas):** Cada uno de los 39 ejercicios seed de pesas está vinculado a sus zonas musculares por criterio biomecánico —el músculo que ejecuta el movimiento, no la máquina ni la ubicación aparente— y **con jerarquía** desde HU-41: **53 relaciones principales y 36 secundarias** (HU-50 suma las dos de `Sentadilla Squat`). Ningún ejercicio queda sin zona principal y ninguna zona figura a la vez como principal y secundaria del mismo ejercicio. La tabla cerrada la declara CA-41.03 y la verifican `MuscleZoneCatalogTest` y `ExerciseCatalogTest`, que la transcriben desde el texto de la historia y no desde el código. *`Remo al Mentón` fue recatalogado dos veces: HU-29 lo llevó de Hombro + Trapecio a Espalda Alta porque el catálogo de entonces no tenía con qué distinguirlos, y HU-41 lo devuelve a Deltoides Lateral + Trapecio Superior (principales) con Bíceps Braquial (secundaria).*

- **`rotation_state` (1 fila):** Se inicializa con `id=1, microcycle_position=1, microcycle_count=0` junto con el perfil del ejecutante al completar el onboarding.

- **`week_day` (7 filas):** Los siete días precargados en instalación fresca, con su relación permanente a las rutinas del plan predeterminado. Definido en `data/local/seed/DefaultWeekDays.kt` y sembrado por `WeekDaySeeder` **después** de `PlanSeeder` — la clave foránea exige que las rutinas existan. Valores:

  | id | code | routine_id | Rutina |
  |----|------|:---:|--------|
  | 1 | MONDAY | 1 | Push — Foco Deltoides Lateral y Medio |
  | 2 | TUESDAY | 2 | Pull — Foco Dorsal Ancho |
  | 3 | WEDNESDAY | 3 | Lower — Foco Cuádriceps |
  | 4 | THURSDAY | 4 | Push — Foco Tríceps |
  | 5 | FRIDAY | 5 | Pull — Foco Trapecios y Espalda Media |
  | 6 | SATURDAY | 6 | Lower — Foco Isquiotibiales y Glúteo |
  | 7 | SUNDAY | `NULL` | — día sin rutina asignada |

  Es solo el punto de partida: el ejecutante puede reasignar los días desde la gestión del plan (`D6-T2`), dejar días de descanso adicionales o hacer que una misma rutina ocupe varios días.

- **`daily_routine_override` (0 filas):** No se siembra. La tabla nace vacía y solo tiene fila mientras hay una reasignación temporal vigente.

- **`day_skip` (0 filas):** No se siembra. La tabla nace vacía y solo tiene fila el día que el ejecutante declara que no entrena.

- **`tree_state` (0 filas):** No se siembra, a diferencia de `rotation_state`. El árbol es **enteramente derivable** del historial, y sembrarlo exigiría un seeder para un dato que el primer recálculo produce solo. Mientras la fila no existe, la lectura devuelve el estado de partida — `SEED`, salud 100, sin fecha de última sesión —, que es exactamente lo que corresponde a un ejecutante que aún no ha entrenado. La fila nace en el primer recálculo, que ocurre al abrir la app.

- **`session_withdrawal` (0 filas):** No se siembra. Nace vacía y solo crece cuando el ejecutante retira un ejercicio de una sesión en curso, dentro del presupuesto que sus añadidos le dan (CA-43.04). Una base recién instalada no tiene ninguna sesión, así que no hay nada que rellenar ni retro-calcular. El detalle de una sesión sin filas aquí no muestra ningún aviso de retiro, que es exactamente lo correcto: no se retiró nada.

- **`plan_cardio` (6 filas, HU-55 y HU-56):** La bicicleta que cierra cada rutina, declarada en `DefaultPlan.CARDIO`, con su tiempo en adaptación y a ritmo completo: 15/20, —/15, 5/5, 15/20, 15/15 y 5/5 min. La Rutina 2 espera al ritmo completo y solo la Rutina 1 permite intervalos. No altera las asignaciones de pesas.

  | Rutina | Tipo | Tiempo | Opcional |
  |---|---|---|---|
  | 1. Push, Deltoides | Zona 2 | 15 min | No |
  | 3. Lower, Cuádriceps | Muy suave | 5 min | Sí |
  | 4. Push, Tríceps | Zona 2 | 15 min | No |
  | 5. Pull, Trapecios y Espalda Media | Suave | 15 min | No |
  | 6. Lower, Isquiotibiales y Glúteo | Muy suave | 5 min | Sí |

- **`cardio_week` y `cardio_week_routine` (0 filas, HU-58):** No se siembran. La primera apertura fija la semana de instalación.
- **`session_cardio` y `cardio_countdown` (0 filas, HU-55):** No se siembran. La primera recibe una fila al iniciar una sesión cuya rutina tiene bicicleta, o cuando el ejecutante la añade a la sesión (HU-57); la segunda, solo mientras la cuenta regresiva corre.

- **`exercise_one_rm` (0 filas):** No se siembra, por la misma razón que `tree_state` y con una consecuencia distinta. La tabla nace vacía: cada fila aparece la primera vez que una serie del par cumple la condición de referencia, y desde HU-49 se reconstruye entera desde las series de referencia en cada escritura. No hay retro-cálculo — el cambio de esquema se resuelve por instalación fresca (ADR-019), así que al llegar la historia no existe historial previo que rellenar. Mientras no haya ninguna fila, la vista de 1RM presenta su estado vacío explicativo en lugar de una lista en blanco.

- **`routine_current_version` (1 fila por rutina del plan):** Se inicializa con `current_version_number=1` para cada rutina que el ejecutante crea al configurar su plan.

- **Plan de entrenamiento predeterminado (seed, 37 asignaciones):** Plan de 6 rutinas precargado en instalación fresca. Cada rutina tiene exactamente 1 versión. Todas las asignaciones usan el rango de repeticiones 8-12. Definido en `data/local/seed/DefaultPlan.kt`. **Los nombres no nombran el día**: desde HU-36 el día es una relación (`week_day`), no un dato de texto dentro del nombre. Desde HU-41 **cada asignación lleva su equipamiento sugerido**, que preselecciona el selector al registrar la serie sin imponerlo; entre paréntesis junto a cada ejercicio.
  - **Categoría de cada rutina (HU-46, CA-46.09):** Rutinas 1 y 4 (*Push*) → **Empuje**, Rutinas 2 y 5 (*Pull*) → **Jalón**, Rutinas 3 y 6 (*Lower*) → **Pierna**. Ninguna asignación del plan por defecto mezcla categorías (`DefaultPlanTest`).
  - **Rutina 1 — Push — Foco Deltoides Lateral y Medio (lunes):** Press de Banca Inclinado (*Mancuerna*) **o** Press Militar (*Mancuerna*) (slot dual, 3s), Press de Banca Plano (2s, *Mancuerna*), Elevación Lateral (3s, *Mancuerna*), Aperturas (3s, *Máquina Contractor*).
  - **Rutina 2 — Pull — Foco Dorsal Ancho (martes):** Jalón al Pecho (*Polea*) **o** Dominadas (*Barra Fija*) (slot dual, 3s — **no comparten sugerencia**: la dominada no se hace en polea), Remo Gironda Unilateral (3s, *Polea*), Pull-Over (3s, *Polea con Cuerda*), Curl Bayesian en Banco Inclinado (3s, *Mancuerna*), Curl Martillo (3s, *Mancuerna*), Crunch Abdominal (3s, *Polea*).
  - **Rutina 3 — Lower — Foco Cuádriceps (miércoles):** Aductores (3s, *Máquina Dual de Abducción y Aducción*), Sentadilla Hack (*Máquina Hack Squat*) **o** Prensa Inclinada (*Máquina Prensa de 45°*) (slot dual, 2s), Sentadilla Búlgara (3s, *Mancuerna*), Extensión de Cuádriceps (3s, *Máquina Flexo-Extensión de Pierna Dual*), Curl de Isquiotibiales Sentado (2s, *Máquina Flexo-Extensión de Pierna Dual*), Elevación de Pantorrilla de Pie (3s, *Máquina V-Squat*).
  - **Rutina 4 — Push — Foco Tríceps (jueves):** Press de Banca Plano (3s, *Mancuerna*), Extensión de Tríceps sobre Cabeza (3s, *Mancuerna*), Press Francés (3s, *Mancuerna*), Aperturas (3s, *Máquina Contractor*), Extensión de Tríceps (Pushdown) (3s, *Polea*).
  - **Rutina 5 — Pull — Foco Trapecios y Espalda Media (viernes):** Remo T Inclinado (2s, *Máquina Remo T*), Remo Gironda (3s, *Polea*), Face Pull (*Polea*) **o** Vuelos Posteriores (*Mancuerna*) (slot dual, 3s), Trapecios con Apoyo en Banco Inclinado (3s, *Mancuerna*), Curl de Predicador (3s, *Mancuerna*), Crunch Abdominal (3s, *Polea*).
  - **Rutina 6 — Lower — Foco Isquiotibiales y Glúteo (sábado):** Aductores (3s, *Máquina Dual de Abducción y Aducción*), Peso Muerto Rumano (2s, *Barra*), Hip Thrust (3s, *Barra*), Curl de Isquiotibiales Sentado (3s, *Máquina Flexo-Extensión de Pierna Dual*), Extensión de Cuádriceps (2s, *Máquina Flexo-Extensión de Pierna Dual*), Elevación de Pantorrilla de Pie (3s, *Máquina V-Squat*).
  - **Delta de HU-50 sobre el plan de HU-41:** cambia el orden en las seis rutinas y las series de nueve puestos (Press de Banca Plano y Elevación Lateral del lunes; el slot Jalón/Dominadas; el slot Hack/Prensa y la Extensión de Cuádriceps; la Extensión de Tríceps sobre Cabeza; el Remo T Inclinado; el Peso Muerto Rumano y el Curl de Isquiotibiales Sentado), y *Remo Horizontal* pasa a llamarse *Remo Gironda*. No cambian el número de rutinas, sus nombres, sus categorías, el rango 8-12, la composición de los slots duales ni el equipamiento sugerido de ninguna asignación. Aplica solo a instalaciones frescas (beta sin migración).
  - **Delta de HU-52 sobre el plan de HU-50 (CA-52.04):** cambia solo el equipamiento sugerido de estos puestos — Aperturas (Rutinas 1 y 4) pasa de *Máquina* a *Máquina Contractor*; Elevación de Pantorrilla de Pie (Rutinas 3 y 6), de *Máquina* a *Máquina V-Squat*; Hip Thrust (Rutina 6), de *Mancuerna* a *Barra*; y cada puesto que sugería la *Máquina* genérica sugiere su máquina específica: Aductores (Rutinas 3 y 6) → *Máquina Dual de Abducción y Aducción*, Sentadilla Hack (Rutina 3) → *Máquina Hack Squat*, Prensa Inclinada (Rutina 3) → *Máquina Prensa de 45°*, Extensión de Cuádriceps (Rutina 3) y Curl de Isquiotibiales Sentado (Rutina 6) → *Máquina Flexo-Extensión de Pierna Dual*, Remo T Inclinado (Rutina 5) → *Máquina Remo T*. *Remo Unilateral Polea Baja* pasa a llamarse *Remo Gironda Unilateral* (mismo ejercicio y puesto). El resto queda como lo dejó HU-50: 6 rutinas, 35 asignaciones, orden, series, rango 8-12, 4 slots duales y los demás sugeridos. Aplica solo a instalaciones frescas.
  - **Delta de HU-59 sobre el plan de HU-52:** cada día de pierna gana dos series del otro músculo en el puesto 5, antes de la pantorrilla, que pasa al 6: *Curl de Isquiotibiales Sentado* en la Rutina 3 y *Extensión de Cuádriceps* en la Rutina 6. El Pull-Over (Rutina 2) pasa a sugerir *Polea con Cuerda*. El plan pasa de 35 a 37 asignaciones; lo demás no cambia. Los dos ejercicios aparecen dos veces por semana con un solo historial, porque el par ejercicio–implemento no depende de la rutina. Aplica solo a instalaciones frescas.
  - **Slots duales (4):** Rutina 1 **slot 1**, Rutina 2 slot 1, Rutina 3 **slot 2**, Rutina 5 **slot 3** (posiciones de HU-50). El primer ejercicio del par es el primario y el segundo la alternativa; ambos comparten series y repeticiones, **pero no el equipamiento sugerido** — son ejercicios distintos con opciones distintas.

  - **Corrección de dos sugerencias respecto de lo que El Ejecutante hace de verdad:** el Press Militar (Rutina 1) pasa de *Barra* a *Mancuerna* y el Peso Muerto Rumano (Rutina 6) de *Mancuerna* a *Barra*. Ninguno de los dos ejercicios pierde la opción con la que se sugería antes, así que no cambia el catálogo de implementos ni ninguna regla de progresión; solo lo que el selector preselecciona al registrar la serie. El cambio quedó en la misma dirección que el recurso multimedia de cada ejercicio (`press_militar_mancuernas` y `peso_muerto_rumano_barra`), que ya lo mostraban. Aplica solo a instalaciones frescas (beta sin migración).
  - **Fuera del plan por defecto pero presentes en el Diccionario (9 de pesas):** Cruce de Polea Alta, Curl de Concentración, Curl de Martillo Cruzado, Press Pallof, Sentadilla Sumo, Remo al Mentón, Zancadas (Lunges), Remo Unilateral Polea Alta y Sentadilla Squat. Siguen disponibles como alternativa de slot o para asignación manual: salir del plan no es salir del catálogo.
  - **Determinación del día:** la rutina propuesta es la que `week_day` asigna al día de hoy — lunes a sábado entrenan, el domingo descansa. La secuencia Push → Pull → Lower → Push → Pull → Lower deja de ser una rotación por posición y pasa a ser la lectura del calendario.
  - **Microciclo:** `rotation_state` sigue avanzando una posición por sesión cerrada y contando un microciclo cada 6 cierres, exactamente como antes. Con 6 rutinas y 6 días de entrenamiento, un microciclo equivale a una semana completa.

### 6.2. Volumen y Depuración (Purge / Archiving)

- **Tasa de Crecimiento Esperada:** `El dato de mayor crecimiento es exercise_set. Con 4 sesiones semanales × 3 rutinas × 7 ejercicios × 4 series = aprox. 336 registros por semana. En 2 años: ~35,000 registros en exercise_set. El volumen total estimado de la base de datos para 2 años de uso intensivo es inferior a 5 MB — dentro de los límites de SQLite local sin necesidad de particionamiento.`
- **Políticas de Depuración:** `El sistema no implementa ninguna política de depuración automática. Los datos de sesiones, series y progresión son inmutables y se conservan indefinidamente — son la fuente de verdad histórica del ejecutante. La gestión del almacenamiento se realiza mediante el mecanismo de backup/restore: el ejecutante puede exportar el historial completo y restaurarlo en cualquier momento. No existe un mecanismo de archiving ni de borrado por antigüedad.`
- **Alertas resueltas:** `Las alertas con is_active = 0 se conservan como histórico indefinidamente. No se purgan. Representan el registro de condiciones que el sistema detectó y resolvió a lo largo del tiempo.`
