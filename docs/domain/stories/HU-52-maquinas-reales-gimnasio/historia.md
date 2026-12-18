# Historia de Usuario

> **Hija 2 de 4** de la partición de *Progresión sin descarga, alertas sin disparos injustificados y catálogo de máquinas específicas* (25 CAs). Hermanas: [`HU-51`](../HU-51-entrenar-sin-descargas/index.md), [`HU-53`](../HU-53-progresar-sumando-repeticiones/index.md), [`HU-54`](../HU-54-corregir-peso-en-momento/index.md). **Independiente de las hermanas: puede implementarse en cualquier momento.** Se recomienda hacerla segunda, para que `HU-53` y `HU-54` se validen ya con máquinas específicas.

**Como** El Ejecutante,
**Quiero** que el catálogo nombre las máquinas reales de mi gimnasio en lugar de una "Máquina" genérica, que el plan por defecto sugiera el implemento que de verdad uso, y poder crear un implemento que no esté en la lista al crear un ejercicio,
**Para** registrar cada serie con el implemento exacto que usé y que el historial de cada máquina no se mezcle con el de otra.

## Descripción

Desde HU-39 cada ejercicio admite una lista de implementos, y desde HU-40 la progresión se lleva por par ejercicio–implemento. El catálogo, sin embargo, conserva un implemento genérico, **"Máquina"**, que hoy agrupa máquinas distintas: la de aductores, la hack squat, la prensa, la contractor, la de remo T… Cada una tiene su palanca y su pila de peso, y no son comparables entre sí.

Esta historia hace tres cosas:

1. **Reemplaza "Máquina" por 19 máquinas específicas**, las del gimnasio de El Ejecutante, con nombres validados contra la nomenclatura comercial y contra las fotos de las máquinas.
2. **Corrige el catálogo y el plan por defecto:**
   - *Remo Unilateral Polea Baja* pasa a llamarse **Remo Gironda Unilateral**.
   - *Aperturas* sugiere la **Máquina Contractor**.
   - *Elevación de Pantorrilla de Pie* sugiere la **Máquina V-Squat**.
   - *Hip Thrust* sugiere **Barra**.
   - Todos los puestos que sugerían "Máquina" sugieren su máquina específica.
3. **Permite crear un implemento nuevo** desde el formulario de creación de ejercicio. Sin un implemento comodín, El Ejecutante necesita poder registrar una máquina que no esté en la lista.

No cambia ninguna regla de progresión ni de alertas.

---

## Criterios de Aceptación

### Escenario 1: Flujo Principal

#### CA-52.01 — Catálogo de implementos con máquinas específicas

- **Dado** que la aplicación se instala por primera vez
- **Cuando** se ejecuta la inicialización del catálogo de implementos
- **Entonces** el implemento **"Máquina" no existe**
- **Y** existen estas **19 máquinas específicas**:

| # | Implemento nuevo | Ejercicios en los que reemplaza a "Máquina" |
|---|---|---|
| 1 | Máquina Dual de Abducción y Aducción | Aductores |
| 2 | Máquina Hack Squat | Sentadilla Hack |
| 3 | Máquina Prensa de 45° | Prensa Inclinada |
| 4 | Máquina Flexo-Extensión de Pierna Dual | Extensión de Cuádriceps · Curl de Isquiotibiales Sentado |
| 5 | Máquina Remo T | Remo T Inclinado |
| 6 | Máquina V-Squat | Sentadilla Squat · Elevación de Pantorrilla de Pie |
| 7 | Máquina Contractor | Aperturas |
| 8 | Máquina de Vuelos Posteriores | Vuelos Posteriores (Pájaros) |
| 9 | Máquina de Crunch Abdominal | Crunch Abdominal |
| 10 | Máquina de Curl Predicador | Curl de Predicador |
| 11 | Máquina de Elevaciones Laterales | Elevación Lateral |
| 12 | Máquina Hip Thrust | Hip Thrust |
| 13 | Máquina de Press Inclinado | Press de Banca Inclinado |
| 14 | Máquina de Press de Pecho | Press de Banca Plano |
| 15 | Máquina de Press de Hombro | Press Militar |
| 16 | Máquina de Jalón al Pecho | Jalón al Pecho |
| 17 | Máquina de Pull-Over | Pull-Over |
| 18 | Máquina de Remo Sentado | Remo Gironda |
| 19 | Máquina de Dominadas Asistidas | Dominadas |

- **Y** en las listas de implementos las 19 máquinas aparecen en el orden de esta tabla, en el lugar que ocupaba "Máquina" (antes de Máquina Smith)
- **Y** siguen existiendo sin cambios los otros 14 implementos: Máquina Smith, Polea, Barra, Barra Fija, Mancuerna, Pesa Rusa, Banda Elástica, Peso Corporal, Peso Añadido, Barra EZ, TRX/Suspensión, Balón Medicinal, Rodillo de Abdomen y Paralelas/Dip Station, para **33 implementos** en total

#### CA-52.02 — Implementos admitidos por cada ejercicio

- **Dado** que 21 ejercicios del catálogo admitían "Máquina"
- **Cuando** se ejecuta la inicialización del catálogo de ejercicios
- **Entonces** en cada uno "Máquina" se reemplaza por la máquina específica de CA-52.01, uno a uno
- **Y** cada ejercicio conserva el resto de sus implementos admitidos (por ejemplo, *Elevación de Pantorrilla de Pie* admite Máquina V-Squat y Máquina Smith; *Hip Thrust* admite Barra, Máquina Hip Thrust, Mancuerna y Máquina Smith)
- **Y** el número total de relaciones ejercicio–implemento no cambia (101)
- **Y** ningún ejercicio queda sin al menos un implemento admitido

#### CA-52.03 — Renombrado de Remo Unilateral Polea Baja

- **Dado** que *Remo Unilateral Polea Baja* designa el mismo movimiento que El Ejecutante llama *Remo Gironda Unilateral*
- **Cuando** se ejecuta la inicialización del catálogo
- **Entonces** ese ejercicio se llama **Remo Gironda Unilateral**
- **Y** conserva su identificador, su implemento (Polea), su imagen, sus zonas musculares, su categoría de movimiento, su dificultad de progresión y su puesto en el plan (Rutina 2, segundo puesto, 3 series)
- **Y** no se crea un ejercicio duplicado

#### CA-52.04 — Implementos sugeridos del plan por defecto

- **Dado** que la aplicación se instala por primera vez
- **Cuando** se ejecuta la inicialización del plan por defecto
- **Entonces** los implementos sugeridos quedan así:

| Rutina | Puesto | Sugerido actual | Sugerido nuevo |
|---|---|---|---|
| 1 y 4 | Aperturas | Máquina | **Máquina Contractor** |
| 3 y 6 | Elevación de Pantorrilla de Pie | Máquina | **Máquina V-Squat** |
| 6 | Hip Thrust | Mancuerna | **Barra** |
| 3 y 6 | Aductores | Máquina | Máquina Dual de Abducción y Aducción |
| 3 | Sentadilla Hack | Máquina | Máquina Hack Squat |
| 3 | Prensa Inclinada | Máquina | Máquina Prensa de 45° |
| 3 | Extensión de Cuádriceps | Máquina | Máquina Flexo-Extensión de Pierna Dual |
| 6 | Curl de Isquiotibiales Sentado | Máquina | Máquina Flexo-Extensión de Pierna Dual |
| 5 | Remo T Inclinado | Máquina | Máquina Remo T |

- **Y** el resto del plan por defecto queda exactamente como lo dejó HU-50: 6 rutinas, 35 asignaciones, orden, series, rango 8-12, 4 slots duales y los demás sugeridos
- **Y** al registrar una serie, el selector de implemento se preselecciona con el sugerido nuevo, sin imponerlo (HU-41)

#### CA-52.05 — Crear un implemento nuevo desde el formulario de ejercicio

- **Dado** que El Ejecutante está creando un ejercicio y el implemento que usa no está en la lista
- **Cuando** pulsa **"+ Nuevo implemento"** al final de la lista de implementos, escribe el nombre (por ejemplo, "Máquina Glúteo Patada") y pulsa "Crear"
- **Entonces** el implemento se crea, el diálogo se cierra, el implemento aparece en la lista y queda marcado en el ejercicio que está creando
- **Y** desde ese momento está disponible en la lista de implementos para cualquier ejercicio que se cree después
- **Y** El Ejecutante puede seguir marcando o desmarcando implementos y guardar el ejercicio con las reglas vigentes de HU-03, HU-39 y HU-46

### Escenario 2: Validaciones

#### CA-52.06 — Nombre obligatorio y de hasta 50 caracteres

- **Dado** que El Ejecutante está creando un implemento nuevo
- **Cuando** pulsa "Crear" con el nombre vacío o solo con espacios
- **Entonces** el sistema no lo crea y muestra **"Escribe el nombre del implemento"** junto al campo
- **Y** si el nombre normalizado (sin espacios al inicio ni al final y con los espacios repetidos reducidos a uno, tal como se guarda según CA-52.08) supera 50 caracteres, no lo crea y muestra **"El nombre no puede superar 50 caracteres"** junto al campo; con 50 caracteres exactos sí lo crea

#### CA-52.07 — Nombre único

- **Dado** que ya existe el implemento "Máquina Contractor"
- **Cuando** El Ejecutante intenta crear "maquina  contractor", "MÁQUINA CONTRACTOR" o " Máquina Contractor "
- **Entonces** el sistema no lo crea y muestra **"Ese implemento ya existe"** junto al campo
- **Y** la comparación ignora mayúsculas, tildes, espacios al inicio y al final y espacios repetidos
- **Y** la regla aplica igual frente a los implementos sembrados y frente a los que haya creado El Ejecutante
- **Y** los mensajes de error de CA-52.06 y CA-52.07 desaparecen en cuanto El Ejecutante edita el campo

#### CA-52.08 — Nombre guardado y mostrado legible

- **Dado** que El Ejecutante crea un implemento con un nombre válido
- **Cuando** se guarda
- **Entonces** el nombre se guarda sin espacios al inicio ni al final y con los espacios repetidos reducidos a uno
- **Y** se muestra según la regla de legibilidad de HU-28 (hasta 2 líneas antes de la elipsis) en el formulario de ejercicio, en el detalle del ejercicio, en el selector de implemento de la serie y en el historial

#### CA-52.09 — Comportamiento de carga del implemento nuevo

- **Dado** que El Ejecutante creó un implemento
- **Cuando** registra una serie con él
- **Entonces**, en un ejercicio que no es de peso corporal, el formulario pide la carga externa, como con cualquier máquina, barra o polea
- **Y** en un ejercicio de peso corporal se comporta como cualquier implemento distinto de «Peso Añadido»: no habilita la captura de carga (HU-39)
- **Y** nunca adquiere el comportamiento especial de los implementos Peso Corporal ni Peso Añadido (HU-39, HU-49)

### Escenario 3: Casos Extremos

#### CA-52.10 — Cancelar la creación del ejercicio

- **Dado** que El Ejecutante creó un implemento desde el formulario de un ejercicio
- **Cuando** cancela la creación de ese ejercicio sin guardarlo
- **Entonces** el implemento creado se conserva y sigue disponible para otros ejercicios
- **Y** cancelar el diálogo de "+ Nuevo implemento" no crea nada

#### CA-52.11 — Máquina de Dominadas Asistidas sin captura de carga

- **Dado** que *Dominadas* es un ejercicio de peso corporal
- **Cuando** El Ejecutante registra una serie con la Máquina de Dominadas Asistidas
- **Entonces** el formulario no pide carga, porque el contrapeso resta esfuerzo, igual que hacía "Máquina" (CA-39.05)
- **Y** solo «Peso Añadido» habilita la captura de lastre en *Dominadas*

#### CA-52.12 — Una máquina compartida, historiales separados por ejercicio

- **Dado** que la Máquina Flexo-Extensión de Pierna Dual sirve a *Extensión de Cuádriceps* y a *Curl de Isquiotibiales Sentado*, y la Máquina V-Squat a *Sentadilla Squat* y a *Elevación de Pantorrilla de Pie*
- **Cuando** El Ejecutante registra series de esos ejercicios con la máquina compartida
- **Entonces** cada ejercicio lleva su propio historial, progresión y 1RM con esa máquina: la progresión se lleva por par ejercicio–implemento (HU-40)

#### CA-52.13 — Implementos creados en el historial, métricas y respaldo

- **Dado** que El Ejecutante creó un implemento y registró series con él
- **Cuando** consulta el historial del ejercicio, las métricas o el 1RM estimado, o genera y restaura un respaldo
- **Entonces** el implemento se trata como cualquier otro, con su propio historial, progresión y récords por par ejercicio–implemento
- **Y** el respaldo lo incluye y la restauración lo recupera con su nombre (HU-19)

#### CA-52.14 — Documentación y pruebas actualizadas

- **Dado** que cambian el catálogo de implementos, un nombre de ejercicio y el plan por defecto
- **Cuando** se actualiza la documentación
- **Entonces** `domain_and_state_model.md` refleja los 33 implementos (sin "Máquina"), las relaciones ejercicio–implemento por ejercicio, *Remo Gironda Unilateral* en las tablas del catálogo y de categorías, los sugeridos de CA-52.04 y la posibilidad de que El Ejecutante cree implementos
- **Y** `architecture_blueprint.md` refleja el conteo del catálogo de implementos (33) y la creación de implementos
- **Y** `interfaces_contract.md` documenta la opción "+ Nuevo implemento" del formulario de ejercicio, con sus validaciones y mensajes
- **Y** `requirements_specification.md` actualiza el tipo de implemento de cada ejercicio del catálogo (sin "Máquina") y el nombre *Remo Gironda Unilateral*
- **Y** las pruebas que transcriben el catálogo y el plan se actualizan con los valores de esta historia, y las demás siguen en verde

---

## Información Recopilada

### Usuario y Contexto

- **Tipo de usuario:** El Ejecutante, único usuario local de la aplicación. El Sistema actúa al inicializar el catálogo y el plan.
- **Permisos requeridos:** Ninguno (aplicación local de un solo usuario).
- **Valor de negocio:** Cada serie queda registrada con la máquina exacta. El historial y la progresión por par ejercicio–implemento (HU-40) dejan de mezclar máquinas distintas bajo un mismo nombre. El plan arranca con los implementos que El Ejecutante usa de verdad. Si una máquina falta, la crea en el momento en vez de registrar con un implemento equivocado.

### Reglas de Negocio

1. **Implementos atómicos y específicos.** No existe un implemento genérico "Máquina": cada máquina se nombra por lo que es.
2. **Una máquina puede servir a varios ejercicios.** La Máquina Flexo-Extensión de Pierna Dual sirve a dos ejercicios y la Máquina V-Squat a otros dos. El historial sigue separado por ejercicio.
3. **La Contractor no sirve para vuelos posteriores.** La del gimnasio de El Ejecutante tiene brazos fijos, sin ajuste para trabajar de espaldas, así que *Vuelos Posteriores* usa su propia máquina.
4. **Reemplazo uno a uno.** Cada "Máquina" se reemplaza por una máquina específica: los ejercicios no ganan ni pierden opciones.
5. **Renombrar no es duplicar.** *Remo Gironda Unilateral* es el mismo ejercicio que *Remo Unilateral Polea Baja* y conserva identidad, imagen, zonas e historial (criterio de HU-29 y HU-50).
6. **El sugerido preselecciona, no impone** (HU-41).
7. **Implementos creados por El Ejecutante.**
   - Se crean solo desde el formulario de creación de ejercicio.
   - El nombre es obligatorio, de hasta 50 caracteres y único, sin distinguir mayúsculas, tildes ni espacios sobrantes.
   - Capturan carga externa en los ejercicios que no son de peso corporal. En los de peso corporal se comportan como cualquier implemento distinto de «Peso Añadido» y no habilitan la captura (HU-39).
   - Quedan disponibles para todos los ejercicios desde que se crean.
   - Editarlos o eliminarlos queda fuera del alcance.
8. **Dominadas asistidas.** La Máquina de Dominadas Asistidas conserva la regla de HU-39: no habilita la captura de carga.
9. **Instalación fresca.** La aplicación está en beta: cada actualización se instala limpia, desde cero. No se migran historial ni implementos, ni se restauran respaldos generados antes de esta historia.

### Interfaz

- **Crear ejercicio (HU-03, HU-39):** al final de la lista de casillas de implementos aparece la acción "+ Nuevo implemento".
- **Diccionario y detalle de ejercicio:** muestran los nombres nuevos de implementos y *Remo Gironda Unilateral*.
- **Sesión activa — selector de implemento de la serie:** muestra las máquinas específicas y preselecciona el sugerido nuevo.
- **Plan y detalle de versión de rutina:** muestran los sugeridos nuevos.

#### Detalle de Interfaz de Usuario

- **Diseño general:** se reutiliza la lista de casillas de implementos del formulario de ejercicio (HU-39). La acción "+ Nuevo implemento" va al final, con estilo de acción secundaria.
- **Campos y controles:** un diálogo con el título "Nuevo implemento", un campo de texto "Nombre del implemento" y los botones "Crear" y "Cancelar".
- **Flujo de navegación visual:**
  - "+ Nuevo implemento" abre el diálogo.
  - "Crear" con un nombre válido cierra el diálogo y deja la casilla nueva marcada en la lista.
  - "Cancelar" cierra el diálogo sin cambios.
- **Mensajes y feedback:**
  - "Escribe el nombre del implemento" (nombre vacío).
  - "El nombre no puede superar 50 caracteres" (nombre largo).
  - "Ese implemento ya existe" (nombre repetido).
  - Todos van junto al campo, sin cerrar el diálogo, y desaparecen en cuanto El Ejecutante edita el campo.

> Orden de la lista: sigue el orden declarado del catálogo (HU-39). Las 19 máquinas ocupan, en el orden de la tabla de CA-52.01, el lugar que tenía "Máquina", y los implementos creados por El Ejecutante se agregan al final, en orden de creación. Tampoco se restringe crear un implemento con un nombre genérico: El Ejecutante decide cómo lo nombra.

### Sistemas Externos

Ninguno. Toda la operación es local, dentro de la aplicación.

### Disparadores

- El Sistema inicializa la base de datos en una instalación fresca (catálogo de implementos, catálogo de ejercicios y plan por defecto)
- El Ejecutante pulsa "+ Nuevo implemento" en el formulario de creación de ejercicio y confirma el nombre
- El Ejecutante guarda un ejercicio nuevo con los implementos marcados
- El Ejecutante registra una serie y elige el implemento
- El Ejecutante consulta el Diccionario, el detalle de un ejercicio, el Plan o el historial
- El Ejecutante genera o restaura un respaldo

> Nota editable: derivados de los criterios de aceptación; confirmar o corregir.

### Entidades del Dominio

- Tipo de Equipamiento
- Ejercicio
- Asignación del Plan
- Serie

### Alcance y Continuidad

Esta funcionalidad **modifica procesos existentes**:

- aplica un delta sobre el catálogo de implementos, el catálogo de ejercicios y el plan por defecto que establecieron HU-39, HU-41 y HU-50;
- amplía el formulario de creación de ejercicio de HU-03 y HU-39 con la creación de implementos.

Toda la operación es **interna a la aplicación**.

Las 19 máquinas y los implementos que cree El Ejecutante son **nuevos registros del Tipo de Equipamiento existente**, no una entidad nueva. *Remo Gironda Unilateral* es el **mismo ejercicio** que *Remo Unilateral Polea Baja*, con su nombre de uso.

### Preview de Interfaz

**Preview:** [`52.preview.txt`](./52.preview.txt) | **Formato:** ASCII (wireframe de texto)

---

## Contexto y Referencias

**Arquitectura:**
- `docs/architecture/domain_and_state_model.md`: entidades `equipment_type`, `exercise_equipment`, `exercise`, `plan_assignment`; datos semilla.
- `docs/architecture/architecture_blueprint.md`
- `docs/architecture/interfaces_contract.md`: formulario de ejercicio.

**Historias hermanas:**
- `HU-51` (Entrenar sin descargas impuestas): independiente.
- `HU-53` (Progresar es sumar repeticiones): independiente; se recomienda validarla ya con máquinas específicas.
- `HU-54` (Corregir el peso en el momento): independiente; cada implemento lleva sus propias restricciones.

**Historias relacionadas:**
- HU-03: formulario de ejercicio.
- HU-19: respaldo.
- HU-28: legibilidad.
- HU-29 y HU-50: criterio de renombrado.
- HU-39: implementos múltiples.
- HU-40: progresión por par.
- HU-41: sugeridos.
- HU-49: carga real.

**Lecciones aprendidas:**
- **HU-39 dejó "Máquina" como implemento** porque entonces bastaba distinguir máquina de barra o polea. Con la progresión por par (HU-40), un implemento genérico mezcla en un mismo historial máquinas con palancas y pilas distintas.
- **Los nombres de las máquinas se validaron** contra la nomenclatura comercial y contra fotos del gimnasio real. Así se detectó, por ejemplo, que la Contractor disponible no permite vuelos posteriores.

---

## Definición de Terminado (Inicial)

- [ ] Catálogo con 33 implementos, sin "Máquina" y con las 19 máquinas específicas (CA-52.01)
- [ ] Ejercicios con "Máquina" reemplazada uno a uno; 101 relaciones (CA-52.02)
- [ ] *Remo Gironda Unilateral* renombrado conservando identidad (CA-52.03)
- [ ] Sugeridos del plan actualizados (CA-52.04)
- [ ] Creación de implementos desde el formulario de ejercicio, con validaciones y legibilidad (CA-52.05 a CA-52.08, CA-52.10)
- [ ] Carga, dominadas asistidas, máquinas compartidas, historial y respaldo correctos (CA-52.09, CA-52.11 a CA-52.13)
- [ ] Documentación y pruebas actualizadas (CA-52.14)
- [ ] Instalación fresca validada
