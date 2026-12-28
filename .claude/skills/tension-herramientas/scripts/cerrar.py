"""Closes a story: status in index.md and the map, and a row in cambios.md.

Usage: python cerrar.py HU-NN --nota "texto de cambios.md" [--simular]
Refuses unless the plan is done, dev-record.md is complete and the current code passed `verificar.py completo`.
"""

import argparse
import datetime
import re
from pathlib import Path

from common import (
    AUTHOR, IMPLEMENTED, INSTRUMENTED, PLACEHOLDER, ROOT, STORY_MAP, VERIFIED, current, log_row, read, replace_once,
    story_dir, story_id, updated_map, write,
)


def pending_work(folder: Path) -> list[str]:
    problems = []
    plan, record = folder / "refinamiento.md", folder / "dev-record.md"
    if not plan.exists():
        problems.append("falta refinamiento.md")
    else:
        problems += [f"tarea sin terminar: {task}" for task in re.findall(r"(?m)^- \[ \] (.{1,80})", read(plan))]
    if not record.exists():
        problems.append("falta dev-record.md (registro.py lo crea)")
    elif holes := read(record).count(PLACEHOLDER):
        problems.append(f"dev-record.md tiene {holes} huecos '{PLACEHOLDER}…>>' sin completar")
    if not current(VERIFIED):
        problems.append("el código actual no ha pasado 'verificar.py completo'")
    device = current(INSTRUMENTED)
    if device and device["new"]:
        problems.append(f"las instrumentadas tienen {device['new']} fallos nuevos")
    return problems


def updated_index(folder: Path, today: str) -> str:
    text = replace_once(read(folder / "index.md"), r"^estado: .*$", f'estado: "{IMPLEMENTED}"', "index.md, estado")
    for phase in ("Refinamiento Técnico", "Desarrollo"):
        # Stories written with the method have a fourth column with who did it.
        text = replace_once(
            text,
            rf"^\| {phase} \| [^|]*[⏳✅🔄][^|]*\| *([^|\n]*?) *\|(?: [^|\n]*\|)?$",
            lambda match: f"| {phase} | ✅ Completada | {match[1] or today} |"
                          + (f" {AUTHOR} |" if match[0].count("|") > 4 else ""),
            f"index.md, {phase}",
        )
    return text


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("historia")
    parser.add_argument("--nota", required=True)
    parser.add_argument("--simular", action="store_true")
    args = parser.parse_args()
    story = story_id(args.historia)
    folder = story_dir(story)
    if problems := pending_work(folder):
        print("No se puede cerrar:\n" + "\n".join(f"  - {problem}" for problem in problems))
        return 1
    today = str(datetime.date.today())
    # Everything is computed before writing, so a mismatch leaves no file half updated.
    outputs = {
        folder / "index.md": updated_index(folder, today),
        folder / "cambios.md": log_row(folder, "Desarrollo", args.nota, AUTHOR, today),
        STORY_MAP: updated_map(story, folder, IMPLEMENTED),
    }
    for path, text in outputs.items():
        has_changed = text != read(path)
        if has_changed and not args.simular:
            write(path, text)
        print(f"{'cambia' if has_changed else 'igual '}  {path.relative_to(ROOT).as_posix()}")
    if not current(INSTRUMENTED):
        print("AVISO: la suite instrumentada completa no se ha corrido con el código actual. Dilo al usuario.")
    print("Simulación: no se escribió nada." if args.simular else f"{story} queda en '{IMPLEMENTED}'.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
