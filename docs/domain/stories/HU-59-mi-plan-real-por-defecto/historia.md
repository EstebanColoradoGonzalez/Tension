# Historia de Usuario

**Como** El Ejecutante,
**Quiero** que el plan por defecto incluya isquiotibiales el miércoles, cuádriceps el sábado y el Pull-Over con cuerda,
**Para** encontrar mi entrenamiento real al instalar, sin corregirlo a mano.

## Descripción

El plan por defecto trabaja los isquiotibiales solo el sábado con el curl, y los cuádriceps solo el miércoles con la extensión. El Ejecutante quiere dos series del otro músculo en cada día de pierna. Además, ahora hace el Pull-Over en polea con cuerda. Con la barra movía 70 u 80 lb y con la cuerda mueve 50 o 60 lb, pero la aplicación solo conoce "Polea" y compararía ambos agarres como si fueran lo mismo.

Esta historia añade los dos ejercicios en su lugar exacto y crea el implemento "Polea con Cuerda" para el Pull-Over, con su propio historial.

---

## Criterios de Aceptación

### Escenario 1: Flujo Principal

#### CA-59.01 — Curl de isquiotibiales el miércoles

- **Dado** que la aplicación se instala por primera vez
- **Cuando** El Ejecutante consulta la Rutina 3, "Lower — Foco Cuádriceps" (miércoles)
- **Entonces** ve sus puestos en este orden:

| Puesto | Ejercicio | Series × repeticiones | Implemento sugerido |
|---|---|---|---|
| 1 | Aductores | 3 × 8-12 | Máquina Dual de Abducción y Aducción |
| 2 | Sentadilla Hack, con Prensa Inclinada como alternativa | 2 × 8-12 | Máquina Hack Squat / Máquina Prensa de 45° |
| 3 | Sentadilla Búlgara | 3 × 8-12 | Mancuerna |
| 4 | Extensión de Cuádriceps | 3 × 8-12 | Máquina Flexo-Extensión de Pierna Dual |
| **5** | **Curl de Isquiotibiales Sentado** | **2 × 8-12** | **Máquina Flexo-Extensión de Pierna Dual** |
| 6 | Elevación de Pantorrilla de Pie | 3 × 8-12 | Máquina V-Squat |

- **Y** el cardio sigue al final

#### CA-59.02 — Extensión de cuádriceps el sábado

- **Dado** que la aplicación se instala por primera vez
- **Cuando** El Ejecutante consulta la Rutina 6, "Lower — Foco Isquiotibiales y Glúteo" (sábado)
- **Entonces** ve sus puestos en este orden:

| Puesto | Ejercicio | Series × repeticiones | Implemento sugerido |
|---|---|---|---|
| 1 | Aductores | 3 × 8-12 | Máquina Dual de Abducción y Aducción |
| 2 | Peso Muerto Rumano | 2 × 8-12 | Barra |
| 3 | Hip Thrust | 3 × 8-12 | Barra |
| 4 | Curl de Isquiotibiales Sentado | 3 × 8-12 | Máquina Flexo-Extensión de Pierna Dual |
| **5** | **Extensión de Cuádriceps** | **2 × 8-12** | **Máquina Flexo-Extensión de Pierna Dual** |
| 6 | Elevación de Pantorrilla de Pie | 3 × 8-12 | Máquina V-Squat |

- **Y** el cardio sigue al final

#### CA-59.03 — Polea con Cuerda como implemento

- **Dado** que la aplicación se instala por primera vez
- **Cuando** El Ejecutante consulta los implementos del Pull-Over
- **Entonces** puede elegir **"Polea con Cuerda"**, además de Mancuerna, Polea, Barra y Máquina de Pull-Over
- **Y** en el formulario de crear ejercicio, "Polea con Cuerda" aparece justo después de "Polea"
- **Y** registrar con "Polea con Cuerda" pide el peso, como con "Polea"

#### CA-59.04 — Pull-Over con cuerda el martes

- **Dado** que la aplicación se instala por primera vez
- **Cuando** El Ejecutante registra el Pull-Over de la Rutina 2 (martes)
- **Entonces** el implemento viene preseleccionado en "Polea con Cuerda"
- **Y** el puesto conserva su posición y sus 3 × 8-12

### Escenario 2: Validaciones

#### CA-59.05 — La cuerda y la barra no se comparan

- **Dado** que El Ejecutante registró el Pull-Over con "Polea" a 80 lb
- **Cuando** en la siguiente sesión lo registra con "Polea con Cuerda" a 60 lb
- **Entonces** el sistema clasifica la sesión con cuerda como "Primera sesión", no como "Peso ajustado"
- **Y** el peso precargado, la racha para subir, el contador de estancamiento y el 1RM estimado de cada implemento son independientes
- **Y** la alerta de estancamiento del ejercicio sigue la regla vigente: solo aparece si todos sus implementos usados están estancados (CA-40.05)
- **Y** al volver a "Polea", el peso precargado es 80 lb

#### CA-59.06 — Lo demás no cambia

- **Dado** que la aplicación se instala por primera vez
- **Cuando** El Ejecutante recorre el plan y el Diccionario
- **Entonces** las rutinas 1, 4 y 5 conservan sus ejercicios, orden, series e implementos
- **Y** la Rutina 2 solo cambia el implemento sugerido del Pull-Over
- **Y** ningún otro ejercicio ofrece "Polea con Cuerda", tampoco Face Pull ni Extensión de Tríceps
- **Y** el plan por defecto pasa de 35 a 37 asignaciones

### Escenario 3: Casos Extremos

#### CA-59.07 — El mismo ejercicio dos veces por semana

- **Dado** que Extensión de Cuádriceps está el miércoles con 3 series y el sábado con 2
- **Cuando** El Ejecutante la registra los dos días con la misma máquina
- **Entonces** ambas sesiones forman un solo historial, con un solo peso precargado y una sola racha
- **Y** al comparar las dos sesiones, solo se comparan las series que ambas tienen
- **Y** lo mismo aplica a Curl de Isquiotibiales Sentado

---

## Información Recopilada

### Reglas de Negocio

1. **Un agarre es implemento solo cuando cambia el peso que se mueve.** Hoy ocurre únicamente con la cuerda en el Pull-Over. Es una excepción a la regla 4 de HU-39.
2. **"Polea" conserva su nombre** y es la opción para hacer el Pull-Over con barra.
3. **El plan por defecto es un punto de partida.** El Ejecutante puede modificarlo como siempre.

### Interfaz

Ninguna pantalla nueva. Cambian los datos del plan, el preview, la sesión y el selector de implemento del Pull-Over. Boceto: `59.preview.txt`.

### Alcance y Continuidad

Extiende HU-50 y HU-52 (plan vigente y máquinas reales). El historial separado por implemento ya existe desde HU-40.

Obliga a reinstalar, porque el plan y el catálogo solo se cargan al instalar. El Ejecutante lo aceptó.

**Fuera de alcance:** "Polea con Cuerda" en otros ejercicios, otros agarres y reordenar los ejercicios de una rutina desde la aplicación.

## Qué existe hoy en el código

- `DefaultPlan.ASSIGNMENTS`: 35 asignaciones. Los dos ejercicios ya existen en `ExerciseCatalog`, con ids 6 y 11.
- `EquipmentCatalog`: el id define el orden de la lista, así que colocar "Polea con Cuerda" después de "Polea" mueve los ids siguientes.
- `Pull-Over` (id 29) admite Mancuerna, Polea, Barra y Máquina de Pull-Over.
- Falta el implemento nuevo, su asignación al Pull-Over y las dos asignaciones del plan.

## Diferencias con los documentos

- HU-39 (historia.md, línea 57) retiró el tipo "Polea con Cuerda". Esta historia lo recupera solo para el Pull-Over.
- `requirements_specification.md`: implementos del Pull-Over y total de tipos de equipamiento del catálogo.
- HU-39, regla 4, y el KDoc de `EquipmentCatalog` dicen que la cuerda es "Polea". RN-1 define la excepción.
- `domain_and_state_model.md` §6 (datos semilla): implementos, opciones del Pull-Over y asignaciones.
