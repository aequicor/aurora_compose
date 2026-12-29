package ru.aequicor.uikit.pages.motion

import ru.aequicor.uikit.gallery.Label
import ru.aequicor.uikit.gallery.MotionProfile

// Component pages reference these profiles. Parameters and transitions live in Motion.

internal val buttonPress = MotionProfile(
    title = Label("Нажатие", "Press"),
    description = Label("Нажатие сжимает кнопку до 97%. При отпускании размер восстанавливается пружиной. Фон меняется за 140 мс.", "Press scales to 97%, then springs back on release. Background fades in 140 ms."),
    scenarios = listOf("press", "hover"),
    usage = "val scale = Press.Standard.scale(pressed)",
)

internal val compactPress = MotionProfile(
    title = Label("Нажатие", "Press"),
    description = Label("При нажатии иконка сжимается до 90% и возвращается пружиной.", "Press scales to 90% and release springs back."),
    scenarios = listOf("press"),
    usage = "val scale = Press.Compact.scale(pressed)",
)

internal val cardMotion = MotionProfile(
    title = Label("Нажатие и раскрытие", "Press and expand"),
    description = Label(
        "Карточка сжимается до 98,5%. При отпускании она расправляется и одновременно раскрывает содержимое. Повторный клик сворачивает её.",
        "The card compresses to 98.5%. On release it springs back while revealing the content. A second click collapses it.",
    ),
    scenarios = listOf("press-expand"),
    usage = "Modifier.clickable(interactionSource = interactions, indication = null, onClick = onClick)\n    .surfacePress(interactions)\n    .smoothContentSize()",
)

internal val completion = MotionProfile(
    title = Label("Завершение", "Completion"),
    description = Label("Счётчик меняется за 240 мс. Через 60 мс начинается зачёркивание длительностью 400 мс.", "The counter rolls over 240 ms. Strikethrough starts after 60 ms and lasts 400 ms."),
    scenarios = listOf("complete"),
    usage = "val progress = strikeThrough(isCompleted)",
)

internal val popup = MotionProfile(
    title = Label("Раскрытие", "Expansion"),
    description = Label("Открытие мышью занимает 200 мс, проявление и закрытие — 120 мс. Клавиатурное открытие мгновенное.", "Pointer opening takes 200 ms. Opacity and exit take 120 ms. Keyboard opening is instant."),
    scenarios = listOf("open", "close", "glide", "reopen", "reduced"),
    usage = "val transition = popupTransition(open, instant, reduceMotion, onPrepare)",
)

internal val floatingLabel = MotionProfile(
    title = Label("Фокус", "Focus"),
    description = Label(
        "При фокусе подпись Material поднимается. На записи показана координата верхнего края подписи.",
        "The Material label floats up on focus. The recording tracks its top edge.",
    ),
    scenarios = listOf("focus"),
    usage = "TextField(value, onValueChange, label = { Text(label) })",
)

internal val hoverTint = MotionProfile(
    title = Label("Цвет фона", "Surface tint"),
    description = Label(
        "Цвет плавно меняется за 140 мс. При уходе указателя переход продолжается от текущего оттенка.",
        "The surface changes color in 140 ms. On exit the transition reverses from the current shade.",
    ),
    scenarios = listOf("hover"),
    usage = "Modifier.hoverEffect(shape, interactions, backgroundColor, hoverColor)",
)

internal val collapsingItems = MotionProfile(
    title = Label("Каскад", "Cascade"),
    description = Label(
        "Группа раскрывается за 200 мс и закрывается за 140 мс. Строки появляются с шагом 45 мс, смещаются на 6 dp и выходят из размытия 3 dp. При закрытии порядок обратный.",
        "Groups open in 200 ms and close in 140 ms. Rows enter 45 ms apart, moving 6 dp out of a 3 dp blur. Exit order is reversed.",
    ),
    scenarios = listOf("cascade"),
    usage = "CollapsingGroup(expanded, reduced) { /* Apply item(index, count) to each child */ }",
)
