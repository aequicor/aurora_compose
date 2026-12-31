package ru.aequicor.uikit.chat

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.decodeToImageBitmap
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.primitives.AuroraTextInput
import ru.aequicor.uikit.primitives.auroraSelectable
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.FieldBorder
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

internal fun fileSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val unit = if (bytes >= 1_048_576) 1_048_576L else 1024L
    val tenths = bytes % unit * 10 / unit
    val label = if (unit == 1024L) "KiB" else "MiB"
    return "${bytes / unit}.$tenths $label"
}

internal val FileIssue.label: S get() = when (this) {
    FileIssue.Name -> S.ChatBadName
    FileIssue.Extension -> S.ChatBadExtension
    FileIssue.Type -> S.ChatBadType
    FileIssue.Size -> S.ChatTooLarge
    FileIssue.MissingLink -> S.ChatLinkRequired
}

@Composable
internal fun AttachmentControl(ui: ChatUi, modifier: Modifier = Modifier) {
    val access = ui.services.files ?: return
    val actions = buildList {
        access.pick?.let { add(ChatOption(S.ChatPick.text, ChatIcons.Folder) { ui.importFiles(it) }) }
        access.paste?.let { add(ChatOption(S.ChatPaste.text, AuroraIcons.Copy) { ui.importFiles(it) }) }
    }
    if (actions.size > 1 && ui.acceptsFiles && !ui.importing) ChatMenu(TranscriptIcons.Attach, S.ChatAttachment.text, actions, modifier)
    else if (actions.isNotEmpty()) {
        ChatIcon(TranscriptIcons.Attach, S.ChatAttachment.text, modifier, enabled = ui.acceptsFiles && !ui.importing,
            iconSize = 22.dp, onClick = actions[0].choose)
    }
}

@Composable
internal fun rememberImage(file: ChatFile): ImageBitmap? {
    file.preview?.let { return it }
    val bytes = file.bytes ?: return null
    if (!file.image) return null
    var image by remember(bytes) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(bytes) {
        image = withContext(Dispatchers.Default) {
            try { bytes.decodeToImageBitmap() }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { null }
        }
    }
    return image
}

@Composable
internal fun FileTile(file: ChatFile, ui: ChatUi, draft: Boolean, result: Boolean = false) {
    val access = ui.services.files
    val messageId = LocalMessageInteraction.current?.id
    val capabilities = ui.state.snapshot.capabilities
    fun action(operation: (suspend (ChatFile) -> Unit)?): ((ChatFile) -> Unit)? =
        operation?.let { run -> { item -> ui.perform { run(item) } } }
    val actions = ui.slots.showDraftFileActions
    AttachmentRow(
        composer = if (draft) ComposerAttachment(ui.canEditFiles, actions) else null,
        file = file,
        onOpen = { item ->
            when {
                !draft -> ui.openResult(messageId, item)
                ui.canEditFiles && item.canEdit -> ui.editFile = item
                else -> ui.preview = item
            }
        },
        capabilities = capabilities,
        result = result,
        onRemove = if (draft && (actions || ui.slots.onFileRemoved != null)) ({ ui.removeFile(it.id) }) else null,
        onRetry = { ui.emit(ChatAction.RetryAttachment(ui.state.chatId, it)) },
        onAttachAgain = if (ui.acceptsFiles) ({
            ui.attach(it)
            ui.focusInput()
        }) else null,
        onCopy = action(access?.copy),
        onSave = action(access?.save),
        onReveal = action(access?.reveal),
        onOpenExternal = action(access?.open),
    )
}

@Composable
internal fun AttachmentDialogs(ui: ChatUi) {
    val next = ui.review.firstOrNull()
    val file = next ?: ui.editFile ?: ui.preview ?: return
    val reviewing = next != null || ui.editFile != null
    key(ui, file.id, file.originalUri, file.bytes, reviewing, next != null) {
        var retry by remember { mutableIntStateOf(0) }
        var current by remember { mutableStateOf(file) }
        var editingImage by remember { mutableStateOf(false) }
        val access = ui.services.files
        val colors = Aurora.colors
        val caps = ui.state.snapshot.capabilities
        val problem = current.issue(caps)
        val required = current.requiresLink(caps)
        val image = rememberImage(current)
        fun finish(accepted: Boolean) {
            when {
                next != null -> {
                    ui.review = ui.review.drop(1)
                    if (!accepted) ui.discard(next)
                }
                ui.editFile != null -> ui.editFile = null
                else -> ui.preview = null
            }
            if (reviewing && ui.review.isEmpty()) ui.focusInput()
        }
        val close = { finish(accepted = false) }
        val linked = reviewing && caps.allowDeferredReading && current.linkAvailable && (current.deferred || required)
        // A link-only document needs no bytes. Load images for the thumbnail and editor.
        val tooLarge = caps.maxFileBytes?.let { (current.effectiveSize ?: 0L) > it } == true
        val editingStored = next == null && ui.editFile != null && ui.slots.onFileEdited != null
        val needsRead = current.bytes == null && (!linked || current.image) && (!editingStored || current.image)
        val read = access?.read?.takeIf { needsRead && (!reviewing || caps.attachments && !tooLarge) }
        var loadFailed by remember(read, retry) { mutableStateOf(false) }
        val loading = read != null && !loadFailed
        if (read != null) {
            LaunchedEffect(read, retry) {
                try {
                    val bytes = read(file)
                    // A custom reader may return even after the user has selected link-only mode.
                    coroutineContext.ensureActive()
                    current = current.copy(bytes = bytes, size = bytes.size.toLong(), preview = null)
                } catch (_: Exception) {
                    coroutineContext.ensureActive()
                    loadFailed = true
                }
            }
        }
        // A long name belongs in the scrollable body so it cannot displace the dialog controls.
        val nameInBody = !reviewing && (current.name.length > 48 || current.name.any { it.isISOControl() })
        if (editingImage && image != null && caps.imageEditing) {
            ImageEditDialog(current, image, onDismiss = { editingImage = false }) { edited ->
                editingImage = false
                current = edited
            }
        } else ChatDialog(
            title = when {
                next != null -> S.ChatAddFile.text
                reviewing -> S.ChatEditFile.text
                nameInBody -> S.ChatPreview.text
                else -> current.name
            },
            dismiss = close,
            width = if (current.image || image != null || !reviewing) 740.dp else 470.dp,
            actions = {
                if (reviewing) {
                    if (next == null) {
                        ChatButton(S.ChatRemoveFile.text, Modifier.testTag("remove-${file.id}")) {
                            ui.removeFile(file.id)
                            close()
                        }
                        if (file.error != null && file.retryAllowed) {
                            ChatButton(S.ChatRetry.text, Modifier.testTag("retry-file-${file.id}")) {
                                close()
                                ui.emit(ChatAction.RetryAttachment(ui.state.chatId, file))
                            }
                        }
                    }
                    ChatButton(S.ChatCancel.text, onClick = close)
                    ChatButton(if (next == null) S.Save.text else S.ChatAdd.text,
                        Modifier.testTag("file-confirm"),
                        enabled = (if (next == null) ui.canEditFiles else ui.acceptsFiles) &&
                            problem == null && !loading && !loadFailed, primary = true) {
                        val edit = ui.slots.onFileEdited
                        if (next == null && edit != null) {
                            // Loading a thumbnail does not replace the source. The host can commit
                            // a changed image and its metadata atomically under the original ID.
                            val changed = current.id != file.id
                            val updated = if (changed) current else current.copy(bytes = file.bytes)
                            edit(file, updated, changed)
                        } else {
                            val prepared = if (linked && current.originalUri != null) {
                                current.copy(bytes = null, preview = image)
                            } else current
                            ui.attach(prepared, imported = next)
                            if (next == null && current.id != file.id) ui.removeFile(file.id)
                        }
                        finish(accepted = true)
                    }
                } else {
                    if (access?.save != null) ChatButton(S.ChatSaveFile.text, icon = ChatIcons.Save, enabled = !loading && !loadFailed) {
                        ui.perform { access.save.invoke(current) }
                    }
                    if (caps.attachments && ui.acceptsFiles) ChatButton(S.ChatAttachAgain.text, icon = ChatIcons.Attach,
                        enabled = !loading && !loadFailed, primary = true) {
                        ui.attach(current)
                        close()
                        ui.focusInput()
                    }
                }
            },
        ) {
            if (nameInBody) Text(current.name, style = Aurora.typography.bodySmall, color = colors.textPrimary)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(listOfNotNull(current.mime, current.effectiveSize?.let(::fileSize)).joinToString("  ·  "),
                    Modifier.weight(1f), style = Aurora.typography.caption, color = colors.textTertiary)
                if (image != null && caps.imageEditing) ChatButton(S.ChatEditImage.text, Modifier.testTag("edit-image"),
                    enabled = !loading && !loadFailed, icon = ChatIcons.Edit) { editingImage = true }
            }
            if (loading) Text(S.ChatLoading.text, Modifier.progressSemantics(), color = colors.textTertiary)
            if (loadFailed) {
                FileError(S.ChatFileError.text)
                InlineAction(S.ChatRetry.text) { retry++ }
            }
            if (image != null) Image(image, current.name,
                Modifier.fillMaxWidth().heightIn(max = if (reviewing) 220.dp else 460.dp).testTag("chat-image-preview"))
            if (reviewing) {
                LabelledInput(S.ChatFileName.text, current.name, "file-name") { current = current.copy(name = it) }
                LabelledInput(S.ChatFileDescription.text, current.description, "file-description", multi = true) {
                    current = current.copy(description = it)
                }
                if (caps.allowDeferredReading && current.linkAvailable) {
                    val selected = current.deferred || required
                    Row(Modifier.fillMaxWidth().background(if (selected) colors.primaryContainer else colors.surfaceInset,
                        Aurora.shapes.small).testTag("file-deferred")
                        .auroraSelectable(selected, Aurora.shapes.small, enabled = !required, role = Role.Checkbox) {
                            current = current.copy(deferred = !current.deferred)
                        }.padding(Aurora.spacing.small),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
                        Icon(if (selected) AuroraIcons.Check else ChatIcons.Square, null, Modifier.size(18.dp), tint = colors.primary)
                        Text(S.ChatDeferred.text, color = colors.textPrimary, style = Aurora.typography.label)
                    }
                    if (selected) Text(if (required) S.ChatAutoLink.text else S.ChatDeferredHint.text,
                        color = colors.textTertiary, style = Aurora.typography.bodySmall)
                }
                if (problem != null) FileError(problem.label.text)
            } else if (!loading && !loadFailed) {
                if (current.description.isNotBlank()) Text(current.description, color = colors.textSecondary)
                if (current.text && current.bytes != null) TextFileViewer(current, ui)
                else if (image == null) Text(S.ChatNoPreview.text, color = colors.textTertiary)
            }
        }
    }
}

@Composable
private fun FileError(reason: String) {
    Text(reason, Modifier.semantics { liveRegion = LiveRegionMode.Polite; error(reason) }, color = Aurora.colors.danger)
}

@Composable
internal fun LabelledInput(
    label: String, value: String, tag: String, multi: Boolean = false, onValueChange: (String) -> Unit,
) {
    Text(label, style = Aurora.typography.label, color = Aurora.colors.textSecondary)
    AuroraTextInput(value, onValueChange, Modifier.testTag(tag), label = label, singleLine = !multi,
        border = FieldBorder.None, filled = true) { _, input ->
        Box(Modifier.fillMaxWidth().padding(Aurora.spacing.small)) { input() }
    }
}

@Composable
private fun TextFileViewer(file: ChatFile, ui: ChatUi) {
    val text = remember(file.bytes) { file.bytes?.decodeToString().orEmpty().sanitizedText() }
    val colors = Aurora.colors
    val html = ui.services.htmlPreview
    var query by remember { mutableStateOf("") }
    var source by remember { mutableStateOf(false) }
    if (file.markdown || file.html && html != null) {
        ChatButton(if (source) S.ChatPreview.text else S.ChatSource.text) { source = !source }
    }
    when {
        !source && file.html && html != null -> html(file, Modifier.fillMaxWidth().height(300.dp))
        !source && file.markdown -> ReadDocument(ChatDraft(text), ui)
        file.name.substringAfterLast('.').lowercase() in setOf("diff", "patch") ||
            file.normalizedMime == "text/x-diff" || file.normalizedMime == "text/x-patch" -> HighlightedCode(text, "diff")
        else -> {
            LabelledInput(S.ChatFind.text, query, "chat-find") { query = it }
            val display = remember(text, query, colors) {
                buildAnnotatedString {
                    append(text)
                    if (query.isNotBlank()) {
                        var start = text.indexOf(query, ignoreCase = true)
                        while (start >= 0) {
                            addStyle(SpanStyle(background = colors.primaryContainer, color = colors.onPrimaryContainer),
                                start, start + query.length)
                            start = text.indexOf(query, start + query.length, ignoreCase = true)
                        }
                    }
                }
            }
            SelectionContainer { Text(display, style = Aurora.typography.code, color = colors.textPrimary) }
        }
    }
}
