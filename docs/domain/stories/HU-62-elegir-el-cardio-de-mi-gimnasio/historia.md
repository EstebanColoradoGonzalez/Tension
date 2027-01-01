# Historia de Usuario

**Como** El Ejecutante,
**Quiero** cambiar en el plan la bicicleta por otro ejercicio de cardio,
**Para** usar lo que haya en cualquier gimnasio y lo que me guste hacer.

## Descripción

La Bicicleta Estática es el único cardio de la aplicación. Funciona para el gimnasio actual de El Ejecutante, pero otros gimnasios tienen caminadora, elíptica o cuerdas, y hoy no hay forma de elegirlas.

Esta historia añade seis ejercicios de cardio al Diccionario y permite cambiar el de cada rutina. La bicicleta sigue siendo el cardio por defecto. Al cambiarlo se conservan el tiempo, el tipo de sesión y el avance, y cada ejercicio trae su propia guía.

---

## Criterios de Aceptación

### Escenario 1: Flujo Principal

#### CA-62.01 — Nuevos ejercicios en el Diccionario

- **Dado** que la aplicación se instala por primera vez
- **Cuando** El Ejecutante filtra el Diccionario por Cardio
- **Entonces** ve, además de Bicicleta Estática, estos ejercicios:

| Ejercicio | Equipamiento |
|---|---|
| Caminadora | Caminadora |
| Elíptica | Elíptica |
| Escaladora | Escaladora |
| Remo en Ergómetro | Remo Ergómetro |
| Saltar la Cuerda | Cuerda para Saltar |
| Cuerdas de Batalla | Cuerdas de Batalla |

- **Y** no tienen zonas musculares, porcentaje de peso corporal ni dificultad de progresión
- **Y** se muestran sin imagen, y El Ejecutante puede ponerles una desde su detalle, como en cualquier ejercicio

#### CA-62.02 — Cambiar el cardio de una rutina

- **Dado** que la Rutina 1 tiene Bicicleta Estática
- **Cuando** El Ejecutante abre su menú en el plan, elige **"Cambiar ejercicio"** y toca Caminadora
- **Entonces** la rutina termina con Caminadora desde la siguiente sesión
- **Y** la lista titulada **"Cambiar cardio"** ofrece los otros seis ejercicios de cardio, sin el actual
- **Y** las demás rutinas conservan el suyo

#### CA-62.03 — El cambio conserva la dosis

- **Dado** que la bicicleta de una rutina tiene tiempo automático o propio, tipo, etiqueta "Opcional" o intervalos
- **Cuando** El Ejecutante la cambia por otro ejercicio
- **Entonces** el nuevo conserva todo eso sin cambios
- **Y** en la Rutina 2 durante la adaptación sigue diciendo "Desde ritmo completo"
- **Y** puede volver a la bicicleta de la misma forma, con la misma dosis

#### CA-62.04 — Cuenta regresiva del ejercicio elegido

- **Dado** que la rutina del día termina con Caminadora
- **Cuando** El Ejecutante abre el cardio desde la sesión y pulsa **Iniciar**
- **Entonces** la cuenta, los avisos, la notificación y los intervalos funcionan como con la bicicleta, con el nombre **Caminadora**

#### CA-62.05 — Guía de cada ejercicio

- **Dado** que El Ejecutante abre la cuenta regresiva de un ejercicio de cardio
- **Cuando** lee la guía
- **Entonces** "Esfuerzo" y la línea de la tarjeta son los de HU-61 para ese tipo
- **Y** "Postura" y "Ritmo" son los de su ejercicio:

| Ejercicio | Postura |
|---|---|
| Caminadora | "Espalda recta y mirada al frente, sin colgarte de las barandas." |
| Elíptica | "Espalda recta, talones apoyados y brazos acompañando el movimiento." |
| Escaladora | "Pisa con todo el pie y tronco erguido, sin cargar el peso en las barandas." |
| Remo en Ergómetro | "Espalda recta. Empuja con las piernas y termina con los brazos." |
| Saltar la Cuerda | "Saltos bajos, rodillas blandas y giro desde las muñecas." |
| Cuerdas de Batalla | "Rodillas semiflexionadas, abdomen firme y espalda recta." |

| Ejercicio | Zona 2 | Suave | Muy suave |
|---|---|---|---|
| Caminadora | "Camina rápido, con inclinación de 3 a 6 %." | "Camina a paso cómodo, con inclinación de 0 a 2 %." | "Camina despacio, sin inclinación." |
| Elíptica | "Ritmo constante, resistencia media." | "Ritmo cómodo, resistencia baja." | "Movimiento muy ligero, resistencia mínima." |
| Escaladora | "Paso constante, velocidad baja a media." | "Paso cómodo, velocidad baja." | "Paso lento, velocidad mínima." |
| Remo en Ergómetro | "20 a 24 paladas por minuto, con empuje medio." | "18 a 20 paladas por minuto, con empuje suave." | "16 a 18 paladas por minuto, casi sin empuje." |
| Saltar la Cuerda | "Salta 30 s y marcha en el sitio 30 s. Repite hasta terminar." | "Salta 20 s y marcha en el sitio 40 s. Repite hasta terminar." | "Marcha en el sitio girando la cuerda a un lado, sin saltar." |
| Cuerdas de Batalla | "Ondas 20 s y descansa 40 s de pie. Repite hasta terminar." | "Ondas suaves 15 s y descansa 45 s de pie. Repite hasta terminar." | "Ondas muy pequeñas 10 s y descansa 50 s. Repite hasta terminar." |

- **Y** con Intervalos, "Ritmo" es el texto de HU-61 en todos los ejercicios

### Escenario 2: Validaciones

#### CA-62.06 — Un solo cardio por rutina y por sesión

- **Dado** que una rutina o sesión ya tiene cardio
- **Cuando** El Ejecutante busca un ejercicio para asignar o añadir
- **Entonces** no aparece ningún ejercicio de cardio
- **Y** si no tiene, aparecen los siete, y el elegido queda al final con 15 min y Zona 2, como hoy la bicicleta (CA-57.05 y CA-57.06)
- **Y** ninguno puede ser alternativa de un puesto de pesas ni ir antes de ellos

#### CA-62.07 — Todos suman al mismo avance

- **Dado** que El Ejecutante completó 5 bicicletas del plan no opcionales
- **Cuando** completa la sexta sesión con Caminadora en una rutina no opcional
- **Entonces** el resumen muestra "Pasas a ritmo completo"
- **Y** Métricas suma los minutos de todos los ejercicios de cardio, sin separarlos
- **Y** lo previsto de la semana no cambia al cambiar de ejercicio

#### CA-62.08 — Textos sin "bicicleta" cuando no lo es

- **Dado** que El Ejecutante usa cualquier ejercicio de cardio
- **Cuando** recorre el plan, la sesión, la cuenta regresiva, la notificación, el cierre y Métricas
- **Entonces** los textos generales dicen "cardio", y solo el nombre del ejercicio dice cuál es:

| Hoy | Nuevo |
|---|---|
| "Seguir pedaleando" | "Seguir" |
| "Esta sesión no tiene bicicleta." | "Esta sesión no tiene cardio." |
| "La bicicleta sigue en marcha" | "El cardio sigue en marcha" |
| "Guarda el tiempo que llevas o sigue pedaleando antes de cerrar la sesión." | "Guarda el tiempo que llevas o termina el cardio antes de cerrar la sesión." |
| "Llevas menos de 1 minuto, así que la bicicleta no se guarda." | "Llevas menos de 1 minuto, así que el cardio no se guarda." |
| "Cerrar sin guardar la bicicleta" | "Cerrar sin guardar el cardio" |
| "Perderás 10:00 de bicicleta: sin una serie de pesas la sesión no se guarda" | "Perderás 10:00 de cardio: sin una serie de pesas la sesión no se guarda" |
| "Cuenta regresiva de la bicicleta" | "Cuenta regresiva del cardio" |
| "Más opciones de la bicicleta" | "Más opciones del cardio" |
| "Tiempo de bicicleta" | "Tiempo de cardio" |
| "Retirar la bicicleta" | "Retirar el cardio" |
| "No se pudo cambiar la bicicleta. Inténtalo de nuevo." | "No se pudo cambiar el cardio. Inténtalo de nuevo." |
| "Ejercicios de Empuje y bicicleta" | "Ejercicios de Empuje y cardio" |
| "Terminada · 15:00 de 15:00" | "Terminado · 15:00 de 15:00" |
| "La rutina deja de incluirla desde la próxima sesión y tus registros se conservan. Si la vuelves a asignar, tendrá 15 min como tiempo propio." | "La rutina deja de incluirlo desde la próxima sesión y tus registros se conservan. Si lo vuelves a asignar, tendrá 15 min como tiempo propio." |
| "Aún no tienes sesiones de bicicleta" | "Aún no tienes sesiones de cardio" |
| "Suma toda la bicicleta de tus sesiones cerradas. Lo previsto se fija cada lunes con las bicicletas no opcionales de tu plan." | "Suma todo el cardio de tus sesiones cerradas. Lo previsto se fija cada lunes con el cardio no opcional de tu plan." |
| "Bicicleta realizada cada semana, de lunes a domingo, frente a lo previsto para ella." | "Cardio realizado cada semana, de lunes a domingo, frente a lo previsto para ella." |
| "desde tu primera semana con bicicleta" | "desde tu primera semana con cardio" |

- **Y** el icono de bicicleta solo acompaña a Bicicleta Estática; los demás usan un mismo icono general de cardio

#### CA-62.09 — Las estadísticas de pesas no cambian

- **Dado** que una sesión termina con cualquier ejercicio de cardio, hecho o no
- **Cuando** El Ejecutante la cierra
- **Entonces** el estado de la sesión, la adherencia, el árbol, las alertas y las estadísticas de pesas son los mismos que sin cardio

### Escenario 3: Casos Extremos

#### CA-62.10 — Cambiar el plan con una sesión en curso

- **Dado** que hay una sesión iniciada con Bicicleta Estática
- **Cuando** El Ejecutante cambia el cardio de esa rutina en el plan
- **Entonces** la sesión en curso conserva la bicicleta, también si la cuenta está en marcha
- **Y** la siguiente sesión usa el nuevo

#### CA-62.11 — El historial conserva lo que se hizo

- **Dado** que El Ejecutante tiene sesiones con Bicicleta Estática y cambia la rutina a Elíptica
- **Cuando** consulta el historial
- **Entonces** las sesiones anteriores siguen mostrando Bicicleta Estática y las nuevas, Elíptica

---

## Información Recopilada

### Reglas de Negocio

1. **La Bicicleta Estática es el cardio por defecto** en todas las rutinas del plan.
2. **El tiempo y el tipo son de la rutina; el ejercicio solo cambia el cómo.**
3. **El avance del cardio es uno solo**, sin importar con qué ejercicio se completa.
4. **Las pausas de los ejercicios con cuerda son parte de la guía.** La cuenta no se detiene.

### Interfaz

Menú del cardio en el plan, con la opción "Cambiar ejercicio" y su lista. Si el cambio falla, "No se pudo cambiar el cardio. Inténtalo de nuevo.". Boceto: `62.preview.txt`.

### Alcance y Continuidad

Extiende HU-57 y depende de HU-61, que define los tres apartados de la guía. Generaliza a cualquier cardio los criterios de HU-55 a HU-58 que hablan de bicicleta.

Obliga a reinstalar, porque el catálogo solo se carga al instalar. El Ejecutante lo aceptó.

**Fuera de alcance:** crear ejercicios de cardio propios, cambiar el ejercicio solo para la sesión de hoy cuando ya tiene cardio, varios cardios en una rutina, métricas por ejercicio, velocidad, distancia e imágenes de los nuevos ejercicios.

## Qué existe hoy en el código

- `plan_cardio` y `session_cardio` ya guardan qué ejercicio es: en principio no cambia el esquema. Se confirma al planear.
- `observeAssignableCardio` y `observeAddableCardio` ya listan los ejercicios de la categoría Cardio.
- El detalle del ejercicio ya muestra un espacio vacío cuando no hay imagen y permite cambiarla.
- Falta el catálogo, la acción de cambiar, la guía por ejercicio y los textos generales.

## Diferencias con los documentos

- `requirements_specification.md`: total de ejercicios y de equipamientos, y la categoría Cardio, que falta desde HU-55.
- HU-55 y HU-57 dejaban fuera otros aparatos de cardio.
- `interfaces_contract.md`: textos de la tabla de CA-62.08, acción nueva en el plan y guía por ejercicio.
- `domain_and_state_model.md` §6: seis ejercicios y seis equipamientos nuevos.
