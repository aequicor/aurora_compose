package ru.aequicor.specimens

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*

@Composable
fun LatestReply() {
    AuroraChatMessage(AgentMessage("result", "Все тесты прошли.", "14:07"))
}

@Composable
fun RetryMessageExample() {
    var failed by remember { mutableStateOf(true) }
    val delivery = if (failed) Delivery.Failed else Delivery.Delivered
    AuroraChatMessage(
        UserMessage("prompt", ChatDraft("Запусти тесты"), "14:06", delivery),
        actions = if (failed) listOf(MessageAction("Повторить") { failed = false }) else emptyList(),
    )
}

@Composable
fun MessageReportExample() {
    AuroraChatMessage(AgentMessage("report", "Пройдено 12 из 12", "14:07")) {
        BasicText("Отчёт · " + it.text)
    }
}

@Composable
fun MessageSourceExample() {
    val source = MessageReference("status", "Тесты прошли.", "Агент")
    val answer = UserMessage("sent", ChatDraft("Добавь в отчёт", replyTo = source), "10:31")
    var showing by remember { mutableStateOf(false) }
    if (showing) {
        androidx.compose.foundation.layout.Column {
            AuroraChatMessage(AgentMessage("status", source.text, "10:30"))
            ru.aequicor.uikit.components.AuroraButton("К ответу", { showing = false })
        }
    } else {
        AuroraChatMessage(answer, onOpenReply = { showing = it.sourceId == source.sourceId })
    }
}
