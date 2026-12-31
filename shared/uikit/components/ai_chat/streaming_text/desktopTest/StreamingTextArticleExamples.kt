package ru.aequicor.specimens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import ru.aequicor.uikit.tokens.AuroraMotion

@Composable
fun ReadyStreamArticleExample() {
    AuroraStreamingText(
        text = "Отчёт **готов**.",
        streaming = false,
        presentation = StreamingTextPresentation.Response,
    )
}

@Composable
fun WordStreamArticleExample() {
    val versions = listOf(
        "План",
        "План **проверен**. Все три",
        "План **проверен**. Все три раздела готовы",
        "План **проверен**. Все три раздела готовы.",
        "Итог уточнён.",
    )
    var step by remember { mutableIntStateOf(0) }
    Column(Modifier.width(320.dp)) {
        AuroraStreamingText(
            text = versions[step],
            streaming = step < versions.lastIndex,
            presentation = StreamingTextPresentation.Response,
        )
        AuroraButton("Следующая версия", { step = (step + 1) % versions.size })
    }
}

@Composable
fun LinkedStreamArticleExample() {
    var complete by remember { mutableStateOf(false) }
    var address by remember { mutableStateOf("") }
    Column {
        AuroraStreamingText(
            text = if (complete) "См. [отчёт](https://example.org/report)"
                else "См. [отчёт](https://exam",
            streaming = !complete,
            presentation = StreamingTextPresentation.Response,
            onLink = { address = it },
        )
        AuroraButton("Завершить ссылку", { complete = true })
        if (address.isNotEmpty()) BasicText(address)
    }
}

@Composable
fun ActivityStreamArticleExample() {
    var step by remember { mutableIntStateOf(0) }
    val lines = (1..16).joinToString("\n") { "Этап **$it** завершён" }
    Column(Modifier.width(320.dp)) {
        AuroraStreamingText(
            text = if (step == 0) "Этап **1** завершён" else lines,
            streaming = step < 2,
            activeLabel = "Проверяю сборку…",
            duration = 65.seconds,
            maxHeight = 180.dp,
        )
        AuroraButton("Следующий шаг", { step = (step + 1) % 3 })
    }
}

@Composable
fun ControlledStreamArticleExample() {
    var open by remember { mutableStateOf(true) }
    AuroraStreamingText(
        text = (1..18).joinToString("\n") { "Проверка $it" },
        streaming = false,
        expanded = open,
        onExpandedChange = { open = it },
        maxHeight = 120.dp,
        summary = "Ход проверки",
    )
}

@Composable
fun ReducedStreamArticleExample() {
    AuroraTheme(
        themeMode = ThemeMode.AuroraDark,
        motion = AuroraMotion(fast = Duration.ZERO, normal = Duration.ZERO, slow = Duration.ZERO),
    ) {
        ActivityStreamArticleExample()
    }
}

@Composable
fun CustomStreamArticleExample() {
    var added by remember { mutableStateOf(false) }
    Column {
        AuroraStreamingText(
            text = if (added) "Итог " + "🙂".repeat(32) else "Итог",
            streaming = true,
            markdown = false,
            presentation = StreamingTextPresentation.Response,
        ) { visible ->
            BasicText(visible)
        }
        AuroraButton("Изменить версию", { added = !added })
    }
}
