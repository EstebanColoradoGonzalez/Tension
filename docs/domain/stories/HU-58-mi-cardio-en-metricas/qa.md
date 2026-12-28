# Casos de Prueba — Historia #58: Mi cardio en Métricas

**Historia:** [historia.md](./historia.md) | **Autor:** esteban.colorado | **Fecha:** 2026-12-28

## Alcance de las Pruebas

Se prueba la sección Cardio de Métricas: minutos realizados y previstos, sesiones, etapa, evolución, semanas fijadas y estados vacíos. Requiere `HU-55`, `HU-56` y `HU-57` implementadas.

Fuera de alcance: el registro de la bicicleta y el cálculo de las métricas de pesas; solo se verifica que no cambian.

## Precondiciones y Datos Base

- **Semana de referencia:** lunes 2026-12-28 a domingo 2027-01-03.
- **D1, ritmo completo:** plan por defecto con 7 sesiones completadas al empezar la semana. Lo previsto es 70 min.
- **D2, adaptación:** plan por defecto con 2 sesiones completadas al empezar la semana. Lo previsto es 45 min.
- **RN-n:** regla de negocio número *n* de `historia.md`.

## Matriz de Cobertura

| Criterio / Regla | Casos |
|---|---|
| CA-58.01: Sección Cardio en Métricas | QA-01 |
| CA-58.02: Minutos de la semana frente a lo previsto | QA-02 |
| CA-58.03: Cómo se calcula lo previsto | QA-03, QA-04 |
| CA-58.04: Sesiones completadas y etapa | QA-01, QA-05 |
| CA-58.05: Evolución semanal | QA-06 |
| CA-58.06: Lo previsto no cambia a mitad de semana | QA-07 |
| CA-58.07: Solo cuentan las sesiones cerradas | QA-08 |
| CA-58.08: Las métricas de pesas no cambian | QA-09 |
| CA-58.09: Sin registros | QA-10 |
| CA-58.10: Sin bicicleta prevista | QA-11, QA-12 |
| CA-58.11: Semana de instalación | QA-12 |
| CA-58.12: Cambio temporal de rutina o día sin entrenar | QA-13 |
| CA-58.13: Respaldo y restauración | QA-14 |
| RN-1: El cardio se mide aparte | QA-01, QA-09 |
| RN-2: Lo previsto se fija cada lunes | QA-07 |
| RN-3: Lo opcional suma a lo realizado, no a lo previsto | QA-02, QA-03 |
| RN-4: La métrica informa, no regaña | QA-09 |

---

## Casos de Prueba

### QA-01: Contenido de la sección Cardio

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-58.01, CA-58.04, RN-1
- **Precondiciones:** D1.
- **Pasos:**
  1. Abrir Métricas.
- **Resultado esperado:** La sección Cardio aparece separada de las pesas, con los minutos de la semana, "7 sesiones completadas", "Ritmo completo" y la evolución.

### QA-02: Minutos realizados frente a previstos

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-58.02, RN-3
- **Precondiciones:** D1.
- **Datos de prueba:**

  | Bicicletas de la semana | Texto esperado |
  | --- | --- |
  | Lunes 20:00, martes 15:00, jueves detenida en 15:00 | 50 de 70 min |
  | Las cuatro completas y miércoles opcional 5:00 | 75 de 70 min |
  | Lunes 12:40 y martes 12:40 | 25 de 70 min |
  | Las cuatro completas y 15:00 añadidos a mano el sábado, con la Rutina 6 sin bicicleta en el plan | 85 de 70 min |

- **Pasos:**
  1. Registrar las bicicletas y cerrar las sesiones.
  2. Abrir Métricas.
- **Resultado esperado:** Se muestra el texto de la tabla.

### QA-03: Minutos previstos al empezar la semana

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-58.03, RN-3
- **Precondiciones:** Semana nueva.
- **Datos de prueba:**

  | Situación el lunes | Previsto |
  | --- | --- |
  | D2, adaptación | 45 |
  | D1, ritmo completo | 70 |
  | D1 con 60 min propios en la Rutina 1 | 110 |
  | D1 con la Rutina 4 sin día asignado | 50 |

- **Pasos:**
  1. Abrir Métricas el lunes.
- **Resultado esperado:** Se cumple la tabla.

### QA-04: Ajuste por intervalos

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** CA-58.03
- **Precondiciones:** Diez sesiones completadas al empezar la semana.
- **Datos de prueba:**

  | Intervalos del lunes | Texto esperado |
  | --- | --- |
  | Completos | 17 de 67 min |
  | Detenidos en 9:00 | 9 de 67 min |

- **Pasos:**
  1. Hacer los intervalos, cerrar la sesión y abrir Métricas.
- **Resultado esperado:** Se muestra el texto de la tabla.

### QA-05: Etapas en la sección

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** CA-58.04
- **Precondiciones:** Sesiones completadas según la tabla.
- **Datos de prueba:**

  | Completadas | Etapa |
  | --- | --- |
  | 5 | Adaptación |
  | 6 | Ritmo completo |

- **Pasos:**
  1. Abrir Métricas y comparar con la bicicleta de la sesión.
- **Resultado esperado:** La cantidad y la etapa coinciden en ambos lugares.

### QA-06: Evolución semanal con una semana vacía

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** CA-58.05
- **Precondiciones:** Semana 1 con 45 min, semana 2 sin bicicleta, semana 3 con 30 min.
- **Pasos:**
  1. Abrir la evolución.
- **Resultado esperado:** Muestra 45, 0 y 30 min, desde la primera semana hasta la actual.

### QA-07: Lo previsto no cambia a mitad de semana

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** CA-58.06, RN-2
- **Precondiciones:** Semana empezada.
- **Datos de prueba:**

  | Cambio el jueves | Esta semana | Siguiente |
  | --- | --- | --- |
  | Sexta sesión completada (semana empezada en adaptación con 4) | 45 | 70 |
  | 60 min propios en la Rutina 1 (D1) | 70 | 110 |
  | Quitar el día a la Rutina 4 (D1) | 70 | 50 |

- **Pasos:**
  1. Hacer el cambio y abrir Métricas.
  2. Repetir el lunes siguiente y revisar también la semana anterior.
- **Resultado esperado:** Se cumple la tabla y la semana anterior conserva su valor.

### QA-08: Una sesión en curso no suma

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** CA-58.07
- **Precondiciones:** D1, con 20:00 registrados el lunes en una sesión abierta.
- **Pasos:**
  1. Abrir Métricas.
  2. Cerrar la sesión y abrir Métricas de nuevo.
- **Resultado esperado:** Primero muestra 0 de 70 min. Después, 20 de 70 min.

### QA-09: Las métricas de pesas no cambian

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-58.08, RN-1, RN-4
- **Precondiciones:** Dos instalaciones con las mismas pesas, una con bicicleta y otra sin ella.
- **Pasos:**
  1. Comparar adherencia, tonelaje, volumen, RIR, tendencias y 1RM.
  2. Revisar las alertas.
- **Resultado esperado:** Todos los valores son idénticos. No hay alertas ni mensajes negativos por no hacer bicicleta.

### QA-10: Sin registros de bicicleta

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** CA-58.09
- **Precondiciones:** Instalación fresca con una sesión de pesas cerrada.
- **Pasos:**
  1. Abrir Métricas.
- **Resultado esperado:** La sección muestra "Aún no tienes sesiones de bicicleta".

### QA-11: Semana sin minutos previstos

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** CA-58.10
- **Precondiciones:** Semana iniciada sin bicicletas no opcionales en el plan.
- **Pasos:**
  1. Completar la bicicleta opcional del miércoles y cerrar la sesión.
  2. Abrir Métricas.
- **Resultado esperado:** Muestra 5 min, sin "de 0 min".

### QA-12: Semana de instalación

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** CA-58.11, CA-58.10
- **Precondiciones:** Instalación fresca el día indicado.
- **Datos de prueba:**

  | Día de instalación | Previsto |
  | --- | --- |
  | Lunes | 45 |
  | Jueves | 30 |
  | Viernes | 15 |
  | Sábado | Sin previsto |

- **Pasos:**
  1. Registrar una bicicleta esa semana y abrir Métricas.
- **Resultado esperado:** Se cumple la tabla.

### QA-13: Cambios temporales del día

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** CA-58.12
- **Precondiciones:** D1.
- **Datos de prueba:**

  | Cambio del lunes |
  | --- |
  | Hacer hoy la Rutina 3 |
  | Hoy no entreno |

- **Pasos:**
  1. Hacer el cambio y abrir Métricas.
- **Resultado esperado:** Lo previsto sigue en 70 min.

### QA-14: Respaldo de las semanas

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-58.13
- **Precondiciones:** Tres semanas con previstos de 45, 45 y 70 min.
- **Pasos:**
  1. Exportar, reinstalar y restaurar.
  2. Comparar la sección.
  3. Intentar restaurar un respaldo de `HU-57`.
- **Resultado esperado:** Los minutos realizados y previstos de cada semana son iguales. El respaldo anterior se rechaza con un mensaje explícito.

---

**Total de casos:** 14
