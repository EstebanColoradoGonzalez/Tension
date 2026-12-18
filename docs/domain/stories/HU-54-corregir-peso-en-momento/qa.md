# Casos de Prueba — Historia #54: Corregir el peso en el momento

**Historia:** [historia.md](./historia.md) | **Autor:** esteban.colorado | **Fecha:** 2026-12-17

## Alcance de las Pruebas

Se prueba la indicación de subida sin número y su persistencia, la ausencia de cualquier peso o incremento numérico sugerido (resumen, sesión activa, preview, formulario de serie y alertas), las dos restricciones al guardar una serie (subida obligatoria en la primera serie y bajada obligatoria en la segunda), el aviso inmediato de peso excesivo solo por la primera serie, la clasificación Peso ajustado sin señal «Bajar peso», la precarga del último peso registrado y su coherencia con la lista y el preview, el aviso de tope sin número, la comparación en kg o lb, la corrección de la última serie (HU-47), los casos de peso corporal (sin lastre, Máquina de Dominadas Asistidas, con «Peso Añadido» y sin admitir «Peso Añadido»), el cambio de implemento, la subida que resulta excesiva, la exclusión de isométricos y "al fallo técnico", y la actualización de la documentación. Cada regla se verifica en puestos de 3 series y de 2 series (RN-12). Todo sobre una instalación fresca (RN-11).

Fuera de alcance: la lectura de sesión y la racha de consolidación de `HU-53` en sí mismas (solo se verifica lo que esta historia les cambia), la eliminación de la descarga de `HU-51`, el catálogo de máquinas de `HU-52`, la conversión kg/lb de HU-30 y el cálculo de carga real de peso corporal de HU-49 (solo se verifica que las reglas comparan la carga real y que los mensajes usan la unidad configurada), la validación vigente de lastre mayor que 0 (solo se verifica que sigue impidiendo guardar), y la mecánica general de corrección de HU-47.

## Precondiciones y Datos Base

- **D1 — Instalación fresca:** aplicación recién instalada (beta, sin migración de historial), con `HU-51`, `HU-52` y `HU-53` implementadas y el plan por defecto vigente (HU-50). Unidad de captura configurada: kg, salvo que el caso indique lb. Todo historial de los datos siguientes se construye registrando sesiones reales sobre esta instalación.
- **D2 — Puesto de 3 series con subida pendiente:** *Extensión de Tríceps sobre Cabeza* · Mancuerna (rutina del jueves, 3 series, rango 8–12). Admite Mancuerna, Barra y Polea; sin historial con Polea ni Barra. Historial con Mancuerna: 4 sesiones consecutivas de consolidación con 20 kg (12 · 12 · 12). Estado: indicación de subir pendiente, peso dominado 20 kg.
- **D3 — Puesto de 2 series con subida pendiente:** *Sentadilla Hack* · Máquina (rutina del miércoles, puesto dual con *Prensa Inclinada*, 2 series, rango 8–12). Historial: 4 sesiones consecutivas de consolidación con 70 kg (12 · 12). Estado: indicación de subir pendiente, peso dominado 70 kg.
- **D4 — Puesto de 3 series sin indicación pendiente:** *Press de Banca Plano* · Mancuerna (rutina del jueves, 3 series, rango 8–12). Última sesión: 22.5 kg con 10 · 9 · 9. Historial con Barra: última sesión 40 kg con 10 · 10 · 9.
- **D5 — Puesto de 2 series sin indicación pendiente:** *Peso Muerto Rumano* · Barra (rutina del sábado, 2 series, rango 8–12). Última sesión: 60 kg con 10 · 9.
- **D6 — Peso corporal:** *Dominadas* (rutina del martes, alternativa del puesto dual *Jalón al Pecho* / *Dominadas*, 3 series). Admite Barra Fija, Máquina de Dominadas Asistidas (HU-52) y «Peso Añadido». Con Barra Fija y con la Máquina de Dominadas Asistidas no se captura carga; con «Peso Añadido» se captura el lastre.
- **D7 — Ejercicio sin historial:** *Sentadilla Squat* · Máquina (fuera del plan; se añade a una sesión de Pierna del miércoles). Nunca registrado.
- **D8 — Ejercicio en lb:** *Face Pull* · Polea (rutina del viernes, puesto dual con *Vuelos Posteriores*, 3 series, rango 8–12), con unidad de captura configurada en lb.
- **D9 — Ejercicios creados para la prueba:** creados desde Crear ejercicio como precondición:
  - *Fondos en Paralelas*: peso corporal, implemento Paralelas/Dip Station, **no** admite «Peso Añadido», rango 8–12, 3 series.
  - *Plancha*: isométrico (rango 30–45 s), peso corporal.
  - *Flexiones*: "al fallo técnico", peso corporal.
- **Conversión de referencia (HU-30):** la carga en lb se convierte a kg con 2 decimales (1 lb = 0.45359237 kg); un peso en kg se muestra en lb con 1 decimal. Ej.: 45 lb = 20.41 kg; 20 kg = 44.1 lb.
- **Mensajes de referencia (definidos en la historia):**
  - M1 — Peso excesivo: "No llegaste a 8 repeticiones: este peso es demasiado alto. Baja el peso para la siguiente serie"
  - M2 — Bloqueo de la segunda serie: "Baja el peso: en la primera serie no llegaste a 8 repeticiones con X kg"
  - M3 — Bloqueo de subida: "Ya dominaste X kg: sube el peso para registrar esta serie"
  - M4 — Bloqueo de subida en peso corporal: "Ya dominas tu peso corporal: agrega lastre con «Peso Añadido» para registrar esta serie"
  - M5 — Indicación de subida: "Es momento de subir el peso — tú eliges cuánto"
  - M6 — Indicación de lastre: "Es momento de agregar lastre — tú eliges cuánto"

## Matriz de Cobertura

| Criterio / Regla | Casos |
|---|---|
| CA-54.01 — Indicación de subir el peso, sin valor numérico | QA-01, QA-02 |
| CA-54.02 — Ningún peso numérico sugerido en toda la aplicación | QA-03, QA-04 |
| CA-54.03 — Subida obligatoria en la primera serie | QA-05, QA-06 |
| CA-54.04 — Peso excesivo en la primera serie: aviso inmediato | QA-07 |
| CA-54.05 — Bajada obligatoria en la segunda serie | QA-08, QA-09, QA-10 |
| CA-54.06 — La corrección en el momento reemplaza la señal del resumen | QA-10, QA-12, QA-13 |
| CA-54.07 — Peso precargado coherente | QA-10, QA-14 |
| CA-54.08 — La regla del peso excesivo aplica solo a la primera serie | QA-09, QA-11 |
| CA-54.09 — Aviso de tope sin número | QA-15 |
| CA-54.10 — Comparación de pesos en kg o lb | QA-16 |
| CA-54.11 — Corregir una serie respeta las mismas reglas | QA-17, QA-18, QA-19 |
| CA-54.12 — Peso corporal sin lastre | QA-20, QA-21, QA-22 |
| CA-54.13 — Peso corporal con lastre | QA-21, QA-23 |
| CA-54.14 — Cambiar de implemento libera las restricciones | QA-21, QA-24, QA-25 |
| CA-54.15 — Subida que resulta excesiva | QA-26 |
| CA-54.16 — Ejercicios fuera del rango 8–12 | QA-27 |
| CA-54.17 — Documentación y pruebas actualizadas | QA-28 |
| RN-1 — Sin incrementos numéricos | QA-01, QA-03, QA-04 |
| RN-2 — Indicación pendiente | QA-01, QA-02 |
| RN-3 — Subida obligatoria | QA-05, QA-06 |
| RN-4 — Peso excesivo | QA-07, QA-08, QA-09, QA-10, QA-11 |
| RN-5 — Peso corporal | QA-20, QA-21, QA-22, QA-23 |
| RN-6 — Precarga | QA-06, QA-09, QA-10, QA-14 |
| RN-7 — Ajustar en el momento no castiga | QA-10, QA-12, QA-13, QA-26 |
| RN-8 — Corregir no evade las reglas | QA-17, QA-18, QA-19 |
| RN-9 — Cada implemento, sus reglas | QA-14, QA-24, QA-25 |
| RN-10 — Unidad indiferente | QA-16 |
| RN-11 — Instalación fresca | QA-01 a QA-27 (precondición D1) |
| RN-12 — Puestos de 2 o 3 series | QA-01, QA-05, QA-06, QA-07, QA-08, QA-10, QA-11, QA-15, QA-17 |

---

## Casos de Prueba

### QA-01: Tras 4 sesiones de consolidación se indica subir el peso sin ningún número

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-54.01, RN-1, RN-2, RN-11, RN-12
- **Precondiciones:** D1.
- **Datos de prueba:**

  | Ejercicio · Implemento | Series del puesto | Historial previo | Cuarta sesión de consolidación |
  |---|---|---|---|
  | *Extensión de Tríceps sobre Cabeza* · Mancuerna | 3 | 3 de 4 con 20 kg | 20 kg × 12, 20 kg × 12, 20 kg × 12 |
  | *Sentadilla Hack* · Máquina | 2 | 3 de 4 con 70 kg | 70 kg × 12, 70 kg × 12 |

- **Pasos:**
  1. Registrar la cuarta sesión de consolidación de la fila y cerrar la sesión.
  2. Consultar el resumen post-sesión.
  3. Abrir el preview de la siguiente sesión de esa rutina.
  4. Iniciar esa sesión y consultar la lista de ejercicios.
- **Resultado esperado:**
  - En el resumen, en el preview y en la lista, el ejercicio muestra M5: "Es momento de subir el peso — tú eliges cuánto".
  - En ninguna de las tres pantallas aparece "Subir carga → X kg", "X kg ▲ subida" ni ningún otro peso sugerido o incremento (ni 22.5 kg ni 75 kg).
  - La lista y el preview muestran como peso del ejercicio el último registrado (20 kg / 70 kg).

### QA-02: La indicación de subir queda pendiente hasta que se cumple

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-54.01, RN-2
- **Precondiciones:** D1, D2.
- **Pasos:**
  1. Iniciar la sesión del jueves, no registrar *Extensión de Tríceps sobre Cabeza* y cerrar la sesión.
  2. Cerrar y volver a abrir la aplicación.
  3. Abrir el preview de la siguiente sesión del jueves e iniciarla.
- **Resultado esperado:**
  - La indicación M5 sigue visible para *Extensión de Tríceps sobre Cabeza* · Mancuerna en el preview y en la lista de la nueva sesión.
  - La indicación no se retira por sesiones intermedias: solo desaparece al cumplirse (QA-06).

### QA-03: Ninguna pantalla sugiere ni precarga un peso mayor que el último registrado

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** CA-54.02, RN-1
- **Precondiciones:** D1.
- **Datos de prueba:**

  | Ejercicio · Implemento | Historial | Antes (HU-46) | Esperado ahora |
  |---|---|---|---|
  | *Extensión de Tríceps sobre Cabeza* · Mancuerna (tren superior) | D2: 4 de 4 con 20 kg | Proponía 22.5 kg (+2.5) | Precarga 20 kg, sin número sugerido |
  | *Sentadilla Hack* · Máquina (tren inferior) | D3: 4 de 4 con 70 kg | Proponía 75 kg (+5) | Precarga 70 kg, sin número sugerido |

- **Pasos:**
  1. Para cada fila, consultar el resumen post-sesión de la cuarta sesión de consolidación.
  2. Abrir el preview y la lista de la sesión siguiente que contiene el ejercicio.
  3. Abrir el formulario de la primera serie del ejercicio.
  4. Revisar los avisos en línea del formulario y el detalle de las alertas activas.
- **Resultado esperado:**
  - El formulario de la primera serie precarga exactamente el último peso registrado (20 kg / 70 kg), nunca 22.5 kg ni 75 kg.
  - Ningún texto del resumen, la sesión activa, el preview, el formulario ni las alertas contiene un peso sugerido ni un incremento ("+2.5 kg", "+5 kg", "sube 2.5 kg", "→ 22.5 kg", "▲ subida").

### QA-04: Las acciones de la alerta de progresión lenta no llevan número

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** CA-54.02, RN-1
- **Precondiciones:** D1. Existe una alerta de progresión lenta activa para cada ejercicio de la tabla.
- **Datos de prueba:**

  | Ejercicio · Implemento | ¿Carga externa? | ¿Puesto con alternativa? | Acciones esperadas |
  |---|---|---|---|
  | *Face Pull* · Polea | Sí | Sí (*Vuelos Posteriores*) | 1, 2 y 3 |
  | *Elevación Lateral* · Mancuerna | Sí | No | 1 y 2 |
  | *Dominadas* · Barra Fija | No | Sí (*Jalón al Pecho*) | 1 y 3 |

- **Pasos:**
  1. Abrir el detalle de la alerta de progresión lenta de cada ejercicio de la tabla.
- **Resultado esperado:**
  - Las acciones mostradas son exactamente las de la columna "Acciones esperadas", con estos textos:
    1. "Revisar descanso, técnica y esfuerzo (RIR) en las series."
    2. "Bajar el peso un escalón y volver a construir de 8 a 12 repeticiones."
    3. "Cambiar a la alternativa del puesto, si el puesto tiene una."
  - En ninguna alerta aparece "Prueba subir 2.5 kg" ni otro peso o incremento.

### QA-05: La primera serie no se guarda con un peso igual o menor que el dominado

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** CA-54.03, RN-3, RN-12
- **Precondiciones:** D1.
- **Datos de prueba:**

  | Ejercicio · Implemento (puesto) | Dominado | Peso digitado (serie 1) | Mensaje esperado |
  |---|---|---|---|
  | *Extensión de Tríceps sobre Cabeza* · Mancuerna (D2, 3 series) | 20 kg | 20 kg × 12 (igual, límite) | "Ya dominaste 20 kg: sube el peso para registrar esta serie" |
  | *Extensión de Tríceps sobre Cabeza* · Mancuerna (D2, 3 series) | 20 kg | 17.5 kg × 12 (menor) | "Ya dominaste 20 kg: sube el peso para registrar esta serie" |
  | *Sentadilla Hack* · Máquina (D3, 2 series) | 70 kg | 70 kg × 12 (igual, límite) | "Ya dominaste 70 kg: sube el peso para registrar esta serie" |
  | *Sentadilla Hack* · Máquina (D3, 2 series) | 70 kg | 65 kg × 12 (menor) | "Ya dominaste 70 kg: sube el peso para registrar esta serie" |

- **Pasos:**
  1. Iniciar la sesión de la rutina y abrir el formulario de la primera serie del ejercicio con su implemento.
  2. Digitar el peso y las repeticiones de la fila y pulsar el botón Guardar.
- **Resultado esperado:**
  - La serie **no** se guarda; la lista de series sigue vacía.
  - Junto al campo de peso aparece el mensaje de la fila.
  - El botón Guardar sigue visible y el campo de peso conserva el valor digitado para corregirlo.
  - La indicación M5 sigue pendiente.

### QA-06: La primera serie con un peso mayor se guarda, cumple la indicación y libera las series siguientes

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-54.03, RN-3, RN-6, RN-12
- **Precondiciones:** D1.
- **Datos de prueba:**

  | Ejercicio · Implemento (puesto) | Serie 1 | Series siguientes | Nota |
  |---|---|---|---|
  | *Extensión de Tríceps sobre Cabeza* · Mancuerna (D2, 3 series) | 22.5 kg × 10 | S2: 20 kg × 10; S3: 20 kg × 9 | Salto de mancuerna habitual |
  | *Extensión de Tríceps sobre Cabeza* · Mancuerna (D2, 3 series) | 21 kg × 10 | S2: 20 kg × 10; S3: 20 kg × 9 | Salto mínimo de su implemento, justo por encima del dominado |
  | *Sentadilla Hack* · Máquina (D3, 2 series) | 75 kg × 10 | S2: 70 kg × 10 | Máquina al tope de su pila (70 kg) con un disco de 5 kg encima |
  | *Sentadilla Hack* · Máquina (D3, 2 series) | 72.5 kg × 10 | S2: 72.5 kg × 9 | Salto pequeño |

- **Pasos:**
  1. Guardar la primera serie de la fila.
  2. Revisar la lista de ejercicios y el preview.
  3. Abrir el formulario de la segunda serie, observar el peso precargado y guardarla con los valores de la fila.
  4. Si el puesto tiene 3 series, abrir el formulario de la tercera, observar el peso precargado y guardarla.
- **Resultado esperado:**
  - La primera serie se registra con el peso de la fila, sin mensaje de bloqueo.
  - La indicación M5 desaparece de la lista y del preview (cumplida).
  - El formulario de la segunda serie precarga el peso de la primera (22.5 kg / 21 kg / 75 kg / 72.5 kg).
  - La segunda serie se guarda sin M3 aunque su peso sea igual al dominado.
  - En los puestos de 3 series, la tercera precarga el último peso registrado (20 kg) y se guarda sin restricción.

### QA-07: Una primera serie con menos de 8 repeticiones se guarda y avisa en el momento

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-54.04, RN-4, RN-12
- **Precondiciones:** D1.
- **Datos de prueba:**

  | Contexto de la sesión | Ejercicio · Implemento (puesto) | Serie 1 |
  |---|---|---|
  | Primera vez que se registra el ejercicio | *Sentadilla Squat* · Máquina (D7) | 50 kg × 7 (límite) |
  | Primera sesión tras una subida | *Extensión de Tríceps sobre Cabeza* · Mancuerna (D2, sube a 22.5 kg, 3 series) | 22.5 kg × 7 |
  | Sesión cualquiera | *Press de Banca Plano* · Mancuerna (D4, 3 series) | 25 kg × 7 |
  | Sesión cualquiera | *Press de Banca Plano* · Mancuerna (D4, 3 series) | 25 kg × 4 |
  | Sesión cualquiera | *Peso Muerto Rumano* · Barra (D5, 2 series) | 65 kg × 7 |

- **Pasos:**
  1. Guardar la primera serie de la fila.
  2. Observar la pantalla tras guardar.
- **Resultado esperado:**
  - La serie se guarda y aparece en la lista de series con su peso y repeticiones.
  - El sistema muestra en ese momento M1: "No llegaste a 8 repeticiones: este peso es demasiado alto. Baja el peso para la siguiente serie".
  - El formulario de la segunda serie se abre con M1 visible y con el peso de la primera serie precargado (50 kg / 22.5 kg / 25 kg / 25 kg / 65 kg), listo para bajarlo.

### QA-08: La segunda serie no se guarda con un peso igual o mayor que el de la primera

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** CA-54.05, RN-4, RN-12
- **Precondiciones:** D1.
- **Datos de prueba:**

  | Ejercicio · Implemento (puesto) | Serie 1 guardada | Serie 2 digitada | Mensaje esperado |
  |---|---|---|---|
  | *Press de Banca Plano* · Mancuerna (D4, 3 series) | 25 kg × 7 | 25 kg × 8 (igual, límite) | "Baja el peso: en la primera serie no llegaste a 8 repeticiones con 25 kg" |
  | *Press de Banca Plano* · Mancuerna (D4, 3 series) | 25 kg × 7 | 27.5 kg × 8 (mayor) | "Baja el peso: en la primera serie no llegaste a 8 repeticiones con 25 kg" |
  | *Peso Muerto Rumano* · Barra (D5, 2 series) | 65 kg × 7 | 65 kg × 8 (igual, límite) | "Baja el peso: en la primera serie no llegaste a 8 repeticiones con 65 kg" |
  | *Peso Muerto Rumano* · Barra (D5, 2 series) | 65 kg × 7 | 70 kg × 8 (mayor) | "Baja el peso: en la primera serie no llegaste a 8 repeticiones con 65 kg" |

- **Pasos:**
  1. En el formulario de la segunda serie, digitar el peso y las repeticiones de la fila.
  2. Pulsar el botón Guardar.
- **Resultado esperado:**
  - La serie **no** se guarda; la lista sigue mostrando solo la primera serie.
  - Junto al campo de peso aparece el mensaje de la fila.
  - El botón Guardar sigue visible y el campo de peso conserva el valor digitado.

### QA-09: En un puesto de 3 series, la segunda serie con un peso menor se guarda y la tercera queda libre

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** CA-54.05, CA-54.08, RN-4, RN-6
- **Precondiciones:** D1, D4. Primera serie de *Press de Banca Plano* · Mancuerna guardada con 25 kg × 7.
- **Datos de prueba:**

  | Serie 2 | Serie 3 | Nota |
  |---|---|---|
  | 22.5 kg × 9 | 22.5 kg × 8 | Bajada habitual |
  | 24 kg × 6 | 24 kg × 5 | Bajada mínima; la segunda también queda por debajo de 8 |
  | 22.5 kg × 7 | 25 kg × 6 | La tercera vuelve al peso de la primera |

- **Pasos:**
  1. Guardar la segunda serie de la fila.
  2. Abrir el formulario de la tercera serie y observar el peso precargado.
  3. Guardar la tercera serie de la fila.
- **Resultado esperado:**
  - La segunda serie se registra sin mensaje de bloqueo.
  - La tercera serie se abre con el peso de la segunda precargado (22.5 kg / 24 kg / 22.5 kg).
  - La tercera serie se guarda en todas las filas, sin bloqueo ni aviso de bajar el peso, aunque la segunda haya quedado por debajo de 8.

### QA-10: En un puesto de 2 series, el peso bajado en la segunda serie es la base de la próxima sesión

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** CA-54.05, CA-54.06, CA-54.07, RN-4, RN-6, RN-7, RN-12
- **Precondiciones:** D1, D5 (última sesión 60 kg con 10 · 9).
- **Pasos:**
  1. En la sesión del sábado, guardar la primera serie de *Peso Muerto Rumano* · Barra con 65 kg × 7.
  2. Guardar la segunda serie con 60 kg × 9.
  3. Cerrar la sesión y consultar el resumen.
  4. Abrir el preview de la siguiente sesión del sábado, iniciarla, consultar la lista de ejercicios y abrir el formulario de la primera serie de *Peso Muerto Rumano* con Barra.
- **Resultado esperado:**
  - Paso 2: la segunda serie (la última del puesto) se registra sin bloqueo y el puesto queda completo.
  - Paso 3: el resumen clasifica el ejercicio como Peso ajustado, sin la señal "Bajar peso / Tú eliges cuánto", aunque el peso de trabajo no es menor que el de la sesión anterior.
  - Paso 4: el preview, la lista y el formulario de la primera serie muestran 60 kg, el peso bajado en la segunda serie.

### QA-11: Si la primera serie llega a 8 o más, las series siguientes con menos de 8 no avisan ni bloquean

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** CA-54.08, RN-4, RN-12
- **Precondiciones:** D1.
- **Datos de prueba:**

  | Ejercicio · Implemento (puesto) | Serie 1 | Serie 2 | Serie 3 | Nota |
  |---|---|---|---|---|
  | *Press de Banca Plano* · Mancuerna (D4, 3 series) | 25 kg × 8 | 25 kg × 7 | 25 kg × 6 | Primera serie en el límite (8) |
  | *Press de Banca Plano* · Mancuerna (D4, 3 series) | 25 kg × 9 | 25 kg × 7 | 25 kg × 6 | Ejemplo de la historia (9-7-6) |
  | *Press de Banca Plano* · Mancuerna (D4, 3 series) | 25 kg × 12 | 27.5 kg × 6 | 27.5 kg × 5 | Sube el peso en la serie 2 tras una primera serie en el tope |
  | *Peso Muerto Rumano* · Barra (D5, 2 series) | 65 kg × 8 | 65 kg × 6 | — | Puesto de 2 series |

- **Pasos:**
  1. Registrar las series de la fila.
- **Resultado esperado:**
  - Todas las series se guardan.
  - No aparece M1 ni ningún otro aviso de bajar el peso en ninguna serie (desaparece el aviso vigente que salía en cualquier serie con menos de 8).
  - Ninguna serie muestra M2 ni queda bloqueada.

### QA-12: Tras bajar el peso en la segunda serie, el resumen muestra Peso ajustado y la racha arranca de cero

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-54.06, RN-7
- **Precondiciones:** D1, D4 (última sesión 22.5 kg con 10 · 9 · 9).
- **Pasos:**
  1. Registrar *Press de Banca Plano* · Mancuerna con 25 kg × 7, 22.5 kg × 9 y 22.5 kg × 8, y cerrar la sesión.
  2. Consultar el resumen post-sesión y las alertas.
  3. En la siguiente sesión, registrar 22.5 kg × 12, 22.5 kg × 12, 22.5 kg × 12, cerrar y consultar el resumen.
- **Resultado esperado:**
  - El resumen del paso 2 **no** muestra la señal "Bajar peso / Tú eliges cuánto".
  - El ejercicio se clasifica como **Peso ajustado**, aunque su peso de trabajo no es menor que el de la sesión anterior (22.5 kg), sin compararlo con ella.
  - No se genera alerta de regresión, estancamiento, progresión lenta ni caída de volumen por esta sesión.
  - La siguiente sesión precarga 22.5 kg (último peso registrado).
  - En el resumen del paso 3 la racha arranca de cero con 22.5 kg: la lectura es Consolidación 1 de 4.

### QA-13: Una bajada en la primera vez que se registra el ejercicio se rotula Primera sesión

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** CA-54.06, RN-7
- **Precondiciones:** D1, D7.
- **Pasos:**
  1. Añadir *Sentadilla Squat* a la sesión del miércoles y registrar con Máquina 50 kg × 6, 45 kg × 9 y 45 kg × 9.
  2. Cerrar la sesión y consultar el resumen.
- **Resultado esperado:**
  - El ejercicio se rotula **Primera sesión** (precede a Peso ajustado), neutra: sin comparación ni alerta.
  - No aparece la señal "Bajar peso / Tú eliges cuánto".

### QA-14: El peso precargado, la lista y el preview muestran siempre el último peso registrado

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-54.07, RN-6, RN-9
- **Precondiciones:** D1, D4.
- **Datos de prueba:**

  | Situación | Series registradas | Formulario que se abre | Peso esperado (formulario, lista y preview) |
  |---|---|---|---|
  | Dentro de la sesión | *Press de Banca Plano* · Mancuerna: 25 kg × 10 | Serie 2 | 25 kg |
  | Sesión siguiente | *Press de Banca Plano* · Mancuerna: 25 kg × 10, 25 kg × 9, 22.5 kg × 10 | Serie 1 de la próxima sesión | 22.5 kg |
  | Otro implemento del mismo ejercicio | *Press de Banca Plano* · Barra (40 kg) tras registrar Mancuerna 22.5 kg | Serie 1 con Barra | 40 kg |

- **Pasos:**
  1. Registrar las series de la fila (y cerrar la sesión cuando la fila habla de la próxima sesión).
  2. Abrir el formulario indicado.
  3. Consultar la lista de ejercicios de la sesión y el preview.
- **Resultado esperado:**
  - El formulario precarga el peso de la columna "Peso esperado".
  - La lista de ejercicios y el preview muestran ese mismo peso, nunca uno distinto.

### QA-15: El aviso de tope que completa la cuarta consolidación no lleva número

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** CA-54.09, RN-12
- **Precondiciones:** D1. *Extensión de Tríceps sobre Cabeza* · Mancuerna con 3 de 4 sesiones de consolidación con 18 kg. *Peso Muerto Rumano* · Barra con 3 de 4 sesiones de consolidación con 60 kg (12 · 12).
- **Datos de prueba:**

  | Ejercicio (puesto) | Series previas | Última serie del puesto | Nota |
  |---|---|---|---|
  | *Extensión de Tríceps sobre Cabeza* (3 series) | 18 kg × 12, 18 kg × 12 | S3: 18 kg × 12 | Completa la cuarta consolidación |
  | *Extensión de Tríceps sobre Cabeza* (3 series) | 18 kg × 12, 18 kg × 13 | S3: 18 kg × 11 | La última serie no llega a 12 |
  | *Peso Muerto Rumano* (2 series) | 60 kg × 12 | S2: 60 kg × 12 | Completa la cuarta consolidación en la segunda serie |

- **Pasos:**
  1. Guardar las series previas de la fila y observar el aviso tras cada una.
  2. Guardar la última serie del puesto y observar el aviso.
- **Resultado esperado:**
  - Tras las series previas con 12 o más se mantiene el aviso de `HU-53` para series que todavía no completan la sesión.
  - Filas 1 y 3: tras la última serie del puesto el aviso dice "Es momento de subir el peso — tú eliges cuánto", en lugar del aviso "(4 de 4)" de `HU-53`.
  - Fila 2: tras la última serie no aparece el aviso de tope.
  - En ninguna fila aparece "Ya toca subir el peso" ni un peso o incremento.

### QA-16: Las restricciones comparan la carga real en kg o lb y el mensaje usa la unidad configurada

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** CA-54.10, RN-10
- **Precondiciones:** D1.
- **Datos de prueba:**

  | Regla | Referencia | Unidad configurada y serie digitada | Carga real | Resultado |
  |---|---|---|---|---|
  | Subida (D2) | Dominado 20 kg | lb · Serie 1: 44 lb | 19.96 kg | Bloqueada: "Ya dominaste 44.1 lb: sube el peso para registrar esta serie" |
  | Subida (D2) | Dominado 20 kg | lb · Serie 1: 45 lb | 20.41 kg | Se guarda; indicación cumplida |
  | Bajada (D4) | Serie 1: 25 kg × 7 | lb · Serie 2: 56 lb | 25.40 kg | Bloqueada: "Baja el peso: en la primera serie no llegaste a 8 repeticiones con 55.1 lb" |
  | Bajada (D4) | Serie 1: 25 kg × 7 | lb · Serie 2: 55 lb | 24.95 kg | Se guarda |
  | Subida (D8) | Dominado 60 lb (4 de 4) | lb · Serie 1: 60 lb | 27.22 kg | Bloqueada: "Ya dominaste 60 lb: sube el peso para registrar esta serie" |
  | Subida (D8) | Dominado 60 lb (4 de 4) | lb · Serie 1: 70 lb | 31.75 kg | Se guarda; indicación cumplida |
  | Bajada (D8) | Serie 1: 50 lb × 7 | lb · Serie 2: 50 lb | 22.68 kg | Bloqueada: "Baja el peso: en la primera serie no llegaste a 8 repeticiones con 50 lb" |
  | Bajada (D8) | Serie 1: 50 lb × 7 | lb · Serie 2: 40 lb | 18.14 kg | Se guarda |

- **Pasos:**
  1. Preparar la referencia de la fila (peso dominado o primera serie).
  2. Configurar la unidad de captura de la fila, digitar el peso y pulsar Guardar.
- **Resultado esperado:**
  - Cada fila produce el resultado de la columna "Resultado": la comparación usa la carga real, sea cual sea la unidad en que se capturó cada peso.
  - Los mensajes de bloqueo muestran el peso en la unidad de captura configurada, con la regla de redondeo vigente de HU-30 (20 kg → "44.1 lb"; 25 kg → "55.1 lb").

### QA-17: Corregir la última serie aplica las mismas restricciones de peso

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** CA-54.11, RN-8, RN-12
- **Precondiciones:** D1.
- **Datos de prueba:**

  | Situación | Serie a corregir (última registrada) | Corrección rechazada | Mensaje | Corrección aceptada |
  |---|---|---|---|---|
  | Primera serie con la subida pendiente (D2, 3 series) | S1: 22.5 kg × 10 | 20 kg × 10 | "Ya dominaste 20 kg: sube el peso para registrar esta serie" | 21 kg × 10 |
  | Segunda serie tras una primera por debajo de 8 (D4, 3 series) | S2: 22.5 kg × 9 (S1: 25 kg × 7) | 25 kg × 9 | "Baja el peso: en la primera serie no llegaste a 8 repeticiones con 25 kg" | 24 kg × 9 |
  | Segunda serie tras una primera por debajo de 8 (D5, 2 series) | S2: 60 kg × 9 (S1: 65 kg × 7) | 67.5 kg × 9 | "Baja el peso: en la primera serie no llegaste a 8 repeticiones con 65 kg" | 62.5 kg × 9 |

- **Pasos:**
  1. Abrir la corrección de la última serie registrada (HU-47).
  2. Aplicar la corrección rechazada y guardar.
  3. Aplicar la corrección aceptada y guardar.
- **Resultado esperado:**
  - Paso 2: la corrección no se guarda; la serie conserva sus valores originales y el mensaje de la fila aparece junto al campo de peso, que conserva lo digitado.
  - Paso 3: la corrección se guarda y la serie muestra los nuevos valores.

### QA-18: Corregir la primera serie a 8 o más repeticiones retira el aviso y el bloqueo de la segunda

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** CA-54.11, RN-8
- **Precondiciones:** D1, D4. Primera serie de *Press de Banca Plano* · Mancuerna guardada con 25 kg × 7; la segunda aún no se registra.
- **Pasos:**
  1. Corregir la primera serie (HU-47) a 25 kg × 8 y guardar.
  2. Abrir el formulario de la segunda serie.
  3. Guardar la segunda serie con 25 kg × 8.
- **Resultado esperado:**
  - El formulario de la segunda serie ya no muestra M1.
  - La segunda serie con 25 kg se guarda sin M2.

### QA-19: Corregir la primera serie de 8 o más a menos de 8 activa el aviso y la bajada obligatoria

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** CA-54.11, RN-8
- **Precondiciones:** D1, D4. Primera serie de *Press de Banca Plano* · Mancuerna guardada con 25 kg × 8, sin aviso; la segunda aún no se registra.
- **Pasos:**
  1. Corregir la primera serie (HU-47) a 25 kg × 7 y guardar.
  2. Abrir el formulario de la segunda serie.
  3. Intentar guardar la segunda serie con 25 kg × 8.
  4. Guardar la segunda serie con 22.5 kg × 9.
- **Resultado esperado:**
  - Paso 1–2: aparece M1 y el formulario de la segunda serie lo muestra.
  - Paso 3: la serie no se guarda y aparece "Baja el peso: en la primera serie no llegaste a 8 repeticiones con 25 kg".
  - Paso 4: la serie se guarda.

### QA-20: En peso corporal sin carga capturada, una primera serie por debajo de 8 avisa pero no bloquea

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** CA-54.12, RN-5
- **Precondiciones:** D1, D6. *Dominadas* sin indicación pendiente con ningún implemento.
- **Datos de prueba:**

  | Implemento | Serie 1 | Serie 2 |
  |---|---|---|
  | Barra Fija | 6 repeticiones | 7 repeticiones |
  | Máquina de Dominadas Asistidas | 7 repeticiones | 6 repeticiones |

- **Pasos:**
  1. En la sesión del martes, cambiar el puesto dual a *Dominadas* y guardar la primera serie con el implemento de la fila.
  2. Guardar la segunda serie con el mismo implemento.
- **Resultado esperado:**
  - Tras la primera serie aparece M1: "No llegaste a 8 repeticiones: este peso es demasiado alto. Baja el peso para la siguiente serie".
  - La segunda serie se guarda sin M2 ni bloqueo, porque no hay peso que bajar.

### QA-21: En peso corporal que admite «Peso Añadido», tras 4 de 4 con Barra Fija se exige agregar lastre

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-54.12, CA-54.13, CA-54.14 (excepción de peso corporal), RN-5
- **Precondiciones:** D1, D6. *Dominadas* · Barra Fija con 3 sesiones consecutivas de consolidación sin lastre (12 · 12 · 12).
- **Datos de prueba:**

  | Intento de primera serie en la sesión siguiente (en este orden) | Resultado |
  |---|---|
  | Barra Fija, sin lastre, 12 repeticiones | No se guarda (M4) |
  | «Peso Añadido» con lastre 0 kg, 12 repeticiones | No se guarda (validación vigente: lastre mayor que 0); la indicación sigue pendiente |
  | «Peso Añadido» con lastre 5 kg, 9 repeticiones | Se guarda; indicación cumplida |

- **Pasos:**
  1. Registrar la cuarta sesión de consolidación con Barra Fija (12 · 12 · 12), cerrar y consultar el resumen, el preview y la lista de la siguiente sesión del martes.
  2. En la siguiente sesión, intentar guardar la primera serie de cada fila, en el orden de la tabla.
  3. Revisar la lista y el preview.
  4. En una sesión posterior, registrar *Dominadas* · Barra Fija con 12 · 12 · 12, cerrar y consultar el resumen.
- **Resultado esperado:**
  - Paso 1: la indicación dice "Es momento de agregar lastre — tú eliges cuánto" (reemplaza la señal de añadir peso extra de HU-46), sin ningún número.
  - Paso 2, fila 1: la serie no se guarda y muestra "Ya dominas tu peso corporal: agrega lastre con «Peso Añadido» para registrar esta serie".
  - Paso 2, fila 2: la serie no se guarda y la indicación M6 sigue pendiente.
  - Paso 2, fila 3: la serie se guarda; registrar con «Peso Añadido» es como se cumple la indicación (no la libera como un implemento distinto).
  - Paso 3: la indicación ya no aparece.
  - Paso 4: la primera serie con Barra Fija se guarda sin bloqueo y la racha del par sin lastre arrancó de 0: la lectura es Consolidación 1 de 4.

### QA-22: Sin «Peso Añadido» admitido o con la Máquina de Dominadas Asistidas no hay indicación ni bloqueo de subida

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** CA-54.12, RN-5
- **Precondiciones:** D1.
- **Datos de prueba:**

  | Ejercicio · Implemento | Motivo | Historial previo |
  |---|---|---|
  | *Fondos en Paralelas* · Paralelas/Dip Station (D9) | El ejercicio no admite «Peso Añadido» | 3 de 4 sesiones de consolidación (12 · 12 · 12) |
  | *Dominadas* · Máquina de Dominadas Asistidas (D6) | No captura carga; progresar es quitar contrapeso | 3 de 4 sesiones de consolidación (12 · 12 · 12) |

- **Pasos:**
  1. Registrar la cuarta sesión de consolidación (12 · 12 · 12) y cerrar.
  2. Consultar el resumen, el preview y la lista de la sesión siguiente.
  3. En la sesión siguiente, guardar la primera serie con el mismo implemento y 13 repeticiones.
- **Resultado esperado:**
  - No aparece M5, M6 ni ningún otro texto de subida.
  - La primera serie se guarda sin M4 ni otro bloqueo: el ejercicio sigue progresando en repeticiones.

### QA-23: En peso corporal con lastre, la subida y la bajada se evalúan sobre el lastre

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** CA-54.13, RN-5
- **Precondiciones:** D1, D6.
- **Datos de prueba:**

  | Regla | Referencia (*Dominadas* · «Peso Añadido») | Serie digitada | Resultado |
  |---|---|---|---|
  | Subida | 4 de 4 con lastre 5 kg (indicación pendiente) | S1: lastre 5 kg × 12 | No se guarda: "Ya dominaste 5 kg: sube el peso para registrar esta serie" |
  | Subida | 4 de 4 con lastre 5 kg (indicación pendiente) | S1: lastre 7.5 kg × 10 | Se guarda; indicación cumplida |
  | Bajada | S1: lastre 10 kg × 6 | S2: lastre 10 kg × 7 | No se guarda: "Baja el peso: en la primera serie no llegaste a 8 repeticiones con 10 kg" |
  | Bajada | S1: lastre 10 kg × 6 | S2: lastre 5 kg × 8 | Se guarda |

- **Pasos:**
  1. Preparar la referencia de la fila.
  2. Guardar la serie digitada con «Peso Añadido».
- **Resultado esperado:**
  - Cada fila produce el resultado de la columna "Resultado": la comparación es contra el lastre dominado (subida) o contra el lastre de la primera serie (bajada), no contra el peso corporal.

### QA-24: Registrar la primera serie con otro implemento no exige la subida y conserva la indicación pendiente

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-54.14, RN-9
- **Precondiciones:** D1, D2.
- **Pasos:**
  1. En la sesión del jueves, guardar la primera serie de *Extensión de Tríceps sobre Cabeza* con Polea y 20 kg × 10.
  2. Completar la sesión con Polea y cerrarla.
  3. En la siguiente sesión del jueves, abrir el formulario de la primera serie con Mancuerna y guardar 20 kg × 12.
- **Resultado esperado:**
  - Paso 1: la serie con Polea se guarda sin M3, aunque el peso es igual al dominado con Mancuerna.
  - Paso 3: la indicación M5 con Mancuerna sigue visible y la serie con 20 kg se bloquea con "Ya dominaste 20 kg: sube el peso para registrar esta serie".

### QA-25: Si la segunda serie es con otro implemento, la bajada obligatoria no aplica

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** CA-54.14, RN-9
- **Precondiciones:** D1, D4.
- **Pasos:**
  1. Guardar la primera serie de *Press de Banca Plano* con Mancuerna y 25 kg × 7.
  2. Guardar la segunda serie con Barra y 40 kg × 9.
- **Resultado esperado:**
  - La segunda serie se guarda sin M2, aunque su peso es mayor que el de la primera.

### QA-26: Una subida que resulta excesiva cumple la indicación y obliga a bajar en la segunda serie

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** CA-54.15, CA-54.05, CA-54.06, RN-7
- **Precondiciones:** D1, D2.
- **Pasos:**
  1. Guardar la primera serie de *Extensión de Tríceps sobre Cabeza* · Mancuerna con 22.5 kg × 7.
  2. Intentar guardar la segunda serie con 22.5 kg × 8.
  3. Guardar la segunda serie con 20 kg × 10 y la tercera con 20 kg × 9; cerrar la sesión y consultar el resumen.
  4. En la siguiente sesión del jueves, abrir el formulario de la primera serie y guardarla con 20 kg × 11.
- **Resultado esperado:**
  - Paso 1: la serie se guarda, aparece M1 y la indicación M5 deja de estar pendiente (desaparece de la lista).
  - Paso 2: la serie no se guarda y muestra "Baja el peso: en la primera serie no llegaste a 8 repeticiones con 22.5 kg".
  - Paso 3: la segunda serie con 20 kg (el peso dominado) se guarda; el resumen clasifica el ejercicio como Peso ajustado, sin señal "Bajar peso / Tú eliges cuánto" ni M5.
  - Paso 4: el formulario precarga 20 kg (último peso registrado) y la serie se guarda sin M3.

### QA-27: Los ejercicios isométricos y "al fallo técnico" quedan fuera de las reglas

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** CA-54.16
- **Precondiciones:** D1, D9. *Plancha* y *Flexiones* añadidos a una sesión, cada uno con 4 sesiones consecutivas registradas en su tope (*Plancha* ≥ 45 s en todas las series; *Flexiones* con el mismo número de repeticiones en todas).
- **Datos de prueba:**

  | Ejercicio | Serie 1 | Serie 2 |
  |---|---|---|
  | *Flexiones* (al fallo técnico) | 6 repeticiones | 5 repeticiones |
  | *Plancha* (isométrico) | 7 segundos | 7 segundos |

- **Pasos:**
  1. Consultar el resumen, el preview y la lista tras la cuarta sesión.
  2. En la sesión siguiente, guardar las series de la fila.
- **Resultado esperado:**
  - No aparece M5 ni M6 para estos ejercicios.
  - La primera serie se guarda sin M3 ni M4.
  - Tras la serie 1 no aparece M1 y la serie 2 se guarda sin M2.

### QA-28: La documentación y las pruebas reflejan las nuevas reglas

- **Tipo:** Positivo
- **Prioridad:** Baja
- **Cubre:** CA-54.17
- **Pasos:**
  1. Revisar `docs/architecture/domain_and_state_model.md`, `docs/architecture/interfaces_contract.md` y `docs/domain/definition/requirements_specification.md`.
  2. Revisar `system_definition_document.md` y `docs/architecture/architecture_blueprint.md`.
  3. Ejecutar la suite de pruebas automatizadas.
- **Resultado esperado:**
  - Los tres documentos del paso 1 describen la indicación pendiente por ejercicio e implemento, las dos restricciones al guardar o corregir una serie con sus mensajes (M2, M3, M4), la precarga del último peso y la ausencia de incrementos numéricos.
  - Ninguno describe ya el incremento por grupo muscular (2.5 / 5 kg), el peso propuesto con subida, el aviso de menos de 8 en cualquier serie ni la señal "Bajar peso" del resumen.
  - `system_definition_document.md` retira o reescribe la Restricción 2 (incremento mínimo de 2.5 / 5 kg) y `architecture_blueprint.md` ya no describe el incremento por grupo muscular.
  - Las pruebas de prescripción, precarga, avisos y señales están actualizadas y toda la suite está en verde.

---

**Total de casos:** 28
