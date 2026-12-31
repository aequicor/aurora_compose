package ru.aequicor.uikit.chat

import androidx.compose.runtime.Composable
import ru.aequicor.uikit.primitives.markdown.parseMarkdown
import ru.aequicor.uikit.theme.Aurora

@Composable
internal fun messageStyle() = Aurora.typography.body.copy(color = Aurora.colors.chatInk, platformStyle = null)

internal fun parseDocument(source: String, quotes: List<MessageReference> = emptyList()) =
    parseMarkdown(source, quotes.map { it.text })
