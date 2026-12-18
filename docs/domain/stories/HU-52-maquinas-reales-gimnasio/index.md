---
story_number: 52
title: "Las máquinas reales de mi gimnasio"
slug: "maquinas-reales-gimnasio"
estado: "Lista para Revisión"
autor: "esteban.colorado"
fecha_creacion: "2026-12-17"
es_resultado_slicing: true
historia_origen: 'HU-51 — Progresión sin descarga, alertas sin disparos injustificados y catálogo de máquinas específicas (versión previa a la partición, 25 CAs)'
historias_hermanas: ['HU-51', 'HU-53', 'HU-54']
orden_implementacion: '2 de 4 — independiente de las hermanas; paralelizable. Se recomienda hacerla segunda para validar HU-53 y HU-54 con máquinas específicas.'
slicing_justificacion: 'Score INVEST 5/6 de la historia original. Corte vertical de catálogo y capacidad nueva: reemplaza el implemento genérico Máquina por 19 máquinas específicas (33 implementos), renombra Remo Unilateral Polea Baja a Remo Gironda Unilateral, actualiza los sugeridos del plan y permite crear implementos desde el formulario de ejercicio —red de seguridad necesaria sin el comodín (decisión del PO)—. No toca el motor de decisión.'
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
dev_ia_session_minutes: 31
dev_manual_minutes: 0
dev_total_minutes: 31
dev_responsable: "esteban.colorado"
dev_closed_at: "2026-12-18 01:25"
---

# Historia #52: Las máquinas reales de mi gimnasio

## Fases del Ciclo de Vida

| Fase | Estado | Fecha | Responsable |
|------|--------|-------|-------------|
| Creación HU | ✅ Completada | 2026-12-17 | esteban.colorado (PO) |
| Medición COSMIC | ⏳ Pendiente | | PO/Analista |
| Medición PNF | ⏳ Pendiente | | Developer |
| Verificación cruzada | ⏳ Pendiente | | Developer |
| Análisis Arquitectónico | ⏳ Pendiente | | Arquitecto |
| Refinamiento Técnico | ✅ Completada | 2026-12-18 | esteban.colorado |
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
| Desarrollo | 2026-12-18 00:54 | 2026-12-18 01:25 |

---

> **Método Ceiba IDE** | Usuario: esteban.colorado | Fecha: 2026-12-17
