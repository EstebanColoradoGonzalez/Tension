"""Writes the skeleton of dev-record.md with what the repository already knows.

Usage: python registro.py HU-NN [--imprimir]   --imprimir shows it without writing, to update an existing one.
"""

import argparse
import re

from common import (
    INSTRUMENTED, PLACEHOLDER, ROOT, VERIFIED, changed_files, current, git, qa_cases, read, story_dir, story_id,
)


def description(path: str) -> str:
    """What can be told from the path alone."""
    if path.endswith("Test.kt"):
        return "Pruebas"
    if path.startswith("docs/architecture/"):
        return "Documentación al día"
    if "/schemas/" in path:
        return "Esquema exportado (generado)"
    if path.endswith("strings.xml"):
        return "Textos"
    return f"{PLACEHOLDER}para qué>>"


def file_list() -> str:
    names = {"+": "Creado", "~": "Modificado", "-": "Eliminado"}
    rows = [
        f"| {names[action]} | `{path}` | {description(path)} |"
        for path, action in sorted(changed_files().items(), key=lambda entry: (entry[1] == "+", entry[0]))
        if path.startswith(("Tension/", "docs/architecture/", "docs/domain/definition/")) or path == "README.md"
    ]
    return "\n".join(rows)


def data_change() -> str:
    """The two versions that decide whether the user has to reinstall, before and after."""
    base = "Tension/app/src/main/java/com/estebancoloradogonzalez/tension/data/"
    lines = []
    for path, pattern, name in (
        ("local/database/TensionDatabase.kt", r"(?m)^\s*version = (\d+)", "El esquema"),
        ("repository/BackupRepositoryImpl.kt", r"const val SCHEMA_VERSION = (\d+)", "El formato del respaldo"),
    ):
        before = re.search(pattern, git("show", f"HEAD:{base}{path}"))
        after = re.search(pattern, read(ROOT / base / path))
        if before and after and before[1] != after[1]:
            lines.append(f"{name} pasa de {before[1]} a {after[1]}.")
    if not lines:
        return "- El esquema y el formato del respaldo no cambian: se instala encima."
    return f"- {' '.join(lines)} Sin migración (ADR-019): {PLACEHOLDER}qué pierde el usuario al actualizar>>"


def skeleton(story: str) -> str:
    folder = story_dir(story)
    verified, instrumented = current(VERIFIED), current(INSTRUMENTED)
    unit = (
        f"compilación y lint sin errores, {verified['tests']} unitarias en verde (`verificar.py completo`)"
        if verified else f"{PLACEHOLDER}el código actual no ha pasado verificar.py completo>>"
    )
    device = (
        f"{instrumented['total']} ejecutadas en el emulador, {instrumented['new']} fallos nuevos y "
        f"{instrumented['known']} ya conocidos"
        if instrumented else f"{PLACEHOLDER}no se ha corrido la suite completa con el código actual: di por qué>>"
    )
    return f"""## Dev Agent Record

### Debug Log

| # | Tipo | Descripción | Resolución |
|---|------|-------------|------------|
| 1 | {PLACEHOLDER}tipo>> | {PLACEHOLDER}problema, o deja solo "Sin incidencias">> | {PLACEHOLDER}resolución>> |

### Completion Notes

- ⚡ {PLACEHOLDER}qué hace ahora la aplicación>>
- 🧪 Cobertura QA: {PLACEHOLDER}N>>/{len(qa_cases(folder))}{PLACEHOLDER}; pendientes: "QA-NN (prioridad): motivo", o nada>>
- Verificación final: {unit}. Instrumentadas: {device}.
- Recorrido en el emulador: {PLACEHOLDER}qué se vio en pantalla, o por qué no hizo falta>>
{data_change()}

**Qué hace distinto el sistema**

- {PLACEHOLDER}comportamiento y decisiones que otra historia debe conocer>>

### File List

| Acción | Archivo | Descripción |
|--------|---------|-------------|
{file_list()}

### Revisión del diff

Herramienta: propia + revisor de estándares independiente

| # | Categoría | Hallazgo | Archivo | Resultado |
|---|-----------|----------|---------|-----------|
| 1 | {PLACEHOLDER}categoría>> | {PLACEHOLDER}hallazgo, o "(sin hallazgos)">> | {PLACEHOLDER}archivo>> | {PLACEHOLDER}✅ Aplicado, o — No aplicado: motivo>> |

Revisar primero: {PLACEHOLDER}archivo (motivo) · esquema, respaldo y hallazgos sin aplicar>>
"""


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("historia")
    parser.add_argument("--imprimir", action="store_true")
    args = parser.parse_args()
    story = story_id(args.historia)
    target = story_dir(story) / "dev-record.md"
    if args.imprimir:
        print(skeleton(story))
        return 0
    if target.exists():
        print("dev-record.md ya existe y no se sobrescribe. Usa --imprimir para ver los datos actuales.")
        return 1
    text = skeleton(story)
    target.write_bytes(text.encode("utf-8"))
    print(f"Creado {target.relative_to(ROOT).as_posix()} con {text.count(PLACEHOLDER)} huecos '{PLACEHOLDER}…>>' por completar.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
