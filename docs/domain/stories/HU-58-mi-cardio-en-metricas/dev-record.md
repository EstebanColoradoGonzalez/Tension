## Dev Agent Record — Dev-Rápido

### Debug Log

| # | Tipo | Descripción | Resolución |
|---|------|-------------|------------|
| 1 | Entorno | `JAVA_HOME` no sirve para Gradle | JDK 17 solo en los comandos de esta sesión |
| 2 | Entorno | Al encender un segundo emulador el equipo se quedó sin memoria y la suite se detuvo sin correr | Un solo emulador, sin Gradle en marcha |
| 3 | Entorno | El servidor adb de Android Studio no respondía y otra sesión usaba el mismo emulador virtual | Servidor adb y puerto propios; lo ajeno no se detuvo |
| 4 | Preexistente | Cuatro instrumentadas siguen fallando, las mismas clases y cantidad que registraron HU-55 a HU-57: una de `CargaRealPesoCorporalTest`, dos de `EntrenarSinDescargasTest` y una de `ProgresarSumandoRepeticionesTest` | Sin tocar: fuera de alcance |

### Completion Notes

- ⚡ Dev-Rápido: Métricas tiene una sección Cardio con los minutos de la semana frente a lo previsto, las sesiones completadas, la etapa y la evolución semanal.
- 🧪 Cobertura QA: 14/14
- Verificación final: compilación y lint sin errores, 1281 unitarias en verde. Instrumentadas en emulador API 35: 179, con 4 fallos preexistentes (Debug Log #4); las 18 nuevas pasan.
- Recorrido en el emulador: una instalación limpia fijó 45 min al abrirse, y se revisaron el estado vacío y la sección con cuatro semanas. Esos datos se cargaron directamente en la base.
- El esquema pasa a 34 sin migración (ADR-019): hay que reinstalar, y los respaldos de formato 22 (HU-57) se rechazan (CA-58.13).
- Medición COSMIC/PNF: pendiente, porque el proyecto no tiene Measurement Strategy aprobada.

**Qué hace distinto el sistema**

- Cada semana guarda lo previsto por rutina. Se fija al abrir la aplicación, a medianoche, al consultar Métricas y antes de cualquier cambio que la afecte.
- Lo realizado no se guarda: se suma de las sesiones cerradas.
- El ajuste por intervalos se calcula al leer: cada sesión cerrada con intervalos cambia un día de su rutina por 17 min.
- La semana de instalación cuenta desde el día de la primera apertura.
- Ninguna consulta de pesas ni de alertas cambia.

### File List

| Acción | Archivo | Descripción |
|--------|---------|-------------|
| Modificado | `Tension/app/src/androidTest/java/com/estebancoloradogonzalez/tension/BicycleAfterWeightsTest.kt` | Pruebas |
| Modificado | `Tension/app/src/androidTest/java/com/estebancoloradogonzalez/tension/BicycleGrowsWithMeTest.kt` | Pruebas |
| Modificado | `Tension/app/src/androidTest/java/com/estebancoloradogonzalez/tension/BicycleMyWayTest.kt` | Pruebas |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/dao/CardioDao.kt` | Días del plan con bicicleta, semanas fijadas y bicicletas realizadas |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/database/Migrations.kt` | Constancia del esquema 34 (KDoc) |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/database/TensionDatabase.kt` | Versión 34 y dos tablas |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/repository/BackupRepositoryImpl.kt` | Formato 23 y rechazo del 22 |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/repository/CardioRepositoryImpl.kt` | Fija la semana antes de cambiar el plan; lecturas para Métricas |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/repository/RoutineRepositoryImpl.kt` | Fija la semana antes de eliminar una rutina o versión |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/repository/SessionRepositoryImpl.kt` | Fija la semana antes de cerrar la sesión |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/repository/WeekDayRepositoryImpl.kt` | Fija la semana antes de cambiar los días |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/repository/CardioRepository.kt` | Contrato |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/components/CardioLabel.kt` | Textos de la etapa y de los minutos |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/metrics/MetricsScreen.kt` | Sección al final del panel |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/metrics/MetricsUiState.kt` | Datos de cardio |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/metrics/MetricsViewModel.kt` | Sigue los cambios de la bicicleta |
| Modificado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/navigation/MainViewModel.kt` | Fija la semana al abrir y a medianoche, antes del cierre automático |
| Modificado | `Tension/app/src/main/res/values/strings.xml` | Textos |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/data/repository/BackupRepositoryImplTest.kt` | Pruebas |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/ui/components/CardioLabelTest.kt` | Pruebas |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/ui/metrics/MetricsViewModelTest.kt` | Pruebas |
| Modificado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/ui/navigation/MainViewModelTest.kt` | Pruebas |
| Modificado | `docs/architecture/architecture_blueprint.md` | Documentación al día |
| Modificado | `docs/architecture/domain_and_state_model.md` | Documentación al día |
| Modificado | `docs/architecture/interfaces_contract.md` | Documentación al día |
| Creado | `Tension/app/schemas/com.estebancoloradogonzalez.tension.data.local.database.TensionDatabase/34.json` | Esquema exportado (generado) |
| Creado | `Tension/app/src/androidTest/java/com/estebancoloradogonzalez/tension/BicycleInMetricsTest.kt` | Pruebas |
| Creado | `Tension/app/src/androidTest/java/com/estebancoloradogonzalez/tension/CardioMetricsSectionTest.kt` | Pruebas |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/entity/CardioWeekEntity.kt` | Semana fijada |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/local/entity/CardioWeekRoutineEntity.kt` | Lo previsto de cada rutina en la semana |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/repository/CardioWeekWriter.kt` | Fija las semanas pendientes |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/model/CardioMetrics.kt` | Modelos de la sección |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/rules/CardioWeekRule.kt` | Regla: semanas por fijar, previsto, intervalos y evolución |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/cardio/FixCardioWeekUseCase.kt` | Caso de uso nuevo |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/domain/usecase/cardio/GetCardioMetricsUseCase.kt` | Caso de uso nuevo |
| Creado | `Tension/app/src/main/java/com/estebancoloradogonzalez/tension/ui/metrics/CardioMetricsSection.kt` | Interfaz de la sección |
| Creado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/rules/CardioWeekRuleTest.kt` | Pruebas |
| Creado | `Tension/app/src/test/java/com/estebancoloradogonzalez/tension/domain/usecase/cardio/GetCardioMetricsUseCaseTest.kt` | Pruebas |

### Revisión del diff

Herramienta: propia + revisor de estándares independiente

| # | Categoría | Hallazgo | Archivo | Resultado |
|---|-----------|----------|---------|-----------|
| 1 | estandares | Comentario de más de 120 caracteres | `BackupRepositoryImpl.kt` | ✅ Aplicado |
| 2 | estandares | "Error al cargar métricas" está en Kotlin y no en `strings.xml` | `MetricsViewModel.kt` | — No aplicado: el texto ya existía; aquí solo se unificaron sus dos copias |
| 3 | estandares | `fixWeek()` lanza en vez de devolver `Result` | `CardioRepositoryImpl.kt` | — No aplicado: el plan aprobado mantiene el contrato de `CardioRepository`, como en HU-55 a HU-57 |
| 4 | estandares | No devuelve `Result` | `FixCardioWeekUseCase.kt` | — No aplicado: el plan aprobado mantiene el contrato de `CardioRepository`, como en HU-55 a HU-57 |
| 5 | estandares | Descarta el fallo al fijar la semana sin mostrarlo | `MainViewModel.kt` | — No aplicado: la semana se vuelve a fijar en Métricas y antes de cada cambio, y Métricas sí muestra el error |
| 6 | estandares | Imports desordenados | `CardioRepositoryImpl.kt` | ✅ Aplicado |
| 7 | estandares | Imports desordenados | `MainViewModelTest.kt` | ✅ Aplicado |
| 8 | estandares | Constante fuera de un `object` | `CardioMetricsSection.kt` | ✅ Aplicado |

Revisar primero: TensionDatabase.kt, CardioWeekEntity.kt y CardioWeekRoutineEntity.kt (esquema de datos) · BackupRepositoryImpl.kt (formato del respaldo) · MetricsViewModel.kt (hallazgo #2 sin aplicar) · CardioRepositoryImpl.kt (hallazgo #3 sin aplicar) · FixCardioWeekUseCase.kt (hallazgo #4 sin aplicar) · MainViewModel.kt (hallazgo #5 sin aplicar)

### Métricas Dev-Rápido

- Tiempo sesión IA: 70 min
- Tareas manuales DoD: 0 min
- Tiempo total: 70 min
