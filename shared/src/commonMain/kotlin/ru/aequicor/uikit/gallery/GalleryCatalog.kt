package ru.aequicor.uikit.gallery

import androidx.compose.runtime.Composable
import ru.aequicor.uikit.gallery.demos.BadgeDemo
import ru.aequicor.uikit.gallery.demos.ButtonDemo
import ru.aequicor.uikit.gallery.demos.CardDemo
import ru.aequicor.uikit.gallery.demos.ColorsDemo
import ru.aequicor.uikit.gallery.demos.DropdownMenuDemo
import ru.aequicor.uikit.gallery.demos.IconsDemo
import ru.aequicor.uikit.gallery.demos.IllustrationsDemo
import ru.aequicor.uikit.gallery.demos.MotionDemo
import ru.aequicor.uikit.gallery.demos.ShapesDemo
import ru.aequicor.uikit.gallery.demos.SpacingDemo
import ru.aequicor.uikit.gallery.demos.TemplatesDemo
import ru.aequicor.uikit.gallery.demos.TodoListDemo
import ru.aequicor.uikit.gallery.demos.TypographyDemo
import ru.aequicor.uikit.tokens.AuroraStrings

typealias ComponentId = String

enum class GallerySection(private val titleKey: AuroraStrings) {
    Intro(AuroraStrings.Intro),
    Agents(AuroraStrings.Agents),
    Components(AuroraStrings.Components),
    Foundation(AuroraStrings.Foundation),
    Templates(AuroraStrings.Templates),
    Illustrations(AuroraStrings.Illustrations);

    val title: String @Composable get() = titleKey.text
}

data class ComponentSpec(
    val id: ComponentId,
    private val titleKey: AuroraStrings,
    private val descriptionKey: AuroraStrings,
    val section: GallerySection,
    val content: @Composable () -> Unit,
    val snippet: @Composable () -> String,
) {
    val title: String @Composable get() = titleKey.text
    val description: String @Composable get() = descriptionKey.text
}

object GalleryCatalog {

    val components: List<ComponentSpec> = listOf(
        ComponentSpec(
            id = "todo-list",
            titleKey = AuroraStrings.TodoList,
            descriptionKey = AuroraStrings.TodoListDescription,
            section = GallerySection.Agents,
            content = { TodoListDemo() },
            snippet = { ComponentSnippets.todoList },
        ),
        ComponentSpec(
            id = "button",
            titleKey = AuroraStrings.Button,
            descriptionKey = AuroraStrings.ButtonDescription,
            section = GallerySection.Components,
            content = { ButtonDemo() },
            snippet = { ComponentSnippets.button },
        ),
        ComponentSpec(
            id = "card",
            titleKey = AuroraStrings.Card,
            descriptionKey = AuroraStrings.CardDescription,
            section = GallerySection.Components,
            content = { CardDemo() },
            snippet = { ComponentSnippets.card },
        ),
        ComponentSpec(
            id = "badge",
            titleKey = AuroraStrings.Badge,
            descriptionKey = AuroraStrings.BadgeDescription,
            section = GallerySection.Components,
            content = { BadgeDemo() },
            snippet = { ComponentSnippets.badge },
        ),
        ComponentSpec(
            id = "dropdown-menu",
            titleKey = AuroraStrings.DropdownMenu,
            descriptionKey = AuroraStrings.DropdownMenuDescription,
            section = GallerySection.Components,
            content = { DropdownMenuDemo() },
            snippet = { ComponentSnippets.dropdownMenu },
        ),
        ComponentSpec(
            id = "colors",
            titleKey = AuroraStrings.Colors,
            descriptionKey = AuroraStrings.ColorsDescription,
            section = GallerySection.Foundation,
            content = { ColorsDemo() },
            snippet = { ComponentSnippets.colors },
        ),
        ComponentSpec(
            id = "typography",
            titleKey = AuroraStrings.Typography,
            descriptionKey = AuroraStrings.TypographyDescription,
            section = GallerySection.Foundation,
            content = { TypographyDemo() },
            snippet = { ComponentSnippets.typography },
        ),
        ComponentSpec(
            id = "spacing",
            titleKey = AuroraStrings.Spacing,
            descriptionKey = AuroraStrings.SpacingDescription,
            section = GallerySection.Foundation,
            content = { SpacingDemo() },
            snippet = { ComponentSnippets.spacing },
        ),
        ComponentSpec(
            id = "shapes",
            titleKey = AuroraStrings.Shapes,
            descriptionKey = AuroraStrings.ShapesDescription,
            section = GallerySection.Foundation,
            content = { ShapesDemo() },
            snippet = { ComponentSnippets.shapes },
        ),
        ComponentSpec(
            id = "motion",
            titleKey = AuroraStrings.Motion,
            descriptionKey = AuroraStrings.MotionDescription,
            section = GallerySection.Foundation,
            content = { MotionDemo() },
            snippet = { ComponentSnippets.motion },
        ),
        ComponentSpec(
            id = "icons",
            titleKey = AuroraStrings.Icons,
            descriptionKey = AuroraStrings.IconsDescription,
            section = GallerySection.Foundation,
            content = { IconsDemo() },
            snippet = { ComponentSnippets.icons },
        ),
        ComponentSpec(
            id = "templates",
            titleKey = AuroraStrings.Templates,
            descriptionKey = AuroraStrings.TemplatesDescription,
            section = GallerySection.Templates,
            content = { TemplatesDemo() },
            snippet = { ComponentSnippets.templates },
        ),
        ComponentSpec(
            id = "illustrations",
            titleKey = AuroraStrings.Illustrations,
            descriptionKey = AuroraStrings.IllustrationsDescription,
            section = GallerySection.Illustrations,
            content = { IllustrationsDemo() },
            snippet = { ComponentSnippets.illustrations },
        ),
    )

    fun requireById(id: ComponentId): ComponentSpec =
        components.first { it.id == id }

    fun indexOf(id: ComponentId): Int =
        components.indexOfFirst { it.id == id }

    fun bySection(section: GallerySection): List<ComponentSpec> =
        components.filter { it.section == section }
}
