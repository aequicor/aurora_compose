"""Real touch targets and hardware editing commands in a disposable, Russian Android emulator."""
import json
import re
import time

from agent_chat import SERIAL, OUT, PACKAGE, bounds, find, read, shell, tap, snapshot


def combo(*names):
    shell("input", "keycombination", *["KEYCODE_" + name for name in names])
    time.sleep(.45)


def land(right=False):
    # Both targets are in the editor. The height of the reference may change with wrapping.
    nodes = read()
    draft = next(x for x in nodes if "Проверка релиза" in x["text"] and "Android" in x["text"])
    left, _, end, _ = bounds(draft)
    remove = next(x for x in nodes if "Удалить цитату" in x["content-desc"])
    _, top, _, bottom = bounds(remove)
    shell("input", "tap", end - 16 if right else left + 5, (top + bottom) // 2)
    time.sleep(.65)


def assert_text(quoted):
    nodes = read()
    value = next(n["text"] for n in nodes if "Проверка релиза" in n["text"] and "Android" in n["text"])
    assert "�" not in value and "Осталось проверить" in value, value
    assert any(n["content-desc"] == "Удалить цитату" for n in nodes) == quoted
    if not quoted:
        assert value == "Проверка релиза\nОсталось проверить Android.", value


def verify_round_trip():
    """Observe the displayed input, including wrapped text and a real IME."""
    frames = {}

    def word(right):
        combo("CTRL_LEFT", "SHIFT_LEFT", "DPAD_RIGHT" if right else "DPAD_LEFT")

    def capture(label):
        time.sleep(.3)
        nodes = read()
        field = next(n for n in nodes if "Проверка релиза" in n["text"] and "Android" in n["text"])
        remove = next(n for n in nodes if n["content-desc"] == "Удалить цитату")
        frames[label] = [bounds(field), bounds(remove), field["text"]]
        snapshot("roundtrip-" + label)

    land(True)
    combo("CTRL_LEFT", "MOVE_END")
    for _ in range(4):
        word(False)
    capture("open")
    word(False)
    capture("share")
    word(True)
    capture("back")
    combo("CTRL_LEFT", "C")
    time.sleep(2.2)
    capture("copy")
    word(False)
    capture("more")
    land()
    word(True)
    capture("quote")
    word(True)
    capture("word")
    word(False)
    capture("return")
    combo("CTRL_LEFT", "X")
    time.sleep(.8)
    assert_text(False)
    combo("CTRL_LEFT", "Z")
    assert_text(True)
    capture("undo")
    (OUT / "roundtrip.json").write_text(json.dumps(frames, ensure_ascii=False))
    assert all(frame == frames["open"] for frame in frames.values()), frames


def run():
    assert re.fullmatch(r"emulator-\d+", SERIAL)
    assert shell("getprop", "ro.kernel.qemu") == "1" or shell("getprop", "ro.boot.qemu") == "1"
    shell("am", "start", "-W", "-S", "-n", PACKAGE + "/.MainActivity")
    tap("Открыть меню")
    tap("Поиск по каталогу")
    shell("input", "text", "ChatReference")
    tap("Цитата в чате")
    find("Цитата в чате | ChatReference")
    find("Удалить цитату")
    verify_round_trip()
    land()
    snapshot("reference-left")
    combo("CTRL_LEFT", "A")
    snapshot("reference-all")
    combo("SHIFT_LEFT", "DPAD_LEFT")
    snapshot("reference-less")
    land(True)
    snapshot("reference-right")
    combo("SHIFT_LEFT", "DPAD_LEFT")
    snapshot("reference-selected")
    shell("input", "keyevent", "KEYCODE_DEL")
    time.sleep(.5)
    assert_text(False)
    snapshot("reference-delete")
    combo("CTRL_LEFT", "Z")
    assert_text(True)
    snapshot("reference-undo")
    combo("CTRL_LEFT", "SHIFT_LEFT", "Z")
    assert_text(False)
    combo("CTRL_LEFT", "Z")
    assert_text(True)
    land()
    combo("CTRL_LEFT", "SHIFT_LEFT", "DPAD_RIGHT")
    snapshot("reference-word")
    shell("input", "keyevent", "KEYCODE_DEL")
    time.sleep(.45)
    assert_text(False)
    combo("CTRL_LEFT", "Z")
    assert_text(True)
    (OUT / "reference-failure.png").unlink(missing_ok=True)
    print("PASS Android reference touch, select all, Shift, word round trips, copy, cut, delete, undo and redo with the IME visible")


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    try:
        run()
    except Exception:
        if re.fullmatch(r"emulator-\d+", SERIAL):
            snapshot("reference-failure")
        raise
