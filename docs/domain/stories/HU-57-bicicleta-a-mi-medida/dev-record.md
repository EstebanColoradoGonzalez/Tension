## Dev Agent Record — Dev-Rápido

### Debug Log

| # | Tipo | Descripción | Resolución |
|---|------|-------------|------------|
| 1 | Entorno | `JAVA_HOME` apunta a un JDK 1.7 y Gradle no arranca | JDK 17 solo en los comandos de esta sesión; la configuración del equipo no se tocó |
| 2 | Entorno | El emulador falló dos veces al arrancar (WHPX y render) | Arranque en frío con SwiftShader |
| 3 | Entorno | El emulador tenía una base de la app del 2026-09-30 | Pruebas en modo de solo lectura: esa base no se tocó |
| 4 | Preexistente | Las cuatro instrumentadas que ya fallaban según HU-55 y HU-56 siguen fallando: una de `CargaRealPesoCorporalTest`, dos de `EntrenarSinDescargasTest` y una de `ProgresarSumandoRepeticionesTest` | Sin tocar: fuera de alcance |
| 5 | Defecto previo | La hoja de asignar del plan no recibía los implementos, así que ningún ejercicio de pesas se podía confirmar | Corregido (QA-14), con prueba |

### Completion Notes

- ⚡ Dev-Rápido: cada rutina admite un tiempo propio de bicicleta de 5 a 60 min, la bicicleta se puede asignar a cualquier rutina o añadir solo a la sesión de hoy, y se puede retirar.
- 🧪 Cobertura QA: 17/18; pendientes: "QA-17 (Media): cuenta de una hora con el teléfono bloqueado, pide un dispositivo real; sí se prueban el 60:00 inicial y el registro de 60 de 60"
- Verificación final: compilación y lint sin errores, 1256 unitarias en verde. Instrumentadas en emulador API 35: 161 ejecutadas, 4 fallos preexistentes (Debug Log #4) y 2 omitidas por diseño; las 17 nuevas pasan.
- Recorrido en el emulador: editar el tiempo, retirar, volver a asignar, añadir solo hoy, y Quitar (también bloqueado con la cuenta en marcha). Al asignar un ejercicio de pesas, el formulario ya ofrece sus implementos; la confirmación no se tocó en pantalla y la cubren las pruebas.
- El esquema pasa a 33 sin migración (ADR-019): hay que reinstalar, y los respaldos de formato 21 (HU-56) se rechazan (CA-57.16).
- Medición COSMIC/PNF: pendiente, porque el proyecto no tiene Measurement Strategy aprobada.

**Qué hace distinto el sistema**

- El tiempo propio se guarda aparte de los tiempos por etapa y manda sobre ellos; borrarlo devuelve el automático.
- Con tiempo propio, la sesión no ofrece intervalos, y su aviso no aparece si el plan no los ofrece.
- Una bicicleta asignada por el ejecutante empieza con 15 min propios en Zona 2 y no tiene tiempo automático.
- La añadida solo hoy es una marca en la sesión: no cambia el plan ni suma para el aumento.
- La bicicleta sigue fuera de las tablas de pesas, así que no altera ninguna estadística.

### File List

| Acción | Archivo | Descripción |
|--------|---------|-------------|
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/dao/CardioDao.kt` | Tiempo propio, bicicletas disponibles, asignar, retirar y quitar; el conteo excluye las de solo hoy |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/database/Migrations.kt` | Constancia del esquema 33 (KDoc) |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/database/TensionDatabase.kt` | Versión 33 |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/entity/PlanCardioEntity.kt` | Tiempo propio; el automático acepta nulo |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/entity/SessionCardioEntity.kt` | Marca de «solo hoy» |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/repository/BackupRepositoryImpl.kt` | Formato 22 y rechazo del 21 |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/repository/CardioRepositoryImpl.kt` | Editar, asignar, añadir y retirar la bicicleta |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/repository/SessionRepositoryImpl.kt` | La sesión copia el tiempo propio |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/model/AddableExercise.kt` | Marca de cardio |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/model/MovementCategory.kt` | KDoc |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/model/PlanCardio.kt` | De quién es el tiempo |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/model/SessionCardio.kt` | Cuándo se puede quitar |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/repository/CardioRepository.kt` | Contrato |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/rules/CardioStageRule.kt` | El tiempo propio manda sobre la etapa |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/rules/MovementCategoryRule.kt` | El cardio cierra cualquier rutina |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/session/GetAddableExercisesUseCase.kt` | Ofrece la bicicleta al final |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/catalog/PlanVersionDetailScreen.kt` | Menú, diálogo de tiempo, retiro y hoja de asignar |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/catalog/PlanVersionDetailUiState.kt` | Estado del diálogo y eventos |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/catalog/PlanVersionDetailViewModel.kt` | Acciones de la bicicleta; vuelve a permitir asignar pesas |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/components/CardioCards.kt` | Nota y menú de la tarjeta |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/components/CardioLabel.kt` | Textos del tiempo y del bloqueo |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/session/ActiveSessionScreen.kt` | «Solo hoy» y Quitar |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/session/ActiveSessionUiState.kt` | Oferta de bicicleta y eventos |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/session/ActiveSessionViewModel.kt` | Añadir y quitar la bicicleta |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/session/components/AddExerciseSheet.kt` | Bicicleta con etiqueta Cardio |
| Modificado | `Tension/app/src/main/res/values/strings.xml` | Textos |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/data/repository/BackupRepositoryImplTest.kt` | Pruebas |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/rules/CardioStageRuleTest.kt` | Pruebas |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/rules/MovementCategoryRuleTest.kt` | Pruebas |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/usecase/session/GetAddableExercisesUseCaseTest.kt` | Pruebas |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/ui/cardio/CardioCountdownViewModelTest.kt` | Pruebas |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/ui/components/CardioLabelTest.kt` | Pruebas |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/ui/session/ActiveSessionViewModelTest.kt` | Pruebas |
| Modificado | `docs/architecture/architecture_blueprint.md` | Documentación al día |
| Modificado | `docs/architecture/domain_and_state_model.md` | Documentación al día |
| Modificado | `docs/architecture/interfaces_contract.md` | Documentación al día |
| Creado | `Tension/app/schemas/com.estebancoloradogonzalez.tension.data.local.database.TensionDatabase/33.json` | Esquema exportado (generado) |
| Creado | `Tension/app/src/androidTest/java/com/estebancoloradogonzalez/tension/BicycleMyWayTest.kt` | Pruebas |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/model/CardioExercise.kt` | Bicicleta que se puede asignar o añadir |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/model/CardioTimes.kt` | Tiempos automáticos y propio |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/rules/CustomCardioTimeRule.kt` | Regla de 5 a 60 min en pasos de 5 |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/cardio/AddCardioToSessionUseCase.kt` | Caso de uso nuevo |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/cardio/AssignCardioToRoutineUseCase.kt` | Caso de uso nuevo |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/cardio/GetAssignableCardioUseCase.kt` | Caso de uso nuevo |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/cardio/RemoveCardioFromRoutineUseCase.kt` | Caso de uso nuevo |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/cardio/RemoveCardioFromSessionUseCase.kt` | Caso de uso nuevo |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/cardio/ResetCardioTimeUseCase.kt` | Caso de uso nuevo |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/cardio/SetCustomCardioTimeUseCase.kt` | Caso de uso nuevo |
| Creado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/rules/CustomCardioTimeRuleTest.kt` | Pruebas |
| Creado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/usecase/cardio/CustomizeCardioUseCasesTest.kt` | Pruebas |
| Creado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/ui/catalog/PlanVersionDetailViewModelTest.kt` | Pruebas |

### Revisión del diff

Herramienta: propia + revisor de estándares independiente

| # | Categoría | Hallazgo | Archivo | Resultado |
|---|-----------|----------|---------|-----------|
| 1 | estandares | El repositorio lanza en vez de devolver `Result` | `CardioRepositoryImpl.kt` | — No aplicado: el plan aprobado mantiene el contrato de `CardioRepository`, como en HU-55 y HU-56. Los ViewModels capturan y avisan |
| 2 | estandares | Valida con `require` en vez de devolver `Result` | `SetCustomCardioTimeUseCase.kt` | — No aplicado: el plan aprobado mantiene el contrato de `CardioRepository`, como en HU-55 y HU-56. Los ViewModels capturan y avisan |
| 3 | estandares | Valida con `require` en vez de devolver `Result` | `AddCardioToSessionUseCase.kt` | — No aplicado: el plan aprobado mantiene el contrato de `CardioRepository`, como en HU-55 y HU-56. Los ViewModels capturan y avisan |
| 4 | estandares | Valida con `require` en vez de devolver `Result` | `AssignCardioToRoutineUseCase.kt` | — No aplicado: el plan aprobado mantiene el contrato de `CardioRepository`, como en HU-55 y HU-56. Los ViewModels capturan y avisan |
| 5 | estandares | Devuelve `Unit` y deja pasar la excepción | `RemoveCardioFromRoutineUseCase.kt` | — No aplicado: el plan aprobado mantiene el contrato de `CardioRepository`, como en HU-55 y HU-56. Los ViewModels capturan y avisan |
| 6 | estandares | Devuelve `Unit` y deja pasar la excepción | `RemoveCardioFromSessionUseCase.kt` | — No aplicado: el plan aprobado mantiene el contrato de `CardioRepository`, como en HU-55 y HU-56. Los ViewModels capturan y avisan |
| 7 | estandares | Devuelve `Unit` y deja pasar la excepción | `ResetCardioTimeUseCase.kt` | — No aplicado: el plan aprobado mantiene el contrato de `CardioRepository`, como en HU-55 y HU-56. Los ViewModels capturan y avisan |
| 8 | estandares | Línea de más de 120 caracteres | `CardioDao.kt` | ✅ Aplicado |
| 9 | estandares | Línea de más de 120 caracteres | `CardioCards.kt` | ✅ Aplicado |
| 10 | estandares | Dos líneas en blanco seguidas | `BicycleMyWayTest.kt` | ✅ Aplicado |
| 11 | estandares | Comentario mezcla español e inglés | `GetAddableExercisesUseCase.kt` | ✅ Aplicado |
| 12 | estandares | Comentario mezcla español e inglés | `AddExerciseSheet.kt` | ✅ Aplicado |
| 13 | duplicacion | La misma consulta de bicicletas escrita dos veces | `CardioDao.kt` | ✅ Aplicado |

Revisar primero: TensionDatabase.kt, PlanCardioEntity.kt y SessionCardioEntity.kt (esquema de datos) · BackupRepositoryImpl.kt (formato del respaldo) · CardioRepositoryImpl.kt (hallazgo #1 sin aplicar) · los seis casos de uso de los hallazgos #2 a #7 (sin aplicar)

### Métricas Dev-Rápido

- Tiempo sesión IA: 33 min
- Tareas manuales DoD: 0 min
- Tiempo total: 33 min
