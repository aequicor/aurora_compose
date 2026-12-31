#!/usr/bin/env python3
"""Run the fixture on a named, disposable emulator without touching an attached phone."""
import argparse
from pathlib import Path
import re
import subprocess
import time
import xml.etree.ElementTree as ET

parser = argparse.ArgumentParser()
parser.add_argument("--emulator", required=True)
parser.add_argument("--avd", required=True)
parser.add_argument("apps", nargs="+", type=Path)
args = parser.parse_args()
if not re.fullmatch(r"emulator-\d+", args.emulator):
    raise SystemExit("An explicit emulator is required")


def adb(*command, binary=False):
    data = subprocess.check_output(["adb", "-s", args.emulator, *command], timeout=90)
    return data if binary else data.decode("utf-8").strip()


if adb("emu", "avd", "name").splitlines()[0] != args.avd:
    raise SystemExit("Unexpected emulator")


def nodes():
    result = adb("exec-out", "uiautomator", "dump", "/dev/tty")
    if "</hierarchy>" not in result:
        return []
    root = ET.fromstring(result[:result.index("</hierarchy>") + len("</hierarchy>")])
    return [n.attrib for n in root.iter("node") if n.attrib.get("package") == "example.login"]


def find(label=None, editor=None):
    timeout = time.monotonic() + 15
    while time.monotonic() < timeout:
        ui = nodes()
        if editor is not None:
            inputs = [n for n in ui if n["class"].endswith("EditText")]
            if len(inputs) > editor:
                return inputs[editor]
        for n in ui:
            if label is not None and label in (n["text"], n["content-desc"]):
                return n
        time.sleep(.2)
    raise AssertionError((label, editor, [(n["text"], n["content-desc"]) for n in ui]))


def tap(n):
    x1, y1, x2, y2 = map(int, re.findall(r"\d+", n["bounds"]))
    assert x2 > x1 and y2 > y1
    adb("shell", "input", "tap", str((x1+x2)//2), str((y1+y2)//2))
    time.sleep(.42)


def type_in(index, value):
    tap(find(editor=index))
    adb("shell", "input", "text", value)
    time.sleep(.45)
    status = adb("shell", "dumpsys", "input_method")
    if "mInputShown=true" in status or "mIsInputViewShown=true" in status:
        adb("shell", "input", "keyevent", "KEYCODE_BACK")
        time.sleep(.4)


def save(name):
    (destination / (name + ".png")).write_bytes(adb("exec-out", "screencap", "-p", binary=True))


for app in args.apps:
    apk = app / "androidApp/build/outputs/apk/debug/androidApp-debug.apk"
    destination = app / "ui/build/android-login"
    destination.mkdir(exist_ok=True, parents=True)
    assert "Success" in adb("install", "-r", "-t", str(apk))
    adb("shell", "am", "force-stop", "example.login")
    adb("shell", "am", "start", "-W", "-n", "example.login/.LoginActivity")
    try:
        find("Вход")
        save("initial")
        tap(find("Войти"))
        find("Введите имя")
        save("name-error")
        if (app / ".aurora/mode").is_file() and (app / ".aurora/mode").read_text().strip() == "coexist":
            type_in(2, "Laptop")
            assert "Laptop" in find(editor=2)["text"]
        type_in(0, "Ada")
        tap(find("Войти"))
        find("Введите пароль")
        save("password-error")
        type_in(1, "demo")
        save("ready")
        tap(find("Войти"))
        find("Кабинет")
        find("Ada")
        save("destination")
        tap(find("Выйти"))
        find("Вход")
        assert "Ada" in find(editor=0)["text"]
        assert "demo" not in find(editor=1)["text"]
        tap(find("Войти"))
        find("Введите пароль")
        save("cleared")
        print("PASS", app.name, flush=True)
    except Exception:
        save("failure")
        raise
