## Dev Agent Record — Dev-Rápido

### Debug Log

| # | Tipo | Descripción | Resolución |
|---|------|-------------|------------|
| 1 | Prueba | La instrumentada que compara las cifras con y sin bicicleta esperaba `COMPLETED` sin finalizar los ejercicios | El ayudante de la prueba finaliza cada ejercicio |
| 2 | Prueba | Dos instrumentadas de `CatalogoSembradoTest` exigían zona muscular a todos los ejercicios | Excluyen el cardio, que no tiene zonas por CA-55.09 |
| 3 | Prueba | Dos unitarias nuevas no recibían los eventos del ViewModel | Recolector con `UnconfinedTestDispatcher` |
| 4 | Preexistente | Cuatro instrumentadas fallan, y fallan igual en `HEAD` (a5a4a4b) sin esta HU: una de `CargaRealPesoCorporalTest`, dos de `EntrenarSinDescargasTest` y una de `ProgresarSumandoRepeticionesTest` | Sin tocar: fuera de alcance |

### Completion Notes

- ⚡ Dev-Rápido: bicicleta estática al final de cinco de las seis rutinas, con cuenta regresiva que sigue en segundo plano, registro del tiempo real, resumen, historial y respaldo, sin alterar las estadísticas de pesas.
- 🧪 Cobertura QA: 22/23; pendientes: "QA-07 (Alta): segundo plano con pantalla bloqueada y música, pide un dispositivo real"
- Verificación final: compilación y lint sin errores, 1208 unitarias en verde. Instrumentadas en emulador API 35: 131 ejecutadas, 4 fallos preexistentes (Debug Log #4) y 2 omitidas por diseño; las 12 nuevas pasan.
- Probado a mano en el emulador: iniciar, permiso de notificaciones, servicio en primer plano, salir al inicio, volver desde la notificación, detener y guardar.
- **Sin comprobar en un teléfono:** sonido y vibración al llegar a cero, pantalla bloqueada, música de fondo, apagado y cierre por el sistema (partes físicas de QA-05, QA-07, QA-18, QA-19 y QA-20).
- Límite conocido: si el sistema elimina el servicio, el tiempo se registra al reabrir la app, pero no suena el aviso.
- El esquema pasa a 31 sin migración (ADR-019): hay que reinstalar, y los respaldos de formato 19 se rechazan (CA-55.17).
- Medición COSMIC/PNF: pendiente, porque `strategy` está sin aprobar.

**Qué hace distinto el sistema**

- Al iniciar la sesión se copia la bicicleta del plan a la sesión; cambios posteriores del plan no la afectan.
- La cuenta se guarda como instante de inicio del reloj monótono más el número de arranque del teléfono, y el tiempo restante se calcula al leer.
- Una regla pura decide si la cuenta corre, terminó o se perdió; al terminar se registra el tiempo previsto.
- Cerrar la sesión con la cuenta en marcha pregunta primero; con menos de un minuto no se guarda nada.
- Las métricas, la progresión y la rotación siguen leyendo solo las pesas.

### File List

| Acción | Archivo | Descripción |
|--------|---------|-------------|
| Modificado | `Tension/app/src/androidTest/java/com/estebancoloradogonzalez/tension/AjustarSesionDelDiaTest.kt` | Agrega `cardioDao` a la preparación |
| Modificado | `Tension/app/src/androidTest/java/com/estebancoloradogonzalez/tension/CargaRealPesoCorporalTest.kt` | Agrega `cardioDao` a la preparación |
| Modificado | `Tension/app/src/androidTest/java/com/estebancoloradogonzalez/tension/CatalogoSembradoTest.kt` | 34 equipos; el cardio no exige zonas |
| Modificado | `Tension/app/src/androidTest/java/com/estebancoloradogonzalez/tension/CorrectLastSetTest.kt` | Agrega `cardioDao` a la preparación |
| Modificado | `Tension/app/src/androidTest/java/com/estebancoloradogonzalez/tension/CorrectWeightInTheMomentTest.kt` | Agrega `cardioDao` a la preparación |
| Modificado | `Tension/app/src/androidTest/java/com/estebancoloradogonzalez/tension/EntrenarSinDescargasTest.kt` | Agrega `cardioDao` a la preparación |
| Modificado | `Tension/app/src/androidTest/java/com/estebancoloradogonzalez/tension/MiUnRmEstimadoTest.kt` | Agrega `cardioDao` a la preparación |
| Modificado | `Tension/app/src/androidTest/java/com/estebancoloradogonzalez/tension/ProgresarSumandoRepeticionesTest.kt` | Agrega `cardioDao` a la preparación |
| Modificado | `Tension/app/src/androidTest/java/com/estebancoloradogonzalez/tension/ProgresionPorEquipamientoTest.kt` | Agrega `cardioDao` a la preparación |
| Modificado | `Tension/app/src/androidTest/java/com/estebancoloradogonzalez/tension/ProgresionPorRangoYCategoriaTest.kt` | Agrega `cardioDao` a la preparación |
| Modificado | `Tension/app/src/main/AndroidManifest.xml` | Permisos y servicio en primer plano `specialUse` |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/MainActivity.kt` | Abre la cuenta al tocar la notificación |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/dao/ProfileDao.kt` | Aviso único de notificaciones apagadas |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/database/Migrations.kt` | KDoc de la versión 31 |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/database/TensionDatabase.kt` | Esquema 31: tres tablas de cardio |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/entity/ProfileEntity.kt` | Columna `countdown_notice_shown` |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/seed/DefaultPlan.kt` | Bicicleta de cinco rutinas |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/seed/EquipmentCatalog.kt` | Equipo 34 |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/seed/ExerciseCatalog.kt` | Ejercicio 40 |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/seed/PlanSeeder.kt` | Siembra `plan_cardio` |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/seed/model/SeedExercise.kt` | Modelo de semilla |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/repository/BackupRepositoryImpl.kt` | Formato 20 con las tablas de cardio |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/repository/SessionRepositoryImpl.kt` | Copia la bicicleta al iniciar la sesión |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/di/DatabaseModule.kt` | Provee `CardioDao` |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/di/RepositoryModule.kt` | Enlaza `CardioRepository` |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/model/MovementCategory.kt` | `CARDIO` y lista de fuerza |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/model/SessionDetail.kt` | Modelo del cardio |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/model/SessionSummary.kt` | Modelo del cardio |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/catalog/CreateExerciseUseCase.kt` | Rechaza crear cardio |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/catalog/UpdateExerciseMovementCategoryUseCase.kt` | Rechaza pasar a cardio |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/history/GetSessionDetailUseCase.kt` | Agrega el cardio al historial |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/session/CloseSessionUseCase.kt` | No cierra con la cuenta en marcha |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/session/GetSessionSummaryUseCase.kt` | Agrega el cardio al resumen |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/session/ResolveStaleSessionUseCase.kt` | Espera la cuenta antes de cerrar la sesión vencida |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/catalog/ExerciseDetailScreen.kt` | Muestra la bicicleta |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/catalog/ExerciseDictionaryScreen.kt` | Muestra la bicicleta |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/catalog/PlanVersionDetailScreen.kt` | Muestra la bicicleta |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/catalog/PlanVersionDetailUiState.kt` | Muestra la bicicleta |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/catalog/PlanVersionDetailViewModel.kt` | Muestra la bicicleta |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/catalog/components/MovementCategorySelector.kt` | Muestra la bicicleta |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/components/MovementCategoryLabel.kt` | Tarjeta o texto de la bicicleta |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/history/SessionDetailScreen.kt` | Muestra la bicicleta |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/home/HomeScreen.kt` | Aviso de descarte en «Hoy no entreno» |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/home/HomeUiState.kt` | Aviso de descarte en «Hoy no entreno» |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/home/HomeViewModel.kt` | Aviso de descarte en «Hoy no entreno» |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/navigation/MainViewModel.kt` | Ruta y reanudación de la cuenta |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/navigation/NavigationRoutes.kt` | Ruta y reanudación de la cuenta |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/navigation/TensionNavHost.kt` | Ruta y reanudación de la cuenta |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/preview/SessionPreviewScreen.kt` | Muestra la bicicleta |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/preview/SessionPreviewUiState.kt` | Muestra la bicicleta |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/preview/SessionPreviewViewModel.kt` | Muestra la bicicleta |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/session/ActiveSessionScreen.kt` | Muestra la bicicleta |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/session/ActiveSessionUiState.kt` | Muestra la bicicleta |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/session/ActiveSessionViewModel.kt` | Muestra la bicicleta |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/session/SessionSummaryScreen.kt` | Muestra la bicicleta |
| Modificado | `Tension/app/src/main/res/values/strings.xml` | Textos de la HU |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/data/local/seed/DefaultPlanTest.kt` | Pruebas de la HU |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/data/local/seed/ExerciseCatalogTest.kt` | Pruebas de la HU |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/data/local/seed/SeedAssetsTest.kt` | Pruebas de la HU |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/data/repository/BackupRepositoryImplTest.kt` | Pruebas de la HU |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/usecase/catalog/CreateExerciseUseCaseTest.kt` | Pruebas de la HU |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/usecase/catalog/UpdateExerciseMovementCategoryUseCaseTest.kt` | Pruebas de la HU |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/usecase/history/GetSessionDetailUseCaseTest.kt` | Pruebas de la HU |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/usecase/session/CloseSessionUseCaseTest.kt` | Pruebas de la HU |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/usecase/session/GetSessionSummaryUseCaseTest.kt` | Pruebas de la HU |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/usecase/session/ResolveStaleSessionUseCaseTest.kt` | Pruebas de la HU |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/ui/home/HomeViewModelTest.kt` | Pruebas de la HU |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/ui/session/ActiveSessionViewModelTest.kt` | Pruebas de la HU |
| Modificado | `docs/architecture/architecture_blueprint.md` | ADR-024 y D-18 |
| Modificado | `docs/architecture/domain_and_state_model.md` | Modelo del cardio |
| Modificado | `docs/architecture/interfaces_contract.md` | E1-T5 y formato 20 |
| Creado | `Tension/app/schemas/com.estebancoloradogonzalez.tension.data.local.database.TensionDatabase/31.json` | Esquema Room exportado (generado) |
| Creado | `Tension/app/src/androidTest/java/com/estebancoloradogonzalez/tension/BicycleAfterWeightsTest.kt` | Pruebas de la HU |
| Creado | `Tension/app/src/main/assets/exercises/bicicleta_estatica.png` | Imagen del ejercicio |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/clock/DeviceMonotonicClock.kt` | Reloj monótono del dispositivo |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/dao/CardioDao.kt` | Consultas de cardio |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/entity/CardioCountdownEntity.kt` | Tabla de cardio |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/entity/PlanCardioEntity.kt` | Tabla de cardio |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/entity/SessionCardioEntity.kt` | Tabla de cardio |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/seed/model/SeedCardio.kt` | Modelo de semilla |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/repository/CardioRepositoryImpl.kt` | Inicio, guardado, descarte y liquidación de la cuenta |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/di/ClockModule.kt` | Provee el reloj |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/model/CardioType.kt` | Modelo del cardio |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/model/SessionCardio.kt` | Modelo del cardio |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/repository/CardioRepository.kt` | Contrato o utilidad del cardio |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/rules/CardioCountdownRule.kt` | Regla pura: en marcha, terminada o perdida |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/cardio/ConsumeNotificationsOffNoticeUseCase.kt` | Caso de uso de cardio |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/cardio/GetCardioAtRiskUseCase.kt` | Caso de uso de cardio |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/cardio/GetCardioProgressUseCase.kt` | Caso de uso de cardio |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/cardio/GetPlanCardioUseCase.kt` | Caso de uso de cardio |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/cardio/GetRunningCardioUseCase.kt` | Caso de uso de cardio |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/cardio/SettleCardioUseCase.kt` | Caso de uso de cardio |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/cardio/StartCardioUseCase.kt` | Caso de uso de cardio |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/cardio/StopCardioUseCase.kt` | Caso de uso de cardio |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/util/CardioTimeFormatter.kt` | Contrato o utilidad del cardio |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/util/MonotonicClock.kt` | Contrato o utilidad del cardio |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/cardio/CardioAlertPlayer.kt` | Sonido y vibración al terminar |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/cardio/CardioCountdownLauncher.kt` | Pantalla de la cuenta regresiva |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/cardio/CardioCountdownNotification.kt` | Notificación con el tiempo restante |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/cardio/CardioCountdownScreen.kt` | Pantalla de la cuenta regresiva |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/cardio/CardioCountdownService.kt` | Mantiene la cuenta en segundo plano |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/cardio/CardioCountdownUiState.kt` | Pantalla de la cuenta regresiva |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/cardio/CardioCountdownViewModel.kt` | Pantalla de la cuenta regresiva |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/components/CardioCards.kt` | Tarjeta o texto de la bicicleta |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/components/CardioLabel.kt` | Tarjeta o texto de la bicicleta |
| Creado | `Tension/app/src/main/res/drawable/ic_stat_cardio.xml` | Ícono de la notificación |
| Creado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/rules/CardioCountdownRuleTest.kt` | Pruebas de la HU |
| Creado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/usecase/cardio/GetCardioAtRiskUseCaseTest.kt` | Pruebas de la HU |
| Creado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/usecase/cardio/GetCardioProgressUseCaseTest.kt` | Pruebas de la HU |
| Creado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/usecase/cardio/StopCardioUseCaseTest.kt` | Pruebas de la HU |
| Creado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/util/CardioTimeFormatterTest.kt` | Pruebas de la HU |
| Creado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/ui/cardio/CardioCountdownViewModelTest.kt` | Pruebas de la HU |
| Creado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/ui/components/CardioLabelTest.kt` | Pruebas de la HU |
| Creado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/ui/navigation/MainViewModelTest.kt` | Pruebas de la HU |
| Creado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/ui/preview/SessionPreviewViewModelTest.kt` | Pruebas de la HU |

### Revisión del diff

Herramienta: propia + revisor de estándares independiente — `31.json` es generado y no se revisó línea a línea

| # | Categoría | Hallazgo | Archivo | Resultado |
|---|-----------|----------|---------|-----------|
| 1 | estandares | Filas de 121 columnas | `DefaultPlan.kt` | ✅ Aplicado |
| 2 | estandares | Más de dos parámetros o elementos en una línea | `CardioCountdownRule.kt` | ✅ Aplicado |
| 3 | estandares | Más de dos parámetros o elementos en una línea | `CardioCountdownNotification.kt` | ✅ Aplicado |
| 4 | estandares | Más de dos parámetros o elementos en una línea | `CardioCountdownService.kt` | ✅ Aplicado |
| 5 | estandares | Más de dos parámetros o elementos en una línea | `CardioAlertPlayer.kt` | ✅ Aplicado |
| 6 | estandares | Más de dos parámetros o elementos en una línea | `MovementCategory.kt` | ✅ Aplicado |
| 7 | estandares | Más de dos parámetros o elementos en una línea | `CardioCountdownViewModelTest.kt` | ✅ Aplicado |
| 8 | estandares | Más de dos parámetros o elementos en una línea | `ActiveSessionViewModelTest.kt` | ✅ Aplicado |
| 9 | estandares | Más de dos parámetros o elementos en una línea | `SessionPreviewViewModelTest.kt` | ✅ Aplicado |
| 10 | estandares | Más de dos parámetros o elementos en una línea | `ExerciseCatalogTest.kt` | ✅ Aplicado |
| 11 | estandares | Más de dos parámetros o elementos en una línea | `DefaultPlanTest.kt` | ✅ Aplicado |
| 12 | estandares | Más de dos parámetros o elementos en una línea | `BackupRepositoryImplTest.kt` | ✅ Aplicado |
| 13 | estandares | Clase de prueba nombrada en español | `BicycleAfterWeightsTest.kt` | ✅ Aplicado |
| 14 | estandares | Constante en español | `ExerciseCatalog.kt` | ✅ Aplicado |
| 15 | estandares | Constante en español (las hermanas ya existentes siguen en español) | `EquipmentCatalog.kt` | ✅ Aplicado |
| 16 | estandares | Comentario en español | `strings.xml` | ✅ Aplicado |
| 17 | estandares | Tabla o columnas como literales sin constantes | `CardioCountdownEntity.kt` | ✅ Aplicado |
| 18 | estandares | Tabla o columnas como literales sin constantes | `PlanCardioEntity.kt` | ✅ Aplicado |
| 19 | estandares | Tabla o columnas como literales sin constantes | `SessionCardioEntity.kt` | ✅ Aplicado |
| 20 | estandares | Tabla o columnas como literales sin constantes | `ProfileEntity.kt` | ✅ Aplicado |
| 21 | estandares | Regla de dominio invocada en un Composable | `ActiveSessionScreen.kt` | ✅ Aplicado |
| 22 | estandares | Error de inicio como bandera y no como evento | `CardioCountdownViewModel.kt` | ✅ Aplicado |
| 23 | estandares | Orden de navegar expuesta como `StateFlow` y no como `SharedFlow` | `MainViewModel.kt` | — No aplicado: Discrepancia: al abrir en frío la app desde la notificación aún no hay quien recolecte, y un `SharedFlow` sin repetición perdería el toque |
| 24 | estandares | Funciones `suspend` sin `Dispatchers.IO` | `CardioRepositoryImpl.kt` | ✅ Aplicado |
| 25 | estandares | El repositorio lanza en vez de devolver `Result` | `CardioRepositoryImpl.kt` | — No aplicado: `SessionRepositoryImpl`, su análogo, también propaga; envolver solo este dejaría dos contratos. Los ViewModels capturan |
| 26 | estandares | Validación con `check()` en vez de `Result.Error` | `CloseSessionUseCase.kt` | — No aplicado: El patrón vigente de esas clases es lanzar y que el ViewModel capture; cambiarlo altera su contrato |
| 27 | estandares | Validación con `require()` en vez de `Result.Error` | `CreateExerciseUseCase.kt` | — No aplicado: El patrón vigente de esas clases es lanzar y que el ViewModel capture; cambiarlo altera su contrato |
| 28 | estandares | Validación con `require()` en vez de `Result.Error` | `UpdateExerciseMovementCategoryUseCase.kt` | — No aplicado: El patrón vigente de esas clases es lanzar y que el ViewModel capture; cambiarlo altera su contrato |
| 29 | estandares | Fallo al guardar el tiempo sin capturar | `CardioCountdownViewModel.kt` | ✅ Aplicado |
| 30 | estandares | Errores de la cuenta sin capturar o sin reflejar en el estado | `MainViewModel.kt` | — No aplicado: Parcial: `onCountdownOpened` ya captura. No se muestran en pantalla porque la cuenta se liquida de nuevo donde se lea |
| 31 | estandares | DAO sin `@Singleton` | `DatabaseModule.kt` | ✅ Aplicado |
| 32 | estandares | Padding interno de 12 dp | `CardioCards.kt` | ✅ Aplicado |
| 33 | estandares | Prueba sin separar Given / When / Then | `CardioCountdownRuleTest.kt` | ✅ Aplicado |
| 34 | estandares | Prueba sin separar Given / When / Then | `GetCardioAtRiskUseCaseTest.kt` | ✅ Aplicado |
| 35 | estandares | Prueba sin separar Given / When / Then | `CardioTimeFormatterTest.kt` | ✅ Aplicado |
| 36 | estandares | Prueba sin separar Given / When / Then | `CardioLabelTest.kt` | ✅ Aplicado |
| 37 | estandares | Prueba sin separar Given / When / Then | `CreateExerciseUseCaseTest.kt` | ✅ Aplicado |
| 38 | estandares | Prueba sin separar Given / When / Then | `DefaultPlanTest.kt` | ✅ Aplicado |
| 39 | estandares | Prueba sin separar Given / When / Then | `ExerciseCatalogTest.kt` | ✅ Aplicado |
| 40 | estandares | Prueba sin separar Given / When / Then | `BackupRepositoryImplTest.kt` | ✅ Aplicado |
| 41 | estandares | Prueba sin separar Given / When / Then | `BicycleAfterWeightsTest.kt` | ✅ Aplicado |
| 42 | estandares | Nombre de prueba fuera del formato | `ExerciseCatalogTest.kt` | ✅ Aplicado |

Revisar primero: MainViewModel.kt (hallazgos #23 y #30 sin aplicar) · CardioRepositoryImpl.kt (hallazgo #25 sin aplicar) · CloseSessionUseCase.kt (hallazgo #26 sin aplicar) · CreateExerciseUseCase.kt (hallazgo #27 sin aplicar) · UpdateExerciseMovementCategoryUseCase.kt (hallazgo #28 sin aplicar) · TensionDatabase.kt, PlanCardioEntity.kt, SessionCardioEntity.kt, CardioCountdownEntity.kt y ProfileEntity.kt (esquema de datos) · BackupRepositoryImpl.kt (formato del respaldo)

### Métricas Dev-Rápido

- Tiempo sesión IA: 50 min
- Tareas manuales DoD: 0 min
- Tiempo total: 50 min
