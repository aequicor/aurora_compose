"""Offline Notes demo in the Russian Aurora gallery on the named, disposable emulator."""
import re
import time

from agent_chat import SERIAL, OUT, PACKAGE, bounds, find, read, shell, tap, snapshot


def middle(node):
    l, t, r, b = bounds(node)
    return (l+r)//2, (t+b)//2


def step_count():
    labels = [node['text'] for node in read()]
    positions = [int(label.split()[0]) for label in labels if re.fullmatch(r"\d+ / 35", label)]
    assert len(positions) == 1, labels[:24]
    return positions[0]


def run():
    assert re.fullmatch(r"emulator-\d+", SERIAL)
    assert shell("getprop", "ro.kernel.qemu") == "1" or shell("getprop", "ro.boot.qemu") == "1"
    shell("am", "start", "-W", "-S", "-n", PACKAGE + "/.MainActivity")
    tap("Открыть меню")
    tap("Поиск по каталогу")
    shell("input", "text", "AgentChat")
    tap("Агентский чат")
    tap("Развернуть экран")
    tap("Состояние, Диалог")
    for _ in range(7):
        if any(n["text"] == "AI mock" for n in read()):
            break
        shell("input", "swipe", 650, 1570, 650, 685, 470)
    tap("AI mock")
    find("1 / 35")
    snapshot("notes-start")
    play = middle(find("Запустить"))
    x, y = middle(find("Следующий шаг"))
    for _ in range(5):
        shell("input", "tap", x, y)
        time.sleep(.4)
    find("6 / 35")
    find("Размышления")
    find("Заметки уже загружены", contains=True)
    snapshot("notes-thinking")
    shell("input","tap", *play)
    time.sleep(.77)
    shell("input","tap", *play)
    find("Продолжить")
    first = step_count()
    time.sleep(1.45)
    assert first == step_count(), "Playback continued after Pause"
    tap("Скорость")
    find("2×")
    snapshot("notes-paused")
    tap("К итогу")
    find("35 / 35")
    find("21/21", contains=True)
    snapshot("notes-end")
    assert middle(find("Повторить")) == play
    shell("input", "tap", *play)
    time.sleep(.34)
    shell("input", "tap", *play)
    find("Продолжить")
    assert step_count() < first
    snapshot("notes-restarted")
    (OUT / "notes-failure.png").unlink(missing_ok=True)
    print("PASS Android 35 steps, Thinking, pause, speed, final answer and replay")


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    try:
        run()
    except Exception:
        if re.fullmatch(r"emulator-\d+", SERIAL):
            snapshot("notes-failure")
        raise
