"""Exercise touch gestures in the Aurora gallery on an explicitly selected test emulator."""
import re
import time
from agent_chat import SERIAL, OUT, PACKAGE, bounds, find, read, shell, tap, snapshot


def midpoint(node):
    x, y, right, bottom = bounds(node)
    return (x+right)//2, (y+bottom)//2


def fixed_click(label, contains=False):
    def target():
        # The whole bubble shares the history header's accessible description. Touch
        # the text line itself, not the center of a multi-paragraph message.
        candidate = find(label, contains)
        # The preview also contains a property editor for the same heading.
        if label in ("Ход работы", "Размышления"):
            return next(item for item in read()
                        if item["class"] == "android.widget.TextView" and label in item["text"])
        return candidate
    box = target()
    x, y = midpoint(box)
    shell("input", "tap", x, y)
    other = target()
    top = bounds(box)[1]
    new = bounds(other)[1]
    print(label, top, new, flush=True)
    assert abs(top-new) <= 1, (label, top, new)
    l, t, r, b = bounds(other)
    assert l <= x < r and t <= y < b


def run():
    assert re.fullmatch(r"emulator-\d+", SERIAL)
    assert shell("getprop", "ro.kernel.qemu") == "1" or shell("getprop","ro.boot.qemu") == "1"
    shell("am","start","-W","-S","-n", PACKAGE + "/.MainActivity")
    # The landing page is the newest component. Open the target through
    # the same catalog search used by a person after any catalog update.
    find("Открыть меню", timeout=90)
    tap("Открыть меню")
    tap("Поиск по каталогу")
    shell("input", "text", "StreamingText")
    tap("Потоковый текст")
    find("Потоковый текст | StreamingText", timeout=30)
    find("Состояние, Свёрнуто", timeout=30)
    find("Повторить")
    fixed_click("Размышления")
    find("Состояние, Развёрнуто")
    find("Сравниваю", contains=True)
    snapshot("stream-open")
    # Unfolding the body pushes replay below the fold on a portrait viewport.
    fixed_click("Размышления")
    find("Состояние, Свёрнуто")
    tap("Повторить")
    time.sleep(1.2)
    snapshot("stream-working")
    time.sleep(2.4)
    snapshot("stream-follow")
    find("Состояние, Свёрнуто", timeout=30)
    snapshot("stream-complete")
    fixed_click("Размышления")
    find("Состояние, Развёрнуто")
    find("Сравниваю", contains=True)
    snapshot("stream-review")
    shell("am","start","-W","-S","-n", PACKAGE + "/.MainActivity")
    find("Открыть меню", timeout=90)
    tap("Открыть меню")
    tap("Поиск по каталогу")
    shell("input","text","AgentChat")
    tap("Агентский чат")
    find("Ход работы", contains=True)
    tap("Развернуть экран")
    find("Проверь план релиза",contains=True)
    controls = ["Ход работы", "Проверка сборки", "./gradlew :desktopApp:test"]
    for index, label in enumerate(controls):
        fixed_click(label,True)
        snapshot("anchor-"+str(index))
    for label in reversed(controls):
        fixed_click(label,True)
    snapshot("anchor-rest")
    tap("Состояние, Диалог")
    for _ in range(4):
        if any(item["text"] == "Потоковый текст" for item in read()): break
        shell("input","swipe",645,1580,645,685,525)
    tap("Потоковый текст")
    time.sleep(1.5)
    snapshot("stream-chat-live")
    find("Готово.", contains=True, timeout=20)
    find("Ход работы", contains=True)
    assert not any(item["text"] == "Размышления" for item in read())
    snapshot("stream-chat-done")
    fixed_click("Ход работы", True)
    fixed_click("Размышления")
    snapshot("stream-chat-review")
    tap("Состояние, Потоковый текст")
    for _ in range(5):
        if any(item["text"] == "Два размышления" for item in read()): break
        shell("input", "swipe", 645, 1580, 645, 685, 525)
    tap("Два размышления")
    find("Готово.", contains=True, timeout=30)
    find("Ход работы", contains=True)
    fixed_click("Ход работы", True)
    labels = ["Проверка заголовка", "На ширине 320 dp", "Темы и язык", "Готово."]
    positions = [bounds(find(label, contains=True))[1] for label in labels]
    assert positions == sorted(set(positions)), positions
    snapshot("double-history")
    fixed_click("Проверка заголовка", True)
    find("Размышления", contains=True)
    fixed_click("Проверка заголовка", True)
    fixed_click("Темы и язык", True)
    find("Размышления", contains=True)
    snapshot("double-second")
    fixed_click("Ход работы", True)
    find("Готово.", contains=True)
    assert not any("На ширине 320 dp" in item["text"] for item in read())
    (OUT / "stream-failure.png").unlink(missing_ok=True)
    print("PASS standalone, activity, formatted reply and fixed touch disclosure targets")


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    try:
        run()
    except Exception:
        if re.fullmatch(r"emulator-\d+", SERIAL):
            snapshot("stream-failure")
        raise
