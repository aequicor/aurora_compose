package ru.aequicor.uikit.components.ai_chat.items

import kotlin.test.Test
import kotlin.test.assertEquals
import ru.aequicor.uikit.chat.ToolKind
import ru.aequicor.uikit.tokens.GalleryLanguage

class ToolHeadingTest {
    @Test fun localizedAndAcpPrefixesYieldTheSameTarget() {
        for (kind in ToolKind.entries) {
            val operation = kind.callAppearance().second
            for (language in GalleryLanguage.entries) {
                val label = operation.resolve(language)
                val path = "C:\\project\\src\\Example.kt"
                for (gap in listOf(" ", ":", " · ", " • ", " | ", " — ", " – ", " - ")) {
                    val source = "  ${kind.acp.uppercase()}$gap$label$gap$path  "
                    assertEquals(path, labelWithoutOperation(source, operation.ru, kind), source)
                }
                assertEquals("", labelWithoutOperation(label, operation.ru, kind))
            }
        }
    }

    @Test fun pathComponentsAndNamesWithTheSamePrefixStayIntact() {
        for (path in listOf("README.md", "read.json", "read-me", "read_file.kt", "read/file.md",
            "read\\file.md", "/src/read/file.txt", "src/lines/Чтение.txt", "Edit · файл")) {
            assertEquals(path, labelWithoutOperation(path, "Чтение", ToolKind.Read))
        }
        assertEquals("file", labelWithoutOperation("Чтение · file", "Чтение", ToolKind.Read))
        assertEquals("file", labelWithoutOperation("Правка: file", "Правка", ToolKind.Edit))
        assertEquals("file", labelWithoutOperation("Новая операция: file", "Новая операция", ToolKind.Edit))
        assertEquals("Plan", labelWithoutOperation("Switch mode · Plan", "Mode", ToolKind.SwitchMode))
    }
}
