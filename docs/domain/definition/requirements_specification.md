# Documento de Requerimientos del Sistema (Funcionales y No Funcionales)

> Este documento traduce la definición abstracta del negocio (SDD) en mandatos accionables, evaluables y estrictos para las máquinas. Las descripciones deben ser atómicas y verificables para que el agente *Architect* y el *Peer-Reviewer* puedan usarlas como checklist.
>

## 1. Capacidades Funcionales Base (Requerimientos Funcionales)

*Esta sección define QUÉ capacidades debe tener el sistema a nivel modular. El detalle exacto de CÓMO el usuario interactúa con ellas pertenece a las Historias de Usuario.*

### Módulo: Perfil del Ejecutante

- **[RF-01] Registro de Perfil:** El sistema debe permitir registrar el perfil del ejecutante con los siguientes datos: peso corporal (Kg) y altura (m). El perfil no pide nivel de experiencia: se retiró en HU-48 porque ninguna regla, cálculo, métrica ni alerta lo leía.
- **[RF-02] Actualización de Perfil:** El sistema debe permitir actualizar los datos del perfil del ejecutante en cualquier momento.
- **[RF-03] Historial de Peso Corporal:** El sistema debe almacenar un historial de cambios del peso corporal con la fecha de cada actualización, permitiendo al ejecutante consultar su evolución de peso en el tiempo.

### Módulo: Diccionario de Ejercicios

- **[RF-04] Diccionario Precargado:** El sistema debe contener precargado el Diccionario de Ejercicios con un catálogo base de ejercicios clasificados por tipo de equipo y zona muscular. El ejecutante puede ampliar el diccionario con ejercicios propios (RF-62).
- **[RF-07] Filtros del Diccionario:** El sistema debe permitir consultar el Diccionario de Ejercicios con filtros por tipo de equipo y zona muscular.
- **[RF-61] Imagen de Referencia de Ejercicio:** El sistema debe mostrar para cada ejercicio del Diccionario una imagen estática (PNG) que ilustre la ejecución correcta del movimiento, accesible desde la consulta del diccionario y durante el registro de series en una sesión activa. En futuras iteraciones, las imágenes estáticas podrán ser reemplazadas por videos o animaciones sin cambios en la arquitectura.
- **[RF-62] Creación de Ejercicio Personalizado:** El sistema debe permitir al ejecutante crear un nuevo ejercicio en el Diccionario proporcionando: nombre, tipo de equipo (seleccionable de los tipos existentes), zona(s) muscular(es) objetivo (seleccionable de las zonas existentes), e indicación opcional de si es de peso corporal, isométrico o al fallo técnico. El ejercicio creado se integra al catálogo de forma permanente y queda disponible para sustitución y asignación. Opcionalmente, el ejecutante puede asociar una imagen desde la galería del dispositivo; si no selecciona imagen, se muestra un marcador de posición (placeholder). Desde HU-52, si el implemento que usa no está entre los existentes, puede crearlo desde el mismo formulario («+ Nuevo implemento»): nombre obligatorio, de hasta 50 caracteres y único sin distinguir mayúsculas, tildes ni espacios sobrantes; el implemento creado queda disponible para cualquier ejercicio.

### Módulo: Plan de Entrenamiento

- **[RF-05] Creación y Edición del Plan:** El sistema debe permitir al ejecutante crear y editar su propio Plan de Entrenamiento, definiendo cualquier número de rutinas y versiones, y asignando ejercicios libremente a cada rutina/versión junto con el número de series y el rango de repeticiones.
- **[RF-06] Listado sin Orden Obligatorio:** El sistema debe presentar los ejercicios de cada versión del plan como un listado sin orden obligatorio de ejecución; el listado no implica secuencia.
- **[RF-08] Consulta del Plan:** El sistema debe permitir consultar el Plan de Entrenamiento mostrando, para cada rutina y versión, los ejercicios asignados con su zona muscular, tipo de equipo, series y rango de repeticiones.
- **[RF-63] Asignación de Ejercicio a Versión:** El sistema debe permitir al ejecutante asignar un ejercicio del Diccionario (precargado o creado) a una versión específica de cualquier rutina del Plan de Entrenamiento, especificando series (por defecto 4) y rango de repeticiones (por defecto 8-12). La asignación no altera las asignaciones existentes de otras versiones.
- **[RF-64] Desasignación de Ejercicio del Plan:** El sistema debe permitir al ejecutante desasignar (remover) un ejercicio de una versión específica de cualquier rutina del Plan de Entrenamiento. Al desasignar un ejercicio que pertenece a un puesto con alternativas, se eliminan todas las asignaciones del puesto. La desasignación no elimina los ejercicios del Diccionario ni afecta su historial registrado. No se permite desasignar mientras haya una sesión activa de esa versión.
- **[RF-65] Ejercicios Alternativos por Puesto:** El sistema debe permitir al ejecutante agregar ejercicios alternativos a un puesto (slot) del plan. Las alternativas se muestran como una sola fila con los nombres concatenados con "ó" y comparten series y repeticiones. Al iniciar sesión, se asigna el ejercicio primario del slot; el ejecutante puede intercambiar a otra alternativa del puesto mediante un control de selección mientras el ejercicio esté sin iniciar.

### Módulo: Rotación y Prescripción

- **[RF-09] Determinación de Rutina por Rotación:** El sistema debe determinar automáticamente qué rutina corresponde ejecutar según la posición actual en la rotación cíclica definida por el ejecutante, basándose únicamente en la secuencia de sesiones completadas, sin considerar el día de la semana ni la fecha del calendario.
- **[RF-10] Determinación de Versión por Secuencia:** El sistema debe determinar automáticamente qué versión de la rutina corresponde según la secuencia de versiones definida por el ejecutante para cada rutina.
- **[RF-11] Persistencia de la Rotación:** El sistema debe persistir la posición en la rotación de rutinas y la secuencia de versiones de forma indefinida en el almacenamiento local, sin reiniciarla por ausencias del ejecutante independientemente de su duración.

### Módulo: Registro de Sesión

- **[RF-12] Inicio de Sesión con Prescripción:** El sistema debe permitir iniciar una nueva sesión mostrando: la rutina y versión que corresponde, la lista de ejercicios prescritos para esa combinación, y la carga objetivo para cada ejercicio derivada de su último registro histórico.
- **[RF-13] Registro de Series:** El sistema debe permitir registrar los datos de cada serie de un ejercicio durante una sesión activa, capturando: Peso en Kg (≥ 0), Repeticiones logradas (≥ 1) y RIR en escala de 0 a 2.
- **[RF-14] Asociación Automática de Metadatos:** El sistema debe asociar automáticamente cada registro de serie con la fecha actual, la rutina, la versión, el ejercicio ejecutado y el número de serie secuencial (1, 2, 3, 4...), sin requerir que el ejecutante ingrese estos datos manualmente.
- **[RF-15] Orden Libre de Ejercicios:** El sistema debe permitir al ejecutante registrar los ejercicios de la sesión en cualquier orden, sin imponer la secuencia en que aparecen en el Plan de Entrenamiento.
- **[RF-16] Sustitución Puntual de Ejercicio:** El sistema debe permitir sustituir puntualmente un ejercicio prescrito por otro ejercicio de la misma zona muscular durante una sesión activa, sin modificar el Plan de Entrenamiento original para futuras sesiones.
- **[RF-17] Vinculación al Ejercicio Ejecutado:** El sistema debe vincular los datos registrados de cada serie al ejercicio que realmente se ejecutó (incluyendo sustituciones), garantizando que la toma de datos sea coherente con lo que efectivamente se realizó en la sesión.
- **[RF-22] Estado del Ejercicio en Sesión:** El sistema debe mostrar durante una sesión activa el estado de cada ejercicio: No Iniciado (0 series registradas), En Ejecución (al menos 1 serie registrada sin finalizar) o Completado (ejercicio finalizado explícitamente o automáticamente al cerrar la sesión). El ejecutante puede registrar series extra antes de finalizar.
- **[RF-18] Cierre de Sesión Completada:** El sistema debe permitir cerrar una sesión como "Completada" cuando todas las series de todos los ejercicios de la sesión hayan sido registradas.
- **[RF-19] Cierre de Sesión Incompleta:** El sistema debe permitir cerrar una sesión como "Incompleta" cuando el ejecutante no pueda finalizar todos los ejercicios, conservando todos los datos parciales registrados hasta ese momento.
- **[RF-20] Cálculo de Tonelaje de Sesión:** El sistema debe calcular automáticamente el tonelaje de la sesión al cerrarla, sumando el producto de Peso × Repeticiones de todas las series registradas en la sesión.
- **[RF-21] Actualización de Rotación al Cerrar:** El sistema debe actualizar la posición en la rotación cíclica de rutinas y la secuencia de versiones únicamente al cerrar una sesión (ya sea Completada o Incompleta), avanzando a la siguiente rutina y registrando la versión ejecutada.
- **[RF-59] Resumen de Sesión al Cierre:** El sistema debe mostrar al ejecutante un resumen de la sesión al cerrarla, incluyendo: tonelaje total, cantidad de ejercicios completados, clasificación de progresión por ejercicio y señales de acción para la próxima sesión (mantener, consolidando n de 2 o «Es momento de subir el peso — tú eliges cuánto», sin ningún peso sugerido, HU-54). Desde HU-54 el resumen ya no muestra la señal «Bajar peso»: el peso excesivo se corrige en el momento.

### Módulo: Análisis de Progresión

- **[RF-23] Comparación Histórica por Ejercicio:** El sistema debe comparar, al cerrar una sesión, cada ejercicio e implemento contra la sesión anterior del mismo ejercicio e implemento (independientemente de la rutina-versión). La base de comparación es el **peso de trabajo** —el de la primera serie del par desde HU-60; con la bajada obligatoria de RF-26b, el último registrado— y las repeticiones **serie a serie por posición**, solo entre series hechas con el mismo peso en ambas sesiones. El RIR no interviene.
- **[RF-24] Clasificación de Progresión (HU-53, HU-60):** El sistema debe clasificar cada ejercicio e implemento del rango 8–12 con la primera condición que se cumpla: "Primera sesión" (sin sesión anterior), "Peso ajustado" (el peso de trabajo bajó, lo decida El Ejecutante, o se aplicó en la sesión la bajada obligatoria de RF-26b, en cuyo caso no se compara con la sesión anterior — HU-54), "Consolidación n de 2" (12 o más repeticiones en la primera serie, sin importar las demás — HU-60), "Progresión" (el peso subió, o alguna serie ganó repeticiones frente a la misma serie de la sesión anterior, hecha con el mismo peso) o "Sin avance". Una "Primera sesión" o un "Peso ajustado" por decisión propia también cuentan para subir si su primera serie llega a 12. La caída de repeticiones dentro de la sesión nunca se penaliza. Los isométricos y los ejercicios al fallo técnico conservan su clasificación por totales ("Progresando / Manteniendo / Regresando"), sin RIR.
- **[RF-25] Dominio del Peso por la Primera Serie (HU-60):** El sistema debe contar una sesión para subir el peso cuando la primera serie del ejercicio con ese implemento alcanza 12 o más repeticiones, y avisarlo al guardarla («…esta sesión cuenta para subir el peso (1 de 2)» o «…en la próxima sesión toca subir el peso (2 de 2)»; «…toca agregar lastre (2 de 2)» sin carga externa). Las demás series, las series sin completar, el RIR y el lugar del ejercicio en la sesión no intervienen. La cuenta es por ejercicio, implemento y peso: con menos de 12 vuelve a 0 y con otro peso empieza de nuevo. Reemplaza la Regla de Doble Umbral, retirada.
- **[RF-26] Indicación de Subida sin Número (HU-54):** Tras 2 sesiones consecutivas que cuentan (RF-25) con el mismo peso, el sistema debe dejar **pendiente** para ese ejercicio e implemento la indicación «Es momento de subir el peso — tú eliges cuánto» (o «Es momento de agregar lastre — tú eliges cuánto» en peso corporal que admite «Peso Añadido»; nunca con la Máquina de Dominadas Asistidas ni sin «Peso Añadido»), mostrarla en el resumen, la lista de la sesión y el preview, y conservarla hasta que se cumpla aunque una sesión posterior no cuente. **El sistema no calcula ni sugiere ningún peso ni incremento**: se retira el incremento por grupo muscular (2.5 / 5 kg) que prescribía HU-46.
- **[RF-26a] Subida Obligatoria en la Primera Serie (HU-54):** Con la indicación pendiente, la primera serie de ese ejercicio con ese implemento en una sesión solo se guarda con un peso mayor que el dominado; si no, no se guarda y se muestra «Ya dominaste X: sube el peso para registrar esta serie». Al guardarla, la indicación se cumple y las series siguientes no tienen restricción. En peso corporal, la primera serie sin lastre no se guarda («Ya dominas tu peso corporal: agrega lastre con «Peso Añadido» para registrar esta serie») y la indicación se cumple con una serie con «Peso Añadido» y lastre mayor que 0, que devuelve a 0 la racha del par sin lastre. Otro implemento no tiene la restricción.
- **[RF-26b] Peso Excesivo en la Primera Serie (HU-54):** Si la primera serie de un ejercicio en cualquier sesión queda por debajo de 8 repeticiones, el sistema debe avisar en el momento («No llegaste a 8 repeticiones: este peso es demasiado alto. Baja el peso para la siguiente serie») y, con carga externa, no guardar la segunda serie con el mismo implemento si su peso no es menor que el de la primera («Baja el peso: en la primera serie no llegaste a 8 repeticiones con X»). Solo la primera serie revela un peso excesivo: el aviso no sale en las series 2 y 3, y la tercera nunca se bloquea. Sin carga externa solo hay aviso.
- **[RF-26c] Reglas Comunes de las Restricciones (HU-54):** Ambas restricciones comparan la carga real en kg sea cual sea la unidad de captura, muestran el peso en la unidad de captura configurada con su redondeo (HU-30), se aplican igual a la corrección de la última serie (HU-47), son por par ejercicio–implemento y no aplican a isométricos ni a ejercicios al fallo técnico.
- **[RF-27] Precarga del Último Peso (HU-54):** El peso precargado en el formulario de serie —y el que muestran la lista de la sesión y el preview— debe ser el **último peso registrado** con ese ejercicio e implemento: el de la serie anterior en la sesión o, si no hay, el de la última serie de su sesión cerrada más reciente. El objetivo es progresar en repeticiones dentro del rango de 8 a 12 con ese peso.
- **[RF-28] Cálculo de RIR Promedio:** El sistema debe calcular el RIR promedio de las series registradas de un ejercicio en cada sesión y almacenarlo como dato derivado para su uso en reglas de decisión y KPIs.
- **[RF-29] ~~Detección de Regresión~~ — Retirado por HU-53.** En los ejercicios del rango 8–12 no existe la clasificación "Regresión": bajar el peso es "Peso ajustado", la fatiga entre series es normal y una sesión sin series que ganen repeticiones es "Sin avance".
- **[RF-30] ~~Detección de Fatiga Acumulada de Rutina~~ — Retirado por HU-51.** La fatiga acumulada solo alimentaba la recomendación de descarga; sin descarga, el sistema no la evalúa.
- **[RF-31] Progresión de Ejercicios de Peso Corporal:** Para ejercicios de peso corporal (Peso = 0 Kg), el sistema debe medir la progresión exclusivamente por el total de repeticiones logradas en las series registradas. En el rango 8–12 se clasifica como los demás (RF-24) y, si admite «Peso Añadido», la subida consiste en agregar lastre (RF-26).
- **[RF-32] Registro de Ejercicios Isométricos:** Para ejercicios isométricos (Plancha, Plancha Lateral), el sistema debe registrar la duración en segundos en lugar de repeticiones y medir la progresión por los segundos sostenidos dentro del rango prescrito de 30 a 45 segundos.
- **[RF-33] Dominio de Ejercicio Isométrico:** El sistema debe marcar un ejercicio isométrico como "dominado" cuando todas las series prescritas alcancen ≥ 45 segundos, indicando al ejecutante que el ejercicio ya no ofrece estímulo progresivo suficiente.
- **[RF-43] Almacenamiento del Estado de Progresión:** El sistema debe almacenar el estado de progresión de cada ejercicio a lo largo del tiempo: Sin Historial, En Progresión o En Meseta, actualizándolo automáticamente según los eventos de sesión y las reglas de negocio.

### Módulo: Detección de Mesetas

- **[RF-34] Detección de Meseta (HU-53):** El sistema debe detectar que un ejercicio e implemento está estancado cuando encadena N sesiones consecutivas "Sin avance" —ninguna serie suma repeticiones y no hay consolidación—, siendo N el umbral efectivo (base de HU-32 × dificultad de progresión de HU-46: 10, 15 o 20 con la base por defecto). Una sesión de Progresión, Consolidación o Peso ajustado, o una subida de peso, reinicia el contador.
- **[RF-35] Alerta de Meseta con Análisis Causal:** El sistema debe emitir una alerta de meseta al ejecutante cuando un ejercicio entra en estado de Meseta, incluyendo un análisis causal basado en los datos: RIR consistentemente bajo (0) indica límite de carga, RIR alto (> 1.8) indica carga conservadora, y estancamiento grupal indica fatiga sistémica del grupo muscular.
- **[RF-36] Acciones ante el Estancamiento (HU-53):** La alerta de estancamiento dice «Llevas N sesiones con X kg sin sumar repeticiones en ninguna serie» (o «con tu peso corporal») y propone, en orden y sin pesos numéricos: (1) revisar descanso, técnica y esfuerzo (RIR); (2) bajar el peso un escalón y volver a construir de 8 a 12 repeticiones —no sin carga externa—; (3) cambiar a la alternativa del puesto —solo si la tiene—. Reemplaza a las acciones correctivas escalonadas.
- **[RF-37] ~~Detección de Necesidad de Descarga~~ — Retirado por HU-51.** El sistema no detecta ni recomienda descargas.
- **[RF-38] ~~Activación del Modo Descarga~~ — Retirado por HU-51.** No existe un modo de descarga; ningún flujo reduce la carga automáticamente.
- **[RF-39] ~~Duración del Período de Descarga~~ — Retirado por HU-51.** La rotación de versiones y el contador de microciclos avanzan siempre con la regla vigente.
- **[RF-40] ~~Carga de Reinicio Post-Descarga~~ — Retirado por HU-51.** Ningún flujo calcula una carga como porcentaje de otra.

### Módulo: KPIs y Métricas

- **[RF-41] Conteo de Microciclos:** El sistema debe llevar un conteo de microciclos completados, incrementándolo cada vez que todas las rutinas creadas por el ejecutante hayan sido ejecutadas en la rotación.
- **[RF-42] Monitoreo de Tendencia por Grupo Muscular:** El sistema debe monitorear la tendencia de progresión de cada grupo muscular a lo largo de los últimos 4 a 6 microciclos completados, evaluando la trayectoria del tonelaje acumulado y la tasa de progresión de los ejercicios asociados.
- **[RF-44] Tasa de Progresión por Ejercicio (KPI-1):** El sistema debe calcular la Tasa de Progresión por Ejercicio, rotulada «Sesiones con avance»: porcentaje de **sesiones con avance** (Progresión, incluidas las subidas, y Consolidación) respecto a las sesiones no neutras del ejercicio en un período configurable, con evaluación por defecto cada 4 semanas. Las sesiones de Peso ajustado y la Primera sesión no entran ni en el numerador ni en el denominador (HU-53).
- **[RF-45] Tonelaje Acumulado por Grupo Muscular (KPI-2):** El sistema debe calcular el Tonelaje Acumulado por Grupo Muscular por microciclo, sumando el producto de Peso × Repeticiones de todas las series de todos los ejercicios que trabajan ese grupo muscular.
- **[RF-46] RIR Promedio por Rutina (KPI-3):** El sistema debe calcular el RIR Promedio por Rutina, promediando aritméticamente todos los valores de RIR registrados en todas las series de las sesiones de la rutina en un período dado.
- **[RF-47] Índice de Adherencia Semanal (KPI-4):** El sistema debe calcular el Índice de Adherencia semanal: sesiones completadas en la semana divididas por las sesiones planificadas (objetivo de frecuencia del ejecutante, entre 4 y 6), expresado como porcentaje.
- **[RF-48] Velocidad de Progresión de Carga (KPI-5):** El sistema debe calcular la Velocidad de Progresión de Carga por ejercicio: diferencia entre el peso actual y el peso inicial, dividida por el número de sesiones intermedias.
- **[RF-49] Distribución de Volumen por Zona Muscular (KPI-6):** El sistema debe calcular la Distribución de Volumen por Zona Muscular por microciclo: porcentaje de series totales de cada zona muscular respecto al total de series de la rutina.

### Módulo: Historial y Consultas Analíticas

- **[RF-50] Historial de Registros por Ejercicio:** El sistema debe permitir al ejecutante consultar el historial completo de registros de un ejercicio específico, mostrando para cada sesión: fecha, peso, repeticiones, RIR y clasificación de progresión, ordenados cronológicamente.
- **[RF-51] Tendencia de Carga por Ejercicio:** El sistema debe permitir al ejecutante visualizar la tendencia de carga de un ejercicio a lo largo del tiempo, mostrando la evolución del peso utilizado en sus sesiones históricas.
- **[RF-52] Tonelaje por Grupo Muscular (Consulta):** El sistema debe permitir al ejecutante consultar el tonelaje acumulado por grupo muscular a lo largo de los microciclos, identificando tendencias ascendentes, estables o en caída.
- **[RF-60] Historial de Sesiones:** El sistema debe permitir al ejecutante consultar el historial de sesiones pasadas, mostrando para cada sesión: fecha, rutina, versión, estado (Completada/Incompleta), tonelaje total y los ejercicios ejecutados con sus datos.

### Módulo: Sistema de Alertas

- **[RF-53] Alerta de Tasa de Progresión Baja:** El sistema debe emitir una alerta cuando la Tasa de Progresión de un ejercicio sea < 40% en un período de 4 semanas (umbral de alerta) y una alerta de crisis cuando sea < 20% en el mismo período. Desde HU-53 la tasa usa la definición de sesión con avance de RF-44, y el mínimo de sesiones clasificadas no cuenta las neutras; umbrales y niveles no cambian. Desde HU-54 propone las mismas acciones sin número que la alerta de estancamiento (RF-36), en lugar de «Prueba subir 2.5 kg».
- **[RF-54] Alerta de RIR Promedio Bajo:** El sistema debe emitir una alerta cuando el RIR Promedio de una rutina sea < 0.5 de forma sostenida durante 2 o más sesiones.
- **[RF-55] Alerta de RIR Promedio Alto:** El sistema debe emitir una alerta cuando el RIR Promedio de una rutina sea > 1.8 de forma sostenida durante 2 o más sesiones, recomendando incrementar la carga de los ejercicios de la rutina.
- **[RF-56] Alerta de Adherencia Baja:** El sistema debe emitir una alerta informativa cuando la Adherencia Semanal sea < 60% en una semana, y una alerta de crisis si se mantiene < 60% durante 2 o más semanas consecutivas.
- **[RF-57] Alerta de Caída de Tonelaje:** El sistema debe emitir una alerta cuando el Tonelaje de un Grupo Muscular caiga > 10% respecto al microciclo anterior (alerta) o > 20% (crisis). Desde HU-49 el tonelaje que se compara es el de **carga real**: carga externa más el peso corporal vigente en la fecha de la sesión × el porcentaje de peso corporal del ejercicio, cuando el ejercicio no es isométrico y el implemento suma peso corporal. Desde HU-53, los ejercicios e implementos que en el microciclo evaluado subieron el peso de trabajo o tuvieron un Peso ajustado no entran en la comparación; una caída de repeticiones con el mismo peso sí entra.
- **[RF-58] Alerta de Inactividad por Rutina:** El sistema debe emitir una alerta cuando transcurran más de 10 días naturales sin ejecutar una rutina específica, y una alerta de crisis si superan los 14 días, informando al ejecutante que el grupo muscular asociado puede estar perdiendo adaptaciones.

---

## 2. Atributos de Calidad (Requerimientos No Funcionales)

*Esta sección define las restricciones físicas, temporales y de calidad bajo las cuales las capacidades funcionales están obligadas a operar.*

### Rendimiento

- **[RNF-01] Fluidez de Operaciones:** El sistema debe mantener un rendimiento fluido en todas las operaciones de usuario (registro de series, cálculos de progresión, consultas de historial, cierre de sesión). Las operaciones de cálculo y persistencia no deben bloquear la interfaz de usuario.

### Usabilidad

- **[RNF-02] Registro en Máximo 3 Toques:** El registro de una serie debe requerir un máximo de 3 toques después de seleccionar el ejercicio: ingresar peso, ingresar repeticiones, ingresar RIR y confirmar.
- **[RNF-03] Teclado Numérico Optimizado:** Los campos de entrada numérica (peso, repeticiones, RIR) deben mostrar un teclado numérico optimizado, no el teclado alfanumérico completo.
- **[RNF-04] Precarga del Último Peso:** El sistema debe pre-cargar el último peso utilizado en cada campo de peso, permitiendo al ejecutante confirmar rápidamente si la carga no cambió.
- **[RNF-05] Señales Visuales de Progresión Distinguibles:** Las señales de progresión (▲ Progresión, ◆ Consolidación, ↓ Peso ajustado, ● Sin avance, ○ Primera sesión; ↑ / = / ↓ en isométricos y al fallo) deben ser visualmente distinguibles mediante colores e iconografía, sin depender únicamente del texto.
- **[RNF-06] Tamaño Mínimo de Elementos Interactivos:** El tamaño mínimo de los elementos interactivos (botones, campos) debe ser de 48×48 dp, siguiendo las guías de accesibilidad de Material Design.
- **[RNF-07] Modo Vertical Exclusivo:** El sistema debe funcionar únicamente en modo vertical (portrait). No se requiere soporte para modo horizontal (landscape).
- **[RNF-08] Idioma Español:** Toda la interfaz de usuario debe estar en idioma español. No se requiere soporte multiidioma.

### Disponibilidad

- **[RNF-09] Funcionamiento 100% Offline:** El sistema debe funcionar 100% offline, sin requerir conexión a internet para ninguna funcionalidad core (registro, consulta, cálculos).

### Confiabilidad

- **[RNF-10] Resiliencia ante Cierre Inesperado:** El sistema debe preservar todos los datos de una sesión en progreso si la aplicación se cierra inesperadamente (por cierre del usuario, falta de batería o crash). Al reabrir, la sesión debe poder continuarse.
- **[RNF-11] Integridad de Datos Garantizada:** El sistema no debe perder datos registrados bajo ninguna circunstancia de uso normal. El mecanismo de persistencia debe usar transacciones atómicas para garantizar consistencia.
- **[RNF-12] Validación de Entradas:** El sistema debe validar todos los datos de entrada antes de persistirlos, rechazando valores fuera de los rangos permitidos (peso < 0, RIR > 2, etc.) con mensajes de error claros.
- **[RNF-13] Durabilidad del Estado de Rotación:** El estado de rotación (rutina actual, versión por rutina) debe persistir de forma durable y sobrevivir a reinicios de la aplicación, reinicios del dispositivo y actualizaciones de la app.

### Persistencia

- **[RNF-14] Almacenamiento Local Estructurado:** Todos los datos del sistema (perfil, sesiones, registros, estado de rotación, progresión de ejercicios) deben almacenarse en una base de datos local mediante un mecanismo de persistencia estructurado y transaccional.
- **[RNF-15] Exportación de Respaldo (Backup):** El sistema debe proporcionar una funcionalidad de exportación de respaldo que genere un archivo con todos los datos del ejecutante, almacenable en el almacenamiento externo del dispositivo o compartible mediante aplicaciones del sistema.
- **[RNF-16] Importación de Respaldo (Restore):** El sistema debe proporcionar una funcionalidad de importación de respaldo que permita cargar un archivo de backup previamente exportado, reemplazando los datos actuales previa confirmación explícita del ejecutante.
- **[RNF-17] Formato Autodescriptivo del Backup:** El formato del archivo de backup debe ser autodescriptivo (JSON u otro formato estructurado estándar) e incluir metadatos de versión para permitir migraciones futuras del esquema.
- **[RNF-18] Rendimiento del Proceso Backup/Restore:** El proceso de backup/restore debe completarse en menos de 10 segundos para un historial de hasta 2 años de datos.
- **[RNF-19] Migración Automática de Esquema:** El sistema debe manejar migraciones de esquema de la base de datos de forma automática y sin pérdida de datos cuando se actualice la aplicación.

### Compatibilidad

- **[RNF-20] Versión Mínima de Plataforma:** El sistema debe ser compatible con Android 8.0 (API nivel 26) como versión mínima, cubriendo aproximadamente el 95% de dispositivos Android activos.
- **[RNF-21] Rango de Pantallas Soportadas:** El sistema debe soportar pantallas desde 5 pulgadas hasta 7 pulgadas, adaptando el layout de forma responsiva. No se requiere soporte para tablets.
- **[RNF-22] Rango de Resoluciones Soportadas:** El sistema debe funcionar correctamente en dispositivos con resoluciones desde 720p (HD) hasta 1440p (QHD).
- **[RNF-23] Respeto del Tema del Sistema Operativo:** El sistema debe respetar la configuración de tema del sistema operativo (claro/oscuro), adaptando automáticamente los colores de la interfaz según el modo activo del dispositivo, incluyendo el modo dinámico basado en horario.
- **[RNF-24] Tamaño Máximo del Paquete Distribuible:** El paquete distribuible no debe exceder los 150 MB de tamaño, considerando que incluye assets multimedia (imágenes PNG) para los ejercicios precargados del Diccionario. Los assets deben estar optimizados para dispositivos móviles.

### Seguridad

- **[RNF-25] Sin Cifrado de Datos Locales Requerido:** Los datos almacenados en la base de datos local no requieren cifrado, dado que es una aplicación de uso personal y los datos no son sensibles (no hay información financiera, médica protegida ni credenciales).
- **[RNF-26] Advertencia en Archivo de Backup:** El archivo de backup exportado no requiere cifrado, pero debe incluir una advertencia al ejecutante de que contiene sus datos de entrenamiento.
- **[RNF-27] Permisos Mínimos Necesarios:** El sistema no debe requerir permisos más allá de los estrictamente necesarios: almacenamiento (para backup/restore) y ninguno más para funcionalidad core.

### Mantenibilidad

- **[RNF-28] Arquitectura en Capas Separadas:** El código debe seguir una arquitectura de tres capas: presentación (gestiona la visualización), lógica de presentación (gestiona el estado y la coordinación) y modelo (encapsula la lógica de negocio y el acceso a datos).
- **[RNF-29] Motor de Reglas Independiente y Testeable:** El motor de reglas de progresión (Reglas 1-7 del dominio) debe estar implementado como un módulo independiente, testeable unitariamente sin dependencias de la plataforma de ejecución.
- **[RNF-30] Cobertura de Pruebas Unitarias de Reglas Críticas:** El sistema debe incluir pruebas unitarias para todas las reglas de negocio críticas: dominio del peso por la primera serie, clasificación de progresión y detección de meseta.
- **[RNF-31] Datos Semilla Centralizados:** El conjunto de datos de inicialización (Diccionario de Ejercicios, Plan de Entrenamiento de referencia y assets multimedia de ejercicios) debe estar definido en archivos de recursos o código fuente versionado, no disperso en múltiples lugares, permitiendo actualizaciones centralizadas.
- **[RNF-32] Inyección de Dependencias:** El sistema debe usar inyección de dependencias para facilitar el testing y el reemplazo de implementaciones.

### Restricciones Técnicas

- **[RNF-33] Lenguaje Principal:** El sistema debe desarrollarse en Kotlin como lenguaje principal, aprovechando las características del lenguaje (seguridad ante nulos, corrutinas, funciones de extensión).
- **[RNF-34] Sistema de Composición de UI:** La interfaz de usuario debe implementarse con Jetpack Compose, no con el sistema de vistas XML tradicional.
- **[RNF-35] ORM para Persistencia Local:** El sistema debe usar Room como mecanismo de mapeo objeto-relacional para la persistencia local, aprovechando la integración con corrutinas y flujos reactivos para operaciones asíncronas.
- **[RNF-36] Gestión Centralizada de Dependencias:** El sistema debe usar el sistema de construcción Gradle con catálogo de versiones (libs.versions.toml) para gestión centralizada de dependencias.
- **[RNF-37] Distribución como APK Firmado:** El sistema debe ser distribuible como APK firmado para instalación directa, sin requerir publicación en tienda de aplicaciones para su uso inicial.

---

## 3. Glosario del Dominio (Ubiquitous Language)

*Esta sección establece el lenguaje común y unificado entre negocio, desarrolladores y agentes de IA. Evita sinonimias; si aquí se define un término, ese término debe usarse idénticamente en todo el código, esquemas e historias de usuario.*

### Conceptos del Dominio

- **Hipertrofia Muscular:** El aumento del tamaño de las fibras musculares mediante el estímulo de síntesis de proteínas, impulsado principalmente por la tensión mecánica. Objetivo fisiológico central que justifica la existencia del sistema.
- **Sobrecarga Progresiva:** El requerimiento fundamental de aumentar gradualmente el estrés impuesto al cuerpo (vía carga, repeticiones o calidad técnica) para forzar adaptaciones continuas. Es el principio rector de todo el sistema.
- **RIR (Reps In Reserve):** Medida subjetiva de intensidad. Es el número de repeticiones que el ejecutante estima que podría haber realizado antes de llegar al Fallo Técnico. Se registra en una escala entera de 0 a 2, donde 0 significa fallo técnico alcanzado y 2 indica esfuerzo con reserva moderada.
- **Fallo Técnico:** El punto exacto donde el ejecutante no puede completar otra repetición con la técnica prescrita. Es el límite máximo de esfuerzo; el sistema nunca prescribe entrenar con técnica degradada.
- **Repetición:** Una ejecución completa del rango de movimiento de un ejercicio, compuesta por una fase concéntrica (acortamiento muscular) y una fase excéntrica (alargamiento muscular).
- **Peso (Carga):** La resistencia externa medida en kilogramos (Kg) que el ejecutante mueve durante un ejercicio. Para ejercicios de peso corporal, se registra 0 Kg y la progresión se mide por repeticiones logradas.
- **Tempo:** El ritmo de ejecución de una repetición, dividido en cuatro fases (excéntrica - isométrica inferior - concéntrica - isométrica superior). Ejemplo: 3-1-1-0 significa 3 segundos bajando, 1 segundo abajo, 1 segundo subiendo, 0 pausa arriba.
- **Tonelaje:** El volumen total de carga movida en un contexto dado. Se calcula como Peso × Repeticiones × Series. Puede medirse por ejercicio, por sesión o por grupo muscular.
- **Volumen Semanal:** La cantidad total de series efectivas realizadas por grupo muscular en un período de 7 días (o un microciclo completo). Es el principal regulador de hipertrofia a nivel de programación.
- **Mesociclo:** Un bloque de entrenamiento (típicamente de 4 a 8 semanas) con un objetivo específico (acumulación de volumen o intensificación).
- **Rotación Cíclica:** El patrón secuencial en que se ejecutan las rutinas del ejecutante. Es agnóstica al calendario: al sistema solo le importa "¿Qué rutina y versión toca ahora?", no qué día de la semana es. La posición se persiste indefinidamente y no se reinicia por ausencias.
- **Zona Muscular:** La subdivisión anatómica específica dentro de un grupo muscular (ej.: Pecho Superior, Pecho Medio, Pecho Inferior son zonas musculares dentro del grupo muscular "Pecho").
- **Grupo Muscular:** La agrupación anatómica principal que un ejercicio trabaja (ej.: Pecho, Espalda, Cuádriceps, Glúteos).
- **Sesión:** La ejecución de una rutina en una versión específica en una fecha determinada. Contiene las series de los ejercicios realizados. El orden de ejecución de los ejercicios dentro de la sesión es libre.
- **Sustitución de Ejercicio:** El reemplazo puntual de un ejercicio prescrito por otro ejercicio de la misma zona muscular durante una sesión activa. La sustitución es temporal y no modifica el Plan de Entrenamiento original.
- **Meseta (Plateau) / Estancamiento:** Un estado donde un ejercicio e implemento encadena N sesiones "Sin avance" —ninguna serie suma repeticiones— con el mismo peso de trabajo. Activa la alerta de estancamiento con sus tres acciones (HU-53).
- **Peso de Trabajo:** El peso de la primera serie de un ejercicio e implemento en una sesión; con «Peso Añadido», el lastre (HU-60). Si se aplicó la bajada obligatoria (RF-26b), el último registrado. Es la base de comparación con la sesión siguiente.
- **Consolidación:** Una sesión con 12 o más repeticiones en la primera serie. Dos consecutivas con el mismo peso dejan pendiente la indicación de subirlo, sin número, hasta que se cumpla (HU-54, HU-60).
- **Doble Umbral:** Término retirado. Era la condición de ≥ 12 repeticiones en al menos 3 series y RIR promedio ≥ 2 para subir la carga. La reemplaza el dominio del peso por la primera serie (RF-25, HU-60).
- **Microciclo:** La secuencia completa de ejecución de todas las rutinas del ejecutante (una pasada completa por el plan). Su duración en días naturales depende de la frecuencia real de asistencia.
- **Ejecutante:** La persona que realiza el entrenamiento físico y es el operador y beneficiario principal del sistema. Diseña su propio plan, registra sus datos y toma decisiones finales sobre su entrenamiento.

### Catálogo de Ejercicios Precargados (Seed Data)

*39 ejercicios precargados en el Diccionario de Ejercicios, en orden alfabético. Cada uno es agnóstico de rutina y puede ser asignado libremente por el ejecutante a cualquier rutina o versión de su plan. Cada ejercicio admite **uno o varios implementos** (HU-39) —la serie registra con cuál se hizo— y su clasificación muscular es jerárquica: zonas principales, las que ejecutan el movimiento, y secundarias, las que asisten (HU-41). Cada ejercicio declara una sola categoría de movimiento: Empuje, Jalón o Pierna (HU-46).*

*Desde HU-52 el catálogo no tiene un implemento genérico «Máquina»: cada máquina se nombra por lo que es (19 máquinas específicas, 35 tipos de equipamiento en total), y **Remo Unilateral Polea Baja** se llama **Remo Gironda Unilateral**, conservando su identidad. Desde HU-59 el Pull-Over admite además **Polea con Cuerda**, el único agarre que es implemento, porque cambia el peso que se mueve. El detalle de los datos semilla (identificadores, dificultad de progresión, recursos visuales) está en `docs/architecture/domain_and_state_model.md` §6.1.*

- **Aductores:** Implementos — Máquina Dual de Abducción y Aducción, Polea, Banda Elástica. Zonas principales — Aductores. Categoría — Pierna.
- **Aperturas:** Implementos — Mancuerna, Polea, Máquina Contractor. Zonas principales — Pectoral Mayor. Zonas secundarias — Deltoides Anterior. Categoría — Empuje.
- **Cruce de Polea Alta:** Implementos — Polea. Zonas principales — Pectoral Inferior. Zonas secundarias — Deltoides Anterior. Categoría — Empuje.
- **Crunch Abdominal:** Implementos — Peso Corporal, Polea, Máquina de Crunch Abdominal. Zonas principales — Recto Abdominal. Categoría — Jalón.
- **Curl Bayesian en Banco Inclinado:** Implementos — Polea, Mancuerna. Zonas principales — Bíceps — Cabeza Larga. Categoría — Jalón.
- **Curl de Concentración:** Implementos — Mancuerna, Polea. Zonas principales — Bíceps Braquial. Categoría — Jalón.
- **Curl de Isquiotibiales Sentado:** Implementos — Máquina Flexo-Extensión de Pierna Dual. Zonas principales — Isquiotibiales. Categoría — Pierna.
- **Curl de Martillo Cruzado:** Implementos — Mancuerna, Polea. Zonas principales — Braquial, Braquiorradial. Zonas secundarias — Bíceps Braquial. Categoría — Jalón.
- **Curl de Predicador:** Implementos — Barra, Mancuerna, Máquina de Curl Predicador, Polea. Zonas principales — Bíceps — Cabeza Corta. Categoría — Jalón.
- **Curl Martillo:** Implementos — Mancuerna, Polea. Zonas principales — Braquial, Braquiorradial. Zonas secundarias — Bíceps Braquial. Categoría — Jalón.
- **Dominadas:** Implementos — Barra Fija, Máquina de Dominadas Asistidas, Peso Añadido. Zonas principales — Dorsal Ancho. Zonas secundarias — Bíceps Braquial, Trapecio Inferior. Categoría — Jalón. De peso corporal.
- **Elevación de Pantorrilla de Pie:** Implementos — Máquina V-Squat, Máquina Smith. Zonas principales — Gastrocnemio. Categoría — Pierna.
- **Elevación Lateral:** Implementos — Mancuerna, Polea, Máquina de Elevaciones Laterales. Zonas principales — Deltoides Lateral. Categoría — Empuje.
- **Extensión de Cuádriceps:** Implementos — Máquina Flexo-Extensión de Pierna Dual. Zonas principales — Cuádriceps. Categoría — Pierna.
- **Extensión de Tríceps (Pushdown):** Implementos — Polea. Zonas principales — Tríceps — Cabeza Lateral, Tríceps — Cabeza Medial. Categoría — Empuje.
- **Extensión de Tríceps sobre Cabeza:** Implementos — Mancuerna, Barra, Polea. Zonas principales — Tríceps — Cabeza Larga. Categoría — Empuje.
- **Face Pull:** Implementos — Polea, Banda Elástica. Zonas principales — Deltoides Posterior, Trapecio. Zonas secundarias — Manguito Rotador. Categoría — Jalón.
- **Hip Thrust:** Implementos — Barra, Máquina Hip Thrust, Mancuerna, Máquina Smith. Zonas principales — Glúteo Mayor. Zonas secundarias — Isquiotibiales, Cuádriceps. Categoría — Pierna.
- **Jalón al Pecho:** Implementos — Polea, Máquina de Jalón al Pecho. Zonas principales — Dorsal Ancho. Zonas secundarias — Bíceps Braquial, Espalda Alta. Categoría — Jalón.
- **Peso Muerto Rumano:** Implementos — Barra, Mancuerna, Máquina Smith. Zonas principales — Isquiotibiales, Glúteo Mayor. Zonas secundarias — Erectores Espinales. Categoría — Pierna.
- **Prensa Inclinada:** Implementos — Máquina Prensa de 45°. Zonas principales — Cuádriceps, Glúteo Mayor. Zonas secundarias — Isquiotibiales. Categoría — Pierna.
- **Press de Banca Inclinado:** Implementos — Barra, Mancuerna, Máquina de Press Inclinado, Máquina Smith. Zonas principales — Pectoral Superior. Zonas secundarias — Deltoides Anterior, Tríceps Braquial. Categoría — Empuje.
- **Press de Banca Plano:** Implementos — Barra, Mancuerna, Máquina de Press de Pecho, Máquina Smith. Zonas principales — Pectoral Medio. Zonas secundarias — Deltoides Anterior, Tríceps Braquial. Categoría — Empuje.
- **Press Francés:** Implementos — Barra, Mancuerna, Polea. Zonas principales — Tríceps Braquial. Categoría — Empuje.
- **Press Militar:** Implementos — Barra, Mancuerna, Máquina de Press de Hombro, Máquina Smith. Zonas principales — Deltoides Anterior, Deltoides Lateral. Zonas secundarias — Tríceps Braquial. Categoría — Empuje.
- **Press Pallof:** Implementos — Polea, Banda Elástica. Zonas principales — Oblicuos. Zonas secundarias — Recto Abdominal. Categoría — Jalón.
- **Pull-Over:** Implementos — Mancuerna, Polea, Polea con Cuerda, Barra, Máquina de Pull-Over. Zonas principales — Dorsal Ancho. Zonas secundarias — Pectoral Inferior. Categoría — Jalón.
- **Remo al Mentón:** Implementos — Barra, Polea, Mancuerna. Zonas principales — Deltoides Lateral, Trapecio Superior. Zonas secundarias — Bíceps Braquial. Categoría — Jalón.
- **Remo Gironda:** Implementos — Barra, Mancuerna, Polea, Máquina de Remo Sentado. Zonas principales — Dorsal Ancho. Zonas secundarias — Trapecio, Romboides, Bíceps Braquial. Categoría — Jalón.
- **Remo Gironda Unilateral:** Implementos — Polea. Zonas principales — Dorsal Ancho. Zonas secundarias — Bíceps Braquial, Romboides. Categoría — Jalón.
- **Remo T Inclinado:** Implementos — Barra, Máquina Remo T. Zonas principales — Dorsal Ancho, Trapecio. Zonas secundarias — Bíceps Braquial, Romboides. Categoría — Jalón.
- **Remo Unilateral Polea Alta:** Implementos — Polea. Zonas principales — Dorsal Ancho, Espalda Alta. Zonas secundarias — Bíceps Braquial. Categoría — Jalón.
- **Sentadilla Búlgara:** Implementos — Peso Corporal, Mancuerna, Barra, Máquina Smith. Zonas principales — Cuádriceps, Glúteo Mayor. Categoría — Pierna.
- **Sentadilla Hack:** Implementos — Máquina Hack Squat, Barra. Zonas principales — Cuádriceps. Zonas secundarias — Glúteo Mayor. Categoría — Pierna.
- **Sentadilla Squat:** Implementos — Máquina V-Squat. Zonas principales — Cuádriceps. Zonas secundarias — Glúteo Mayor. Categoría — Pierna.
- **Sentadilla Sumo:** Implementos — Mancuerna, Pesa Rusa, Barra, Polea. Zonas principales — Glúteo Mayor, Cuádriceps. Zonas secundarias — Aductores. Categoría — Pierna.
- **Trapecios con Apoyo en Banco Inclinado:** Implementos — Mancuerna, Barra, Máquina Smith. Zonas principales — Trapecio, Trapecio Inferior. Zonas secundarias — Romboides, Deltoides Posterior. Categoría — Jalón.
- **Vuelos Posteriores (Pájaros):** Implementos — Mancuerna, Polea, Máquina de Vuelos Posteriores. Zonas principales — Deltoides Posterior. Zonas secundarias — Trapecio, Romboides. Categoría — Jalón.
- **Zancadas (Lunges):** Implementos — Peso Corporal, Mancuerna, Barra, Máquina Smith. Zonas principales — Cuádriceps, Glúteo Mayor. Categoría — Pierna.
