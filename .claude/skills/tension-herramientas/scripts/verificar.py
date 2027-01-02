"""Compiles, checks and tests the project. Prints only what matters; the full log stays on disk.

Usage:
  python verificar.py [ClaseTest ...]    unit tests, all or only those, and compiles the instrumented ones
  python verificar.py completo           unit tests, lint and the two APKs. If it passes, it is recorded
  python verificar.py liberar            ends the Gradle daemon of these scripts, to free its memory
"""

import os
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ElementTree
from pathlib import Path

from common import PROJECT, SOURCES, STATE_DIR, VERIFIED, fail, fingerprint, save_json, stay_awake

MAX_FINDINGS = 40
# A complete run takes about three minutes with the daemon cold: beyond this, something hangs.
LIMIT_S = {"rapido": 420, "completo": 900}
TIMED_OUT = 124
REGISTRY = STATE_DIR / "gradle-daemon"
"""Daemons of our own: the ones of Android Studio are neither reused nor ended."""
RESULTS = PROJECT / "app" / "build" / "test-results" / "testDebugUnitTest"
LINT = PROJECT / "app" / "build" / "reports" / "lint-results-debug.xml"
FINDING = re.compile(r"^e: (?:file:///)?(.+?\.kts?):(\d+):(\d+):? (.+)$")


def java_home() -> str:
    """A JDK 17: the one of Adoptium, JAVA_HOME, or one installed next to JAVA_HOME."""
    homes = sorted(Path("C:/Program Files/Eclipse Adoptium").glob("jdk-17*"))
    if homes:
        return str(homes[-1])
    if os.environ.get("JAVA_HOME"):
        current = Path(os.environ["JAVA_HOME"])
        for home in [current, *sorted(current.parent.glob("*"), reverse=True)]:
            release = home / "release"
            if release.exists() and 'JAVA_VERSION="17' in release.read_text(encoding="utf-8"):
                return str(home)
    fail("No se encontró un JDK 17 en C:/Program Files/Eclipse Adoptium, en JAVA_HOME ni junto a él.")


def gradle(*args: str) -> tuple[list[str], dict]:
    wrapper = PROJECT / ("gradlew.bat" if os.name == "nt" else "gradlew")
    command = [str(wrapper), f"-Dorg.gradle.daemon.registry.base={REGISTRY}", *args]
    return command, {**os.environ, "JAVA_HOME": java_home()}


def run_gradle(name: str, tasks: list[str]) -> tuple[int, str]:
    """Never pipe Gradle through `head` or `grep`: its exit code is lost and the build may be cut short."""
    log = STATE_DIR / f"{name}.log"
    started = time.time()
    command, environment = gradle(*tasks, "--parallel", "--continue", "--console=plain")
    with log.open("wb") as output:
        process = subprocess.Popen(command, cwd=PROJECT, env=environment, stdin=subprocess.DEVNULL, stdout=output,
                                   stderr=subprocess.STDOUT)
        try:
            code = process.wait(timeout=LIMIT_S[name])
        except subprocess.TimeoutExpired:
            stop(process)
            code = TIMED_OUT
            print(f"[{name}] DETENIDO: pasó de {LIMIT_S[name]} s y normalmente tarda mucho menos. Algo se cuelga: "
                  "busca la causa antes de repetirlo.")
    print(f"[{name}] código {code}, {time.time() - started:.0f} s, registro: {log.as_posix()}")
    return code, log.read_text(encoding="utf-8", errors="replace").replace("\r\n", "\n")


def stop(process: subprocess.Popen) -> None:
    """Ends only this run: Gradle cancels the build when its client is gone."""
    if os.name == "nt":
        subprocess.run(["taskkill", "/PID", str(process.pid), "/T", "/F"], capture_output=True, check=False)
    else:
        process.kill()
    process.wait()


def release() -> None:
    """Ends the daemon of these scripts, about 3 GB, with the Kotlin one that depends on it."""
    if REGISTRY.exists():
        command, environment = gradle("--stop")
        subprocess.run(command, cwd=PROJECT, env=environment, capture_output=True, stdin=subprocess.DEVNULL, check=False,
                       timeout=60)


def compiler_errors(log: str) -> list[str]:
    found = {}
    for line in log.splitlines():
        if match := FINDING.match(line.strip()):
            found[f"{match[1].replace(chr(92), '/').split('/app/src/')[-1]}:{match[2]} {match[4]}"] = None
    return list(found)


def failed_tests() -> list[str]:
    failures = []
    for file in sorted(RESULTS.glob("*.xml")):
        for case in ElementTree.parse(file).iter("testcase"):
            failure = case.find("failure")
            if failure is None:
                continue
            suite = case.get("classname", "").split(".")[-1]
            source = re.search(rf"\({re.escape(suite.split('$')[0])}\.kt:(\d+)\)", failure.text or "")
            message = " / ".join((failure.get("message") or failure.text or "").strip().splitlines()[:4])
            place = f" (línea {source[1]})" if source else ""
            failures.append(f"{suite} > {case.get('name')}{place}: {message[:400]}")
    return failures


def lint_errors() -> list[str]:
    if not LINT.exists():
        return []
    found = []
    for issue in ElementTree.parse(LINT).iter("issue"):
        if issue.get("severity") in ("Error", "Fatal"):
            place = issue.find("location")
            where = place.get("file", "").replace("\\", "/").split("/app/src/")[-1] if place is not None else "?"
            line = place.get("line", "?") if place is not None else "?"
            found.append(f"lint {issue.get('id')} {where}:{line} {issue.get('message')[:300]}")
    return found


def report(log: str) -> None:
    failed = list(dict.fromkeys(re.findall(r"> Task (\S+) FAILED", log)))
    problems = compiler_errors(log)
    if any("testDebugUnitTest" in task for task in failed):
        problems += failed_tests()
    if any("lint" in task for task in failed):
        problems += lint_errors()
    for problem in problems[:MAX_FINDINGS]:
        print(f"  - {problem}")
    if len(problems) > MAX_FINDINGS:
        print(f"  … y {len(problems) - MAX_FINDINGS} más en el registro")
    print("Tareas fallidas: " + (", ".join(failed) or "ninguna"))
    if not problems:
        # Something else, like KSP, Hilt or Gradle itself.
        blocks = re.findall(r"\* What went wrong:\n(.+?)\n\n", log, re.DOTALL)[:5] or [log[-1500:]]
        errors = [line for line in log.splitlines() if line.startswith("e: ")][:10]
        print("\n".join(errors))
        for block in blocks:
            print("  " + block[:1500].replace("\n", "\n  "))


def test_total() -> int:
    heads = (re.search(r"<testsuite [^>]*>", file.read_text(encoding="utf-8")) for file in RESULTS.glob("*.xml"))
    return sum(int(re.search(r'tests="(\d+)"', head[0])[1]) for head in heads if head)


def main() -> int:
    args = sys.argv[1:]
    if args == ["liberar"]:
        release()
        print("Daemon de Gradle de estos scripts cerrado.")
        return 0
    is_complete = args == ["completo"]
    if not is_complete and any(not arg.endswith("Test") for arg in args):
        fail("Uso: verificar.py [ClaseTest ... | completo | liberar]")
    known = {file.stem for file in (SOURCES / "test").rglob("*Test.kt")}
    if not is_complete and (unknown := [name for name in args if name not in known]):
        fail(f"No hay pruebas unitarias con ese nombre: {', '.join(unknown)}")
    stay_awake()
    STATE_DIR.mkdir(parents=True, exist_ok=True)
    before = fingerprint()
    if is_complete:
        tasks = [":app:testDebugUnitTest", ":app:lintDebug", ":app:assembleDebug", ":app:assembleDebugAndroidTest"]
    else:
        chosen = [part for name in args for part in ("--tests", f"*.{name}")]
        tasks = [":app:testDebugUnitTest", *chosen, ":app:compileDebugAndroidTestKotlin"]
    code, log = run_gradle("completo" if is_complete else "rapido", tasks)
    if code != 0:
        report(log)
        print("RESULTADO: EN ROJO")
        return 1
    if fingerprint() != before:
        print("RESULTADO: SIN VALOR. El código cambió durante la verificación. Si subiste la versión de la base, es el "
              "esquema N.json que Room acaba de generar. Repítela sin editar.")
        return 1
    if is_complete:
        total = test_total()
        save_json(VERIFIED, {"fingerprint": before, "tests": total})
        print(f"RESULTADO: EN VERDE. {total} pruebas unitarias, lint sin errores y los dos APK generados.")
    else:
        print(f"RESULTADO: EN VERDE{' solo en ' + ', '.join(args) if args else ''}. Antes de cerrar falta 'completo'.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
