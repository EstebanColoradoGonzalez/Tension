# Casos de Prueba — Historia #55: Bicicleta al terminar las pesas

**Historia:** [historia.md](./historia.md) | **Autor:** esteban.colorado | **Fecha:** 2026-12-28

## Alcance de las Pruebas

Se prueba la bicicleta en el Diccionario, el plan, el preview y la sesión; la cuenta regresiva en pantalla y en segundo plano; el registro del tiempo; el resumen y el historial; y que las estadísticas de pesas no cambien. Las pruebas de segundo plano se hacen en un dispositivo real.

Fuera de alcance: aumento del tiempo e intervalos (`HU-56`), modificar tiempos (`HU-57`) y métricas de cardio (`HU-58`).

## Precondiciones y Datos Base

- **D1, instalación fresca:** aplicación recién instalada con el plan por defecto. Rutina 1 el lunes, Rutina 2 el martes, y así hasta la Rutina 6 el sábado. El domingo no tiene rutina.
- **D2, sesión de pesas terminada:** sesión de la Rutina 1 (Push, Deltoides) iniciada el lunes 2026-12-28, con todas las series de pesas registradas y la bicicleta sin hacer.
- **Medición del tiempo:** los tiempos se comparan con un reloj externo, con tolerancia de 1 segundo.
- **RN-n:** regla de negocio número *n* de `historia.md`.

## Matriz de Cobertura

| Criterio / Regla | Casos |
|---|---|
| CA-55.01: Bicicleta Estática en el Diccionario | QA-01 |
| CA-55.02: Bicicleta al final de las rutinas del plan por defecto | QA-02, QA-03 |
| CA-55.03: Bicicleta en la sesión y en el preview | QA-04 |
| CA-55.04: Cuenta regresiva | QA-05, QA-06 |
| CA-55.05: La cuenta sigue fuera de la pantalla | QA-07 |
| CA-55.06: Detener antes de tiempo | QA-08, QA-09, QA-10 |
| CA-55.07: Resumen e historial | QA-12 |
| CA-55.08: No hacer la bicicleta no castiga | QA-13 |
| CA-55.09: El cardio no altera las estadísticas de pesas | QA-14 |
| CA-55.10: Cierre con la cuenta en marcha | QA-15 |
| CA-55.11: Al menos una serie de pesas para cerrar | QA-16, QA-23 |
| CA-55.12: La bicicleta del plan no se modifica todavía | QA-17 |
| CA-55.13: Menos de un minuto | QA-11 |
| CA-55.14: La aplicación se cierra durante la cuenta | QA-18, QA-19 |
| CA-55.15: Notificaciones no permitidas | QA-20 |
| CA-55.16: El cronómetro ascendente se conserva | QA-21 |
| CA-55.17: Respaldo y restauración | QA-22 |
| RN-1: La bicicleta va después de las pesas | QA-02, QA-04 |
| RN-2: El cardio nunca castiga | QA-13 |
| RN-3: Solo se registra el tiempo | QA-04, QA-05 |
| RN-4: Se guarda el tiempo real | QA-08, QA-11 |
| RN-5: No hay pausa | QA-05 |
| RN-6: Una sesión no se cierra solo con bicicleta | QA-16, QA-23 |
| RN-7: Dosis semanal prevista | QA-02 |

---

## Casos de Prueba

### QA-01: Bicicleta Estática existe en el Diccionario

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-55.01
- **Precondiciones:** D1.
- **Pasos:**
  1. Abrir el Diccionario y buscar "Bicicleta Estática".
  2. Abrir su detalle.
  3. Abrir el formulario de crear ejercicio y revisar las categorías.
- **Resultado esperado:** El ejercicio aparece con su imagen, categoría Cardio y equipamiento Bicicleta Estática, sin zonas musculares, porcentaje de peso corporal ni dificultad. El formulario ofrece solo Empuje, Jalón y Pierna. Los demás ejercicios conservan su categoría.

### QA-02: Composición de la bicicleta en el plan por defecto

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-55.02, RN-1, RN-7
- **Precondiciones:** D1.
- **Datos de prueba:**

  | Rutina | Bicicleta esperada |
  | --- | --- |
  | 1 | Zona 2, 15 min |
  | 2 | Sin bicicleta |
  | 3 | Muy suave, 5 min, opcional |
  | 4 | Zona 2, 15 min |
  | 5 | Suave, 15 min |
  | 6 | Muy suave, 5 min, opcional |

- **Pasos:**
  1. Abrir el detalle de cada rutina del plan.
- **Resultado esperado:** Cada rutina muestra la bicicleta de la tabla como último ejercicio. Los ejercicios de pesas conservan orden, series, repeticiones e implemento.

### QA-03: La bicicleta sigue a la rutina al cambiar de día

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** CA-55.02
- **Precondiciones:** D1.
- **Pasos:**
  1. Reasignar la Rutina 1 al martes.
  2. Abrir el preview del martes.
- **Resultado esperado:** El preview del martes muestra la Rutina 1 con su bicicleta de 15 min al final.

### QA-04: La bicicleta en el preview y en la sesión

- **Tipo:** Estado UI
- **Prioridad:** Alta
- **Cubre:** CA-55.03, RN-1, RN-3
- **Precondiciones:** D1.
- **Datos de prueba:**

  | Rutina | Texto esperado |
  | --- | --- |
  | 1 | 15 min, Zona 2 |
  | 3 | 5 min, Muy suave, Opcional |

- **Pasos:**
  1. Abrir el preview de la rutina.
  2. Iniciar la sesión y revisar la lista.
- **Resultado esperado:** La bicicleta aparece al final con el texto esperado, sin series, repeticiones, peso ni RIR. El avance cuenta solo los ejercicios de pesas.

### QA-05: La cuenta regresiva llega a cero

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-55.04, RN-3, RN-5
- **Precondiciones:** D2.
- **Pasos:**
  1. Abrir la bicicleta y pulsar Iniciar.
  2. Esperar 15 minutos con la pantalla encendida.
- **Resultado esperado:** La cuenta baja de 15:00 a 00:00. Al terminar suena y vibra, guarda 15:00 y marca la bicicleta como terminada, sin pedir datos. No hay opción de pausa.

### QA-06: Guía según el tipo de sesión

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** CA-55.04
- **Precondiciones:** D1.
- **Datos de prueba:**

  | Rutina | Guía esperada |
  | --- | --- |
  | 1 | 75 a 85 RPM, resistencia baja a media. Respiración agitada, pero puedes decir frases cortas. |
  | 5 | Ritmo cómodo y continuo, resistencia baja. Esfuerzo 6 de 10. |
  | 3 | Pedaleo muy ligero para soltar las piernas. |

- **Pasos:**
  1. Iniciar la sesión de cada rutina y abrir la bicicleta.
- **Resultado esperado:** La pantalla muestra la guía de la tabla.

### QA-07: La cuenta sigue en segundo plano

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-55.05
- **Precondiciones:** D2, en un dispositivo real, con música en otra aplicación.
- **Datos de prueba:**

  | Situación | Duración |
  | --- | --- |
  | Teléfono bloqueado | 5 min |
  | Otra aplicación abierta | 5 min |
  | Otra pantalla de Tension | 1 min |

- **Pasos:**
  1. Iniciar la bicicleta.
  2. Pasar por cada situación de la tabla.
  3. Tocar la notificación.
  4. Bloquear el teléfono hasta que la cuenta termine.
- **Resultado esperado:** La notificación muestra el tiempo restante y al tocarla se abre la cuenta. El tiempo coincide con el reloj externo. El aviso final suena y vibra con el teléfono bloqueado. La música no se detiene.

### QA-08: Detener y guardar el tiempo real

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-55.06, RN-4
- **Precondiciones:** D2.
- **Pasos:**
  1. Iniciar la bicicleta y pulsar Detener a los 10:00.
  2. Esperar 20 segundos y pulsar Guardar.
- **Resultado esperado:** El sistema pregunta "¿Terminar con 10:00?". Guarda 10:00, no 10:20, y marca la bicicleta como terminada.

### QA-09: Seguir pedaleando no pierde tiempo

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** CA-55.06
- **Precondiciones:** D2.
- **Pasos:**
  1. Pulsar Detener a los 10:00.
  2. Esperar 20 segundos y pulsar Seguir pedaleando.
- **Resultado esperado:** La cuenta continúa y muestra 4:40 restantes.

### QA-10: La cuenta termina con la pregunta abierta

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** CA-55.06
- **Precondiciones:** D2.
- **Pasos:**
  1. Pulsar Detener a los 14:50.
  2. No responder durante 10 segundos.
- **Resultado esperado:** La pregunta se cierra, suena el aviso y se guardan 15:00.

### QA-11: Tiempo mínimo de registro

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** CA-55.13, RN-4
- **Precondiciones:** D2.
- **Datos de prueba:**

  | Tiempo al detener | Resultado |
  | --- | --- |
  | 0:59 | No guarda; la bicicleta queda disponible |
  | 1:00 | Guarda 1:00 y termina la bicicleta |

- **Pasos:**
  1. Iniciar la bicicleta.
  2. Detenerla en el tiempo de la tabla.
- **Resultado esperado:** Se cumple el resultado de la tabla.

### QA-12: Bicicleta en el resumen y el historial

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-55.07
- **Precondiciones:** D2.
- **Datos de prueba:**

  | Bicicleta | Texto esperado |
  | --- | --- |
  | Detenida a los 10:00 | Zona 2: 10:00 de 15:00 |
  | Completa | Zona 2: 15:00 de 15:00 |
  | No realizada | Sin bloque de cardio |

- **Pasos:**
  1. Hacer la bicicleta según la tabla y cerrar la sesión.
  2. Revisar el resumen y luego el detalle en el historial.
- **Resultado esperado:** Ambas pantallas muestran el texto de la tabla en un bloque separado de las pesas. Si no se hizo, no hay ningún reproche.

### QA-13: No hacer la bicicleta no castiga

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-55.08, RN-2
- **Precondiciones:** D2, y otra igual con la Rutina 3 (bicicleta opcional).
- **Datos de prueba:**

  | Rutina | Bicicleta |
  | --- | --- |
  | 1 | No realizada |
  | 1 | Detenida a los 10:00 |
  | 3 | No realizada |

- **Pasos:**
  1. Cerrar la sesión.
  2. Comparar estado, adherencia, alertas y árbol con la misma sesión y la bicicleta completa.
- **Resultado esperado:** La sesión queda Completada y los cuatro valores son iguales en todos los casos.

### QA-14: Las estadísticas de pesas no cambian

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-55.09
- **Precondiciones:** Dos instalaciones con las mismas series de pesas registradas.
- **Pasos:**
  1. Completar la bicicleta solo en la primera.
  2. Cerrar ambas sesiones y comparar tonelaje, volumen, RIR promedio, progresión, 1RM estimado y alertas.
- **Resultado esperado:** Todos los valores son idénticos.

### QA-15: Cerrar la sesión con la cuenta en marcha

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** CA-55.10
- **Precondiciones:** D2.
- **Datos de prueba:**

  | Tiempo transcurrido | Opciones |
  | --- | --- |
  | 6:00 | Guardar 6:00 o seguir pedaleando |
  | 0:40 | Cerrar sin guardar la bicicleta o seguir pedaleando |

- **Pasos:**
  1. Iniciar la bicicleta e intentar cerrar la sesión en el tiempo de la tabla.
- **Resultado esperado:** El sistema muestra las opciones de la tabla antes de cerrar. Nunca descarta minutos en silencio.

### QA-16: No se cierra una sesión solo con bicicleta

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** CA-55.11, RN-6
- **Precondiciones:** Sesión de la Rutina 1 iniciada, sin series de pesas.
- **Pasos:**
  1. Completar la bicicleta.
  2. Intentar cerrar la sesión.
  3. Registrar una serie de pesas e intentarlo de nuevo.
- **Resultado esperado:** Al principio el cierre está deshabilitado. Después de la serie se habilita.

### QA-17: La bicicleta del plan no se modifica

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** CA-55.12
- **Precondiciones:** D1.
- **Datos de prueba:**

  | Lugar | Resultado |
  | --- | --- |
  | Plan de la Rutina 1 | Bicicleta sin opciones de editar, mover ni retirar |
  | Asignar ejercicio a la Rutina 2 | Bicicleta no aparece |
  | Añadir ejercicio a la sesión | Bicicleta no aparece |
  | Alternativas de un puesto | Bicicleta no aparece |
  | Asignar Curl Martillo a la Rutina 1 | Sigue sin permitirse |

- **Pasos:**
  1. Revisar cada lugar de la tabla.
- **Resultado esperado:** Se cumple el resultado de la tabla.

### QA-18: El teléfono cierra la aplicación durante la cuenta

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** CA-55.14
- **Precondiciones:** D2, en un dispositivo real.
- **Datos de prueba:**

  | Se cierra en | Se reabre en | Resultado |
  | --- | --- | --- |
  | 5:00 | 8:00 | Quedan 7:00 y la cuenta sigue |
  | 5:00 | 16:00 | Bicicleta terminada con 15:00 |

- **Pasos:**
  1. Iniciar la bicicleta.
  2. Forzar que el sistema cierre la aplicación y reabrirla según la tabla.
- **Resultado esperado:** Se cumple el resultado de la tabla.

### QA-19: El teléfono se apaga durante la cuenta

- **Tipo:** Borde
- **Prioridad:** Baja
- **Cubre:** CA-55.14
- **Precondiciones:** D2, en un dispositivo real.
- **Pasos:**
  1. Iniciar la bicicleta y apagar el teléfono a los 5:00.
  2. Encenderlo y abrir la aplicación.
- **Resultado esperado:** La cuenta se perdió, no hay registro y la bicicleta puede iniciarse de nuevo.

### QA-20: Sin permiso de notificaciones

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** CA-55.15
- **Precondiciones:** D2, con las notificaciones denegadas.
- **Pasos:**
  1. Iniciar la bicicleta.
  2. Bloquear el teléfono hasta que termine.
  3. Iniciar la bicicleta en la siguiente sesión.
- **Resultado esperado:** El sistema informa una vez que no se verá el tiempo restante fuera de la aplicación. La cuenta termina a tiempo, suena y vibra. En la segunda sesión no repite el mensaje.

### QA-21: El cronómetro ascendente se conserva

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** CA-55.16
- **Precondiciones:** Ejercicio isométrico *Plancha* (30 a 45 s), creado para la prueba y añadido a la sesión.
- **Pasos:**
  1. Registrar una serie y dejar correr el cronómetro.
- **Resultado esperado:** Cuenta de 0 a 45 segundos y se detiene solo, como en HU-22.

### QA-22: Respaldo con bicicletas registradas

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-55.17
- **Precondiciones:** Dos sesiones cerradas: una bicicleta de 15:00 y otra de 10:00.
- **Pasos:**
  1. Exportar un respaldo.
  2. Reinstalar la aplicación y restaurarlo.
  3. Intentar restaurar un respaldo generado antes de esta historia.
- **Resultado esperado:** El primero recupera los dos registros con tipo, tiempo realizado y previsto. El segundo se rechaza con un mensaje explícito.

### QA-23: Descarte de los minutos de una sesión sin pesas

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** CA-55.11, RN-6
- **Precondiciones:** Sesión de la Rutina 1 iniciada, con 10:00 de bicicleta guardados y sin series de pesas.
- **Datos de prueba:**

  | Acción | Resultado |
  | --- | --- |
  | "Hoy no entreno" y Volver a la sesión | La sesión y los 10:00 se conservan |
  | "Hoy no entreno" y Descartar | La sesión y los 10:00 se eliminan |
  | Abrir la aplicación al día siguiente | La sesión y los 10:00 se eliminaron, sin aviso |

- **Pasos:**
  1. Hacer la acción de la tabla.
  2. Revisar la sesión y el historial.
- **Resultado esperado:** Al marcar "Hoy no entreno" aparece "Perderás 10:00 de bicicleta: sin una serie de pesas la sesión no se guarda". Se cumple el resultado de la tabla.

---

**Total de casos:** 23
