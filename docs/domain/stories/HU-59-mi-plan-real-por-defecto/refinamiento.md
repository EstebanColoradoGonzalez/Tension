## Refinamiento Técnico — Historia #59: Mi plan real por defecto

**Autor**: esteban.colorado | **Fecha**: 2027-01-01

### Contexto

**Función análoga:** HU-52 (máquinas reales), el último cambio de datos sobre `EquipmentCatalog`, `ExerciseCatalog` y `DefaultPlan`. HU-58, la última implementada, no se parece.

**Hallazgos que deciden el diseño:**

- **Es un cambio de datos semilla.** Fuera de `seed/`, el código principal no usa los ids de `EquipmentCatalog`, solo los lee de la base. Mover los ids desde "Barra" no exige tocar nada más (CA-59.03).
- **El peso de la cuerda se pide sin cambios.** `ExternalLoadRule` solo trata aparte "Peso Corporal", "Peso Añadido" y los ejercicios de peso corporal (CA-59.03).
- **La separación de historiales ya existe.** Clasificación, peso precargado, racha, estancamiento y 1RM se leen por par ejercicio–implemento (HU-40). Falta probarlo con el Pull-Over (CA-59.05).
- **El historial común de dos días ya existe.** Se busca por ejercicio e implemento, no por rutina, y `HypertrophyRangeRule.readSession` solo compara las posiciones que ambas sesiones tienen (CA-59.07).
- **La sugerencia del plan gana a la última usada** al abrir el registro, así que el martes siempre nace en "Polea con Cuerda" (CA-59.04).
- **El esquema no cambia.** No suben la versión de la base ni la del respaldo.

### ⚠️ Decisiones para validar con el PO

1. **Orden del selector al registrar.** El boceto pone "Mancuerna" primero, pero la aplicación lista los implementos en el orden del catálogo: Máquina de Pull-Over, Polea, Polea con Cuerda, Barra, Mancuerna. **Propuesta:** conservar ese orden; cambiarlo afectaría a todos los ejercicios. "Polea con Cuerda" queda tras "Polea" en ambos casos.
2. **Respaldos anteriores.** Un respaldo hecho antes de esta historia se sigue aceptando, pero restaura también el catálogo y el plan antiguos: sin cuerda y con 35 asignaciones. **Propuesta:** no rechazarlo, como en HU-52, porque no le falta ningún dato. Para estrenar el plan nuevo hay que reinstalar y no restaurar.

### Reutilización

| Componente | Decisión | Motivo |
|---|---|---|
| `EquipmentCatalog`, `ExerciseCatalog`, `DefaultPlan` | Modificar | Únicas fuentes de los datos |
| Seeders, DAO, `SessionRepositoryImpl`, reglas y pantallas | Sin cambios | Ya leen los datos y separan por par |
| `DefaultPlanTest`, `ExerciseCatalogTest`, `CatalogoSembradoTest` | Modificar | Contienen las tablas de aceptación |
| `ProgresionPorEquipamientoTest` | Imitar | Mismo montaje, fijado a Elevación Lateral |

### Estándares aplicables

- §2.1: KDoc y comentarios en inglés; los datos semilla, en español. Parte del KDoc de `seed/` está en español: solo se cambia lo que toca la historia.
- §4.7: los datos semilla son código Kotlin y se cargan en `onCreate`.
- §5.2 y §5.3: Given / When / Then; en `androidTest`, nombres en snake case.

### Tareas

- [x] **T1: implemento "Polea con Cuerda"** — `EquipmentCatalog.kt`: id 22, tras "Polea"; los siguientes suben uno (35 tipos). KDoc con la excepción de RN-1 (cubre: QA-02)
- [x] **T2: opción del Pull-Over** — `ExerciseCatalog.kt`: cuerda tras "Polea", solo en el id 29 (103 relaciones) (cubre: QA-02, QA-04)
- [x] **T3: plan por defecto** — `DefaultPlan.kt`: curl en el puesto 5 de la Rutina 3, extensión en el 5 de la Rutina 6, pantorrilla al 6 y cuerda en el Pull-Over (37 asignaciones) (cubre: QA-01, QA-04)
- [x] **T4: pruebas unitarias** — `DefaultPlanTest.kt`, `ExerciseCatalogTest.kt`: tablas y conteos nuevos, cuerda exclusiva del Pull-Over, y retirar las aserciones que la historia contradice (cubre: QA-01, QA-02, QA-04)
- [x] **T5: prueba del sembrado** — `CatalogoSembradoTest.kt` y `BicycleAfterWeightsTest.kt`: 35 tipos y 37 asignaciones en la base (cubre: QA-01, QA-04)
- [x] **T6: prueba instrumentada nueva** — `MyRealDefaultPlanTest.kt`: preselección y registro con cuerda, historiales separados con su 1RM y su peso precargado, un solo historial para miércoles y sábado, y edición del plan (cubre: QA-02, QA-03, QA-05, QA-06)
- [x] **T7: documentos** — `domain_and_state_model.md` (implementos, opciones, plan), `architecture_blueprint.md`, `interfaces_contract.md` y `requirements_specification.md`: conteos, Pull-Over y excepción de los agarres (cubre: CA-59.06)
- [x] **T8: recorrido en el emulador** — Rutinas 3 y 6 en el plan y en el preview, registro del Pull-Over y formulario de crear ejercicio (cubre: QA-01, QA-02)

### No automatizable

- Ningún caso queda sin prueba. El aspecto de las pantallas (nombres largos, orden visible y cardio al final) se comprueba con capturas en T8.
