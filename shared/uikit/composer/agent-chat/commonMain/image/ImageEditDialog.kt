package ru.aequicor.uikit.chat

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.*
import kotlin.math.roundToInt
import kotlin.uuid.Uuid
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.decodeToImageBitmap
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.primitives.auroraSelectable
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

@Composable
internal fun ImageEditDialog(
    file: ChatFile, original: ImageBitmap, onDismiss: () -> Unit, onSave: (ChatFile) -> Unit,
) {
    val colors = Aurora.colors
    val space = Aurora.spacing
    var history by remember(original) {
        mutableStateOf(ImageEditHistory(ImageEditDocument(IntSize(original.width, original.height), ImageDescription(file.marks))))
    }
    val doc = history.current
    var viewport by remember(doc.size) { mutableStateOf(ImageEditorViewport(fitUpscale = true)) }
    var tool by remember { mutableStateOf<ImageEditorTool?>(null) }
    var settings by remember { mutableStateOf(ImageEditorToolSettings(colors.primary)) }
    var crop by remember(doc.size) { mutableStateOf<IntRect?>(null) }
    var point by remember { mutableStateOf<Offset?>(null) }
    var markIndex by remember { mutableStateOf<Int?>(null) }
    var anchor by remember { mutableStateOf(Offset.Zero) }
    var saving by remember { mutableStateOf(false) }
    val textMeasurer = rememberTextMeasurer()
    val style = (if (settings.mono) Aurora.typography.code else Aurora.typography.body).copy(
        color = settings.color, fontSize = settings.textSize.sp, lineHeight = (settings.textSize * 1.25f).sp,
    )
    fun clear() { point = null; markIndex = null; crop = null; tool = null }
    fun choose(next: ImageEditorTool?) {
        point = null
        markIndex = null
        tool = next
        crop = if (next == ImageEditorTool.Crop) settings.aspect.centered(doc.size) else null
    }
    fun shape(kind: ImageEditAnnotation.Shape.Kind) {
        settings = settings.copy(shape = kind)
        choose(ImageEditorTool.Shapes)
    }
    if (saving) {
        ExportDialog(file, original, doc, { saving = false }, onSave)
        return
    }
    ChatDialog(S.ChatEditImage.text, onDismiss, width = 920.dp, actions = {
        ChatButton(S.ChatCancel.text, onClick = onDismiss)
        ChatButton(S.ChatSaveCopy.text, Modifier.testTag("export-image"), primary = true,
            enabled = crop == null && point == null) { saving = true }
    }) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.fillMaxWidth()) {
            ChatIcon(AuroraIcons.Location, S.ChatPan.text, selected = tool == null) { choose(null) }
            ChatIcon(ChatIcons.Crop, S.ChatCrop.text, Modifier.testTag("tool-crop"), selected = tool == ImageEditorTool.Crop) {
                choose(ImageEditorTool.Crop)
            }
            ChatIcon(ChatIcons.Rotate, S.ChatRotate.text, Modifier.testTag("tool-rotate")) {
                history = history.commit(doc.rotateRight())
                clear()
            }
            ChatIcon(AuroraIcons.Type, S.ChatPlain.text, Modifier.testTag("tool-text"),
                selected = tool == ImageEditorTool.Text) { choose(ImageEditorTool.Text) }
            ChatIcon(ChatIcons.Brush, S.ChatBrush.text, Modifier.testTag("tool-brush"),
                selected = tool == ImageEditorTool.Brush) { choose(ImageEditorTool.Brush) }
            for (kind in ImageEditAnnotation.Shape.Kind.entries) {
                val (icon, label) = when (kind) {
                    ImageEditAnnotation.Shape.Kind.Rectangle -> ChatIcons.Square to S.ChatSquare
                    ImageEditAnnotation.Shape.Kind.Ellipse -> ChatIcons.Circle to S.ChatCircle
                    ImageEditAnnotation.Shape.Kind.Arrow -> ChatIcons.Arrow to S.ChatArrow
                }
                ChatIcon(icon, label.text, Modifier.testTag("tool-$kind"),
                    selected = tool == ImageEditorTool.Shapes && settings.shape == kind) { shape(kind) }
            }
            ChatIcon(AuroraIcons.FieldAdd, S.ChatMark.text, Modifier.testTag("tool-mark"),
                selected = tool == ImageEditorTool.Mark) { choose(ImageEditorTool.Mark) }
            ChatIcon(AuroraIcons.ChevronLeft, S.ChatUndo.text, Modifier.testTag("undo-image"), enabled = history.canUndo) {
                history = history.undo()
                clear()
            }
            ChatIcon(AuroraIcons.ChevronRight, S.ChatRedo.text, Modifier.testTag("redo-image"), enabled = history.canRedo) {
                history = history.redo()
                clear()
            }
        }
        ImageEditorCanvas(
            original = original, document = doc, tool = tool, settings = settings, crop = crop, viewport = viewport,
            onViewport = { viewport = it }, onPan = { viewport = viewport.copy(pan = viewport.pan + it) },
            onCrop = { crop = it }, onAnnotation = { history = history.commit(doc.annotate(it)) },
            onPoint = { point = it; markIndex = null },
            onMark = { idx ->
                tool = ImageEditorTool.Mark
                crop = null
                markIndex = idx
                val mark = doc.description.marks[idx]
                point = Offset(mark.x.toFloat(), mark.y.toFloat())
            },
            onZoomAnchor = { anchor = it },
            modifier = Modifier.fillMaxWidth().height(300.dp).background(colors.surfaceInset, Aurora.shapes.medium),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(space.extraSmall),
            verticalArrangement = Arrangement.spacedBy(space.extraSmall)) {
            ChatIcon(ChatIcons.ZoomOut, S.ChatZoomOut.text, enabled = viewport.zoom > .1f) {
                viewport = viewport.zoomAround(.8f, anchor)
            }
            Text("${(viewport.zoom * 100).roundToInt()}%", Modifier.padding(space.small),
                style = Aurora.typography.caption, color = colors.textSecondary)
            ChatIcon(AuroraIcons.ZoomIn, S.ChatZoomIn.text) { viewport = viewport.zoomAround(1.25f, anchor) }
            ChatIcon(AuroraIcons.GridView, S.ChatCenter.text) { viewport = ImageEditorViewport(fitUpscale = true) }
            Text("${doc.size.width} × ${doc.size.height} px", Modifier.padding(space.small),
                style = Aurora.typography.caption, color = colors.textTertiary)
        }
        when (tool) {
            ImageEditorTool.Crop -> {
                SettingsChoices(S.ChatAspect.text, ImageCropAspect.entries.map {
                    it.name to if (it == ImageCropAspect.Free) S.ChatFree.text else it.label
                }, settings.aspect.name, true) {
                    val next = ImageCropAspect.valueOf(it)
                    settings = settings.copy(aspect = next)
                    crop = next.centered(doc.size)
                }
                ChatButton(S.ChatApply.text, Modifier.testTag("crop-apply"), primary = true) {
                    crop?.let { history = history.commit(doc.crop(it)) }
                    clear()
                }
            }
            ImageEditorTool.Brush, ImageEditorTool.Shapes, ImageEditorTool.Text -> {
                val text = tool == ImageEditorTool.Text
                val palette = listOf(colors.primary, colors.danger, colors.info, colors.success, colors.warning, Color.Black, Color.White)
                val label = S.ChatColor.text
                FlowRow(horizontalArrangement = Arrangement.spacedBy(space.extraSmall),
                    verticalArrangement = Arrangement.spacedBy(space.extraSmall)) {
                    palette.forEachIndexed { i, color ->
                        val selected = color == settings.color
                        Box(Modifier.size(32.dp).clip(Aurora.shapes.pill)
                            .auroraSelectable(selected, Aurora.shapes.pill) { settings = settings.copy(color = color) }
                            .semantics { contentDescription = "$label ${i + 1}" }
                            .padding(3.dp).background(color, Aurora.shapes.pill).border(1.dp, colors.border, Aurora.shapes.pill),
                            contentAlignment = Alignment.Center) {
                            if (selected) Icon(AuroraIcons.Check, null, Modifier.size(16.dp),
                                tint = if (color == Color.White || colors.isDark && color != Color.Black) Color.Black else Color.White)
                        }
                    }
                }
                val sizes = if (text) listOf(12, 16, 24, 32, 48, 72) else listOf(1, 2, 4, 8, 12, 16)
                SettingsChoices(if (text) S.ChatTextSize.text else S.ChatStroke.text,
                    sizes.map { "$it" to "$it" }, (if (text) settings.textSize else settings.width).toString(), true) {
                    settings = if (text) settings.copy(textSize = it.toInt()) else settings.copy(width = it.toInt())
                }
                if (text) ChatButton(S.ChatMono.text, selected = settings.mono) { settings = settings.copy(mono = !settings.mono) }
                if (tool == ImageEditorTool.Shapes && settings.shape != ImageEditAnnotation.Shape.Kind.Arrow) {
                    ChatButton(S.ChatFill.text, selected = settings.fill != null) {
                        settings = settings.copy(fill = if (settings.fill == null) settings.color.copy(alpha = .32f) else null)
                    }
                }
            }
            else -> Unit
        }
        if (tool == ImageEditorTool.Mark || tool == ImageEditorTool.Text) {
            Text(S.ChatImagePoint.text, color = colors.textTertiary, style = Aurora.typography.bodySmall)
        }
    }
    val at = point ?: return
    val editing = markIndex?.let { doc.description.marks.getOrNull(it) }
    val mark = tool == ImageEditorTool.Mark
    var name by remember(at, editing) { mutableStateOf(editing?.name.orEmpty()) }
    var description by remember(at, editing) { mutableStateOf(editing?.description.orEmpty()) }
    fun setMarks(marks: List<ImageMark>) {
        history = history.commit(doc.copy(description = ImageDescription(marks)))
        clear()
    }
    ChatDialog(if (mark) S.ChatMark.text else S.ChatPlain.text, { point = null }, actions = {
        if (editing != null) ChatButton(S.ChatRemove.text) { setMarks(doc.description.marks - editing) }
        ChatButton(S.ChatCancel.text) { point = null }
        ChatButton(S.ChatApply.text, Modifier.testTag("point-apply"), enabled = name.isNotBlank(), primary = true) {
            if (mark) {
                val new = ImageMark(at.x.toInt().coerceIn(0, doc.size.width - 1),
                    at.y.toInt().coerceIn(0, doc.size.height - 1), name, description)
                val marks = doc.description.marks.toMutableList()
                if (editing != null) marks[requireNotNull(markIndex)] = new else marks.add(new)
                setMarks(marks)
            } else {
                val label = textMeasurer.measure(name, style, density = Density(1f))
                history = history.commit(doc.annotate(ImageEditAnnotation.Label(at, label)))
                clear()
            }
        }
    }) {
        LabelledInput(if (mark) S.Name.text else S.ChatPlain.text, name, "point-name", multi = !mark) { name = it }
        if (mark) LabelledInput(S.ChatFileDescription.text, description, "point-description", multi = true) { description = it }
    }
}

private data class PreparedImage(val bytes: ByteArray, val preview: ImageBitmap)

@Composable
private fun ExportDialog(
    file: ChatFile, original: ImageBitmap, doc: ImageEditDocument, onBack: () -> Unit, onSave: (ChatFile) -> Unit,
) {
    val colors = Aurora.colors
    val maxSide = maxOf(doc.size.width, doc.size.height)
    var side by remember { mutableStateOf(maxSide.toString()) }
    var levels by remember { mutableIntStateOf(0) }
    var bake by remember { mutableStateOf(false) }
    val copyLabel = S.ChatCopyName.text
    var name by remember { mutableStateOf(file.name.substringBeforeLast('.') + " - " + copyLabel + ".png") }
    var description by remember { mutableStateOf(file.description) }
    var retry by remember { mutableIntStateOf(0) }
    val target = side.toIntOrNull()?.takeIf { it in 1..maxSide }?.let { doc.size.withLongSide(it) }
    val marks = target?.let { doc.description.resized(doc.size, it) }.orEmpty()
    val measurer = rememberTextMeasurer()
    val style = Aurora.typography.caption.copy(fontSize = 13.sp, color = colors.onPrimary, fontWeight = FontWeight.SemiBold)
    val result by produceState<Result<PreparedImage>?>(null, target, levels, bake, retry) {
        value = null
        if (target == null) return@produceState
        delay(120)
        value = try {
            val pixels = doc.render(original, target)
            if (bake) pixels.drawMarkNumbers(marks, measurer, style, colors)
            val png = withContext(Dispatchers.Default) {
                if (levels == 0) pixels.encodeChatPng() else pixels.encodeCompactAttachmentPng(levels)
            }
            Result.success(PreparedImage(png, if (levels == 0) pixels else png.decodeToImageBitmap()))
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (e: Exception) { Result.failure(e) }
    }
    val ready = result?.getOrNull()
    val validName = name.isNotBlank() && name.none { it.isISOControl() || it == '/' || it == '\\' }
    ChatDialog(S.ChatSaveCopy.text, onBack, width = 600.dp, actions = {
        ChatButton(S.ChatPrevious.text, onClick = onBack)
        ChatButton(S.ChatSaveCopy.text, Modifier.testTag("save-image-copy"),
            enabled = ready != null && validName && target != null, primary = true) {
            if (ready != null) onSave(ChatFile(
                id = Uuid.random().toString(),
                name = if (name.endsWith(".png", true)) name.trim() else "${name.trim()}.png",
                mime = "image/png", bytes = ready.bytes, preview = ready.preview,
                marks = marks, description = description, canLink = file.canLink, deferred = file.deferred,
            ))
        }
    }) {
        when {
            target == null -> Text(S.ChatInvalidDimension.text, color = colors.danger)
            result == null -> Text(S.ChatLoading.text, color = colors.textSecondary)
            ready == null -> {
                Text(S.ChatExportFailed.text, color = colors.danger)
                InlineAction(S.ChatRetry.text) { retry++ }
            }
            else -> {
                Image(ready.preview, S.ChatPreview.text, Modifier.fillMaxWidth().heightIn(max = 185.dp))
                Text("${target.width} × ${target.height} px  ·  ${fileSize(ready.bytes.size.toLong())}",
                    style = Aurora.typography.caption, color = colors.textSecondary)
            }
        }
        LabelledInput(S.ChatLongSide.text, side, "image-long-side") { side = it.filter(Char::isDigit) }
        SettingsChoices(S.ChatQuality.text, listOf("0" to S.ChatOriginal.text, "6" to S.ChatReduced.text,
            "4" to S.ChatCompact.text), levels.toString(), true) { levels = it.toInt() }
        if (marks.isNotEmpty()) {
            ChatButton(S.ChatBake.text, selected = bake, icon = if (bake) AuroraIcons.Check else ChatIcons.Circle) { bake = !bake }
        }
        LabelledInput(S.ChatFileName.text, name, "image-output-name") { name = it }
        if (!validName) Text(S.ChatBadName.text, color = colors.danger)
        LabelledInput(S.ChatFileDescription.text, description, "image-output-description", multi = true) { description = it }
    }
}
