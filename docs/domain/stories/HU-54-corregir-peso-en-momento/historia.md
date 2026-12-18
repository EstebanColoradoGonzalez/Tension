# Historia de Usuario

> **Hija 4 de 4** de la partición de *Progresión sin descarga, alertas sin disparos injustificados y catálogo de máquinas específicas* (25 CAs). Hermanas: [`HU-51`](../HU-51-entrenar-sin-descargas/index.md), [`HU-52`](../HU-52-maquinas-reales-gimnasio/index.md), [`HU-53`](../HU-53-progresar-sumando-repeticiones/index.md). **Depende de `HU-51` y `HU-53`, que deben estar implementadas antes.**

**Como** El Ejecutante,
**Quiero** que la aplicación me obligue a bajar el peso en la segunda serie cuando la primera no llega a 8 repeticiones, y a subirlo en la primera serie cuando ya consolidé, sin sugerirme nunca un peso numérico,
**Para** entrenar siempre con la carga correcta, corregir un peso mal elegido en la misma sesión y decidir yo cuánto subo según lo que hay en mi gimnasio.

## Descripción

`HU-53` dejó una lectura única de la sesión: Progresión, Consolidación n de 4, Peso ajustado, Sin avance y Primera sesión. Con 4 sesiones de consolidación indica subir el peso. Quedan tres comportamientos heredados de HU-46 que esta historia reemplaza:

1. **La subida es numérica.** El sistema suma 2.5 kg (tren superior) o 5 kg (tren inferior), siempre en kg, y muestra "Subir carga → X kg" en el resumen, "X kg ▲ subida" en la lista y el preview, y precarga ese peso en el formulario. Las alertas también dicen "sube 2.5 kg". Ese incremento no corresponde a ningún gimnasio real: las mancuernas suben de 2.5 en 2.5 kg, las poleas de 10 en 10 lb, y una máquina al tope se carga con un disco extra sobre la pila. **El sistema deja de calcular y de sugerir un número.** Solo indica que es momento de subir, y **no deja guardar la primera serie** de la siguiente sesión si el peso no es mayor que el dominado.
2. **El aviso de peso excesivo no distingue series.** Hoy sale en cualquier serie con menos de 8 repeticiones, y la señal "Bajar peso" del resumen exige que la mayoría de las series quede por debajo de 8. Las series 2 y 3 con menos repeticiones son fatiga normal. **Lo que revela un peso excesivo es la primera serie.** Si la primera serie no llega a 8, en cualquier sesión, la aplicación avisa en el momento y **no deja guardar la segunda serie sin bajar el peso**. El peso más bajo queda precargado para lo que sigue, y el resumen ya no necesita la señal "Bajar peso".
3. **La precarga y la lista no siempre coinciden.** El formulario podía mostrar un peso y la lista otro. **Ambos muestran el último peso registrado.**

---

## Criterios de Aceptación

### Escenario 1: Flujo Principal

#### CA-54.01 — Indicación de subir el peso, sin valor numérico

- **Dado** que un ejercicio e implemento completó 4 sesiones de consolidación con 20 kg (`HU-53`)
- **Cuando** El Ejecutante consulta el resumen post-sesión, la lista de ejercicios de la sesión siguiente o el preview
- **Entonces** ve **"Es momento de subir el peso — tú eliges cuánto"**
- **Y** en ninguna de esas pantallas aparece un peso sugerido ni un incremento ("Subir carga → X kg", "X kg ▲ subida")
- **Y** la indicación queda pendiente para ese ejercicio e implemento hasta que El Ejecutante la cumpla (CA-54.03)
- **Y** ya no desaparece aunque una sesión posterior no consolide: reemplaza la persistencia "mientras siga consolidando" de `HU-53`

#### CA-54.02 — Ningún peso numérico sugerido en toda la aplicación

- **Dado** que la aplicación ya no calcula incrementos de carga
- **Cuando** El Ejecutante recorre el resumen, la sesión activa, el preview, el formulario de serie y las alertas
- **Entonces** ningún texto sugiere un peso ni un incremento concreto
- **Y** las acciones sugeridas de la alerta de progresión lenta, que hoy dicen "Prueba subir 2.5 kg", proponen las mismas acciones sin número que la alerta de estancamiento de `HU-53`:
  1. Revisar descanso, técnica y esfuerzo (RIR) en las series.
  2. Bajar el peso un escalón y volver a construir de 8 a 12 repeticiones.
  3. Cambiar a la alternativa del puesto, si el puesto tiene una.
- **Y** la acción 3 no aparece si el puesto no tiene alternativa, y la acción 2 no aparece en ejercicios de peso corporal sin carga externa
- **Y** el sistema no calcula ni guarda un peso propuesto mayor que el último registrado

#### CA-54.03 — Subida obligatoria en la primera serie

- **Dado** que un ejercicio e implemento tiene pendiente la indicación de subir el peso y el peso dominado es 20 kg
- **Cuando** El Ejecutante intenta guardar la **primera serie** de ese ejercicio con ese implemento con 20 kg o menos
- **Entonces** el sistema no guarda la serie y muestra junto al campo de peso **"Ya dominaste 20 kg: sube el peso para registrar esta serie"**
- **Y** al guardarla con un peso mayor (por ejemplo, 22.5 kg, o 21 kg si así salta su máquina), la serie se registra y la indicación se da por cumplida
- **Y** las series siguientes (la segunda, y la tercera si el puesto tiene 3) se precargan con el último peso registrado (22.5 kg) y se guardan sin esta restricción

#### CA-54.04 — Peso excesivo en la primera serie: aviso inmediato

- **Dado** que El Ejecutante registra un ejercicio con carga externa en cualquier sesión: la primera vez que lo hace, la primera sesión tras una subida o una sesión cualquiera
- **Cuando** guarda la **primera serie** con menos de 8 repeticiones (por ejemplo, 7 repeticiones con 25 kg)
- **Entonces** la serie se guarda y el sistema avisa en ese momento: **"No llegaste a 8 repeticiones: este peso es demasiado alto. Baja el peso para la siguiente serie"**
- **Y** el formulario de la segunda serie se abre con ese aviso visible

#### CA-54.05 — Bajada obligatoria en la segunda serie

- **Dado** que la primera serie de un ejercicio con carga externa quedó por debajo de 8 repeticiones con 25 kg
- **Cuando** El Ejecutante intenta guardar la **segunda serie** con 25 kg o más
- **Entonces** el sistema no guarda la serie y muestra junto al campo de peso **"Baja el peso: en la primera serie no llegaste a 8 repeticiones con 25 kg"**
- **Y** al guardarla con un peso menor (por ejemplo, 22.5 kg), la serie se registra
- **Y** ese peso queda precargado en la tercera serie y, si el ejercicio tiene 2 series, en la primera serie de la próxima sesión

#### CA-54.06 — La corrección en el momento reemplaza la señal del resumen

- **Dado** que El Ejecutante bajó el peso en la segunda serie por la regla de la primera serie
- **Cuando** cierra la sesión y consulta el resumen
- **Entonces** no aparece la señal "Bajar peso / Tú eliges cuánto": la corrección ya se hizo en el momento
- **Y** el ejercicio se clasifica como **Peso ajustado** (`HU-53`), sin compararlo con la sesión anterior: no cuenta como regresión, estancamiento, progresión lenta ni caída de volumen
- **Y** el último peso registrado es la base de las sesiones siguientes y la racha de consolidación arranca de cero con él
- **Y** si es la primera vez que se registra ese ejercicio con ese implemento, la sesión se rotula Primera sesión, igualmente neutra

#### CA-54.07 — Peso precargado coherente

- **Dado** que El Ejecutante registra series de un ejercicio e implemento
- **Cuando** abre el formulario de la siguiente serie o de la primera serie de la próxima sesión
- **Entonces** el peso precargado es el **último peso registrado** con ese ejercicio e implemento
- **Y** la lista de ejercicios de la sesión y el preview muestran ese mismo peso, nunca uno distinto

### Escenario 2: Validaciones

#### CA-54.08 — La regla del peso excesivo aplica solo a la primera serie

- **Dado** que la primera serie de un ejercicio llegó a 8 o más repeticiones
- **Cuando** la segunda o la tercera serie quedan por debajo de 8 (por ejemplo, 9-7-6)
- **Entonces** el sistema no muestra ningún aviso de bajar el peso y no bloquea ninguna serie
- **Y** desaparece el aviso vigente que sale en cualquier serie con menos de 8 repeticiones
- **Y** si tras bajar el peso la segunda serie también queda por debajo de 8, la tercera no se bloquea

#### CA-54.09 — Aviso de tope sin número

- **Dado** que un ejercicio e implemento lleva 3 de 4 sesiones de consolidación
- **Cuando** en la sesión en curso El Ejecutante guarda la última serie del puesto y todas las series llegan a 12 o más repeticiones con el mismo peso
- **Entonces** el aviso en el momento dice "Es momento de subir el peso — tú eliges cuánto", en lugar del aviso "(4 de 4)" de `HU-53`
- **Y** las series con 12 o más que todavía no completan la sesión mantienen el aviso de `HU-53`
- **Y** desaparece el aviso "Ya toca subir el peso"

#### CA-54.10 — Comparación de pesos en kg o lb

- **Dado** que El Ejecutante captura la carga en kg o en lb (HU-30)
- **Cuando** el sistema evalúa si un peso es mayor que el dominado o menor que el de la primera serie
- **Entonces** compara la carga real, sea cual sea la unidad en que se capturó
- **Y** los mensajes muestran el peso en la unidad de captura configurada (HU-30), con su regla de redondeo vigente

#### CA-54.11 — Corregir una serie respeta las mismas reglas

- **Dado** que El Ejecutante corrige la última serie registrada (HU-47)
- **Cuando** la serie corregida es la primera y la indicación de subir estaba pendiente, o es la segunda y la primera quedó por debajo de 8
- **Entonces** la corrección solo se guarda si cumple la misma restricción de peso (CA-54.03 o CA-54.05)
- **Y** si El Ejecutante corrige la primera serie a 8 o más repeticiones antes de registrar la segunda, desaparecen el aviso y el bloqueo de la segunda serie
- **Y** si la corrige de 8 o más a menos de 8 antes de registrar la segunda, aparece el aviso y la segunda serie queda sujeta a la bajada obligatoria

### Escenario 3: Casos Extremos

#### CA-54.12 — Peso corporal sin lastre

- **Dado** que El Ejecutante registra un ejercicio de peso corporal sin carga externa (por ejemplo, *Dominadas* con Barra Fija)
- **Cuando** la primera serie queda por debajo de 8 repeticiones
- **Entonces** el sistema muestra el aviso, pero no bloquea la segunda serie, porque no hay peso que bajar
- **Y** cuando ese ejercicio e implemento completa 4 sesiones de consolidación y el ejercicio admite «Peso Añadido», la indicación, que reemplaza la señal vigente de añadir peso extra de HU-46, dice **"Es momento de agregar lastre — tú eliges cuánto"**
- **Y** mientras esa indicación esté pendiente, la primera serie con el mismo implemento sin lastre no se guarda y muestra "Ya dominas tu peso corporal: agrega lastre con «Peso Añadido» para registrar esta serie"
- **Y** la indicación se da por cumplida al registrar la primera serie del ejercicio con «Peso Añadido» y un lastre mayor que 0
- **Y** al cumplirse, la racha de consolidación del par sin lastre vuelve a 0
- **Y** si el ejercicio no admite «Peso Añadido», no hay indicación ni bloqueo: sigue progresando en repeticiones
- **Y** con la Máquina de Dominadas Asistidas, que no captura carga, solo se muestra el aviso de menos de 8: no hay indicación ni bloqueo de subida, porque ahí progresar es quitar contrapeso

#### CA-54.13 — Peso corporal con lastre

- **Dado** que El Ejecutante registra un ejercicio de peso corporal con «Peso Añadido»
- **Cuando** aplican la subida obligatoria (CA-54.03) o la bajada obligatoria (CA-54.05)
- **Entonces** se evalúan sobre el lastre: mayor que el lastre dominado, o menor que el lastre de la primera serie
- **Y** una serie con «Peso Añadido» y lastre 0 no se guarda, por la validación vigente (lastre mayor que 0)

#### CA-54.14 — Cambiar de implemento libera las restricciones

- **Dado** que un ejercicio tiene pendiente la indicación de subir el peso con Mancuerna
- **Cuando** El Ejecutante registra la primera serie con otro implemento admitido (por ejemplo, Polea)
- **Entonces** la serie se guarda sin la restricción de CA-54.03, porque cada implemento lleva su propio historial, racha e indicación (HU-40)
- **Y** la indicación pendiente con Mancuerna se conserva para cuando vuelva a usarla
- **Y** la única excepción es la de peso corporal de CA-54.12: ahí registrar con «Peso Añadido» es justamente cómo se cumple la indicación
- **Y** si la primera serie de la sesión fue con un implemento y la segunda es con otro, la bajada obligatoria de CA-54.05 no aplica a la segunda

#### CA-54.15 — Subida que resulta excesiva

- **Dado** que El Ejecutante subió de 20 kg a 22.5 kg en la primera serie, cumpliendo CA-54.03
- **Cuando** esa primera serie queda por debajo de 8 repeticiones
- **Entonces** aplica CA-54.05: debe bajar el peso en la segunda serie, y puede volver a 20 kg
- **Y** la subida se da por cumplida y la indicación deja de estar pendiente
- **Y** el ejercicio se clasifica como Peso ajustado (CA-54.06) y la próxima sesión precarga el último peso registrado

#### CA-54.16 — Ejercicios fuera del rango 8–12

- **Dado** que un ejercicio es isométrico o "al fallo técnico"
- **Cuando** El Ejecutante lo registra
- **Entonces** no le aplican la regla del peso excesivo, la subida obligatoria ni la indicación de subir el peso

#### CA-54.17 — Documentación y pruebas actualizadas

- **Dado** que cambian la indicación de subida, la precarga y las validaciones al guardar una serie
- **Cuando** se actualiza la documentación
- **Entonces** `domain_and_state_model.md`, `interfaces_contract.md` y `requirements_specification.md` describen la indicación pendiente por ejercicio e implemento, las dos restricciones al guardar o corregir una serie con sus mensajes, la precarga del último peso y la ausencia de incrementos numéricos
- **Y** dejan de describir el incremento por grupo muscular (2.5 / 5 kg), el peso propuesto con subida, el aviso de menos de 8 en cualquier serie y la señal "Bajar peso" del resumen
- **Y** `system_definition_document.md` retira o reescribe la Restricción 2 (incremento mínimo de 2.5 / 5 kg) y `architecture_blueprint.md` deja de describir el incremento por grupo muscular
- **Y** las pruebas existentes de prescripción, precarga, avisos y señales se actualizan, y las demás siguen en verde

---

## Información Recopilada

### Usuario y Contexto

- **Tipo de usuario:** El Ejecutante, único usuario local de la aplicación. El Sistema valida cada serie al guardarla o corregirla.
- **Permisos requeridos:** Ninguno (aplicación local de un solo usuario).
- **Valor de negocio:** Un peso mal elegido se corrige en la misma sesión, no una sesión después. Una subida pendiente no se posterga indefinidamente. El Ejecutante decide cuánto sube según los saltos reales de su gimnasio, sin números inventados por la aplicación.

### Reglas de Negocio

1. **Sin incrementos numéricos.** El sistema nunca calcula ni sugiere un peso ni un incremento. Los saltos dependen del implemento y del gimnasio, y no se parametrizan.
2. **Indicación pendiente.** Una sesión de consolidación es la que completa todas las series del puesto con 12 o más repeticiones y el mismo peso de trabajo (`HU-53`). Con 4 consecutivas, el ejercicio e implemento queda con la indicación de subir pendiente hasta que se cumpla, aunque una sesión posterior no consolide.
3. **Subida obligatoria.** Con la indicación pendiente, la primera serie con ese implemento solo se guarda con un peso mayor que el dominado. Al guardarla, la indicación se cumple. Las series siguientes no tienen restricción. Si la máquina está al tope, El Ejecutante agrega peso externo sobre la pila.
4. **Peso excesivo.** Si la primera serie de cualquier sesión queda por debajo de 8 repeticiones, se avisa al instante y la segunda serie con el mismo implemento solo se guarda con un peso menor. Aplica solo a la primera serie.
5. **Peso corporal.** Sin carga externa, el peso excesivo solo se avisa. La subida obligatoria exige agregar lastre con «Peso Añadido» y se cumple con la primera serie con lastre mayor que 0. Si el ejercicio no admite «Peso Añadido», o se registra con la Máquina de Dominadas Asistidas, no hay indicación ni bloqueo. Con lastre, ambas reglas se evalúan sobre el lastre, y el lastre 0 no se admite.
6. **Precarga.** El peso precargado, y el que muestran la lista y el preview, es el último registrado con ese ejercicio e implemento.
7. **Ajustar en el momento no castiga.** Esta historia amplía la clasificación de `HU-53`: una sesión en la que se aplicó la bajada obligatoria es Peso ajustado aunque su peso de trabajo no sea menor que el de la sesión anterior, y no se compara con ella. Precedencia: Primera sesión > Peso ajustado > Consolidación > Progresión > Sin avance.
8. **Corregir no evade las reglas.** La corrección de la última serie (HU-47) aplica las mismas restricciones.
9. **Cada implemento, sus reglas.** La indicación y las restricciones son por par ejercicio–implemento (HU-40).
10. **Unidad indiferente.** Las comparaciones usan la carga real; los mensajes, la unidad de captura configurada y su redondeo (HU-30).
11. **Instalación fresca.** La aplicación está en beta: cada actualización se instala limpia, desde cero, sin migrar historial.
12. **Puestos de 2 o 3 series.** Las reglas aplican igual a puestos de 2 o de 3 series. En un puesto de 2 series, el peso bajado en la segunda serie es el que se precarga en la primera serie de la próxima sesión.

### Interfaz

Pantallas afectadas, sin pantallas nuevas:

- **Sesión activa — formulario de registro y de corrección de serie:** aviso de peso excesivo, bloqueo de la segunda serie, bloqueo de la primera serie tras la indicación, precarga del último peso y aviso de tope sin número.
- **Sesión activa — lista de ejercicios y preview:** indicación sin número; el peso mostrado es el último registrado.
- **Resumen post-sesión:** indicación sin número; desaparece la señal "Bajar peso".
- **Alertas — detalle:** las acciones de progresión lenta quedan sin número.

#### Detalle de Interfaz de Usuario

- **Diseño general:** se reutilizan el aviso en línea del formulario de serie (HU-46), la tarjeta de señal del resumen y el indicador de la lista de ejercicios.
- **Campos y controles:** el botón Guardar sigue visible. Si el peso no cumple la restricción, la serie no se guarda y el mensaje aparece junto al campo de peso, que conserva lo digitado para corregirlo.
- **Flujo de navegación visual:** tras guardar una primera serie con menos de 8 repeticiones, el formulario de la segunda serie se abre con el aviso visible y el peso de la primera precargado, listo para bajarlo.
- **Mensajes y feedback:**
  - Peso excesivo: "No llegaste a 8 repeticiones: este peso es demasiado alto. Baja el peso para la siguiente serie".
  - Bloqueo de la segunda serie: "Baja el peso: en la primera serie no llegaste a 8 repeticiones con X kg".
  - Bloqueo de subida: "Ya dominaste X kg: sube el peso para registrar esta serie".
  - Bloqueo de subida en peso corporal: "Ya dominas tu peso corporal: agrega lastre con «Peso Añadido» para registrar esta serie".
  - Indicación: "Es momento de subir el peso — tú eliges cuánto" o "Es momento de agregar lastre — tú eliges cuánto".
  - Los pesos se muestran en la unidad de captura vigente (HU-30).

### Sistemas Externos

Ninguno. Toda la operación es local, dentro de la aplicación.

### Disparadores

- El Ejecutante guarda la primera serie de un ejercicio en la sesión activa (validación de subida y aviso de peso excesivo)
- El Ejecutante guarda la segunda serie de un ejercicio en la sesión activa (validación de bajada)
- El Ejecutante corrige la última serie registrada
- El Ejecutante abre el formulario de una serie (precarga)
- El Ejecutante cierra la sesión (clasificación Peso ajustado e indicación de subida)
- El Ejecutante consulta el resumen post-sesión, la lista de ejercicios, el preview o el detalle de una alerta

> Nota editable: derivados de los criterios de aceptación; confirmar o corregir.

### Entidades del Dominio

- Serie
- Sesión
- Progresión del Ejercicio (por par ejercicio–implemento)
- Alerta

### Alcance y Continuidad

Esta funcionalidad **modifica procesos existentes**:

- reemplaza la sugerencia numérica de subida de HU-46, con su incremento por grupo muscular;
- reemplaza el aviso de menos de 8 en cualquier serie y la señal "Bajar peso" del resumen;
- ajusta la precarga de HU-31 y HU-46;
- agrega, por primera vez, dos restricciones al guardar o corregir una serie (HU-06, HU-47) sobre la clasificación de `HU-53`.

HU-46 había definido que los avisos nunca bloquean. Esta historia introduce los dos primeros bloqueos por progresión, confirmados por El Ejecutante.

Toda la operación es **interna a la aplicación**.

### Preview de Interfaz

**Preview:** [`54.preview.txt`](./54.preview.txt) | **Formato:** ASCII (wireframe de texto)

---

## Contexto y Referencias

**Arquitectura:**
- `docs/architecture/domain_and_state_model.md`: `exercise_progression`, `exercise_set`.
- `docs/architecture/interfaces_contract.md`: flujo E (registro y corrección de serie, lista, preview, resumen) y flujo H (acciones de alerta).
- `docs/domain/definition/requirements_specification.md`

**Historias hermanas:**
- `HU-51` (Entrenar sin descargas impuestas): prerrequisito. Su precarga al 60% contradecía estas reglas.
- `HU-52` (Las máquinas reales de mi gimnasio): independiente.
- `HU-53` (Progresar es sumar repeticiones): prerrequisito. Genera la indicación de 4 de 4 y la clasificación Peso ajustado.

**Historias relacionadas:**
- HU-46: aviso, señal y subida numérica que se reemplazan.
- HU-06: registro de serie.
- HU-47: corrección de la última serie.
- HU-31: memoria del último peso.
- HU-40: por par ejercicio–implemento.
- HU-30: unidad.
- HU-33: acciones de alerta.
- HU-39 y HU-49: peso corporal y lastre.

**Lecciones aprendidas:**
- **Un incremento fijo por grupo muscular** (2.5 / 5 kg, siempre en kg) no corresponde a ningún gimnasio real. La decisión de cuánto subir es de El Ejecutante.
- **Un aviso que no bloquea** deja que la sesión entera se haga con un peso inadecuado o que una subida se postergue sin fin. La corrección en el momento, sobre la serie que de verdad informa, evita la sesión perdida.
- **El formulario y la lista mostraban pesos distintos** después de una prescripción. Una sola fuente, el último peso registrado, elimina la incoherencia.

---

## Definición de Terminado (Inicial)

- [ ] Indicación de subida sin número en resumen, lista, preview y avisos; ningún incremento numérico en la aplicación (CA-54.01, CA-54.02, CA-54.09)
- [ ] Subida obligatoria en la primera serie (CA-54.03)
- [ ] Aviso de peso excesivo y bajada obligatoria en la segunda serie, solo por la primera serie (CA-54.04, CA-54.05, CA-54.08)
- [ ] Sin señal "Bajar peso" en el resumen y clasificación Peso ajustado (CA-54.06)
- [ ] Precarga coherente con el último peso (CA-54.07)
- [ ] kg/lb, corrección de serie, peso corporal, cambio de implemento, subida excesiva y exclusiones (CA-54.10 a CA-54.16)
- [ ] Documentación y pruebas actualizadas (CA-54.17)
- [ ] Instalación fresca validada
