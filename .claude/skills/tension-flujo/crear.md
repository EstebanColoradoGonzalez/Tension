# Crear una historia

Resultado: la carpeta `docs/domain/stories/HU-NN-slug/` completa y aprobada. No se escribe código ni plan técnico.

## 1. Contexto

1. Ejecuta `historia.py listar`: última historia y las que siguen abiertas.
2. Busca por concepto en `docs/domain/definition/` (`RF-NN`, `RNF-NN`) y en `docs/architecture/`, y lee solo las secciones que aparezcan. Lo que la historia contradiga va en "Diferencias con los documentos".
3. Lee la `historia.md` y el `dev-record.md` de las historias relacionadas: en "Qué hace distinto el sistema" están los avisos para otras.
4. Comprueba en el código qué existe, qué está a medias y qué falta. Lo que diga un documento no prueba que exista.

Lo que aporte el usuario (contexto, imágenes, una historia ya escrita) va primero: conserva su intención.

## 2. Una ronda de preguntas

En un solo mensaje: el alcance en pocas líneas (qué entra, qué no, qué ya existe), las contradicciones encontradas y los vacíos que solo el usuario puede resolver, máximo 6 y cada uno con tu recomendación.

**Partición.** Si la historia tiene más de unos 13 criterios o mezcla capacidades que sirven por separado, propón dividirla. Cada hija entrega valor por sí sola y nunca se parte por capa técnica. Si el usuario acepta, crea todas las hijas, en su orden, con `--origen`.

Espera la respuesta.

## 3. Escribir

`historia.py nueva "Título" [--epica EPIC-NN] [--origen "HU-NN — …"]` asigna el número, crea los archivos desde `plantillas/` y añade la fila al mapa. Completa cada `<<…>>`:

- **`historia.md`**: criterios `CA-NN.01` correlativos, con Dado / Cuando / Entonces verificables, textos exactos entre comillas y números concretos. Borra las secciones que no apliquen.
- **`NN.preview.txt`**: boceto ASCII de las pantallas y estados que cambian, con datos realistas. Bórralo si no hay interfaz.
- **`qa.md`**: un caso por comportamiento; las variantes de datos van en una tabla dentro del mismo caso. Prueba límites, estados, repetición y combinaciones. Si falta el resultado esperado, pregúntalo.
- **`especificacion.md`**: solo si el usuario da indicaciones técnicas. No crees uno vacío.

## 4. Comprobar y cerrar

1. `historia.py validar HU-NN` hasta que no tenga hallazgos: huecos, numeración, criterios sin caso y casos que cubren algo inexistente.
2. Despacha un subagente `Explore` con las rutas de `historia.md` y `qa.md`, sin tus conclusiones. Pídele contradicciones internas y con los documentos, resultados no verificables y casos sin definir. Una sola pasada; corrige lo que sea cierto.
3. Pide al usuario que la revise y apruebe. Aplica sus cambios.
4. Cuando apruebe, `historia.py aprobar HU-NN`, confírmalo en una línea y termina.
