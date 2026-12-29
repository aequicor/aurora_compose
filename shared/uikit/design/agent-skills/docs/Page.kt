package ru.aequicor.uikit.pages.agent_skills

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import aurora_compose.shared.generated.resources.Res
import kotlinx.coroutines.CancellationException
import org.jetbrains.compose.resources.ExperimentalResourceApi
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.components.CopyButton
import ru.aequicor.uikit.effects.hoverAction
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.primitives.GalleryText as Text
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.primitives.SearchIndex
import ru.aequicor.uikit.primitives.SearchTerms
import ru.aequicor.uikit.tokens.AuroraStrings
import ru.aequicor.uikit.tokens.LocalGalleryLanguage

internal val page = Page(
    section = GallerySection.Design,
    title = AuroraStrings.AgentSkills,
    description = AuroraStrings.AgentSkillsDescription,
    keywords = "harness codex " + projectSkillIds.joinToString(" "),
    searchAliases = AuroraStrings.AgentKeywords,
    order = 100,
    stage = Stage.Guide,
    preview = {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(AuroraIcons.Sparkles, null, Modifier.size(30.dp), tint = Aurora.colors.primary)
            Text("skills/*/SKILL.md", style = Aurora.typography.code, color = Aurora.colors.textSecondary)
        }
    },
    content = { SkillLibrary() },
    snippet = { """
        python3 scripts/catalog.py list
        python3 scripts/catalog.py check
        ./gradlew :shared:checkAuroraPages :shared:jvmTest :desktopApp:test
        ./gradlew :androidApp:assembleDebug :webApp:compileKotlinJs :webApp:compileKotlinWasmJs
    """.trimIndent() },
)

private class Skill(val id: String, val source: String) {
    val path = "skills/$id/SKILL.md"
    private val lines = source.lines()
    private val end = lines.drop(1).indexOf("---") + 1
    private val header = lines.take(end).drop(1).associate {
        it.substringBefore(':').trim() to it.substringAfter(':').trim().removeSurrounding("\"")
    }
    val order = header["aurora-order"]?.toIntOrNull() ?: Int.MAX_VALUE
    val title = translated("title", id)
    private val summary = header["description"]?.takeIf { it.isNotBlank() } ?: path
    val description = translated("description", summary)
    val aliases = translated("keywords", "")
    // Keep full-text search in the original instructions, excluding other locales' metadata.
    val instructions = lines.drop(end + 1).joinToString("\n")
    private fun translated(field: String, fallback: String) = Label { language ->
        header["$field-${language.code}"] ?: header["$field-en"] ?: fallback
    }
    val body = instructions.lines().filter { it.isNotBlank() }
}

@OptIn(ExperimentalResourceApi::class)
@Composable
private fun SkillLibrary() {
    var query by remember { mutableStateOf("") }
    var open by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    val library by produceState<Result<List<Skill>>?>(null, attempt) {
        value = null
        value = try {
            Result.success(projectSkillIds.map { id ->
                Skill(id, Res.readBytes("files/skills/$id/SKILL.md").decodeToString())
            }.sortedBy { it.order })
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Result.failure(error)
        }
    }
    val skills = library?.getOrNull()
    Column(Modifier.fillMaxWidth().testTag("skill-library"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(page.description.text, style = Aurora.typography.body, color = Aurora.colors.textSecondary)
        if (skills == null) {
            if (library == null) Text(AuroraStrings.SkillsLoading.text)
            else Text(AuroraStrings.SkillsError.text,
                modifier = Modifier.hoverAction(Aurora.shapes.small) { attempt++ }.padding(12.dp),
                color = Aurora.colors.primary)
            return@Column
        }
        val language = LocalGalleryLanguage.current
        val index = remember(skills, language) {
            SearchIndex(skills, language) { skill, locale ->
                SearchTerms(locale, skill.path, skill.title, skill.description, skill.aliases,
                    instructions = skill.instructions)
            }
        }
        val matches = remember(index, query) {
            index.search(query).sortedBy { !it.path.contains(query.trim(), ignoreCase = true) }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Search(query, { query = it }, AuroraStrings.SkillsSearch.text,
                "skill-search", Modifier.weight(1f))
            Text("${matches.size} / ${skills.size}", style = Aurora.typography.caption, color = Aurora.colors.textSecondary)
        }
        if (matches.isEmpty()) Text(AuroraStrings.SkillsEmpty.text,
            style = Aurora.typography.body, color = Aurora.colors.textSecondary)
        for (skill in matches) key(skill.id) {
            SkillRow(skill, open == skill.id) { open = if (open == skill.id) null else skill.id }
        }
    }
}

@Composable
private fun SkillRow(skill: Skill, expanded: Boolean, toggle: () -> Unit) {
    val colors = Aurora.colors
    val shape = Aurora.shapes.large
    val state = if (expanded) AuroraStrings.Expanded.text else AuroraStrings.Collapsed.text
    Column(Modifier.fillMaxWidth().border(1.dp, colors.border, shape).smoothContentSize()) {
        Row(Modifier.fillMaxWidth().testTag("skill-${skill.id}")
            .semantics { stateDescription = state }
            .hoverAction(shape, if (expanded) colors.navigationSelected else colors.background, onClick = toggle)
            .padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(if (expanded) AuroraIcons.ChevronDown else AuroraIcons.ChevronRight, null,
                Modifier.padding(top = 6.dp).size(20.dp), tint = colors.primary)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(skill.title.text, Modifier.weight(1f), style = Aurora.typography.titleMedium, color = colors.textPrimary)
                    CopyButton(skill.source, AuroraStrings.Copy.text + " " + skill.id)
                }
                Text(skill.description.text, style = Aurora.typography.bodySmall, color = colors.textSecondary)
                Text(skill.path, style = Aurora.typography.code, color = colors.primary)
            }
        }
        if (expanded) {
            SelectionContainer {
                Column(Modifier.fillMaxWidth().testTag("skill-body-${skill.id}").padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (line in skill.body) Instruction(line)
                }
            }
        }
    }
}

@Composable
private fun Instruction(line: String) {
    val heading = line.takeWhile { it == '#' }.length
    val type = Aurora.typography
    val colors = Aurora.colors
    if (heading > 0) {
        Text(line.drop(heading).trimStart(), style = (if (heading == 1) type.titleLarge else type.titleMedium)
            .copy(fontWeight = FontWeight.SemiBold), color = colors.textPrimary, modifier = Modifier.padding(top = 6.dp))
    } else {
        val code = SpanStyle(fontFamily = type.code.fontFamily, color = colors.primary, background = colors.surfaceInset)
        val text = buildAnnotatedString {
            line.split('`').forEachIndexed { i, part ->
                if (i % 2 == 0) append(part) else withStyle(code) { append(part) }
            }
        }
        Text(text, style = type.body, color = colors.textPrimary)
    }
}
