# Tension

Aplicación Android de entrenamiento de fuerza, 100% offline y de un solo usuario ("El Ejecutante"). Kotlin, Compose, Room y Hilt.

## Gestión del proyecto

- **Para crear, planear o implementar una historia (HU-NN), usa el skill `tension-flujo`**, también si se pide con un comando o agente del Método Ceiba (`dev-rapido`, `/ceiba-dev-rapido`, `/ceiba-crear-historia`, `/metodo-ceiba-developer`, `/metodo-ceiba-po`). Reemplaza los workflows `crear-historia-usuario` y `dev-rapido`: no los cargues, ni sus pasos.
- **No se usan mediciones (COSMIC, PNF), estimaciones, sprints ni tablero, y no se registran tiempos.** No preguntes por ellos ni los anotes como pendientes.
- La documentación se escribe en español. El código, el KDoc y los comentarios, en inglés. Los textos de la interfaz, en español en `strings.xml`.

## Documentación

Antes de buscar, crear o actualizar documentación, usa el skill `tension-docs`. Los documentos de `docs/architecture/` son muy largos (hasta 157 KB): busca el identificador (`RF-45`, `G1-T1`, `ADR-019`, el nombre de la tabla) y lee solo esa sección.

## Código

El proyecto Gradle está en `Tension/`, con un solo módulo, `:app`. El paquete es `com.estebancoloradogonzalez.tension`:

| Paquete | Contenido |
|---|---|
| `domain/rules` | Reglas puras en Kotlin, una por archivo |
| `domain/usecase`, `domain/model`, `domain/repository` | Casos de uso, modelos y contratos. Sin Android |
| `data/local` | Room: entidades, DAO, base de datos y datos semilla (`seed`) |
| `data/repository` | Implementaciones. Las de una sola transacción grande están en `SessionRepositoryImpl` (2.000 líneas: no lo leas entero) |
| `ui/<función>` | Pantalla, estado y ViewModel de cada función |
| `di` | Módulos de Hilt |

Los estándares están en `docs/architecture/coding-standards.md` y mandan sobre el código existente.

## Compilar y probar

Usa los scripts del skill `tension-herramientas`, nunca Gradle ni `adb` directamente: `JAVA_HOME` apunta a un JDK 1.7 que no sirve, y el servidor de `adb` compartido es de Android Studio.

```bash
python .claude/skills/tension-herramientas/scripts/revisar.py             # estándares, en segundos
python .claude/skills/tension-herramientas/scripts/verificar.py           # pruebas unitarias
python .claude/skills/tension-herramientas/scripts/verificar.py completo  # unitarias, lint y APK
```

El árbol 3D (`assets/tree/`) tiene su propio skill: `tension-arbol-3d-visual`.

Cuando algo falle y se entienda la causa, regístralo con el skill `tension-aprendizajes`.

## Reglas que no se rompen

- Sin red: ni permiso `INTERNET` ni telemetría.
- En beta el esquema cambia **sin migración** (ADR-019). Si cambia el esquema, suben juntos la versión de la base y la del respaldo, y se avisa al usuario de que debe reinstalar y perderá sus datos.
- Las métricas de pesas no se mezclan con las de cardio.
- No hagas commit ni push si no se pide.
