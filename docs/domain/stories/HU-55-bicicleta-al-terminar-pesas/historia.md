# Historia de Usuario

> **Hija 1 de 4** de la partición de *Cardio en bicicleta al final de la sesión* (22 CAs). Hermanas: [`HU-56`](../HU-56-bicicleta-aumenta-conmigo/index.md), [`HU-57`](../HU-57-bicicleta-a-mi-medida/index.md), [`HU-58`](../HU-58-mi-cardio-en-metricas/index.md). No depende de ninguna hermana.

**Como** El Ejecutante,
**Quiero** que el plan por defecto incluya bicicleta estática como último ejercicio de la sesión, con una cuenta regresiva que siga corriendo aunque bloquee el teléfono o use otra aplicación,
**Para** empezar a hacer cardio después de las pesas con una dosis moderada, sin otra aplicación y sin afectar mis estadísticas de fuerza.

## Descripción

El plan por defecto no tiene cardio. El Ejecutante lleva 8 meses entrenando pesas sin hacerlo, y un experto le recomendó bicicleta estática **siempre después de las pesas**, empezando con 3 sesiones de 15 minutos.

Esta historia entrega:

1. **La bicicleta en el plan por defecto** con los tiempos de adaptación: 15 minutos lunes, jueves y viernes, y 5 opcionales en los días de pierna.
2. **Una cuenta regresiva** que sigue en segundo plano. El cronómetro ascendente (HU-22) se conserva.
3. **El cardio en el resumen y el historial**, sin tocar las estadísticas de pesas.

Los tiempos son fijos en esta historia. `HU-56` los hace aumentar y `HU-57` permite modificarlos.

---

## Criterios de Aceptación

### Escenario 1: Flujo Principal

#### CA-55.01 — Bicicleta Estática en el Diccionario

- **Dado** que la aplicación se instala por primera vez
- **Cuando** El Ejecutante consulta el Diccionario
- **Entonces** existe el ejercicio **Bicicleta Estática**, con su imagen, la categoría **Cardio** y el equipamiento **Bicicleta Estática**
- **Y** no tiene zonas musculares, porcentaje de peso corporal ni dificultad de progresión
- **Y** ningún otro ejercicio cambia de categoría
- **Y** el formulario de crear ejercicio no ofrece la categoría Cardio

#### CA-55.02 — Bicicleta al final de las rutinas del plan por defecto

- **Dado** que la aplicación se instala por primera vez
- **Cuando** El Ejecutante consulta el plan por defecto
- **Entonces** la bicicleta es el **último** ejercicio de estas rutinas:

| Rutina (día por defecto) | Tipo de sesión | Tiempo |
|---|---|---|
| 1. Push, Deltoides (lunes) | Zona 2 | 15 min |
| 3. Lower, Cuádriceps (miércoles) | Muy suave, **opcional** | 5 min |
| 4. Push, Tríceps (jueves) | Zona 2 | 15 min |
| 5. Pull, Trapecios y Espalda Media (viernes) | Suave | 15 min |
| 6. Lower, Isquiotibiales y Glúteo (sábado) | Muy suave, **opcional** | 5 min |

- **Y** la Rutina 2, Pull, Dorsal (martes), no tiene bicicleta
- **Y** los ejercicios de pesas conservan su orden, series, repeticiones e implemento sugerido
- **Y** la bicicleta pertenece a la rutina: si El Ejecutante reasigna la rutina a otro día, la bicicleta va con ella

#### CA-55.03 — Bicicleta en la sesión y en el preview

- **Dado** que la rutina del día incluye bicicleta
- **Cuando** El Ejecutante abre el preview o la sesión activa
- **Entonces** la ve al final de la lista con su tiempo ("15 min"), su tipo y, si aplica, la etiqueta **"Opcional"**
- **Y** no muestra series, repeticiones, peso ni RIR
- **Y** el avance de ejercicios de la sesión cuenta solo las pesas

#### CA-55.04 — Cuenta regresiva

- **Dado** que El Ejecutante abre la bicicleta con 15 min previstos
- **Cuando** pulsa **Iniciar**
- **Entonces** la cuenta baja de 15:00 a 00:00 y muestra el tiempo restante en minutos y segundos
- **Y** la pantalla muestra la guía según el tipo de sesión:
  - **Zona 2:** "75 a 85 RPM, resistencia baja a media. Respiración agitada, pero puedes decir frases cortas."
  - **Suave:** "Ritmo cómodo y continuo, resistencia baja. Esfuerzo 6 de 10."
  - **Muy suave:** "Pedaleo muy ligero para soltar las piernas."
- **Y** al llegar a 00:00 el sistema avisa con sonido y vibración, guarda el tiempo completo y da la bicicleta por terminada sin pedir nada más

#### CA-55.05 — La cuenta sigue fuera de la pantalla

- **Dado** que la cuenta regresiva está en marcha
- **Cuando** El Ejecutante bloquea el teléfono, minimiza la aplicación, usa otra o navega a otra pantalla de Tension
- **Entonces** la cuenta continúa sin perder tiempo y una notificación muestra el tiempo restante
- **Y** al tocar la notificación vuelve a la cuenta regresiva
- **Y** los avisos de sonido y vibración llegan igual
- **Y** la música o el podcast siguen sonando durante la cuenta y después de cada aviso

#### CA-55.06 — Detener antes de tiempo

- **Dado** que quedan 5:00 de una bicicleta de 15 min
- **Cuando** El Ejecutante pulsa **Detener**
- **Entonces** el sistema pregunta **"¿Terminar con 10:00?"**, con las opciones **Guardar** y **Seguir pedaleando**, y la cuenta continúa mientras decide
- **Y** al guardar, registra el tiempo que llevaba al pulsar **Detener** (10:00) y da la bicicleta por terminada
- **Y** con **Seguir pedaleando** la cuenta sigue sin perder tiempo
- **Y** si la cuenta llega a 00:00 con la pregunta abierta, la pregunta se cierra y se guarda el tiempo completo

#### CA-55.07 — Resumen e historial

- **Dado** que El Ejecutante registró bicicleta en una sesión
- **Cuando** consulta el resumen post-sesión o el detalle en el historial
- **Entonces** ve un bloque de cardio separado de las pesas, con el tipo, el tiempo realizado y el previsto ("Zona 2: 10:00 de 15:00")
- **Y** si no hizo la bicicleta, el bloque no aparece ni se muestra ningún reproche

### Escenario 2: Validaciones

#### CA-55.08 — No hacer la bicicleta no castiga

- **Dado** que El Ejecutante terminó todos los ejercicios de pesas y no hizo la bicicleta, o la detuvo antes
- **Cuando** cierra la sesión
- **Entonces** la sesión queda **Completada**
- **Y** la adherencia, las alertas y el árbol dan el mismo resultado que si la hubiera hecho
- **Y** esto aplica tanto a la bicicleta opcional como a la no opcional

#### CA-55.09 — El cardio no altera las estadísticas de pesas

- **Dado** que una sesión tiene bicicleta registrada
- **Cuando** el sistema calcula tonelaje, volumen por grupo muscular, RIR promedio, progresión, 1RM estimado y alertas
- **Entonces** el resultado es idéntico al de la misma sesión sin bicicleta

#### CA-55.10 — Cierre con la cuenta en marcha

- **Dado** que la cuenta regresiva está en marcha
- **Cuando** El Ejecutante intenta cerrar la sesión
- **Entonces** el sistema le pide primero guardar el tiempo transcurrido o seguir pedaleando
- **Y** si lleva menos de 1 minuto, le ofrece cerrar sin guardar la bicicleta o seguir pedaleando
- **Y** nunca cierra la sesión descartando minutos en silencio

#### CA-55.11 — Al menos una serie de pesas para cerrar

- **Dado** que El Ejecutante solo registró bicicleta
- **Cuando** intenta cerrar la sesión
- **Entonces** el cierre sigue deshabilitado, como hoy, hasta registrar al menos una serie de pesas
- **Y** si marca "Hoy no entreno" con bicicleta registrada o en marcha, el sistema avisa antes **"Perderás 10:00 de bicicleta: sin una serie de pesas la sesión no se guarda"**, con las opciones **Descartar** y **Volver a la sesión**
- **Y** al descartar, la sesión y sus minutos se eliminan, y la cuenta se detiene si estaba en marcha
- **Y** si la sesión queda abierta hasta otro día sin series de pesas, se descarta con sus minutos, sin aviso

#### CA-55.12 — La bicicleta del plan no se modifica todavía

- **Dado** que la bicicleta forma parte del plan por defecto
- **Cuando** El Ejecutante edita el plan o ajusta la sesión del día
- **Entonces** la bicicleta se muestra sin opciones para cambiar su tiempo, moverla o retirarla
- **Y** no aparece entre los ejercicios que se pueden asignar, añadir a la sesión o usar como alternativa
- **Y** la restricción entre Empuje, Jalón y Pierna sigue igual

### Escenario 3: Casos Extremos

#### CA-55.13 — Menos de un minuto

- **Dado** que la cuenta lleva menos de 1 minuto
- **Cuando** El Ejecutante la detiene
- **Entonces** no se guarda ningún registro y la bicicleta queda disponible para iniciarla de nuevo

#### CA-55.14 — La aplicación se cierra durante la cuenta

- **Dado** que la cuenta está en marcha y el teléfono cierra la aplicación
- **Cuando** El Ejecutante vuelve a abrirla
- **Entonces** la cuenta aparece con el tiempo restante correcto
- **Y** si el tiempo ya se cumplió, la bicicleta aparece terminada con el tiempo completo
- **Y** si el teléfono se apagó, la cuenta se pierde y la bicicleta queda disponible para iniciarla de nuevo

#### CA-55.15 — Notificaciones no permitidas

- **Dado** que El Ejecutante no permite notificaciones a la aplicación
- **Cuando** inicia la bicicleta
- **Entonces** la cuenta funciona y sigue corriendo en segundo plano, y el sonido y la vibración llegan igual
- **Y** el sistema le informa una vez que no verá el tiempo restante fuera de la aplicación

#### CA-55.16 — El cronómetro ascendente se conserva

- **Dado** que un ejercicio se prescribe por rango de segundos, como una plancha
- **Cuando** El Ejecutante registra una serie
- **Entonces** el cronómetro sigue contando hacia arriba, con las reglas de HU-22

#### CA-55.17 — Respaldo y restauración

- **Dado** que El Ejecutante tiene bicicletas registradas
- **Cuando** exporta un respaldo y lo restaura
- **Entonces** recupera los registros con su tipo, tiempo realizado y tiempo previsto
- **Y** un respaldo de un formato anterior se rechaza con un mensaje explícito

---

## Información Recopilada

### Usuario y Contexto

- **Tipo de usuario:** El Ejecutante, único usuario de la aplicación.
- **Permisos requeridos:** Ninguno dentro de la aplicación. El teléfono puede pedir permiso de notificaciones.
- **Valor de negocio:** El Ejecutante incorpora cardio sin planearlo aparte ni usar otra aplicación para medir el tiempo, y empieza con una dosis que su cuerpo tolera.

### Reglas de Negocio

1. **La bicicleta va después de las pesas.** Siempre es el último ejercicio de la lista, aunque no se bloquea iniciarla antes.
2. **El cardio nunca castiga.** No hacerlo no afecta el estado de la sesión, la adherencia, las alertas ni el árbol.
3. **Solo se registra el tiempo.** Resistencia, RPM y esfuerzo son guía en pantalla, no datos.
4. **Se guarda el tiempo real,** desde 1 minuto.
5. **No hay pausa.** La cuenta se inicia y se detiene.
6. **Una sesión no se cierra solo con bicicleta.** Se conserva la regla de al menos una serie de pesas. Sin ella, los minutos se descartan.
7. **Dosis semanal prevista:** 45 min (3 sesiones de 15), sin contar las opcionales.

### Interfaz

- **Diccionario y plan:** la bicicleta con su imagen, y al final de cada rutina.
- **Preview y sesión activa:** tarjeta de bicicleta al final de la lista.
- **Cuenta regresiva (pantalla nueva):** se abre al tocar la tarjeta en la sesión.
- **Resumen e historial:** bloque de cardio.

#### Detalle de Interfaz de Usuario

- **Diseño general:** la cuenta regresiva muestra un anillo de progreso con el tiempo restante en grande, el tipo de sesión y la guía.
- **Campos y controles:** Iniciar, Detener, Guardar y Seguir pedaleando.
- **Flujo de navegación visual:** sesión activa → bicicleta → cuenta regresiva → sesión activa con la bicicleta terminada.
- **Mensajes y feedback:** "¿Terminar con 10:00?", la guía de cada tipo de sesión y el aviso de notificaciones no permitidas.

### Sistemas Externos

Ninguno. La aplicación usa las notificaciones, el sonido y la vibración del propio teléfono.

### Disparadores

- El Ejecutante consulta la bicicleta en el Diccionario, el plan, el preview o la sesión activa
- El Ejecutante inicia la cuenta regresiva (puede relanzarse si se detuvo antes de 1 minuto)
- El Ejecutante detiene la cuenta y guarda el tiempo
- La cuenta regresiva llega a cero
- El Ejecutante cierra la sesión
- El Ejecutante consulta el resumen o el historial

### Entidades del Dominio

- Ejercicio
- Tipo de Equipamiento
- Rutina
- Asignación del Plan
- Sesión
- Registro de Cardio

### Alcance y Continuidad

Esta funcionalidad **extiende el plan por defecto vigente** (HU-50, HU-52) y **el cronómetro de ejercicios por tiempo** (HU-22), que hoy solo cuenta hacia arriba. La bicicleta es un ejercicio más del Diccionario, y Cardio es un valor nuevo de la categoría de movimiento existente (HU-46), no una entidad distinta.

Los cambios llegan con una **instalación fresca**. El Ejecutante aceptó perder el historial actual porque la aplicación está en fase beta.

**Fuera de alcance:** aumento del tiempo e intervalos (`HU-56`), modificar tiempos y añadir bicicleta (`HU-57`), métricas (`HU-58`), otros aparatos de cardio, calorías, frecuencia cardíaca, y reducir la bicicleta cuando bajan las cargas de pierna.

**Criterios de la historia original que cubre:** 01, 03, 04, 05, 06, 11, 13, 14, 16, 17, 18, 19, 20 y 21; 02 y 22 en parte.

### Preview de Interfaz

**Preview:** [`55.preview.txt`](./55.preview.txt) | **Formato:** ASCII (wireframe de texto)

---

## Contexto y Referencias

**Precondición cumplida (2026-12-28):** El Ejecutante aportó la imagen, guardada en [`bicicleta_estatica.jpeg`](./bicicleta_estatica.jpeg) (2048 × 2048). Al desarrollar hay que convertirla a PNG e incorporarla a los recursos de ejercicios junto con el alta en el Diccionario. La imagen resalta músculos de pierna y abdomen, pero la bicicleta sigue sin zonas musculares (CA-55.01) para no alterar el volumen de pesas.

**Arquitectura:** `docs/architecture/domain_and_state_model.md`, `docs/architecture/interfaces_contract.md`, `docs/architecture/architecture_blueprint.md`

**Historias relacionadas:** HU-17 (historial), HU-19 (respaldo), HU-22 (cronómetro), HU-36 (días reasignables), HU-37 (árbol), HU-43 (ajustar la sesión), HU-46 (categorías), HU-50 y HU-52 (plan vigente y equipamiento).

**Lecciones aprendidas:**

- El cronómetro actual se diseñó para menos de un minuto con la pantalla encendida. Quince minutos con el teléfono bloqueado es otro uso y necesita prueba en un dispositivo real.
- Un ejercicio que no es de pesas puede contaminar cálculos ya probados. CA-55.08 y CA-55.09 existen para verificarlo.

---

## Definición de Terminado (Inicial)

- [ ] Funcionalidad implementada según criterios de aceptación
- [ ] Validaciones funcionando correctamente
- [ ] Mensajes implementados
- [ ] Cuenta regresiva probada en un dispositivo real, bloqueado y con audio de otra aplicación
- [ ] Estadísticas de pesas idénticas con y sin bicicleta
- [ ] Documentación de arquitectura y dominio actualizada
