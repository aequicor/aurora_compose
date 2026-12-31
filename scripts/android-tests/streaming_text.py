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
    tap("Открыть меню")
    tap("Поиск по каталогу")
    shell("input","text","AgentChat")
    tap("Агентский чат")
    find("Ход работы", contains=True)
    tap("Развернуть экран")
    find("Проверь план релиза",contains=True)
    for label in ["Ход работы", "Запуск тестов", "./gradlew :desktopApp:test"]:
        fixed_click(label,True)
        snapshot("anchor-"+str(["Ход работы", "Запуск тестов", "./gradlew :desktopApp:test"].index(label)))
    for label in ["./gradlew :desktopApp:test", "Запуск тестов", "Ход работы"]:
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
    snapshot("stream-chat-done")
    fixed_click("Размышления")
    snapshot("stream-chat-review")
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
