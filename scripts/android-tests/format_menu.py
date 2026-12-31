"""An Android tap followed by the first hardware key in the formatting popup."""
import json
import re
import time

from agent_chat import PACKAGE, OUT, SERIAL, bounds, find, read, shell, snapshot, tap
from quote_shortcuts import combo

COMMANDS = (
    "Полужирный", "Курсив", "Подчёркивание", "Зачёркивание", "Код", "Ссылка", "Список",
    "Нумерованный список", "Список с флажками", "Цитата Markdown", "Заголовок 1",
    "Заголовок 2", "Заголовок 3", "Обычный абзац", "Увеличить отступ", "Уменьшить отступ",
    "Снять оформление текста", "Отменить правку", "Повторить правку",
)


def run():
    assert re.fullmatch(r"emulator-\d+", SERIAL)
    assert shell("getprop", "ro.kernel.qemu") == "1" or shell("getprop", "ro.boot.qemu") == "1"
    shell("am", "start", "-W", "-S", "-n", PACKAGE + "/.MainActivity")
    tap("Открыть меню")
    tap("Поиск по каталогу")
    shell("input", "text", "AgentChat")
    tap("Агентский чат")
    tap("Развернуть экран")
    find("Настройки агента")
    tap("Сообщение")
    shell("input", "text", "Release")
    find("Release")
    combo("CTRL_LEFT", "A")
    snapshot("touch-edit-selection")
    tap("Форматирование", windows=True)
    find("Полужирный")
    frames = {}

    def visible(name):
        time.sleep(.65)
        # UI Automator puts the accessible click action on the parent and
        # the untruncated label on its child. Measure the text node itself.
        labels = [(n["text"], bounds(n)) for n in read() if n["text"] in COMMANDS]
        assert labels, name
        frames[name] = labels
        (OUT / "format-android.json").write_text(json.dumps(frames, ensure_ascii=False, indent=2))
        snapshot("touch-edit-" + name)
        return labels

    top = visible("top")
    assert top[0][0] == COMMANDS[0]
    shell("input", "keyevent", "KEYCODE_MOVE_END")
    end = visible("end")
    assert end[-1][0] == COMMANDS[-1], "The first End after touching the button was lost"
    shell("input", "keyevent", "KEYCODE_MOVE_HOME")
    home = visible("home")
    assert home == top, (home, top)
    start = home[0][1][1]
    bottom = home[-1][1][3]
    x = (home[0][1][0] + home[0][1][2]) // 2
    for i in range(len(COMMANDS)):
        shell("input", "swipe", x, bottom - 42, x, start + 48, 320)
        tail = visible("scroll-" + str(i))
        if tail == end:
            break
    assert tail == end, (tail, end)
    shell("input", "keyevent", "KEYCODE_ESCAPE")
    find("Release")
    snapshot("touch-edit-restored")
    shell("input", "text", "Next")
    find("Next")
    assert not any("Release" in node["text"] for node in read())
    snapshot("touch-edit-replaced")
    print("PASS Android IME, selected text, first End after tap, Home, touch scroll, Escape and replacement")


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    run()
