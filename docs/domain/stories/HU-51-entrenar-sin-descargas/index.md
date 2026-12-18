---
story_number: 51
title: "Entrenar sin descargas impuestas"
slug: "entrenar-sin-descargas"
estado: "Lista para Revisión"
autor: "esteban.colorado"
fecha_creacion: "2026-12-17"
es_resultado_slicing: true
historia_origen: 'HU-51 — Progresión sin descarga, alertas sin disparos injustificados y catálogo de máquinas específicas (versión previa a la partición, 25 CAs)'
historias_hermanas: ['HU-52', 'HU-53', 'HU-54']
orden_implementacion: '1 de 4 — no depende de ninguna hermana. Debe implementarse antes de HU-53 y HU-54: el detector de descarga lee la Regresión que HU-53 elimina y la precarga al 60% contradice las reglas de HU-54.'
slicing_justificacion: 'Score INVEST 5/6 de la historia original (falla Small: 25 CAs, cuatro frentes, ~78 archivos de producción afectados por la descarga). Complejidad Alta en 4 de 5 dimensiones. Corte vertical que retira por completo la gestión de descarga —detección, activación, cálculos 60%/90%, estado, versiones congeladas, bloqueos del plan y de días, pantallas, datos y respaldo— dejando el resto del motor y de las alertas como hoy. Estado intermedio consistente y valor propio: El Ejecutante deja de perder carga y recupera la edición del plan.'
tracker_tool: ninguna
tracker_key:
tracker_status: "ninguna"
sprint: ""
cosmic_cfp:
cosmic_classification:
cosmic_confidence:
cosmic_status: "Pendiente"
cosmic_measured_at:
cosmic_source_hash:
cosmic_strategy_version:
cosmic_policy_version:
cosmic_engine_version:
cosmic_result_hash:
cosmic_complexity_ref:
cosmic_vigencia: "SIN_MEDICION"
pnf_total:
pnf_by_dimension:
pnf_status: "Pendiente"
pnf_measured_at:
pnf_source_hash:
pnf_rulebook_version:
pnf_engine_version:
pnf_result_hash:
pnf_vigencia: "SIN_MEDICION"
verificacion_status: "Pendiente"
verificacion_at:
pnf_cosmic_ref:
criticidad:
criticidad_senales:
tipo_trabajo:
criticidad_estado:
criticidad_rulebook_version:
medicion_attempt_status:
medicion_attempt_at:
medicion_attempt_reason:
normalization_contract_hash:
dev_ia_session_minutes: 35
dev_manual_minutes: 0
dev_total_minutes: 35
dev_responsable: "esteban.colorado"
dev_closed_at: "2026-12-18 00:49"
---

# Historia #51: Entrenar sin descargas impuestas

## Fases del Ciclo de Vida

| Fase | Estado | Fecha | Responsable |
|------|--------|-------|-------------|
| Creación HU | ✅ Completada | 2026-12-17 | esteban.colorado (PO) |
| Medición COSMIC | ⏳ Pendiente | | PO/Analista |
| Medición PNF | ⏳ Pendiente | | Developer |
| Verificación cruzada | ⏳ Pendiente | | Developer |
| Análisis Arquitectónico | ⏳ Pendiente | | Arquitecto |
| Refinamiento Técnico | ✅ Completada | 2026-12-17 | esteban.colorado |
| Estimación | ⏳ Pendiente | | Developer |
| Desarrollo | ✅ Completada (Dev-Rápido) | 2026-12-18 | esteban.colorado |
| Revisión | ⏳ Pendiente | | |

## Archivos de esta Historia

| Archivo | Contenido | Workflow |
|---------|-----------|----------|
| `historia.md` | Narrativa, ACs, info recopilada, UI detail | crear-historia-usuario |
| `qa.md` | Casos de prueba y datos de prueba | crear-historia-usuario |
| `especificacion.md` | Consideraciones técnicas extra para el desarrollador (opcional) | crear-historia-usuario |
| `medicion-cosmic.md` | Tamaño funcional (CFP COSMIC) | medir-historia-cosmic |
| `medicion-pnf.md` | Tamaño no funcional (PNF, incl. PNF-5 Mantenibilidad) | medir-historia-pnf |
| `verificacion.json` | Verificación cruzada CFP↔PNF (anti-doble-conteo) | medir-historia |
| `analisis-arq.md` | Decisiones arquitectónicas | analizar-disenar |
| `refinamiento.md` | Tareas de implementación | refinamiento-tecnico |
| `estimacion.md` | Tabla de estimación por seniority | estimar-historia-usuario |
| `dev-record.md` | Progreso desarrollo, file list | dev-rapido |
| `cambios.md` | Registro cronológico de cambios | todos |

## Métricas de Tiempo

| Fase        | Inicio                    | Fin |
| ----------- | ------------------------- | --- |
| Creación HU | 2026-12-17 21:17 | 2026-12-17 22:36 |
| Desarrollo | 2026-12-17 22:40 | 2026-12-18 00:49 |

---

> **Método Ceiba IDE** | Usuario: esteban.colorado | Fecha: 2026-12-17
