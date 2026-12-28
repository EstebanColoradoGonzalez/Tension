"""Finds in the uncommitted code the breaches of the standards that Gradle does not report.

Usage: python revisar.py [HU-NN] [--arreglar] [--desde REF]
With a story, also checks its plan against its test cases. --arreglar fixes the imports and the blank lines of the
changed files. --desde compares with another commit instead of the last one.
"""

import argparse
import re

from common import PACKAGE_DIR, ROOT, changed_files, git, mentioned_cases, qa_cases, read, story_dir, story_id, write

MAX_LINE = 120
MAIN = f"Tension/app/src/main/java/{PACKAGE_DIR}/"
DATABASE = f"{MAIN}data/local/database/TensionDatabase.kt"
BACKUP = f"{MAIN}data/repository/BackupRepositoryImpl.kt"
SCHEMAS = "Tension/app/schemas/com.estebancoloradogonzalez.tension.data.local.database.TensionDatabase"
SPANISH = {"que", "el", "la", "los", "las", "de", "del", "una", "un", "para", "con", "por", "se", "no", "es", "en", "su",
           "al", "lo", "como", "cuando", "esta", "este", "sin", "ya", "solo", "si"}
"""Frequent words. "no", "se", "es" and "en" alone prove nothing, so two different ones are needed."""


def changed_lines(path: str, action: str, since: str) -> set[int] | None:
    """Numbers of the new or changed lines, or `None` when all of them are."""
    if action == "+":
        return None
    lines = set()
    for start, count in re.findall(r"(?m)^@@ -\S+ \+(\d+)(?:,(\d+))? @@", git("diff", since, "-U0", "--", path)):
        lines.update(range(int(start), int(start) + int(count or 1)))
    return lines


# Imports and blank lines

def import_key(line: str) -> tuple[int, str]:
    """The order of ktlint, which is not a dependency: java, javax, kotlin and the aliases go last."""
    name = line.split()[1]
    if " as " in line:
        return 4, name
    return next((n for n, root in enumerate(("java.", "javax.", "kotlin."), 1) if name.startswith(root)), 0), name


def tidy(text: str) -> str:
    """[text] with its imports in order and no repeated blank lines, nor at the end."""
    found = re.search(r"(?m)^import .+\n(?:(?:import .+)?\n)*", text)
    if found:
        imports = sorted({line for line in found[0].split("\n") if line}, key=import_key)
        text = text[:found.start()] + "\n".join(imports) + "\n\n" + text[found.end():]
    if '"""' not in text:  # A raw string may need them.
        text = re.sub(r"\n{3,}", "\n\n", text)
    return text.rstrip("\n") + "\n"


def check_layout(lines: list[str]) -> list[tuple[int, str]]:
    imports = [(n, line) for n, line in enumerate(lines) if line.startswith("import ")]
    expected = sorted((line for _, line in imports), key=import_key)
    problems = [(n, "§3.2 import fuera de orden (--arreglar)")
                for (n, line), right in zip(imports, expected) if line != right][:1]
    problems += [(n, "§3.2 import con comodín") for n, line in imports if line.endswith(".*")]
    problems += [(n, "§3.1 dos líneas en blanco seguidas (--arreglar)") for n in range(1, len(lines) - 1)
                 if not lines[n].strip() and not lines[n - 1].strip()]
    return problems


# Language of the comments

def comments(lines: list[str]) -> dict[int, str]:
    """The text of the comments by line, without what they quote."""
    found, is_block = {}, False
    for n, line in enumerate(lines):
        text = line.strip()
        if is_block or text.startswith(("/*", "//")):
            found[n] = text
        elif inline := re.search(r"(?<![:\"'])// (.+)$", line):
            found[n] = inline[1]
        is_block = (is_block or text.startswith("/*")) and "*/" not in text
    return {n: re.sub(r"`[^`]*`|\"[^\"]*\"|«[^»]*»|“[^”]*”", "", text) for n, text in found.items()}


def is_spanish(text: str) -> bool:
    words = {word for word in re.findall(r"[a-záéíóúñü]+", text.lower())}
    return bool(re.search(r"[¿¡]", text)) or len(words & SPANISH) >= 2


# Declarations

def declared_parameters(line: str) -> int:
    """How many parameters a function or class declares in a single line."""
    found = re.search(r"\b(?:fun (?:<[^>]+> )?(?:[\w<>?.]+\.)?\w+|class \w+(?:<[^>]+>)?)\((.*)\)", line)
    if not found:
        return 0
    depth, count, current = 0, 0, ""
    for n, char in enumerate(found[1]):
        if char == ")" and depth == 0:
            break
        depth += char in "([{<"
        # The `>` of a lambda type closes nothing.
        depth -= char in ")]}" or (char == ">" and found[1][n - 1] != "-")
        if char == "," and depth == 0:
            count, current = count + bool(current.strip()), ""
        else:
            current += char
    return count + bool(current.strip())


def check_main(path: str, lines: list[str]) -> list[tuple[int, str]]:
    problems = []
    layer = path.removeprefix(MAIN).split("/")[0]
    name = path.rsplit("/", 1)[-1]
    for n, line in enumerate(lines):
        code = "" if line.strip().startswith(("*", "/*", "//")) else line.split(" // ")[0]
        if re.search(r"\w!!|\)!!|\]!!", code):
            problems.append((n, "§3.3 '!!' solo se permite en pruebas"))
        if re.match(r"(private |internal )?(const )?val [A-Z][A-Z0-9_]+\b", code):
            problems.append((n, "§2.5 constante fuera de un object o companion object"))
        if "GlobalScope" in code or re.search(r"(?<!\w)CoroutineScope\(", code):
            problems.append((n, "§4.2 GlobalScope o CoroutineScope manual"))
        if layer == "domain" and re.match(r"import (android|androidx|com\.google)\.", code):
            problems.append((n, "§4.1 Domain no importa nada de Android"))
        if layer == "domain" and re.match(rf"import {re.escape(PACKAGE_DIR.replace('/', '.'))}\.(data|ui)\.", code):
            problems.append((n, "§4.1 Domain no depende de Data ni de UI"))
        if layer == "ui" and re.match(rf"import {re.escape(PACKAGE_DIR.replace('/', '.'))}\.data\.", code):
            problems.append((n, "§4.1 la UI no accede a Data"))
        if name.endswith("ViewModel.kt"):
            if re.match(r"import android\.(content\.Context|app\.)", code):
                problems.append((n, "§3.5 el ViewModel no usa Context"))
            if "mutableStateOf(" in code:
                problems.append((n, "§4.2 mutableStateOf en un ViewModel"))
        if layer == "ui" and re.search(r"\b(Text\(|text = |contentDescription = |title = |label = )\"[^\"$]*[A-Za-zÀ-ÿ]{3}", code):
            problems.append((n, "§3.6 texto visible fuera de strings.xml"))
        if layer == "ui" and re.search(r"\"[^\"]*[áéíóúñ¿¡][^\"]*\"", code):
            problems.append((n, "§3.6 texto en español fuera de strings.xml"))
    return problems


def check_test(path: str, lines: list[str]) -> list[tuple[int, str]]:
    problems = []
    is_device = "/src/androidTest/" in path
    for start, line in enumerate(lines):
        if line.strip() != "@Test" and not line.strip().startswith("@Test("):
            continue
        head = next((n for n in range(start + 1, min(start + 6, len(lines))) if re.search(r"\bfun ", lines[n])), None)
        if head is None:
            continue
        name = re.search(r"fun (`[^`]+`|\w+)", lines[head])[1]
        pattern = r"given_\w+_when_\w+_then_\w+" if is_device else r"`given .+, when .+, then .+`"
        if not re.fullmatch(pattern, name):
            form = "given_…_when_…_then_…" if is_device else "`given …, when …, then …`"
            problems.append((head, f"§5.3 el nombre de la prueba no sigue {form}"))
        indent = len(lines[head]) - len(lines[head].lstrip())
        end = next((n for n in range(head + 1, len(lines)) if re.match(rf" {{{indent}}}\S", lines[n])), len(lines))
        body = lines[head:end]
        phases = {word for text in body if "//" in text for word in re.findall(r"\b(Given|When|Then)\b", text.split("//", 1)[1])}
        # A pure one-line expectation has nothing to separate.
        if len([text for text in body if text.strip()]) > 3 and not {"When", "Then"} <= phases:
            missing = [word for word in ("When", "Then") if word not in phases]
            problems.append((head, f"§5.2 falta // {' y // '.join(missing)}"))
    return problems


def check_kotlin(path: str, lines: list[str]) -> list[tuple[int, str]]:
    problems = check_layout(lines)
    problems += [(n, f"§3.1 línea de {len(line)} caracteres") for n, line in enumerate(lines) if len(line) > MAX_LINE]
    problems += [(n, "§2.1 comentario en español; el código se comenta en inglés")
                 for n, text in comments(lines).items() if is_spanish(text)]
    problems += [(n, f"§3.1 {count} parámetros en una línea; con más de 2, uno por línea")
                 for n, line in enumerate(lines) if (count := declared_parameters(line)) > 2]
    return problems + (check_main(path, lines) if path.startswith(MAIN) else check_test(path, lines))


# Whole change

def version_in(pattern: str, text: str) -> int:
    found = re.search(pattern, text)
    return int(found[1]) if found else 0


def check_data(changes: dict[str, str], since: str) -> list[str]:
    """What has to change together when the database does (ADR-019)."""
    problems = []
    schema, backup = r"(?m)^\s*version = (\d+)", r"const val SCHEMA_VERSION = (\d+)"
    text, old = read(ROOT / DATABASE), git("show", f"{since}:{DATABASE}")
    now, before = version_in(schema, text), version_in(schema, old)
    format_now = version_in(backup, read(ROOT / BACKUP))
    format_before = version_in(backup, git("show", f"{since}:{BACKUP}"))
    entities = [path for path in changes if "/data/local/entity/" in path and touches_columns(path, changes[path], since)]
    if entities and now == before:
        problems.append(f"TensionDatabase.kt: cambia {entities[0].rsplit('/', 1)[-1]} y la versión sigue en {now}")
    if now != before:
        if format_now == format_before:
            problems.append(f"BackupRepositoryImpl.kt: el esquema pasa a {now} y el formato del respaldo sigue en {format_now}")
        if "docs/architecture/domain_and_state_model.md" not in changes:
            problems.append("domain_and_state_model.md: el esquema cambió y el documento no")
        if not (ROOT / SCHEMAS / f"{now}.json").exists():
            problems.append(f"schemas/{now}.json: aún no existe; lo genera verificar.py")
    return problems


def touches_columns(path: str, action: str, since: str) -> bool:
    """Whether more than comments changed in an entity."""
    if action != "~":
        return True
    diff = git("diff", since, "-U0", "--", path).splitlines()
    return any(re.match(r"[+-](?![+-])\s*(?!\*|/\*|//|import )\S", line) for line in diff)


def check_plan(story: str) -> list[str]:
    folder = story_dir(story)
    plan = folder / "refinamiento.md"
    if not plan.exists():
        return ["refinamiento.md: no existe"]
    mentioned = mentioned_cases(read(plan))
    return [f"refinamiento.md: {case} (prioridad {data['priority']}) no tiene prueba ni motivo"
            for case, data in qa_cases(folder).items() if case not in mentioned]


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("historia", nargs="?")
    parser.add_argument("--arreglar", action="store_true")
    parser.add_argument("--desde", default="HEAD")
    args = parser.parse_args()
    changes = changed_files(args.desde)
    problems = check_data(changes, args.desde)
    for path, action in changes.items():
        if action == "-" or not path.startswith("Tension/app/src/"):
            continue
        if path.endswith("AndroidManifest.xml") and "android.permission.INTERNET" in read(ROOT / path):
            problems.append(f"{path}: declara el permiso INTERNET; Tension es 100% offline")
        if not path.endswith(".kt"):
            continue
        text = read(ROOT / path)
        touched = changed_lines(path, action, args.desde)
        if args.arreglar:
            lines = text.split("\n")
            is_ours = touched is None or any(n + 1 in touched for n, _ in check_layout(lines)) or any(
                lines[n - 1].startswith("import ") for n in touched if n <= len(lines))
            if is_ours and tidy(text) != text:
                write(ROOT / path, tidy(text))
                print(f"Arreglado: {path.rsplit('/', 1)[-1]}")
                text, touched = read(ROOT / path), changed_lines(path, action, args.desde)
        touches_imports = touched is None or any(
            line.startswith("import ") and n + 1 in touched for n, line in enumerate(text.split("\n")))
        for n, message in sorted(set(check_kotlin(path, text.split("\n")))):
            if touched is None or n + 1 in touched or ("fuera de orden" in message and touches_imports):
                problems.append(f"{path.removeprefix('Tension/app/src/').replace(PACKAGE_DIR + '/', '')}:{n + 1} {message}")
    if args.historia:
        problems += check_plan(story_id(args.historia))
    print("\n".join(problems) or "Sin hallazgos.")
    return 1 if problems else 0


if __name__ == "__main__":
    raise SystemExit(main())
