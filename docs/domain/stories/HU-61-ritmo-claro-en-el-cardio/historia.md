# Historia de Usuario

**Como** El Ejecutante,
**Quiero** que la sesión me diga con claridad la postura, el ritmo y el esfuerzo de la bicicleta,
**Para** hacer el cardio como lo pide el plan sin tener que deducirlo.

## Descripción

Hoy la tarjeta de la bicicleta solo muestra "15 min · Zona 2". La guía aparece al abrir la cuenta regresiva y no menciona la postura. El Ejecutante tuvo que deducirlo: el lunes pedaleó de pie a ritmo medio y el miércoles, sentado y suave, sin saber si era lo correcto.

Esta historia muestra el ritmo antes de empezar y divide la guía en **Postura**, **Ritmo** y **Esfuerzo**. La postura principal es **de pie**, porque el sillín de las bicicletas de su gimnasio es incómodo; sentado sigue siendo válido. El esfuerzo es lo que manda: si puede decir frases cortas, está en Zona 2, sea cual sea la postura.

---

## Criterios de Aceptación

### Escenario 1: Flujo Principal

#### CA-61.01 — El ritmo se ve antes de abrir la bicicleta

- **Dado** que la rutina del día incluye bicicleta
- **Cuando** El Ejecutante mira su tarjeta en el preview o en la sesión activa
- **Entonces** debajo del tiempo y el tipo ve esta línea:

| Tipo | Línea de la tarjeta |
|---|---|
| Zona 2 | "Ritmo medio: puedes decir frases cortas" |
| Suave | "Ritmo cómodo: puedes conversar" |
| Muy suave | "Ritmo muy ligero: respiras casi normal" |
| Intervalos, ya iniciados | "Alterna 30 s rápidos y 60 s muy lentos" |

#### CA-61.02 — Guía completa en la cuenta regresiva

- **Dado** que El Ejecutante abre la bicicleta desde la sesión
- **Cuando** mira la pantalla antes de pulsar **Iniciar**
- **Entonces** ve tres apartados con los títulos **"Postura"**, **"Ritmo"** y **"Esfuerzo"**, con los textos de CA-61.03 a CA-61.05
- **Y** los sigue viendo con la cuenta en marcha

#### CA-61.03 — Postura

- **Dado** que la guía está visible
- **Cuando** El Ejecutante lee "Postura"
- **Entonces** dice, en todos los tipos: **"De pie sobre los pedales, con el peso en las piernas y no en los brazos. Si prefieres, también puedes hacerlo sentado."**

#### CA-61.04 — Ritmo

- **Dado** que la guía está visible
- **Cuando** El Ejecutante lee "Ritmo"
- **Entonces** dice, según el tipo:

| Tipo | Texto |
|---|---|
| Zona 2 | "De pie: 60 a 70 RPM, resistencia media. Sentado: 75 a 85 RPM, resistencia baja a media." |
| Suave | "De pie: 55 a 65 RPM, resistencia baja a media. Sentado: 70 a 80 RPM, resistencia baja." |
| Muy suave | "De pie: 50 a 60 RPM, con la resistencia justa para sentirte estable. Sentado: pedaleo muy ligero, resistencia mínima." |
| Intervalos | "3 min suaves, 8 rondas de 30 s rápidos y 60 s muy lentos, y 2 min suaves. Te avisará en cada cambio de ritmo." |

#### CA-61.05 — Esfuerzo

- **Dado** que la guía está visible
- **Cuando** El Ejecutante lee "Esfuerzo"
- **Entonces** dice, según el tipo:

| Tipo | Texto |
|---|---|
| Zona 2 | "Retador, pero puedes decir frases cortas. Si no puedes, baja el ritmo. Si conversas sin esfuerzo, súbelo." |
| Suave | "Cómodo: puedes mantener una conversación." |
| Muy suave | "Muy ligero: respiras casi con normalidad. Solo sueltas el cuerpo." |
| Intervalos | "En lo rápido solo dices palabras sueltas. En lo muy lento recuperas el aliento." |

### Escenario 2: Validaciones

#### CA-61.06 — La guía sigue la elección de intervalos

- **Dado** que la Rutina 1 ya permite elegir intervalos
- **Cuando** El Ejecutante cambia entre Zona 2 e Intervalos antes de iniciar
- **Entonces** "Ritmo" y "Esfuerzo" cambian al tipo elegido

#### CA-61.07 — La guía es orientación, no un dato

- **Dado** que El Ejecutante hace la bicicleta de pie o sentado
- **Cuando** la termina
- **Entonces** la aplicación no pregunta la postura, las RPM ni el esfuerzo
- **Y** los tiempos, la cuenta, las sesiones completadas y las métricas funcionan igual que antes

### Escenario 3: Casos Extremos

#### CA-61.08 — Dónde no aparece la guía

- **Dado** que la bicicleta ya se hizo, o que El Ejecutante está en la pantalla del plan
- **Cuando** ve la tarjeta de la bicicleta
- **Entonces** no aparece la línea de ritmo, en ninguna rutina
- **Y** al abrir una bicicleta terminada, la pantalla tampoco muestra la guía

#### CA-61.09 — Texto grande y pantalla pequeña

- **Dado** que el teléfono usa el tamaño de letra más grande
- **Cuando** El Ejecutante abre la cuenta regresiva
- **Entonces** puede leer los tres apartados completos desplazando la pantalla y llega al botón **Iniciar** o **Detener**

---

## Información Recopilada

### Reglas de Negocio

1. **El esfuerzo manda sobre las RPM y la postura.** Las RPM son una referencia para bicicletas que las muestran.
2. **De pie es la postura principal; sentado también es válido.** La aplicación no lo juzga ni lo registra.
3. **Los tipos de sesión y los tiempos del plan no cambian.**

### Interfaz

Cambian la tarjeta de la bicicleta en el preview y en la sesión, y la guía de la cuenta regresiva. Boceto: `61.preview.txt`.

### Alcance y Continuidad

Extiende HU-55 y reemplaza los textos de guía de CA-55.04 y el de intervalos de HU-56. HU-62 reutiliza los tres apartados para los demás ejercicios de cardio.

Por sí sola no obliga a reinstalar.

**Fuera de alcance:** elegir la postura en ajustes, medir RPM o pulso, videos o imágenes de la técnica, y cambiar tiempos o tipos.

## Qué existe hoy en el código

- `cardioGuideRes` (`CardioLabel.kt`) da un texto por tipo y solo lo usa `CardioCountdownScreen`.
- `CardioCard` ya tiene tiempo, tipo, nota y estado. Falta la línea de ritmo.
- La pantalla de la cuenta ya se desplaza.

## Diferencias con los documentos

- CA-55.04 fija otros textos: 75 a 85 RPM sin distinguir postura en Zona 2 y "Esfuerzo 6 de 10" en Suave. Ese número se retira, porque no se distinguía de la Zona 2.
- `interfaces_contract.md`: textos de la guía y tarjeta de cardio en el preview y la sesión.
