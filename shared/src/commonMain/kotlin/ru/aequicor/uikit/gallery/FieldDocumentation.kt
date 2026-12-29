package ru.aequicor.uikit.gallery

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.theme.Aurora

internal typealias FieldExample = @Composable (String, (String) -> Unit, String, Modifier, String, String?, Boolean) -> Unit

internal fun fieldPage(
    title: Label,
    name: String,
    description: Label,
    multiline: Boolean,
    motion: MotionProfile? = null,
    field: FieldExample,
) = Page(
    section = GallerySection.Components,
    title = title,
    description = description,
    stage = Stage.Input,
    keywords = "ввод текст input " + if (multiline) "textarea описание" else "textfield поле",
    thumbnail = {
        androidx.compose.material3.Text(title.text, style = Aurora.typography.label, color = Aurora.colors.primary)
    },
    content = {
        var value by remember { mutableStateOf("") }
        val label = if (multiline) Label("Описание", "Description") else Label("Название", "Name")
        val hint = if (multiline) Label("Расскажите о задаче…", "Describe the task…") else Label("Введите название", "Enter a name")
        Column(Modifier.widthIn(max = 420.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Aurora.spacing.large)) {
            field(value, { value = it }, label.text, Modifier, hint.text, null, true)
            var invalid by remember { mutableStateOf("") }
            field(invalid, { invalid = it }, Label("Обязательное поле", "Required field").text,
                Modifier, hint.text, if (invalid.isBlank()) Label("Заполните поле", "Enter a value").text else null, true)
            field(Label("Недоступно", "Unavailable").text, {}, Label("Отключено", "Disabled").text, Modifier, "", null, false)
        }
    },
    snippet = { """
        var value by remember { mutableStateOf("") }
        $name(
            value = value,
            onValueChange = { value = it },
            label = "Title",
            errorText = if (value.isBlank()) "Required" else null,
        )
    """.trimIndent() },
    spec = Specification(
        anatomy = Label("Подпись, область ввода, подсказка и сообщение об ошибке.", "Label, editor, placeholder and error message."),
        variants = description,
        motion = motion,
        states = Label("Пустое, заполненное, в фокусе, ошибка и отключено.", "Empty, filled, focused, invalid and disabled."),
        behavior = Label("Первый пример свободный. Во втором ошибка исчезает после ввода непустого значения.", "Enter non-blank text in the second example to clear its error."),
        accessibility = Label("Поле получает доступное имя из подписи. Ошибка передаётся текстом через семантику.", "The label names the editor. The error is exposed to accessibility services."),
        api = "value: String · onValueChange: (String) → Unit · label: String · modifier: Modifier · placeholder: String · errorText: String? · enabled: Boolean",
        input = if (multiline) Label("Enter добавляет строку. После шести строк текст прокручивается.", "Enter inserts a line. Content scrolls after six lines.")
            else Label("Одна строка. Значение контролирует вызывающий код.", "Single line. The caller owns the value."),
        keyboard = Label("Tab переводит фокус. Отключённое поле пропускается.", "Tab moves focus and skips disabled input."),
        tokens = listOf(Token.Body, Token.Primary, Token.Border, Token.Error, Token.Padding),
    ),
    order = if (multiline) 30 else 20,
)
