"""Open a sent reply on a dedicated Russian portrait emulator running the Aurora sandbox."""
import re
import time

from agent_chat import OUT, PACKAGE, SERIAL, bounds, find, read, shell, snapshot, tap

SOURCE = "Перейти к исходному сообщению"


def open_chat():
    shell("am", "start", "-W", "-S", "-n", PACKAGE + "/.MainActivity")
    tap("Открыть меню")
    tap("Поиск по каталогу")
    shell("input", "text", "AgentChat")
    tap("Агентский чат")
    tap("Развернуть экран")
    tap("Состояние, Диалог")
    time.sleep(.5)
    shell("input", "keyevent", "KEYCODE_MOVE_END")
    time.sleep(.3)
    shell("input", "keyevent", "KEYCODE_ENTER")
    find("Состояние, Ответ в ленте")


def enter_source(mode, icon=False):
    link = find(SOURCE, contains=True)
    left, top, right, bottom = bounds(link)
    density = int(re.findall(r"density: (\d+)", shell("wm", "density"))[-1]) / 160
    assert bottom - top >= 48 * density - 1
    assert not any(n["text"] == "10:25" for n in read())
    snapshot("sent-" + mode + "-open")
    x = right - round(11 * density) if icon else left + round(33 * density)
    shell("input", "tap", x, (top + bottom) // 2)
    # Never wait for an accessibility dump while tracking intermediate frames.
    for label, delay in [("first", .06), ("approach", .12), ("lit", .34), ("hold", .23), ("rest", 1.50)]:
        time.sleep(delay)
        snapshot("sent-" + mode + "-" + label)
    original = bounds(find("10:25"))
    header = bounds(find("Настройки агента"))
    footer = bounds(find("Прикрепить файл"))
    assert original[1] > header[3] and original[3] < footer[1], (original, header, footer)
    assert not any(n["content-desc"].startswith(SOURCE) for n in read())
    print("Source", mode, original, "between", header[3], footer[1])
    return original


def return_to_tail():
    tap("К последнему сообщению")
    time.sleep(1.1)
    return bounds(find(SOURCE, contains=True))


def run():
    assert re.fullmatch(r"emulator-\d+", SERIAL)
    assert shell("getprop", "ro.kernel.qemu") == "1" or shell("getprop", "ro.boot.qemu") == "1"
    open_chat()
    light = enter_source("light")
    left, top, right, bottom = return_to_tail()
    x, y = (left + right) // 2, (top + bottom) // 2
    shell("input", "swipe", x, y, x, y + 100, 460)
    time.sleep(.85)
    moved = bounds(find(SOURCE, contains=True))
    assert moved[1] > top + 3, (top, moved)
    snapshot("sent-drag")
    return_to_tail()
    tap("Тёмная тема")
    time.sleep(.9)
    dark = enter_source("dark", icon=True)
    assert abs(light[1] - dark[1]) <= 1
    return_to_tail()
    tap("Светлая тема")
    print("PASS Android text, quote glyph, drag, highlight and tail in two themes")


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    run()
