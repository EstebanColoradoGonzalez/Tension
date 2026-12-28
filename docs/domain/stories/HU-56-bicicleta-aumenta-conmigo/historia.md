# Historia de Usuario

> **Hija 2 de 4** de la partición de *Cardio en bicicleta al final de la sesión* (22 CAs). Hermanas: [`HU-55`](../HU-55-bicicleta-al-terminar-pesas/index.md), [`HU-57`](../HU-57-bicicleta-a-mi-medida/index.md), [`HU-58`](../HU-58-mi-cardio-en-metricas/index.md). **Depende de `HU-55`, que debe estar implementada antes.**

**Como** El Ejecutante,
**Quiero** que el tiempo de bicicleta aumente a medida que completo sesiones y que más adelante pueda elegir intervalos,
**Para** subir la dosis de cardio cuando mi cuerpo ya la tolera, sin tener que llevar yo la cuenta.

## Descripción

`HU-55` dejó la bicicleta con tiempos fijos de adaptación. El experto propone subir el ritmo después de dos semanas y habilitar intervalos desde la cuarta. El Ejecutante pidió que el aumento dependa de las **sesiones completadas**, no del calendario.

Esta historia entrega:

1. **Tres etapas** según las sesiones de bicicleta completadas: adaptación, ritmo completo y ritmo completo con intervalos.
2. **La bicicleta de la Rutina 2**, que entra con el ritmo completo.
3. **Los intervalos de 17 minutos** en la Rutina 1, con aviso en cada cambio de ritmo.

---

## Criterios de Aceptación

### Escenario 1: Flujo Principal

#### CA-56.01 — Aumento del tiempo por sesiones completadas

- **Dado** que El Ejecutante tiene cierta cantidad de sesiones de bicicleta completadas
- **Cuando** el sistema determina la bicicleta de la siguiente sesión
- **Entonces** usa la etapa que corresponde:

| Rutina | Adaptación (0 a 5 completadas) | Ritmo completo (6 o más) |
|---|---|---|
| 1. Push, Deltoides | 15 min | 20 min |
| 2. Pull, Dorsal | Sin bicicleta | 15 min, suave |
| 3. Lower, Cuádriceps (opcional) | 5 min | 5 min |
| 4. Push, Tríceps | 15 min | 20 min |
| 5. Pull, Trapecios y Espalda Media | 15 min | 15 min |
| 6. Lower, Isquiotibiales y Glúteo (opcional) | 5 min | 5 min |

- **Y** desde 10 completadas, la Rutina 1 permite además elegir intervalos (CA-56.05)
- **Y** en adaptación, la bicicleta muestra el avance ("Adaptación: 3 de 6")

#### CA-56.02 — Bicicleta de la Rutina 2

- **Dado** que El Ejecutante está en adaptación
- **Cuando** consulta la Rutina 2 en el plan
- **Entonces** ve la bicicleta al final con el texto **"Desde ritmo completo"**
- **Y** el preview y la sesión activa de esa rutina no la incluyen
- **Y** desde la sexta sesión completada, la incluyen con 15 min y tipo Suave

#### CA-56.03 — Qué sesión de bicicleta cuenta

- **Dado** que El Ejecutante termina una bicicleta
- **Cuando** cierra la sesión
- **Entonces** el sistema suma una sesión completada solo si la bicicleta es del plan, no es opcional y llegó al tiempo previsto
- **Y** una bicicleta detenida antes, o una opcional, guarda sus minutos pero no suma

#### CA-56.04 — Cambio de etapa

- **Dado** que El Ejecutante completa su sexta sesión de bicicleta
- **Cuando** cierra esa sesión
- **Entonces** el resumen muestra **"Pasas a ritmo completo"** y los nuevos tiempos aplican desde la siguiente sesión
- **Y** al completar la décima, muestra **"Ya puedes elegir intervalos en la Rutina 1"**
- **Y** la etapa no retrocede ni depende de las semanas transcurridas

#### CA-56.05 — Elegir intervalos en la Rutina 1

- **Dado** que El Ejecutante tiene 10 o más sesiones completadas y abre la bicicleta de la Rutina 1
- **Cuando** va a iniciar
- **Entonces** puede elegir **Zona 2 (20 min)**, que viene preseleccionada, o **Intervalos (17 min)**
- **Y** las demás rutinas no ofrecen intervalos
- **Y** con la cuenta en marcha ya no puede cambiar la elección

#### CA-56.06 — Secuencia de los intervalos

- **Dado** que El Ejecutante eligió intervalos
- **Cuando** pulsa **Iniciar**
- **Entonces** la cuenta sigue esta secuencia: 3 min suaves, 8 rondas de 30 s rápidos y 60 s muy lentos, y 2 min suaves (17 min en total)
- **Y** la pantalla muestra la fase actual, el tiempo restante de la fase, la ronda ("Ronda 3 de 8") y el tiempo total restante
- **Y** al terminar los 17 min, guarda el tiempo completo y cuenta como sesión completada

#### CA-56.07 — Aviso en cada cambio de fase

- **Dado** que los intervalos están en marcha
- **Cuando** cambia la fase
- **Entonces** el sistema avisa con sonido y vibración, también con el teléfono bloqueado o con otra aplicación abierta
- **Y** la notificación muestra la fase actual y el tiempo total restante
- **Y** la música o el podcast siguen sonando

### Escenario 2: Validaciones

#### CA-56.08 — Detener los intervalos antes de tiempo

- **Dado** que los intervalos llevan 9:00
- **Cuando** El Ejecutante pulsa **Detener** y guarda
- **Entonces** se registran 9:00 de 17:00 y no suma como sesión completada
- **Y** aplican las mismas reglas de detener de `HU-55` (CA-55.06 y CA-55.13)

#### CA-56.09 — Intervalos en el resumen y el historial

- **Dado** que El Ejecutante completó los intervalos
- **Cuando** consulta el resumen o el historial
- **Entonces** ve **"Intervalos: 17:00 de 17:00"**

#### CA-56.10 — Las estadísticas de pesas no cambian

- **Dado** que la bicicleta tiene tiempos de ritmo completo, está en la Rutina 2 o se hizo por intervalos
- **Cuando** El Ejecutante cierra la sesión, con o sin hacerla
- **Entonces** el estado de la sesión, la adherencia, el árbol, las alertas y las estadísticas de pesas dan el mismo resultado que sin bicicleta (CA-55.08 y CA-55.09)

### Escenario 3: Casos Extremos

#### CA-56.11 — La aplicación se cierra durante los intervalos

- **Dado** que los intervalos están en marcha y el teléfono cierra la aplicación
- **Cuando** El Ejecutante vuelve a abrirla
- **Entonces** aparecen la fase, la ronda y el tiempo restante correctos

#### CA-56.12 — Sesión en curso al cambiar de etapa

- **Dado** que una sesión ya está iniciada
- **Cuando** cambia la cantidad de sesiones completadas
- **Entonces** la sesión en curso conserva los tiempos con los que empezó

#### CA-56.13 — Respaldo y restauración

- **Dado** que El Ejecutante completó 7 sesiones de bicicleta
- **Cuando** exporta un respaldo y lo restaura
- **Entonces** conserva las 7 sesiones y continúa en ritmo completo
- **Y** un respaldo de un formato anterior se rechaza con un mensaje explícito

---

## Información Recopilada

### Usuario y Contexto

- **Tipo de usuario:** El Ejecutante, único usuario de la aplicación.
- **Permisos requeridos:** Ninguno dentro de la aplicación.
- **Valor de negocio:** La dosis sube de 45 a 70 minutos semanales cuando El Ejecutante demuestra que la tolera, sin decidirlo ni recordarlo.

### Reglas de Negocio

1. **Semanas traducidas a sesiones.** 2 semanas de 3 sesiones son 6, y una semana más de 4 sesiones da 10.
2. **Solo avanza quien llega al tiempo previsto.**
3. **Los intervalos duran 17 min.** El texto del experto dice 15, pero sus fases suman 17. Se conservan las 8 rondas.
4. **Los intervalos son opcionales** y se limitan a la Rutina 1, para hacerlos como máximo una vez por semana.
5. **Ritmo completo:** 70 min semanales previstos.

### Interfaz

- **Plan:** bicicleta de la Rutina 2 con "Desde ritmo completo".
- **Cuenta regresiva:** avance de adaptación, selector Zona 2 / Intervalos, y fase y ronda.
- **Resumen:** aviso de cambio de etapa.

#### Detalle de Interfaz de Usuario

- **Diseño general:** en intervalos, la fase y su tiempo restante son lo más visible; el total queda debajo.
- **Campos y controles:** selector Zona 2 / Intervalos antes de iniciar.
- **Flujo de navegación visual:** sesión activa → bicicleta → elegir tipo → cuenta regresiva → sesión activa.
- **Mensajes y feedback:** "Adaptación: 3 de 6", "Ronda 3 de 8", "Pasas a ritmo completo", "Ya puedes elegir intervalos en la Rutina 1".

### Sistemas Externos

Ninguno. La aplicación usa las notificaciones, el sonido y la vibración del propio teléfono.

### Disparadores

- El Ejecutante consulta la bicicleta en el plan, el preview o la sesión activa
- El Ejecutante elige Zona 2 o Intervalos e inicia la cuenta
- La cuenta cambia de fase
- El Ejecutante cierra la sesión y suma una sesión de bicicleta completada

### Entidades del Dominio

- Rutina
- Asignación del Plan
- Sesión
- Registro de Cardio
- Progreso de Cardio

### Alcance y Continuidad

Esta funcionalidad **extiende la bicicleta y la cuenta regresiva de `HU-55`**: cambia los tiempos fijos por tiempos según la etapa y añade fases a la cuenta. CA-56.01 y CA-56.02 reemplazan los tiempos fijos y la ausencia de bicicleta en la Rutina 2 de CA-55.02.

Los cambios llegan con una **instalación fresca**. El Ejecutante aceptó perder el historial actual porque la aplicación está en fase beta.

**Fuera de alcance:** modificar tiempos (`HU-57`), métricas (`HU-58`), configurar las fases de los intervalos, y reducir la bicicleta cuando bajan las cargas de pierna.

**Criterios de la historia original que cubre:** 07 y 09; 02, 08 y 22 en parte.

### Preview de Interfaz

**Preview:** [`56.preview.txt`](./56.preview.txt) | **Formato:** ASCII (wireframe de texto)

---

## Contexto y Referencias

**Arquitectura:** `docs/architecture/domain_and_state_model.md`, `docs/architecture/interfaces_contract.md`, `docs/architecture/architecture_blueprint.md`

**Historias relacionadas:** HU-55 (bicicleta y cuenta regresiva), HU-13 (resumen post-sesión), HU-19 (respaldo), HU-50 (plan vigente).

**Lecciones aprendidas:**

- Los avisos de fase dependen de que la cuenta sea exacta en segundo plano. Hay que probar los 17 minutos completos con el teléfono bloqueado.

---

## Definición de Terminado (Inicial)

- [ ] Funcionalidad implementada según criterios de aceptación
- [ ] Validaciones funcionando correctamente
- [ ] Mensajes implementados
- [ ] Intervalos completos probados en un dispositivo real y bloqueado
- [ ] Cambio de etapa verificado en la sexta y la décima sesión
- [ ] Documentación de arquitectura y dominio actualizada
