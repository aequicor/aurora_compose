"""R18. Run on the Russian Android emulator used by agent_chat.py, with the IME enabled."""
import re
import time

from agent_chat import OUT, PACKAGE, SERIAL, bounds, find, read, shell, snapshot, tap


def hold(label, offset=.5):
    left, top, right, bottom = bounds(find(label, contains=True))
    x, y = round(left + (right - left) * offset), (top + bottom) // 2
    shell("input", "swipe", x, y, x, y, 850)


def labels(nodes):
    return [n["text"] or n["content-desc"] for n in nodes]


def open_keyboard(text):
    # A tap on the message can dismiss the IME. Measure the shorter layout
    # after the keyboard is really open, not during its entrance animation.
    if "mInputShown=true" not in shell("dumpsys", "input_method"):
        field = next(n for n in read() if n["text"] == text and n["focused"] == "true")
        left, top, right, bottom = bounds(field)
        shell("input", "tap", right - 8, (top + bottom) // 2)
    previous = None
    deadline = time.monotonic() + 18
    while time.monotonic() < deadline:
        nodes = read()
        editor = next((bounds(n) for n in nodes if n["text"] == text and n["focused"] == "true"), None)
        if editor and "mInputShown=true" in shell("dumpsys", "input_method"):
            if editor == previous:
                return
            previous = editor
    raise AssertionError("The editor did not settle above the keyboard")


def assert_pinned(text, *, editing=False):
    find("В ответ Агент")
    nodes = read()
    items = labels(nodes)
    source = bounds(nodes[items.index("В ответ Агент")])
    excerpt = next(bounds(n) for n in nodes
                   if n["text"].startswith("Готовы два") and bounds(n)[1] >= source[3])
    close = bounds(nodes[items.index("Отменить ответ")])
    send = bounds(nodes[items.index("Отправить")])
    # The expanded gallery must not wrap the state label letter by letter
    # when Android's gesture insets reduce the usable screen width.
    heading = bounds(nodes[items.index("Состояние")])
    line = source[3] - source[1]
    assert heading[3] - heading[1] <= line * 1.5, (heading, line)
    assert abs(source[0] - excerpt[0]) <= 1
    assert source[1] < close[1] < excerpt[3] < send[1], (source, excerpt, close, send)
    assert excerpt[2] < close[0] and close[2] <= send[2] + 12
    assert ("На основе сообщения" in items) == editing
    assert "Удалить цитату" not in items
    if editing:
        base = bounds(nodes[items.index("На основе сообщения")])
        cancel = next(bounds(node) for node in nodes if node["content-desc"] == "Отменить редактирование")
        field = next(bounds(node) for node in nodes if node["text"] == text and node["focused"] == "true")
        print("Editing actions", base, cancel, "field", field)
        snapshot("reply-edit-both")
        # The IME may shorten the viewport. Both actions must fit between the
        # pinned source and the editable text with at least one whole line each.
        for control in (base, cancel):
            assert control[3] - control[1] >= line, (control, line)
            assert control[1] >= excerpt[3] and control[3] <= field[1], (excerpt, control, field)
        assert base[2] <= cancel[0], (base, cancel)
    if text:
        assert any(n["text"] == text and n["focused"] == "true" and bounds(n)[1] > excerpt[3]
                   for n in nodes), items
    print("Pinned reply", source, excerpt, "edit", editing, "text", text)
    return source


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
    snapshot("reply-initial")
    hold("Готовы два", .16)
    find("Ответить")
    snapshot("reply-menu")
    tap("Ответить")
    find("В ответ Агент")
    origin = assert_pinned("")
    snapshot("reply-pinned")
    shell("input", "text", "ReplyTest")
    find("ReplyTest")
    assert assert_pinned("ReplyTest") == origin
    snapshot("reply-typed")
    tap("Отправить")
    find("Сообщение получено", contains=True)
    shell("input", "keyevent", "KEYCODE_BACK")
    time.sleep(.8)
    assert "Отменить ответ" not in labels(read())
    snapshot("reply-sent")
    hold("ReplyTest")
    find("Редактировать")
    snapshot("reply-edit-menu")
    tap("Редактировать")
    find("На основе сообщения")
    open_keyboard("ReplyTest")
    assert_pinned("ReplyTest", editing=True)
    tap("Отменить ответ")
    find("Редактирование сообщения")
    nodes = read()
    assert "В ответ Агент" not in labels(nodes) and "На основе сообщения" not in labels(nodes)
    assert labels(nodes).count("ReplyTest") >= 2  # original version and editor
    assert any(n["text"] == "ReplyTest" and n["focused"] == "true" for n in nodes)
    snapshot("reply-edit-original")
    tap("Отменить редактирование")
    nodes = read()
    assert "Отменить редактирование" not in labels(nodes) and "Отменить ответ" not in labels(nodes)
    assert any(n["text"] == "ReplyTest" and n["focused"] == "true" for n in nodes)
    shell("input", "text", "OK")
    find("ReplyTestOK")
    snapshot("reply-cleared")
    print("PASS Android reply, keyboard, sent target, edit, both removals and continued input")


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    run()
