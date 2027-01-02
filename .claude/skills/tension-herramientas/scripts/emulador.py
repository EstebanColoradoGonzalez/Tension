"""Everything a story does in the emulator, with a limit of time. Never use adb by hand.

Usage:
  python emulador.py encender [--esperar MIN]          starts it and installs the APKs of `verificar.py completo`
  python emulador.py instrumentadas [ClaseTest ...]    runs the instrumented tests; without classes, all of them
  python emulador.py recorrer guion.py                 runs the cases that the walk declares (see movil.py)
  python emulador.py apagar
"""

import argparse
import re
import runpy
import subprocess
import sys
import time

import movil
import verificar
from common import (
    INSTRUMENTED, PACKAGE, PROJECT, SOURCES, VERIFIED, current, fail, fingerprint, free_memory_gb, load_json, save_json,
    stay_awake,
)
from movil import FOLDER, SERIAL, Failed, adb, close, launch, see, seed, shell, tap, wait, write

AVD = "Medium_Phone_API_35"
STATE = FOLDER / "estado.json"
APKS = [PROJECT / "app/build/outputs/apk/debug/app-debug.apk",
        PROJECT / "app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk"]
NEEDED_GB = 5.0
"""It takes up to 4 GB. Starting with less made Windows run out of memory, and everything was stopped."""
BOOT_S = 150
INSTRUMENTED_S = 540  # The 179 of HU-58 take about two minutes.
WALK_S = 600
NOISY = ["com.android.vending", "com.google.android.gms", "com.google.android.googlequicksearchbox",
         "com.google.android.apps.messaging", "com.android.chrome", "com.google.android.as", "com.google.android.rkpdapp",
         "com.google.android.youtube", "com.google.android.apps.photos", "com.google.android.apps.maps"]
"""Tension uses none of them, and right after starting they leave it without memory or processor."""
KNOWN_FAILURES = {
    "CargaRealPesoCorporalTest > given_bodyweight_sets_when_the_session_is_read_then_its_tonnage_is_the_real_load",
    "EntrenarSinDescargasTest > given_a_routine_that_stalls_when_the_microcycle_completes_then_it_counts_and_rotates",
    "EntrenarSinDescargasTest > given_a_typed_weight_when_the_next_set_opens_then_it_prefills_that_weight",
    "ProgresarSumandoRepeticionesTest > given_fewer_sets_than_planned_when_closing_then_the_session_never_consolidates",
}
"""They already failed before HU-55. Remove them from here once they are fixed."""


def pid() -> int | None:
    """The emulator that this script started, if it is still alive."""
    saved = load_json(STATE).get("pid")
    if not saved:
        return None
    if sys.platform != "win32":
        return saved if subprocess.run(["kill", "-0", str(saved)], check=False).returncode == 0 else None
    listed = subprocess.run(["tasklist", "/FI", f"PID eq {saved}", "/NH"], capture_output=True, text=True, check=False)
    return saved if "emulator" in listed.stdout.lower() else None


def kill() -> None:
    """Only the process this script started, and the one it launched."""
    if process := pid():
        if sys.platform == "win32":
            subprocess.run(["taskkill", "/PID", str(process), "/T", "/F"], capture_output=True, check=False)
        else:
            subprocess.run(["kill", str(process)], check=False)
    save_json(STATE, {})


def stop_server() -> None:
    """Only our own server: the port is fixed in movil.py."""
    subprocess.run([str(movil.sdk() / "platform-tools" / "adb"), "kill-server"], capture_output=True, check=False, timeout=20)


def boot(patience_s: float) -> None:
    verificar.release()  # Gradle and Kotlin hold about 4 GB that the emulator needs.
    if not wait(lambda: free_memory_gb() >= NEEDED_GB, max(15.0, patience_s)):
        fail(f"Hay {free_memory_gb():.1f} GB de memoria libre y hacen falta {NEEDED_GB:.0f}. Si hay otro emulador u otra "
             "sesión trabajando, usa --esperar 30 en segundo plano; no cierres lo que no iniciaste.")
    FOLDER.mkdir(parents=True, exist_ok=True)
    # A server of an earlier run may remember another emulator on this port, and then it never sees ours.
    stop_server()
    adb("start-server")
    detached = getattr(subprocess, "DETACHED_PROCESS", 0) | getattr(subprocess, "CREATE_NEW_PROCESS_GROUP", 0)
    with (FOLDER / "emulador.log").open("wb") as log:
        # -read-only: nothing done here stays in the virtual device. Other renderers failed to start in this machine.
        process = subprocess.Popen(
            [str(movil.sdk() / "emulator" / "emulator"), "-avd", AVD, "-port", str(movil.PORT), "-memory", "3072",
             "-cores", "6", "-read-only", "-no-snapshot", "-no-window", "-no-audio", "-no-boot-anim", "-gpu", "swiftshader_indirect"],
            stdout=log, stderr=log, stdin=subprocess.DEVNULL, creationflags=detached,
        )
    save_json(STATE, {"pid": process.pid})
    if not wait(lambda: process.poll() is not None
                or shell("getprop sys.boot_completed", check=False).strip() == "1", BOOT_S):
        kill()
        fail(f"El emulador no arrancó en {BOOT_S} s y se cerró. Mira {FOLDER.as_posix()}/emulador.log")
    if process.poll() is not None:
        save_json(STATE, {})
        fail(f"El emulador se cerró al arrancar. ¿Existe el AVD {AVD}? Mira {FOLDER.as_posix()}/emulador.log")
    for package in NOISY:
        shell(f"pm disable-user --user 0 {package}", check=False)
    for scale in ("window_animation_scale", "transition_animation_scale", "animator_duration_scale"):
        shell(f"settings put global {scale} 0")
    shell("settings put global heads_up_notifications_enabled 0")
    # With the computer busy, "System UI isn't responding" covers Tension. `recorrer` finds its crashes in logcat.
    shell("settings put global hide_error_dialogs 1")


def register_profile() -> None:
    """Leaves Tension as right after installing it and filling the first screen, and keeps that as the base."""
    shell(f"pm clear {PACKAGE}")
    shell(f"pm grant {PACKAGE} android.permission.POST_NOTIFICATIONS", check=False)
    launch()
    see("Registrar", limit=30)
    write("78", field=0)
    write("1.78", field=1)
    shell("input keyevent 111")  # Hides the keyboard without going back.
    tap("Registrar")
    see("Inicio", limit=15)
    movil.keep_base()


def turn_on(patience_s: float) -> None:
    if not current(VERIFIED):
        fail("Los APK no son del código actual. Ejecuta antes: verificar.py completo")
    if not pid():
        boot(patience_s)
    started = time.time()
    for apk in APKS:
        adb("install", "-r", "-t", apk, limit=120)
    # A debug APK starts several times slower without this.
    shell(f"cmd package compile -m speed -f {PACKAGE}", check=False, limit=120)
    register_profile()
    print(f"ENCENDIDO ({SERIAL}), preparado en {time.time() - started:.0f} s, con los APK del código actual y un perfil registrado.")


def turn_off() -> None:
    was_on = pid() is not None
    if was_on:
        adb("emu", "kill", check=False)
        wait(lambda: not pid(), 20)
    kill()
    stop_server()
    print("APAGADO." if was_on else "No había ningún emulador iniciado por este script.")


def run_instrumented(classes: list[str]) -> int:
    """Prints only the failures. A run without results is a failure too, not an empty success."""
    known = {file.stem for file in (SOURCES / "androidTest").rglob("*Test.kt")}
    if unknown := [name for name in classes if name not in known]:
        fail(f"No existen: {', '.join(unknown)}")
    if not current(VERIFIED):
        fail("El código cambió desde que se generaron los APK. Ejecuta verificar.py completo y emulador.py encender.")
    before = fingerprint()
    close()
    chosen = "-e class " + ",".join(f"{PACKAGE}.{name}" for name in classes) if classes else ""
    started = time.time()
    out = shell(f"am instrument -w {chosen} {PACKAGE}.test/androidx.test.runner.AndroidJUnitRunner", check=False,
                limit=INSTRUMENTED_S)
    (FOLDER / "instrumentadas.log").write_text(out, encoding="utf-8")
    count = re.search(r"OK \((\d+) test|Tests run: (\d+)", out)
    if not count or "Process crashed" in out:
        print(out.strip()[-1500:])
        print("INSTRUMENTADAS: no terminaron.")
        return 1
    failures = {
        f"{owner.split('.')[-1]} > {test}": " / ".join(detail.strip().splitlines()[:3])[:400]
        for test, owner, detail in re.findall(r"(?ms)^\d+\) (\w+)\(([\w.]+)\)\n(.*?)(?=^\d+\) |^FAILURES)", out)
    }
    reported = re.search(r"Failures: (\d+)", out)
    new = {name: detail for name, detail in failures.items() if name not in KNOWN_FAILURES}
    unread = int(reported[1]) - len(failures) if reported else 0
    for name, detail in new.items():
        print(f"  - {name}: {detail}")
    if unread:
        print(f"  - {unread} fallos sin reconocer; mira {FOLDER.as_posix()}/instrumentadas.log")
    if not classes and (fixed := KNOWN_FAILURES - set(failures)):
        print("Ya no fallan, quítalas de KNOWN_FAILURES:", *sorted(fixed), sep="\n  ")
    total, failed = int(count[1] or count[2]), len(new) + unread
    print(f"INSTRUMENTADAS: {total} ejecutadas en {time.time() - started:.0f} s, {failed} fallos nuevos, "
          f"{len(failures) - len(new)} ya conocidos.")
    if not classes:
        save_json(INSTRUMENTED, {"fingerprint": before, "total": total, "new": failed, "known": len(failures) - len(new)})
    return 1 if failed or not total else 0


def walk(file: str) -> int:
    """Goes on after a failure, so a single run shows them all."""
    movil.CASES.clear()
    # The walk imports this very module, not a second copy of it.
    runpy.run_path(file)
    if not movil.CASES:
        fail(f"{file} no declara ningún caso con @case.")
    end, failed, skipped = time.time() + WALK_S, [], []
    for name, sql, steps in movil.CASES:
        if time.time() > end:
            skipped.append(name)
            continue
        started = time.time()
        movil.deadline = started + movil.CASE_LIMIT_S
        problem = None
        try:
            shell("logcat -c", check=False)
            if sql is not None:
                seed(sql)
                launch()
            steps()
        except Exception as error:  # Whatever a walk does wrong must not hide the other cases.
            problem = f"{error}" if isinstance(error, Failed) else f"{type(error).__name__}: {error}"
        movil.deadline = None
        crash = re.search(rf"FATAL EXCEPTION[^\n]*\n[^\n]*{re.escape(PACKAGE)}[^\n]*\n([^\n]*)", shell("logcat -d", check=False))
        if crash:
            problem = f"Tension se cerró: {crash[1][:300]}"
        print(f"{'FALLA' if problem else 'OK   '} {name} ({time.time() - started:.0f} s)", flush=True)
        if problem:
            failed.append(name)
            print(f"      {problem}")
            try:
                print(f"      En pantalla: {movil.texts()[:25]}\n      Captura: {movil.screenshot(name).as_posix()}")
            except Failed as error:
                print(f"      {error}")
    print(f"RECORRIDO: {len(movil.CASES) - len(failed) - len(skipped)} bien, {len(failed)} con fallos, "
          f"{len(skipped)} sin probar. Capturas en {FOLDER.as_posix()}")
    if skipped:
        print("Sin probar por el límite de tiempo, anótalos en el dev-record: " + "; ".join(skipped))
    return 1 if failed or skipped else 0


def main() -> int:
    parser = argparse.ArgumentParser()
    commands = parser.add_subparsers(dest="command", required=True)
    commands.add_parser("encender").add_argument("--esperar", type=float, default=0, metavar="MIN")
    commands.add_parser("apagar")
    commands.add_parser("instrumentadas").add_argument("clases", nargs="*")
    commands.add_parser("recorrer").add_argument("guion")
    args = parser.parse_args()
    stay_awake()
    try:
        if args.command == "encender":
            turn_on(args.esperar * 60)
            return 0
        if args.command == "apagar":
            turn_off()
            return 0
        if not pid():
            fail("El emulador no está encendido. Ejecuta antes: emulador.py encender")
        return run_instrumented(args.clases) if args.command == "instrumentadas" else walk(args.guion)
    except Failed as error:
        fail(str(error))


if __name__ == "__main__":
    sys.exit(main())
