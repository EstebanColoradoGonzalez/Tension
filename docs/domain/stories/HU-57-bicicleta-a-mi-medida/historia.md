# Historia de Usuario

> **Hija 3 de 4** de la partición de *Cardio en bicicleta al final de la sesión* (22 CAs). Hermanas: [`HU-55`](../HU-55-bicicleta-al-terminar-pesas/index.md), [`HU-56`](../HU-56-bicicleta-aumenta-conmigo/index.md), [`HU-58`](../HU-58-mi-cardio-en-metricas/index.md). **Depende de `HU-55` y `HU-56`, que deben estar implementadas antes.**

**Como** El Ejecutante,
**Quiero** definir en el plan mi propio tiempo de bicicleta y añadirla a cualquier rutina o a la sesión del día,
**Para** adaptar el cardio a mi nivel, aunque ya haga una hora de bicicleta y los tiempos por defecto se me queden cortos.

## Descripción

`HU-55` y `HU-56` entregan una dosis pensada para quien empieza. Un usuario avanzado necesita que el plan parta de **su** tiempo y que las siguientes recomendaciones lo respeten.

Esta historia entrega:

1. **Un tiempo propio por rutina**, de 5 a 60 minutos, que es definitivo hasta que El Ejecutante lo cambie.
2. **La bicicleta en cualquier rutina del plan**, sin importar si es de Empuje, Jalón o Pierna.
3. **La bicicleta añadida solo a la sesión de hoy.**

---

## Criterios de Aceptación

### Escenario 1: Flujo Principal

#### CA-57.01 — Definir un tiempo propio

- **Dado** que El Ejecutante edita la bicicleta de una rutina en el plan
- **Cuando** elige un tiempo entre 5 y 60 min, en pasos de 5, y guarda
- **Entonces** ese tiempo queda visible en el plan con la etiqueta **"Tiempo propio"**
- **Y** se usa desde la siguiente sesión de esa rutina

#### CA-57.02 — El tiempo propio es definitivo

- **Dado** que El Ejecutante definió 60 min en la Rutina 1
- **Cuando** cambia de etapa por sesiones completadas
- **Entonces** la Rutina 1 sigue en 60 min: el aumento automático no la cambia, ni hacia arriba ni hacia abajo
- **Y** las rutinas sin tiempo propio siguen aumentando según `HU-56`

#### CA-57.03 — Tiempo propio en la Rutina 2 durante la adaptación

- **Dado** que El Ejecutante está en adaptación
- **Cuando** define un tiempo propio en la Rutina 2
- **Entonces** la bicicleta aparece en el preview y en la sesión desde la siguiente vez, sin esperar al ritmo completo

#### CA-57.04 — Volver al tiempo automático

- **Dado** que una bicicleta del plan por defecto tiene tiempo propio
- **Cuando** El Ejecutante elige **"Volver al tiempo automático"**
- **Entonces** la rutina recupera el tiempo de su etapa actual desde la siguiente sesión
- **Y** en la Rutina 2 durante la adaptación, vuelve a mostrar "Desde ritmo completo" y la sesión deja de incluirla

#### CA-57.05 — Asignar la bicicleta a una rutina

- **Dado** que una rutina de Empuje, Jalón o Pierna no tiene bicicleta
- **Cuando** El Ejecutante asigna un ejercicio al plan
- **Entonces** puede elegir Bicicleta Estática, además de los ejercicios de la categoría de la rutina
- **Y** queda como último ejercicio, con 15 min como tiempo propio, tipo Zona 2 y no opcional
- **Y** no ofrece volver al tiempo automático

#### CA-57.06 — Añadir la bicicleta a la sesión de hoy

- **Dado** que la sesión en curso no tiene bicicleta
- **Cuando** El Ejecutante la añade
- **Entonces** queda al final con 15 min y tipo Zona 2, solo para esa sesión
- **Y** el plan no cambia
- **Y** puede quitarla mientras la cuenta no esté en marcha ni haya tiempo registrado

#### CA-57.07 — Retirar la bicicleta del plan

- **Dado** que una rutina tiene bicicleta
- **Cuando** El Ejecutante la retira del plan
- **Entonces** la rutina deja de incluirla desde la siguiente sesión y conserva los registros anteriores
- **Y** puede volver a asignarla según CA-57.05

### Escenario 2: Validaciones

#### CA-57.08 — Qué bicicletas suman para el aumento

- **Dado** que El Ejecutante completa el tiempo previsto de una bicicleta
- **Cuando** cierra la sesión
- **Entonces** suma una sesión completada si la bicicleta es del plan y no es opcional, también si tiene tiempo propio o la asignó él
- **Y** no suma si la añadió solo a la sesión de hoy

#### CA-57.09 — Tiempo propio e intervalos

- **Dado** que la Rutina 1 tiene tiempo propio y hay 10 o más sesiones completadas
- **Cuando** El Ejecutante abre la bicicleta
- **Entonces** no se ofrecen intervalos
- **Y** al volver al tiempo automático se ofrecen de nuevo
- **Y** si al completar la décima sesión la Rutina 1 tiene tiempo propio o no tiene bicicleta, el resumen no muestra el aviso de intervalos de CA-56.04

#### CA-57.10 — La bicicleta opcional sigue siendo opcional

- **Dado** que la bicicleta de la Rutina 3 o 6 es opcional
- **Cuando** El Ejecutante le define un tiempo propio
- **Entonces** conserva la etiqueta "Opcional" y sigue sin sumar para el aumento

#### CA-57.11 — Una bicicleta por rutina y por sesión

- **Dado** que una rutina o sesión ya tiene bicicleta
- **Cuando** El Ejecutante busca un ejercicio para asignar o añadir
- **Entonces** la Bicicleta Estática no aparece entre las opciones
- **Y** al asignar se mira la rutina y al añadir se mira la sesión: en adaptación, puede añadirla a la sesión de la Rutina 2

#### CA-57.12 — Límites frente a los ejercicios de pesas

- **Dado** que El Ejecutante ajusta el plan o la sesión
- **Cuando** usa la bicicleta
- **Entonces** no puede ser alternativa de un puesto de pesas ni moverse antes de ellos
- **Y** añadirla a la sesión no habilita retirar un ejercicio de pesas (HU-43)
- **Y** la restricción entre Empuje, Jalón y Pierna sigue igual

#### CA-57.13 — Las estadísticas de pesas no cambian

- **Dado** que la bicicleta tiene tiempo propio, la asignó El Ejecutante o la añadió a la sesión
- **Cuando** cierra la sesión, con o sin hacerla
- **Entonces** el estado de la sesión, la adherencia, el árbol, las alertas y las estadísticas de pesas dan el mismo resultado que sin bicicleta (CA-55.08 y CA-55.09)

### Escenario 3: Casos Extremos

#### CA-57.14 — Cambiar el plan con una sesión en curso

- **Dado** que una sesión ya está iniciada
- **Cuando** El Ejecutante cambia o retira la bicicleta de esa rutina en el plan
- **Entonces** la sesión en curso conserva la bicicleta y el tiempo con los que empezó

#### CA-57.15 — Cuenta regresiva de una hora

- **Dado** que El Ejecutante definió 60 min
- **Cuando** inicia la bicicleta
- **Entonces** la cuenta empieza en 60:00 y cumple las mismas reglas de segundo plano de `HU-55`

#### CA-57.16 — Respaldo y restauración

- **Dado** que El Ejecutante tiene tiempos propios y bicicletas asignadas o retiradas
- **Cuando** exporta un respaldo y lo restaura
- **Entonces** recupera el plan exactamente como lo dejó
- **Y** un respaldo de un formato anterior se rechaza con un mensaje explícito

---

## Información Recopilada

### Usuario y Contexto

- **Tipo de usuario:** El Ejecutante, único usuario de la aplicación.
- **Permisos requeridos:** Ninguno dentro de la aplicación.
- **Valor de negocio:** El plan sirve tanto a quien empieza como a quien ya hace una hora de bicicleta, sin pelear con los tiempos por defecto.

### Reglas de Negocio

1. **El tiempo propio manda.** El sistema nunca lo cambia por su cuenta.
2. **El tiempo propio es por rutina,** no global.
3. **La bicicleta cabe en cualquier rutina,** siempre al final y una sola vez.
4. **Lo añadido a la sesión de hoy es temporal:** guarda sus minutos, pero no cambia el plan ni suma para el aumento.

### Interfaz

- **Plan de la rutina:** editar el tiempo, volver al automático, asignar y retirar la bicicleta.
- **Sesión activa:** la bicicleta entre los ejercicios que se pueden añadir.

#### Detalle de Interfaz de Usuario

- **Diseño general:** la bicicleta del plan muestra su tiempo y si es propio o automático.
- **Campos y controles:** selector de tiempo de 5 a 60 min en pasos de 5, Guardar y Volver al tiempo automático.
- **Flujo de navegación visual:** plan → rutina → bicicleta → editar tiempo → rutina; sesión activa → añadir ejercicio → bicicleta.
- **Mensajes y feedback:** "Tiempo propio", "Volver al tiempo automático", "Opcional".

### Sistemas Externos

Ninguno.

### Disparadores

- El Ejecutante define un tiempo propio
- El Ejecutante vuelve al tiempo automático
- El Ejecutante asigna la bicicleta a una rutina o la retira
- El Ejecutante añade la bicicleta a la sesión de hoy o la quita
- El Ejecutante cierra la sesión y suma una sesión de bicicleta completada

### Entidades del Dominio

- Rutina
- Asignación del Plan
- Sesión
- Ejercicio
- Progreso de Cardio

### Alcance y Continuidad

Esta funcionalidad **extiende la gestión del plan** (HU-04, HU-26) y **el ajuste de la sesión del día** (HU-43) para la bicicleta. También amplía la regla de categorías de HU-46: Cardio es compatible con cualquier rutina. El tiempo propio es un atributo de la asignación del plan, no una entidad distinta.

Reemplaza CA-55.12, salvo la prohibición de mover la bicicleta o usarla como alternativa y la restricción entre Empuje, Jalón y Pierna, que siguen en CA-57.12.

Los cambios llegan con una **instalación fresca**. El Ejecutante aceptó perder el historial actual porque la aplicación está en fase beta.

**Fuera de alcance:** métricas (`HU-58`), tiempos mayores a 60 min, elegir el tipo de sesión, crear otros ejercicios de cardio.

**Criterios de la historia original que cubre:** 15; 08, 10 y 22 en parte.

### Preview de Interfaz

**Preview:** [`57.preview.txt`](./57.preview.txt) | **Formato:** ASCII (wireframe de texto)

---

## Contexto y Referencias

**Arquitectura:** `docs/architecture/domain_and_state_model.md`, `docs/architecture/interfaces_contract.md`, `docs/architecture/architecture_blueprint.md`

**Historias relacionadas:** HU-55 y HU-56 (bicicleta y etapas), HU-04 y HU-26 (gestión del plan), HU-43 (ajustar la sesión), HU-46 (categorías), HU-19 (respaldo).

**Lecciones aprendidas:**

- HU-46 cerró cuatro puertas entre categorías. Abrirlas para Cardio no debe abrirlas entre Empuje, Jalón y Pierna.

---

## Definición de Terminado (Inicial)

- [ ] Funcionalidad implementada según criterios de aceptación
- [ ] Validaciones funcionando correctamente
- [ ] Mensajes implementados
- [ ] Restricción entre Empuje, Jalón y Pierna verificada sin cambios
- [ ] Tiempo propio verificado a través de los dos cambios de etapa
- [ ] Documentación de arquitectura y dominio actualizada
