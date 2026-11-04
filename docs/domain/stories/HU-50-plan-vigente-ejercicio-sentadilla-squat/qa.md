# Casos de Prueba — Historia #50: Plan de entrenamiento por defecto vigente y Sentadilla Squat en el Diccionario

**Historia:** [historia.md](./historia.md) | **Autor:** Esteban Colorado González | **Fecha:** 2026-11-03

## Alcance de las Pruebas

Se prueba el resultado del seed sobre instalación fresca (composición exacta del plan, renombrado, alta de *Sentadilla Squat*, slots duales, recursos visuales, preservación del Diccionario), el comportamiento de un Ejecutante con historial previo al instalar la nueva versión, la elegibilidad del ejercicio nuevo en el Diccionario y la sesión, y la actualización de la documentación. Fuera de alcance: el comportamiento interno del seeder, la gestión del plan en general (cubierta por HU-04/HU-23), y el motor de decisión (solo se verifica que recibe sus datos intactos, vía QA-09).

## Precondiciones y Datos Base

- **D1 — Instalación fresca:** aplicación recién instalada, sin base de datos previa. El seeder se ejecuta en la inicialización.
- **D2 — Instalación con historial:** aplicación con base de datos previa, donde El Ejecutante tiene:
  - 2 microciclos de sesiones cerradas con el plan anterior (35 asignaciones previas),
  - series registradas con *Remo Horizontal* (ej. 3 series de 8-12 con 12 kg en polea en la sesión del viernes del microciclo 2),
  - *Sentadilla Hack* con historial de progresión (última carga 70 kg).
- **D3 — Catálogo vigente de referencia:** 38 ejercicios seed, 87 relaciones ejercicio-zona, 100 relaciones ejercicio-equipamiento, 8 ejercicios fuera del plan.
- **D4 — Plan vigente de referencia (antes del cambio):** composición declarada en `domain_and_state_model.md` §6.1 (HU-41): lunes con Elevación Lateral en el puesto 1 y Press de Banca Plano 3s; martes con Jalón 4s y Curl Martillo en el puesto 2; miércoles con Extensión 4s en el puesto 2; jueves con Extensión sobre Cabeza 4s en el puesto 1; viernes con Remo T Inclinado 4s y Remo Horizontal en el puesto 3; sábado con Peso Muerto Rumano 3s en el puesto 3.

## Matriz de Cobertura

| Criterio / Regla | Casos |
|---|---|
| CA-50.01 — Composición exacta del plan | QA-01, QA-02 |
| CA-50.02 — Renombrado Remo Horizontal → Remo Gironda | QA-03 |
| CA-50.03 — Sentadilla Squat registrado (39) | QA-04 |
| CA-50.04 — Fuera del plan, elegible en Diccionario | QA-05, QA-11 |
| CA-50.05 — 4 slots duales sin cambio de composición | QA-06 |
| CA-50.06 — Recursos visuales | QA-07 |
| CA-50.07 — Preservación del Diccionario | QA-08 |
| CA-50.08 — Historial intacto | QA-09 |
| CA-50.09 — Gestión del plan sin regresión | QA-10 |
| CA-50.10 — Documentación actualizada | QA-12 |
| RN-1 — El diccionario no se depura | QA-08 |
| RN-2 — Renombrar no es duplicar | QA-03 |
| RN-3 — 4 slots duales vigentes | QA-06 |
| RN-4 — El nuevo ejercicio no entra al plan | QA-05 |
| RN-5 — Zonas idénticas a Sentadilla Hack | QA-04 |
| RN-6 — Alcance a instalación fresca / beta | QA-01, QA-09 |

---

## Casos de Prueba

### QA-01: El plan por defecto de una instalación fresca tiene la estructura vigente

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-50.01, RN-6
- **Precondiciones:** D1
- **Pasos:**
  1. Instalar la aplicación por primera vez.
  2. Consultar el Plan de Entrenamiento.
- **Resultado esperado:**
  - Existen exactamente 6 rutinas, cada una con 1 versión (v1).
  - Hay 35 asignaciones en total: lunes 4, martes 6, miércoles 5, jueves 5, viernes 6, sábado 5.
  - Todas las asignaciones muestran el rango de repeticiones 8-12.
  - Los nombres de las rutinas son: Push — Foco Deltoides Lateral y Medio, Pull — Foco Dorsal Ancho, Lower — Foco Cuádriceps, Push — Foco Tríceps, Pull — Foco Trapecios y Espalda Media, Lower — Foco Isquiotibiales y Glúteo.

### QA-02: La composición de cada rutina coincide con el plan vigente

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-50.01
- **Precondiciones:** D1
- **Datos de prueba:**

  | Rutina | Orden esperado (ejercicio · series) |
  |---|---|
  | Lunes | Press de Banca Inclinado o Press Militar (3) · Press de Banca Plano (2) · Elevación Lateral (3) · Aperturas (3) |
  | Martes | Jalón al Pecho o Dominadas (3) · Remo Unilateral Polea Baja (3) · Pull-Over (3) · Curl Bayesian en Banco Inclinado (3) · Curl Martillo (3) · Crunch Abdominal (3) |
  | Miércoles | Aductores (3) · Sentadilla Hack o Prensa Inclinada (2) · Sentadilla Búlgara (3) · Extensión de Cuádriceps (3) · Elevación de Pantorrilla de Pie (3) |
  | Jueves | Press de Banca Plano (3) · Extensión de Tríceps sobre Cabeza (3) · Press Francés (3) · Aperturas (3) · Extensión de Tríceps (Pushdown) (3) |
  | Viernes | Remo T Inclinado (2) · Remo Gironda (3) · Face Pull o Vuelos Posteriores (3) · Trapecios con Apoyo en Banco Inclinado (3) · Curl de Predicador (3) · Crunch Abdominal (3) |
  | Sábado | Aductores (3) · Peso Muerto Rumano (2) · Hip Thrust (3) · Curl de Isquiotibiales Sentado (3) · Elevación de Pantorrilla de Pie (3) |

- **Pasos:**
  1. Instalar la aplicación por primera vez.
  2. Abrir el detalle de cada una de las 6 rutinas.
  3. Comparar el orden de los ejercicios y la cantidad de series contra la tabla.
- **Resultado esperado:**
  - Cada rutina muestra exactamente el orden y las series de la tabla, sin puestos añadidos ni faltantes.
  - El implemento sugerido de cada asignación es el vigente para ese ejercicio (sin cambios respecto al plan previo, D4).
  - Los 8 puestos con cambio de series respecto a D4 (lunes Press Plano, martes Jalón, miércoles Hack/Prensa y Extensión, jueves Extensión sobre Cabeza, viernes Remo T, sábado Muerto Rumano e Isquiotibiales) muestran el nuevo valor.

### QA-03: Remo Gironda es el mismo ejercicio que Remo Horizontal, con nombre nuevo

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-50.02, RN-2
- **Precondiciones:** D1
- **Pasos:**
  1. Instalar la aplicación por primera vez.
  2. Buscar "Remo" en el Diccionario.
  3. Abrir el detalle del ejercicio de remo horizontal (puesto 2 del viernes).
- **Resultado esperado:**
  - Existe **un solo** ejercicio de remo horizontal, llamado **Remo Gironda**.
  - No existe ningún ejercicio llamado "Remo Horizontal" ni un segundo remo duplicado: el conteo de remos del Diccionario es el del catálogo vigente (Remo T Inclinado, Remo Gironda, Remo Unilateral Polea Baja, Remo Unilateral Polea Alta, Remo al Mentón — 5).
  - El detalle muestra su imagen vigente, sus implementos (Barra, Mancuerna, Polea, Máquina) y sus zonas musculares sin cambios.

### QA-04: Sentadilla Squat está registrado en el Diccionario con sus atributos declarados

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-50.03, RN-5
- **Precondiciones:** D1
- **Pasos:**
  1. Instalar la aplicación por primera vez.
  2. Contar los ejercicios del Diccionario.
  3. Buscar "Sentadilla Squat" y abrir su detalle.
- **Resultado esperado:**
  - El Diccionario contiene **39** ejercicios (era 38, D3).
  - *Sentadilla Squat* figura con: implemento **Máquina**; zonas **Cuádriceps** (principal) y **Glúteo Mayor** (secundaria) — idénticas a *Sentadilla Hack*; categoría **Pierna**; **no** es de peso corporal; dificultad de progresión **LOW** (mismo valor que *Sentadilla Hack*).

### QA-05: Sentadilla Squat no está en el plan pero es elegible en el Diccionario

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-50.04, RN-4
- **Precondiciones:** D1
- **Pasos:**
  1. Instalar la aplicación por primera vez.
  2. Recorrer las 6 rutinas del plan por defecto.
  3. Buscar "Sentadilla Squat" en el Diccionario.
  4. Iniciar la sesión de una rutina de Pierna (miércoles o sábado).
  5. Añadir *Sentadilla Squat* como ejercicio de la sesión.
- **Resultado esperado:**
  - *Sentadilla Squat* **no** aparece en ninguna de las 6 rutinas del plan.
  - Sí aparece en el Diccionario, buscable por su nombre, con su imagen y su información completa.
  - En una sesión de Pierna se puede añadir a la sesión y registrar series en ella.

### QA-06: Los cuatro slots duales conservan su composición vigente

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-50.05, RN-3
- **Precondiciones:** D1
- **Datos de prueba:**

  | Slot | Rutina | Par (primario / alternativa) | Series compartidas |
  |---|---|---|:---:|
  | 1 | Lunes | Press de Banca Inclinado / Press Militar | 3 |
  | 1 | Martes | Jalón al Pecho / Dominadas | 3 |
  | 2 | Miércoles | Sentadilla Hack / Prensa Inclinada | 2 |
  | 2 | Viernes | Face Pull / Vuelos Posteriores | 3 |

- **Pasos:**
  1. Instalar la aplicación por primera vez.
  2. Abrir el detalle de las rutinas lunes, martes, miércoles y viernes.
  3. Verificar cada slot dual: icono de intercambio, par de ejercicios, series.
  4. Iniciar la sesión del martes.
- **Resultado esperado:**
  - Existen **exactamente 4** slots duales, con el par y las series de la tabla; el primer ejercicio de cada par es el primario (inicia la sesión) y el segundo la alternativa.
  - En el slot del martes, Jalón al Pecho sugiere Polea y Dominadas sugiere Barra Fija (no comparten implemento sugerido); el intercambio muestra ambas opciones.
  - No existe ningún slot dual adicional: *Curl Bayesian en Banco Inclinado* sigue siendo un único ejercicio.

### QA-07: Las imágenes de los ejercicios tocados se muestran correctas

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** CA-50.06
- **Precondiciones:** D1
- **Pasos:**
  1. Instalar la aplicación por primera vez.
  2. Abrir el detalle de *Sentadilla Squat* en el Diccionario.
  3. Añadir *Sentadilla Squat* a una sesión de Pierna y abrir su registro.
  4. Abrir el detalle de *Remo Gironda*.
- **Resultado esperado:**
  - *Sentadilla Squat* muestra la imagen `sentadilla_squat` (sentadilla tras en rack con zonas marcadas en cuádriceps y glúteo) en el detalle y en la sesión.
  - *Remo Gironda* muestra la misma imagen que mostraba *Remo Horizontal* — sin cambio de recurso.
  - No hay imagen rota ni genérica en ninguno de los dos.

### QA-08: Ningún ejercicio del Diccionario se elimina ni se duplica

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-50.07, RN-1
- **Precondiciones:** D1, D3
- **Pasos:**
  1. Instalar la aplicación por primera vez.
  2. Comparar el listado del Diccionario contra los 38 ejercicios vigentes (D3) más *Sentadilla Squat*.
  3. Verificar los ejercicios que no participaron en ningún cambio (ej. *Curl de Concentración*, *Crunch Abdominal*, *Press Pallof*).
- **Resultado esperado:**
  - Los 38 ejercicios vigentes siguen presentes, cada uno una sola vez, más *Sentadilla Squat* = 39.
  - *Remo Horizontal* aparece únicamente bajo su nuevo nombre (QA-03); no quedó duplicado.
  - Los 9 ejercicios fuera del plan (Cruce de Polea Alta, Curl de Concentración, Curl de Martillo Cruzado, Press Pallof, Sentadilla Sumo, Remo al Mentón, Zancadas (Lunges), Remo Unilateral Polea Alta y Sentadilla Squat) siguen disponibles en el Diccionario.
  - No se observa ningún ejercicio duplicado por nombre.

### QA-09: El historial de un Ejecutante con sesiones previas se conserva al actualizar

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-50.08, RN-6
- **Precondiciones:** D2
- **Pasos:**
  1. Instalar la nueva versión sobre la base de datos con historial.
  2. Abrir el historial de ejercicios y sesiones.
  3. Abrir el detalle de series del remo del viernes (previamente *Remo Horizontal*).
  4. Revisar la progresión y la memoria del último peso de ese ejercicio.
- **Resultado esperado:**
  - Todas las sesiones y series previas siguen presentes y con sus valores intactos.
  - Las series del remo del viernes siguen atribuyéndose al mismo ejercicio (ahora *Remo Gironda*): el historial no muestra un ejercicio nuevo vacío, y la progresión lo compara contra su propio historial como el mismo par (ejercicio, equipamiento).
  - La memoria del último peso del remo conserva la última carga registrada (12 kg, polea).

### QA-10: La gestión del plan funciona sin cambios sobre el plan vigente

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-50.09
- **Precondiciones:** D1
- **Pasos:**
  1. Instalar la aplicación por primera vez.
  2. Crear una versión 2 de la rutina del lunes.
  3. En la versión 2, remover *Aperturas* y asignar *Sentadilla Sumo*.
  4. Agregar *Curl de Concentración* como alternativa de un slot.
  5. Volver a la versión 1.
- **Resultado esperado:**
  - Las tres operaciones se completan sin error.
  - La versión 1 (punto de partida del plan vigente) queda intacta si no se toca.
  - El plan por defecto no impide ninguna operación de personalización.

### QA-11: Sentadilla Squat solo se ofrece en sesiones de Pierna

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** CA-50.04 (acotación por categoría)
- **Precondiciones:** D1
- **Pasos:**
  1. Instalar la aplicación por primera vez.
  2. Iniciar la sesión del lunes (Push) y abrir el listado para añadir ejercicios.
  3. Buscar "Sentadilla Squat".
  4. Repetir la búsqueda en la sesión del miércoles (Lower).
- **Resultado esperado:**
  - En la sesión de Push, *Sentadilla Squat* **no** aparece en el listado de ejercicios añadibles (su categoría es Pierna).
  - En la sesión de Pierna sí aparece (QA-05).

### QA-12: La documentación refleja los nuevos valores declarados

- **Tipo:** Positivo
- **Prioridad:** Baja
- **Cubre:** CA-50.10
- **Precondiciones:** D1
- **Pasos:**
  1. Revisar `docs/architecture/domain_and_state_model.md` §6.1.
  2. Revisar `docs/architecture/architecture_blueprint.md` (sección de datos semilla).
- **Resultado esperado:**
  - `domain_and_state_model.md`: plan por defecto con la composición de CA-50.01 y 35 asignaciones; tabla del catálogo con 39 ejercicios incluyendo *Sentadilla Squat*; nombre *Remo Gironda* en la tabla de identidad y en la categoría Jalón (18); categoría Pierna en 12; relaciones ejercicio-equipamiento 101; relaciones ejercicio-zona 89 (53 principales y 36 secundarias); lista de ejercicios fuera del plan con 9.
  - `architecture_blueprint.md`: catálogo con 39 ejercicios y sus relaciones actualizadas.
  - Los valores de la documentación y los de la instalación fresca (QA-01/QA-04) coinciden.

---

**Total de casos:** 12

## Vacíos Detectados

Ninguno. Los valores exactos de implemento sugerido por asignación (QA-02, último punto) provienen del estado vigente del plan y la historia los declara explícitamente como "se conserva el vigente, sin sugerencia nueva"; se transcriben en el refinamiento para verificación punto por punto.
