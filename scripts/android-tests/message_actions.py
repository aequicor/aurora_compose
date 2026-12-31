"""A phone uses long press in place of the floating desktop action badge."""
import re
from agent_chat import SERIAL, OUT, PACKAGE, bounds, find, read, shell, tap, snapshot


def header():
    find("Ход работы", contains=True)
    item = next(n for n in read() if "Ход работы" in n["text"])
    return bounds(item)


def hold_title():
    left, top, right, bottom = header()
    x, y = (left + right) // 2, (top + bottom) // 2
    shell("input", "swipe", x, y, x, y, 810)
    return top


def run():
    assert re.fullmatch(r"emulator-\d+", SERIAL)
    assert shell("getprop", "ro.kernel.qemu") == "1" or shell("getprop", "ro.boot.qemu") == "1"
    shell("am", "start", "-W", "-S", "-n", PACKAGE + "/.MainActivity")
    tap("Открыть меню")
    tap("Поиск по каталогу")
    shell("input", "text", "AgentChat")
    tap("Агентский чат")
    tap("Развернуть экран")
    find("Проверь план релиза", contains=True)
    snapshot("actions-initial")
    left, y, right, bottom = header()
    x, y = (left + right) // 2, (y + bottom) // 2
    shell("input", "swipe", x, y, x, y - 175, 850)
    labels = [item["text"] for item in read()]
    assert "Развернуть полностью" not in labels and "Запуск тестов" not in labels, labels
    top = hold_title()
    find("Развернуть полностью")
    snapshot("actions-expand")
    tap("Развернуть полностью")
    find("./gradlew :desktopApp:test", contains=True)
    find("BUILD SUCCESSFUL")
    snapshot("actions-details")
    expanded = header()[1]
    assert abs(top - expanded) <= 1, (top, expanded)
    hold_title()
    find("Свернуть полностью")
    snapshot("actions-collapse")
    tap("Свернуть полностью")
    find("Готовы два", contains=True)
    end = header()[1]
    assert abs(top - end) <= 1, (top, end)
    assert not any(":desktopApp:test" in n["text"] or "BUILD SUCCESSFUL" in n["text"] for n in read())
    snapshot("actions-final")
    (OUT / "actions-failure.png").unlink(missing_ok=True)
    print("PASS Android title hold, full expansion, collapse, y", top, expanded, end)


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    try:
        run()
    except Exception:
        if re.fullmatch(r"emulator-\d+", SERIAL):
            snapshot("actions-failure")
        raise
