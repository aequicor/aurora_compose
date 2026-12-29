package ru.aequicor.uikit.pages.animated_collapsing_items

import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.AnimatedCollapsingItems
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.pages.motion.collapsingItems
import ru.aequicor.uikit.gallery.motion.LocalPlayback
import ru.aequicor.uikit.motion.LocalMotionFrame
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    preview = { PeoplePreview() },
    expandedPreview = { PeoplePreview(initiallyExpanded = true) },
    addedAt = kotlin.time.Instant.parse("2026-12-28T17:35:30.060888Z"),
    section = GallerySection.Components,
    title = AuroraStrings.CollapsingItems,
    description = AuroraStrings.CollapsingDescription,
    codeName = "AnimatedCollapsingItems",
    searchAliases = AuroraStrings.CollapsingKeywords,
    content = { Example() },
    spec = Specification(
        usage = listOf(
            UsageTopic(AuroraStrings.GroupSelectionTitle, AuroraStrings.GroupSelectionGuide, UsageExamples.GroupSelectionExample),
            UsageTopic(AuroraStrings.GroupControlTitle, AuroraStrings.GroupControlGuide, UsageExamples.GroupControlExample),
        ),
        anatomy = AuroraStrings.CollapsingAnatomy,
        variants = AuroraStrings.CollapsingVariants,
        states = AuroraStrings.CollapsingStates,
        sizing = ComponentSizing(
            width = AuroraStrings.CollapsingLayoutWidth,
            height = AuroraStrings.CollapsingLayoutHeight,
            padding = AuroraStrings.CollapsingLayoutPadding,
        ),
        behavior = AuroraStrings.CollapsingBehavior,
        accessibility = AuroraStrings.CollapsingAccessibility,
        keyboard = AuroraStrings.CollapsingKeyboard,
        api = listOf(
            ApiParameter("title: String", AuroraStrings.ApiGroupTitle),
            ApiParameter("icon: ImageVector", AuroraStrings.ApiGroupIcon),
            ApiParameter("items: List<T>", AuroraStrings.ApiGroupItems),
            ApiParameter("itemLabel: @Composable (T) → String", AuroraStrings.ApiItemLabel),
            ApiParameter("onSelect: (T) → Unit", AuroraStrings.ApiOnSelect),
            ApiParameter("modifier: Modifier = Modifier", AuroraStrings.ApiModifier, inOverview = false),
            ApiParameter("selectedItem: T? = null", AuroraStrings.ApiSelectedItem),
            ApiParameter("expanded: Boolean? = null", AuroraStrings.ApiExpanded),
            ApiParameter("defaultExpanded: Boolean = false", AuroraStrings.ApiDefaultExpanded, inOverview = false),
            ApiParameter("onExpandedChange: (Boolean) → Unit = {}", AuroraStrings.ApiOnExpandedChange),
            ApiParameter("rail: Boolean = false", AuroraStrings.ApiRail, inOverview = false),
            ApiParameter("showCount: Boolean = false", AuroraStrings.ApiShowCount, inOverview = false),
            ApiParameter("reduceMotion: Boolean = false", AuroraStrings.ApiReduceMotion, inOverview = false),
            ApiParameter("onGroupClick: (() → Unit)? = null", AuroraStrings.ApiOnGroupClick, inOverview = false),
            ApiParameter("groupSelected: Boolean = false", AuroraStrings.ApiGroupSelected, inOverview = false),
            ApiParameter("itemKey: (T) → Any = { it }", AuroraStrings.ApiItemKey, inOverview = false),
        ),
        tokens = listOf(Token.Pill, Token.Border, Token.Primary, Token.Caption, Token.FocusRing),
        motion = collapsingItems,
    ),
    related = listOf("hover-effect", "motion", "focus"),
)

private val people = listOf(AuroraStrings.AllPeople, AuroraStrings.RecentActivity, AuroraStrings.Segments)

@Composable
private fun PeoplePreview(initiallyExpanded: Boolean = false) {
    var selected by remember { mutableStateOf(people.first()) }
    AnimatedCollapsingItems(
        title = AuroraStrings.People.text, icon = AuroraIcons.User,
        items = people, itemLabel = { it.text }, onSelect = { selected = it },
        selectedItem = selected, modifier = Modifier.widthIn(max = 256.dp),
        defaultExpanded = initiallyExpanded,
    )
}

@Composable
private fun Example() {
    val tasks = listOf(AuroraStrings.Today, AuroraStrings.ThisWeek, AuroraStrings.Later)
    var customTitle by rememberExampleValue<String?>("title", null)
    var showCount by rememberExampleValue("showCount", false)
    var rail by rememberExampleValue("rail", false)
    val firstTitle = customTitle ?: AuroraStrings.People.text
    var open by rememberExampleValue("open", setOf(0))
    var selected by rememberExampleValue("selected", people.first())
    val frame = LocalPlayback.current?.frame
    val inspectedGroup = if (selected in tasks) 1 else 0
    val shown = when {
        frame == null -> open
        frame.progress > 0f -> open + inspectedGroup
        else -> open - inspectedGroup
    }
    if (frame != null) SideEffect { open = shown }
    StatePreview(shown, listOf(
        emptySet<Int>() to AuroraStrings.Collapsed,
        setOf(0) to AuroraStrings.PeopleExpanded,
        setOf(1) to AuroraStrings.TasksExpanded,
        setOf(0, 1) to AuroraStrings.BothGroupsExpanded,
    ), { open = it; rail = false }, title = AuroraStrings.Group, code = {
        val groups = listOf(people, tasks).mapIndexed { i, group ->
            val title = if (i == 0) firstTitle else AuroraStrings.Tasks.text
            val items = group.map { it.text }
            """
                AnimatedCollapsingItems(
                    title = ${title.kotlinLiteral()},
                    icon = AuroraIcons.${if (i == 0) "User" else "Tasks"},
                    items = ${items.kotlinList()},
                    itemLabel = { it },
                    selectedItem = selected,
                    onSelect = { selected = it },
                    expanded = $i in open,
                    onExpandedChange = { open = if (it) open + $i else open - $i },
                    showCount = $showCount,
                    rail = $rail,
                )
            """.trimIndent()
        }
        "var open by remember { mutableStateOf(setOf<Int>(${shown.joinToString()})) }\n" +
            "var selected by remember { mutableStateOf(${selected.text.kotlinLiteral()}) }\n" +
            exampleColumn(groups, "2.dp")
    }, properties = {
        PropertyText("title", firstTitle) { customTitle = it }
        PropertyToggle("showCount", showCount, enabled = !rail) { showCount = it }
        PropertyToggle("rail", rail) { rail = it; if (it) open = emptySet() }
    }) {
        Column(Modifier.widthIn(max = 256.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            listOf(people, tasks).forEachIndexed { i, group ->
                CompositionLocalProvider(LocalMotionFrame provides frame?.takeIf { i == inspectedGroup }) {
                    AnimatedCollapsingItems(
                        title = if (i == 0) firstTitle else AuroraStrings.Tasks.text,
                        showCount = showCount, rail = rail,
                        icon = if (i == 0) AuroraIcons.User else AuroraIcons.Tasks,
                        items = group, itemLabel = { it.text },
                        selectedItem = selected, onSelect = { selected = it },
                        expanded = i in shown,
                        onExpandedChange = { open = if (it) open + i else open - i },
                    )
                }
            }
        }
    }
}
