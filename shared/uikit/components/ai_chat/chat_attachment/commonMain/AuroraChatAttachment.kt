@file:Suppress("DEPRECATION")

package ru.aequicor.uikit.components.ai_chat

import ru.aequicor.uikit.chat.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import ru.aequicor.getPlatform
import ru.aequicor.uikit.primitives.auroraClickable
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.effects.hoverAction
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S
import ru.aequicor.uikit.motion.promptResize
import ru.aequicor.uikit.motion.promptTint

/** A removable attachment belongs to the draft. Otherwise it is a file in a
 * message. The caller owns all file operations and the lifetime of the item. */
@Composable
fun AuroraChatAttachment(
    file: ChatFile,
    onOpen: (ChatFile) -> Unit,
    modifier: Modifier = Modifier,
    capabilities: ChatCapabilities = ChatCapabilities(),
    result: Boolean = false,
    onRemove: ((ChatFile) -> Unit)? = null,
    onRetry: ((ChatFile) -> Unit)? = null,
    onAttachAgain: ((ChatFile) -> Unit)? = null,
    onCopy: ((ChatFile) -> Unit)? = null,
    onSave: ((ChatFile) -> Unit)? = null,
    onReveal: ((ChatFile) -> Unit)? = null,
    onOpenExternal: ((ChatFile) -> Unit)? = null,
) {
    val draft = onRemove != null
    val open = { onOpen(file) }
    val clipboard = LocalClipboardManager.current
    val options = buildList {
        if (draft) add(ChatOption(S.ChatEditFile.text, ChatIcons.Edit, choose = open))
        if (!draft && capabilities.attachments && onAttachAgain != null) {
            add(ChatOption(S.ChatAttachAgain.text, ChatIcons.Attach) { onAttachAgain(file) })
        }
        if (file.text && file.bytes != null) {
            add(ChatOption(S.Copy.text, AuroraIcons.Copy) { clipboard.setText(AnnotatedString(file.bytes.decodeToString())) })
        } else if (onCopy != null) {
            add(ChatOption(S.Copy.text, AuroraIcons.Copy) { onCopy(file) })
        }
        if (onSave != null) add(ChatOption(S.ChatSaveFile.text, ChatIcons.Save) { onSave(file) })
        if (!file.originalUri.isNullOrBlank() && onReveal != null) {
            add(ChatOption(S.ChatReveal.text, ChatIcons.Folder) { onReveal(file) })
        }
        if (onOpenExternal != null) add(ChatOption(S.ChatOpen.text, AuroraIcons.Link) { onOpenExternal(file) })
    }
    val colors = Aurora.colors
    val space = Aurora.spacing
    val shape = Aurora.shapes.small
    val preview = rememberImage(file)
    val issue = if (draft) file.issue(capabilities) else null
    val reason = file.error?.ifBlank { S.ChatFileError.text } ?: issue?.label?.text
    val fraction = file.progress?.takeIf { it.isFinite() && it >= 0f }?.coerceAtMost(1f)
    val info = when {
        fraction != null -> "${(fraction * 100).toInt()} %"
        file.progress != null -> S.ChatLoading.text
        file.deferred -> S.ChatDeferred.text
        else -> file.effectiveSize?.let(::fileSize) ?: S.ChatUnknownSize.text
    }
    val target = LocalMessageTarget.current.copy(part = MessagePart.Attachment, fileId = file.id)
    val area = rememberMessageRegion(target)
    val tint = colors.navigationSelected
    val surface = promptTint(if (draft) tint else tint.copy(alpha = 0f))
    Column(modifier.fillMaxWidth().messageRegion(area, file.name, files = options, format = OutputKind.Text)
        .background(surface, shape).promptResize().testTag("file-${file.id}")) {
        Row(Modifier.fillMaxWidth().padding(end = space.extraSmall),
            verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f).testTag("open-file-${file.id}").semantics {
                    if (file.progress != null) progressBarRangeInfo = if (fraction == null) ProgressBarRangeInfo.Indeterminate
                        else ProgressBarRangeInfo(fraction, 0f..1f)
                }.then(if (draft) Modifier.hoverAction(shape, hoverColor = colors.navigationSelectedHover, onClick = open)
                    else Modifier.pointerHoverIcon(PointerIcon.Hand).auroraClickable(shape, onClick = open))
                    .padding(start = space.extraSmall * 2, end = space.extraSmall, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(space.small),
            ) {
                if (preview != null) Image(preview, null, Modifier.size(40.dp).clip(shape), contentScale = ContentScale.Crop)
                else Icon(if (file.image) AuroraIcons.Image else ChatIcons.File, null, Modifier.size(24.dp), tint = colors.primary)
                Column(Modifier.weight(1f)) {
                    Text(file.name, style = Aurora.typography.bodySmall, fontWeight = FontWeight.Medium, color = colors.textPrimary)
                    Text(info, style = Aurora.typography.caption, color = colors.textTertiary)
                }
            }
            if (result && !draft && !getPlatform().usesTouchLayout) {
                TranscriptAction(AuroraIcons.Eye, "${S.ChatPreview.text} ${file.name}",
                    Modifier.testTag("preview-file-${file.id}"), tint = colors.chatFileHover, onClick = open)
                if (onSave != null) {
                    TranscriptAction(ChatIcons.Save, "${S.ChatSaveFile.text} ${file.name}",
                        Modifier.testTag("save-file-${file.id}"), tint = colors.chatFileHover) {
                        onSave(file)
                    }
                }
            }
            ChatMenu(ChatIcons.More, "${S.ChatFileActions.text} ${file.name}", options, Modifier.testTag("file-menu-${file.id}"))
            if (onRemove != null) ChatIcon(AuroraIcons.Close, "${S.ChatRemoveFile.text} ${file.name}",
                Modifier.testTag("remove-${file.id}")) { onRemove(file) }
        }
        if (reason != null) {
            Text(reason, Modifier.padding(horizontal = space.small, vertical = space.extraSmall)
                .semantics { liveRegion = LiveRegionMode.Polite; error(reason) },
                style = Aurora.typography.bodySmall, color = colors.danger)
            if (file.retryAllowed && onRetry != null) {
                val retry = S.ChatRetry.text
                InlineAction(retry, Modifier.testTag("retry-file-${file.id}")
                    .semantics { contentDescription = "$retry ${file.name}" }) { onRetry(file) }
            }
        }
    }
}
