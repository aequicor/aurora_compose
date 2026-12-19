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

typealias ComponentId = String

enum class GallerySection(val title: String) {
    Intro("Intro"),
    Agents("AI Agents"),
    Components("Components"),
    Foundation("Foundation"),
    Templates("Templates"),
    Illustrations("Illustrations"),
}

data class ComponentSpec(
    val id: ComponentId,
    val title: String,
    val description: String,
    val section: GallerySection,
    val content: @Composable () -> Unit,
    val snippet: String,
)

object GalleryCatalog {

    val components: List<ComponentSpec> = listOf(
        ComponentSpec(
            id = "todo-list",
            title = "Todo List",
            description = "An agent's task plan with morphing status marks, " +
                "animated strikethrough and a rolling done count.",
            section = GallerySection.Agents,
            content = { TodoListDemo() },
            snippet = ComponentSnippets.todoList,
        ),
        ComponentSpec(
            id = "button",
            title = "Button",
            description = "Primary, secondary and ghost actions with a spring press " +
                "and an animated hover.",
            section = GallerySection.Components,
            content = { ButtonDemo() },
            snippet = ComponentSnippets.button,
        ),
        ComponentSpec(
            id = "card",
            title = "Card",
            description = "A bordered surface container with hover emphasis and a press scale.",
            section = GallerySection.Components,
            content = { CardDemo() },
            snippet = ComponentSnippets.card,
        ),
        ComponentSpec(
            id = "badge",
            title = "Badge",
            description = "Compact pill labels for counts and statuses.",
            section = GallerySection.Components,
            content = { BadgeDemo() },
            snippet = ComponentSnippets.badge,
        ),
        ComponentSpec(
            id = "dropdown-menu",
            title = "Dropdown Menu",
            description = "A menu that scales out of its trigger with a gliding hover highlight, " +
                "submenus, checkbox and radio rows and full keyboard support.",
            section = GallerySection.Components,
            content = { DropdownMenuDemo() },
            snippet = ComponentSnippets.dropdownMenu,
        ),
        ComponentSpec(
            id = "colors",
            title = "Colors",
            description = "Semantic color roles shared by the light, dark and aurora schemes.",
            section = GallerySection.Foundation,
            content = { ColorsDemo() },
            snippet = ComponentSnippets.colors,
        ),
        ComponentSpec(
            id = "typography",
            title = "Typography",
            description = "The type scale from display to caption.",
            section = GallerySection.Foundation,
            content = { TypographyDemo() },
            snippet = ComponentSnippets.typography,
        ),
        ComponentSpec(
            id = "spacing",
            title = "Spacing",
            description = "The spacing scale and screen-level layout gaps.",
            section = GallerySection.Foundation,
            content = { SpacingDemo() },
            snippet = ComponentSnippets.spacing,
        ),
        ComponentSpec(
            id = "shapes",
            title = "Shapes",
            description = "Corner radius tokens from extra small to pill.",
            section = GallerySection.Foundation,
            content = { ShapesDemo() },
            snippet = ComponentSnippets.shapes,
        ),
        ComponentSpec(
            id = "motion",
            title = "Motion",
            description = "Durations, easings and springs used across the kit.",
            section = GallerySection.Foundation,
            content = { MotionDemo() },
            snippet = ComponentSnippets.motion,
        ),
        ComponentSpec(
            id = "icons",
            title = "Icons",
            description = "A hand-drawn ImageVector set tinted by the current theme.",
            section = GallerySection.Foundation,
            content = { IconsDemo() },
            snippet = ComponentSnippets.icons,
        ),
        ComponentSpec(
            id = "templates",
            title = "Templates",
            description = "Reusable screen scaffolds: a catalog grid and a detail page.",
            section = GallerySection.Templates,
            content = { TemplatesDemo() },
            snippet = ComponentSnippets.templates,
        ),
        ComponentSpec(
            id = "illustrations",
            title = "Illustrations",
            description = "A decorative aurora glow and an empty-state scene.",
            section = GallerySection.Illustrations,
            content = { IllustrationsDemo() },
            snippet = ComponentSnippets.illustrations,
        ),
    )

    fun requireById(id: ComponentId): ComponentSpec =
        components.first { it.id == id }

    fun indexOf(id: ComponentId): Int =
        components.indexOfFirst { it.id == id }

    fun bySection(section: GallerySection): List<ComponentSpec> =
        components.filter { it.section == section }
}
