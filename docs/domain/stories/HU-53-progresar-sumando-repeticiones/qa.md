# Casos de Prueba — Historia #53: Progresar es sumar repeticiones

**Historia:** [historia.md](./historia.md) | **Autor:** esteban.colorado | **Fecha:** 2026-12-17

## Alcance de las Pruebas

Se prueba la lectura única de la sesión para los ejercicios del rango 8–12, en puestos de **3 y de 2 series** (RN-14). Incluye:

- la clasificación por ejercicio e implemento (Primera sesión, Peso ajustado, Consolidación n de 4, Progresión, Sin avance) y su precedencia;
- el peso de trabajo y la base de comparación serie a serie;
- la racha estricta de consolidación: 12 o más en todas las series, registradas con el peso de trabajo, durante 4 sesiones, con la indicación de subir el peso;
- el contador de estancamiento con su umbral N y la alerta con sus acciones;
- la progresión lenta, la caída de volumen y Métricas recalibradas;
- los textos del resumen, el historial, el detalle de sesión, el detalle de ejercicio y el aviso en el momento;
- los casos extremos: series incompletas, distinto número de series, peso corporal con y sin lastre, isométricos y al fallo, y RIR;
- la documentación.

Se verifica como regresión el **estado intermedio hasta HU-54**: siguen la indicación numérica «Subir carga → X kg» y su precarga, el aviso «Ya toca subir el peso», la acción «Prueba subir 2.5 kg», el aviso de menos de 8 repeticiones y la señal «Bajar peso». Esta señal sigue saliendo cuando la mayoría de las series quedan por debajo de 8.

Fuera de alcance:

- lo que reemplaza HU-54 (indicación sin número, nuevo aviso de menos de 8);
- el detector de descarga que retira HU-51;
- el catálogo de máquinas de HU-52;
- la configuración del umbral base (HU-32, sin cambios);
- los valores numéricos de ventanas, porcentajes y niveles de las alertas, que siguen como hoy;
- la forma de mostrar la tendencia por grupo muscular, que sigue como hoy (HU-35).

## Precondiciones y Datos Base

- **D1 — Instalación fresca (RN-13):** aplicación recién instalada, sin historial migrado. Todo el historial que pide cada caso lo registra el probador en esta instalación, sesión a sesión. Umbral base de estancamiento por defecto (HU-32): **10**. Unidad de captura **kg**, salvo que el caso diga otra cosa.
- **D2 — Notación de series:** «20 kg 12-11-10» son 3 series con 20 kg y 12, 11 y 10 repeticiones, en ese orden de posición. «40 kg 12-10» son 2 series. Cuando las series usan pesos distintos se escriben una a una: «22.5 kg × 9 · 20 kg × 12». El RIR es 1 si no se indica otro. La «sesión anterior» de un par es la última sesión cerrada con el mismo ejercicio y el mismo implemento.
- **D3 — Pares de referencia.** La dificultad de progresión es la vigente del catálogo, sin editar. Salvo que el caso diga otra cosa, cada par se registra solo en el puesto indicado.

  | Id | Ejercicio · Implemento | Rutina / puesto | Series del puesto | Dificultad → umbral N (base 10) | ¿Alternativa en el puesto? |
  |---|---|---|:---:|---|---|
  | P1 | Press Francés · Barra | Jueves | 3 | — | No |
  | P2 | Extensión de Tríceps sobre Cabeza · Mancuerna | Jueves | 3 | — | No |
  | P3 | Hip Thrust · Barra | Sábado | 3 | Baja (×1) → **10** | No |
  | P4 | Jalón al Pecho · Polea | Martes, slot dual | 3 | Media (×1.5) → **15** | Sí: Dominadas |
  | P5 | Extensión de Tríceps (Pushdown) · Polea | Jueves | 3 | Alta (×2) → **20** | No |
  | P6 | Aperturas · Máquina | Jueves | 3 | — | No |
  | P7 | Dominadas · Barra Fija (sin carga externa) / Dominadas · Peso Añadido (lastre) | Martes, slot dual | 3 | Media (×1.5) → **15** | Sí: Jalón al Pecho |
  | P8 | Remo T Inclinado · Barra | Viernes | **2** | Baja (×1) → **10** | No |
  | P9 | Sentadilla Hack · Máquina | Miércoles, slot dual | **2** | Baja (×1) → **10** | Sí: Prensa Inclinada |
  | P10 | Press de Banca Plano · Mancuerna | Lunes (2 series) y jueves (3 series) | 2 / 3 | — | No |

- **D4 — Ejercicios fuera del rango 8–12**, creados por El Ejecutante desde el Diccionario: *Plancha* (isométrico, Peso Corporal) y *Flexiones* (al fallo técnico, Peso Corporal).
- **D5 — Textos de referencia (exactos):**
  - Clasificaciones: «Progresión», «Consolidación n de 4», «Peso ajustado», «Sin avance», «Primera sesión».
  - Resumen con n de 1 a 3: «Consolidando — sesión n de 4 con 12 en todas las series».
  - Aviso al llegar a 12: «12 repeticiones: si todas las series llegan a 12, esta sesión cuenta para subir el peso (n de 4)». En la primera sesión del par, o con un peso menor que el anterior, solo «12 repeticiones».
  - Alerta: «Llevas N sesiones con X kg sin sumar repeticiones en ninguna serie». Sin carga externa: «Llevas N sesiones con tu peso corporal sin sumar repeticiones en ninguna serie».
  - Acciones de la alerta: (1) «Revisar descanso, técnica y esfuerzo (RIR) en las series.» (2) «Bajar el peso un escalón y volver a construir de 8 a 12 repeticiones.» (3) «Cambiar a la alternativa del puesto».
  - Métricas: «Sesiones con avance».
  - Detalle de ejercicio: «Se considerará estancado tras N sesiones sin sumar repeticiones».

## Matriz de Cobertura

| Criterio / Regla | Casos |
|---|---|
| CA-53.01 — Progresión: sumar repeticiones en cualquier serie | QA-01, QA-03 |
| CA-53.02 — La fatiga entre series no es regresión | QA-02, QA-19 |
| CA-53.03 — Consolidación: 12 en todas las series | QA-03, QA-04, QA-05, QA-06 |
| CA-53.04 — Cuatro sesiones de consolidación: indicación de subir el peso | QA-06 |
| CA-53.05 — Peso ajustado: bajar el peso nunca castiga | QA-03, QA-07, QA-09 |
| CA-53.06 — Subida de peso: cuenta como progresión | QA-03, QA-07, QA-10 |
| CA-53.07 — Estancamiento solo cuando ninguna serie mejora | QA-12, QA-13 |
| CA-53.08 — Alerta de estancamiento que dice qué hacer | QA-14, QA-15 |
| CA-53.09 — Racha de consolidación estricta | QA-04, QA-07, QA-08 |
| CA-53.10 — Progresión lenta recalibrada | QA-16, QA-17 |
| CA-53.11 — Caída de volumen recalibrada | QA-18, QA-19 |
| CA-53.12 — Métricas con la misma definición de avance | QA-20 |
| CA-53.13 — Clasificación visible en el resumen y el historial | QA-03, QA-06, QA-21 |
| CA-53.14 — Aviso en el momento al llegar a 12 | QA-22 |
| CA-53.15 — Series incompletas o distinto número de series | QA-24, QA-25 |
| CA-53.16 — Peso corporal con y sin lastre | QA-14, QA-26, QA-27 |
| CA-53.17 — Ejercicios fuera del rango 8–12 | QA-28 |
| CA-53.18 — El RIR ya no decide la clasificación | QA-29 |
| CA-53.19 — Documentación y pruebas actualizadas | QA-30 |
| RN-1 — Rango global 8–12 | QA-03, QA-22, QA-26, QA-28 |
| RN-2 — Peso de trabajo = última serie registrada | QA-05, QA-11, QA-26, QA-27 |
| RN-3 — Base de comparación | QA-10, QA-11, QA-24, QA-25 |
| RN-4 — Clasificación con precedencia | QA-03, QA-05 |
| RN-5 — Racha de consolidación | QA-06, QA-07, QA-08, QA-09, QA-22, QA-25 |
| RN-6 — Estancamiento | QA-12, QA-13 |
| RN-7 — Ajustar el peso no castiga | QA-09, QA-18 |
| RN-8 — La fatiga entre series es normal | QA-02, QA-19 |
| RN-9 — Sesión con avance | QA-16, QA-17, QA-20 |
| RN-10 — El RIR no clasifica | QA-29 |
| RN-11 — Umbrales sin cambio | QA-17, QA-19 |
| RN-12 — Estado intermedio hasta HU-54 | QA-06, QA-09, QA-17, QA-22, QA-23 |
| RN-13 — Instalación fresca | Todos (D1) |
| RN-14 — Puestos de 2 o 3 series | QA-01, QA-02, QA-03, QA-04, QA-05, QA-06, QA-07, QA-10, QA-11, QA-12, QA-13, QA-14, QA-16, QA-17, QA-19, QA-20, QA-21, QA-22, QA-23, QA-24, QA-25, QA-29 |

---

## Casos de Prueba

### QA-01: Ganar repeticiones en cualquier serie con el mismo peso es Progresión

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-53.01, RN-14
- **Precondiciones:** D1. El par con la sesión anterior indicada en la tabla.
- **Datos de prueba:**

  | Par | Sesión anterior | Sesión actual | Serie que ganó | Nota |
  |---|---|---|---|---|
  | P1 (3 series) | 20 kg 12-11-10 | 20 kg 12-12-9 | Serie 2 (11→12) | La serie 3 perdió una repetición |
  | P1 (3 series) | 20 kg 12-11-10 | 20 kg 12-11-11 | Serie 3 (10→11) | Mismo total de la fila anterior |
  | P1 (3 series) | 20 kg 12-11-10 | 20 kg 12-12-10 | Serie 2 (11→12) | Ninguna serie pierde |
  | P1 (3 series) | 20 kg 10-10-10 | 20 kg 11-9-8 | Serie 1 (10→11) | El total baja de 30 a 28; antes daba «Regresión» |
  | P8 (2 series) | 40 kg 12-10 | 40 kg 12-11 | Serie 2 (10→11) | — |
  | P8 (2 series) | 40 kg 11-10 | 40 kg 12-9 | Serie 1 (11→12) | La serie 2 perdió una repetición |

- **Pasos:**
  1. Registrar y cerrar la sesión anterior del par.
  2. En la siguiente sesión, registrar el par con los datos de la sesión actual y cerrarla.
  3. Revisar la clasificación del par en el resumen post-sesión y las alertas.
- **Resultado esperado:**
  - El par se clasifica **«Progresión»** en todas las filas, con 2 o con 3 series.
  - En ninguna fila aparecen «Regresión», «Mantenimiento» ni «Progresión positiva».
  - El cierre no genera alerta de estancamiento, de progresión lenta ni de caída de volumen por el par.

### QA-02: Hacer menos repeticiones en las series siguientes que en la primera, dentro de la sesión, nunca se penaliza

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-53.02, RN-8, RN-14
- **Precondiciones:** D1.
- **Datos de prueba:**

  | Par | Sesión anterior | Sesión actual | Clasificación esperada | Motivo |
  |---|---|---|---|---|
  | P1 | — (sin sesiones previas) | 20 kg 11-9-8 | Primera sesión | No hay sesión anterior del par |
  | P1 | 20 kg 11-8-7 | 20 kg 11-9-8 | Progresión | Las series 2 y 3 ganan frente a sus posiciones anteriores |
  | P1 | 20 kg 11-9-8 | 20 kg 11-9-8 | Sin avance | Ninguna serie gana frente a su posición anterior. La caída 11→9→8 dentro de la sesión no interviene. |
  | P8 | — (sin sesiones previas) | 40 kg 11-9 | Primera sesión | — |
  | P8 | 40 kg 11-8 | 40 kg 11-9 | Progresión | La serie 2 gana frente a su posición anterior |

- **Pasos:**
  1. Registrar y cerrar la sesión anterior de la fila, si existe.
  2. Registrar la sesión actual y cerrarla.
  3. Revisar el resumen post-sesión, el historial del par y las alertas.
- **Resultado esperado:**
  - La clasificación es la de la tabla. Ninguna serie se compara con la serie 1 de la misma sesión.
  - En ninguna fila aparece «Regresión».
  - La caída dentro de la sesión (11→9→8 u 11→9) no genera por sí sola alerta de estancamiento, de progresión lenta ni de caída de volumen.

### QA-03: La clasificación aplica la primera condición que se cumple (tabla de decisión)

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** RN-4, RN-1, RN-14, CA-53.01, CA-53.03, CA-53.05, CA-53.06, CA-53.13
- **Precondiciones:** D1. Cada fila parte de un historial nuevo del par: la sesión anterior es la que indica la fila y es la Primera sesión del par. Todas las series de cada sesión se registran con el mismo peso.
- **Datos de prueba:**

  | # | Par | ¿Sesión anterior? | Peso de trabajo vs. anterior | ¿Todas las series ≥ 12? | ¿Alguna serie ganó? | Sesión anterior → actual | Clasificación esperada |
  |---|---|---|---|---|---|---|---|
  | 1 | P1 | No | — | Sí | — | — → 20 kg 12-12-12 | **Primera sesión** |
  | 2 | P1 | Sí | Menor | Sí | — | 20 kg 12-12-12 → 17.5 kg 12-12-12 | **Peso ajustado** |
  | 3 | P1 | Sí | Menor | No | Sí | 20 kg 12-12-11 → 17.5 kg 13-12-11 | **Peso ajustado** |
  | 4 | P1 | Sí | Igual | Sí | No | 20 kg 12-12-12 → 20 kg 12-12-12 | **Consolidación 1 de 4** |
  | 5 | P1 | Sí | Igual | Sí | Sí | 20 kg 12-12-11 → 20 kg 12-12-12 | **Consolidación 1 de 4** |
  | 6 | P1 | Sí | Mayor | Sí | — | 20 kg 12-12-12 → 22.5 kg 12-12-12 | **Consolidación 1 de 4** |
  | 7 | P1 | Sí | Mayor | No | No | 20 kg 12-11-10 → 22.5 kg 9-8-8 | **Progresión** |
  | 8 | P1 | Sí | Igual | No | Sí | 20 kg 12-11-10 → 20 kg 12-12-9 | **Progresión** |
  | 9 | P1 | Sí | Igual | No | No (iguales) | 20 kg 12-11-10 → 20 kg 12-11-10 | **Sin avance** |
  | 10 | P1 | Sí | Igual | No | No (pierde) | 20 kg 12-11-10 → 20 kg 11-10-10 | **Sin avance** |
  | 11 | P8 | No | — | Sí | — | — → 40 kg 12-12 | **Primera sesión** |
  | 12 | P8 | Sí | Igual | Sí | Sí | 40 kg 12-11 → 40 kg 12-12 | **Consolidación 1 de 4** |
  | 13 | P8 | Sí | Igual | No | No | 40 kg 12-10 → 40 kg 12-10 | **Sin avance** |

- **Pasos:**
  1. Para cada fila, registrar y cerrar la sesión anterior del par, si existe.
  2. Registrar y cerrar la sesión actual.
  3. Revisar la etiqueta de clasificación del par en el resumen post-sesión.
- **Resultado esperado:**
  - El par muestra exactamente la clasificación de la fila.
  - Las filas 1 y 11 no suman a la racha (racha 0), aunque todas sus series lleguen a 12.
  - Las filas 2 y 3 no suman a la racha ni cuentan como progresión: prevalece Peso ajustado.
  - Las filas 5 y 12 son Consolidación y no Progresión, aunque una serie ganó.
  - La fila 6, una subida con todas las series en 12 o más con el nuevo peso, es Consolidación 1 de 4 y no Progresión.
  - Ninguna fila muestra «Progresión positiva», «Mantenimiento» ni «Regresión».

### QA-04: Solo 12 o más en todas las series cuenta para la racha (valores límite 11/12/13)

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** CA-53.03, CA-53.09, RN-14
- **Precondiciones:** D1. Racha **2 de 4**. P2: última sesión 14 kg 12-12-12. P8: última sesión 40 kg 12-12. Ambas clasificadas «Consolidación 2 de 4».
- **Datos de prueba:**

  | Par | Sesión actual | Serie más baja | Clasificación esperada | Racha resultante |
  |---|---|---|---|---|
  | P2 | 14 kg 12-12-12 | 12 (mínimo exacto) | Consolidación 3 de 4 | 3 |
  | P2 | 14 kg 13-13-12 | 12 | Consolidación 3 de 4 | 3 |
  | P2 | 14 kg 13-13-13 | 13 (máx+1) | Consolidación 3 de 4 | 3 |
  | P2 | 14 kg 12-12-11 | 11 (mín−1) | Sin avance (ninguna serie ganó frente a 12-12-12) | 0 |
  | P2 | 14 kg 13-12-11 | 11 | Progresión (la serie 1 ganó: 12→13) | 0 |
  | P2 | 14 kg 11-12-12 | 11 | Sin avance | 0 |
  | P8 | 40 kg 12-12 | 12 | Consolidación 3 de 4 | 3 |
  | P8 | 40 kg 13-12 | 12 | Consolidación 3 de 4 | 3 |
  | P8 | 40 kg 12-11 | 11 | Sin avance | 0 |
  | P8 | 40 kg 13-11 | 11 | Progresión (la serie 1 ganó) | 0 |
  | P8 | 40 kg 11-12 | 11 | Sin avance | 0 |

- **Pasos:**
  1. Construir la racha 2 de 4 del par.
  2. Registrar y cerrar la sesión actual de la fila.
  3. Revisar la clasificación y el texto de consolidación en el resumen.
  4. En las filas con racha 0, registrar en la sesión siguiente 12 en todas las series con el mismo peso y cerrarla.
- **Resultado esperado:**
  - Clasificación y racha según la tabla.
  - Con racha 3, el resumen muestra «Consolidando — sesión 3 de 4 con 12 en todas las series».
  - Con 11 en alguna serie, la sesión nunca es Consolidación y el resumen no muestra el texto «Consolidando».
  - Paso 4: la sesión siguiente es «Consolidación 1 de 4». La racha arrancó de cero; no siguió en 3.

### QA-05: Una serie con un peso distinto del peso de trabajo impide la consolidación

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** CA-53.03, RN-2, RN-4, RN-14
- **Precondiciones:** D1. Racha **2 de 4**. P2: última sesión 14 kg 12-12-12. P8: última sesión 40 kg 12-12.
- **Datos de prueba:**

  | Par | Sesión actual, serie por serie | Peso de trabajo | Clasificación esperada | Racha |
  |---|---|---|---|---|
  | P2 | 16.5 kg × 12 · 14 kg × 12 · 14 kg × 12 | 14 kg | Sin avance (se comparan las series 2 y 3, iguales) | 0 |
  | P2 | 14 kg × 13 · 14 kg × 12 · 16.5 kg × 12 | 16.5 kg (subida) | Progresión: las series 1 y 2 no se registraron con el peso de trabajo, así que no hay Consolidación | 0 |
  | P8 | 45 kg × 12 · 40 kg × 12 | 40 kg | Sin avance (se compara solo la serie 2) | 0 |
  | P8 | 40 kg × 12 · 35 kg × 12 | 35 kg | Peso ajustado | 0 |

- **Pasos:**
  1. Construir la racha 2 de 4 del par.
  2. Registrar la sesión actual serie por serie con los pesos de la fila y cerrarla.
  3. Revisar la clasificación y el texto de consolidación en el resumen.
- **Resultado esperado:**
  - Ninguna fila es Consolidación, aunque todas las series lleguen a 12. La clasificación y la racha son las de la tabla.
  - El resumen no muestra «Consolidando — sesión n de 4…».

### QA-06: Cuatro sesiones de consolidación seguidas indican subir el peso (racha 0→1→2→3→4)

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-53.03, CA-53.04, CA-53.13, RN-5, RN-12, RN-14
- **Precondiciones:** D1. P2 y P8 sin historial.
- **Datos de prueba:**

  | Sesión | P2 (3 series) | P8 (2 series) | Clasificación esperada | Racha | Resumen esperado |
  |---|---|---|---|---|---|
  | S0 | 14 kg 12-12-12 | 40 kg 12-12 | Primera sesión | 0 | Sin texto de consolidación |
  | S1 | 14 kg 12-12-12 | 40 kg 12-12 | Consolidación 1 de 4 | 1 | «Consolidando — sesión 1 de 4 con 12 en todas las series» |
  | S2 | 14 kg 13-12-12 | 40 kg 13-12 | Consolidación 2 de 4 | 2 | «Consolidando — sesión 2 de 4 con 12 en todas las series» |
  | S3 | 14 kg 12-12-12 | 40 kg 12-12 | Consolidación 3 de 4 | 3 | «Consolidando — sesión 3 de 4 con 12 en todas las series» |
  | S4 | 14 kg 12-12-12 | 40 kg 12-12 | Consolidación 4 de 4 | 4 | «Consolidación 4 de 4» y la indicación vigente «Subir carga → X kg», **sin** «Consolidando…». P2: «Subir carga → 16.5 kg». P8: X = 40 kg + incremento vigente de HU-46. |
  | S5 | 14 kg 12-12-12 (no acepta la precarga) | 40 kg 12-12 (no acepta la precarga) | Consolidación 4 de 4 | 4 | Se mantiene la indicación de subir, sin «Consolidando…» |
  | S6 | 14 kg 12-12-11 | 40 kg 12-11 | Sin avance | 0 | Sin indicación de subir el peso ni texto de consolidación |

- **Pasos:**
  1. Registrar y cerrar las sesiones S0 a S4 del par según la tabla, revisando el resumen tras cada una.
  2. Al iniciar S5, revisar el valor precargado en el campo de peso del par.
  3. Volver a poner el peso de la tabla, registrar S5 y cerrarla.
  4. Registrar S6 y cerrarla.
- **Resultado esperado:**
  - Clasificación, racha y resumen según la tabla, con 3 y con 2 series.
  - En S4 el resumen muestra la indicación numérica vigente de subir el peso, calculada sobre el peso de trabajo (estado intermedio hasta HU-54).
  - Al iniciar S5, el campo de peso viene precargado con X: 16.5 kg en P2 (precarga vigente).
  - En S5 la etiqueta sigue en «Consolidación 4 de 4»; no avanza a «5 de 4».
  - En S6 la racha vuelve a 0 y la indicación desaparece, porque se dejó de consolidar.

### QA-07: Un cambio del peso de trabajo reinicia la racha, y una subida con 12 en todas las series abre una racha nueva en 1

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-53.09, CA-53.06, CA-53.05, RN-5, RN-14
- **Precondiciones:** D1. Racha **2 de 4**. P2: última sesión 14 kg 12-12-12. P8: última sesión 40 kg 12-12.
- **Datos de prueba:**

  | Par | Sesión actual | Clasificación esperada | Racha | Sesión siguiente | Clasificación siguiente |
  |---|---|---|---|---|---|
  | P2 | 16.5 kg 12-12-12 (sube) | Consolidación 1 de 4 | 1 | 16.5 kg 12-12-12 | Consolidación 2 de 4 |
  | P2 | 16.5 kg 12-11-10 (sube) | Progresión | 0 | 16.5 kg 12-12-12 | Consolidación 1 de 4 |
  | P2 | 12 kg 12-12-12 (baja) | Peso ajustado | 0 | 12 kg 12-12-12 | Consolidación 1 de 4 |
  | P8 | 45 kg 12-12 (sube) | Consolidación 1 de 4 | 1 | 45 kg 12-12 | Consolidación 2 de 4 |
  | P8 | 35 kg 13-12 (baja) | Peso ajustado | 0 | 35 kg 12-12 | Consolidación 1 de 4 |

- **Pasos:**
  1. Construir la racha 2 de 4 del par.
  2. Registrar y cerrar la sesión actual de la fila.
  3. Registrar y cerrar la sesión siguiente de la fila.
- **Resultado esperado:**
  - La racha con el peso anterior se corta en todas las filas: ninguna sesión llega a «3 de 4».
  - Una subida con todas las series en 12 o más con el nuevo peso abre la racha nueva en «Consolidación 1 de 4» y cuenta como avance.
  - Una subida sin 12 en todas las series es Progresión y deja la racha en 0.
  - Una bajada es Peso ajustado y no suma a la racha, aunque todas las series lleguen a 12. La racha con el nuevo peso empieza en la sesión siguiente.

### QA-08: Registrar el ejercicio con otro implemento no afecta la racha del par

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** CA-53.09, RN-5
- **Precondiciones:** D1. P2 (Extensión de Tríceps sobre Cabeza · Mancuerna) con racha **2 de 4** a 14 kg. Sin historial de Extensión de Tríceps sobre Cabeza · Polea.
- **Datos de prueba:**

  | Sesión | Par registrado | Series | Clasificación esperada |
  |---|---|---|---|
  | A | Extensión de Tríceps sobre Cabeza · Polea | 25 kg 12-12-12 | Primera sesión (del par con Polea) |
  | B | Extensión de Tríceps sobre Cabeza · Mancuerna | 14 kg 12-12-12 | Consolidación 3 de 4 |

- **Pasos:**
  1. Construir la racha 2 de 4 de P2.
  2. En la sesión A, registrar el ejercicio solo con Polea y cerrarla.
  3. En la sesión B, registrarlo con Mancuerna y cerrarla.
- **Resultado esperado:**
  - La sesión A cuenta solo para el par con Polea, como su primera sesión.
  - En B la racha del par con Mancuerna sigue desde 2 y llega a 3 de 4. La sesión B se compara con la última sesión con Mancuerna (14 kg 12-12-12), no con la de Polea.

### QA-09: Bajar el peso de trabajo es Peso ajustado y se convierte en la nueva base

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-53.05, RN-5, RN-7, RN-12
- **Precondiciones:** D1. P6 (Aperturas · Máquina) con la sesión anterior de la fila.
- **Datos de prueba:**

  | Origen de la bajada | Sesión anterior (P6) | Sesión actual (P6) | Sesión siguiente (P6) | Clasificación siguiente |
  |---|---|---|---|---|
  | Decisión de El Ejecutante | 45 kg 12-11-10 | 40 kg 11-10-9 | 40 kg 11-10-10 | Progresión (la serie 3 ganó frente a 40 kg 11-10-9) |
  | Indicada por la aplicación: el resumen anterior mostró «Bajar peso» | 45 kg 8-7-6 | 40 kg 10-9-8 | 40 kg 10-9-8 | Sin avance (se compara con 40 kg, no con 45 kg) |
  | Decisión de El Ejecutante | 45 kg 12-11-10 | 40 kg 12-12-12 | 40 kg 12-12-12 | Consolidación 1 de 4 |

- **Pasos:**
  1. Registrar y cerrar la sesión anterior de P6. En la fila 2, verificar que el resumen muestra la señal «Bajar peso».
  2. Registrar y cerrar la sesión actual con el peso menor.
  3. Registrar y cerrar la sesión siguiente.
- **Resultado esperado:**
  - La sesión actual se clasifica **«Peso ajustado»** en las tres filas: da igual quién decida la bajada, y también cuando todas las series llegan a 12.
  - La sesión actual no muestra «Regresión» y no suma al contador de estancamiento. Tampoco cuenta en la progresión lenta, ni suma a la racha, ni genera alerta de caída de volumen por P6.
  - La sesión siguiente se compara con la de 40 kg y su clasificación es la de la tabla. La racha empieza en la sesión siguiente a la de Peso ajustado.

### QA-10: Subir el peso de trabajo es Progresión aunque haya menos repeticiones, y fija la nueva base

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-53.06, RN-3, RN-14
- **Precondiciones:** D1. P1 con sesión anterior 20 kg 12-11-10. P8 con sesión anterior 40 kg 12-11.
- **Datos de prueba:**

  | Par | Sesión | Registro | Clasificación esperada | Base de comparación |
  |---|---|---|---|---|
  | P1 | S1 | 22.5 kg 9-8-8 | Progresión | 20 kg 12-11-10 (subida) |
  | P1 | S2 | 22.5 kg 9-8-8 | Sin avance | 22.5 kg 9-8-8 |
  | P1 | S3 | 22.5 kg 10-8-8 | Progresión | 22.5 kg 9-8-8 |
  | P8 | S1 | 45 kg 9-8 | Progresión | 40 kg 12-11 (subida) |
  | P8 | S2 | 45 kg 9-8 | Sin avance | 45 kg 9-8 |

- **Pasos:**
  1. Registrar y cerrar las sesiones del par en orden.
  2. Revisar la clasificación de cada sesión en el historial del par.
- **Resultado esperado:**
  - S1 es «Progresión» y no «Regresión», aunque las repeticiones bajaron.
  - Las sesiones siguientes se comparan con el nuevo peso, no con el anterior. Su clasificación es la de la tabla.
  - La racha de consolidación vuelve a 0 con la subida (sin 12 en todas las series).

### QA-11: El peso de trabajo es el de la última serie registrada

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** RN-2, RN-3, RN-14
- **Precondiciones:** D1. P1 con sesión anterior a 20 kg en las tres series, 12-11-10. P8 con sesión anterior a 40 kg, 12-10.
- **Datos de prueba:**

  | Par | Sesión actual, serie por serie | Peso de trabajo | Clasificación esperada | Motivo |
  |---|---|---|---|---|
  | P1 | 22.5 kg × 9 · 20 kg × 12 · 20 kg × 10 | 20 kg | Progresión | Mismo peso: se comparan solo las series 2 y 3, las registradas con 20 kg en ambas sesiones. La serie 2 ganó (11→12). |
  | P1 | 22.5 kg × 9 · 20 kg × 11 · 20 kg × 10 | 20 kg | Sin avance | Las series 2 y 3 igualan. La serie 1, con 22.5 kg, no se compara y no cuenta como subida aunque sea el peso mayor. |
  | P1 | 20 kg × 12 · 20 kg × 11 · 22.5 kg × 8 | 22.5 kg | Progresión (subida) | La última serie fija el peso de trabajo |
  | P1 | 20 kg × 12 · 20 kg × 11 · 17.5 kg × 11 | 17.5 kg | Peso ajustado | La última serie fija el peso de trabajo |
  | P8 | 45 kg × 9 · 40 kg × 11 | 40 kg | Progresión | Se compara solo la serie 2 (10→11) |

- **Pasos:**
  1. Registrar y cerrar la sesión anterior del par.
  2. Registrar la sesión actual serie por serie con los pesos de la fila y cerrarla.
  3. Revisar la clasificación en el resumen post-sesión.
  4. En las filas 3 y 4, registrar en la siguiente sesión 3 series con el peso de trabajo resultante y las mismas repeticiones de la sesión actual, y cerrarla.
- **Resultado esperado:**
  - La clasificación es la de la tabla. La decide el peso de la última serie, no el peso mayor de la sesión.
  - Paso 4: la sesión siguiente toma como base el peso de trabajo resultante (22.5 kg o 17.5 kg) y no muestra subida ni Peso ajustado.

### QA-12: El par queda estancado al llegar al umbral N de sesiones Sin avance (N−1 / N)

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** CA-53.07, RN-6, RN-14
- **Precondiciones:** D1. Pares sin historial.
- **Datos de prueba:**

  | Par | Base (HU-32) | Dificultad | N esperado | Sesión que se repite tras la Primera sesión |
  |---|---|---|---|---|
  | P3 Hip Thrust · Barra (3 series) | 10 | Baja | 10 | 60 kg 12-11-10 |
  | P4 Jalón al Pecho · Polea (3 series) | 10 | Media | 15 | 50 kg 12-11-10 |
  | P5 Extensión de Tríceps (Pushdown) · Polea (3 series) | 10 | Alta | 20 | 30 kg 10-9-9 |
  | P8 Remo T Inclinado · Barra (2 series) | 10 | Baja | 10 | 40 kg 12-10 |
  | P3 Hip Thrust · Barra (3 series) | 8 (configurada en HU-32) | Baja | 8 | 60 kg 12-11-10 |

- **Pasos:**
  1. Abrir el detalle del ejercicio del par y leer el umbral.
  2. Registrar y cerrar la Primera sesión del par con los datos de la fila.
  3. Registrar y cerrar N−1 sesiones consecutivas con exactamente los mismos datos. Cada una es Sin avance.
  4. Revisar las alertas.
  5. Registrar y cerrar una sesión más con los mismos datos, la Sin avance número N.
  6. Revisar las alertas.
- **Resultado esperado:**
  - Paso 1: el detalle de ejercicio muestra «Se considerará estancado tras N sesiones sin sumar repeticiones», con el N de la fila.
  - Cada sesión de los pasos 3 y 5 se clasifica «Sin avance».
  - Paso 4, con N−1 sesiones Sin avance: no hay alerta de estancamiento para el par.
  - Paso 6, con N sesiones Sin avance: el par queda estancado y se emite la alerta de estancamiento. Su contenido se verifica en QA-14.

### QA-13: Cualquier clasificación distinta de Sin avance, o una subida, reinicia el contador de estancamiento

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-53.07, CA-53.01, CA-53.05, RN-6, RN-14
- **Precondiciones:** D1. Contador en N−1 = **9**, sin alerta. P3: Primera sesión 60 kg 12-11-10 y 9 sesiones Sin avance iguales. P8: Primera sesión 40 kg 12-10 y 9 sesiones Sin avance iguales.
- **Datos de prueba:**

  | Par | Sesión 10 | Clasificación | Contador tras la sesión |
  |---|---|---|---|
  | P3 | 60 kg 12-12-10 | Progresión | 0 |
  | P3 | 60 kg 12-12-12 | Consolidación 1 de 4 | 0 |
  | P3 | 55 kg 12-11-10 | Peso ajustado | 0 |
  | P3 | 65 kg 9-8-8 | Progresión (subida) | 0 |
  | P8 | 40 kg 12-11 | Progresión | 0 |

- **Pasos:**
  1. Construir el estado de la precondición.
  2. Registrar y cerrar la sesión 10 de la fila.
  3. Registrar y cerrar 9 sesiones Sin avance seguidas, repitiendo una sesión sin ganar repeticiones con el peso de la sesión 10. En la fila de Consolidación, repetir 60 kg 12-11-10.
  4. Revisar las alertas.
  5. Registrar y cerrar una décima sesión Sin avance.
- **Resultado esperado:**
  - La sesión 10 tiene la clasificación de la tabla y no emite alerta de estancamiento.
  - Paso 4: tras 9 nuevas sesiones Sin avance no hay alerta. El contador había vuelto a 0; no siguió desde 9.
  - Paso 5: la alerta se emite al llegar a 10 sesiones Sin avance contadas desde el reinicio.

### QA-14: La alerta de estancamiento muestra el titular y las acciones según el par

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-53.08, CA-53.16, RN-14
- **Precondiciones:** D1. Cada par llevado al estancamiento como en QA-12.
- **Datos de prueba:**

  | Par estancado | Unidad (HU-30) | Peso de trabajo | Titular esperado | Acciones esperadas, en orden |
  |---|---|---|---|---|
  | P3 Hip Thrust · Barra | kg | 60 kg | «Llevas 10 sesiones con 60 kg sin sumar repeticiones en ninguna serie» | 1, 2 (sin la 3: el puesto no tiene alternativa) |
  | P3 Hip Thrust · Barra | lb | 135 lb | «Llevas 10 sesiones con 135 lb sin sumar repeticiones en ninguna serie» | 1, 2 |
  | P4 Jalón al Pecho · Polea | kg | 50 kg | «Llevas 15 sesiones con 50 kg sin sumar repeticiones en ninguna serie» | 1, 2, 3 |
  | P5 Extensión de Tríceps (Pushdown) · Polea | kg | 30 kg | «Llevas 20 sesiones con 30 kg sin sumar repeticiones en ninguna serie» | 1, 2 |
  | P9 Sentadilla Hack · Máquina (2 series) | kg | 80 kg | «Llevas 10 sesiones con 80 kg sin sumar repeticiones en ninguna serie» | 1, 2, 3 |
  | P7 Dominadas · Barra Fija | — (sin carga externa) | — | «Llevas 15 sesiones con tu peso corporal sin sumar repeticiones en ninguna serie» | 1, 3 (sin la 2) |
  | P7 Dominadas · Peso Añadido | kg | 5 kg de lastre | «Llevas 15 sesiones con 5 kg sin sumar repeticiones en ninguna serie» | 1, 2, 3 |

- **Pasos:**
  1. Abrir la lista de Alertas y localizar la alerta de estancamiento del par.
  2. Abrir el detalle de la alerta.
  3. Si aparece la acción 3, pulsar su acceso «Cambiar a la alternativa».
- **Resultado esperado:**
  - La alerta lleva el nombre del ejercicio y el titular exacto de la fila, en la unidad de captura vigente.
  - El detalle muestra las acciones de la fila, en este orden y con estos textos: (1) «Revisar descanso, técnica y esfuerzo (RIR) en las series.», (2) «Bajar el peso un escalón y volver a construir de 8 a 12 repeticiones.», (3) «Cambiar a la alternativa del puesto».
  - Ninguna acción menciona un peso numérico ni un incremento concreto.
  - No aparecen las acciones correctivas anteriores (extender repeticiones antes de subir carga, rotar la versión).
  - La acción 3 solo aparece si el puesto tiene alternativa. Su acceso lleva al cambio de alternativa por la ruta vigente: Jalón al Pecho ↔ Dominadas, o Sentadilla Hack ↔ Prensa Inclinada.

### QA-15: La alerta de estancamiento se resuelve sola cuando el contador se reinicia

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** CA-53.08, CA-53.07
- **Precondiciones:** D1. P3 estancado: alerta de estancamiento activa tras 10 sesiones Sin avance a 60 kg 12-11-10.
- **Datos de prueba:**

  | Sesión siguiente (P3) | Clasificación |
  |---|---|
  | 60 kg 12-11-11 | Progresión |
  | 55 kg 12-11-10 | Peso ajustado |

- **Pasos:**
  1. Confirmar que la alerta está activa en la lista de Alertas.
  2. Registrar y cerrar la sesión siguiente de la fila.
  3. Volver a la lista de Alertas.
- **Resultado esperado:**
  - Al cerrar la sesión, la alerta de estancamiento de P3 queda resuelta sin intervención de El Ejecutante y deja de mostrarse como activa.
  - El par deja de estar estancado.

### QA-16: En la progresión lenta cuentan como avance la Progresión, la subida y la Consolidación

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-53.10, RN-9, RN-14
- **Precondiciones:** D1. Ventana vigente de la alerta: 6 semanas, mínimo 3 sesiones clasificadas no neutras.
- **Datos de prueba:**

  | Par | Sesiones dentro de la ventana, en orden | Sesiones con avance / evaluadas |
  |---|---|---|
  | P2 (3 series) | Primera sesión 14 kg 12-12-12 · Consolidación 1, 2 y 3 de 4 (14 kg 12-12-12) | 3 / 3 (antes eran «Mantenimiento») |
  | P1 (3 series) | Primera sesión 20 kg 12-11-10 · 22.5 kg 9-8-8 (subida) · 22.5 kg 10-9-8 (Progresión) · 25 kg 8-8-7 (subida) | 3 / 3 |
  | P8 (2 series) | Primera sesión 40 kg 12-12 · Consolidación 1, 2 y 3 de 4 (40 kg 12-12) | 3 / 3 |

- **Pasos:**
  1. Registrar y cerrar las sesiones de la fila dentro de un plazo de 6 semanas.
  2. Revisar las alertas tras el último cierre.
- **Resultado esperado:**
  - No se emite la alerta «Progresión muy lenta» para el par: todas las sesiones evaluadas tienen avance.
  - La Primera sesión no cuenta ni a favor ni en contra.

### QA-17: La progresión lenta solo se evalúa con 3 sesiones no neutras, y conserva sus umbrales, niveles y acción

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** CA-53.10, RN-9, RN-11, RN-12, RN-14
- **Precondiciones:** D1.
- **Datos de prueba:**

  | Par | Sesiones dentro de la ventana de 6 semanas, en orden | Sesiones evaluadas (no neutras) | Resultado esperado |
  |---|---|---|---|
  | P3 | Primera sesión 60 kg 12-11-10 · Peso ajustado 55 kg 12-11-10 · Sin avance 55 kg 12-11-10 · Sin avance 55 kg 12-11-10 | 2 (por debajo del mínimo) | No se evalúa; sin alerta de progresión lenta |
  | P3 | Las mismas cuatro sesiones + una más, 55 kg 12-11-10 (Sin avance) | 3 (mínimo exacto) | Alerta «Progresión muy lenta» (0 / 3) |
  | P8 | Primera sesión 40 kg 12-10 · tres Sin avance a 40 kg 12-10 | 3 | Alerta «Progresión muy lenta» (0 / 3) |

- **Pasos:**
  1. Registrar y cerrar las sesiones de la fila dentro de la ventana.
  2. Abrir la lista de Alertas y, si existe, el detalle de la alerta de progresión lenta.
- **Resultado esperado:**
  - Fila 1: la Primera sesión y la de Peso ajustado no cuentan para el mínimo de 3 sesiones, así que no se emite la alerta.
  - Filas 2 y 3: se emite la alerta «Progresión muy lenta» con el nivel vigente que corresponde a la dificultad del par. Los umbrales y niveles no cambian.
  - Su detalle conserva la acción vigente «Prueba subir 2.5 kg» (estado intermedio hasta HU-54).
  - No se emite alerta de estancamiento: 3 sesiones Sin avance no alcanzan N = 10.

### QA-18: La caída de volumen ignora los pares con subida de peso o Peso ajustado en el microciclo

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-53.11, RN-7
- **Precondiciones:** D1. Dos microciclos consecutivos (MC1 y MC2), con una sesión de cada par por microciclo. Los demás ejercicios de cada grupo se registran idénticos en ambos.
- **Datos de prueba:**

  | Grupo | Par | MC1 | MC2 | Tonelaje MC1 → MC2 | ¿Entra en la comparación? |
  |---|---|---|---|---|---|
  | Glúteo | P3 Hip Thrust · Barra | 60 kg 12-11-10 | 65 kg 9-8-8 (subida) | 1980 → 1625 kg | No |
  | Pecho | P6 Aperturas · Máquina | 45 kg 12-11-10 | 40 kg 11-10-9 (Peso ajustado) | 1485 → 1200 kg | No |
  | Espalda | P8 Remo T Inclinado · Barra (2 series) | 40 kg 12-10 | 45 kg 9-8 (subida) | 880 → 765 kg | No |

- **Pasos:**
  1. Registrar y cerrar las sesiones de MC1.
  2. Registrar y cerrar las sesiones de MC2.
  3. Revisar las alertas al cerrar el microciclo MC2.
- **Resultado esperado:**
  - El volumen de los tres pares no entra en la comparación de MC2 con MC1.
  - No se emite alerta de caída de volumen para Glúteo, Pecho ni Espalda por esas bajadas de tonelaje.

### QA-19: La fatiga dentro de la sesión no dispara la caída de volumen; una caída frente a la sesión anterior con el mismo peso sí entra en la comparación

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** CA-53.11, CA-53.02, RN-8, RN-11, RN-14
- **Precondiciones:** D1. MC1 y MC2 como en QA-18, sin subidas ni Peso ajustado en el grupo evaluado.
- **Datos de prueba:**

  | Grupo | Par | MC1 | MC2 | Comportamiento esperado |
  |---|---|---|---|---|
  | Pecho | Press de Banca Inclinado · Mancuerna | 20 kg 12-10-9 | 20 kg 12-10-9 | Entra en la comparación. El patrón 12→10→9 dentro de la sesión no genera caída y no hay alerta. |
  | Espalda | P8 Remo T Inclinado · Barra (2 series) | 40 kg 12-10 | 40 kg 12-10 | Entra en la comparación. El patrón 12→10 no genera caída y no hay alerta. |
  | Pecho | Press de Banca Inclinado · Mancuerna | 20 kg 12-11-10 (660 kg) | 20 kg 11-9-8 (560 kg, −15 %) | Entra en la comparación porque es una caída real frente a la sesión anterior con el mismo peso. La alerta se evalúa con los umbrales y niveles vigentes, como hoy. |

- **Pasos:**
  1. Registrar y cerrar MC1 y MC2 con los datos de la fila.
  2. Revisar las alertas al cerrar MC2.
- **Resultado esperado:**
  - Filas 1 y 2: no hay alerta de caída de volumen. Menos repeticiones en las series siguientes que en la primera, dentro de la sesión, nunca la disparan.
  - Fila 3: el par participa en la comparación y la alerta se emite o no según los umbrales vigentes, sin cambio de porcentajes ni de niveles.

### QA-20: Métricas calcula la tasa con la definición de sesión con avance y la rotula «Sesiones con avance»

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-53.12, CA-53.10, RN-9, RN-14
- **Precondiciones:** D1. En el periodo de 4 semanas solo se registra P8 (2 series); los demás ejercicios de cada sesión se omiten.
- **Datos de prueba:**

  | Sesión | P8 registrado | Clasificación | ¿Entra en la tasa? |
  |---|---|---|---|
  | S1 | 40 kg 12-10 | Primera sesión | No (neutra) |
  | S2 | 40 kg 12-10 | Sin avance | Sí, sin avance |
  | S3 | 40 kg 12-11 | Progresión | Sí, con avance |
  | S4 | 35 kg 12-12 | Peso ajustado | No (neutra) |
  | S5 | 35 kg 12-12 | Consolidación 1 de 4 | Sí, con avance |
  | S6 | 35 kg 12-12 | Consolidación 2 de 4 | Sí, con avance |

- **Pasos:**
  1. Registrar y cerrar S1 a S6 dentro del periodo.
  2. Abrir Métricas, seleccionar el periodo de 4 semanas y revisar la tasa de progresión.
  3. Revisar la tendencia del grupo muscular trabajado por Remo T Inclinado.
- **Resultado esperado:**
  - La tasa de progresión es **75 %**: 3 sesiones con avance de 4 evaluadas. S1 y S4 no entran ni en el numerador ni en el denominador.
  - La tasa se rotula **«Sesiones con avance»**. No aparece el rótulo anterior («Sesiones en las que subiste carga»).
  - La tendencia por grupo muscular se muestra como hoy (HU-35), pero toma la tasa con esta definición: las consolidaciones cuentan como avance y las sesiones neutras no cuentan.

### QA-21: El resumen, el historial y el detalle de sesión muestran solo las clasificaciones nuevas

- **Tipo:** Estado UI
- **Prioridad:** Alta
- **Cubre:** CA-53.13, RN-14
- **Precondiciones:** D1. Historial previo de cada par según la tabla. *Cruce de Polea Alta · Polea* nunca registrado.
- **Datos de prueba:**

  | Sesión | Ejercicio · Implemento | Sesión anterior | Sesión actual | Clasificación esperada |
  |---|---|---|---|---|
  | Jueves (Push — Foco Tríceps) | Press de Banca Plano · Mancuerna | 24 kg 12-11-10 | 24 kg 12-12-9 | Progresión |
  | Jueves | Extensión de Tríceps sobre Cabeza · Mancuerna | 14 kg 12-12-12 (Consolidación 1 de 4) | 14 kg 12-12-12 | Consolidación 2 de 4 |
  | Jueves | Press Francés · Mancuerna | 10 kg 12-11-11 | 10 kg 12-12-11 | Progresión |
  | Jueves | Aperturas · Máquina | 45 kg 12-11-10 | 40 kg 11-10-9 | Peso ajustado |
  | Jueves | Extensión de Tríceps (Pushdown) · Polea | 30 kg 10-9-9 | 30 kg 10-9-9 | Sin avance |
  | Jueves | Cruce de Polea Alta · Polea (añadido a la sesión) | — | 15 kg 10-9-8 | Primera sesión |
  | Viernes | P8 Remo T Inclinado · Barra (2 series) | 40 kg 12-11 | 40 kg 12-12 | Consolidación 1 de 4 |

- **Pasos:**
  1. Registrar y cerrar la sesión del jueves con los seis ejercicios y la del viernes con P8.
  2. Revisar el resumen post-sesión de cada una.
  3. Abrir el historial de Press de Banca Plano · Mancuerna y el de Remo T Inclinado · Barra.
  4. Abrir el detalle de cada sesión desde el historial de sesiones.
- **Resultado esperado:**
  - Cada ejercicio muestra una sola clasificación, la de la tabla, en el resumen, el historial y el detalle de sesión.
  - El resumen muestra «Consolidando — sesión 2 de 4 con 12 en todas las series» bajo Extensión de Tríceps sobre Cabeza, y «Consolidando — sesión 1 de 4 con 12 en todas las series» bajo Remo T Inclinado.
  - En ninguna de las tres pantallas aparecen «Progresión positiva», «Mantenimiento», «Regresión», «Mantener — N de 4 sesiones en el tope», «Suma repeticiones antes de subir peso» ni «Mantener carga».

### QA-22: El aviso en el momento al llegar a 12 repeticiones depende del peso de la serie (límites 7/8/11/12/13)

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** CA-53.14, RN-1, RN-5, RN-12, RN-14
- **Precondiciones:** D1. El par con la racha previa de la fila, construida con 12 en todas las series al peso de la columna «Peso de trabajo anterior». Para la racha 0 con historial, la sesión anterior es P2 14 kg 12-11-10. «Sin historial» significa que es la primera sesión del par.
- **Datos de prueba:**

  | Par | Peso de trabajo anterior | Racha antes de la sesión | Serie registrada | Variante | Aviso esperado |
  |---|---|---|---|---|---|
  | P2 | 14 kg | 0 | Serie 1: 14 kg × 12 | Mismo peso | «12 repeticiones: si todas las series llegan a 12, esta sesión cuenta para subir el peso (1 de 4)» |
  | P2 | 14 kg | 2 | Serie 1: 14 kg × 13 | Mismo peso | «12 repeticiones: si todas las series llegan a 12, esta sesión cuenta para subir el peso (3 de 4)» |
  | P2 | 14 kg | 2 | Serie 1: 14 kg × 11; después serie 2: 14 kg × 12 | Mismo peso | Con la serie 1, ningún aviso de 12. Con la serie 2, el aviso con «(3 de 4)». |
  | P2 | 14 kg | 3 | Serie 1: 14 kg × 12 | Mismo peso | «12 repeticiones: si todas las series llegan a 12, esta sesión cuenta para subir el peso (4 de 4)» |
  | P2 | 14 kg | 2 | Serie 1: 16.5 kg × 12 | Peso mayor (subida) | «12 repeticiones: si todas las series llegan a 12, esta sesión cuenta para subir el peso (1 de 4)» |
  | P2 | 14 kg | 2 | Serie 1: 12 kg × 12 | Peso menor | «12 repeticiones» (sin conteo) |
  | P2 | — (sin historial) | 0 | Serie 1: 14 kg × 12 | Primera sesión del par | «12 repeticiones» (sin conteo) |
  | P2 | 14 kg | 4 (4 de 4 alcanzado) | Serie 1: 14 kg × 12 | Mismo peso dominado | Aviso vigente «Ya toca subir el peso» |
  | P2 | 14 kg | 4 (4 de 4 alcanzado) | Serie 1: 16.5 kg × 12 (acepta la precarga) | Peso mayor (subida) | «12 repeticiones: si todas las series llegan a 12, esta sesión cuenta para subir el peso (1 de 4)» |
  | P2 | 14 kg | 4 (4 de 4 alcanzado) | Serie 1: 12 kg × 12 | Peso menor | «12 repeticiones» (sin conteo) |
  | P8 (2 series) | 40 kg | 4 (4 de 4 alcanzado) | Serie 1: 40 kg × 12 | Mismo peso dominado | Aviso vigente «Ya toca subir el peso» |
  | P8 (2 series) | 40 kg | 4 (4 de 4 alcanzado) | Serie 1: 45 kg × 12 | Peso mayor (subida) | «12 repeticiones: si todas las series llegan a 12, esta sesión cuenta para subir el peso (1 de 4)» |
  | P8 (2 series) | 40 kg | 4 (4 de 4 alcanzado) | Serie 1: 35 kg × 12 | Peso menor | «12 repeticiones» (sin conteo) |
  | P2 | 14 kg | 2 | Serie 1: 14 kg × 8 | Mismo peso | Ningún aviso (ni el de 12 ni el de menos de 8) |
  | P2 | 14 kg | 2 | Serie 1: 14 kg × 7 | Mismo peso | Aviso vigente de menos de 8 repeticiones, sin cambios |
  | P8 (2 series) | 40 kg | 1 | Serie 1: 40 kg × 12 | Mismo peso | «12 repeticiones: si todas las series llegan a 12, esta sesión cuenta para subir el peso (2 de 4)» |
  | P8 (2 series) | 40 kg | 1 | Serie 1: 40 kg × 11; después serie 2: 40 kg × 12 | Mismo peso | Con la serie 1, ningún aviso de 12. Con la serie 2, el aviso con «(2 de 4)». |
  | P8 (2 series) | 40 kg | 1 | Serie 1: 45 kg × 12 | Peso mayor (subida) | «12 repeticiones: si todas las series llegan a 12, esta sesión cuenta para subir el peso (1 de 4)» |
  | P8 (2 series) | 40 kg | 1 | Serie 1: 35 kg × 12 | Peso menor | «12 repeticiones» (sin conteo) |
  | P8 (2 series) | — (sin historial) | 0 | Serie 1: 40 kg × 12 | Primera sesión del par | «12 repeticiones» (sin conteo) |

- **Pasos:**
  1. Construir el historial y la racha de la fila.
  2. Iniciar la sesión, registrar la serie o las series de la fila y observar el aviso en línea del formulario.
- **Resultado esperado:**
  - El aviso es exactamente el de la fila:
    - Con el mismo peso de trabajo de la sesión anterior, n = racha actual del par + 1.
    - Con un peso mayor (subida), n = 1.
    - Con un peso menor o en la primera sesión del par, el aviso dice solo «12 repeticiones», sin conteo.
  - El aviso nunca afirma que la serie ya cuenta para la subida.
  - La racha se cuenta por peso. Con 4 de 4 alcanzado, «Ya toca subir el peso» solo aparece si la serie usa el mismo peso dominado. Con otro peso aplican las variantes anteriores: si es mayor, «(1 de 4)»; si es menor, solo «12 repeticiones».
  - Con menos de 8 repeticiones se mantiene el aviso vigente. Tanto este aviso como «Ya toca subir el peso» siguen igual hasta HU-54 (estado intermedio).

### QA-23: La señal «Bajar peso» del resumen conserva su disparo vigente (mayoría de series por debajo de 8)

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-12, RN-14
- **Precondiciones:** D1.
- **Datos de prueba:**

  | Par | Sesión | Series por debajo de 8 | ¿Señal «Bajar peso»? |
  |---|---|---|---|
  | P6 (3 series) | 45 kg 8-7-6 | 2 de 3 (mayoría) | Sí |
  | P6 (3 series) | 45 kg 8-8-7 | 1 de 3 | No |
  | P8 (2 series) | 40 kg 7-7 | 2 de 2 (mayoría) | Sí |
  | P8 (2 series) | 40 kg 8-7 | 1 de 2 (no es mayoría) | No |

- **Pasos:**
  1. Registrar y cerrar la sesión de la fila.
  2. Revisar el resumen post-sesión.
- **Resultado esperado:**
  - La señal «Bajar peso» aparece solo cuando la mayoría de las series del puesto quedan por debajo de 8, según la tabla.
  - La señal convive con la clasificación nueva del ejercicio, sin «Regresión».

### QA-24: Registrar menos series de las planificadas impide la consolidación y reinicia la racha; la comparación usa solo las posiciones comunes

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** CA-53.15, RN-3, RN-14
- **Precondiciones:** D1. P2 con 3 series planificadas en el puesto; P8 con 2.
- **Datos de prueba:**

  | Par | Sesión anterior | Sesión actual | Posiciones comparadas | Clasificación esperada | Racha |
  |---|---|---|---|---|---|
  | P2 | 14 kg 12-12-12 (Consolidación 2 de 4) | 14 kg 12-12 (solo 2 de 3) | 1 y 2 | Sin avance | 0 |
  | P2 | 14 kg 12-11-10 | 14 kg 12-12 (solo 2 de 3) | 1 y 2 | Progresión (la serie 2 ganó) | 0 |
  | P2 | 14 kg 12-10 (incompleta: 2 de 3) | 14 kg 12-11-8 | 1 y 2 | Progresión (la serie 2 ganó; la posición 3 no se compara) | 0 |
  | P2 | 14 kg 12-12 (incompleta: 2 de 3, racha 0) | 14 kg 12-12-12 | 1 y 2 | Consolidación 1 de 4 (completa sus 3 series planificadas) | 1 |
  | P8 | 40 kg 12-12 (Consolidación 2 de 4) | 40 kg 12 (solo 1 de 2) | 1 | Sin avance | 0 |
  | P8 | 40 kg 11-10 | 40 kg 12 (solo 1 de 2) | 1 | Progresión (la serie 1 ganó) | 0 |
  | P8 | 40 kg 12 (incompleta: 1 de 2, racha 0) | 40 kg 12-12 | 1 | Consolidación 1 de 4 (completa sus 2 series planificadas) | 1 |

- **Pasos:**
  1. Registrar y cerrar la sesión anterior con el número de series de la fila.
  2. Registrar la sesión actual con el número de series de la fila y cerrarla.
  3. Revisar la clasificación en el resumen.
- **Resultado esperado:**
  - Una sesión con menos series registradas que las planificadas nunca es Consolidación, aunque todas sus series registradas lleguen a 12, y la racha vuelve a 0.
  - Una sesión que completa sus series planificadas con 12 o más es Consolidación, aunque la anterior haya tenido otro número de series.
  - Entre Progresión y Sin avance se decide comparando solo las posiciones que ambas sesiones tienen en común, según la tabla.

### QA-25: El mismo par en un puesto de 2 series y otro de 3 suma a una sola racha

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** CA-53.15, RN-3, RN-5, RN-14
- **Precondiciones:** D1. P10 (Press de Banca Plano · Mancuerna) sin historial, registrado en su puesto del jueves (3 series planificadas) y en el del lunes (2 series planificadas).
- **Datos de prueba:**

  | Sesión | Puesto | P10 registrado | Clasificación esperada | Racha |
  |---|---|---|---|---|
  | S0 | Jueves (3 series) | 24 kg 12-11-10 | Primera sesión | 0 |
  | S1 | Lunes (2 series) | 24 kg 12-12 | Consolidación 1 de 4 (sus 2 series en 12) | 1 |
  | S2 | Jueves (3 series) | 24 kg 12-12-12 | Consolidación 2 de 4 (sus 3 series en 12; el cambio de 2 a 3 series no reinicia) | 2 |
  | S3 | Lunes (2 series) | 24 kg 13-12 | Consolidación 3 de 4 | 3 |
  | S4 | Jueves (3 series) | 24 kg 12-12-11 | Sin avance (posiciones 1 y 2 frente a 13-12: ninguna ganó; la serie 3 no llega a 12) | 0 |
  | S5 | Lunes (2 series) | 24 kg 13-12 | Consolidación 1 de 4 (sus 2 series en 12) | 1 |

- **Pasos:**
  1. Registrar y cerrar S0 a S5 en orden.
  2. Revisar la clasificación y el texto de consolidación de cada sesión en el resumen y en el historial de P10.
- **Resultado esperado:**
  - Clasificación y racha según la tabla.
  - Cada sesión consolida si todas **sus** series planificadas llegan a 12. Las sesiones de 2 y de 3 series suman a la misma racha, y el cambio en el número de series no la reinicia.
  - Para decidir entre Progresión y Sin avance, cada sesión se compara con la sesión anterior del par, sea del lunes o del jueves, solo en las posiciones comunes.
  - El resumen de S2 muestra «Consolidando — sesión 2 de 4 con 12 en todas las series».

### QA-26: Los ejercicios sin carga externa siguen las mismas reglas comparando solo repeticiones

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-53.16, RN-1, RN-2
- **Precondiciones:** D1. P7 Dominadas · Barra Fija y Crunch Abdominal · Peso Corporal sin historial.
- **Datos de prueba:**

  | Sesión | Par | Repeticiones | Clasificación esperada |
  |---|---|---|---|
  | S0 | Dominadas · Barra Fija | 8-7-6 | Primera sesión |
  | S1 | Dominadas · Barra Fija | 9-7-6 | Progresión |
  | S2 | Dominadas · Barra Fija | 9-7-6 | Sin avance |
  | S3 | Dominadas · Barra Fija | 12-12-12 | Consolidación 1 de 4 (prevalece sobre Progresión aunque todas las series ganaron) |
  | S4–S6 | Dominadas · Barra Fija | 12-12-12 en cada una | Consolidación 2 de 4 … Consolidación 4 de 4 |
  | — | Crunch Abdominal · Peso Corporal | 12-11-10 → 12-12-10 | Progresión (solo repeticiones, sin peso) |

- **Pasos:**
  1. Registrar y cerrar las sesiones de la tabla.
  2. Revisar el resumen tras cada cierre, en especial tras S6.
- **Resultado esperado:**
  - Clasificaciones según la tabla, decididas solo por las repeticiones.
  - Tras S6 (4 de 4), el resumen mantiene la señal vigente de agregar lastre y no muestra «Subir carga → X kg».
  - Si el par se estanca, se aplica el contador con N = 15. La alerta se verifica en QA-14.

### QA-27: Con «Peso Añadido» el lastre es el peso de trabajo

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** CA-53.16, CA-53.09, RN-2
- **Precondiciones:** D1. Dominadas · Barra Fija con racha **4 de 4** (QA-26, S6). Sin historial de Dominadas · Peso Añadido.
- **Datos de prueba:**

  | Sesión | Par | Series | Clasificación esperada |
  |---|---|---|---|
  | A | Dominadas · Peso Añadido | 5 kg 10-9-8 | Primera sesión (par nuevo) |
  | B | Dominadas · Peso Añadido | 7.5 kg 8-7-7 | Progresión (sube el lastre) |
  | C | Dominadas · Peso Añadido | 5 kg 10-9-8 | Peso ajustado (baja el lastre) |
  | D | Dominadas · Barra Fija | 12-12-12 | Consolidación 4 de 4 |

- **Pasos:**
  1. Registrar y cerrar las sesiones A a D en orden.
  2. Revisar la clasificación de cada una.
- **Resultado esperado:**
  - Clasificaciones según la tabla: subir el lastre es Progresión y bajarlo es Peso ajustado.
  - Registrar con Peso Añadido no reinicia la racha del par con Barra Fija: en D sigue en 4 de 4.

### QA-28: Los isométricos y los ejercicios al fallo técnico conservan su lectura vigente

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** CA-53.17, RN-1
- **Precondiciones:** D1, D4.
- **Datos de prueba:**

  | Ejercicio | Sesión anterior | Sesión actual |
  |---|---|---|
  | Plancha (isométrico) | 30-30-30 s | 35-30-30 s |
  | Flexiones (al fallo técnico) | 15-12-10 | 15-12-12 |

- **Pasos:**
  1. Registrar y cerrar las dos sesiones de cada ejercicio. En la sesión actual, registrar alguna serie de 12 o más.
  2. Revisar el aviso en el momento, el resumen y el historial.
- **Resultado esperado:**
  - Ninguno de los dos muestra «Progresión», «Consolidación n de 4», «Peso ajustado», «Sin avance» ni «Primera sesión». Conservan sus clasificaciones vigentes; en Plancha, una de «Progresando / Manteniendo / Regresando».
  - No se les aplican el rango 8–12 ni la racha de consolidación: no aparecen el aviso «12 repeticiones: si todas las series llegan a 12…» ni el texto «Consolidando — sesión n de 4…».
  - Sus alertas siguen como hoy.

### QA-29: El RIR no cambia la clasificación, y su alerta sigue como hoy

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** CA-53.18, RN-10, RN-14
- **Precondiciones:** D1. Escala de RIR vigente de 0 a 2.
- **Datos de prueba:**

  | Par | Sesión anterior | Sesión actual | Variación del RIR medio | Clasificación esperada |
  |---|---|---|---|---|
  | P1 | 20 kg 12-11-10, RIR 0-0-0 | 20 kg 12-11-10, RIR 2-2-1 | +1.67 | Sin avance (antes «Regresión») |
  | P1 | 20 kg 12-11-10, RIR 2-2-2 | 20 kg 12-12-10, RIR 0-0-0 | −2 | Progresión |
  | P1 | 20 kg 12-12-12, RIR 0-0-0 (Consolidación 1 de 4) | 20 kg 12-12-12, RIR 2-2-2 | +2 | Consolidación 2 de 4 |
  | P8 | 40 kg 12-10, RIR 0-0 | 40 kg 12-10, RIR 2-2 | +2 | Sin avance |

- **Pasos:**
  1. Registrar y cerrar las dos sesiones de la fila con el RIR indicado.
  2. Revisar la clasificación en el resumen.
  3. Revisar las alertas de RIR fuera de rango y el análisis de causas.
- **Resultado esperado:**
  - La clasificación es la de la tabla: la misma que se obtendría sin registrar RIR.
  - Ninguna fila muestra «Regresión».
  - La alerta de RIR fuera de rango y el análisis de causas se comportan como hoy cuando se cumplen sus condiciones vigentes.

### QA-30: La documentación describe la lectura única de la sesión y las pruebas siguen en verde

- **Tipo:** Positivo
- **Prioridad:** Baja
- **Cubre:** CA-53.19
- **Pasos:**
  1. Revisar `domain_and_state_model.md`, `interfaces_contract.md` y `requirements_specification.md`.
  2. Revisar `architecture_blueprint.md` y `system_definition_document.md`.
  3. Ejecutar la suite de pruebas del proyecto.
- **Resultado esperado:**
  - Los tres primeros documentos describen la lectura única de la sesión:
    - el peso de trabajo;
    - las cinco clasificaciones;
    - la racha estricta, con todas las series planificadas registradas con el peso de trabajo, en puestos de 2 y de 3 series, sin reinicio por cambio en el número de series;
    - el contador de estancamiento;
    - las acciones de la alerta de estancamiento;
    - la definición de sesión con avance para la progresión lenta, la caída de volumen y Métricas.
  - Ninguno describe ya la clasificación de HU-10 (positiva, mantenimiento, regresión por peso medio, repeticiones totales o RIR) ni la lectura por mayoría de HU-46.
  - `architecture_blueprint.md` y `system_definition_document.md` ya no describen la lectura por mayoría estricta ni las acciones correctivas escalonadas de meseta.
  - Las pruebas de clasificación, racha y alertas incluyen los ejemplos de esta historia: 12-11-10 → 12-12-9, 12-10 → 12-11, 12-12-11 y 12-11 no consolidan, 11-9-8, bajada de 20 a 17.5 kg, subida de 20 a 22.5 kg con 9-8-8. Toda la suite pasa.

---

**Total de casos:** 30
