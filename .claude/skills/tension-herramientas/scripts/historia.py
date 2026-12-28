"""Files and status of the stories.

Usage:
  python historia.py listar                                     every story that is not closed, and what the map says
  python historia.py nueva "Título" [--epica EPIC-NN] [--origen "HU-NN — texto"]     creates its folder and files
  python historia.py validar HU-NN                              what is missing before showing it to the PO
  python historia.py aprobar HU-NN                              records that the PO approved it
"""

import argparse
import datetime
import re
import unicodedata
from pathlib import Path

from common import (
    AUTHOR, DRAFT, PLACEHOLDER, ROOT, STORIES, STORY_MAP, all_stories, fail, log_row, map_status, metadata, qa_cases,
    read, story_dir, story_id, updated_map, write,
)

TEMPLATES = Path(__file__).resolve().parents[2] / "tension-flujo" / "plantillas"
MAX_SLUG = 40


def slug_of(title: str) -> str:
    plain = unicodedata.normalize("NFD", title.lower()).encode("ascii", "ignore").decode()
    slug = ""
    for word in re.findall(r"[a-z0-9]+", plain):
        if len(slug) + len(word) >= MAX_SLUG:
            break
        slug += f"-{word}" if slug else word
    return slug


def show() -> int:
    differences = 0
    for story, folder in all_stories():
        status, in_map = metadata(folder, "estado"), map_status(story)
        is_different = in_map != status
        differences += is_different
        if status != "Completado" or is_different:
            note = f"  <- el mapa dice: {in_map or 'no está'}" if is_different else ""
            print(f"{story} {status}: {metadata(folder, 'title')}{note}")
    print(f"{len(all_stories())} historias; {differences} no coinciden con el mapa. Manda el index.md.")
    return 0


def create(title: str, epic: str, origin: str | None) -> int:
    if '"' in title or "|" in title:
        fail("El título no puede llevar comillas dobles ni '|'.")
    number = int(all_stories()[-1][0][3:]) + 1
    story = f"HU-{number:02d}"
    folder = STORIES / f"{story}-{slug_of(title)}"
    values = {"NN": f"{number:02d}", "TITULO": title, "SLUG": slug_of(title), "FECHA": str(datetime.date.today()),
              "AUTOR": AUTHOR, "ORIGEN": f'\nhistoria_origen: "{origin}"' if origin else ""}
    folder.mkdir()
    for template in sorted(TEMPLATES.iterdir()):
        text = re.sub(r"\{\{(\w+)\}\}", lambda match: values[match[1]], read(template))
        write(folder / template.name.replace("NN.", f"{number:02d}."), text)
    write(STORY_MAP, updated_map(story, folder, DRAFT, epic))
    print(f"Creada {folder.relative_to(ROOT).as_posix()} y añadida al mapa. Completa cada '{PLACEHOLDER}…>>'.")
    return 0


def problems_of(story: str, folder: Path) -> list[str]:
    problems = []
    number = int(story[3:])
    for name in ("index.md", "historia.md", "qa.md", "cambios.md"):
        if not (folder / name).exists():
            return [f"falta {name}"]
    for file in sorted(folder.glob("*.md")) + sorted(folder.glob("*.preview.txt")):
        if holes := read(file).count(PLACEHOLDER):
            problems.append(f"{file.name}: {holes} huecos '{PLACEHOLDER}…>>' sin completar")

    text = read(folder / "historia.md")
    criteria = re.findall(rf"(?m)^#### (CA-0?{number}\.\d+)\b", text)
    problems += [f"historia.md: {name} está repetido" for name in sorted(set(criteria)) if criteria.count(name) > 1]
    if not criteria:
        problems.append(f"historia.md: no hay criterios '#### CA-{number:02d}.01 — …'")
    order = [int(name.split(".")[1]) for name in criteria]
    if order != list(range(1, len(order) + 1)):
        problems.append(f"historia.md: los criterios no son correlativos: {order}")
    for block in re.split(r"(?m)^#### ", text)[1:]:
        block = re.split(r"(?m)^(?:---|#{1,3} )", block)[0]
        missing = [word for word in ("Dado", "Cuando", "Entonces") if f"**{word}**" not in block]
        if block.startswith("CA-") and missing:
            problems.append(f"historia.md: {block.split(' ')[0]} no tiene {', '.join(missing)}")
    rules = re.search(r"(?ms)^### Reglas de Negocio\n(.*?)(?=^#|\Z)", text)
    names = [f"RN-{rule}" for rule in re.findall(r"(?m)^(\d+)\. ", rules[1])] if rules else []

    cases = qa_cases(folder)
    covered = " ".join(case["covers"] for case in cases.values())
    problems += [f"qa.md: ningún caso cubre {name}" for name in [*criteria, *names]
                 if not re.search(rf"{re.escape(name)}\b", covered)]
    known = set(criteria) | set(names)
    for name, case in cases.items():
        strange = [ref for ref in re.findall(r"CA-\d+\.\d+|RN-\d+", case["covers"]) if ref not in known]
        problems += [f"qa.md: {name} cubre {ref}, que no existe" for ref in strange]
        if case["priority"] not in ("Alta", "Media", "Baja"):
            problems.append(f"qa.md: {name} no tiene prioridad Alta, Media o Baja")
    if map_status(story) != metadata(folder, "estado"):
        problems.append(f"el mapa dice '{map_status(story)}' y el index.md '{metadata(folder, 'estado')}'")
    return problems


def main() -> int:
    parser = argparse.ArgumentParser()
    commands = parser.add_subparsers(dest="command", required=True)
    commands.add_parser("listar")
    new = commands.add_parser("nueva")
    new.add_argument("titulo")
    new.add_argument("--epica", default="—")
    new.add_argument("--origen")
    commands.add_parser("validar").add_argument("historia")
    commands.add_parser("aprobar").add_argument("historia")
    args = parser.parse_args()
    if args.command == "listar":
        return show()
    if args.command == "nueva":
        return create(args.titulo.strip(), args.epica, args.origen)
    story = story_id(args.historia)
    folder = story_dir(story)
    problems = problems_of(story, folder)
    if problems:
        print("\n".join(problems))
        return 1
    if args.command == "aprobar":
        row = log_row(folder, "Creación", "El PO aprobó la historia", f"{AUTHOR} (PO)", str(datetime.date.today()))
        write(folder / "cambios.md", row)
        print(f"{story}: aprobación anotada en cambios.md.")
    else:
        print("Sin hallazgos.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
