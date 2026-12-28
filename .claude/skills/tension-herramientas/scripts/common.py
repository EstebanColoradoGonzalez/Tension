"""Shared helpers of the Tension scripts. Standard library only."""

import hashlib
import json
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[4]
PROJECT = ROOT / "Tension"
SOURCES = PROJECT / "app" / "src"
PACKAGE = "com.estebancoloradogonzalez.tension"
PACKAGE_DIR = PACKAGE.replace(".", "/")
STORIES = ROOT / "docs" / "domain" / "stories"
STORY_MAP = STORIES / "story_mapping_index.md"
STATE_DIR = PROJECT / "build" / "tension"  # Ignored by git.
VERIFIED = STATE_DIR / "verificado.json"
INSTRUMENTED = STATE_DIR / "instrumentadas.json"
DRAFT = "Borrador (PO)"
IMPLEMENTED = "Lista para Revisión"
AUTHOR = "esteban.colorado"
PLACEHOLDER = "<<"

# Windows consoles default to a legacy code page.
for stream in (sys.stdout, sys.stderr):
    stream.reconfigure(encoding="utf-8")


def fail(message: str) -> None:
    print(f"ERROR: {message}")
    raise SystemExit(1)


def stay_awake() -> None:
    """Asks Windows not to sleep from inactivity until this process ends. It changes no setting."""
    if sys.platform == "win32":
        import ctypes

        continuous, system_required = 0x80000000, 0x00000001
        ctypes.windll.kernel32.SetThreadExecutionState(continuous | system_required)


def free_memory_gb() -> float:
    """Physical memory available now. Infinite where it cannot be told."""
    if sys.platform != "win32":
        return float("inf")
    import ctypes

    class Status(ctypes.Structure):
        _fields_ = [("length", ctypes.c_ulong), ("load", ctypes.c_ulong)] + [
            (name, ctypes.c_ulonglong)
            for name in ("total", "free", "total_page", "free_page", "total_virtual", "free_virtual", "extended")
        ]

    status = Status()
    status.length = ctypes.sizeof(Status)
    ctypes.windll.kernel32.GlobalMemoryStatusEx(ctypes.byref(status))
    return status.free / 1024**3


def git(*args: str) -> str:
    result = subprocess.run(["git", *args], cwd=ROOT, capture_output=True, encoding="utf-8", check=False)
    if result.returncode != 0:
        fail(f"git {' '.join(args)}: {result.stderr.strip()}")
    return result.stdout


def changed_files(since: str = "HEAD") -> dict[str, str]:
    """Files that differ from [since], from the root of the repository: `+` added, `~` modified, `-` deleted."""
    changes = {}
    fields = git("diff", since, "--no-renames", "--name-status", "-z").split("\0")
    for status, path in zip(fields[::2], fields[1::2]):
        changes[path] = {"A": "+", "D": "-"}.get(status, "~")
    for path in git("ls-files", "--others", "--exclude-standard", "-z").split("\0"):
        if path:
            changes[path] = "+"
    return dict(sorted(changes.items()))


def fingerprint() -> str:
    """Identifies the exact code of the Android project, committed or not."""
    digest = hashlib.sha256()
    listed = git("ls-files", "--cached", "--others", "--exclude-standard", "-z", "--", "Tension").split("\0")
    for path in sorted(set(filter(None, listed))):
        file = ROOT / path
        if file.is_file():
            digest.update(path.encode())
            # The same code whatever the line endings git checks out.
            digest.update(file.read_bytes().replace(b"\r\n", b"\n"))
    return digest.hexdigest()


def load_json(path: Path) -> dict:
    return json.loads(path.read_text(encoding="utf-8")) if path.exists() else {}


def save_json(path: Path, content: dict) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(content, ensure_ascii=False), encoding="utf-8")


def current(path: Path) -> dict | None:
    """What [path] recorded, only if it was about exactly the current code."""
    stamp = load_json(path)
    return stamp if stamp.get("fingerprint") == fingerprint() else None


def read(path: Path) -> str:
    return path.read_bytes().decode("utf-8-sig").replace("\r\n", "\n")


def write(path: Path, text: str) -> None:
    """Keeps the line endings the file already has."""
    if path.exists() and b"\r\n" in path.read_bytes():
        text = text.replace("\n", "\r\n")
    path.write_bytes(text.encode("utf-8"))


def replace_once(text: str, pattern: str, replacement, where: str) -> str:
    result, count = re.subn(pattern, replacement, text, flags=re.MULTILINE)
    if count != 1:
        fail(f"{where}: se esperaba una coincidencia y hay {count}. No se escribió nada.")
    return result


# Stories

def story_id(text: str) -> str:
    match = re.fullmatch(r"(?:HU-?)?(\d{1,3})", text.strip(), re.IGNORECASE)
    if not match:
        fail(f"'{text}' no es una historia. Usa HU-NN.")
    return f"HU-{int(match[1]):02d}"


def story_dir(story: str) -> Path:
    found = [path for path in STORIES.glob(f"{story}-*") if path.is_dir()]
    if len(found) != 1:
        fail(f"Se esperaba una carpeta para {story} y hay {len(found)}.")
    return found[0]


def all_stories() -> list[tuple[str, Path]]:
    found = []
    for path in STORIES.iterdir():
        match = re.match(r"HU-\d+", path.name)
        if path.is_dir() and match:
            found.append((match[0], path))
    return sorted(found, key=lambda entry: int(entry[0][3:]))


def metadata(folder: Path, name: str) -> str:
    """A field of the front matter of index.md."""
    match = re.search(rf"(?m)^{name}: *(.*?) *$", read(folder / "index.md"))
    return match[1].strip("'\"") if match else ""


def log_row(folder: Path, phase: str, note: str, author: str, today: str) -> str:
    """The text of cambios.md with one more row, unless it is already there."""
    if "|" in note or "\n" in note:
        fail("La nota es una celda de tabla: sin '|' ni saltos de línea.")
    row = f"| {today} | {phase} | {note.strip()} | {author} |"
    history = read(folder / "cambios.md").rstrip("\n")
    return (history if row in history else f"{history}\n{row}") + "\n"


def map_row(story: str) -> re.Match | None:
    """The row of [story] in the index of the map (§2)."""
    return re.search(rf"(?m)^\| \*\*\[{story}\]\([^)]*\)\*\* \|.*$", read(STORY_MAP))


def map_status(story: str) -> str | None:
    row = map_row(story)
    status = re.search(r"\| `([^`]+)`", row[0]) if row else None
    return status[1] if status else None


def updated_map(story: str, folder: Path, status: str, epic: str = "—") -> str:
    """The map with the status of [story], which is added after the last one if it was missing."""
    text = read(STORY_MAP)
    row = map_row(story)
    if row:
        return text.replace(row[0], re.sub(r"\| `[^`]+`", f"| `{status}`", row[0], count=1), 1)
    last = list(re.finditer(r"(?m)^\| \*\*\[HU-\d+\]\([^)]*\)\*\* \|.*$", text))[-1]
    added = f"\n| **[{story}](./{folder.name}/historia.md)** | {metadata(folder, 'title')} | — | {epic} | `{status}` | — |"
    return text[:last.end()] + added + text[last.end():]


def qa_cases(folder: Path) -> dict[str, dict[str, str]]:
    """Priority and what it covers of each test case."""
    file = folder / "qa.md"
    cases = {}
    for block in re.split(r"(?m)^### ", read(file))[1:] if file.exists() else []:
        case = re.match(r"QA-\d+", block)
        if case:
            priority = re.search(r"\*\*Prioridad:\*\* *(\w+)", block)
            covers = re.search(r"\*\*Cubre:\*\* *(.+)", block)
            cases[case[0]] = {"priority": priority[1] if priority else "?", "covers": covers[1] if covers else ""}
    return cases


def mentioned_cases(text: str) -> set[str]:
    """Test cases named in [text], including the ones within a range like `QA-02 a QA-16`."""
    numbers = {int(number) for number in re.findall(r"QA-(\d+)", text)}
    for first, last in re.findall(r"QA-(\d+) a QA-(\d+)", text):
        numbers.update(range(int(first), int(last) + 1))
    return {f"QA-{number:02d}" for number in numbers}
