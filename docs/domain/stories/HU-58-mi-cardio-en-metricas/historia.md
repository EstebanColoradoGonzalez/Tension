# Historia de Usuario

> **Hija 4 de 4** de la partición de *Cardio en bicicleta al final de la sesión* (22 CAs). Hermanas: [`HU-55`](../HU-55-bicicleta-al-terminar-pesas/index.md), [`HU-56`](../HU-56-bicicleta-aumenta-conmigo/index.md), [`HU-57`](../HU-57-bicicleta-a-mi-medida/index.md). **Depende de `HU-55`, `HU-56` y `HU-57`, que deben estar implementadas antes.**

**Como** El Ejecutante,
**Quiero** ver en Métricas mis minutos de bicicleta por semana frente a lo previsto, mis sesiones completadas y mi evolución,
**Para** saber si soy constante con el cardio, igual que ya lo sé con las pesas.

## Descripción

`HU-55`, `HU-56` y `HU-57` registran el cardio en cada sesión, pero no hay una vista que muestre la constancia. El Ejecutante pidió que el cardio aparezca en las métricas **sin mezclarse** con las de pesas.

Esta historia añade una sección **Cardio** al panel de Métricas con los minutos de la semana, las sesiones completadas, la etapa y la evolución semanal.

---

## Criterios de Aceptación

### Escenario 1: Flujo Principal

#### CA-58.01 — Sección Cardio en Métricas

- **Dado** que El Ejecutante tiene bicicleta registrada en sesiones cerradas
- **Cuando** abre Métricas
- **Entonces** ve una sección **Cardio** separada de las métricas de pesas, con los minutos de la semana, las sesiones completadas, la etapa y la evolución

#### CA-58.02 — Minutos de la semana frente a lo previsto

- **Dado** que la semana va de lunes a domingo
- **Cuando** El Ejecutante consulta la sección
- **Entonces** ve los minutos realizados y los previstos ("50 de 70 min")
- **Y** lo realizado suma toda la bicicleta registrada, también la opcional, la añadida a mano y la detenida antes de tiempo
- **Y** se muestra en minutos completos y puede superar lo previsto ("75 de 70 min")

#### CA-58.03 — Cómo se calcula lo previsto

- **Dado** que empieza una semana
- **Cuando** el sistema fija los minutos previstos
- **Entonces** suma la bicicleta no opcional de las rutinas asignadas a los días de la semana, con el tiempo propio si existe o el de la etapa actual
- **Y** en adaptación son 45 min y en ritmo completo 70, con el plan por defecto
- **Y** si El Ejecutante registra intervalos, completos o no, lo previsto de la Rutina 1 en esa semana pasa a 17 min (67 en total con el plan por defecto en ritmo completo)

#### CA-58.04 — Sesiones completadas y etapa

- **Dado** que El Ejecutante completó 7 sesiones de bicicleta
- **Cuando** consulta la sección
- **Entonces** ve **"7 sesiones completadas"** y **"Ritmo completo"**
- **Y** la cifra coincide con la que usa el aumento de `HU-56`

#### CA-58.05 — Evolución semanal

- **Dado** que El Ejecutante tiene varias semanas con bicicleta
- **Cuando** consulta la evolución
- **Entonces** ve los minutos realizados de cada semana, desde la primera con bicicleta hasta la actual
- **Y** una semana sin bicicleta aparece con 0 min

### Escenario 2: Validaciones

#### CA-58.06 — Lo previsto no cambia a mitad de semana

- **Dado** que la semana ya empezó
- **Cuando** El Ejecutante cambia de etapa, de tiempo propio o de días asignados
- **Entonces** lo previsto de esa semana se mantiene, salvo el ajuste por intervalos de CA-58.03
- **Y** el cambio aplica desde el lunes siguiente
- **Y** lo previsto en semanas anteriores tampoco cambia

#### CA-58.07 — Solo cuentan las sesiones cerradas

- **Dado** que una sesión está en curso
- **Cuando** El Ejecutante consulta Métricas
- **Entonces** sus minutos todavía no aparecen
- **Y** al cerrarla, suman en la semana de la fecha de la sesión

#### CA-58.08 — Las métricas de pesas no cambian

- **Dado** que la sección Cardio tiene datos
- **Cuando** El Ejecutante consulta adherencia, tonelaje, volumen, RIR, tendencias y 1RM
- **Entonces** los valores son idénticos a los que tendría sin bicicleta
- **Y** no hacer la bicicleta no genera alertas ni mensajes negativos

### Escenario 3: Casos Extremos

#### CA-58.09 — Sin registros

- **Dado** que El Ejecutante no tiene bicicleta registrada
- **Cuando** abre Métricas
- **Entonces** la sección muestra **"Aún no tienes sesiones de bicicleta"**

#### CA-58.10 — Sin bicicleta prevista

- **Dado** que una semana quedó fijada sin minutos previstos, porque El Ejecutante retiró las bicicletas no opcionales o instaló la aplicación después del último día con bicicleta
- **Cuando** consulta esa semana
- **Entonces** ve solo los minutos realizados, sin "de 0 min"

#### CA-58.11 — Semana de instalación

- **Dado** que la aplicación se instaló un jueves
- **Cuando** El Ejecutante consulta esa semana
- **Entonces** lo previsto suma solo la bicicleta del jueves en adelante (30 min con el plan por defecto)

#### CA-58.12 — Cambio temporal de rutina o día sin entrenar

- **Dado** que El Ejecutante cambia la rutina de hoy o marca "Hoy no entreno"
- **Cuando** consulta la sección
- **Entonces** lo previsto de la semana no cambia

#### CA-58.13 — Respaldo y restauración

- **Dado** que El Ejecutante tiene varias semanas con bicicleta
- **Cuando** exporta un respaldo y lo restaura
- **Entonces** la sección muestra los mismos valores, incluido lo previsto de cada semana
- **Y** un respaldo de un formato anterior se rechaza con un mensaje explícito

---

## Información Recopilada

### Usuario y Contexto

- **Tipo de usuario:** El Ejecutante, único usuario de la aplicación.
- **Permisos requeridos:** Ninguno dentro de la aplicación.
- **Valor de negocio:** El Ejecutante ve si mantiene el hábito y cómo crece su dosis semanal, sin confundirlo con su progreso de fuerza.

### Reglas de Negocio

1. **El cardio se mide aparte.** La adherencia sigue midiendo solo las pesas.
2. **Lo previsto se fija cada lunes,** para no exigir una bicicleta de un día que ya pasó.
3. **Lo opcional suma a lo realizado, no a lo previsto.**
4. **La métrica informa, no regaña.** No hay alertas de cardio.

### Interfaz

- **Métricas:** sección Cardio, después de las métricas de pesas.

#### Detalle de Interfaz de Usuario

- **Diseño general:** una tarjeta con minutos de la semana, sesiones y etapa, y debajo la evolución semanal.
- **Campos y controles:** ninguno: la sección es de consulta.
- **Flujo de navegación visual:** Inicio → Métricas → sección Cardio.
- **Mensajes y feedback:** "50 de 70 min", "7 sesiones completadas", "Aún no tienes sesiones de bicicleta".

### Sistemas Externos

Ninguno.

### Disparadores

- El Ejecutante abre Métricas
- Empieza una semana y se fijan los minutos previstos
- El Ejecutante registra intervalos y se ajusta lo previsto de la semana

### Entidades del Dominio

- Registro de Cardio
- Progreso de Cardio
- Semana de Cardio
- Sesión
- Asignación del Plan
- Día de la Semana

### Alcance y Continuidad

Esta funcionalidad **extiende el panel de Métricas** (HU-15, HU-35) con datos que ya registran `HU-55`, `HU-56` y `HU-57`.

Los cambios llegan con una **instalación fresca**. El Ejecutante aceptó perder el historial actual porque la aplicación está en fase beta.

**Fuera de alcance:** metas de cardio configurables, alertas de cardio, calorías, frecuencia cardíaca, comparación entre rutinas.

**Criterios de la historia original que cubre:** 12; 10 y 22 en parte.

### Preview de Interfaz

**Preview:** [`58.preview.txt`](./58.preview.txt) | **Formato:** ASCII (wireframe de texto)

---

## Contexto y Referencias

**Arquitectura:** `docs/architecture/domain_and_state_model.md`, `docs/architecture/interfaces_contract.md`, `docs/architecture/architecture_blueprint.md`

**Historias relacionadas:** HU-55, HU-56 y HU-57 (cardio), HU-15 y HU-35 (métricas), HU-36 (días reasignables), HU-19 (respaldo).

**Lecciones aprendidas:**

- HU-35 mostró que una métrica sin explicación no se entiende. Los textos dicen "de 70 min" y no un porcentaje.

---

## Definición de Terminado (Inicial)

- [ ] Funcionalidad implementada según criterios de aceptación
- [ ] Validaciones funcionando correctamente
- [ ] Mensajes implementados
- [ ] Métricas de pesas idénticas con y sin bicicleta
- [ ] Lo previsto verificado con cambio de etapa y de tiempo propio a mitad de semana
- [ ] Documentación de arquitectura y dominio actualizada
