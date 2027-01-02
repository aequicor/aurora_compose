@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import org.jetbrains.skia.Image
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.components.text_fields.material_classic.AuroraMaterialTextArea
import ru.aequicor.uikit.components.text_fields.material_classic.AuroraMaterialTextField
import ru.aequicor.uikit.components.text_fields.outlined.AuroraOutlinedTextArea
import ru.aequicor.uikit.components.text_fields.outlined.AuroraOutlinedTextField
import ru.aequicor.uikit.components.text_fields.plain.AuroraPlainTextArea
import ru.aequicor.uikit.components.text_fields.plain.AuroraPlainTextField
import ru.aequicor.uikit.components.dropdown.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.composer.AddressField
import ru.aequicor.uikit.gallery.GalleryCatalog
import ru.aequicor.uikit.gallery.GallerySection
import ru.aequicor.uikit.gallery.WorkbenchScreen
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.*
import java.io.File
import kotlin.math.abs
import kotlin.test.*

class ContentSizeTest {
    private val output = File("build/visual-check/resize").apply { mkdirs() }
    private val times = (0..448 step 16).toList() + 800

    private fun DesktopComposeUiTest.sample(
        name: String,
        change: () -> Unit,
        lastFrame: () -> Unit = {},
        measure: DesktopComposeUiTest.() -> Map<String, Int>,
    ): List<String> {
        waitForIdle()
        mainClock.autoAdvance = false
        val frames = mutableListOf(measure())
        change()
        for ((before, now) in times.zipWithNext()) {
            mainClock.advanceTimeBy((now - before).toLong())
            frames += measure()
            if (now == 80 && (name.endsWith("grow") || name == "plain-text-area-1280-0" || name == "badge-320-0")) {
                val image = Image.makeFromBitmap(captureToImage().asSkiaBitmap())
                output.resolve("$name.png").writeBytes(image.encodeToData()!!.bytes)
            }
        }
        lastFrame()
        mainClock.autoAdvance = true
        val jumps = mutableListOf<String>()
        output.resolve("$name.tsv").printWriter().use { writer ->
            writer.println("metric\t" + times.joinToString("\t"))
            for (key in frames.first().keys) {
                val values = frames.map { it.getValue(key) }
                writer.println("$key\t" + values.joinToString("\t"))
                // Ignore integer rounding but reject a single step covering almost the entire change.
                val range = abs(values.last() - values.first())
                if (range > 3 && values.zipWithNext().any { (a, b) -> abs(a - b) >= range * .8f }) {
                    jumps.add("$name / $key $values")
                }
            }
        }
        return jumps
    }

    @Test
    fun changingContentResizesWithoutSteps() = runDesktopComposeUiTest(width = 420, height = 1900) {
        var large by mutableStateOf(false)
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                Column(Modifier.fillMaxSize().background(Aurora.colors.background).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val title = if (large) "Save changes" else "Save"
                    val caption = if (large) "Check this value" else null
                    val lines = if (large) "1\n2\n3\n4\n5\n6" else ""
                    AuroraButton(title, {}, Modifier.testTag("button"), leadingIcon = if (large) AuroraIcons.Check else null)
                    AuroraBadge(title, Modifier.testTag("badge"))
                    AuroraDropdownMenu { AuroraDropdownMenuTrigger(title, Modifier.testTag("trigger")) }
                    AuroraIconButton(if (large) AuroraIcons.Check else AuroraIcons.Add, "Icon", {}, Modifier.testTag("icon"))
                    AuroraCard(Modifier.testTag("card")) { Box(Modifier.size(if (large) 64.dp else 24.dp)) }
                    AnimatedCollapsingItems("Changing rows", AuroraIcons.Home, if (large) listOf("One", "Two") else listOf("One"),
                        { it }, {}, Modifier.testTag("rows"), expanded = true)
                    AnimatedCollapsingItems("Group", AuroraIcons.Home, listOf("One", "Two"), { it }, {},
                        Modifier.testTag("group"), expanded = large)
                    AuroraMaterialTextField("", {}, "Name", Modifier.testTag("material"), errorText = caption)
                    AuroraOutlinedTextField("", {}, "Name", Modifier.testTag("outlined"), errorText = caption)
                    AuroraPlainTextField("", {}, "Name", Modifier.testTag("plain"), errorText = caption)
                    AuroraMaterialTextArea(lines, {}, "Body", Modifier.testTag("material-area"))
                    AuroraOutlinedTextArea(lines, {}, "Body", Modifier.testTag("outlined-area"))
                    AuroraPlainTextArea(lines, {}, "Body", Modifier.testTag("plain-area"))
                    AddressField(if (large) "https://example.org" else "", {}, "Address", "Clear", "Invalid")
                    TodoList("Plan", List(if (large) 3 else 1) { TodoItem("$it", "Row $it") }, Modifier.testTag("tasks"))
                }
            }
        }
        val jumps = mutableListOf<String>()
        for (target in listOf(true, false)) {
            jumps += sample(if (target) "controls-grow" else "controls-shrink", { runOnUiThread { large = target } }) {
                buildMap {
                    for (id in listOf("button", "badge", "trigger", "icon", "card", "rows", "group", "material", "outlined",
                        "plain", "material-area", "outlined-area", "plain-area", "tasks")) {
                        val size = onNodeWithTag(id).fetchSemanticsNode().size
                        put("$id.width", size.width)
                        put("$id.height", size.height)
                    }
                    put("address.width", onNodeWithContentDescription("Address").fetchSemanticsNode().size.width)
                }
            }
        }
        assertTrue(jumps.isEmpty(), jumps.joinToString("\n"))

        val button = onNodeWithTag("button")
        val start = button.fetchSemanticsNode().size.width
        mainClock.autoAdvance = false
        runOnUiThread { large = true }
        mainClock.advanceTimeBy(96)
        val mid = button.fetchSemanticsNode().size.width
        assertTrue(mid > start)
        runOnUiThread { large = false }
        mainClock.advanceTimeByFrame()
        assertTrue(button.fetchSemanticsNode().size.width > start)
        mainClock.advanceTimeBy(800)
        assertEquals(start, button.fetchSemanticsNode().size.width)
    }

    @Test
    fun addingRowsToOpenMenuKeepsTheAnchor() = runDesktopComposeUiTest(width = 420, height = 420) {
        var count by mutableIntStateOf(1)
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                AuroraDropdownMenu {
                    AuroraDropdownMenuTrigger("Menu")
                    AuroraDropdownMenuContent(Modifier.width(224.dp).testTag("panel")) {
                        repeat(count) { AuroraDropdownMenuItem("Item $it", {}) }
                    }
                }
            }
        }
        val trigger = onNodeWithText("Menu")
        trigger.performClick()
        val anchor = trigger.fetchSemanticsNode().boundsInRoot
        val panel = onNodeWithTag("panel")
        val start = panel.fetchSemanticsNode().size.height
        val jumps = sample("menu-items-grow", { runOnUiThread { count = 4 } }) {
            assertEquals(anchor, trigger.fetchSemanticsNode().boundsInRoot)
            mapOf("height" to panel.fetchSemanticsNode().size.height)
        }
        assertTrue(panel.fetchSemanticsNode().size.height > start)
        assertTrue(jumps.isEmpty(), jumps.joinToString())
    }

    @Test
    fun tooltipChangesWidthWithoutMovingTheTarget() = runDesktopComposeUiTest(width = 420, height = 250) {
        var more by mutableStateOf(false)
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                Box(Modifier.fillMaxSize().background(Aurora.colors.background),
                    contentAlignment = androidx.compose.ui.Alignment.Center) {
                    AuroraTooltip(if (more) "Сохранить документ на компьютере" else "Сохранить", visible = true) {
                        AuroraButton("Документ", {})
                    }
                }
            }
        }
        val trigger = onNodeWithText("Документ")
        val anchor = trigger.fetchSemanticsNode().boundsInRoot
        // Desktop's popup semantics cover the whole window. Measure the painted hint instead.
        fun hintWidth(): Int {
            val pixels = captureToImage().toPixelMap()
            val y = anchor.top.toInt() - 16
            val background = pixels[0, y]
            val left = (0 until pixels.width).first { pixels[it, y] != background }
            val right = (pixels.width - 1 downTo left).first { pixels[it, y] != background }
            return right - left + 1
        }
        val start = hintWidth()
        val jumps = sample("tooltip-grow", { runOnUiThread { more = true } }) {
            assertEquals(anchor, trigger.fetchSemanticsNode().boundsInRoot)
            mapOf("width" to hintWidth())
        }
        assertTrue(hintWidth() > start)
        assertTrue(jumps.isEmpty(), jumps.joinToString())
    }

    @Test
    fun previewChangesKeepTheSelectorAndMoveTheFooterSmoothly() {
        val jumps = mutableListOf<String>()
        for (width in listOf(320, 1280)) runDesktopComposeUiTest(width = width, height = 1100) {
            var page by mutableStateOf("badge")
            setContent {
                AuroraTheme(if (width == 320) ThemeMode.AuroraDark else ThemeMode.AuroraLight) {
                    Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                        key(page) { WorkbenchScreen(GalleryCatalog.requireById(page), {}, compact = width == 320) }
                    }
                }
            }
            val selector = onNodeWithTag("preview-state")
            val radio = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)
            for (entry in GalleryCatalog.bySection(GallerySection.Components)) {
                val id = entry.id
                runOnUiThread { page = id }
                val initial = selector.fetchSemanticsNode().boundsInRoot
                val states = when (id) {
                    "animated-collapsing-items" -> listOf("Свёрнуто", "Открыты задачи", "Открыты контакты")
                    "alert", "status-dot" -> listOf("Сведения", "Внимание", "Ошибка", "Успех")
                    "avatar" -> listOf("Компактный", "Крупный", "По умолчанию")
                    "divider" -> listOf("Пунктир", "Сплошная линия")
                    "progress" -> listOf("Ожидание", "Без оценки объёма", "Готово", "Загрузка")
                    "badge" -> listOf("Готово", "Все")
                    "button" -> listOf("Наведение", "Нажатие", "Обычное")
                    "icon-button" -> listOf("Выбрана", "Обычная")
                    "card" -> listOf("Развёрнуто", "Свёрнуто")
                    "text" -> listOf("Заголовок", "Подпись", "Основной текст")
                    "streaming-text" -> listOf("Развёрнуто", "Свёрнуто", "Идёт передача", "Развёрнуто")
                    "dropdown-menu" -> listOf("С линией", "Закрыто")
                    "pagination" -> listOf("Страница 1", "Страница 5", "Страница 3")
                    "select" -> listOf("Нет выбора", "SVG", "PNG", "PDF")
                    "tooltip" -> listOf("Видна", "Скрыта", "Автоматически")
                    "filled-text-field", "floating-text-field", "password-text-field",
                    "prefix-text-field", "tags-text-field", "search-text-field",
                    "plain-text-field", "plain-text-area", "outlined-text-field", "outlined-text-area",
                    "underlined-text-field", "underlined-text-area", "material-text-field", "material-text-area" -> {
                        if (width == 320) listOf("Все", "Ошибка", "Пустое", "Заполнено", "Отключено")
                        else listOf("Ошибка", "Пустое", "Все", "Отключено", "Заполнено")
                    }
                    else -> {
                        check(entry.page.group?.path?.firstOrNull()?.id in setOf("ai-chat", "selection")) {
                            "Add state transitions for $id"
                        }
                        selector.performClick()
                        waitForIdle()
                        val options = onAllNodes(radio and hasAnyAncestor(isPopup())).fetchSemanticsNodes()
                        val titles = options.map { it.config[SemanticsProperties.Text].single().text }
                        assertTrue(titles.size >= 2, id)
                        onNodeWithTag("preview-state-option-0").performClick()
                        waitForIdle()
                        titles.drop(1) + titles.first()
                    }
                }
                for ((index, state) in states.withIndex()) {
                    selector.performClick()
                    val item = onNode(hasText(state) and radio and hasAnyAncestor(isPopup())).assertExists()
                    val liveStream = id == "streaming-text" && state == "Идёт передача"
                    jumps += sample("$id-$width-$index", { item.performClick() }, lastFrame = {
                        if (liveStream) {
                            // At 800 ms the demo is still emitting. Waiting for idle first
                            // would also complete the stream and automatically fold it.
                            selector.assertTextEquals(state)
                            onNodeWithTag("stream-status", useUnmergedTree = true).assertExists()
                            assertEquals(initial, selector.fetchSemanticsNode().boundsInRoot)
                        }
                    }) {
                        val live = onNodeWithTag("live-preview").fetchSemanticsNode().boundsInRoot
                        val footer = onNodeWithTag("preview-size").fetchSemanticsNode().boundsInRoot
                        buildMap {
                            put("height", live.height.toInt())
                            put("footer", footer.top.toInt())
                            if (id == "dropdown-menu") put("width", onNodeWithTag("menu-trigger").assertTextEquals("Параметры").fetchSemanticsNode().size.width)
                        }
                    }
                    if (liveStream) {
                        mainClock.advanceTimeBy(9000)
                        selector.assertTextEquals("Свёрнуто")
                        onNodeWithTag("stream-status", useUnmergedTree = true).assertDoesNotExist()
                    } else selector.assertTextEquals(state)
                    assertEquals(initial, selector.fetchSemanticsNode().boundsInRoot)
                }
                if (id == "badge") {
                    selector.performClick()
                    onNode(hasText("Готово") and radio).performClick()
                    jumps += sample("reset-$width", { onNodeWithTag("preview-reset").performClick() }) {
                        mapOf("height" to onNodeWithTag("live-preview").fetchSemanticsNode().size.height)
                    }
                    selector.assertTextEquals("Все")
                }
            }
        }
        assertTrue(jumps.isEmpty(), jumps.joinToString("\n"))
    }
}
