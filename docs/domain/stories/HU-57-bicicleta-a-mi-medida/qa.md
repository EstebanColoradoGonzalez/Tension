# Casos de Prueba — Historia #57: La bicicleta a mi medida

**Historia:** [historia.md](./historia.md) | **Autor:** esteban.colorado | **Fecha:** 2026-12-28

## Alcance de las Pruebas

Se prueba el tiempo propio por rutina, volver al automático, asignar y retirar la bicicleta del plan, añadirla a la sesión del día y los límites frente a las pesas. Requiere `HU-55` y `HU-56` implementadas.

Fuera de alcance: métricas (`HU-58`) y las reglas generales de la cuenta regresiva.

## Precondiciones y Datos Base

- **D1, adaptación:** instalación fresca con 3 sesiones de bicicleta completadas.
- **D2, a punto de cambiar:** 5 sesiones completadas.
- **D3, con intervalos:** 10 sesiones completadas.
- **D4, rutina sin bicicleta:** rutina creada *Push Extra* (Empuje), con Press de Banca Plano.
- **RN-n:** regla de negocio número *n* de `historia.md`.

## Matriz de Cobertura

| Criterio / Regla | Casos |
|---|---|
| CA-57.01: Definir un tiempo propio | QA-01 |
| CA-57.02: El tiempo propio es definitivo | QA-02 |
| CA-57.03: Tiempo propio en la Rutina 2 durante la adaptación | QA-03 |
| CA-57.04: Volver al tiempo automático | QA-04 |
| CA-57.05: Asignar la bicicleta a una rutina | QA-05 |
| CA-57.06: Añadir la bicicleta a la sesión de hoy | QA-06, QA-07 |
| CA-57.07: Retirar la bicicleta del plan | QA-08 |
| CA-57.08: Qué bicicletas suman para el aumento | QA-09 |
| CA-57.09: Tiempo propio e intervalos | QA-10, QA-11 |
| CA-57.10: La bicicleta opcional sigue siendo opcional | QA-09, QA-12 |
| CA-57.11: Una bicicleta por rutina y por sesión | QA-06, QA-13 |
| CA-57.12: Límites frente a los ejercicios de pesas | QA-14 |
| CA-57.13: Las estadísticas de pesas no cambian | QA-15 |
| CA-57.14: Cambiar el plan con una sesión en curso | QA-16 |
| CA-57.15: Cuenta regresiva de una hora | QA-17 |
| CA-57.16: Respaldo y restauración | QA-18 |
| RN-1: El tiempo propio manda | QA-02 |
| RN-2: El tiempo propio es por rutina | QA-02 |
| RN-3: La bicicleta cabe en cualquier rutina | QA-05, QA-13, QA-14 |
| RN-4: Lo añadido a la sesión de hoy es temporal | QA-06, QA-09 |

---

## Casos de Prueba

### QA-01: Valores permitidos del tiempo propio

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** CA-57.01
- **Precondiciones:** D1.
- **Datos de prueba:**

  | Valor | ¿Se puede elegir? |
  | --- | --- |
  | 0 min | No |
  | 5 min | Sí |
  | 25 min | Sí |
  | 27 min | No |
  | 60 min | Sí |
  | 65 min | No |

- **Pasos:**
  1. Editar la bicicleta de la Rutina 1 en el plan.
  2. Recorrer los valores del selector y guardar cada uno permitido.
- **Resultado esperado:** Se cumple la tabla. Al guardar, el plan muestra "Tiempo propio" y la siguiente sesión usa ese valor.

### QA-02: El tiempo propio resiste los cambios de etapa

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-57.02, RN-1, RN-2
- **Precondiciones:** D2, con la Rutina 1 en el tiempo de la tabla.
- **Datos de prueba:**

  | Rutina 1 | Rutina 1 tras la sexta | Rutina 4 tras la sexta |
  | --- | --- | --- |
  | 60 min | 60 min | 20 min |
  | 10 min | 10 min | 20 min |

- **Pasos:**
  1. Completar una bicicleta más y cerrar la sesión.
  2. Abrir el preview de las rutinas 1 y 4.
  3. Repetir la revisión después de la décima.
- **Resultado esperado:** La Rutina 1 conserva su tiempo en ambos cambios y la 4 aumenta según su etapa.

### QA-03: Tiempo propio en la Rutina 2 en adaptación

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-57.03
- **Precondiciones:** D1.
- **Pasos:**
  1. Definir 10 min en la Rutina 2.
  2. Abrir su preview e iniciar la sesión.
- **Resultado esperado:** La bicicleta aparece con 10 min en ambos.

### QA-04: Volver al tiempo automático

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** CA-57.04
- **Precondiciones:** Tiempo propio de 40 min en la rutina indicada.
- **Datos de prueba:**

  | Rutina | Completadas | Resultado |
  | --- | --- | --- |
  | 1 | 3 | 15 min |
  | 1 | 10 | 20 min |
  | 2 | 3 | "Desde ritmo completo" en el plan, ausente en la sesión |

- **Pasos:**
  1. Elegir "Volver al tiempo automático".
  2. Abrir el plan y el preview.
- **Resultado esperado:** Se cumple la tabla.

### QA-05: Asignar la bicicleta a una rutina de cualquier categoría

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-57.05, RN-3
- **Precondiciones:** D4, y otras dos rutinas creadas de Jalón y Pierna.
- **Pasos:**
  1. Asignar Bicicleta Estática a cada rutina.
  2. Revisar el plan.
- **Resultado esperado:** Queda al final con 15 min, "Tiempo propio", Zona 2 y no opcional. No ofrece volver al tiempo automático.

### QA-06: Añadir la bicicleta solo a la sesión de hoy

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-57.06, CA-57.11, RN-4
- **Precondiciones:** D1, sesión de la Rutina 2 en curso.
- **Pasos:**
  1. Añadir Bicicleta Estática.
  2. Revisar la sesión y luego el plan.
- **Resultado esperado:** Aparece al final con 15 min y Zona 2. El plan de la Rutina 2 sigue con "Desde ritmo completo".

### QA-07: Quitar la bicicleta añadida a la sesión

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** CA-57.06
- **Precondiciones:** Sesión con la bicicleta añadida.
- **Datos de prueba:**

  | Estado de la bicicleta | ¿Se puede quitar? |
  | --- | --- |
  | Sin iniciar | Sí |
  | Cuenta en marcha | No |
  | Con 8:00 registrados | No |

- **Pasos:**
  1. Intentar quitarla en cada estado.
- **Resultado esperado:** Se cumple la tabla.

### QA-08: Retirar la bicicleta del plan

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-57.07
- **Precondiciones:** Rutina 1 con una bicicleta de 15:00 en el historial.
- **Pasos:**
  1. Retirar la bicicleta de la Rutina 1.
  2. Abrir el preview y el historial.
  3. Asignarla de nuevo.
- **Resultado esperado:** El preview no la incluye y el historial conserva el registro. Al asignarla vuelve con 15 min como tiempo propio.

### QA-09: Qué bicicletas suman para el aumento

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-57.08, CA-57.10, RN-4
- **Precondiciones:** D1.
- **Datos de prueba:**

  | Bicicleta completada | ¿Suma? |
  | --- | --- |
  | Rutina 1 con 30 min propios | Sí |
  | Asignada a *Push Extra* | Sí |
  | Añadida a la sesión de hoy | No |
  | Rutina 3, opcional, con 20 min propios | No |

- **Pasos:**
  1. Completar la bicicleta, cerrar la sesión y revisar el avance.
- **Resultado esperado:** Se cumple la tabla.

### QA-10: Intervalos con tiempo propio

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** CA-57.09
- **Precondiciones:** D3, con 60 min propios en la Rutina 1.
- **Pasos:**
  1. Abrir la bicicleta de la Rutina 1.
  2. Volver al tiempo automático y abrirla en la siguiente sesión.
- **Resultado esperado:** Primero no ofrece intervalos. Después sí.

### QA-11: Aviso de intervalos en la décima sesión

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** CA-57.09
- **Precondiciones:** Nueve sesiones completadas.
- **Datos de prueba:**

  | Rutina 1 | ¿Muestra el aviso? |
  | --- | --- |
  | Tiempo automático | Sí |
  | Tiempo propio de 60 min | No |
  | Sin bicicleta | No |

- **Pasos:**
  1. Completar la bicicleta de la Rutina 4 y cerrar la sesión.
- **Resultado esperado:** Se cumple la tabla.

### QA-12: La opcional sigue siendo opcional

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** CA-57.10
- **Precondiciones:** D1.
- **Pasos:**
  1. Definir 20 min en la Rutina 3.
  2. Abrir el plan y el preview.
- **Resultado esperado:** Muestra 20 min, "Tiempo propio" y "Opcional".

### QA-13: Una sola bicicleta por rutina y por sesión

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** CA-57.11, RN-3
- **Precondiciones:** Rutina 1 y su sesión en curso, ambas con bicicleta.
- **Pasos:**
  1. Buscar la bicicleta al asignar un ejercicio a la Rutina 1.
  2. Buscarla al añadir un ejercicio a la sesión.
- **Resultado esperado:** No aparece en ninguno de los dos.

### QA-14: Límites frente a las pesas

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** CA-57.12, RN-3
- **Precondiciones:** D1.
- **Datos de prueba:**

  | Acción | Resultado |
  | --- | --- |
  | Usar la bicicleta como alternativa de Press de Banca Plano | No disponible |
  | Mover la bicicleta antes de las pesas | No disponible |
  | Añadir la bicicleta y retirar un ejercicio de pesas sin series | Retiro no habilitado |
  | Asignar Sentadilla Hack a la Rutina 1 | No permitido |
  | Asignar un ejercicio nuevo de Empuje a la Rutina 1 | Queda antes de la bicicleta |

- **Pasos:**
  1. Intentar cada acción.
- **Resultado esperado:** Se cumple la tabla.

### QA-15: Las estadísticas de pesas no cambian

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-57.13
- **Precondiciones:** Series de pesas iguales en cada caso.
- **Datos de prueba:**

  | Bicicleta |
  | --- |
  | 60 min propios, no realizada |
  | Asignada por El Ejecutante, completa |
  | Añadida a la sesión, no realizada |

- **Pasos:**
  1. Cerrar la sesión y comparar con la misma sesión sin bicicleta.
- **Resultado esperado:** Estado, adherencia, árbol, alertas y estadísticas de pesas son idénticos.

### QA-16: Cambios en el plan con la sesión en curso

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** CA-57.14
- **Precondiciones:** Sesión de la Rutina 1 iniciada con 15 min.
- **Datos de prueba:**

  | Cambio en el plan |
  | --- |
  | Definir 30 min |
  | Retirar la bicicleta |

- **Pasos:**
  1. Hacer el cambio y volver a la sesión.
- **Resultado esperado:** La sesión conserva la bicicleta de 15 min. El cambio aplica en la siguiente.

### QA-17: Cuenta de una hora en segundo plano

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** CA-57.15
- **Precondiciones:** Rutina 1 con 60 min, en un dispositivo real.
- **Pasos:**
  1. Iniciar la bicicleta y bloquear el teléfono hasta el final.
- **Resultado esperado:** Empieza en 60:00, termina a tiempo, avisa y guarda 60:00.

### QA-18: Respaldo del plan modificado

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-57.16
- **Precondiciones:** Rutina 1 con 60 min, Rutina 4 sin bicicleta y *Push Extra* con bicicleta.
- **Pasos:**
  1. Exportar, reinstalar y restaurar.
  2. Revisar las tres rutinas.
  3. Intentar restaurar un respaldo de `HU-56`.
- **Resultado esperado:** Las tres quedan como estaban. El respaldo anterior se rechaza con un mensaje explícito.

---

**Total de casos:** 18
