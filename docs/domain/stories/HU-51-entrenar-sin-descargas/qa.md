# Casos de Prueba — Historia #51: Entrenar sin descargas impuestas

**Historia:** [historia.md](./historia.md) | **Autor:** esteban.colorado | **Fecha:** 2026-12-17

## Alcance de las Pruebas

Se prueba, sobre instalación fresca, que la gestión de descarga desaparece por completo: ningún elemento visual ni acceso de navegación a la descarga, ninguna alerta "Toca bajar el ritmo" ni señal de descarga en el resumen, ningún peso calculado como porcentaje (60% o 90%) ni reducido automáticamente, precarga que respeta el peso digitado, edición del plan y de los días de la semana sin bloqueos, rotación de versiones y contador de microciclos siempre normales, estado de progresión sin "En descarga", métricas y 1RM sin exclusiones, respaldo sin datos de descarga y actualización de la documentación. También se verifica que el resto del motor (alertas, clasificación, señales de rango y sugerencia de subida) sigue igual que hoy.

Fuera de alcance: la recalibración del motor de progresión y de las alertas (`HU-53`, `HU-54`), el catálogo de máquinas específicas (`HU-52`), la migración de descargas en curso y la restauración de respaldos generados antes de esta historia (RN-7: la beta se reinstala limpia en cada actualización), y el comportamiento interno del motor, que se verifica solo por sus resultados observables.

## Precondiciones y Datos Base

- **D1 — Instalación fresca:** aplicación recién instalada con el plan por defecto vigente (HU-50): 6 rutinas de lunes a sábado, cada una en v1. Rutinas usadas en los casos:
  - Lunes — *Push — Foco Deltoides Lateral y Medio*: Press de Banca Inclinado o Press Militar (3) · Press de Banca Plano (2) · Elevación Lateral (3) · Aperturas (3) — 4 ejercicios.
  - Martes — *Pull — Foco Dorsal Ancho*: Jalón al Pecho o Dominadas (3) · Remo Unilateral Polea Baja (3) · Pull-Over (3) · Curl Bayesian en Banco Inclinado (3) · Curl Martillo (3) · Crunch Abdominal (3).
  - Miércoles — *Lower — Foco Cuádriceps*: Aductores (3) · Sentadilla Hack o Prensa Inclinada (2) · Sentadilla Búlgara (3) · Extensión de Cuádriceps (3) · Elevación de Pantorrilla de Pie (3).
  - Jueves — *Push — Foco Tríceps*.
- **D2 — Historial de entrenamiento sobre D1** (sesiones cerradas del 2026-11-23 al 2026-12-16; hoy es jueves 2026-12-17):
  - 3 microciclos completos (2026-11-23 a 11-28, 11-30 a 12-05, 12-07 a 12-12) y el cuarto en curso (lunes 12-14, martes 12-15, miércoles 12-16): **21 sesiones cerradas**, contador de microciclos = 3.
  - *Sentadilla Hack · Máquina* (miércoles), en progresión: 11-25 115 kg 10·9; 12-02 120 kg 9·8; 12-09 120 kg 10·9; 12-16 120 kg 11·10. Último peso de trabajo: **120 kg**.
  - Rutina del lunes en **estancamiento masivo** (4 de 4 ejercicios sin avanzar o retrocediendo al cierre del 12-14):

    | Ejercicio · Implemento | 11-23 | 11-30 | 12-07 | 12-14 | Último peso |
    |---|---|---|---|---|---|
    | Press de Banca Inclinado · Barra | 60 kg 10·9·8 | 60 kg 10·9·8 | 60 kg 10·9·8 | 60 kg 10·9·8 | 60 kg |
    | Press de Banca Plano · Mancuerna | 24 kg 10·9 | 24 kg 10·9 | 24 kg 10·9 | 24 kg 10·9 | 24 kg |
    | Elevación Lateral · Mancuerna | 8 kg 12·11·10 | 8 kg 12·11·10 | 8 kg 12·11·10 | 8 kg 10·9·8 | 8 kg |
    | Aperturas · Mancuerna | 14 kg 12·12·11 | 14 kg 12·12·11 | 14 kg 12·12·11 | 14 kg 10·10·9 | 14 kg |

## Matriz de Cobertura

| Criterio / Regla | Casos |
|---|---|
| CA-51.01 — Sin gestión de descarga en ninguna pantalla | QA-01, QA-02 |
| CA-51.02 — Sin alerta "Toca bajar el ritmo" | QA-03, QA-04 |
| CA-51.03 — Resumen post-sesión sin sugerencias de descarga | QA-05 |
| CA-51.04 — Ningún flujo reduce el peso automáticamente | QA-06, QA-07 |
| CA-51.05 — Edición del plan sin bloqueos de descarga | QA-08 |
| CA-51.06 — Días de la semana sin bloqueo de descarga | QA-09 |
| CA-51.07 — Rotación de versiones y microciclos siempre normal | QA-10 |
| CA-51.08 — Ejercicios sin estado de descarga | QA-01, QA-11 |
| CA-51.09 — Métricas, KPIs y 1RM sin excepciones de descarga | QA-12 |
| CA-51.10 — Respaldo sin datos de descarga | QA-13 |
| CA-51.11 — Documentación y pruebas actualizadas | QA-14 |
| RN-1 — Sin descarga | QA-01, QA-02, QA-03, QA-05, QA-13 |
| RN-2 — Sin reducción automática | QA-06, QA-07 |
| RN-3 — El peso digitado manda | QA-06, QA-07 |
| RN-4 — Plan y días siempre editables | QA-08, QA-09 |
| RN-5 — Rotación normal | QA-10 |
| RN-6 — El resto del motor no cambia | QA-04, QA-05, QA-12 |
| RN-7 — Instalación fresca | QA-01 |

---

## Casos de Prueba

### QA-01: Ninguna pantalla muestra elementos de descarga

- **Tipo:** Estado UI
- **Prioridad:** Alta
- **Cubre:** CA-51.01, CA-51.08, RN-1, RN-7
- **Precondiciones:** D1 + D2 (instalación fresca con historial generado en ella)
- **Datos de prueba:**

  | Pantalla | Elemento que no debe aparecer | Nota |
  |---|---|---|
  | Inicio | Tarjeta de descarga ("🔄 Descarga activa", "Sesión n de N · al 60%", botón "Ver descarga") | Se conservan árbol, rutina del día e "Iniciar sesión" |
  | Preview de sesión (miércoles, *Lower — Foco Cuádriceps*) | Banner "Modo Descarga — N sesiones restantes" | |
  | Sesión activa | Insignia "Descarga · Sesión n/N"; carga con prefijo "🔄 X kg" | |
  | Resumen post-sesión | Chip "Descarga" | |
  | Alertas — lista y detalle | Alerta "Toca bajar el ritmo"; acción "Activa la descarga" | |
  | Métricas | Cualquier indicador, etiqueta o exclusión de descarga | |
  | Historial de *Press de Banca Plano · Mancuerna* | Estado "En descarga"; chip/etiqueta "Descarga" en las filas | Filas 12-14 y 12-07: 24 kg 10·9 |
  | Detalle de la sesión del 2026-12-14 | Etiqueta "Descarga" | |
  | Plan y Días de la semana | Mensajes de bloqueo por descarga activa | |

- **Pasos:**
  1. Abrir Inicio.
  2. Abrir el preview de la sesión del día e iniciar la sesión; registrar una serie de *Aductores · Máquina*.
  3. Cerrar la sesión y consultar el resumen post-sesión.
  4. Abrir Alertas (lista) y el detalle de cada alerta presente.
  5. Abrir Métricas.
  6. Abrir el historial de *Press de Banca Plano · Mancuerna* y el detalle de la sesión del 2026-12-14.
  7. Abrir el Plan y la pantalla de Días de la semana.
- **Resultado esperado:**
  - Ningún elemento de la tabla aparece en ninguna pantalla; las pantallas conservan su diseño vigente sin los bloques de descarga.
  - Ningún peso se muestra con el prefijo de descarga ("🔄 X kg").
  - No se muestra ningún texto de descarga (protocolo, estados, cargas de reinicio, insignias, banners, alertas ni señales).

### QA-02: No existe la pantalla de gestión de descarga ni ningún acceso a ella

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** CA-51.01, RN-1
- **Precondiciones:** D1 + D2
- **Pasos:**
  1. Recorrer los menús y la navegación principal de la aplicación buscando una opción "Descarga".
  2. En Inicio, buscar una tarjeta o botón que lleve a la descarga.
  3. En Alertas, abrir el detalle de cada alerta y revisar sus acciones sugeridas.
  4. En el resumen post-sesión, revisar las acciones disponibles.
- **Resultado esperado:**
  - No existe la pantalla de gestión de descarga (protocolo 60% · 4 series · 8 reps · RIR 2, botón "Activar descarga", "Cargas de reinicio (90% pre-descarga)").
  - Ningún botón, tarjeta, menú ni acción sugerida de alerta navega a ella; no existe el acceso directo "Activar descarga →".

### QA-03: El estancamiento simultáneo de la rutina no emite "Toca bajar el ritmo"

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** CA-51.02, RN-1
- **Precondiciones:** D1. Se registran las sesiones del lunes según cada fila (2026-11-23, 11-30, 12-07, 12-14), con los pesos y repeticiones de D2.
- **Datos de prueba:**

  | Variante | Ejercicios de la rutina del lunes sin avanzar o retrocediendo | Nota |
  |---|---|---|
  | A | 2 de 4 (Press de Banca Plano y Elevación Lateral) | Límite: exactamente la mitad |
  | B | 3 de 4 (añade Aperturas) | Más de la mitad |
  | C | 4 de 4 (D2 completo) | Toda la rutina |

- **Pasos:**
  1. Registrar y cerrar, en orden, las cuatro sesiones del lunes de la variante.
  2. Tras cada cierre, abrir Alertas (lista y detalle).
- **Resultado esperado:**
  - En ninguna variante ni en ningún cierre aparece la alerta "Toca bajar el ritmo" ni su texto "Casi toda la rutina Push — Foco Deltoides Lateral y Medio dejó de avanzar a la vez".
  - No se propone la acción "Activa la descarga y entrena el próximo microciclo al 60%".

### QA-04: Las demás alertas se siguen evaluando como hoy y la caída de volumen pierde el contexto de descarga

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-51.02, RN-6
- **Precondiciones:** D1. Para cada fila se prepara el historial que hoy dispara esa alerta según sus reglas vigentes.
- **Datos de prueba:**

  | Alerta | Historial de prueba | Nota |
  |---|---|---|
  | Meseta | *Press de Banca Plano · Mancuerna* 24 kg 10·9 en las cuatro sesiones del lunes (D2) | |
  | Progresión muy lenta | Ejercicio con avance mínimo sostenido según la regla vigente | |
  | Caída de volumen | Volumen semanal de Pecho que baja 18% frente a la semana previa | Detalle: "Tu volumen de Pecho bajó 18%…" |
  | RIR fuera de rango | Series de *Sentadilla Hack · Máquina* registradas con RIR fuera del rango vigente | |
  | Adherencia | Microciclo con sesiones del plan sin realizar según la regla vigente | |
  | Inactividad | Sin sesiones durante el periodo que hoy dispara la alerta | |

- **Pasos:**
  1. Cerrar la sesión que completa el historial de cada fila (o dejar transcurrir el periodo, en inactividad).
  2. Abrir Alertas y el detalle de la alerta.
- **Resultado esperado:**
  - Cada alerta se emite con el mismo criterio, título, texto y acción sugerida que en la versión vigente antes de esta historia.
  - El detalle de la alerta de caída de volumen no muestra el texto de contexto sobre la descarga; el resto de su contenido no cambia.

### QA-05: El resumen post-sesión no sugiere descargas y conserva las señales vigentes

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-51.03, RN-1, RN-6
- **Precondiciones:** D1 + D2
- **Datos de prueba:**

  | Situación en la sesión | Datos | Señal vigente esperada |
  |---|---|---|
  | Un ejercicio retrocede | *Sentadilla Hack · Máquina* 120 kg 10·9 tras 11·10 (sesión del 2026-12-23) | La señal de retroceso vigente, sin cambios |
  | La rutina entera estanca o retrocede | Sesión del lunes 2026-12-14 de D2 (4 de 4) | Las señales vigentes de cada ejercicio, sin cambios |
  | Un ejercicio alcanza el tope del rango | *Sentadilla Búlgara · Mancuerna* 16 kg 12·12·12 (rango 8-12) | La sugerencia de subida vigente, sin cambios |

- **Pasos:**
  1. Registrar y cerrar la sesión de cada fila.
  2. Consultar el resumen post-sesión.
- **Resultado esperado:**
  - No aparece la señal "Toca bajar el ritmo: activa la descarga" (Considerar descarga) ni la señal "Sesión de descarga: bajar es lo previsto".
  - No aparece el chip "Descarga".
  - El resumen muestra las demás señales de acción vigentes (clasificación por sesión, señales de rango, sugerencia de subida) igual que hoy.

### QA-06: La precarga de la siguiente serie respeta el peso digitado

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-51.04, RN-2, RN-3
- **Precondiciones:** D1 + D2. Sesión del miércoles 2026-12-23 iniciada; peso mostrado para *Sentadilla Hack · Máquina*: 120 kg.
- **Datos de prueba:**

  | Serie 1 registrada | Precarga esperada en serie 2 | Valores que nunca deben aparecer |
  |---|---|---|
  | 125 kg × 10, RIR 1 (sube sobre lo mostrado) | 125 kg | 75 kg (60%) · 112,5 kg (90%) |
  | 110 kg × 12, RIR 2 (baja por decisión propia) | 110 kg | 66 kg (60%) · 99 kg (90%) |
  | 120 kg × 11, RIR 1 (igual a lo mostrado) | 120 kg | 72 kg (60%) · 108 kg (90%) |

- **Pasos:**
  1. Abrir el formulario de *Sentadilla Hack* con implemento Máquina.
  2. Registrar la serie 1 con los datos de la fila.
  3. Abrir el formulario de la serie 2.
- **Resultado esperado:**
  - El peso precargado de la serie 2 es el digitado en la serie 1, según la memoria del último peso vigente (HU-31), sin ninguna prioridad de descarga por encima de ella.
  - El peso precargado nunca es un porcentaje de un peso anterior.

### QA-07: El peso mostrado y precargado en sesiones posteriores nunca es un porcentaje ni inferior al último peso de trabajo

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-51.04, RN-2, RN-3
- **Precondiciones:** D1 + D2 (incluye la rutina del lunes en estancamiento masivo, condición que antes llevaba a la descarga)
- **Datos de prueba:**

  | Ejercicio · Implemento | Situación | Último peso de trabajo | Valores que nunca deben aparecer |
  |---|---|---|---|
  | Sentadilla Hack · Máquina | En progresión | 120 kg | 72 kg / "🔄 72 kg" (60%) · 108 kg (90%) |
  | Press de Banca Plano · Mancuerna | 4 sesiones sin avanzar | 24 kg | 14,4 kg (60%) · 21,6 kg (90%) |
  | Elevación Lateral · Mancuerna | Retrocedió el 12-14 | 8 kg | 4,8 kg (60%) · 7,2 kg (90%) |
  | Aperturas · Mancuerna | Retrocedió el 12-14 | 14 kg | 8,4 kg (60%) · 12,6 kg (90%) |

- **Pasos:**
  1. Abrir el preview de la sesión del lunes 2026-12-21 y revisar el peso de cada ejercicio del lunes.
  2. Iniciar la sesión y revisar el peso en la lista de ejercicios.
  3. Abrir el formulario de la primera serie de cada ejercicio.
  4. Repetir 1 a 3 con la sesión del miércoles 2026-12-23 para *Sentadilla Hack · Máquina*.
  5. Encadenar 6 sesiones más (2026-12-21 a 2026-12-26) repitiendo los mismos pesos y repeticiones, y revisar el peso propuesto tras cada cierre.
- **Resultado esperado:**
  - El peso del preview, de la lista y de la precarga de la primera serie corresponde a la memoria del último peso vigente (HU-31) y nunca se calcula como un porcentaje (60% o 90%) de un peso anterior.
  - Ningún cierre de sesión ni evaluación del sistema deja como peso propuesto un valor inferior al último peso de trabajo de la tabla.
  - Ningún peso aparece con el prefijo "🔄".

### QA-08: Las operaciones de edición del plan nunca se rechazan por descarga

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-51.05, RN-4
- **Precondiciones:** D1 + D2 (rutina del lunes en estancamiento masivo)
- **Datos de prueba:**

  | Operación | Dato |
  |---|---|
  | Crear rutina | "Full Body — Prueba" |
  | Reordenar rutinas | Mover *Push — Foco Tríceps* antes de *Lower — Foco Cuádriceps* |
  | Eliminar rutina | "Full Body — Prueba" |
  | Crear versión | v2 de *Pull — Foco Dorsal Ancho* |
  | Asignar ejercicio | *Remo Unilateral Polea Alta* en v2 de *Pull — Foco Dorsal Ancho* |
  | Retirar ejercicio | *Pull-Over* de v2 de *Pull — Foco Dorsal Ancho* |
  | Agregar alternativa | *Curl de Concentración* como alternativa del puesto de *Curl Martillo* en v2 |
  | Eliminar versión | v2 de *Pull — Foco Dorsal Ancho* |

- **Pasos:**
  1. Abrir el Plan.
  2. Ejecutar cada operación de la tabla, en orden.
- **Resultado esperado:**
  - Todas las operaciones se completan; ninguna se rechaza por una descarga activa.
  - Los controles "+ Asignar ejercicio" y "Nueva versión" están siempre habilitados.
  - Nunca aparece el mensaje "No puedes editar el plan durante la descarga".

### QA-09: La reasignación de días de la semana nunca falla por descarga

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-51.06, RN-4
- **Precondiciones:** D1 + D2
- **Datos de prueba:**

  | Rutina | Día actual | Día nuevo |
  |---|---|---|
  | Lower — Foco Cuádriceps | Miércoles | Jueves |
  | Push — Foco Tríceps | Jueves | Miércoles |

- **Pasos:**
  1. Abrir Días de la semana (HU-36).
  2. Reasignar los días según la tabla y guardar.
- **Resultado esperado:**
  - La reasignación se guarda.
  - Nunca aparece el error "No puedes cambiar los días con una descarga activa".

### QA-10: Al completar un microciclo el contador aumenta y las versiones rotan sin congelarse

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-51.07, RN-5
- **Precondiciones:** D1 + D2. Antes del 2026-12-14, *Push — Foco Deltoides Lateral y Medio* y *Lower — Foco Cuádriceps* tienen una v2 configurada para rotar cada microciclo (HU-23). Microciclo en curso: lunes 12-14, martes 12-15 y miércoles 12-16 cerrados; contador = 3.
- **Datos de prueba:**

  | Rutina | Situación en el microciclo | Versión vigente antes | Versión vigente esperada después |
  |---|---|---|---|
  | Push — Foco Deltoides Lateral y Medio | Estancamiento masivo (4 de 4, D2) | v1 | v2 |
  | Lower — Foco Cuádriceps | En progresión | v1 | v2 |

- **Pasos:**
  1. Cerrar las sesiones del jueves 2026-12-17, viernes 2026-12-18 y sábado 2026-12-19.
  2. Consultar el contador de microciclos.
  3. Abrir el preview de la sesión del lunes 2026-12-21 y luego el del miércoles 2026-12-23.
- **Resultado esperado:**
  - El contador de microciclos pasa de 3 a 4.
  - Cada rutina rota a su siguiente versión según su configuración (HU-23); ninguna versión queda congelada, incluida la rutina en estancamiento masivo.
  - La sesión del día y el preview se determinan con la versión vigente de cada rutina (v2 en las dos rutinas de la tabla).

### QA-11: Un ejercicio sin avanzar nunca queda en estado "En descarga"

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** CA-51.08
- **Precondiciones:** D1 + D2
- **Datos de prueba:**

  | Ejercicio · Implemento | Historial |
  |---|---|
  | Press de Banca Plano · Mancuerna | 24 kg 10·9 en las sesiones del 11-23, 11-30, 12-07 y 12-14 |
  | Elevación Lateral · Mancuerna | 8 kg 12·11·10 tres sesiones y 10·9·8 el 12-14 |

- **Pasos:**
  1. Cerrar la sesión del 2026-12-14.
  2. Abrir el historial de cada ejercicio de la tabla.
- **Resultado esperado:**
  - El estado de progresión de cada ejercicio es uno de los vigentes distintos de "En descarga": sin historial, en progresión, en meseta o dominado.
  - El historial nunca muestra el chip "En descarga".

### QA-12: Métricas, KPIs y 1RM cuentan todas las sesiones cerradas sin exclusión por descarga

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** CA-51.09, RN-6
- **Precondiciones:** D1 + D2 (21 sesiones cerradas; ninguna es de descarga). Como referencia, los mismos valores obtenidos con la versión vigente antes de esta historia sobre el mismo historial.
- **Pasos:**
  1. Consultar en Métricas: tasa de progresión, tonelaje, tendencias por grupo muscular y velocidad de carga.
  2. Consultar el 1RM estimado de *Sentadilla Hack · Máquina* y de *Press de Banca Plano · Mancuerna*.
  3. Comparar cada valor con la referencia.
- **Resultado esperado:**
  - Las 21 sesiones cerradas cuentan con la regla vigente de cada indicador, sin una exclusión por descarga.
  - Los valores de Métricas y del 1RM estimado son idénticos a la referencia: no cambian frente a hoy.

### QA-13: El respaldo generado no incluye datos de descarga y conserva todo lo demás

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-51.10, RN-1
- **Precondiciones:** D1 + D2
- **Pasos:**
  1. Generar un respaldo (HU-19) el 2026-12-17.
  2. Comparar su contenido con un respaldo generado por la versión anterior a esta historia sobre el mismo historial D2.
- **Resultado esperado:**
  - El archivo no incluye datos de descarga: ni descargas (activas o completadas), ni versiones congeladas, ni marcas de sesión de descarga, ni el estado "En descarga".
  - El respaldo incluye todo lo demás que incluye hoy (entre otros, las 21 sesiones con sus series, las 6 rutinas con sus versiones, los días de la semana y la progresión por ejercicio e implemento), sin diferencias frente al respaldo de comparación salvo los datos de descarga.

### QA-14: La documentación y las pruebas reflejan el retiro de la descarga

- **Tipo:** Positivo
- **Prioridad:** Baja
- **Cubre:** CA-51.11
- **Pasos:**
  1. Revisar `docs/architecture/domain_and_state_model.md`.
  2. Revisar `docs/architecture/architecture_blueprint.md`.
  3. Revisar `docs/architecture/interfaces_contract.md`.
  4. Revisar `docs/domain/definition/requirements_specification.md`.
  5. Revisar `docs/domain/definition/system_definition_document.md`.
  6. Revisar `docs/architecture/coding-standards.md`.
  7. Ejecutar la batería de pruebas del proyecto.
- **Resultado esperado:**
  - `domain_and_state_model.md` ya no describe las entidades de descarga ni de versión congelada, la referencia de sesión a la descarga, el estado "En descarga", el estado de descarga, la alerta "Toca bajar el ritmo" ni la máquina de estados de la descarga.
  - `architecture_blueprint.md` ya no contiene la decisión D-08 ni menciones a la descarga.
  - `interfaces_contract.md` ya no contiene el flujo I (Gestión de descarga), el error de días de la semana con descarga activa, la regla de una sola descarga activa, la versión congelada del flujo B ni la señal de descarga recomendada del flujo E.
  - `requirements_specification.md` retira o marca como retirados RF-37 a RF-40 y ya no menciona la descarga en RF-43, RF-54, RF-57, RNF-30 ni en el glosario.
  - `system_definition_document.md` ya no contiene la Restricción 4 ni otras menciones de la descarga.
  - `coding-standards.md` ya no define el color de descarga.
  - Las pruebas que cubrían la descarga están retiradas o ajustadas y todas las demás pasan.

---

**Total de casos:** 14
