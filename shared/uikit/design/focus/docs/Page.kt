package ru.aequicor.uikit.pages.focus

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.components.AuroraButtonStyle
import ru.aequicor.uikit.components.AuroraOutlinedTextField
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.Aurora

internal val page = Page(
    section = GallerySection.Design,
    title = Label("Фокус и выбор", "Focus and selection"),
    description = Label(
        "Клик, перо и касание не добавляют рамку. Видимый контур фокуса помогает перемещаться с клавиатуры.",
        "Mouse, pen and touch never add a ring. The focus outline guides keyboard navigation.",
    ),
    keywords = "рамка обводка клик нажатие клавиатура outline border keyboard click tab",
    thumbnail = { MiniLabel("Tab", AuroraIcons.ChevronRight) },
    content = {
        var selected by remember { mutableStateOf(false) }
        var value by remember { mutableStateOf("") }
        Column(Modifier.widthIn(max = 440.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(Label(
                "Нажмите кнопку, затем перейдите в поле клавишей Tab. Сравните с кликом прямо в поле.",
                "Click the button, then press Tab to focus the field. Compare with clicking into the field.",
            ).text, style = Aurora.typography.body)
            AuroraButton(
                text = if (selected) Label("Выбрано", "Selected").text else Label("Выбрать", "Select").text,
                onClick = { selected = !selected },
                style = AuroraButtonStyle.Secondary,
                leadingIcon = if (selected) AuroraIcons.Check else null,
            )
            AuroraOutlinedTextField(value, { value = it }, Label("Название", "Name").text)
        }
    },
    snippet = { """
        Modifier
            .hoverAction(Aurora.shapes.medium, onClick = onClick)
    """.trimIndent() },
    spec = Specification(
        anatomy = Label("Обычная граница и индикатор фокуса независимы.", "The surface border is independent of the focus ring."),
        variants = Label("Выбор обозначают заливкой, галочкой или подписью.", "Use a fill, checkmark or label to show selection."),
        states = Label("Наведение, нажатие, выбор и клавиатурный фокус различаются.", "Hover, press, selection and keyboard focus are separate states."),
        behavior = Label(
            "Клик и удержание не меняют толщину и цвет рамки. Повторный клик снимает клавиатурную обводку. Ошибка сохраняет свой цвет.",
            "Pressing or clicking leaves the border unchanged and hides the keyboard ring. Errors keep their own color.",
        ),
        keyboard = Label("Tab и Shift+Tab показывают фокус. Ввод текста после клика не включает обводку.", "Tab and Shift+Tab show focus. Typing after a click does not add an outline."),
        accessibility = Label("Фокус ввода сохраняется. Не сбрасывайте его для скрытия рамки.", "Keep input focus intact. Never clear focus to hide an outline."),
        api = "Modifier.keyboardFocusRing(shape, color)",
        tokens = listOf(Token.FocusRing, Token.Primary, Token.Border),
    ),
    related = listOf("outlined-text-field", "button", "hover-effect"),
)
