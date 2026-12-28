---
name: tension-docs
description: "Mapa de la documentación de Tension y convenciones de sus historias. Úsalo antes de buscar, leer, crear o actualizar documentación del proyecto: historias (HU-NN), criterios (CA-NN.NN), mapa de historias, requisitos (RF-NN, RNF-NN), arquitectura, contrato de interfaces (G1-T1), modelo de dominio, ADR o estándares. Para crear, planear o implementar una historia, usa además el skill tension-flujo."
---

# Documentación de Tension

## Dónde está cada cosa

Todo está en `docs/`. **Los tres primeros de arquitectura son muy largos: búscalos con Grep y lee solo la sección.**

| Documento | Responde a | Cómo buscar |
|---|---|---|
| `architecture/interfaces_contract.md` (157 KB) | Qué hace cada acción de cada pantalla, errores y textos | `` `G1-T1` ``: flujo, pantalla y acción. A onboarding, B inicio, C perfil, D catálogo y plan, E sesión, F historial, G métricas, H alertas, J ajustes y respaldo, N árbol |
| `architecture/architecture_blueprint.md` (116 KB) | Componentes, trazabilidad y decisiones | `ADR-019`, nombre de la clase |
| `architecture/domain_and_state_model.md` (115 KB) | Tablas, columnas, relaciones, enumeraciones, estados (§5) y datos semilla (§6) | `model session {`, nombre de la columna |
| `architecture/coding-standards.md` (20 KB) | Nombres, formato, arquitectura, pruebas y aspecto visual | Número de sección |
| `domain/definition/requirements_specification.md` | Qué debe hacer | `[RF-45]`, `[RNF-31]`; las historias los citan sin guion |
| `domain/definition/system_definition_document.md` | Por qué existe, límites y reglas del negocio | Concepto |
| `domain/stories/story_mapping_index.md` | Épicas, índice de historias (§2) y releases | `HU-NN`, `EPIC-NN` |
| `domain/stories/HU-NN-slug/` | El detalle de una historia | Ver abajo |

El Método Ceiba espera `docs/architecture/index.md`, que no existe: usa esta tabla. `README.md` está desactualizado (enlaza documentos que ya no existen): no lo uses como fuente.

**Si dos documentos se contradicen**, manda la historia implementada más reciente y después el código. Las decisiones del PO están en su `refinamiento.md` y su `dev-record.md`. Si no está resuelto ahí, señálalo; no elijas en silencio.

## Cómo se organiza una historia

| Archivo | Contenido | Se escribe al |
|---|---|---|
| `index.md` | Estado y fases. **Fuente de verdad del estado** | Crear y cerrar, con los scripts |
| `historia.md` | Narrativa, criterios `CA-NN.NN`, reglas, interfaz y alcance | Crear |
| `NN.preview.txt` | Boceto ASCII | Crear |
| `qa.md` | Casos `QA-NN` (desde HU-46) | Crear |
| `especificacion.md` | Indicaciones técnicas del usuario. Si solo tiene el texto de ayuda, ignóralo | Crear |
| `refinamiento.md` | Plan, decisiones y tareas | Desarrollar |
| `dev-record.md` | Qué se construyó, "Qué hace distinto el sistema", archivos y hallazgos | Desarrollar |
| `cambios.md` | Registro cronológico | Siempre |

**Estados:** `Borrador (PO)` → `Lista para Revisión` (implementada) → `Completado` (lo decide el usuario).

Las historias hasta HU-58 traen campos y secciones de medición, tablero y tiempos, y las hasta HU-26 un `analisis-arq.md`. Ya no se usan: ignóralos y no los copies.

El índice del mapa puede ir por detrás de las historias: `historia.py listar` muestra las diferencias. `cerrar.py` solo cambia la fila del índice: las releases (§4), los totales (§9) y la cobertura (§10) se actualizan cuando el usuario da por cerrado un grupo de historias (al día hasta HU-58).

## Qué actualizar al implementar

| Si cambia | Documento |
|---|---|
| Una tabla, columna, enumeración, dato semilla o la versión del esquema | `domain_and_state_model.md` |
| Una acción, un texto, un error o el formato del respaldo | `interfaces_contract.md` |
| Una regla, caso de uso o componente nuevo, o una decisión de arquitectura | `architecture_blueprint.md` (nota de la historia o ADR nuevo) |

El estado y `cambios.md` los actualiza `cerrar.py`.
