# Historia de Usuario

> **Hija 1 de 4** de la partición de *Progresión sin descarga, alertas sin disparos injustificados y catálogo de máquinas específicas* (25 CAs). Hermanas: [`HU-52`](../HU-52-maquinas-reales-gimnasio/index.md), [`HU-53`](../HU-53-progresar-sumando-repeticiones/index.md), [`HU-54`](../HU-54-corregir-peso-en-momento/index.md). **No depende de ninguna hermana. Debe implementarse antes de `HU-53` y `HU-54`.**

**Como** El Ejecutante,
**Quiero** que la aplicación nunca me imponga una descarga ni me reduzca el peso automáticamente,
**Para** no perder la carga que ya domino, entrenar siempre con el peso que yo elijo y editar mi plan sin bloqueos.

## Descripción

La gestión de descarga obliga a entrenar al ~60% de la carga durante un microciclo completo (6 sesiones con el plan por defecto). Para la hipertrofia es contraproducente. Además, el comportamiento vigente tiene tres defectos:

- Mientras la descarga está activa, **cada serie se precarga con el 60%** e ignora el peso que El Ejecutante digitó en la serie anterior.
- Al terminar, el peso propuesto queda en el **90% del promedio previo**: inferior al que ya dominaba. La primera sesión posterior, si entrena a ese 90%, se clasifica además como regresión.
- Mientras está activa, **bloquea la edición del plan** (crear, eliminar o reordenar rutinas, crear o eliminar versiones, asignar o retirar ejercicios, agregar alternativas) y **la reasignación de días de la semana**, y **congela la rotación de versiones**.

Esta historia **retira por completo la gestión de descarga**:

- la detección "Toca bajar el ritmo" y su acción "Activa la descarga";
- la pantalla de gestión de descarga;
- la activación, el congelamiento de versiones y el estado "En descarga" de los ejercicios;
- los cálculos del 60% y del 90%;
- las tarjetas, banners, insignias, chips y señales asociadas;
- los bloqueos que imponía;
- los datos de descarga, incluido el respaldo.

**Ningún flujo reduce el peso automáticamente.**

El resto del motor de progresión y de las alertas sigue funcionando como hoy, sin la evaluación de necesidad de descarga. Su recalibración llega en `HU-53` y `HU-54`.

---

## Criterios de Aceptación

### Escenario 1: Flujo Principal

#### CA-51.01 — Ya no existe la gestión de descarga en ninguna pantalla

- **Dado** que El Ejecutante usa la aplicación en una instalación fresca
- **Cuando** recorre Inicio, el preview de sesión, la sesión activa, el resumen post-sesión, Alertas (lista y detalle), Métricas, el historial de ejercicios, el detalle de sesión y el Plan
- **Entonces** no encuentra la tarjeta de descarga de Inicio, el banner "Modo Descarga — N sesiones restantes" del preview, la insignia "Descarga · Sesión n/N" de la sesión activa, el chip "Descarga" del resumen y del historial, ni el estado "En descarga" de los ejercicios
- **Y** no existe la pantalla de gestión de descarga ni ningún acceso a ella, incluido el acceso directo desde una acción sugerida de alerta
- **Y** la carga de los ejercicios nunca se muestra con el prefijo de descarga ("🔄 X kg")

#### CA-51.02 — No existe la alerta "Toca bajar el ritmo"

- **Dado** que El Ejecutante encadena sesiones en las que la mitad o más de los ejercicios de una rutina están en meseta o retroceden a la vez
- **Cuando** cierra cada sesión
- **Entonces** el sistema no emite la alerta "Toca bajar el ritmo" ("Casi toda la rutina X dejó de avanzar a la vez") ni propone la acción "Activa la descarga y entrena el próximo microciclo al 60%"
- **Y** las demás alertas (meseta, progresión muy lenta, caída de volumen, RIR fuera de rango, adherencia, inactividad) se siguen evaluando como hoy
- **Y** el detalle de la alerta de caída de volumen deja de mostrar el texto de contexto sobre la descarga

#### CA-51.03 — El resumen post-sesión no sugiere descargas

- **Dado** que El Ejecutante cierra una sesión en la que un ejercicio retrocedió
- **Cuando** consulta el resumen post-sesión
- **Entonces** no aparecen la señal "Toca bajar el ritmo: activa la descarga" (Considerar descarga) ni la señal "Sesión de descarga: bajar es lo previsto"
- **Y** el resumen muestra las demás señales de acción vigentes, sin cambios

#### CA-51.04 — Ningún flujo reduce el peso automáticamente

- **Dado** que El Ejecutante registra series de un ejercicio e implemento
- **Cuando** abre el formulario de la siguiente serie o de la primera serie de una sesión posterior
- **Entonces** el peso precargado y el peso mostrado en la lista de ejercicios y en el preview nunca se calculan como un porcentaje (60% o 90%) de un peso anterior
- **Y** el peso que El Ejecutante digitó en una serie se respeta en la precarga de la siguiente, según la memoria del último peso vigente (HU-31)
- **Y** ningún cierre de sesión ni evaluación del sistema deja como peso propuesto un valor inferior al último peso de trabajo de El Ejecutante

### Escenario 2: Validaciones

#### CA-51.05 — Edición del plan sin bloqueos de descarga

- **Dado** que la descarga ya no existe
- **Cuando** El Ejecutante crea, elimina o reordena rutinas, crea o elimina versiones de rutina, asigna o retira ejercicios de una versión, o agrega alternativas a un puesto
- **Entonces** ninguna de esas operaciones se rechaza por una descarga activa

#### CA-51.06 — Días de la semana sin bloqueo de descarga

- **Dado** que la descarga ya no existe
- **Cuando** El Ejecutante reasigna los días de la semana de sus rutinas (HU-36)
- **Entonces** la operación nunca se rechaza con el error de descarga activa

#### CA-51.07 — Rotación de versiones y microciclos siempre normal

- **Dado** que El Ejecutante completa un microciclo, es decir, cierra una sesión de cada rutina de su plan
- **Cuando** el sistema actualiza la rotación
- **Entonces** el contador de microciclos aumenta y cada rutina rota a su siguiente versión según su configuración (HU-23), sin ninguna versión congelada
- **Y** la sesión del día y el preview se determinan siempre con la versión vigente de cada rutina

### Escenario 3: Casos Extremos

#### CA-51.08 — Ejercicios sin estado de descarga

- **Dado** que un ejercicio e implemento lleva varias sesiones sin avanzar
- **Cuando** el sistema actualiza su estado de progresión
- **Entonces** el estado es uno de los vigentes distintos de "En descarga" (sin historial, en progresión, en meseta, dominado)
- **Y** el historial del ejercicio nunca muestra el chip "En descarga"

#### CA-51.09 — Métricas, KPIs y 1RM sin excepciones de descarga

- **Dado** que ninguna sesión es de descarga
- **Cuando** El Ejecutante consulta Métricas (tasa de progresión, tonelaje, tendencias por grupo muscular, velocidad de carga) o el 1RM estimado
- **Entonces** todas sus sesiones cerradas cuentan con la regla vigente de cada indicador, sin una exclusión por descarga
- **Y** los valores no cambian frente a hoy para un historial que nunca tuvo descarga

#### CA-51.10 — Respaldo sin datos de descarga

- **Dado** que la descarga ya no existe
- **Cuando** El Ejecutante genera un respaldo (HU-19)
- **Entonces** el archivo no incluye datos de descarga
- **Y** el respaldo sigue incluyendo todo lo demás que incluye hoy

#### CA-51.11 — Documentación y pruebas actualizadas

- **Dado** que se retira la gestión de descarga
- **Cuando** se actualiza la documentación
- **Entonces** `domain_and_state_model.md` deja de describir las entidades de descarga y de versión congelada, la referencia de sesión a la descarga, el estado "En descarga", el estado de descarga, la alerta "Toca bajar el ritmo" y la máquina de estados de la descarga
- **Y** `architecture_blueprint.md` retira la decisión D-08 y las menciones a la descarga
- **Y** `interfaces_contract.md` retira el flujo I (Gestión de descarga), el error de días de la semana con descarga activa, la regla de una sola descarga activa, la versión congelada del flujo B y la señal de descarga recomendada del flujo E
- **Y** `requirements_specification.md` retira o marca como retirados RF-37 a RF-40 y las menciones de descarga en RF-43, RF-54, RF-57, RNF-30 y el glosario
- **Y** `system_definition_document.md` retira la Restricción 4 y las demás menciones de la descarga
- **Y** `coding-standards.md` retira el color de descarga
- **Y** las pruebas que cubrían la descarga se retiran o se ajustan, y las demás siguen en verde

---

## Información Recopilada

### Usuario y Contexto

- **Tipo de usuario:** El Ejecutante, único usuario local de la aplicación. El Sistema actúa al evaluar la sesión al cerrarla.
- **Permisos requeridos:** Ninguno (aplicación local de un solo usuario).
- **Valor de negocio:** Elimina un protocolo que hace perder carga a El Ejecutante: le baja el peso al 60% durante 6 sesiones, ignora el peso que digita y lo deja en el 90% al terminar. Libera además la edición del plan y de los días de la semana, que la descarga bloqueaba.

### Reglas de Negocio

1. **Sin descarga.** Ningún flujo recomienda, activa, calcula ni registra una descarga.
2. **Sin reducción automática.** Ningún flujo calcula un peso como porcentaje de otro ni deja un peso propuesto inferior al último peso de trabajo de El Ejecutante.
3. **El peso digitado manda.** La precarga respeta la memoria del último peso (HU-31), sin ninguna prioridad de descarga por encima de ella.
4. **Plan y días siempre editables.** Las operaciones de gestión del plan y de los días de la semana no tienen una restricción por descarga.
5. **Rotación normal.** El contador de microciclos y la rotación de versiones avanzan siempre con la regla vigente.
6. **El resto del motor no cambia en esta historia.** Clasificación por sesión, meseta, progresión muy lenta, caída de volumen, señales de rango y sugerencia de subida siguen como hoy. Solo se retira lo que dependía de la descarga.
7. **Instalación fresca.** La aplicación está en beta: cada actualización se instala limpia, desde cero. No se migran descargas en curso ni se restauran respaldos generados antes de esta historia; la versión de producción nacerá ya sin descarga.

### Interfaz

Pantallas afectadas, sin pantallas nuevas y con una retirada:

- **Gestión de descarga:** se retiran la pantalla y su ruta de navegación.
- **Inicio:** desaparece la tarjeta de descarga.
- **Preview de sesión:** desaparece el banner "Modo Descarga".
- **Sesión activa:** desaparecen la insignia "Descarga · Sesión n/N" y el prefijo de carga de descarga.
- **Resumen post-sesión:** desaparecen el chip "Descarga" y las señales "Considerar descarga" y "Sesión de descarga".
- **Alertas — lista y detalle:** desaparecen la alerta "Toca bajar el ritmo", la acción "Activa la descarga" con su acceso directo y el texto de contexto de descarga en la alerta de caída de volumen.
- **Historial de ejercicio y detalle de sesión:** desaparecen el estado "En descarga" y la etiqueta "Descarga".
- **Plan y días de la semana:** desaparecen los mensajes de bloqueo por descarga activa.

#### Detalle de Interfaz de Usuario

- **Diseño general:** se retiran elementos; no se agregan componentes. Las pantallas conservan su diseño vigente sin los bloques de descarga.
- **Campos y controles:** se retiran el botón de activación de la descarga y los controles de la pantalla de gestión.
- **Flujo de navegación visual:** ninguna pantalla, tarjeta ni acción navega a la gestión de descarga.
- **Mensajes y feedback:** se retiran todos los textos de descarga (protocolo, estados, cargas de reinicio, insignias, banners, alertas y señales).

### Sistemas Externos

Ninguno. Toda la operación es local, dentro de la aplicación.

### Disparadores

- El Ejecutante cierra una sesión (el sistema evalúa progresión y alertas sin la evaluación de necesidad de descarga)
- El Ejecutante abre el formulario de una serie en la sesión activa (precarga del peso)
- El Ejecutante consulta Inicio, el preview, la sesión activa, el resumen, Alertas, Métricas, el historial o el detalle de sesión
- El Ejecutante crea, elimina o reordena rutinas, gestiona versiones, asigna o retira ejercicios, agrega alternativas o reasigna días de la semana
- El Ejecutante completa un microciclo (el sistema rota versiones y aumenta el contador)
- El Ejecutante genera un respaldo

> Nota editable: derivados de los criterios de aceptación; confirmar o corregir.

### Entidades del Dominio

- Sesión
- Progresión del Ejercicio (por par ejercicio–implemento)
- Alerta
- Rutina
- Versión de Rutina
- Asignación del Plan
- Día de la Semana
- Respaldo

> Nota editable: la entidad Descarga y su versión congelada se retiran del dominio.

### Alcance y Continuidad

Esta funcionalidad **modifica procesos existentes**: retira el protocolo de descarga (HU-14) y su detección (HU-12, CA-12.20 a CA-12.24), y quita sus efectos de los procesos que dependían de ellos:

- la clasificación y la evaluación al cierre (HU-10, HU-46);
- el resumen post-sesión (HU-13);
- las métricas (HU-15);
- las alertas (HU-18, HU-33);
- el preview (HU-22);
- las versiones de rutina (HU-23) y la actualización del plan (HU-24);
- la memoria del último peso (HU-31);
- el umbral de meseta (HU-32);
- los días de la semana (HU-36);
- la progresión por implemento (HU-40);
- el 1RM (HU-42);
- el respaldo (HU-19).

No construye nada nuevo. Toda la operación es **interna a la aplicación**.

### Preview de Interfaz

**Preview:** [`51.preview.txt`](./51.preview.txt) | **Formato:** ASCII (wireframe de texto)

---

## Contexto y Referencias

**Arquitectura:**
- `docs/architecture/domain_and_state_model.md`: `deload`, `deload_frozen_version`, `session.deload_id`, estado IN_DELOAD, DeloadStatus, ROUTINE_REQUIRES_DELOAD, máquina de estados de la descarga.
- `docs/architecture/architecture_blueprint.md`: D-08.
- `docs/architecture/interfaces_contract.md`: flujo I, I1-T1, I1-T2, ERR_WEEK_DAYS_DELOAD_ACTIVE, B1 versión congelada, E5 DELOAD_RECOMMENDED.
- `docs/domain/definition/requirements_specification.md`: RF-37 a RF-40, RF-43, RF-54, RF-57, RNF-30, glosario.
- `docs/domain/definition/system_definition_document.md`: Restricción 4.
- `docs/architecture/coding-standards.md`: color de descarga.

**Historias hermanas:**
- `HU-52` (Las máquinas reales de mi gimnasio): independiente.
- `HU-53` (Progresar es sumar repeticiones): depende de esta historia.
- `HU-54` (Corregir el peso en el momento): depende de esta historia y de `HU-53`.

**Historias relacionadas:** HU-14 y HU-12 (se retiran), HU-10, HU-13, HU-15, HU-18, HU-19, HU-22, HU-23, HU-24, HU-31, HU-32, HU-33, HU-36, HU-40, HU-42, HU-46.

**Lecciones aprendidas:**
- **Documentación y código no coincidían** en el protocolo. El código tomaba el 60% del peso prescrito y el 90% del promedio previo, cuando la documentación hablaba de la última carga. Además, el contador de microciclos no aumentaba durante la descarga. Retirarlo elimina esa deuda en lugar de corregirla.
- **La descarga tocaba casi todas las capas**: datos, reglas, nueve operaciones del plan, cinco pantallas y el respaldo. Retirarla antes de recalibrar el motor (`HU-53`) evita que el detector de descarga quede leyendo una clasificación que ya no existe.

---

## Definición de Terminado (Inicial)

- [ ] Ninguna pantalla, tarjeta, banner, insignia, chip, estado ni ruta de descarga (CA-51.01, CA-51.08)
- [ ] Sin alerta "Toca bajar el ritmo", sin acción de descarga y sin señales de descarga en el resumen (CA-51.02, CA-51.03)
- [ ] Ningún peso calculado como porcentaje ni reducido automáticamente; la precarga respeta el peso digitado (CA-51.04)
- [ ] Plan, días de la semana y rotación sin restricciones de descarga (CA-51.05 a CA-51.07)
- [ ] Métricas, KPIs y 1RM sin exclusiones de descarga (CA-51.09)
- [ ] Respaldo sin datos de descarga (CA-51.10)
- [ ] Documentación y pruebas actualizadas (CA-51.11)
- [ ] Instalación fresca validada
