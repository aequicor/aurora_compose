"""Exercise the installed Aurora sample in a dedicated emulator, without desktop input.

Run with ANDROID_SERIAL=emulator-... and adb on PATH. The sample expects a Russian
portrait gallery and a software keyboard. The test never targets physical devices.
"""
import os
from pathlib import Path
import re
import subprocess
import time
from xml.etree import ElementTree as ET


SERIAL = os.environ["ANDROID_SERIAL"]
OUT = Path("build/reports/agent-chat-android")
PACKAGE = "ru.aequicor"


def adb(*args, binary=False):
    return subprocess.check_output(
        ["adb", "-s", SERIAL, *map(str, args)], text=not binary, timeout=45
    )


def shell(*args):
    return adb("shell", *args).strip()


def snapshot(name):
    (OUT / f"{name}.png").write_bytes(adb("exec-out", "screencap", "-p", binary=True))


def read(*, windows=False):
    # A non-focusable Compose popup stays outside the focused window while the IME is active.
    flags = ["--windows"] if windows else []
    shell("uiautomator", "dump", *flags, "/data/local/tmp/aurora-chat.xml")
    xml = adb("exec-out", "cat", "/data/local/tmp/aurora-chat.xml", binary=True)
    (OUT / "last.xml").write_bytes(xml)
    return [e.attrib for e in ET.fromstring(xml).iter("node") if e.get("package") == PACKAGE]


def bounds(node):
    return tuple(map(int, re.findall(r"\d+", node["bounds"])))


def find(label, contains=False, timeout=15, *, windows=False):
    deadline = time.monotonic() + timeout
    while True:
        nodes = read(windows=windows)
        for node in nodes:
            if any((label in text if contains else label == text)
                   for text in [node["text"], node["content-desc"]]):
                return node
        if time.monotonic() >= deadline:
            raise AssertionError((label, [n["text"] or n["content-desc"] for n in nodes if n["text"] or n["content-desc"]]))
        time.sleep(.15)


def tap(label, contains=False, *, windows=False):
    x, y, right, bottom = bounds(find(label, contains, windows=windows))
    shell("input", "tap", (x + right) // 2, (y + bottom) // 2)


def open_quote_details(quote):
    left, top, right, bottom = bounds(quote)
    x, y = (left + right) // 2, (top + bottom) // 2
    shell("input", "swipe", x, y, x, y, 750)
    find("Удалить цитату")


def tap_last(label):
    # The file name also occurs in the transcript. The second card belongs to the draft.
    find(label)
    node = [item for item in read() if label in (item["text"], item["content-desc"])][-1]
    x, y, right, bottom = bounds(node)
    shell("input", "tap", (x + right) // 2, (y + bottom) // 2)


def check_input_alignment(text):
    # The IME can pan the gallery between two dumps. Compare the two hit areas
    # in one tree and require a second stable frame with the keyboard visible.
    previous = None
    deadline = time.monotonic() + 24
    while time.monotonic() < deadline:
        nodes = read()
        field = next((bounds(n) for n in nodes if n["text"] == text), None)
        send = next((bounds(n) for n in nodes if n["content-desc"] == "Отправить"), None)
        shown = "mInputShown=true" in shell("dumpsys", "input_method")
        if field and send and shown:
            assert send[1] <= (field[1] + field[3]) / 2 <= send[3], (field, send)
            assert field[1] <= (send[1] + send[3]) / 2 <= field[3], (field, send)
            if previous == (field, send):
                print("IME field and send", field, send, flush=True)
                return
            previous = field, send
        else:
            previous = None
    raise AssertionError(("No stable composer with IME", previous))


def check_copy():
    tap("Отменить правку")
    tap("Повторить правку")
    tap("Повернуть на 90°")
    find("320 × 600", contains=True)
    snapshot("rotated")
    tap("Сохранить копию")
    find("Качество PNG")
    tap("Сниженное")
    find("320 × 600", contains=True)
    snapshot("export")
    tap_last("Сохранить копию")
    find("Имя файла")
    tap("Сохранить")
    find("Убрать файл Results - Копия.png")
    # Saving returns focus to the draft. Expose the full transcript before
    # asserting that the original was preserved behind the floating toolbar.
    if "mInputShown=true" in shell("dumpsys", "input_method"):
        shell("input", "keyevent", "KEYCODE_BACK")
    find("Results.png")
    snapshot("copy")
    tap("Палитра Aurora")
    tap("Aurora · Монохромная")
    find("Убрать файл Results - Копия.png")
    snapshot("mono")
    tap("Тёмная тема")
    find("Убрать файл Results - Копия.png")
    snapshot("mono-dark")
    tap("Светлая тема")
    tap("Палитра Aurora")
    tap("Aurora Classic")


def edit_attachment():
    tap("Состояние, Диалог")
    tap("Вложения")
    find("Убрать файл Results.png")
    items = read()
    # The attachment belongs to the answer, the second preview to the input.
    preview = [bounds(e) for e in items if e["text"] == "Results.png"]
    timestamp = [bounds(e) for e in items if e["text"] == "10:25"]
    assert timestamp and len(preview) == 2, (timestamp, preview)
    assert timestamp[0][1] > min(e[3] for e in preview), (timestamp, preview)
    snapshot("files")
    tap_last("Results.png")
    tap("Редактировать изображение")
    tap("Стрелка")
    x, y, right, bottom = bounds(find("Холст редактора"))
    dx, dy = right - x, bottom - y
    shell("input", "swipe", x + dx // 4, y + dy * 2 // 3, x + dx * 3 // 4, y + dy // 3, 480)
    find("Отменить правку")
    snapshot("arrow")
    check_copy()


def verify_settings():
    # Each segment opens its own step. The centre of the entire toolbar
    # is the model, so use the accessible name of the intended segment.
    tap("Движок, AI Studio")
    find("1 из 3")
    snapshot("settings")
    tap("AI Studio")
    find("2 из 3")
    snapshot("settings-model")
    shell("input", "keyevent", "KEYCODE_BACK")
    find("1 из 3")
    shell("input", "keyevent", "KEYCODE_BACK")
    find("Сообщение")
    tap("Модель, Aurora")
    find("2 из 3")
    shell("input", "keyevent", "KEYCODE_ESCAPE")
    find("Сообщение")
    tap("Модель, Aurora")
    find("2 из 3")
    tap("Aurora")
    find("3 из 3")
    snapshot("settings-reasoning")
    tap("Высокий")
    find("Уровень рассуждения, Высокий")
    snapshot("settings-confirmed")
    tap("Уровень рассуждения, Высокий")
    find("3 из 3")
    tap("Обычный")
    find("Уровень рассуждения, Обычный")


def run():
    assert re.fullmatch(r"emulator-\d+", SERIAL)
    assert shell("getprop", "ro.kernel.qemu") == "1" or shell("getprop", "ro.boot.qemu") == "1"
    shell("am", "start", "-W", "-S", "-n", PACKAGE + "/.MainActivity")
    tap("Открыть меню")
    tap("Поиск по каталогу")
    shell("input", "text", "AgentChat")
    tap("Агентский чат")
    find("Ход работы", contains=True)
    snapshot("chat")
    # Work in the expanded sample so the gallery's documentation does not scroll
    # the settings bar off screen when Android pans to the software keyboard.
    tap("Развернуть экран")
    find("Настройки агента")
    snapshot("expanded")
    # A phone has no spare 48dp outside the reading rail. Hold and release the text,
    # then verify that the selected text survives dismissal of the OS selection toolbar.
    x, y, right, bottom = bounds(find("Проверь план релиза", contains=True))
    cx, cy = x + (right - x) // 3, y + (bottom - y) // 4
    shell("input", "swipe", cx, cy, cx, cy, 820)
    find("Копировать выделенное")
    snapshot("message-menu")
    tap("Цитировать")
    quoted = find("план")
    snapshot("quoted-word")
    open_quote_details(quoted)
    snapshot("quoted-word-actions")
    tap("Удалить цитату")
    find("Прикрепить файл")
    assert not any(node["text"] == "план" for node in read())
    tap("Сообщение")
    shell("input", "text", "Chat123")
    check_input_alignment("Chat123")
    snapshot("keyboard")
    tap("Отправить")
    find("Сообщение получено", contains=True)
    snapshot("reply")
    if "mInputShown=true" in shell("dumpsys", "input_method"):
        shell("input", "keyevent", "KEYCODE_BACK")
    tap("Прикрепить файл")
    tap("Выбрать файл")
    time.sleep(.75)
    snapshot("picker")
    assert "documentsui" in shell("dumpsys", "window", "windows").lower()
    shell("input", "keyevent", "KEYCODE_BACK")
    find("Прикрепить файл")
    verify_settings()
    edit_attachment()
    (OUT / "failure.png").unlink(missing_ok=True)
    print("PASS Android: message hold, IME, send, reply, picker cancellation, three settings steps, Back, touch edit, PNG copy, both palettes and modes")


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    try:
        run()
    except Exception:
        if re.fullmatch(r"emulator-\d+", SERIAL):
            snapshot("failure")
        raise
