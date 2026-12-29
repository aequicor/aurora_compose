package ru.aequicor.uikit.gallery

import androidx.compose.runtime.Composable
import ru.aequicor.uikit.tokens.AuroraStrings
import ru.aequicor.uikit.tokens.GalleryLanguage
import ru.aequicor.uikit.tokens.LocalGalleryLanguage

typealias ComponentId = String

data class Label(val ru: String, val en: String = ru) {
    val text: String @Composable get() = if (LocalGalleryLanguage.current == GalleryLanguage.Russian) ru else en
    init { require(ru.isNotBlank() && en.isNotBlank()) }
}

internal fun label(key: AuroraStrings) = Label(key.ru, key.en)

enum class GallerySection(val nameLabel: Label) {
    Design(Label("Дизайн-система", "Design System")),
    Motion(Label("Анимации", "Motion")),
    Effects(Label("Эффекты", "Effects")),
    Components(Label("Компоненты", "Components")),
    Icons(Label("Иконки", "Icons")),
    Illustration(Label("Иллюстрации", "Illustration")),
    Composer(Label("Композиции", "Composer"));

    val title: String @Composable get() = nameLabel.text
}

enum class Stage { Component, Input, Popup, Chat, Grid, Screen }

enum class Token(val path: String) {
    Primary("colors.primary"), Surface("colors.surface"), Inset("colors.surfaceInset"),
    Secondary("colors.textSecondary"), Text("colors.textPrimary"), Error("colors.danger"),
    FocusRing("depth.focusRing"), Border("colors.border"), Pill("shapes.pill"), Small("shapes.small"), Medium("shapes.medium"), Large("shapes.large"),
    Body("typography.body"), Caption("typography.caption"), LabelText("typography.label"),
    Gap("spacing.small"), Padding("spacing.large"), Fast("motion.fast"), Slow("motion.slow"),
    Spring("motion.gentleSpring"), Menu("motion.menu"),
}

data class MotionProfile(
    val title: Label,
    val description: Label,
    val scenarios: List<String>,
    val usage: String,
)

data class Specification(
    val anatomy: Label,
    val variants: Label,
    val states: Label,
    val behavior: Label,
    val accessibility: Label,
    val api: String,
    val tokens: List<Token>,
    val input: Label? = null,
    val keyboard: Label? = null,
    val placement: Label? = null,
    val motion: MotionProfile? = null,
)

data class Page(
    val section: GallerySection,
    val title: Label,
    val description: Label,
    val content: @Composable () -> Unit,
    val snippet: @Composable () -> String,
    val thumbnail: (@Composable () -> Unit)? = null,
    val stage: Stage = Stage.Component,
    val setup: Boolean = false,
    val spec: Specification? = null,
    val keywords: String = "",
    val related: List<String> = emptyList(),
    val order: Int = 0,
) {
    fun register(id: String) = ComponentSpec(id, this)
}

class ComponentSpec(val id: ComponentId, val page: Page, val motionSource: ComponentSpec? = null) {
    val section get() = page.section
    val title: String @Composable get() = page.title.text
    val description: String @Composable get() = page.description.text
    val content = page.content
    val snippet = page.snippet

    fun matches(query: String): Boolean {
        val terms = listOf(id, page.title.ru, page.title.en, page.keywords,
            section.nameLabel.ru, section.nameLabel.en).joinToString(" ").replace('-', ' ')
        return query.trim().split(' ', '-').all { terms.contains(it, ignoreCase = true) }
    }
}

// A motion article is a view of a page. Its examples, measurements and recordings stay
// in the component's own directory. No additional registration or asset copy is needed.
internal fun ComponentSpec.motionArticle(): ComponentSpec? {
    val profile = page.spec?.motion ?: return null
    if (section == GallerySection.Motion) return null
    val event = profile.title
    return ComponentSpec("motion-$id", page.copy(
        section = GallerySection.Motion,
        title = Label("${page.title.ru} · ${event.ru}", "${page.title.en} · ${event.en}"),
        keywords = "$id ${profile.scenarios.joinToString(" ")} анимация",
        description = profile.description,
        snippet = { profile.usage },
        thumbnail = { MiniLabel(event.text, ru.aequicor.uikit.icons.AuroraIcons.Play) },
        related = listOf(id),
        setup = false,
        spec = null,
    ), motionSource = this)
}

object GalleryCatalog {
    private val originals = generatedPages()
    val components = (originals + originals.mapNotNull { it.motionArticle() })
        .sortedWith(compareBy({ it.section }, { it.page.order }, { it.id }))
        .also(::validateCatalog)

    private val index = components.associateBy { it.id }
    fun find(id: ComponentId) = index[id]
    fun requireById(id: ComponentId) = index.getValue(id)
    fun indexOf(id: ComponentId) = components.indexOfFirst { it.id == id }
    fun bySection(section: GallerySection) = components.filter { it.section == section }
}

internal fun validateCatalog(entries: List<ComponentSpec>) {
    val ids = entries.map { it.id }.toSet()
    require(ids.size == entries.size) { "Duplicate page ID" }
    for (entry in entries) {
        val id = entry.id
        val page = entry.page
        require(ids.containsAll(page.related)) { "$id: unknown related page ${page.related - ids}" }
        if (page.section == GallerySection.Components || page.section == GallerySection.Effects) requireNotNull(page.spec) { "$id: missing specification" }
        page.spec?.let { spec ->
            require(spec.api.isNotBlank() && spec.tokens.isNotEmpty()) { "$id: API and tokens required" }
            if (page.stage == Stage.Input) require(spec.input != null && spec.keyboard != null) { "$id: text input behavior" }
            if (page.stage == Stage.Popup) require(spec.keyboard != null && spec.placement != null) { "$id: popup behavior" }
            spec.motion?.let { profile ->
                require(profile.scenarios.isNotEmpty() && profile.scenarios.distinct().size == profile.scenarios.size) {
                    "$id: missing or duplicate motion scenario"
                }
            }
        }
    }
}
