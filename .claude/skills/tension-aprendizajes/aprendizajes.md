# Aprendizajes

Los administra `scripts/aprendizajes.py`. No edites las filas a mano, salvo para corregir una mal formada.

| Código | Área | Error | Regla | Lo detecta | Veces |
|---|---|---|---|---|---|
| A-001 | gradle | Gradle no arrancaba: JAVA_HOME apunta a un JDK 1.7. Se anotó como incidencia en casi todas las historias desde HU-36 | Ejecuta Gradle solo con verificar.py, que elige el JDK 17 en cada llamada | verificar.py | 1 |
| A-002 | gradle | La primera verificación tras subir la versión de la base termina SIN VALOR: Room crea el esquema N.json al compilar | Comprueba que existe el N.json nuevo y repite la verificación sin editar | verificar.py | 1 |
| A-003 | emulador | Un segundo emulador para repartir la suite dejó el equipo sin memoria, y Claude Code detuvo todo sin que corriera ninguna prueba | Usa un solo emulador y sin Gradle en marcha. La suite completa cabe en uno y tarda unos dos minutos | emulador.py exige 5 GB libres y cierra antes su Gradle | 1 |
| A-004 | emulador | El servidor adb compartido, en el puerto 5037, estaba bloqueado y era de Android Studio: el emulador parecía colgado | Usa emulador.py, con servidor y puerto propios. No reinicies el compartido ni cierres emuladores que no iniciaste | movil.py fija los puertos | 1 |
| A-005 | emulador | System UI isn t responding tapó la aplicación recién abierta y parecía que no arrancaba | Si no aparece la primera pantalla, mira texts() antes de culpar a Tension | emulador.py oculta esos diálogos | 1 |
| A-006 | emulador | Diez capturas del árbol salieron negras: el emulador tenía la pantalla apagada y Android seguía funcionando | Si todas las capturas pesan lo mismo, son negras: enciende la pantalla antes de dar por buena una medición | nada | 1 |
| A-007 | pruebas | Pruebas instrumentadas con la base semilla fallaron con Rotation state not found: rotation_state lo crea el alta de perfil, no la semilla | En androidTest, si el caso cierra sesiones, crea antes el estado de rotación como lo hacen las pruebas de la bicicleta | nada | 1 |
| A-008 | pruebas | Un caso sobre semanas tomó una semana posterior por la de instalación, porque la primera semana fijada cuenta desde el día de apertura | En pruebas de semanas de cardio, fija primero la semana actual con fixUpTo antes de cualquier otra acción | nada | 1 |
| A-009 | pruebas | Los nombres de las pruebas y sus fases no seguían el estándar en casi todas las historias desde HU-46 | Nombra `given …, when …, then …` en test/ y given_…_when_…_then_… en androidTest/, con // Given, // When y // Then | revisar.py | 1 |
| A-010 | documentos | El KDoc y los comentarios nuevos se escribieron en español por imitar el código antiguo | Escribe en inglés todo comentario nuevo. En un KDoc antiguo en español, traduce el bloque completo si lo cambias | revisar.py | 1 |
| A-011 | documentos | Imports fuera del orden de ktlint, que no está instalado en el proyecto | Pasa revisar.py --arreglar al terminar: los ordena y quita líneas en blanco sobrantes | revisar.py | 1 |
| A-012 | datos | Cambió el esquema y había que acordarse del formato del respaldo, del rechazo del anterior y del documento | Al cambiar una entidad sube versión de base y formato de respaldo, da al formato anterior su propio mensaje y actualiza domain_and_state_model.md | revisar.py, salvo el mensaje | 1 |
| A-013 | datos | La sintaxis INSERT … ON CONFLICT DO UPDATE exige SQLite 3.24, es decir API 30, y el minSdk es 26 | Lee, compara y escribe dentro de la transacción ya abierta | nada | 1 |
| A-014 | datos | Consultas que elegían una fila con LIMIT 1 sin ORDER BY o por GROUP BY acertaban por casualidad, y dejaron de hacerlo al cambiar una clave | Al ampliar una clave primaria o una relación, busca con grep todos los JOIN y LIMIT 1 sobre esa tabla | nada | 1 |
| A-015 | datos | Los puestos del plan empiezan en 0, que es también el valor por defecto de session_exercise.slot: un añadido heredaba las series del puesto 0 | No uses 0 como ausencia en slot; marca lo añadido con is_extra | nada | 1 |
| A-016 | datos | Una semana ya fijada cambiaba si se escribía en el plan antes de fijarla | Toda escritura nueva que altere la bicicleta prevista, los días o el cierre de sesión llama antes a CardioWeekWriter.fixUpTo | nada | 1 |
| A-017 | dominio | combine con más de cinco flujos obligó a usar Array<Any?> y casts sin comprobar | Agrupa flujos en un combine anidado con una clase privada | nada | 1 |
| A-018 | dominio | Un mensaje interno en inglés de un require llegó a la pantalla | El ViewModel traduce la causa a un recurso; nunca muestra exception.message | nada | 1 |
| A-019 | pantalla | Un resultado asíncrono llegó tarde y borró lo que el usuario ya había escrito en el campo | Cancela la precarga pendiente en cuanto el usuario edita el campo | nada | 1 |
| A-020 | entorno | Una ruta relativa falló porque el directorio de trabajo había cambiado entre llamadas | Usa rutas absolutas o un cd absoluto al principio de cada llamada | nada | 1 |
| A-021 | entorno | Leer los workflows del método, sus pasos y su justificación costó más que el código de la historia | No leas .ceiba-metodo/ para crear o implementar: sigue tension-flujo | nada | 1 |
