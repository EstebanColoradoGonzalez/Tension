# Planear e implementar una historia

Resultado: código, pruebas, `refinamiento.md`, `dev-record.md` y la historia en `Lista para Revisión`.

Si la historia no existe, dilo y detente: crearla es otra tarea. Pedir su implementación equivale a aprobarla.

Los scripts son los del skill `tension-herramientas`: cárgalo al empezar. **Cada vez que algo falle y entiendas la causa, sigue `tension-aprendizajes`.**

## 1. Entender

1. En una llamada: `contexto.py HU-NN` y `aprendizajes.py ver`. Lee `historia.md`, `qa.md`, el boceto y `especificacion.md` si existe y tiene algo más que el texto de ayuda.
2. `contexto.py` propone como análoga la última implementada; si otra se parece más, usa `--analoga`. Lee su `refinamiento.md` y su `dev-record.md`, y su código con `--lote N`: solo los lotes que necesites, en paralelo.
3. De `coding-standards.md` lee §2 a §5, y §6 si hay interfaz.
4. Busca lo que ya existe y se puede reutilizar.

## 2. Planear

Escribe `refinamiento.md`:

- **Contexto:** función análoga y hallazgos que deciden el diseño, con el criterio que los motiva.
- **⚠️ Decisiones para validar con el PO:** lo que la historia no resuelve, cada una con tu propuesta.
- **Reutilización:** `Componente | Decisión | Motivo`. Lo que usen dos tareas se crea una vez.
- **Estándares aplicables:** solo los de esta historia, y los choques con el código existente.
- **Tareas:** `- [ ] **T1: qué** — archivos (cubre: QA-NN)`, incluidas pruebas y documentos.
- **No automatizable:** casos y motivo. Todo caso de prioridad Alta tiene prueba o aparece aquí.

Sin dependencias nuevas, salvo que la historia las exija y lo digas.

Ejecuta `revisar.py HU-NN`: avisa de los casos de QA que falten en el plan. Resume el plan en pocas líneas, con las decisiones a validar, y **espera la aprobación**. Si solo se pidió planear, termina ahí.

## 3. Implementar

1. Haz todas las tareas con sus pruebas y márcalas `[x]`. No toques código ajeno a la historia.
2. Mientras trabajas, `verificar.py ClaseTest …` corre solo esas pruebas.
3. **Si cambia el esquema:** sube la versión en `TensionDatabase.kt` y el formato en `BackupRepositoryImpl.kt`, con un mensaje propio para el formato anterior, y anótalo en el KDoc de `Migrations.kt`. La primera verificación acabará SIN VALOR porque Room genera el `N.json`: repítela.
4. Al terminar: `revisar.py HU-NN --arreglar` y `verificar.py`. Corrige lo que encuentren. Si una prueba sigue fallando tras dos intentos, explica la causa y pregunta.

## 4. Revisar una vez

1. Despacha en segundo plano un subagente `general-purpose` que revise los estándares. Dale solo la lista de archivos cambiados (`git status --porcelain -uall`), la ruta de `coding-standards.md` y esta tarea: solo lectura, sin compilar; reportar incumplimientos de una regla escrita en líneas nuevas o cambiadas, con archivo, línea y sección. Dile que `revisar.py` ya comprobó longitud, imports, idioma de comentarios y nombres de pruebas: que mire §3.4, §3.5 y §4. No le pases el plan ni tus conclusiones.
2. Mientras tanto, lee el diff completo y busca errores reales, casos límite, duplicación y desvíos de la arquitectura.
3. Corrige lo acotado. Lo que no se aplique queda en `dev-record.md` con su motivo.

## 5. Verificar

1. `verificar.py completo`, en segundo plano (unos tres minutos). Mientras corre, no edites código: adelanta `docs/architecture/`.
2. `aprendizajes.py ver emulador`, `emulador.py encender` y `emulador.py instrumentadas`, la suite completa. Tardan unos cinco minutos en total.
3. **Si cambió una pantalla**, escribe un guion corto en el scratchpad y pásalo con `emulador.py recorrer`; mira la captura con Read. Recorre solo lo que las pruebas no ven: navegación, textos cortados, diseño frente al boceto.
4. `emulador.py apagar`, siempre, también si algo falló.

Si algo obliga a cambiar código, vuelve al punto 1. Con algo en rojo, la historia no se cierra. Si falta memoria para el emulador, usa `encender --esperar 30` en segundo plano; si tampoco así, dilo y pregunta si se cierra sin él.

## 6. Cerrar

1. `registro.py HU-NN` crea `dev-record.md` con los archivos, las cifras y el cambio de esquema. Completa sus huecos. "Qué hace distinto el sistema" es lo que leerá la próxima historia: decisiones, no una repetición de los archivos.
2. Repaso de cierre de `tension-aprendizajes`.
3. `cerrar.py HU-NN --nota "…"` actualiza `index.md`, `cambios.md` y el mapa.

Resume el resultado: qué hay ahora, qué se verificó, qué quedó sin probar o sin aplicar y, si cambió el esquema, que hay que reinstalar y se pierden los datos. Termina ahí.
