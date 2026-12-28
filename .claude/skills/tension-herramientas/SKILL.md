---
name: tension-herramientas
description: Scripts de Tension para los pasos mecánicos - reunir el contexto de una historia, crearla y validarla, revisar estándares, compilar, probar, lint, emulador, pruebas instrumentadas, recorrer pantallas, crear el dev-record y cerrar la historia. Úsalo siempre que haya que compilar, ejecutar pruebas o usar el emulador, en lugar de llamar a Gradle o adb a mano, y al crear, planear, implementar o cerrar una historia HU-NN.
---

# Herramientas de Tension

Ejecútalas desde la raíz del repositorio. Solo necesitan Python 3.10 o posterior.

```bash
python .claude/skills/tension-herramientas/scripts/<script>.py
```

| Momento | Comando | Qué hace |
|---|---|---|
| Crear | `historia.py listar` | Historias sin completar y diferencias entre su `index.md` y el mapa |
| Crear | `historia.py nueva "Título" [--epica …] [--origen …]` | Número siguiente, carpeta con las plantillas y fila en el mapa |
| Crear | `historia.py validar HU-NN` / `aprobar HU-NN` | Huecos, numeración de criterios, criterios y reglas sin caso de prueba / anota la aprobación |
| Entender | `contexto.py HU-NN [--analoga HU-NN]` | Estado y archivos de la historia, y los de la última implementada |
| Entender | `contexto.py HU-NN --lote 1` | El código de la análoga en lotes que caben en una llamada. De los archivos muy largos, solo lo que cambió |
| Planear y programar | `revisar.py [HU-NN] [--arreglar]` | Estándares que Gradle no ve, en segundos: longitud, imports, idioma de comentarios, nombres y fases de pruebas, capas, textos fuera de `strings.xml`, esquema y respaldo, y casos de QA que faltan en el plan. `--arreglar` ordena los imports y las líneas en blanco |
| Programar | `verificar.py [ClaseTest …]` | Pruebas unitarias, todas o solo esas, y compila las instrumentadas |
| Verificar | `verificar.py completo` | Unitarias, lint y los dos APK. Deja constancia del código exacto que verificó |
| Verificar | `emulador.py encender` | Libera Gradle, arranca el emulador, instala los APK y registra un perfil. Con `--esperar 30` aguarda hasta 30 minutos a que otra sesión libere memoria |
| Verificar | `emulador.py instrumentadas [ClaseTest …]` | Pruebas instrumentadas; separa los fallos ya conocidos |
| Verificar | `emulador.py recorrer guion.py` | Recorre los casos de un guion, con datos recién sembrados, y guarda capturas |
| Verificar | `emulador.py apagar` | Apaga solo lo que inició el script |
| Cerrar | `registro.py HU-NN` | Crea `dev-record.md` con archivos, cifras y cambio de esquema. Completa cada `<<…>>` |
| Cerrar | `cerrar.py HU-NN --nota "…" [--simular]` | Actualiza `index.md`, `cambios.md` y el mapa |

## Reglas

- **Confía en el resultado:** el código de salida es 0 solo si todo pasó. No repitas Gradle a mano, no filtres la salida ni releas el registro completo; si el resumen no basta, busca en el registro que indica.
- **Lanza en segundo plano `verificar.py` e `instrumentadas`.** Mientras corre `verificar.py`, no edites código: lo detecta y el resultado no vale. Sí puedes escribir documentos.
- **No los ejecutes a la vez.** Gradle y el emulador juntos no caben en la memoria del equipo.
- **Si dice DETENIDO, busca la causa.** No lo repitas ni subas el límite.
- **`cerrar.py` se niega** con tareas sin marcar, huecos o código sin verificar. Resuelve la causa; no edites los archivos a mano para evitarlo.
- **No cierres lo que no iniciaste:** puede haber otra sesión con su propio emulador. Si falta memoria, dilo.
- `KNOWN_FAILURES`, en `emulador.py`, son cuatro pruebas que ya fallaban. No agregues ninguna sin decírselo al usuario.
- Si un script falla por un defecto propio, corrígelo aquí y registra el aprendizaje.

## Guiones del emulador

Los ayudantes están en `scripts/movil.py`: `go` (barra inferior), `tap`, `see`, `scroll_to`, `write`, `back`, `screenshot`, `query`, `texts`, `restart`, `expect`. Cada caso empieza con un perfil registrado y el plan por defecto, más el SQL que se le pase:

```python
from movil import *

@case("QA-10 sin bicicleta registrada")
def _():
    go("Métricas")
    scroll_to("Aún no tienes sesiones de bicicleta")
    screenshot("QA-10")
```

- **No uses `sleep` ni ayudantes propios:** espera con `see` o `wait`. Si falta uno, agrégalo a `movil.py`.
- Las columnas para sembrar están en `Tension/app/schemas/…/N.json`, y `domain_and_state_model.md` las explica.
