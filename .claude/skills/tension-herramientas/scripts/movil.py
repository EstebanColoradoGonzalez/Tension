"""Helpers to drive Tension in the emulator. A walk imports them all and declares its cases:

    from movil import *

    @case("QA-01 la sección Cardio", sql=["INSERT INTO session (...) VALUES (...)"])
    def _():
        go("Métricas")
        scroll_to("Minutos por semana")
        see("50 de 70 min")
        screenshot("QA-01")

Run it with `emulador.py recorrer walk.py`. Nothing runs on import. Every wait has a limit.
"""

import os
import re
import sqlite3
import subprocess
import time
import xml.etree.ElementTree as ElementTree
from pathlib import Path

from common import PACKAGE, PROJECT, STATE_DIR, fail

PORT = 5580  # Away from 5554, where the emulators of Android Studio and of other projects start.
SERIAL = f"emulator-{PORT}"
ACTIVITY = f"{PACKAGE}/.MainActivity"
DATABASE = "tension_database"
FOLDER = STATE_DIR / "emulador"  # Screenshots, databases and logs. Ignored by git.
BASE = FOLDER / "base.db"
REMOTE = "/data/local/tmp"
CASE_LIMIT_S = 90
LAUNCH_S = 40
FIELD = "android.widget.EditText"

# A server of our own: the shared one, at 5037, belongs to Android Studio and may be stuck. The limit of ports keeps it
# from connecting to emulators that are not ours; ours announces itself to it when it starts.
os.environ["ANDROID_ADB_SERVER_PORT"] = "5038"
os.environ["ADB_LOCAL_TRANSPORT_MAX_PORT"] = "5553"

CASES = []
deadline = None


class Failed(Exception):
    """A step did not go as expected."""


def case(name, sql=(), keep=False):
    """Declares a case. Tension starts with a registered profile and the default plan, after running [sql] on them.
    With [keep], it goes on where the last case ended."""
    def register(steps):
        CASES.append((name, None if keep else list(sql), steps))
        return steps
    return register


def expect(condition, detail=""):
    if not condition:
        raise Failed(str(detail) or "no se cumple lo esperado")


# Device

def sdk():
    local = PROJECT / "local.properties"
    found = re.search(r"(?m)^sdk\.dir=(.+)$", local.read_text(encoding="utf-8")) if local.exists() else None
    path = found[1].strip().replace("\\:", ":").replace("\\\\", "/") if found else os.environ.get("ANDROID_HOME", "")
    if not Path(path or "?").exists():
        fail("No se encontró el SDK de Android en Tension/local.properties ni en ANDROID_HOME.")
    return Path(path)


def adb(*args, check=True, binary=False, limit=60):
    if deadline and time.time() > deadline:
        raise Failed(f"el caso pasó de {CASE_LIMIT_S} s")
    tool = str(sdk() / "platform-tools" / "adb")
    try:
        done = subprocess.run([tool, "-s", SERIAL, *map(str, args)], capture_output=True, timeout=limit)
    except subprocess.TimeoutExpired as error:
        raise Failed(f"el emulador no respondió en {limit} s: {args}") from error
    if check and done.returncode != 0:
        raise Failed(f"adb {args}: {(done.stderr + done.stdout).decode(errors='replace').strip()[:400]}")
    return done.stdout if binary else done.stdout.decode("utf-8", errors="replace").replace("\r\n", "\n")


def shell(command, check=True, limit=60):
    return adb("shell", command, check=check, limit=limit)


def run_as(command):
    """A single command within the folder of Tension, without quotes in it."""
    return shell(f"run-as {PACKAGE} sh -c '{command}'")


# Tension

def close():
    """Like when the system kills it."""
    shell(f"am force-stop {PACKAGE}")


def launch():
    """Waits until it is drawn. `am start -W` gives up after ten seconds, although the application does open."""
    out = shell(f"am start -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n {ACTIVITY}")
    expect("Error" not in out, f"Tension no se abrió: {out.strip()}")
    wait(lambda: any(node.get("package") == PACKAGE and label(node) for node in nodes()), LAUNCH_S,
         f"Tension no se dibujó en {LAUNCH_S} s")


def restart():
    close()
    launch()


def pull_database():
    """A copy of what is saved now."""
    FOLDER.mkdir(parents=True, exist_ok=True)
    for suffix in ("", "-wal", "-shm"):
        target = FOLDER / f"actual.db{suffix}"
        target.unlink(missing_ok=True)
        data = adb("exec-out", "run-as", PACKAGE, "cat", f"databases/{DATABASE}{suffix}", check=False, binary=True)
        if data and not data.startswith((b"cat:", b"run-as:")):
            target.write_bytes(data)
    return FOLDER / "actual.db"


def query(sql):
    """Rows of what Tension has saved now."""
    database = sqlite3.connect(pull_database())
    try:
        return database.execute(sql).fetchall()
    finally:
        database.close()


def keep_base():
    """The data of now, to start each case from them."""
    close()
    database = sqlite3.connect(pull_database())
    BASE.unlink(missing_ok=True)
    copy = sqlite3.connect(BASE)
    try:
        database.backup(copy)
    finally:
        copy.close()
        database.close()


def seed(sql=()):
    """Closes Tension and replaces all it has saved with the base plus [sql]."""
    close()
    path = FOLDER / "sembrada.db"
    path.write_bytes(BASE.read_bytes())
    database = sqlite3.connect(path)
    try:
        for statement in sql:
            database.execute(statement)
        database.commit()
        broken = database.execute("PRAGMA foreign_key_check").fetchall()
        expect(not broken, f"los datos sembrados tienen claves rotas: {broken[:3]}")
        database.execute("PRAGMA journal_mode = DELETE")
    finally:
        database.close()
    adb("push", path, f"{REMOTE}/tension.db")
    shell(f"chmod 644 {REMOTE}/tension.db")
    run_as(f"rm -f databases/{DATABASE}-wal databases/{DATABASE}-shm; cp {REMOTE}/tension.db databases/{DATABASE}")


# Screen

def wait(condition, limit=6.0, failure=None):
    """What [condition] returns once it is true. After [limit] seconds, fails with [failure] or returns `None`."""
    end = time.time() + limit
    while True:
        value = condition()
        if value:
            return value
        if time.time() > end:
            break
        time.sleep(0.15)
    if failure:
        raise Failed(failure)
    return None


def nodes():
    """Every node on the screen. It cannot be read while something moves, so it tries again."""
    dump = f"{REMOTE}/ui.xml"
    for _ in range(8):
        # Deleted first: a failed dump would leave the previous one.
        xml = shell(f"rm -f {dump}; uiautomator dump {dump} >/dev/null 2>&1; cat {dump}", check=False)
        if xml.startswith("<?xml"):
            return list(ElementTree.fromstring(xml).iter("node"))
        time.sleep(0.3)
    raise Failed("la pantalla no deja de moverse: no se pudo leer")


def label(node):
    return node.get("text") or node.get("content-desc") or ""


def texts():
    return [label(node) for node in nodes() if label(node)]


def bounds(node):
    return tuple(map(int, re.findall(r"\d+", node.get("bounds"))))


def center(node):
    left, top, right, bottom = bounds(node)
    return (left + right) // 2, (top + bottom) // 2


def matching(text, exact=True):
    """The nodes with [text], also as a description. Fields are left out."""
    return [node for node in nodes() if node.get("class") != FIELD and any(
        value and (value == text if exact else text in value) for value in (node.get("text"), node.get("content-desc")))]


def see(text, exact=True, limit=6.0):
    """Waits for [text] and returns its first node."""
    return wait(lambda: matching(text, exact), limit, f"no aparece '{text}'")[0]


def tap(text, exact=True):
    shell("input tap {} {}".format(*center(see(text, exact))))


def go(section):
    """Opens a section of the bottom bar: Inicio, Diccionario, Historial, Métricas or Ajustes."""
    see(section)
    # The title of the screen may be the same word: the bar is what is lowest.
    shell("input tap {} {}".format(*center(max(matching(section), key=lambda node: bounds(node)[1]))))
    time.sleep(0.4)


def scroll_to(text, exact=True, tries=12):
    """Moves down until [text] is seen."""
    for _ in range(tries):
        if matching(text, exact):
            return
        shell("input swipe 540 1700 540 700 300")
    raise Failed(f"no aparece '{text}' al bajar")


def back():
    shell("input keyevent 4")
    time.sleep(0.4)


def write(text, field=0):
    """Fills a field with ASCII [text]. Android loses a letter now and then, so it is read again."""
    def fields():
        return [node for node in nodes() if node.get("class") == FIELD]
    for _ in range(3):
        wait(lambda: len(fields()) > field, failure=f"no hay un campo {field}")
        target = fields()[field]
        shell("input tap {} {}".format(*center(target)))
        if target.get("text"):
            shell("input keyevent 123; input keyevent " + " ".join(["67"] * len(target.get("text"))))
        shell(f"input text '{text.replace(' ', '%s')}'")
        if wait(lambda: fields()[field].get("text") == text, 2):
            return
    raise Failed(f"no se pudo escribir '{text}'")


def screenshot(name):
    path = FOLDER / f"{re.sub(r'[^A-Za-z0-9-]+', '_', name)}.png"
    path.write_bytes(adb("exec-out", "screencap", "-p", binary=True))
    return path
