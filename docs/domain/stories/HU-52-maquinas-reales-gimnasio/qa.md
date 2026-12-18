# Casos de Prueba — Historia #52: Las máquinas reales de mi gimnasio

**Historia:** [historia.md](./historia.md) | **Autor:** esteban.colorado | **Fecha:** 2026-12-17

## Alcance de las Pruebas

Se prueba el resultado de la inicialización sobre instalación fresca:
- catálogo de 33 implementos, sin "Máquina" y con las 19 máquinas específicas en su orden;
- reemplazo uno a uno en los 21 ejercicios (101 relaciones);
- renombrado de *Remo Unilateral Polea Baja* a *Remo Gironda Unilateral*;
- sugeridos nuevos del plan por defecto y su preselección en el registro de serie.

También se prueba la creación de implementos desde el formulario de creación de ejercicio:
- flujo principal, disponibilidad posterior y orden de creación;
- validaciones del nombre: obligatorio, hasta 50 caracteres, único y normalizado, con mensajes que desaparecen al editar el campo;
- legibilidad, cancelaciones y comportamiento de carga;
- máquinas compartidas, historial, métricas, 1RM y respaldo de la misma versión.

Por último se revisa la documentación.

Fuera de alcance:
- editar o eliminar implementos (RN-7);
- migrar historial o implementos, y restaurar respaldos generados antes de esta historia o sobre datos que ya contienen el mismo implemento: la aplicación está en beta y cada actualización se instala limpia (RN-9);
- las reglas de progresión y alertas, que no cambian;
- las reglas de guardado de ejercicio de HU-03, HU-39 y HU-46, que solo se ejercen en su camino de éxito.

## Precondiciones y Datos Base

- **D1 — Instalación fresca:** aplicación recién instalada, sin base de datos previa (RN-9). La inicialización crea el catálogo de implementos, el catálogo de ejercicios y el plan por defecto.
- **D2 — Catálogo de implementos esperado (33):**
  - **19 máquinas específicas**, en el orden de la tabla de CA-52.01: Máquina Dual de Abducción y Aducción, Máquina Hack Squat, Máquina Prensa de 45°, Máquina Flexo-Extensión de Pierna Dual, Máquina Remo T, Máquina V-Squat, Máquina Contractor, Máquina de Vuelos Posteriores, Máquina de Crunch Abdominal, Máquina de Curl Predicador, Máquina de Elevaciones Laterales, Máquina Hip Thrust, Máquina de Press Inclinado, Máquina de Press de Pecho, Máquina de Press de Hombro, Máquina de Jalón al Pecho, Máquina de Pull-Over, Máquina de Remo Sentado, Máquina de Dominadas Asistidas.
  - **14 sin cambio:** Máquina Smith, Polea, Barra, Barra Fija, Mancuerna, Pesa Rusa, Banda Elástica, Peso Corporal, Peso Añadido, Barra EZ, TRX/Suspensión, Balón Medicinal, Rodillo de Abdomen, Paralelas/Dip Station.
- **D3 — Ejercicio de prueba creado por El Ejecutante:** *Patada de Glúteo*, categoría Pierna, zona Glúteo Mayor, que no es de peso corporal. Se crea en QA-06 con los implementos Mancuerna y **Máquina Glúteo Patada** (implemento creado en el diálogo).
- **D4 — Sesiones de referencia del plan por defecto:** Rutina 1 (lunes, Push), Rutina 2 (martes, Pull — Foco Dorsal Ancho), Rutina 3 (miércoles, Lower), Rutina 5 (viernes, Pull), Rutina 6 (sábado, Lower).
- **D5 — Nombres para los límites de longitud** (se cuentan sobre el nombre normalizado, como se guarda: sin espacios al inicio ni al final y con los espacios repetidos reducidos a uno):

  | Longitud | Nombre |
  |---|---|
  | 49 | Máquina de Patada de Glúteo de Pie con Polea Baja |
  | 50 | Máquina de Patada de Glúteo de Pie con Polea Doble |
  | 51 | Máquina de Patada de Glúteo de Pie con Poleas Bajas |

## Matriz de Cobertura

| Criterio / Regla | Casos |
|---|---|
| CA-52.01 — Catálogo de 33 implementos con 19 máquinas específicas en orden | QA-01 |
| CA-52.02 — Reemplazo uno a uno en 21 ejercicios, 101 relaciones | QA-02 |
| CA-52.03 — Renombrado a Remo Gironda Unilateral | QA-03 |
| CA-52.04 — Sugeridos del plan por defecto y preselección | QA-04, QA-05 |
| CA-52.05 — Crear implemento desde el formulario de ejercicio | QA-06, QA-07, QA-08 |
| CA-52.06 — Nombre obligatorio y de hasta 50 caracteres | QA-10, QA-11, QA-12 |
| CA-52.07 — Nombre único; los mensajes desaparecen al editar | QA-13, QA-14, QA-15 |
| CA-52.08 — Nombre normalizado y legible | QA-16, QA-17 |
| CA-52.09 — Carga del implemento nuevo | QA-18, QA-19 |
| CA-52.10 — Cancelar creación de ejercicio o diálogo | QA-20, QA-21 |
| CA-52.11 — Máquina de Dominadas Asistidas sin captura de carga | QA-22 |
| CA-52.12 — Máquina compartida, historiales separados | QA-23 |
| CA-52.13 — Implementos creados en historial, métricas y respaldo | QA-24, QA-25 |
| CA-52.14 — Documentación y pruebas actualizadas | QA-26 |
| RN-1 — Implementos atómicos, sin "Máquina" genérica | QA-01, QA-02, QA-04 |
| RN-2 — Una máquina sirve a varios ejercicios | QA-02, QA-23 |
| RN-3 — La Contractor no sirve para vuelos posteriores | QA-02 |
| RN-4 — Reemplazo uno a uno | QA-02 |
| RN-5 — Renombrar no es duplicar | QA-03 |
| RN-6 — El sugerido preselecciona, no impone | QA-05 |
| RN-7 — Implementos creados por El Ejecutante | QA-06 a QA-13, QA-18, QA-19 |
| RN-8 — Dominadas asistidas sin captura de carga | QA-22 |
| RN-9 — Instalación fresca, sin migración ni respaldos previos | QA-01, QA-25 |

---

## Casos de Prueba

### QA-01: El catálogo de una instalación fresca tiene 33 implementos, en orden, y ninguno es "Máquina"

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-52.01, RN-1, RN-9
- **Precondiciones:** D1, D2
- **Pasos:**
  1. Instalar la aplicación por primera vez.
  2. Abrir el Diccionario y pulsar crear ejercicio para ver la lista de casillas de implementos.
  3. Contar los implementos y comparar nombres y orden con D2.
  4. Cerrar la aplicación, volver a abrirla y repetir los pasos 2 y 3.
- **Resultado esperado:**
  - La lista tiene exactamente **33** implementos: las 19 máquinas específicas y los 14 sin cambio de D2, cada uno una sola vez.
  - No existe ningún implemento llamado **"Máquina"**.
  - Las 19 máquinas aparecen en el orden de la tabla de CA-52.01, desde Máquina Dual de Abducción y Aducción hasta Máquina de Dominadas Asistidas. Ocupan el lugar que tenía "Máquina", **antes de Máquina Smith**.
  - Los 14 restantes conservan su orden.
  - Tras reabrir la aplicación el conteo sigue en 33, en el mismo orden y sin duplicados.

### QA-02: Cada ejercicio que admitía "Máquina" admite ahora su máquina específica y conserva el resto

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-52.02, RN-1, RN-2, RN-3, RN-4
- **Precondiciones:** D1
- **Datos de prueba:**

  | Ejercicio | Máquina específica admitida |
  |---|---|
  | Aductores | Máquina Dual de Abducción y Aducción |
  | Sentadilla Hack | Máquina Hack Squat |
  | Prensa Inclinada | Máquina Prensa de 45° |
  | Extensión de Cuádriceps | Máquina Flexo-Extensión de Pierna Dual |
  | Curl de Isquiotibiales Sentado | Máquina Flexo-Extensión de Pierna Dual |
  | Remo T Inclinado | Máquina Remo T |
  | Sentadilla Squat | Máquina V-Squat |
  | Elevación de Pantorrilla de Pie | Máquina V-Squat (y Máquina Smith) |
  | Aperturas | Máquina Contractor |
  | Vuelos Posteriores (Pájaros) | Máquina de Vuelos Posteriores |
  | Crunch Abdominal | Máquina de Crunch Abdominal |
  | Curl de Predicador | Máquina de Curl Predicador |
  | Elevación Lateral | Máquina de Elevaciones Laterales |
  | Hip Thrust | Máquina Hip Thrust (y Barra, Mancuerna, Máquina Smith) |
  | Press de Banca Inclinado | Máquina de Press Inclinado |
  | Press de Banca Plano | Máquina de Press de Pecho |
  | Press Militar | Máquina de Press de Hombro |
  | Jalón al Pecho | Máquina de Jalón al Pecho |
  | Pull-Over | Máquina de Pull-Over |
  | Remo Gironda | Máquina de Remo Sentado |
  | Dominadas | Máquina de Dominadas Asistidas |

- **Pasos:**
  1. Instalar la aplicación por primera vez.
  2. Abrir en el Diccionario el detalle de cada uno de los 21 ejercicios de la tabla.
  3. Revisar los implementos admitidos y compararlos con los de la versión anterior, donde figuraba "Máquina".
  4. Recorrer el detalle de todos los ejercicios del Diccionario.
- **Resultado esperado:**
  - Cada uno de los 21 ejercicios admite la máquina específica de la tabla en lugar de "Máquina". Conserva el resto de sus implementos y la misma cantidad de implementos que antes: no gana ni pierde opciones.
  - *Elevación de Pantorrilla de Pie* admite exactamente Máquina V-Squat y Máquina Smith.
  - *Hip Thrust* admite exactamente Barra, Máquina Hip Thrust, Mancuerna y Máquina Smith.
  - Máquina Flexo-Extensión de Pierna Dual es **un solo** implemento que aparece en *Extensión de Cuádriceps* y en *Curl de Isquiotibiales Sentado*. Máquina V-Squat es un solo implemento que aparece en *Sentadilla Squat* y en *Elevación de Pantorrilla de Pie*.
  - *Vuelos Posteriores (Pájaros)* **no** admite Máquina Contractor; *Aperturas* sí.
  - Ningún ejercicio del Diccionario admite "Máquina" y todos tienen al menos un implemento.
  - El total de relaciones ejercicio–implemento es **101**.

### QA-03: Remo Gironda Unilateral es el mismo ejercicio que Remo Unilateral Polea Baja, con nombre nuevo

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-52.03, RN-5
- **Precondiciones:** D1
- **Pasos:**
  1. Instalar la aplicación por primera vez.
  2. Buscar "Remo" en el Diccionario.
  3. Abrir el detalle de *Remo Gironda Unilateral*.
  4. Abrir el detalle de la versión v1 de la Rutina 2 (Pull — Foco Dorsal Ancho).
- **Resultado esperado:**
  - Existe *Remo Gironda Unilateral* y **no** existe ningún ejercicio llamado "Remo Unilateral Polea Baja".
  - No hay un remo duplicado: el número de ejercicios del Diccionario es el mismo que antes del cambio. *Remo Gironda* (bilateral) sigue siendo un ejercicio distinto.
  - El detalle muestra su implemento **Polea** y conserva la imagen, las zonas musculares, la categoría de movimiento y la dificultad de progresión que tenía *Remo Unilateral Polea Baja*.
  - En la Rutina 2 ocupa el **segundo puesto**, con **3 × 8-12** y "Sugerido: Polea".

### QA-04: El plan por defecto sugiere las máquinas específicas y conserva el resto de HU-50

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-52.04, RN-1
- **Precondiciones:** D1, D4
- **Datos de prueba:**

  | Rutina | Puesto | Sugerido anterior | Sugerido esperado |
  |---|---|---|---|
  | 1 y 4 | Aperturas | Máquina | Máquina Contractor |
  | 3 y 6 | Elevación de Pantorrilla de Pie | Máquina | Máquina V-Squat |
  | 6 | Hip Thrust | Mancuerna | Barra |
  | 3 y 6 | Aductores | Máquina | Máquina Dual de Abducción y Aducción |
  | 3 | Sentadilla Hack | Máquina | Máquina Hack Squat |
  | 3 | Prensa Inclinada | Máquina | Máquina Prensa de 45° |
  | 3 | Extensión de Cuádriceps | Máquina | Máquina Flexo-Extensión de Pierna Dual |
  | 6 | Curl de Isquiotibiales Sentado | Máquina | Máquina Flexo-Extensión de Pierna Dual |
  | 5 | Remo T Inclinado | Máquina | Máquina Remo T |

- **Pasos:**
  1. Instalar la aplicación por primera vez.
  2. Abrir el Plan y el detalle de versión de cada una de las 6 rutinas.
  3. Comparar el sugerido de cada puesto de la tabla.
  4. Comparar el resto del plan con el que dejó HU-50.
- **Resultado esperado:**
  - Cada puesto de la tabla muestra el sugerido esperado, en todas las rutinas indicadas.
  - Ningún puesto del plan sugiere "Máquina".
  - El resto del plan queda igual que en HU-50: 6 rutinas, 35 asignaciones, mismo orden, mismas series, rango 8-12, 4 slots duales y los demás sugeridos sin cambio.

### QA-05: Al registrar una serie, el selector preselecciona el sugerido nuevo sin imponerlo

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-52.04, RN-6
- **Precondiciones:** D1, D4
- **Datos de prueba:**

  | Sesión | Ejercicio | Preseleccionado esperado | Implemento elegido al cambiar | Serie registrada |
  |---|---|---|---|---|
  | Rutina 1 | Aperturas | Máquina Contractor | Mancuerna | 14 kg × 10 |
  | Rutina 3 | Elevación de Pantorrilla de Pie | Máquina V-Squat | Máquina Smith | 60 kg × 12 |
  | Rutina 6 | Hip Thrust | Barra | Máquina Hip Thrust | 70 kg × 10 |

- **Pasos:**
  1. Iniciar la sesión indicada y abrir el registro de serie del ejercicio.
  2. Revisar el implemento preseleccionado y las opciones del selector.
  3. Cambiar al implemento de la columna "elegido al cambiar" y registrar la serie.
- **Resultado esperado:**
  - El selector abre con el implemento de la columna "preseleccionado esperado".
  - El selector ofrece todos los implementos que admite el ejercicio, por ejemplo Máquina Contractor, Mancuerna y Polea en *Aperturas*.
  - El cambio se acepta sin restricción y la serie queda registrada con el implemento elegido, no con el sugerido.

### QA-06: Crear un implemento desde el formulario de ejercicio lo deja marcado y permite guardar el ejercicio

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-52.05, RN-7
- **Precondiciones:** D1
- **Datos de prueba:**

  | Campo | Valor | Nota |
  |---|---|---|
  | Nombre del ejercicio | Patada de Glúteo | D3 |
  | Categoría | Pierna | |
  | Implemento marcado antes | Mancuerna | |
  | Nombre del implemento | Máquina Glúteo Patada | Ejemplo de CA-52.05 |
  | Zona | Glúteo Mayor | |

- **Pasos:**
  1. Abrir crear ejercicio, escribir el nombre, elegir la categoría y marcar Mancuerna.
  2. Pulsar **"+ Nuevo implemento"**, la acción secundaria que aparece al final de la lista de implementos.
  3. Revisar el diálogo.
  4. Escribir "Máquina Glúteo Patada" y pulsar **"Crear"**.
  5. Desmarcar y volver a marcar Mancuerna, elegir la zona y pulsar "Guardar ejercicio".
  6. Abrir el detalle de *Patada de Glúteo*.
- **Resultado esperado:**
  - El diálogo muestra el título "Nuevo implemento", el campo "Nombre del implemento" y los botones "Crear" y "Cancelar".
  - Al pulsar "Crear", el diálogo se cierra y "Máquina Glúteo Patada" aparece al final de la lista, después de los 33 implementos sembrados, con su casilla **marcada**. Mancuerna sigue marcada.
  - Las casillas se pueden seguir marcando y desmarcando.
  - El ejercicio se guarda con las reglas vigentes (HU-03, HU-39, HU-46). Su detalle muestra los implementos Mancuerna y Máquina Glúteo Patada.

### QA-07: El implemento creado queda disponible para los ejercicios siguientes, en orden de creación

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-52.05, RN-7
- **Precondiciones:** D1. QA-06 ejecutado (existe Máquina Glúteo Patada).
- **Datos de prueba:**

  | Campo | Valor | Nota |
  |---|---|---|
  | Ejercicio | Hiperextensión de Cadera | Categoría Pierna, zona Glúteo Mayor |
  | Implemento nuevo | Banco Romano | Segundo implemento creado |

- **Pasos:**
  1. Cerrar la aplicación y volver a abrirla.
  2. Abrir crear ejercicio y revisar el final de la lista de implementos.
  3. Crear el implemento "Banco Romano" con "+ Nuevo implemento", completar el ejercicio y guardarlo.
  4. Abrir crear ejercicio de nuevo y revisar la lista.
- **Resultado esperado:**
  - En el paso 2, "Máquina Glúteo Patada" aparece al final de la lista y **sin marcar**.
  - En el paso 4, la lista termina con "Máquina Glúteo Patada" y luego "Banco Romano", en orden de creación, los dos sin marcar. Hay 35 implementos en total.
  - *Hiperextensión de Cadera* queda guardado con Banco Romano.

### QA-08: Pulsar "Crear" dos veces seguidas crea un solo implemento

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** CA-52.05, RN-7
- **Precondiciones:** D1, sin implementos creados.
- **Datos de prueba:**

  | Campo | Valor |
  |---|---|
  | Nombre del implemento | Máquina Glúteo Patada |

- **Pasos:**
  1. Abrir crear ejercicio y pulsar "+ Nuevo implemento".
  2. Escribir el nombre y pulsar "Crear" dos veces seguidas, rápido.
  3. Revisar la lista de implementos.
- **Resultado esperado:**
  - En la lista aparece **una sola** casilla "Máquina Glúteo Patada", marcada.
  - Hay 34 implementos en total; no se crea un duplicado.

### QA-09: Solo se pueden crear implementos desde el formulario de creación de ejercicio

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** RN-7
- **Precondiciones:** D1
- **Pasos:**
  1. Abrir el Diccionario y el detalle de *Aperturas*.
  2. Iniciar la sesión de la Rutina 1 y abrir el selector de implemento de la serie de *Aperturas*.
  3. Abrir el Plan y el detalle de versión de la Rutina 1.
- **Resultado esperado:**
  - En ninguna de estas pantallas existe la opción de crear un implemento.
  - "+ Nuevo implemento" solo aparece en el formulario de creación de ejercicio (QA-06).

### QA-10: No se crea un implemento sin nombre

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** CA-52.06, RN-7
- **Precondiciones:** D1
- **Datos de prueba:**

  | Nombre del implemento | Partición |
  |---|---|
  | (vacío) | Nulo/vacío |
  | "   " (3 espacios) | Solo espacios |

- **Pasos:**
  1. Abrir crear ejercicio y pulsar "+ Nuevo implemento".
  2. Escribir el valor de la tabla y pulsar "Crear".
- **Resultado esperado:**
  - El implemento no se crea.
  - Junto al campo aparece **"Escribe el nombre del implemento"** y el diálogo sigue abierto.
  - La lista de implementos no cambia: siguen los 33.

### QA-11: Se crean los nombres de hasta 50 caracteres, contados sobre el nombre normalizado

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** CA-52.06, RN-7
- **Precondiciones:** D1, D5
- **Datos de prueba:**

  | Nombre escrito | Longitud contada | Nota |
  |---|---|---|
  | Máquina de Patada de Glúteo de Pie con Polea Baja | 49 | Máximo − 1 |
  | Máquina de Patada de Glúteo de Pie con Polea Doble | 50 | Máximo exacto |
  | "  Máquina de Patada de Glúteo de Pie con Polea Doble  " | 50 (54 escritos) | Los espacios del inicio y del final no cuentan |
  | "Máquina de Patada de Glúteo de Pie con Polea  Doble" (doble espacio interno) | 50 (51 escritos) | Se cuenta el nombre normalizado: el espacio repetido se reduce a uno |

- **Pasos:**
  1. Abrir crear ejercicio y pulsar "+ Nuevo implemento".
  2. Escribir el nombre de la tabla y pulsar "Crear".
- **Resultado esperado:**
  - El implemento se crea, el diálogo se cierra y el nombre aparece marcado al final de la lista. No se muestra ningún mensaje.
  - En las filas con espacios sobrantes, el nombre se guarda y se muestra normalizado: "Máquina de Patada de Glúteo de Pie con Polea Doble".

### QA-12: No se crea un implemento con un nombre de más de 50 caracteres

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** CA-52.06, RN-7
- **Precondiciones:** D1, D5
- **Datos de prueba:**

  | Nombre escrito | Longitud contada | Nota |
  |---|---|---|
  | Máquina de Patada de Glúteo de Pie con Poleas Bajas | 51 | Máximo + 1 |

- **Pasos:**
  1. Abrir crear ejercicio y pulsar "+ Nuevo implemento".
  2. Escribir el nombre y pulsar "Crear".
- **Resultado esperado:**
  - El implemento no se crea.
  - Junto al campo aparece **"El nombre no puede superar 50 caracteres"** y el diálogo sigue abierto.
  - La lista de implementos no cambia: siguen los 33.

### QA-13: No se crea un implemento con un nombre que ya existe, aunque difiera en mayúsculas, tildes o espacios

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** CA-52.07, RN-7
- **Precondiciones:** D1. Para las dos últimas filas, QA-06 ejecutado (existe Máquina Glúteo Patada).
- **Datos de prueba:**

  | Nombre escrito | Implemento existente | Diferencia que se ignora |
  |---|---|---|
  | Máquina Contractor | Máquina Contractor (sembrado) | Ninguna (idéntico) |
  | MÁQUINA CONTRACTOR | Máquina Contractor (sembrado) | Mayúsculas |
  | maquina  contractor | Máquina Contractor (sembrado) | Tilde y espacio repetido |
  | " Máquina Contractor " | Máquina Contractor (sembrado) | Espacios al inicio y al final |
  | polea | Polea (sembrado) | Mayúsculas |
  | maquina gluteo patada | Máquina Glúteo Patada (creado) | Mayúsculas y tildes |
  | "  MÁQUINA   Glúteo Patada" | Máquina Glúteo Patada (creado) | Espacio inicial, mayúsculas y espacios repetidos |

- **Pasos:**
  1. Abrir crear ejercicio y pulsar "+ Nuevo implemento".
  2. Escribir el nombre de la tabla y pulsar "Crear".
- **Resultado esperado:**
  - El implemento no se crea.
  - Junto al campo aparece **"Ese implemento ya existe"** y el diálogo sigue abierto.
  - La lista de implementos no cambia.

### QA-14: Se crean los nombres parecidos a uno existente pero distintos, y también los genéricos

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** CA-52.07 (límite de la comparación), nota de orden de la lista
- **Precondiciones:** D1
- **Datos de prueba:**

  | Nombre escrito | Motivo |
  |---|---|
  | Contractor | Parte de un nombre existente, pero no igual |
  | Máquina Contractor Inclinada | Contiene un nombre existente y añade palabras |
  | Máquina | Nombre genérico; ya no existe en el catálogo y la HU no restringe los genéricos |

- **Pasos:**
  1. Abrir crear ejercicio y pulsar "+ Nuevo implemento".
  2. Escribir el nombre de la tabla y pulsar "Crear".
- **Resultado esperado:**
  - El implemento se crea, el diálogo se cierra y el nombre aparece marcado al final de la lista. No se muestra ningún mensaje.

### QA-15: Los mensajes de validación desaparecen en cuanto se edita el campo

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** CA-52.07 (desaparición de los mensajes de CA-52.06 y CA-52.07)
- **Precondiciones:** D1, D5
- **Datos de prueba:**

  | Nombre escrito antes de "Crear" | Mensaje mostrado | Edición posterior del campo |
  |---|---|---|
  | (vacío) | Escribe el nombre del implemento | Escribir "B" |
  | Máquina de Patada de Glúteo de Pie con Poleas Bajas (51) | El nombre no puede superar 50 caracteres | Borrar la última letra |
  | MÁQUINA CONTRACTOR | Ese implemento ya existe | Añadir " Inclinada" al final |

- **Pasos:**
  1. Abrir crear ejercicio y pulsar "+ Nuevo implemento".
  2. Escribir el nombre de la tabla y pulsar "Crear".
  3. Comprobar que aparece el mensaje de la tabla.
  4. Hacer la edición de la tabla, sin pulsar "Crear".
- **Resultado esperado:**
  - Con la primera edición del campo el mensaje desaparece, sin esperar a pulsar "Crear" de nuevo.
  - El diálogo sigue abierto, con el texto editado en el campo.

### QA-16: El nombre se guarda sin espacios sobrantes

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** CA-52.08
- **Precondiciones:** D1
- **Datos de prueba:**

  | Nombre escrito | Nombre guardado y mostrado |
  |---|---|
  | "   Banco Romano" | Banco Romano |
  | "Banco Scott   " | Banco Scott |
  | "Máquina   Glúteo    Patada" | Máquina Glúteo Patada |

- **Pasos:**
  1. Crear cada implemento de la tabla con "+ Nuevo implemento".
  2. Revisar cómo aparece en la lista.
  3. Intentar crear otra vez "Banco Romano", escrito sin espacios sobrantes.
- **Resultado esperado:**
  - Cada implemento aparece con el nombre de la columna "guardado y mostrado": sin espacios al inicio ni al final y con los espacios repetidos reducidos a uno.
  - En el paso 3 aparece "Ese implemento ya existe", porque el nombre se guardó normalizado.

### QA-17: Un nombre largo se muestra en hasta 2 líneas antes de la elipsis

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** CA-52.08
- **Precondiciones:** D1, D3 (ejercicio *Patada de Glúteo*), D5.
- **Datos de prueba:**

  | Nombre del implemento | Nota |
  |---|---|
  | Máquina Dual de Abducción y Aducción | Sembrado; en el preview ocupa 2 líneas completas |
  | Máquina de Patada de Glúteo de Pie con Polea Doble | Creado; 50 caracteres, el máximo admitido |

- **Pasos:**
  1. Crear el implemento de 50 caracteres desde el formulario de *Patada de Glúteo*, dejarlo marcado y guardar el ejercicio.
  2. Revisar el nombre en la lista del formulario de ejercicio.
  3. Abrir el detalle del ejercicio.
  4. Iniciar una sesión de la Rutina 3, añadir *Patada de Glúteo*, elegir el implemento de 50 caracteres en el selector de la serie y registrar 30 kg × 12.
  5. Abrir el historial del ejercicio.
- **Resultado esperado:**
  - En los cuatro lugares (formulario, detalle, selector e historial), cada nombre ocupa como máximo 2 líneas. Si no cabe, termina en elipsis, sin superponerse a otros elementos (HU-28).

### QA-18: El implemento creado pide carga externa en un ejercicio que no es de peso corporal

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-52.09, RN-7
- **Precondiciones:** D3 (*Patada de Glúteo* con Máquina Glúteo Patada).
- **Datos de prueba:**

  | Campo | Valor |
  |---|---|
  | Implemento | Máquina Glúteo Patada |
  | Peso | 40 kg |
  | Repeticiones | 12 |

- **Pasos:**
  1. Iniciar una sesión de la Rutina 3 y añadir *Patada de Glúteo*.
  2. Elegir Máquina Glúteo Patada en el selector de la serie.
  3. Registrar la serie con los datos.
- **Resultado esperado:**
  - El formulario muestra el campo de peso y pide la carga externa, igual que con Máquina Contractor, Barra o Polea.
  - La serie se registra con 40 kg × 12 y el implemento Máquina Glúteo Patada.
  - No aparece ningún comportamiento propio de Peso Corporal ni de Peso Añadido.

### QA-19: El implemento creado no habilita la captura de carga en un ejercicio de peso corporal

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** CA-52.09, RN-7
- **Precondiciones:** D1
- **Datos de prueba:**

  | Campo | Valor | Nota |
  |---|---|---|
  | Ejercicio | Flexiones con Pies Elevados | Categoría Empuje, de peso corporal según el formulario vigente (HU-39) |
  | Implementos marcados | Peso Corporal, Peso Añadido y los creados de la tabla siguiente | |

  | Implemento creado | Nota |
  |---|---|
  | Cajón de Step | Nombre neutro |
  | Chaleco Lastrado | Su nombre sugiere lastre, pero no adquiere el comportamiento de Peso Añadido |

- **Pasos:**
  1. Crear el ejercicio y, en su formulario, crear los dos implementos con "+ Nuevo implemento". Guardar el ejercicio.
  2. Iniciar una sesión de la Rutina 1 y añadir *Flexiones con Pies Elevados*.
  3. Elegir cada implemento creado en el selector de la serie y registrar 12 repeticiones.
  4. Elegir Peso Añadido en el selector.
- **Resultado esperado:**
  - Con Cajón de Step y con Chaleco Lastrado, el formulario **no** habilita la captura de carga y la serie se registra solo con repeticiones.
  - Solo con Peso Añadido se habilita la captura de carga.
  - Ningún implemento creado se comporta como Peso Corporal ni como Peso Añadido (HU-39, HU-49).

### QA-20: Cancelar la creación del ejercicio conserva el implemento creado

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** CA-52.10
- **Precondiciones:** D1
- **Datos de prueba:**

  | Campo | Valor |
  |---|---|
  | Ejercicio (no se guarda) | Abducción de Cadera en Polea |
  | Implemento creado | Tobillera para Polea |

- **Pasos:**
  1. Abrir crear ejercicio, escribir el nombre y crear "Tobillera para Polea" con "+ Nuevo implemento".
  2. Cancelar la creación del ejercicio sin guardarlo, por ejemplo con la flecha de volver.
  3. Buscar "Abducción de Cadera en Polea" en el Diccionario.
  4. Abrir crear ejercicio otra vez.
- **Resultado esperado:**
  - *Abducción de Cadera en Polea* no existe en el Diccionario.
  - "Tobillera para Polea" sigue en la lista de implementos, al final y sin marcar, disponible para otros ejercicios.

### QA-21: Cancelar el diálogo "Nuevo implemento" no crea nada

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** CA-52.10
- **Precondiciones:** D1, formulario de crear ejercicio abierto con Mancuerna marcada.
- **Datos de prueba:**

  | Estado del diálogo antes de "Cancelar" |
  |---|
  | Nombre "Rueda Abdominal Doble" escrito |
  | Nombre vacío |
  | Nombre "maquina contractor" escrito y mensaje "Ese implemento ya existe" visible |

- **Pasos:**
  1. Pulsar "+ Nuevo implemento" y dejar el diálogo en el estado de la tabla.
  2. Pulsar "Cancelar".
- **Resultado esperado:**
  - El diálogo se cierra sin cambios: la lista sigue con los mismos implementos y Mancuerna sigue siendo la única casilla marcada.
  - "Rueda Abdominal Doble" no existe en la lista.

### QA-22: Dominadas con la Máquina de Dominadas Asistidas no pide carga; solo Peso Añadido habilita el lastre

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-52.11, RN-8
- **Precondiciones:** D1, D4
- **Datos de prueba:**

  | Implemento elegido en *Dominadas* | Captura de carga esperada | Serie registrada |
  |---|---|---|
  | Máquina de Dominadas Asistidas | No (el contrapeso resta esfuerzo) | 10 repeticiones |
  | Peso Añadido | Sí (lastre) | 10 kg × 8 |

- **Pasos:**
  1. Iniciar la sesión de la Rutina 2 y cambiar el slot dual Jalón al Pecho / Dominadas a *Dominadas*.
  2. Elegir cada implemento de la tabla en el selector y registrar la serie.
- **Resultado esperado:**
  - Con Máquina de Dominadas Asistidas el formulario no muestra el campo de peso, igual que hacía "Máquina" (CA-39.05).
  - Con Peso Añadido el formulario sí habilita la captura del lastre.

### QA-23: Una máquina compartida lleva un historial separado por ejercicio

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-52.12, RN-2
- **Precondiciones:** D1, D4
- **Datos de prueba:**

  | Máquina compartida | Ejercicio | Sesión | Series registradas |
  |---|---|---|---|
  | Máquina Flexo-Extensión de Pierna Dual | Extensión de Cuádriceps | Rutina 3 | 3 × 10 con 50 kg |
  | Máquina Flexo-Extensión de Pierna Dual | Curl de Isquiotibiales Sentado | Rutina 6 | 3 × 12 con 35 kg |
  | Máquina V-Squat | Sentadilla Squat (añadido a la sesión) | Rutina 3 | 3 × 10 con 60 kg |
  | Máquina V-Squat | Elevación de Pantorrilla de Pie | Rutina 6 | 3 × 12 con 80 kg |

- **Pasos:**
  1. Registrar las series de la tabla en sus sesiones.
  2. Abrir el historial, la progresión y el 1RM estimado de cada uno de los cuatro ejercicios.
- **Resultado esperado:**
  - Cada ejercicio muestra solo sus propias series con la máquina compartida. Por ejemplo, el historial de *Extensión de Cuádriceps* no incluye las series de 35 kg de *Curl de Isquiotibiales Sentado*.
  - La progresión y el 1RM de cada ejercicio se calculan solo con sus propias series, como par ejercicio–implemento (HU-40).

### QA-24: El implemento creado aparece en el historial, las métricas y el 1RM como cualquier otro

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-52.13
- **Precondiciones:** D3. QA-18 ejecutado (serie de 40 kg × 12 con Máquina Glúteo Patada).
- **Datos de prueba:**

  | Sesión | Implemento | Serie |
  |---|---|---|
  | 2.ª sesión de la Rutina 3 | Máquina Glúteo Patada | 45 kg × 10 |
  | 2.ª sesión de la Rutina 3 | Mancuerna | 12 kg × 12 |

- **Pasos:**
  1. Registrar las series de la tabla en *Patada de Glúteo*.
  2. Abrir el historial del ejercicio.
  3. Abrir las métricas y el 1RM estimado del ejercicio.
- **Resultado esperado:**
  - El historial muestra las series con el nombre "Máquina Glúteo Patada", junto a las de Mancuerna.
  - La progresión, los récords y el 1RM se llevan por separado para (Patada de Glúteo, Máquina Glúteo Patada) y para (Patada de Glúteo, Mancuerna). El implemento creado se trata igual que uno sembrado.

### QA-25: El respaldo incluye el implemento creado y la restauración lo recupera con su nombre

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-52.13, RN-9
- **Precondiciones:** QA-24 ejecutado en la versión de esta historia.
- **Pasos:**
  1. Generar un respaldo (HU-19).
  2. Desinstalar la aplicación e instalar la misma versión desde cero (D1).
  3. Restaurar el respaldo.
  4. Abrir crear ejercicio, el detalle de *Patada de Glúteo* y su historial.
- **Resultado esperado:**
  - "Máquina Glúteo Patada" aparece en la lista de implementos con su nombre exacto, al final y después de los 33 sembrados.
  - *Patada de Glúteo* admite Mancuerna y Máquina Glúteo Patada.
  - Las series de QA-18 y QA-24 siguen con su implemento y su historial, progresión y 1RM por par.

### QA-26: La documentación y las pruebas reflejan el catálogo, el renombrado, el plan y la creación de implementos

- **Tipo:** Positivo
- **Prioridad:** Baja
- **Cubre:** CA-52.14
- **Pasos:**
  1. Revisar `docs/architecture/domain_and_state_model.md`.
  2. Revisar `docs/architecture/architecture_blueprint.md`.
  3. Revisar `docs/architecture/interfaces_contract.md`.
  4. Revisar `requirements_specification.md`.
  5. Ejecutar la suite de pruebas automatizadas del proyecto.
- **Resultado esperado:**
  - `domain_and_state_model.md` refleja:
    - los 33 implementos, sin "Máquina";
    - las relaciones ejercicio–implemento de cada ejercicio;
    - *Remo Gironda Unilateral* en las tablas del catálogo y de categorías;
    - los sugeridos de CA-52.04;
    - la posibilidad de que El Ejecutante cree implementos.
  - `architecture_blueprint.md` refleja el catálogo de 33 implementos y la creación de implementos.
  - `interfaces_contract.md` documenta "+ Nuevo implemento" en el formulario de ejercicio:
    - las validaciones: nombre obligatorio, hasta 50 caracteres y único;
    - los mensajes "Escribe el nombre del implemento", "El nombre no puede superar 50 caracteres" y "Ese implemento ya existe";
    - que los mensajes desaparecen al editar el campo.
  - `requirements_specification.md` muestra el tipo de implemento de cada ejercicio del catálogo, sin "Máquina", y el nombre *Remo Gironda Unilateral*.
  - Las pruebas que transcriben el catálogo y el plan usan los valores de esta historia, y toda la suite termina en verde.
  - Los valores documentados coinciden con los de la instalación fresca (QA-01 a QA-04).

---

**Total de casos:** 26
