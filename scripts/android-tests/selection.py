"""Check AuroraCheckbox and AuroraSwitch in a Russian portrait Android gallery.

Set ANDROID_SERIAL to an isolated emulator with the debug APK installed.
The preview, its settings and the state selector must fit on one screen.
"""
import re
import time

from agent_chat import OUT, PACKAGE, SERIAL, bounds, find, read, shell, snapshot, tap


def live_control(label):
    # Android exposes the checkable row and its text as separate nodes.
    # Identify the first labelled control above the usage examples. Exclude
    # the label editor, which displays the same string in an EditText.
    nodes = read()
    for text in nodes:
        if text["text"] != label or text["class"] != "android.widget.TextView":
            continue
        left, top, right, bottom = bounds(text)
        for row in nodes:
            if row["checkable"] == "true":
                x, y, r, b = bounds(row)
                if x <= left and r >= right and y <= top and b >= bottom:
                    return row, ((left + right) // 2, (top + bottom) // 2)
    raise AssertionError(f"No checkable preview with label {label!r}")


def check_control(component, title, label, off, on):
    shell("am", "start", "-W", "-S", "-n", PACKAGE + "/.MainActivity")
    tap("Открыть меню")
    tap("Поиск по каталогу")
    shell("input", "text", "Aurora" + component)
    tap(title)
    find(title + " | " + component)
    selector = bounds(find("Состояние, " + off))
    control, caption = live_control(label)
    frame = bounds(control)
    density = int(shell("wm", "density").split()[-1]) / 160
    assert frame[3] - frame[1] >= round(48 * density), frame
    glyph = frame[0] + round(9 * density), (frame[1] + frame[3]) // 2

    def check(step, state, checked, enabled=True):
        assert bounds(find("Состояние, " + state)) == selector, step
        row, current = live_control(label)
        assert bounds(row) == frame and current == caption, step
        assert row["enabled"] == str(enabled).lower(), step
        if checked is not None:
            assert row["checked"] == str(checked).lower(), step
        time.sleep(.35)
        snapshot(f"selection-{component}-{step}")

    check("off", off, False)
    shell("input", "tap", *caption)
    check("on", on, True)
    shell("input", "tap", *glyph)
    check("restored", off, False)
    tap("enabled")
    disabled = "Отключено" if component == "Checkbox" else off
    check("disabled", disabled, False, enabled=False)
    shell("input", "tap", *caption)
    check("locked", disabled, False, enabled=False)
    tap("enabled")
    check("enabled", off, False)
    if component == "Checkbox":
        tap("indeterminate")
        check("partial", "Частично", None)
        shell("input", "tap", *glyph)
        check("all", on, True)
    print("PASS", component, "selector", selector, "control", frame, flush=True)


if __name__ == "__main__":
    assert re.fullmatch(r"emulator-\d+", SERIAL)
    assert any(shell("getprop", key) == "1" for key in ("ro.kernel.qemu", "ro.boot.qemu"))
    OUT.mkdir(parents=True, exist_ok=True)
    check_control("Switch", "Переключатель", "Автозапуск", "Выключено", "Включено")
    check_control("Checkbox", "Флажок", "Включить файлы", "Снят", "Отмечен")
