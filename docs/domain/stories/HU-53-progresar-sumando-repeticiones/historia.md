# Historia de Usuario

> **Hija 3 de 4** de la partición de *Progresión sin descarga, alertas sin disparos injustificados y catálogo de máquinas específicas* (25 CAs). Hermanas: [`HU-51`](../HU-51-entrenar-sin-descargas/index.md), [`HU-52`](../HU-52-maquinas-reales-gimnasio/index.md), [`HU-54`](../HU-54-corregir-peso-en-momento/index.md). **Depende de `HU-51`, que debe estar implementada antes.** `HU-54` depende de esta historia.

**Como** El Ejecutante,
**Quiero** que sumar repeticiones con el mismo peso cuente como progreso, que la consolidación exija 12 repeticiones en todas las series durante 4 sesiones, y que bajar el peso nunca me castigue,
**Para** recibir alertas de estancamiento, progresión lenta y caída de volumen solo cuando de verdad ocurren, y saber qué hacer cuando me estanco.

## Descripción

Hoy conviven dos lecturas de la misma sesión, y se contradicen:

- **La clasificación de HU-10** compara repeticiones totales, peso medio y RIR contra la sesión anterior. Alimenta el contador de meseta, la alerta "Progresión muy lenta", la tasa de progresión de Métricas y las etiquetas del historial. Produce alertas que se disparan sin motivo (falsos positivos):
  - **Consolidar** en 12 con el mismo peso da "Mantenimiento": sube el contador de meseta y baja la tasa de progresión.
  - Hacer **menos repeticiones en las series 2 y 3** que en la sesión anterior da "Regresión", aunque otra serie haya ganado.
  - **Bajar el peso**, aunque la aplicación lo pida, da "Regresión" y además una caída de volumen.
  - **Subir el RIR** 1.5 puntos da "Regresión".
- **El motor de rango de HU-46** cuenta una sesión para la racha de subida si la *mayoría* de las series llega a 12. Una sesión 12-12-11 cuenta como tope, cuando todavía no se domina el peso. Y una sesión 12-11-10, de fatiga normal, reinicia la racha.

Esta historia deja **una sola lectura de la sesión**:

- **Progresar es sumar repeticiones.** Con el mismo peso, ganar al menos una repetición en **cualquier** serie, frente a la misma serie de la sesión anterior, es progresión, aunque otra serie haya perdido.
- **Consolidar es dominar el peso.** La sesión cuenta para la racha solo si **todas** las series llegan a 12 o más. Con 4 sesiones seguidas se indica subir el peso.
- **Ajustar el peso no castiga.** Cualquier bajada del peso de trabajo, la pida la aplicación o la decida El Ejecutante, es "Peso ajustado" y se convierte en la nueva base de comparación.
- **Las alertas se mantienen, recalibradas.** El estancamiento solo llega cuando ninguna serie mejora durante N sesiones, y dice qué hacer. La progresión lenta y la caída de volumen dejan de contar como fracaso la consolidación, la subida y el ajuste de peso.

**Estado intermedio hasta `HU-54`.** Siguen como hoy, y `HU-54` los reemplaza:
- la indicación numérica de subida ("Subir carga → X kg") y su precarga, con el incremento de HU-46 calculado sobre el peso de trabajo;
- el aviso en el momento "Ya toca subir el peso";
- la acción "Prueba subir 2.5 kg" de la alerta de progresión lenta;
- el aviso en el momento para cualquier serie con menos de 8 repeticiones;
- la señal "Bajar peso" del resumen, que sale cuando la mayoría de las series quedan por debajo de 8.

---

## Criterios de Aceptación

### Escenario 1: Flujo Principal

#### CA-53.01 — Progresión: sumar repeticiones en cualquier serie

- **Dado** que en la última sesión de un ejercicio e implemento El Ejecutante registró 12-11-10 repeticiones con 20 kg
- **Cuando** en la siguiente sesión, con los mismos 20 kg, registra 12-12-9 (o 12-11-11, o 12-12-10)
- **Entonces** el sistema clasifica el ejercicio como **Progresión**, porque al menos una serie ganó repeticiones frente a la misma serie de la sesión anterior
- **Y** en un puesto de 2 series aplica igual: de 12-10 a 12-11, o de 11-10 a 12-9, también es Progresión
- **Y** la sesión reinicia el contador de estancamiento, cuenta como sesión con avance para la progresión lenta y no se considera caída de volumen

#### CA-53.02 — La fatiga entre series no es regresión

- **Dado** que El Ejecutante entrena un ejercicio de 2 o 3 series con un peso adecuado
- **Cuando** registra, dentro de la misma sesión, menos repeticiones en las series siguientes que en la primera (por ejemplo, 11-9-8, o 11-9 en un puesto de 2 series)
- **Entonces** esa caída dentro de la sesión nunca se clasifica como regresión, estancamiento, progresión lenta ni caída de volumen
- **Y** la sesión se clasifica solo comparando cada serie con la misma serie de la sesión anterior con ese peso
- **Y** esta regla se refiere a la caída dentro de la sesión; una caída frente a la sesión anterior con el mismo peso se trata según CA-53.07 y CA-53.11

#### CA-53.03 — Consolidación: 12 en todas las series

- **Dado** que El Ejecutante entrena un ejercicio de 3 series con 20 kg
- **Cuando** registra **12 o más repeticiones en todas las series** del puesto, con ese peso
- **Entonces** el sistema clasifica el ejercicio como **Consolidación n de 4**, donde n es la cantidad de sesiones de consolidación consecutivas de ese ejercicio e implemento con ese peso
- **Y** la sesión no se clasifica como estancamiento, progresión lenta ni caída de volumen, aunque las repeticiones totales no cambien frente a la anterior
- **Y** en un puesto de 2 series, 12-12 (o 13-12) es Consolidación y 12-11 no
- **Y** si alguna serie de la sesión se hizo con un peso distinto del peso de trabajo, la sesión no es de Consolidación

#### CA-53.04 — Cuatro sesiones de consolidación: indicación de subir el peso

- **Dado** que El Ejecutante lleva 3 sesiones de consolidación consecutivas con 20 kg (racha 3 de 4)
- **Cuando** cierra una cuarta sesión con 12 o más repeticiones en todas las series y el mismo peso
- **Entonces** el resumen post-sesión muestra la indicación de subir el peso vigente (hoy "Subir carga → X kg", con el incremento de HU-46 calculado sobre el peso de trabajo; `HU-54` la reemplaza por una indicación sin número)
- **Y** la indicación se mantiene en las sesiones siguientes mientras El Ejecutante siga consolidando con ese peso
- **Y** la clasificación de esas sesiones es "Consolidación 4 de 4"
- **Y** con 4 de 4 el resumen muestra "Consolidación 4 de 4" y la indicación de subir, sin el texto "Consolidando — sesión n de 4…"

#### CA-53.05 — Peso ajustado: bajar el peso nunca castiga

- **Dado** que en la última sesión de un ejercicio e implemento El Ejecutante trabajó con 20 kg
- **Cuando** en la siguiente sesión su peso de trabajo es menor (por ejemplo, 17.5 kg), sea porque la aplicación se lo indicó o porque lo decidió él
- **Entonces** el sistema clasifica el ejercicio como **Peso ajustado**
- **Y** la sesión no cuenta como regresión, estancamiento, progresión lenta ni caída de volumen
- **Y** el nuevo peso es la base de comparación de las sesiones siguientes: la racha de consolidación arranca de cero con ese peso y el contador de estancamiento se reinicia
- **Y** aunque todas sus series lleguen a 12 o más, la sesión de Peso ajustado no suma a la racha

#### CA-53.06 — Subida de peso: cuenta como progresión

- **Dado** que en la última sesión de un ejercicio e implemento El Ejecutante trabajó con 20 kg
- **Cuando** en la siguiente sesión su peso de trabajo es mayor (por ejemplo, 22.5 kg)
- **Entonces** el sistema clasifica el ejercicio como **Progresión**, aunque haga menos repeticiones (por ejemplo, 9-8-8)
- **Y** el nuevo peso es la base de comparación de las sesiones siguientes y la racha de consolidación arranca de cero con ese peso
- **Y** si en esa sesión de subida todas las series llegan a 12 o más con el nuevo peso, se clasifica como **Consolidación 1 de 4** (cuenta igualmente como avance)

#### CA-53.07 — Estancamiento solo cuando ninguna serie mejora

- **Dado** que El Ejecutante entrena un ejercicio e implemento con el mismo peso de trabajo
- **Cuando** encadena N sesiones consecutivas clasificadas como **Sin avance** (ninguna serie gana repeticiones frente a la sesión anterior y no hay consolidación), siendo N el umbral de estancamiento vigente (base configurable de HU-32, ajustada por la dificultad de progresión del ejercicio de HU-46: 10, 15 o 20 con la base por defecto)
- **Entonces** el sistema marca el ejercicio e implemento como estancado y emite la alerta de estancamiento
- **Y** una sesión de Progresión, de Consolidación o de Peso ajustado, o una subida de peso, reinicia el contador a cero

#### CA-53.08 — Alerta de estancamiento que dice qué hacer

- **Dado** que un ejercicio e implemento quedó estancado según CA-53.07
- **Cuando** El Ejecutante abre la alerta
- **Entonces** el titular dice **"Llevas N sesiones con X kg sin sumar repeticiones en ninguna serie"**, con el nombre del ejercicio y la unidad de captura vigente (kg o lb, HU-30)
- **Y** el detalle propone estas acciones, en este orden, en lugar de las acciones correctivas vigentes (extender repeticiones antes de subir carga, cambiar a la alternativa, rotar la versión):
  1. Revisar descanso, técnica y esfuerzo (RIR) en las series.
  2. Bajar el peso un escalón y volver a construir de 8 a 12 repeticiones.
  3. Cambiar a la alternativa del puesto, si el puesto tiene una.
- **Y** ninguna acción menciona un peso numérico ni un incremento concreto
- **Y** la acción 3 no aparece si el puesto no tiene alternativa
- **Y** la alerta se resuelve sola en cuanto el contador se reinicia (CA-53.07)

### Escenario 2: Validaciones

#### CA-53.09 — Racha de consolidación estricta

- **Dado** que El Ejecutante lleva 2 sesiones de consolidación con 20 kg (racha 2 de 4)
- **Cuando** en la siguiente sesión con 20 kg registra 12-12-11
- **Entonces** la racha vuelve a 0, porque no todas las series llegaron a 12
- **Y** la sesión se clasifica como Progresión o Sin avance según CA-53.01 y CA-53.07, nunca como Consolidación
- **Y** un cambio de peso de trabajo, hacia arriba o hacia abajo, también reinicia la racha
- **Y** registrar el ejercicio con otro implemento no reinicia la racha de este par: esa sesión cuenta para el par del otro implemento (HU-40)
- **Y** en un puesto de 2 series, una sesión 12-11 también reinicia la racha

#### CA-53.10 — Progresión lenta recalibrada

- **Dado** que el sistema evalúa la progresión lenta de un ejercicio en la ventana vigente (6 semanas, mínimo 3 sesiones clasificadas)
- **Cuando** calcula su tasa de avance
- **Entonces** cuentan como sesiones con avance las de **Progresión**, incluidas las de subida de peso, y las de **Consolidación**
- **Y** las sesiones de **Peso ajustado** y la primera sesión de un ejercicio e implemento no cuentan ni a favor ni en contra, ni para el mínimo de 3 sesiones clasificadas
- **Y** los umbrales y niveles vigentes de la alerta (por dificultad de progresión) no cambian

#### CA-53.11 — Caída de volumen recalibrada

- **Dado** que el sistema compara el volumen (tonelaje) de cada grupo muscular entre los dos últimos microciclos
- **Cuando** en el microciclo evaluado algún ejercicio del grupo tuvo una subida de peso o un Peso ajustado
- **Entonces** el volumen de ese ejercicio e implemento no entra en la comparación de ese microciclo con el anterior, así que su caída no dispara la alerta
- **Y** la menor cantidad de repeticiones en las series siguientes frente a la primera, dentro de la sesión, nunca dispara la alerta
- **Y** una caída de repeticiones frente a la sesión anterior con el mismo peso (por ejemplo, de 12-11-10 a 11-9-8) sí entra en la comparación, porque es una caída real de volumen
- **Y** los umbrales y niveles vigentes de la alerta no cambian

#### CA-53.12 — Métricas con la misma definición de avance

- **Dado** que El Ejecutante consulta el panel de Métricas
- **Cuando** revisa la tasa de progresión y la tendencia por grupo muscular
- **Entonces** la tasa de progresión se calcula con la definición de sesión con avance de CA-53.10 y se rotula **"Sesiones con avance"**
- **Y** la tendencia por grupo muscular que usa esa tasa la toma con la nueva definición, y se muestra como hoy (HU-35)

#### CA-53.13 — Clasificación visible en el resumen y el historial

- **Dado** que El Ejecutante cierra una sesión
- **Cuando** consulta el resumen post-sesión, el historial del ejercicio o el detalle de la sesión
- **Entonces** cada ejercicio e implemento del rango 8–12 muestra una de estas clasificaciones: **Progresión**, **Consolidación n de 4**, **Peso ajustado**, **Sin avance** o **Primera sesión** (la primera vez que se registra ese ejercicio con ese implemento)
- **Y** en esos ejercicios dejan de existir las clasificaciones "Progresión positiva", "Mantenimiento" y "Regresión", incluida la regresión por subida de RIR
- **Y** con n de 1 a 3 el resumen muestra "Consolidando — sesión n de 4 con 12 en todas las series" en lugar de "Mantener — N de 4 sesiones en el tope"
- **Y** desaparecen las señales que derivaban de la clasificación anterior ("Suma repeticiones antes de subir peso", "Mantener carga")

#### CA-53.14 — Aviso en el momento al llegar a 12

- **Dado** que El Ejecutante registra una serie con 12 o más repeticiones y la racha del par con el peso de esa serie aún no llega a 4 de 4
- **Cuando** se muestra el aviso en el momento
- **Entonces** dice **"12 repeticiones: si todas las series llegan a 12, esta sesión cuenta para subir el peso (n de 4)"**, en lugar de afirmar que la serie ya cuenta para la subida
- **Y** si el peso de la serie es igual al peso de trabajo de la sesión anterior del par, n es la racha actual más 1
- **Y** si es mayor (subida), n es 1, porque la sesión puede ser Consolidación 1 de 4 con el nuevo peso
- **Y** en la primera sesión del ejercicio con ese implemento, o si el peso es menor que el de la sesión anterior, el aviso dice solo **"12 repeticiones"**, sin conteo, porque esa sesión no suma a la racha
- **Y** con 4 de 4 ya alcanzado, si la serie usa el mismo peso dominado, se mantiene el aviso vigente "Ya toca subir el peso" hasta `HU-54`; si usa otro peso, aplican las variantes anteriores (mayor: "(1 de 4)"; menor: solo "12 repeticiones")

### Escenario 3: Casos Extremos

#### CA-53.15 — Series incompletas o distinto número de series

- **Dado** que un puesto tiene 3 series (o 2) en la sesión
- **Cuando** El Ejecutante registra solo 2 (o solo 1 en un puesto de 2 series)
- **Entonces** la sesión no es de Consolidación y reinicia la racha, porque no completó las series planificadas de esa sesión
- **Y** si la sesión anterior del par tuvo otro número de series (por ejemplo, *Press de Banca Plano* con Mancuerna a 2 series el lunes y a 3 el jueves), cada sesión consolida si todas **sus** series llegan a 12: 12-12 el lunes y 12-12-12 el jueves suman a la misma racha
- **Y** la comparación serie a serie para decidir entre Progresión y Sin avance se hace solo sobre las posiciones que ambas sesiones tienen en común

#### CA-53.16 — Peso corporal con y sin lastre

- **Dado** que El Ejecutante registra un ejercicio de peso corporal
- **Cuando** lo hace sin carga externa (por ejemplo, *Dominadas* con Barra Fija)
- **Entonces** se aplican las mismas reglas comparando solo repeticiones: Progresión, Consolidación n de 4, Sin avance y estancamiento
- **Y** al completar 4 de 4 se mantiene la señal vigente de agregar lastre
- **Y** con «Peso Añadido» el lastre es el peso de trabajo: subirlo es Progresión y bajarlo es Peso ajustado
- **Y** si se estanca sin carga externa, el titular de la alerta dice **"Llevas N sesiones con tu peso corporal sin sumar repeticiones en ninguna serie"** y se omite la acción 2 (bajar el peso)

#### CA-53.17 — Ejercicios fuera del rango 8–12

- **Dado** que un ejercicio es isométrico o "al fallo técnico"
- **Cuando** El Ejecutante lo registra
- **Entonces** no le aplican el rango 8–12 ni la racha de consolidación, como hoy
- **Y** conservan sus clasificaciones y alertas vigentes (por ejemplo, "Progresando / Manteniendo / Regresando" en los isométricos): son la única excepción a CA-53.13

#### CA-53.18 — El RIR ya no decide la clasificación

- **Dado** que El Ejecutante registra el RIR de sus series
- **Cuando** el sistema clasifica la sesión
- **Entonces** el RIR no cambia la clasificación de ningún ejercicio
- **Y** la alerta de RIR fuera de rango y el análisis de causas que la usan siguen como hoy

#### CA-53.19 — Documentación y pruebas actualizadas

- **Dado** que cambian la clasificación por sesión, la racha y la evaluación de las alertas
- **Cuando** se actualiza la documentación
- **Entonces** `domain_and_state_model.md`, `interfaces_contract.md` y `requirements_specification.md` describen la lectura única de la sesión: peso de trabajo, clasificaciones, racha estricta, contador de estancamiento, acciones de la alerta de estancamiento y definición de sesión con avance para la progresión lenta, la caída de volumen y Métricas
- **Y** dejan de describir la clasificación de HU-10 (positiva, mantenimiento, regresión por peso medio, repeticiones totales o RIR) y la lectura por mayoría de HU-46
- **Y** `architecture_blueprint.md` y `system_definition_document.md` dejan de describir la lectura por mayoría estricta y las acciones correctivas escalonadas de meseta vigentes
- **Y** las pruebas existentes de clasificación, racha y alertas se actualizan con los ejemplos de esta historia, y las demás siguen en verde

---

## Información Recopilada

### Usuario y Contexto

- **Tipo de usuario:** El Ejecutante, único usuario local de la aplicación. El Sistema actúa al clasificar cada ejercicio y evaluar las alertas al cerrar la sesión.
- **Permisos requeridos:** Ninguno (aplicación local de un solo usuario).
- **Valor de negocio:** Las alertas dejan de acusar estancamiento, progresión lenta o caída de volumen mientras El Ejecutante suma repeticiones, consolida o ajusta el peso. La alerta de estancamiento que sí llega es real y viene con acciones concretas. La racha de subida mide de verdad que el peso está dominado.

### Reglas de Negocio

1. **Rango global 8–12.** Aplica a todos los ejercicios con o sin carga externa que no sean isométricos ni "al fallo técnico".
2. **Peso de trabajo.** El peso de trabajo de un ejercicio e implemento en una sesión es el de la **última serie registrada**. Con «Peso Añadido» es el lastre. Sin carga externa, no hay peso y solo se comparan repeticiones. Reemplaza el peso de referencia de HU-46 (el peso mayor de las series de la sesión).
3. **Base de comparación.** Cada sesión se compara con la sesión anterior del mismo ejercicio e implemento:
   - Un peso de trabajo mayor es subida. Un peso menor es Peso ajustado.
   - Con el mismo peso de trabajo, se compara serie a serie por posición, solo sobre las posiciones comunes registradas con ese peso de trabajo en ambas sesiones.
4. **Clasificación.** Aplica a los ejercicios del rango 8–12; los isométricos y "al fallo técnico" conservan su clasificación vigente. Se aplica la primera que se cumpla:
   1. **Primera sesión:** sin sesión anterior del par.
   2. **Peso ajustado:** el peso de trabajo bajó.
   3. **Consolidación n de 4:** todas las series del puesto con 12 o más, registradas con el peso de trabajo.
   4. **Progresión:** el peso subió, o al menos una serie ganó repeticiones.
   5. **Sin avance:** ninguno de los anteriores.
5. **Racha de consolidación.** Una sesión de subida con todas las series en 12 o más es Consolidación 1 de 4 con el nuevo peso; la Primera sesión y el Peso ajustado no suman, aunque lleguen a 12. Cuenta sesiones de Consolidación consecutivas del mismo ejercicio e implemento con el mismo peso. Cualquier otra clasificación o un cambio de peso la reinician. Registrar el ejercicio con otro implemento no la afecta, porque es otro par (HU-40). Con 4 de 4 se indica subir el peso.
6. **Estancamiento.** El contador suma 1 por cada sesión Sin avance y vuelve a 0 con cualquier otra clasificación. Con N (umbral vigente de HU-32 y HU-46), el par queda estancado y se emite la alerta, que propone acciones sin pesos numéricos.
7. **Ajustar el peso no castiga.** Una bajada del peso de trabajo, voluntaria o indicada, nunca es regresión, estancamiento, progresión lenta ni caída de volumen.
8. **La fatiga entre series es normal.** Menos repeticiones en las series 2 y 3 que en la primera nunca se penaliza.
9. **Sesión con avance.** Para la progresión lenta y Métricas, cuentan Progresión y Consolidación. Peso ajustado y Primera sesión son neutras: no entran ni en el numerador ni en el denominador, ni en el mínimo de sesiones de la ventana.
10. **El RIR no clasifica.** Solo alimenta su propia alerta y el análisis de causas.
11. **Umbrales sin cambio.** Ventanas, porcentajes y niveles de las alertas siguen como hoy. Cambia qué cuenta, no cuánto.
12. **Estado intermedio.** Hasta `HU-54` siguen como hoy: la indicación numérica de subida y su precarga, calculadas sobre el peso de trabajo; el aviso "Ya toca subir el peso"; la acción "Prueba subir 2.5 kg" de la progresión lenta; el aviso de menos de 8 en cualquier serie; y la señal "Bajar peso" del resumen, que sale cuando la mayoría de las series quedan por debajo de 8.
13. **Instalación fresca.** La aplicación está en beta: cada actualización se instala limpia, desde cero, sin migrar historial.
14. **Puestos de 2 o 3 series.** Todas las reglas aplican igual a puestos de 2 o de 3 series: "todas las series" son las planificadas del puesto en esa sesión, y la comparación serie a serie usa las posiciones que existan en ambas sesiones. Un mismo ejercicio e implemento con distinto número de series en distintos días suma a una sola racha: un cambio en el número de series no la reinicia.

### Interfaz

Pantallas afectadas, sin pantallas nuevas:

- **Resumen post-sesión:** clasificación nueva por ejercicio; texto de consolidación; desaparecen las señales de la clasificación anterior.
- **Sesión activa — aviso en el momento:** texto nuevo al llegar a 12 repeticiones.
- **Alertas — lista y detalle:** titular y acciones nuevas de estancamiento.
- **Métricas:** rótulo "Sesiones con avance".
- **Historial del ejercicio y detalle de sesión:** clasificaciones nuevas.
- **Detalle de ejercicio:** "Se considerará estancado tras N sesiones sin sumar repeticiones".

#### Detalle de Interfaz de Usuario

- **Diseño general:** se reutilizan los componentes vigentes: etiqueta de clasificación por ejercicio, tarjeta de señal del resumen, aviso en línea del formulario de serie (HU-46) y detalle de alerta con acciones sugeridas (HU-33).
- **Campos y controles:** sin controles nuevos. La configuración del umbral base de estancamiento (HU-32) no cambia.
- **Flujo de navegación visual:** sin cambios. La acción "cambiar a la alternativa" mantiene su acceso vigente.
- **Mensajes y feedback:**
  - Clasificaciones: "Progresión", "Consolidación n de 4", "Peso ajustado", "Sin avance", "Primera sesión".
  - Resumen: "Consolidando — sesión n de 4 con 12 en todas las series".
  - Aviso al llegar a 12: "12 repeticiones: si todas las series llegan a 12, esta sesión cuenta para subir el peso (n de 4)"; en la primera sesión del par o con un peso menor que el anterior, solo "12 repeticiones".
  - Alerta: "Llevas N sesiones con X kg sin sumar repeticiones en ninguna serie" y sus tres acciones. Sin carga externa: "Llevas N sesiones con tu peso corporal sin sumar repeticiones en ninguna serie", sin la acción 2.
  - Métricas: "Sesiones con avance".
  - Detalle de ejercicio: "Se considerará estancado tras N sesiones sin sumar repeticiones".

### Sistemas Externos

Ninguno. Toda la operación es local, dentro de la aplicación.

### Disparadores

- El Ejecutante registra una serie con 12 o más repeticiones (aviso en el momento)
- El Ejecutante cierra la sesión (el sistema clasifica cada ejercicio, actualiza la racha y el contador y evalúa estancamiento, progresión lenta y caída de volumen)
- El Ejecutante consulta el resumen post-sesión
- El Ejecutante abre la lista o el detalle de una alerta
- El Ejecutante consulta Métricas
- El Ejecutante consulta el historial de un ejercicio, el detalle de una sesión o el detalle de un ejercicio

> Nota editable: derivados de los criterios de aceptación; confirmar o corregir.

### Entidades del Dominio

- Sesión
- Serie
- Progresión del Ejercicio (por par ejercicio–implemento)
- Alerta
- Ejercicio
- Asignación del Plan

### Alcance y Continuidad

Esta funcionalidad **modifica procesos existentes**:

- reemplaza la clasificación por sesión de HU-10 como base del contador de meseta, la progresión lenta, la tasa de progresión y las etiquetas del historial;
- cambia la lectura de sesión del motor de rango de HU-46: de mayoría a todas las series;
- recalibra las alertas de HU-18 y HU-33 y las métricas de HU-15 y HU-35, con el umbral de HU-32.

No construye un proceso nuevo. Toda la operación es **interna a la aplicación**.

### Preview de Interfaz

**Preview:** [`53.preview.txt`](./53.preview.txt) | **Formato:** ASCII (wireframe de texto)

---

## Contexto y Referencias

**Arquitectura:**
- `docs/architecture/domain_and_state_model.md`: `exercise_progression` (estado, contador, racha), `session_exercise_progression`, alertas.
- `docs/architecture/interfaces_contract.md`: flujos E (sesión activa y resumen), G (Métricas) y H (Alertas).
- `docs/domain/definition/requirements_specification.md`: requisitos de clasificación y alertas.

**Historias hermanas:**
- `HU-51` (Entrenar sin descargas impuestas): prerrequisito. Retira el detector de descarga, que leía la "Regresión" que esta historia elimina.
- `HU-52` (Las máquinas reales de mi gimnasio): independiente.
- `HU-54` (Corregir el peso en el momento): depende de esta historia. Reemplaza la indicación numérica, el aviso de menos de 8 en cualquier serie y la señal "Bajar peso".

**Historias relacionadas:**
- HU-10: clasificación reemplazada.
- HU-46: motor de rango redefinido.
- HU-32: umbral.
- HU-18 y HU-33: alertas.
- HU-15 y HU-35: métricas.
- HU-40: progresión por par.
- HU-30: unidad.

**Lecciones aprendidas:**
- **HU-46 dejó convivir dos lecturas de la misma sesión** (HU-10 y rango) con veredictos contradictorios. Esta historia deja una sola.
- **La regla de mayoría confundió "progresando" con "consolidado".** Dominar un peso exige 12 en todas las series.
- **Comparar repeticiones totales** castiga la fatiga normal entre series y oculta la mejora en una serie concreta.

---

## Definición de Terminado (Inicial)

- [ ] Clasificación única por ejercicio e implemento: Primera sesión, Peso ajustado, Consolidación n de 4, Progresión, Sin avance (CA-53.01 a CA-53.06, CA-53.13)
- [ ] Racha estricta con 12 en todas las series e indicación a los 4 de 4 (CA-53.03, CA-53.04, CA-53.09, CA-53.15)
- [ ] Estancamiento solo sin mejora, con alerta accionable (CA-53.07, CA-53.08)
- [ ] Progresión lenta, caída de volumen y Métricas recalibradas (CA-53.10 a CA-53.12)
- [ ] Aviso al llegar a 12 con la regla estricta (CA-53.14)
- [ ] Peso corporal, isométricos, al fallo y RIR tratados según los criterios (CA-53.16 a CA-53.18)
- [ ] Documentación y pruebas actualizadas (CA-53.19)
- [ ] Instalación fresca validada
