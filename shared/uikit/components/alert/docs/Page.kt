package ru.aequicor.uikit.pages.alert

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.motion.LocalMotionFrame
import ru.aequicor.uikit.motion.alertRestore
import ru.aequicor.uikit.pages.motion.alertMotion
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.LocalStoryboardWindow
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.tokens.AuroraStrings as S

internal val page = Page(
    addedAt = kotlin.time.Instant.parse("2027-01-01T19:22:48.577734Z"),
    section = GallerySection.Components,
    title = S.NoticeTitle,
    codeName = "AuroraAlert",
    description = S.NoticeIntro,
    searchAliases = S.NoticeKeys,
    content = { AlertDemo() },
    preview = { AlertPreview() },
    related = listOf("status-dot", "icon-button"),
    spec = Specification(
        anatomy = S.NoticeParts,
        variants = S.NoticeGuide,
        states = S.SignalTone,
        sizing = ComponentSizing(S.FeedbackWidth, S.FeedbackWrapping, S.FeedbackInset),
        behavior = S.NoticeVisible,
        accessibility = S.NoticeAccess,
        keyboard = S.FeedbackButtons,
        usage = listOf(
            UsageTopic(S.NoticeTitle, S.NoticeParts, UsageExamples.AlertBasicExample),
            UsageTopic(S.Error, S.NoticeAccess, UsageExamples.AlertVariantExample),
        ),
        motion = alertMotion,
        api = listOf(
            ApiParameter("label: String", S.FeedbackLabel),
            ApiParameter("message: String", S.NoticeText),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("tone: AuroraStatusTone = AuroraStatusTone.Info", S.SignalTone),
            ApiParameter("visible: Boolean = true", S.NoticeVisible),
            ApiParameter("onDismiss: (() → Unit)? = null", S.NoticeGuide),
        ),
        tokens = listOf(Token.Primary, Token.Text, Token.LabelText, Token.Gap, Token.Fast),
    ),
)

@Composable
private fun AlertDemo() {
    var state by rememberExampleValue("state", AuroraStatusTone.Success)
    var custom by rememberExampleValue<String?>("label", null)
    val label = custom ?: when (state) {
        AuroraStatusTone.Info -> S.ChatDraft
        AuroraStatusTone.Success -> S.NoticeSample
        AuroraStatusTone.Warning -> S.NoticePending
        AuroraStatusTone.Error -> S.Error
    }.text
    var visible by rememberExampleValue("visible", true)
    var body by rememberExampleValue<String?>("message", null)
    val message = body ?: when (state) {
        AuroraStatusTone.Info -> S.Loading
        AuroraStatusTone.Success -> S.NoticeDetail
        AuroraStatusTone.Warning -> S.NoticeSave
        AuroraStatusTone.Error -> S.TransferNetwork
    }.text
    StatePreview(state, listOf(
        AuroraStatusTone.Info to S.Info, AuroraStatusTone.Success to S.Success,
        AuroraStatusTone.Warning to S.Warning, AuroraStatusTone.Error to S.Error,
    ), { state = it; visible = true },
        properties = {
            PropertyText("label", label) { custom = it }
            PropertyText("message", message) { body = it }
            PropertyToggle("visible", visible) { visible = it }
        },
        code = {
            """var visible by remember { mutableStateOf($visible) }
AuroraAlert(${label.kotlinLiteral()}, ${message.kotlinLiteral()},
    tone = AuroraStatusTone.$state, visible = visible, onDismiss = { visible = false })
if (!visible) AuroraButton(${S.NoticeShow.text.kotlinLiteral()}, { visible = true })"""
        },
    ) {
        val restore = remember { FocusRequester() }
        var dismissed by remember { mutableStateOf(false) }
        LaunchedEffect(visible) {
            if (!visible && dismissed) {
                restore.requestFocus()
                dismissed = false
            }
        }
        // Keep the player's position for reopening without pinning a hidden frame to the editor.
        val frame = if (LocalStoryboardWindow.current?.layer != null) LocalMotionFrame.current else null
        Box(Modifier.fillMaxWidth().heightIn(min = 88.dp), contentAlignment = Alignment.Center) {
            CompositionLocalProvider(LocalMotionFrame provides frame) {
                AuroraAlert(label, message, tone = state, visible = visible, onDismiss = {
                    dismissed = true
                    visible = false
                })
            }
            if (!visible && frame == null) {
                AuroraButton(S.NoticeShow.text, { visible = true }, Modifier.focusRequester(restore).alertRestore())
            }
        }
    }
}

@Composable
private fun AlertPreview() {
    var visible by remember { mutableStateOf(true) }
    Box(Modifier.fillMaxWidth().heightIn(min = 64.dp), contentAlignment = Alignment.Center) {
        AuroraAlert(S.NoticeSample.text, "", tone = AuroraStatusTone.Success, visible = visible, onDismiss = { visible = false })
        if (!visible) AuroraButton(S.NoticeShow.text, { visible = true }, Modifier.alertRestore())
    }
}
