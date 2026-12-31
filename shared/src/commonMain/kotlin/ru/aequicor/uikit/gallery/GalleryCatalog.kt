package ru.aequicor.uikit.gallery

import androidx.compose.runtime.Composable
import ru.aequicor.uikit.primitives.SearchIndex
import ru.aequicor.uikit.primitives.SearchTerms
import ru.aequicor.uikit.tokens.AuroraStrings
import ru.aequicor.uikit.tokens.GalleryLanguage

typealias ComponentId = String

typealias Label = ru.aequicor.uikit.tokens.LocalizedString

enum class GallerySection(val nameLabel: Label, val searchAliases: Label) {
    Design(AuroraStrings.DesignSystem, AuroraStrings.DesignSectionKeywords),
    Components(AuroraStrings.Components, AuroraStrings.ComponentsSectionKeywords),
    Composer(AuroraStrings.Composer, AuroraStrings.ComposerSectionKeywords),
    Icons(AuroraStrings.Icons, AuroraStrings.IconsSectionKeywords),
    Illustration(AuroraStrings.Illustration, AuroraStrings.IllustrationSectionKeywords),
    Motion(AuroraStrings.MotionSection, AuroraStrings.MotionSectionKeywords),
    Effects(AuroraStrings.Effects, AuroraStrings.EffectsSectionKeywords);

    val title: String @Composable get() = nameLabel.text
}

internal val GallerySection.alphabetical: Boolean
    get() = this == GallerySection.Components || this == GallerySection.Composer

internal expect fun titleComparator(languageCode: String): Comparator<String>

enum class Stage { Component, Input, Popup, Chat, Grid, Screen, Guide }

enum class Token(val path: String) {
    Primary("colors.primary"), Surface("colors.surface"), Inset("colors.surfaceInset"),
    Secondary("colors.textSecondary"), Text("colors.textPrimary"), Error("colors.danger"),
    FocusRing("depth.focusRing"), Border("colors.border"), Pill("shapes.pill"), Small("shapes.small"), Medium("shapes.medium"), Large("shapes.large"),
    Body("typography.body"), Caption("typography.caption"), LabelText("typography.label"),
    ButtonLabel("typography.buttonLabel"),
    Gap("spacing.small"), Padding("spacing.large"), Fast("motion.fast"), Slow("motion.slow"),
    Spring("motion.gentleSpring"), Menu("motion.menu");

    val pageId: ComponentId
        get() = if (this == FocusRing) "elevation" else path.substringBefore('.')
}

data class MotionProfile(
    val title: Label,
    val description: Label,
    val scenarios: List<String>,
    val usage: String,
)

data class ApiParameter(
    val signature: String,
    val description: AuroraStrings,
    val inOverview: Boolean = true,
) {
    val name = signature.substringBefore(':').trim()
    val type = signature.substringAfter(": ", "").substringBefore(" = ")
    val defaultValue = signature.substringAfter(" = ", "").ifEmpty { null }

    init { require(signature.isNotBlank()) }
}

data class ApiOverload(val name: String, val parameters: List<ApiParameter>) {
    init { require(name.isNotBlank() && parameters.isNotEmpty()) }
}

data class ComponentSizing(
    val width: Label,
    val height: Label,
    val padding: Label,
    val margin: Label = AuroraStrings.NoOuterMargin,
)

class UsageExample internal constructor(
    val preview: @Composable () -> Unit,
    internal val code: @Composable (UsageValues) -> String,
)

data class UsageTopic(
    val title: Label,
    val body: Label,
    val example: UsageExample,
)

/** A stable requirement ID links the public example to its interaction contract. */
data class WidgetRequirement(val id: String, val title: Label, val expectation: Label) {
    val caption = Label { language -> "$id · ${title.resolve(language)}" }
}

data class Specification(
    val anatomy: Label,
    val variants: Label,
    val states: Label,
    val behavior: Label,
    val accessibility: Label,
    val api: List<ApiParameter>,
    val tokens: List<Token>,
    val input: Label? = null,
    val keyboard: Label? = null,
    val placement: Label? = null,
    val motion: MotionProfile? = null,
    val overloads: List<ApiOverload> = emptyList(),
    val parts: List<ApiOverload> = emptyList(),
    val sizing: ComponentSizing? = null,
    val usage: List<UsageTopic> = emptyList(),
    val requirements: List<WidgetRequirement> = emptyList(),
) {
    val overviewProperties = api.filter { it.inOverview }
}

data class Page(
    val section: GallerySection,
    val title: Label,
    val description: Label,
    val content: @Composable () -> Unit,
    val snippet: (@Composable () -> String)? = null,
    val preview: @Composable () -> Unit = content,
    val stage: Stage = Stage.Component,
    val setup: Boolean = false,
    val spec: Specification? = null,
    val codeName: String? = null,
    val keywords: String = "",
    val searchAliases: Label,
    val related: List<String> = emptyList(),
    /** Functional parts, separate from examples of related patterns. */
    val includes: List<ComponentId> = emptyList(),
    val order: Int = 0,
    val addedAt: kotlin.time.Instant? = null,
    val group: GalleryGroup? = null,
    /** Optional expanded sample used only to measure the space reserved in a group. */
    val expandedPreview: (@Composable () -> Unit)? = null,
) {
    fun register(id: String) = ComponentSpec(id, this)
}

class ComponentSpec(val id: ComponentId, val page: Page, val motionSource: ComponentSpec? = null) {
    val section get() = page.section
    val toolbarTitle: Label = if (section == GallerySection.Components && page.codeName != null) {
        val name = page.codeName.removePrefix("Aurora")
        Label { language ->
            val title = page.title.resolve(language)
            val identifier = if (title == name) page.codeName else name
            "$title | $identifier"
        }
    } else page.title
    val title: String @Composable get() = page.title.text
    val description: String @Composable get() = page.description.text
    val content = page.content
    val snippet get() = requireNotNull(page.snippet) { "Component examples generate code in StatePreview" }

    fun matches(query: String, language: GalleryLanguage = GalleryLanguage.Default): Boolean =
        if (GalleryCatalog.find(id) === this) this in GalleryCatalog.search(query, language)
        else searchTerms(language).matches(query)

    internal fun searchTerms(language: GalleryLanguage) = SearchTerms(
        language, "$id ${page.codeName.orEmpty()} ${page.keywords}", page.title, page.searchAliases, section.nameLabel, section.searchAliases,
        *page.group?.path.orEmpty().map { it.title }.toTypedArray(),
    )
}

// A motion article is a view of a page. Its examples, measurements and recordings stay
// in the component's own directory. No additional registration or asset copy is needed.
internal fun ComponentSpec.motionArticle(): ComponentSpec? {
    val profile = page.spec?.motion ?: return null
    if (section == GallerySection.Motion) return null
    val event = profile.title
    return ComponentSpec("motion-$id", page.copy(
        section = GallerySection.Motion,
        group = null,
        title = Label { language -> "${page.title.resolve(language)} · ${event.resolve(language)}" },
        keywords = "${page.keywords} ${profile.scenarios.joinToString(" ")}",
        description = profile.description,
        snippet = { profile.usage },
        related = listOf(id),
        includes = emptyList(),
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
    // Keep registration order intact for authored sections and startup. Sort by the visible title.
    private val displayOrders = GalleryLanguage.entries.associateWith { language ->
        lazy {
            val byTitle = compareBy<ComponentSpec, String>(titleComparator(language.code)) {
                it.page.title.resolve(language)
            }.thenBy { it.id }
            components.groupBy { it.section }.flatMap { (section, pages) ->
                if (section.alphabetical) pages.sortedWith(byTitle) else pages
            }
        }
    }

    internal fun displayOrder(language: GalleryLanguage) = displayOrders.getValue(language).value

    private val searches = GalleryLanguage.entries.associateWith { language ->
        lazy { SearchIndex(components, language, ComponentSpec::searchTerms) }
    }

    fun search(query: String, language: GalleryLanguage = GalleryLanguage.Default) =
        if (query.isBlank()) components else searches.getValue(language).value.search(query)

    fun find(id: ComponentId) = index[id]
    fun requireById(id: ComponentId) = index.getValue(id)
    fun indexOf(id: ComponentId) = components.indexOfFirst { it.id == id }
    fun byGroup(group: GalleryGroup) = components.filter { group in it.page.group?.path.orEmpty() }
    fun bySection(section: GallerySection) = components.filter { it.section == section }
}

internal fun validateCatalog(entries: List<ComponentSpec>) {
    val ids = entries.map { it.id }.toSet()
    require(ids.size == entries.size) { "Duplicate page ID" }
    val pages = entries.associateBy { it.id }
    val verified = mutableSetOf<ComponentId>()
    val path = linkedSetOf<ComponentId>()
    fun checkParts(id: ComponentId) {
        if (id in verified) return
        require(path.add(id)) { "Circular component dependency: $path / $id" }
        val parts = pages.getValue(id).page.includes
        require(parts.distinct() == parts) { "Duplicate part in $id" }
        for (part in parts) {
            require(pages[part]?.section == GallerySection.Components) { "Missing component $part in $id" }
            checkParts(part)
        }
        path.remove(id)
        verified.add(id)
    }
    entries.forEach { checkParts(it.id) }
    val groups = mutableMapOf<String, GalleryGroup>()
    for (entry in entries) {
        val id = entry.id
        val page = entry.page
        for (group in page.group?.path.orEmpty()) {
            require(group.section == page.section) { "$id: wrong section for ${group.key}" }
            require(groups.getOrPut(group.key) { group } === group) { "$id: conflicting group ${group.key}" }
        }
        if (page.section == GallerySection.Components) {
            requireNotNull(page.addedAt) { "$id: missing addedAt" }
            require(!page.codeName.isNullOrBlank()) { "$id: missing public component name" }
        } else {
            requireNotNull(page.snippet) { "$id: missing usage example" }
        }
        require(ids.containsAll(page.related)) { "$id: unknown related page ${page.related - ids}" }
        if (page.section in setOf(GallerySection.Components, GallerySection.Composer, GallerySection.Effects)) {
            requireNotNull(page.spec) { "$id: missing specification" }
        }
        if (page.section == GallerySection.Composer) {
            val spec = requireNotNull(page.spec)
            require(!page.codeName.isNullOrBlank() && spec.sizing != null && spec.keyboard != null) {
                "$id: widgets need a public name, sizing and keyboard behavior"
            }
            val keys = spec.requirements.map { it.id }
            require(keys.isNotEmpty() && keys.none { it.isBlank() } && keys.distinct().size == keys.size) {
                "$id: widgets need uniquely identified acceptance requirements"
            }
        }
        page.spec?.let { spec ->
            require(spec.api.isNotEmpty() && spec.tokens.isNotEmpty()) { "$id: API and tokens required" }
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
