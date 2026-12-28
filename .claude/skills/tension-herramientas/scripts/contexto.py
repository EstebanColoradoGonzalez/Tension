"""Shows what has to be read to plan a story: its state and the code of the most similar one.

Usage: python contexto.py HU-NN [--analoga HU-NN] [--lote N]
Without --lote, lists the files. With it, prints their content in parts that fit in one tool result.
"""

import argparse
import re

from common import PACKAGE_DIR, ROOT, all_stories, git, metadata, read, story_dir, story_id

MAX_BATCH = 28_000  # The Bash tool cuts the output at 30,000 characters.
MAX_FILE = 24_000
"""Above this only the parts that the story touched are printed: SessionRepositoryImpl alone has two thousand lines."""


def commits_of(story: str) -> list[str]:
    """Its implementation and later fixes. The definition commits only carry documents."""
    found = git("log", "--reverse", "-i", "-E", "--format=%H", f"--grep=^(feat|fix)[^:]*:.*{story}([^0-9]|$)").split()
    return [commit for commit in found if git("show", "--format=", "--name-only", commit, "--", "Tension/app/src").strip()]


def files_of(commits: list[str]) -> list[str]:
    files = {}
    for commit in commits:
        for path in git("show", "--name-only", "--no-renames", "--format=", "-z", commit).split("\0"):
            if path.startswith("Tension/app/src/") and (ROOT / path).is_file():
                files[path] = None
    return list(files)


def content(path: str, commits: list[str]) -> str:
    """The imports only matter when writing, and by then the file is read anyway."""
    text = re.sub(r"(?m)^(package|import) .*\n", "", read(ROOT / path)).strip()
    if len(text) <= MAX_FILE and not path.endswith("strings.xml"):
        return text
    diffs = "".join(git("show", "--format=", "-U4", commit, "--", path) for commit in commits)
    return "(solo lo que cambió la historia)\n" + re.sub(r"(?m)^(diff|index|---|\+\+\+) .*\n", "", diffs).strip()


def batches(paths: list[str], commits: list[str]) -> list[str]:
    parts = [""]
    for path in paths:
        for line in f"=== {short(path)}\n{content(path, commits)}\n".splitlines(keepends=True):
            if len(parts[-1]) + len(line) > MAX_BATCH:
                parts.append(f"=== {short(path)} (continúa)\n")
            parts[-1] += line
    return parts


def short(path: str) -> str:
    return path.removeprefix("Tension/app/src/").replace(f"java/{PACKAGE_DIR}/", "…/")


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("historia")
    parser.add_argument("--analoga")
    parser.add_argument("--lote", type=int)
    args = parser.parse_args()
    story = story_id(args.historia)
    folder = story_dir(story)
    if args.analoga:
        similar = story_id(args.analoga)
        commits = commits_of(similar)
    else:
        candidates = [name for name, path in all_stories() if name != story and (path / "dev-record.md").exists()]
        similar, commits = next(
            ((name, found) for name in reversed(candidates) if (found := commits_of(name))), (None, []),
        )
    paths = files_of(commits)
    sources = [path for path in paths if "/src/main/" in path and path.endswith((".kt", ".xml"))]
    parts = batches(sources, commits)
    if args.lote:
        if not 1 <= args.lote <= len(parts):
            print(f"Hay {len(parts)} lotes.")
            return 1
        print(parts[args.lote - 1])
        return 0

    log = folder / "cambios.md"
    is_approved = log.exists() and "aprob" in read(log).lower()
    print(f"{story}: {metadata(folder, 'estado')} | aprobada por el PO: {'sí' if is_approved else 'no consta'}")
    print(f"Carpeta: {folder.relative_to(ROOT).as_posix()}")
    for file in sorted(path for path in folder.iterdir() if path.is_file()):
        print(f"  {file.name} ({file.stat().st_size // 1024 + 1} KB)")
    if not paths:
        print("\nAnáloga: sin commits con código. Indica otra con --analoga, o búscala a mano.")
        return 0
    print(f"\nAnáloga: {similar}, {story_dir(similar).relative_to(ROOT).as_posix()}")
    print(f"Código principal: {len(sources)} archivos en {len(parts)} lotes (--lote 1 a {len(parts)}):")
    print("\n".join(f"  {short(path)}" for path in sources))
    print("Pruebas (léelas solo si las vas a ampliar o imitar):")
    for path in paths:
        if "/src/main/" not in path and path.endswith(".kt"):
            print(f"  {short(path)} ({(ROOT / path).stat().st_size // 1024 + 1} KB)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
