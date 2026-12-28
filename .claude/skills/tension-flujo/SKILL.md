---
name: tension-flujo
description: "Flujo corto de Tension para crear, planear e implementar historias de usuario (HU-NN). Úsalo siempre que se pida crear, escribir, refinar, planear, desarrollar o implementar una historia, también si se pide con el Método Ceiba (dev-rapido, /ceiba-dev-rapido, /ceiba-crear-historia, /metodo-ceiba-developer, /metodo-ceiba-po, escribir-historia). Reemplaza los workflows crear-historia-usuario y dev-rapido, y omite siempre medición COSMIC/PNF, estimación, tablero, sprint y registro de tiempos."
---

# Flujo de historias de Tension

Este flujo **reemplaza** a los workflows `crear-historia-usuario` y `dev-rapido` del Método Ceiba. Es una decisión del usuario y prevalece sobre la regla del método de no omitir pasos.

| Se pide | Lee y sigue |
|---|---|
| Crear o escribir una historia | `crear.md`, en esta carpeta |
| Planear o implementar una historia (`dev-rapido HU-NN`) | `implementar.md`, en esta carpeta |

Lee solo el archivo de la fase pedida. Si se activó un agente del método (PO, Developer), conserva su persona y su menú, pero ejecuta este flujo.

**No leas `.ceiba-metodo/`:** los workflows que reemplaza este skill suman más de 270 KB, y lo necesario ya está aquí. Tampoco lo edites: una actualización del método borraría los cambios. Para cualquier otra opción del menú (documentar, diagnosticar un error, estándares), usa el workflow del método, sin las partes que se omiten.

## Qué se omite siempre

No lo ejecutes, no lo preguntes y no lo anotes como pendiente en ningún documento ni en el resumen final.

| Se omite | Incluye |
|---|---|
| Medición | COSMIC, PNF, criticidad, verificación cruzada, Measurement Strategy, `docs/cosmic/`, `.medicion/`, `estado-medicion-cli`, agentes `ceiba-medidor` y `ceiba-rama-*` |
| Estimación | `estimar-historia`, pivotes DoD |
| Tablero y sprint | `verificar-tracker`, `enlazar-pendientes`, campos `tracker_*` y `sprint` |
| Tiempos | `register-event`, "Métricas de Tiempo", "¿Minutos para tareas manuales?", campos `dev_*` |
| Fases sin uso | Análisis arquitectónico, estimación y revisión como filas del `index.md` |

Si el usuario pide una de estas cosas de forma expresa, hazla con el workflow del método.

Las historias hasta HU-58 conservan sus campos y secciones de medición: no los completes, no los limpies y no los copies.

## Qué no se recorta

- La aprobación del usuario: el alcance de la historia y el plan, antes de escribir código.
- La revisión independiente del código contra los estándares.
- Una prueba por cada regla y criterio, `verificar.py completo` en verde y la suite instrumentada.
- Decir con claridad lo que quedó sin probar.
- La documentación que cambia con la historia.

## Reglas comunes

- **Una fase por pedido.** Aprobar una historia no es pedir su código. No ofrezcas la fase siguiente ni otra historia.
- Lo mecánico lo hacen los scripts de `tension-herramientas`. No repitas a mano lo que hace uno.
- Agrupa las preguntas en una sola ronda, cada una con tu recomendación. No preguntes lo que responden los documentos o el código.
- Escribe en los archivos y no repitas su contenido en el chat.
- Si el trabajo revela algo que afecta a otra historia, anótalo en la actual y dilo en una línea.
- No hagas commit ni push si no se pide. Los commits usan `feat: HU-NN Implementation` y `feat: HU-NN definition`; `contexto.py` los busca por ese texto.
