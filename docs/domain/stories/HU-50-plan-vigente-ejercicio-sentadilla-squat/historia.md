# Historia de Usuario

**Como** El Sistema en el momento de inicialización (instalación fresca),
**Quiero** prepoblar la base de datos con el plan de entrenamiento por defecto vigente de El Ejecutante —nuevo orden de ejercicios, nueva distribución de series y el nombre *Remo Gironda*— y registrar en el Diccionario un ejercicio nuevo, *Sentadilla Squat*, fuera de todo plan,
**Para** que El Ejecutante inicie su primera sesión con el programa que realmente entrena hoy y tenga disponible en el Diccionario la sentadilla en máquina que ejecuta, sin configurar nada manualmente.

## Descripción

Esta historia aplica un **delta** sobre el plan por defecto vigente (HU-27 lo estableció en 6 rutinas, HU-29 y HU-41 lo han refinado desde entonces) y añade **una alta** al catálogo de ejercicios.

**1. Plan por defecto vigente.** El programa que El Ejecutante entrena cambió: el orden de los ejercicios dentro de las rutinas, la cantidad de series en varios puestos y el nombre de uso del remo horizontal. Seis cosas concretas:

- **Cambia el orden** en las seis rutinas: el lunes el slot dual de press inclinado pasa al primer puesto y la Elevación Lateral baja a tercero; el martes se reordenan los seis puestos; el miércoles el slot dual Hack/Prensa sube al segundo; el jueves el Press de Banca Plano abre y el Press Francés pasa a tercero; el viernes el Remo T Inclinado abre; el sábado el Peso Muerto Rumano sube al segundo.
- **Cambia la cantidad de series** en ocho asignaciones: el lunes el Press de Banca Plano pasa de 3 a 2; el martes el Jalón al Pecho o Dominadas pasa de 4 a 3; el miércoles el slot dual Hack/Prensa pasa de 3 a 2 y la Extensión de Cuádriceps de 4 a 3; el jueves la Extensión de Tríceps sobre Cabeza pasa de 4 a 3; el viernes el Remo T Inclinado pasa de 4 a 2; el sábado el Peso Muerto Rumano pasa de 3 a 2 y el Curl de Isquiotibiales Sentado de 4 a 3.
- **Un renombrado:** *Remo Horizontal* pasa a llamarse **Remo Gironda**, el nombre de uso de El Ejecutante para ese movimiento. Conserva su identidad, su imagen, sus zonas musculares y su historial — no se crea un ejercicio duplicado.
- **No cambia** el número de rutinas (6, una versión cada una), sus nombres, sus categorías, el rango de repeticiones (8-12 en todo el plan) ni los cuatro slots duales (misma composición, mismo primario y misma alternativa en cada uno).

**2. Sentadilla Squat en el Diccionario.** El Ejecutante entrena la sentadilla en máquina de sentadilla (el rack que aparece en la imagen del ejercicio). El movimiento no existe en el Diccionario y debe registrarse para que quede disponible al elegirlo —por ejemplo como alternativa de un slot o para asignarlo manualmente al plan—. **No forma parte del plan por defecto**: la inclusión o no en el plan la decide El Ejecutante. Su imagen ya existe en `app/src/main/assets/exercises/sentadilla_squat.png` (verificada: sentadilla tras con barra en rack, zonas activas marcadas en cuádriceps y glúteo).

**Ningún ejercicio se elimina.** Los que no cambian conservan su posición exacta, y los que salen de un puesto siguen estando donde estaban antes.

---

## Criterios de Aceptación

### Escenario 1: Flujo Principal

#### CA-50.01 — Composición exacta del plan por defecto

- **Dado** que la aplicación se instala por primera vez
- **Cuando** se ejecuta el seeder del plan
- **Entonces** el plan por defecto refleja exactamente esta composición (orden · series · implemento sugerido):

| Rutina | Ejercicios (orden · series · implemento sugerido) |
|---|---|
| **Rutina 1** — Push, Foco Deltoides Lateral y Medio (lunes) | Press de Banca Inclinado **o** Press Militar (3) · Press de Banca Plano (2) · Elevación Lateral (3) · Aperturas (3) |
| **Rutina 2** — Pull, Foco Dorsal Ancho (martes) | Jalón al Pecho **o** Dominadas (3) · Remo Unilateral Polea Baja (3) · Pull-Over (3) · Curl Bayesian en Banco Inclinado (3) · Curl Martillo (3) · Crunch Abdominal (3) |
| **Rutina 3** — Lower, Foco Cuádriceps (miércoles) | Aductores (3) · Sentadilla Hack **o** Prensa Inclinada (2) · Sentadilla Búlgara (3) · Extensión de Cuádriceps (3) · Elevación de Pantorrilla de Pie (3) |
| **Rutina 4** — Push, Foco Tríceps (jueves) | Press de Banca Plano (3) · Extensión de Tríceps sobre Cabeza (3) · Press Francés (3) · Aperturas (3) · Extensión de Tríceps (Pushdown) (3) |
| **Rutina 5** — Pull, Foco Trapecios y Espalda Media (viernes) | Remo T Inclinado (2) · Remo Gironda (3) · Face Pull **o** Vuelos Posteriores (3) · Trapecios con Apoyo en Banco Inclinado (3) · Curl de Predicador (3) · Crunch Abdominal (3) |
| **Rutina 6** — Lower, Foco Isquiotibiales y Glúteo (sábado) | Aductores (3) · Peso Muerto Rumano (2) · Hip Thrust (3) · Curl de Isquiotibiales Sentado (3) · Elevación de Pantorrilla de Pie (3) |

- **Y** todos los ejercicios usan el rango de repeticiones 8-12
- **Y** siguen existiendo exactamente 6 rutinas con una versión cada una y 35 asignaciones en total
- **Y** el nombre de cada rutina refleja el enfoque indicado en la tabla
- **Y** cada asignación conserva el implemento sugerido vigente (no se introduce sugerencia nueva; se documenta en el refinamiento)

#### CA-50.02 — Renombrado de Remo Horizontal

- **Dado** que *Remo Horizontal* designa el mismo movimiento que El Ejecutante llama *Remo Gironda*
- **Cuando** se ejecuta el seeder
- **Entonces** ese ejercicio queda registrado con el nombre **Remo Gironda**
- **Y** conserva su identificador, su imagen (`remo_horizontal_polea`), su equipamiento, sus zonas musculares y su historial
- **Y** no se crea un ejercicio duplicado

### Escenario 2: Validaciones

#### CA-50.03 — Sentadilla Squat registrado en el Diccionario

- **Dado** que El Ejecutante entrena la sentadilla en máquina de sentadilla y el movimiento no existe en el Diccionario
- **Cuando** se ejecuta el seeder del catálogo
- **Entonces** queda registrado con:

| Atributo | Valor |
|---|---|
| Nombre | Sentadilla Squat |
| Equipamiento admitido | Máquina |
| Zonas musculares | Cuádriceps (principal) · Glúteo Mayor (secundaria) — idénticas a *Sentadilla Hack* |
| Categoría de movimiento | Pierna |
| Peso corporal | No (`is_bodyweight = false`, sin porcentaje de peso corporal) |
| Dificultad de progresión | LOW (misma que *Sentadilla Hack*) |
| `media_resource` | `sentadilla_squat` |

- **Y** el conteo total de ejercicios seed pasa de 38 a **39**
- **Y** la carpeta de assets contiene 39 archivos PNG, uno por ejercicio del catálogo

#### CA-50.04 — Sentadilla Squat fuera del plan por defecto

- **Dado** que el plan por defecto define las seis rutinas de CA-50.01
- **Cuando** se ejecuta el seeder
- **Entonces** *Sentadilla Squat* no tiene ninguna asignación en ninguna rutina
- **Y** aparece en el Diccionario y es elegible como alternativa de slot o para asignación manual al plan (HU-03, HU-43)
- **Y** su categoría Pierna lo acota a sesiones de Pierna, como a las demás sentadillas (HU-46)

#### CA-50.05 — Slots duales del plan vigente

- **Dado** que el plan define slots con dos ejercicios intercambiables
- **Cuando** se ejecuta el seeder
- **Entonces** existen exactamente **4 slots duales**, con la misma composición vigente —cada par comparte slot dentro de su versión de rutina con idénticas series y repeticiones, el primer ejercicio es el primario y el segundo la alternativa—:
  - Rutina 1 — Press de Banca Inclinado / Press Militar (3s)
  - Rutina 2 — Jalón al Pecho / Dominadas (3s)
  - Rutina 3 — Sentadilla Hack / Prensa Inclinada (2s)
  - Rutina 5 — Face Pull / Vuelos Posteriores (3s)
- **Y** el slot dual de la Rutina 2 no comparte implemento sugerido: la dominada no se hace en polea

#### CA-50.06 — Recursos visuales

- **Dado** que cada ejercicio del catálogo debe tener una imagen asociada
- **Cuando** se registra *Sentadilla Squat*
- **Entonces** su `media_resource` referencia por nombre, sin ruta ni extensión, el archivo `sentadilla_squat` en `app/src/main/assets/exercises/`
- **Y** el archivo es un PNG real conforme a la resolución de assets vigente
- **Y** El Ejecutante visualiza la imagen correcta en el detalle del ejercicio y en la sesión activa
- **Y** *Remo Gironda* continúa mostrando su imagen vigente, sin cambio

### Escenario 3: Casos Extremos

#### CA-50.07 — Preservación del Diccionario

- **Dado** que la historia reordena el plan, cambia series y renombra un ejercicio
- **Cuando** se ejecuta el seeder
- **Entonces** ningún ejercicio del catálogo vigente se elimina ni se duplica
- **Y** los ejercicios que no participan en ningún cambio conservan su posición exacta en el plan
- **Y** *Sentadilla Sumo*, *Zancadas (Lunges)* y el resto de ejercicios fuera del plan siguen presentes y elegibles
- **Y** no se ejecuta ningún borrado sobre el catálogo de ejercicios

#### CA-50.08 — Historial de El Ejecutante intacto

- **Dado** que El Ejecutante tiene sesiones registradas bajo el plan anterior
- **Cuando** se instala la versión con este plan por defecto
- **Entonces** su historial de series se conserva sin cambios
- **Y** las series registradas con *Remo Horizontal* siguen atribuyéndose al ejercicio renombrado y siguen comparándose en la progresión como el mismo par (ejercicio, equipamiento)
- **Y** el plan vigente afecta únicamente a las nuevas instalaciones

#### CA-50.09 — Funcionalidad de gestión del plan no regresionada

- **Dado** que El Ejecutante tiene la aplicación con el plan por defecto vigente
- **Cuando** crea una versión de rutina, asigna o remueve ejercicios, o agrega alternativas a un slot —incluyendo a *Sentadilla Squat* como alternativa o asignación manual en una sesión de Pierna
- **Entonces** todas esas operaciones siguen funcionando sin cambios
- **Y** el plan por defecto es únicamente el punto de partida, no una restricción de ejecución

#### CA-50.10 — Documentación actualizada

- **Dado** que cambian el catálogo seed y el plan por defecto
- **Cuando** se actualiza la documentación
- **Entonces** `docs/architecture/domain_and_state_model.md` refleja: el plan por defecto vigente (composición de CA-50.01, 35 asignaciones), el conteo de ejercicios (39) con *Sentadilla Squat* en la tabla del catálogo, el nombre *Remo Gironda* en las tablas de identidad y de categorías (Jalón, 18), la categoría Pierna en 12, los conteos de relaciones ejercicio-equipamiento (101) y ejercicio-zona (89), y *Sentadilla Squat* en la lista de ejercicios fuera del plan (9)
- **Y** `docs/architecture/architecture_blueprint.md` refleja el conteo actualizado del catálogo (39) y de sus relaciones
- **Y** los testes de catálogo existentes que transcriben tablas desde el texto de las historias se actualizan con los nuevos valores declarados en esta historia

---

## Información Recopilada

### Usuario y Contexto

- **Tipo de usuario:** El Sistema, como agente de inicialización. El Ejecutante es el beneficiario.
- **Permisos requeridos:** Ninguno — operación interna de la inicialización de la base de datos.
- **Valor de negocio:** El plan por defecto deja de ser una foto del programa de hace dos meses: El Ejecutante arranca con el programa que realmente entrena hoy, sin reconstruirlo a mano, y la sentadilla que ejecuta en máquina existe en el Diccionario para cuando quiera elegirla. Un plan desactualizado contamina la progresión y las alertas desde la primera sesión, y un Diccionario que no conoce un ejercicio real del gimnasio obliga a inventarlo a mano o a dejar de registrarlo.

### Reglas de Negocio

1. **El diccionario no se depura.** Ningún ejercicio se elimina jamás del catálogo. Los que no figuran en el plan quedan disponibles como alternativa (RF-61, RF-62).
2. **Renombrar no es duplicar.** *Remo Gironda* es el mismo ejercicio que *Remo Horizontal*: se cambia el nombre conservando identidad, imagen, equipamiento, zonas musculares e historial. Igual criterio que *Jalón al Pecho* (HU-29) y los ocho renombrados de HU-39.
3. **Variante de equipamiento ≠ ejercicio distinto.** "Barra o Mancuernas" describe el implemento de un mismo ejercicio y se modela como un único registro. Los slots duales son los cuatro vigentes, sin cambio de composición.
4. **El nuevo ejercicio no entra al plan.** *Sentadilla Squat* se registra en el Diccionario y se deja fuera de todo plan: la decisión de incluirlo es de El Ejecutante.
5. **Zonas idénticas a su hermana.** *Sentadilla Squat* hereda la catalogación muscular de *Sentadilla Hack* (Cuádriceps principal, Glúteo Mayor secundaria) y su dificultad de progresión (LOW): mismo patrón de movimiento en máquina, criterio biomecánico del catálogo.
6. **Alcance exclusivo a instalación fresca.** Los cambios aplican al seed. La base de datos se reinicia (fase beta); no se requiere migración.

### Interfaz

No hay cambios en la interfaz de usuario. Las pantallas de Plan de Entrenamiento, Detalle de Versión de Rutina, Diccionario de Ejercicios y Sesión Activa ya soportan todo lo que esta historia produce: rutinas, versiones, slots simples y duales, y el nombre de un ejercicio de hasta 14 caracteres (*Remo Gironda* y *Sentadilla Squat*, dentro del límite de legibilidad de HU-28).

Los cambios son exclusivamente de datos semilla y documentación.

### Sistemas Externos

Ninguno. La operación es 100% local, ejecutada durante la inicialización de la base de datos en instalación fresca.

### Disparadores

- El sistema ejecuta la inicialización de la base de datos en una instalación fresca
- El Ejecutante consulta el Diccionario de Ejercicios (muestra el ejercicio nuevo)
- El Ejecutante inicia una sesión con una rutina del plan por defecto

### Entidades del Dominio

- Ejercicio
- Zona Muscular
- Tipo de Equipamiento
- Rutina
- Versión de Rutina
- Asignación del Plan
- Día de la Semana

### Alcance y Continuidad

Esta funcionalidad **extiende el proceso de inicialización vigente**: el mismo mecanismo de seed que HU-27, HU-29 y HU-41 aplicaron como delta sobre el plan por defecto y el catálogo. No se construye ningún mecanismo nuevo — se cambian los datos que el seeder ya siembra.

Toda la operación es **interna al sistema**: no se integra con ningún sistema externo.

*Sentadilla Squat* es **un nuevo registro de la entidad Ejercicio existente**, no una entidad nueva: entra en el mismo Diccionario, con las mismas zonas, categorías y reglas que sus hermanas. *Remo Gironda* no es un ejercicio nuevo: es el mismo registro que *Remo Horizontal*, con su nombre de uso vigente.

### Preview de Interfaz

**Preview:** [`50.preview.txt`](./50.preview.txt) | **Formato:** ASCII (wireframe de texto)

Sin cambios de interfaz. Aplican los mockups existentes de Plan de Entrenamiento, Detalle de Versión de Rutina, Diccionario de Ejercicios y Sesión Activa.

---

## Contexto y Referencias

**Precondición: ✅ cumplida (2026-11-03).** El recurso visual `sentadilla_squat.png` ya existe en `app/src/main/assets/exercises/` y es un PNG válido (verificado visualmente: sentadilla tras en rack, zonas activas en cuádriceps y glúteo). No queda ninguna dependencia externa para iniciar el desarrollo.

**Arquitectura:** `docs/architecture/domain_and_state_model.md` (entidades `exercise`, `exercise_muscle_zone`, `exercise_equipment`, `routine`, `routine_version`, `plan_assignment`; sección 6.1 Datos Semilla), `docs/architecture/architecture_blueprint.md`

**Historias relacionadas:**

- **HU-41** — Plan por defecto vigente que esta historia modifica: orden, series y equipamiento sugerido de partida.
- **HU-29** — Delta previo sobre el plan y el catálogo; estableció el criterio de renombrado que se reutiliza para *Remo Gironda*.
- **HU-27** — Origen del plan por defecto de 6 rutinas.
- **HU-26** — Sistema de slots duales que el plan vigente instancia (4 slots).
- **HU-39** — Catálogo de implementos por ejercicio y reglas de nomenclatura del `media_resource`.
- **HU-46** — Categorías de movimiento que acotan en qué sesiones puede aparecer cada ejercicio (la nueva queda en Pierna).
- **HU-03** — Diccionario de Ejercicios: donde *Sentadilla Squat* debe aparecer y ser elegible.
- **HU-43** — Sesión editable: la vía por la que *Sentadilla Squat* puede llegar a una sesión.

**Restricciones transversales aplicables:**

- RNF31 — Seed data en recursos versionados, no hardcodeado
- RNF14 — Base de datos local SQLite
- **Beta sin migración:** la base de datos se reinicia; los cambios se validan sobre instalación fresca. Excepción documentada a RNF19, limitada a esta historia.

**Lecciones aprendidas:**

- HU-29 y HU-41 demostraron que un delta de plan/crédito se entrega como una historia de datos: los AC transcriben el estado final exacto y la implementación es mecánica. Esta historia repite el patrón.
- Un renombrado mal hecho (crear un duplicado en lugar de renombrar) rompería la progresión y el historial del ejercicio: la identidad se conserva, el nombre cambia.
- La catalogación muscular de un ejercicio no es cosmética: contamina las métricas por grupo muscular y las alertas de tonelaje. *Sentadilla Squat* hereda la catalogación de su hermana *Sentadilla Hack* para evitar una segunda opinión no solicitada.

---

## Definición de Terminado (Inicial)

- [ ] Plan por defecto seed con la composición exacta de CA-50.01 (orden, series, 35 asignaciones, 4 slots duales)
- [ ] *Remo Horizontal* renombrado a *Remo Gironda* conservando identidad, imagen y historial
- [ ] *Sentadilla Squat* registrado: Máquina, Cuádriceps + Glúteo Mayor, Pierna, no peso corporal, dificultad LOW, `media_resource = sentadilla_squat` — 39 ejercicios en total
- [ ] *Sentadilla Squat* sin asignación en el plan y elegible en el Diccionario
- [ ] Ningún ejercicio eliminado ni duplicado del Diccionario
- [ ] `domain_and_state_model.md` y `architecture_blueprint.md` actualizados con los valores de CA-50.10
- [ ] Testes de catálogo actualizados con los nuevos valores declarados
- [ ] Gestión del plan (crear versión, asignar, remover, alternativas) sin regresión
- [ ] Instalación fresca validada: el plan por defecto inicia con la composición de CA-50.01
