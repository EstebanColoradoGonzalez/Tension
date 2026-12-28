# Casos de Prueba — Historia #56: La bicicleta aumenta conmigo

**Historia:** [historia.md](./historia.md) | **Autor:** esteban.colorado | **Fecha:** 2026-12-28

## Alcance de las Pruebas

Se prueban las tres etapas y sus cambios, la bicicleta de la Rutina 2, qué sesiones suman y los intervalos completos, detenidos y en segundo plano. Requiere `HU-55` implementada.

Fuera de alcance: tiempo propio (`HU-57`), métricas (`HU-58`) y las reglas generales de la cuenta regresiva, ya probadas en `HU-55`.

## Precondiciones y Datos Base

- **D1, instalación fresca:** plan por defecto, 0 sesiones de bicicleta completadas.
- **D2, 5 completadas:** cinco sesiones cerradas con la bicicleta no opcional completa.
- **D3, 6 completadas:** D2 más una.
- **D4, 9 completadas** y **D5, 10 completadas:** construidas igual.
- **Medición del tiempo:** reloj externo, con tolerancia de 1 segundo.
- **RN-n:** regla de negocio número *n* de `historia.md`.

## Matriz de Cobertura

| Criterio / Regla | Casos |
|---|---|
| CA-56.01: Aumento del tiempo por sesiones completadas | QA-01, QA-02 |
| CA-56.02: Bicicleta de la Rutina 2 | QA-03 |
| CA-56.03: Qué sesión de bicicleta cuenta | QA-04 |
| CA-56.04: Cambio de etapa | QA-05, QA-06, QA-07 |
| CA-56.05: Elegir intervalos en la Rutina 1 | QA-08 |
| CA-56.06: Secuencia de los intervalos | QA-09 |
| CA-56.07: Aviso en cada cambio de fase | QA-10 |
| CA-56.08: Detener los intervalos antes de tiempo | QA-11 |
| CA-56.09: Intervalos en el resumen y el historial | QA-11, QA-12 |
| CA-56.10: Las estadísticas de pesas no cambian | QA-13 |
| CA-56.11: La aplicación se cierra durante los intervalos | QA-14 |
| CA-56.12: Sesión en curso al cambiar de etapa | QA-15 |
| CA-56.13: Respaldo y restauración | QA-16 |
| RN-1: Semanas traducidas a sesiones | QA-01, QA-07 |
| RN-2: Solo avanza quien llega al tiempo previsto | QA-04, QA-11 |
| RN-3: Los intervalos duran 17 min | QA-09 |
| RN-4: Los intervalos son opcionales | QA-08 |
| RN-5: Ritmo completo | QA-01 |

---

## Casos de Prueba

### QA-01: Tiempos según las sesiones completadas

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** CA-56.01, RN-1, RN-5
- **Precondiciones:** Rutinas 1 a 6 del plan por defecto.
- **Datos de prueba:**

  | Completadas | Rutina 1 | Rutina 2 | Rutina 3 | Rutina 4 | Rutina 5 | Rutina 6 |
  | --- | --- | --- | --- | --- | --- | --- |
  | 0 | 15 | Sin bicicleta | 5 | 15 | 15 | 5 |
  | 5 | 15 | Sin bicicleta | 5 | 15 | 15 | 5 |
  | 6 | 20 | 15 | 5 | 20 | 15 | 5 |
  | 10 | 20 | 15 | 5 | 20 | 15 | 5 |

- **Pasos:**
  1. Con cada cantidad de sesiones, abrir el preview de las seis rutinas.
- **Resultado esperado:** Los minutos coinciden con la tabla. Las no opcionales suman 45 min semanales en adaptación y 70 en ritmo completo.

### QA-02: Avance de la adaptación

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** CA-56.01
- **Precondiciones:** Tres sesiones completadas.
- **Pasos:**
  1. Abrir la bicicleta de la Rutina 1.
- **Resultado esperado:** Muestra "Adaptación: 3 de 6". Con 6 completadas ya no aparece.

### QA-03: Bicicleta de la Rutina 2 en cada etapa

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-56.02
- **Precondiciones:** D2 y D3.
- **Datos de prueba:**

  | Completadas | Plan | Preview y sesión |
  | --- | --- | --- |
  | 5 | Desde ritmo completo | Sin bicicleta |
  | 6 | 15 min, Suave | 15 min, Suave |

- **Pasos:**
  1. Abrir la Rutina 2 en el plan, el preview y la sesión.
- **Resultado esperado:** Se cumple la tabla.

### QA-04: Qué bicicletas suman

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-56.03, RN-2
- **Precondiciones:** D1.
- **Datos de prueba:**

  | Rutina | Tiempo hecho | ¿Suma? |
  | --- | --- | --- |
  | 1 | 15:00 de 15:00 | Sí |
  | 4 | 14:59 de 15:00 | No |
  | 3 (opcional) | 5:00 de 5:00 | No |

- **Pasos:**
  1. Hacer la bicicleta de la tabla y cerrar la sesión.
  2. Revisar el avance de adaptación.
- **Resultado esperado:** El avance aumenta solo en el primer caso. Los tres registros conservan sus minutos.

### QA-05: Paso a ritmo completo

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-56.04
- **Precondiciones:** D2.
- **Pasos:**
  1. Completar la bicicleta y cerrar la sesión.
  2. Abrir el preview de la siguiente rutina.
- **Resultado esperado:** El resumen muestra "Pasas a ritmo completo". La siguiente sesión usa los tiempos nuevos.

### QA-06: Intervalos habilitados

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** CA-56.04
- **Precondiciones:** D4.
- **Pasos:**
  1. Completar la bicicleta y cerrar la sesión.
- **Resultado esperado:** El resumen muestra "Ya puedes elegir intervalos en la Rutina 1".

### QA-07: La etapa no retrocede

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** CA-56.04, RN-1
- **Precondiciones:** D3, con la última sesión cerrada hace 4 semanas.
- **Pasos:**
  1. Cerrar una sesión sin hacer la bicicleta.
  2. Abrir el preview de la Rutina 1.
- **Resultado esperado:** La bicicleta sigue en 20 min.

### QA-08: Quién puede elegir intervalos

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** CA-56.05, RN-4
- **Precondiciones:** D4 y D5.
- **Datos de prueba:**

  | Completadas | Rutina | ¿Ofrece intervalos? |
  | --- | --- | --- |
  | 9 | 1 | No |
  | 10 | 1 | Sí, con Zona 2 (20 min) preseleccionada |
  | 10 | 4 | No |

- **Pasos:**
  1. Abrir la bicicleta de la rutina indicada.
  2. Donde haya selector, iniciar la cuenta e intentar cambiar la elección.
- **Resultado esperado:** Se cumple la tabla. Con la cuenta en marcha no se puede cambiar.

### QA-09: Secuencia completa de intervalos

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-56.06, RN-3
- **Precondiciones:** D5, sesión de la Rutina 1.
- **Datos de prueba:**

  | Momento | Pantalla |
  | --- | --- |
  | 0:00 | Suave, quedan 3:00 de la fase |
  | 3:00 | Rápido, ronda 1 de 8, 0:30 |
  | 3:30 | Muy lento, ronda 1 de 8, 1:00 |
  | 6:00 | Rápido, ronda 3 de 8, 0:30 |
  | 15:00 | Suave, quedan 2:00 |
  | 17:00 | Terminada |

- **Pasos:**
  1. Elegir Intervalos e iniciar.
  2. Comparar la pantalla en cada momento.
- **Resultado esperado:** La fase, la ronda y el tiempo total restante son correctos. Guarda 17:00 y suma una sesión completada.

### QA-10: Avisos de fase con el teléfono bloqueado

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-56.07
- **Precondiciones:** D5, en un dispositivo real, con música en otra aplicación.
- **Pasos:**
  1. Iniciar los intervalos y bloquear el teléfono hasta el final.
  2. Revisar la notificación a mitad de la cuenta.
- **Resultado esperado:** Suena y vibra en los 17 cambios de fase y al terminar. La notificación muestra la fase y el tiempo total restante. La música no se detiene.

### QA-11: Intervalos detenidos antes de tiempo

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** CA-56.08, CA-56.09, RN-2
- **Precondiciones:** D5.
- **Pasos:**
  1. Iniciar los intervalos, detener a los 9:00 y guardar.
  2. Cerrar la sesión y revisar el resumen.
- **Resultado esperado:** Muestra "Intervalos: 9:00 de 17:00" y no suma una sesión completada.

### QA-12: Intervalos completos en el historial

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** CA-56.09
- **Precondiciones:** D5, con intervalos completados en una sesión cerrada.
- **Pasos:**
  1. Abrir el resumen y el detalle en el historial.
- **Resultado esperado:** Ambos muestran "Intervalos: 17:00 de 17:00".

### QA-13: Las estadísticas de pesas no cambian

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-56.10
- **Precondiciones:** D5, con series de pesas iguales en cada caso.
- **Datos de prueba:**

  | Bicicleta |
  | --- |
  | Zona 2 de 20 min |
  | Intervalos |
  | Rutina 2 completa |
  | Rutina 2 no realizada |

- **Pasos:**
  1. Cerrar la sesión y comparar con la misma sesión sin bicicleta.
- **Resultado esperado:** Estado, adherencia, árbol, alertas y estadísticas de pesas son idénticos.

### QA-14: El teléfono cierra la aplicación en los intervalos

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** CA-56.11
- **Precondiciones:** D5, en un dispositivo real.
- **Pasos:**
  1. Iniciar los intervalos y forzar el cierre en 4:00.
  2. Reabrir la aplicación en 6:10.
- **Resultado esperado:** Muestra fase rápida, ronda 3 de 8, 0:20 de la fase y 10:50 en total.

### QA-15: La sesión en curso conserva sus tiempos

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** CA-56.12
- **Precondiciones:** D2, con la sesión de la Rutina 1 iniciada con 15 min.
- **Pasos:**
  1. Completar la bicicleta, que es la sexta, sin cerrar la sesión.
  2. Volver a la lista de la sesión.
- **Resultado esperado:** La bicicleta sigue mostrando 15:00 de 15:00.

### QA-16: Respaldo de la etapa

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-56.13
- **Precondiciones:** Siete sesiones completadas.
- **Pasos:**
  1. Exportar, reinstalar y restaurar.
  2. Abrir el preview de la Rutina 1.
  3. Intentar restaurar un respaldo de `HU-55`.
- **Resultado esperado:** Conserva las 7 y muestra 20 min. El respaldo anterior se rechaza con un mensaje explícito.

---

**Total de casos:** 16
