# Casos de Prueba — Historia #60: Subir de peso por la primera serie

## Precondiciones y Datos Base

- **D1:** Press de Banca Plano con Mancuerna, 3 series, captura en kg. Última sesión: 20 kg, 11-10-9, cuenta en 0.
- **D2:** D1 con una sesión más: 20 kg, 12-9-8, cuenta en 1 de 2.
- **D3:** ejercicio e implemento sin registros.
- **RN-n:** regla de negocio número *n* de `historia.md`.

## Casos de Prueba

### QA-01: Qué sesiones cuentan con el mismo peso

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** CA-60.01, CA-60.07, RN-1
- **Precondiciones:** la de cada fila.
- **Datos de prueba:**

  | Parte de | Sesión con 20 kg | Clasificación | Cuenta |
  |---|---|---|---|
  | D1 | 12-9-8 | Consolidación 1 de 2 | 1 |
  | D1 | 13-7-6 | Consolidación 1 de 2 | 1 |
  | D1 | 11-12-12 | Progresión | 0 |
  | D1 | 11-10-9 | Sin avance | 0 |
  | D2 | 11-11-10 | Progresión | 0 |
  | D2 | 11-9-8 | Sin avance | 0 |
  | Última sesión 20×10, 17.5×9, 17.5×8 | 20×10, 17.5×11, 17.5×10 | Progresión | 0 |

- **Pasos:**
  1. Registrar la sesión y cerrarla.
- **Resultado esperado:** El resumen y el historial coinciden con la tabla.

### QA-02: Segunda sesión y subida obligatoria

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-60.02, RN-2, RN-4
- **Precondiciones:** D2.
- **Pasos:**
  1. Cerrar una sesión con 20 kg, 12-10-8, y revisar el resumen.
  2. En la siguiente, intentar guardar la primera serie con 20 kg.
  3. Guardarla con 22.5 kg × 9.
- **Resultado esperado:** El resumen dice "Consolidación 2 de 2" y "Es momento de subir el peso — tú eliges cuánto", sin ningún número sugerido. El paso 2 se bloquea con "Ya dominaste 20 kg: sube el peso para registrar esta serie". El paso 3 se guarda y la indicación desaparece.

### QA-03: Avisos en el momento

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-60.03
- **Datos de prueba:**

  | Parte de | Serie | Aviso |
  |---|---|---|
  | D1 | Primera, 20 kg × 12 | "12 repeticiones en la primera serie: esta sesión cuenta para subir el peso (1 de 2)" |
  | D2 | Primera, 20 kg × 12 | "12 repeticiones en la primera serie: en la próxima sesión toca subir el peso (2 de 2)" |
  | D2 | Primera, 22.5 kg × 12 | El aviso de 1 de 2 |
  | D3 | Primera, 20 kg × 12 | El aviso de 1 de 2 |
  | D1 | Segunda, 20 kg × 12 | Ninguno |
  | D1 | Primera, 20 kg × 11 | Ninguno |
  | Dominadas con Barra Fija en 1 de 2 | Primera, × 12 | "12 repeticiones en la primera serie: en la próxima sesión toca agregar lastre (2 de 2)" |

- **Pasos:**
  1. Guardar la serie de cada fila.
- **Resultado esperado:** Se muestra el aviso exacto de la tabla.

### QA-04: La primera sesión cuenta

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-60.04
- **Precondiciones:** D3.
- **Pasos:**
  1. Cerrar una sesión con 20 kg, 12-10-9.
  2. Cerrar otra con 20 kg, 12-9-9.
- **Resultado esperado:** La primera dice "Primera sesión" y "Consolidando — sesión 1 de 2 con 12 en la primera serie". La segunda dice "Consolidación 2 de 2" e indica subir.

### QA-05: Textos sin restos de la regla anterior

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** CA-60.05
- **Precondiciones:** D2.
- **Pasos:**
  1. Revisar el resumen, la lista de la sesión siguiente, el preview y el historial.
  2. Buscar "de 4" y "todas las series" en los textos de progresión.
- **Resultado esperado:** La lista y el preview dicen "· consolidando 1 de 2". No queda ningún texto de la regla anterior.

### QA-06: Cambios de peso

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** CA-60.06
- **Precondiciones:** D2. Se repite con cada fila de la tabla de CA-60.06.
- **Pasos:**
  1. Registrar la primera serie de la fila y otras dos con el mismo peso y 8 repeticiones. Cerrar.
- **Resultado esperado:** La clasificación y la cuenta son las de la tabla de CA-60.06.

### QA-07: Bajar el peso después de la primera serie

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** CA-60.08, RN-3
- **Precondiciones:** D2.
- **Pasos:**
  1. Registrar 20 kg × 12, 17.5 kg × 10 y 17.5 kg × 9. Cerrar.
  2. Abrir la primera serie de la siguiente sesión.
  3. Revisar la alerta de caída de volumen del grupo.
- **Resultado esperado:** La sesión queda en "Consolidación 2 de 2" y su menor volumen no dispara la alerta. Se precargan 17.5 kg y, con la subida pendiente, guardar 20 kg o menos se bloquea con "Ya dominaste 20 kg: sube el peso para registrar esta serie".

### QA-08: Bajada obligatoria

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** CA-60.09, RN-3
- **Precondiciones:** D1.
- **Pasos:**
  1. Registrar 25 kg × 7, 22.5 kg × 12 y 22.5 kg × 10. Cerrar.
  2. En la siguiente, registrar 22.5 kg, 12-10-9. Cerrar.
- **Resultado esperado:** La primera queda en "Peso ajustado" con la cuenta en 0. La segunda, en "Consolidación 1 de 2".

### QA-09: Series incompletas y dos días

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** CA-60.10
- **Precondiciones:** D1.
- **Pasos:**
  1. El lunes, con 2 series, registrar solo 20 kg × 12. Cerrar.
  2. El jueves, con 3 series, registrar 20 kg, 12-9-8. Cerrar.
- **Resultado esperado:** El lunes queda en 1 de 2 y el jueves en 2 de 2.

### QA-10: Corregir la primera serie

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** CA-60.11
- **Precondiciones:** D1.
- **Pasos:**
  1. Guardar 20 kg × 12 y corregirla a 11.
  2. Corregirla de nuevo a 12.
- **Resultado esperado:** El aviso desaparece con 11 y vuelve a aparecer con 12 (1 de 2).

### QA-11: Dos implementos en una sesión

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** CA-60.12
- **Precondiciones:** Elevación Lateral con historial de Mancuerna y de Polea, ambos en 0.
- **Pasos:**
  1. Registrar Mancuerna × 12, Polea × 12 y Polea × 9, con los pesos de siempre. Cerrar.
- **Resultado esperado:** Los dos implementos quedan en 1 de 2, cada uno con su peso.

### QA-12: Peso corporal

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** CA-60.13
- **Datos de prueba:**

  | Implemento de Dominadas | Tras 2 sesiones de 12-9-8 |
  |---|---|
  | Barra Fija | "Es momento de agregar lastre — tú eliges cuánto" |
  | Máquina de Dominadas Asistidas | Solo la clasificación: 1 de 2 y 2 de 2. Sin avisos, "consolidando", indicación ni bloqueo |

- **Pasos:**
  1. Cerrar las dos sesiones y abrir la tercera.
- **Resultado esperado:** Se cumple la tabla. Con Barra Fija, la tercera sesión exige «Peso Añadido» en la primera serie.

### QA-13: Lo que no cambia

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** CA-60.14, RN-5
- **Precondiciones:** instalación fresca.
- **Pasos:**
  1. Cerrar sesiones de un ejercicio isométrico y de uno al fallo técnico.
  2. Repetir QA-01 con RIR 0 y con RIR 2.
  3. Repetir la primera fila de QA-01 con el ejercicio en el primer y en el último puesto de la rutina.
  4. Cerrar 10 sesiones "Sin avance" con dificultad de progresión baja y una de Consolidación.
- **Resultado esperado:** Los dos primeros ejercicios no muestran la cuenta. Ni el RIR ni el puesto cambian el resultado. El estancamiento aparece en la décima y se resuelve con la Consolidación.
