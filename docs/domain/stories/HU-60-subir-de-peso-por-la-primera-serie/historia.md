# Historia de Usuario

**Como** El Ejecutante,
**Quiero** que la aplicación me indique subir el peso cuando llego a 12 repeticiones en la primera serie durante 2 sesiones seguidas,
**Para** progresar al ritmo que me permite un entrenamiento intenso, sin esperar a que todas las series lleguen a 12.

## Descripción

Hoy la indicación de subir exige 12 repeticiones en **todas** las series durante **4** sesiones (HU-53). Con la intensidad correcta eso casi no ocurre: la primera serie siempre rinde más, las siguientes cargan con la fatiga, y los últimos ejercicios de la sesión se hacen aún más cansado. El resultado es que la aplicación tarda demasiado en indicar la subida.

Desde esta historia manda la **primera serie**: 12 o más repeticiones con el mismo peso en 2 sesiones consecutivas dejan pendiente la subida. Las demás series se siguen registrando y comparando, pero no frenan la subida.

---

## Criterios de Aceptación

### Escenario 1: Flujo Principal

#### CA-60.01 — La primera serie decide si la sesión cuenta

- **Dado** que El Ejecutante trabaja un ejercicio e implemento con 20 kg
- **Cuando** cierra una sesión con 12 o más repeticiones en la primera serie (por ejemplo, 12-9-8)
- **Entonces** la sesión cuenta para subir el peso, sin importar las repeticiones de las demás series
- **Y** se clasifica como **"Consolidación n de 2"**, salvo en los casos de CA-60.04 y CA-60.06

#### CA-60.02 — Dos sesiones seguidas indican la subida

- **Dado** que la última sesión del par fue con 20 kg y quedó en 1 de 2
- **Cuando** El Ejecutante cierra la siguiente con 20 kg y 12 o más en la primera serie (por ejemplo, 12-10-8)
- **Entonces** la clasificación es "Consolidación 2 de 2" y el resumen muestra **"Es momento de subir el peso — tú eliges cuánto"**
- **Y** la indicación queda pendiente y en la siguiente sesión se exige subir en la primera serie, con las reglas de HU-54

#### CA-60.03 — Avisos en el momento

- **Dado** que El Ejecutante registra la primera serie de un ejercicio e implemento
- **Cuando** la guarda con 12 o más repeticiones
- **Entonces** ve uno de estos avisos:

| Situación | Aviso |
|---|---|
| La sesión queda en 1 de 2 | "12 repeticiones en la primera serie: esta sesión cuenta para subir el peso (1 de 2)" |
| La sesión queda en 2 de 2 | "12 repeticiones en la primera serie: en la próxima sesión toca subir el peso (2 de 2)" |
| La sesión queda en 2 de 2, peso corporal sin lastre que admite «Peso Añadido» | "12 repeticiones en la primera serie: en la próxima sesión toca agregar lastre (2 de 2)" |

- **Y** las demás series no muestran ningún aviso por llegar a 12

#### CA-60.04 — La primera vez también cuenta

- **Dado** que El Ejecutante nunca registró ese ejercicio con ese implemento
- **Cuando** cierra la sesión con 12 o más en la primera serie
- **Entonces** la sesión se clasifica como "Primera sesión" y queda en 1 de 2
- **Y** si en la siguiente, con el mismo peso, vuelve a hacer 12 o más en la primera serie, queda en "Consolidación 2 de 2"

#### CA-60.05 — Textos del resumen y de la sesión

- **Dado** que un ejercicio e implemento quedó en 1 de 2
- **Cuando** El Ejecutante consulta el resumen, la lista de la sesión siguiente o el preview
- **Entonces** el resumen dice **"Consolidando — sesión 1 de 2 con 12 en la primera serie"**, y la lista y el preview, **"· consolidando 1 de 2"**
- **Y** en 2 de 2 se muestra solo la indicación de subir
- **Y** ninguna pantalla menciona "de 4" ni "todas las series"

### Escenario 2: Validaciones

#### CA-60.06 — Cambiar de peso empieza una cuenta nueva

- **Dado** que la última sesión del par fue con 20 kg
- **Cuando** El Ejecutante hace la primera serie con otro peso
- **Entonces** la cuenta se reinicia con el peso nuevo:

| Primera serie | Clasificación | Cuenta |
|---|---|---|
| 22.5 kg × 12 | Consolidación 1 de 2 | 1 |
| 22.5 kg × 9 | Progresión | 0 |
| 17.5 kg × 12 | Peso ajustado | 1 |
| 17.5 kg × 10 | Peso ajustado | 0 |

#### CA-60.07 — Una sesión por debajo de 12 reinicia la cuenta

- **Dado** que el par está en 1 de 2 con 20 kg
- **Cuando** El Ejecutante cierra una sesión con 20 kg y 11-11-10
- **Entonces** la cuenta vuelve a 0
- **Y** la sesión se clasifica como "Progresión" si alguna serie ganó repeticiones frente a la misma serie de la sesión anterior **hecha con el mismo peso**, y como "Sin avance" si ninguna ganó
- **Y** esto incluye las series hechas con menos peso que la primera: de 20×10, 17.5×9, 17.5×8 a 20×10, 17.5×11, 17.5×10 es "Progresión"

#### CA-60.08 — El peso de la sesión es el de la primera serie

- **Dado** que El Ejecutante hace la primera serie con 20 kg × 12 y baja a 17.5 kg en las siguientes por decisión propia
- **Cuando** cierra la sesión
- **Entonces** la sesión cuenta con 20 kg y no se clasifica como "Peso ajustado"
- **Y** el volumen de ese ejercicio e implemento no entra en la comparación de caída de volumen de ese microciclo, igual que hoy con un "Peso ajustado"
- **Y** el peso precargado sigue siendo el último registrado (17.5 kg), como en HU-54, y El Ejecutante puede cambiarlo

#### CA-60.09 — La bajada obligatoria no cambia

- **Dado** que la primera serie quedó por debajo de 8 repeticiones con 25 kg
- **Cuando** El Ejecutante registra la segunda serie con 22.5 kg × 12 y cierra la sesión
- **Entonces** aplican los avisos y el bloqueo de HU-54, y la sesión se clasifica como "Peso ajustado" con la cuenta en 0
- **Y** la base de la siguiente sesión es el último peso registrado: con 22.5 kg × 12 en la primera serie queda en "Consolidación 1 de 2"

### Escenario 3: Casos Extremos

#### CA-60.10 — Series sin completar y días con distinto número de series

- **Dado** que un puesto tiene 3 series
- **Cuando** El Ejecutante registra solo la primera, con 12 repeticiones, y cierra la sesión
- **Entonces** la sesión cuenta para subir
- **Y** si el mismo ejercicio e implemento está en otro día con 2 series, las sesiones de ambos días suman a la misma cuenta

#### CA-60.11 — Corregir la primera serie

- **Dado** que El Ejecutante guardó la primera serie con 12 repeticiones
- **Cuando** la corrige a 11, mientras es la última registrada (HU-47)
- **Entonces** desaparece el aviso y la sesión deja de contar
- **Y** si la corrige de 11 a 12, aparece el aviso de CA-60.03 y la sesión cuenta

#### CA-60.12 — Cambiar de implemento en la misma sesión

- **Dado** que El Ejecutante hace la primera serie con Mancuerna y la segunda con Polea
- **Cuando** cierra la sesión
- **Entonces** cada implemento se evalúa por separado con **su** primera serie de la sesión

#### CA-60.13 — Peso corporal

- **Dado** que El Ejecutante hace Dominadas con Barra Fija, sin lastre
- **Cuando** llega a 12 o más en la primera serie durante 2 sesiones consecutivas
- **Entonces** el resumen muestra "Es momento de agregar lastre — tú eliges cuánto"
- **Y** con la Máquina de Dominadas Asistidas, o si el ejercicio no admite «Peso Añadido», solo cambia la clasificación en el resumen y el historial (1 de 2 y 2 de 2): no hay aviso en el momento, texto "consolidando" en la lista ni el preview, indicación ni bloqueo

#### CA-60.14 — Lo que no cambia

- **Dado** que un ejercicio es isométrico o "al fallo técnico", o que el sistema evalúa estancamiento, progresión lenta, caída de volumen o el 1RM
- **Cuando** El Ejecutante cierra la sesión
- **Entonces** los isométricos y los ejercicios al fallo conservan su clasificación y no muestran la cuenta
- **Y** los umbrales y textos de las alertas son los mismos, el peso que nombra la de estancamiento es el de trabajo (RN-3), y una sesión de Consolidación sigue contando como avance y reiniciando el estancamiento
- **Y** el RIR sigue sin influir en la subida

---

## Información Recopilada

### Reglas de Negocio

1. **Manda la primera serie.** Es la que mide la fuerza sin la fatiga acumulada del ejercicio.
2. **Dos sesiones consecutivas** del mismo ejercicio, implemento y peso. La cuenta no pasa de 2.
3. **El peso de trabajo de la sesión es el de la primera serie** del par. La única excepción es la bajada obligatoria de HU-54: la base pasa a ser el último peso registrado.
4. **La aplicación nunca propone un peso** ni un incremento (HU-54).
5. **El lugar del ejercicio en la sesión no cambia la regla.** La fatiga general ya se refleja en la primera serie.

### Interfaz

Ninguna pantalla nueva. Cambian avisos, señales y etiquetas en la sesión, el preview, el resumen y el historial. Boceto: `60.preview.txt`.

### Alcance y Continuidad

Reemplaza de HU-53 los criterios CA-53.03, CA-53.04, CA-53.09, CA-53.14 y CA-53.15 en lo que toca a la consolidación, y de CA-53.05 que una sesión de Peso ajustado no sume. Reemplaza el aviso de CA-54.09.

También cambia, donde dicen "4 sesiones", "todas las series" o que el peso de trabajo es el de la última serie: CA-53.06, CA-53.13, CA-53.16, RN-2, RN-3 y RN-5 de HU-53, y CA-54.01, CA-54.12 y RN-2 de HU-54. El resto de ambas historias sigue igual.

Se entrega con una instalación fresca: las cuentas guardadas con la regla anterior no se convierten.

**Fuera de alcance:** hacer configurables las 12 repeticiones o las 2 sesiones, sugerir pesos y cambiar la precarga.

## Qué existe hoy en el código

- `HypertrophyRangeRule`: `SESSIONS_TO_INCREASE = 4`, `workingWeight` (última serie), `readSession`, `sessionSignal`, `carriedSignal` y `setNotice`. Aquí está casi todo el cambio.
- `SessionRepositoryImpl` usa la constante al cerrar la sesión para dejar pendiente la subida.
- `strings.xml` tiene "de 4" escrito en cuatro textos.
- La comparación de volumen excluye hoy los pares con subida o "Peso ajustado". Falta excluir la bajada voluntaria de CA-60.08.
- La columna de la racha ya existe: en principio no cambia el esquema. Se confirma al planear.

## Diferencias con los documentos

- `requirements_specification.md`: RF-23 (peso de trabajo en la última serie), RF-24, RF-26 y RF-59 (4 sesiones, todas las series), RF-31 y RNF-30 (citan el Doble Umbral) y las definiciones del glosario "Consolidación" y "Doble Umbral".
- RF-25 (Doble Umbral: 12 repeticiones en 3 series y RIR ≥ 2) no describe la aplicación desde HU-53. Hay que retirarlo o reescribirlo.
- `interfaces_contract.md`, `domain_and_state_model.md` y `architecture_blueprint.md`: menciones a "de 4" y al peso de trabajo de la última serie.
