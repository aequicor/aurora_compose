package ru.aequicor.uikit

import ru.aequicor.uikit.gallery.ApiParameter
import ru.aequicor.uikit.gallery.GalleryCatalog
import ru.aequicor.uikit.gallery.GallerySection
import ru.aequicor.uikit.gallery.Stage
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ApiDefaultsTest {
    // Check the actual declarations, including expressions such as remember { ... }.
    // The kit declares public parameters one per line with the closing parenthesis at column zero.
    private val declaration = Regex("""(?ms)^fun (?:<[^>]+> )?(?:(?:Modifier|LazyListScope)\.)?(\w+)\(\n(.*?)^\)""")

    // Widget contracts also document the value objects passed to the entry point.
    private val constructor = Regex("""(?ms)^(?:data )?class (\w+)\(\n(.*?)^\)""")

    private val nested = Regex("""(?ms)^    data class (\w+)\(\n(.*?)^    \)""")
    private val owner = Regex("""(?m)^sealed (?:interface|class) (\w+)\b""")

    @Test
    fun documentedParametersMatchKotlinDeclarations() {
        val folders = File("uikit").walkTopDown().filter {
            it.isFile && it.name == "Page.kt" && it.parentFile.name == "docs"
        }.map { it.parentFile.parentFile }.associateBy { it.name.replace('_', '-') }
        for (component in GalleryCatalog.components) {
            val spec = component.page.spec ?: continue
            // The design guide combines examples from several APIs.
            if (component.section == GallerySection.Design) continue
            val includesModels = component.section == GallerySection.Composer || component.page.group?.path?.firstOrNull()?.id == "ai-chat"
            val folder = folders.getValue(component.id)
            val directories = folder.relativeTo(File("uikit")).invariantSeparatorsPath.split('/').drop(1).dropLast(1)
            assertEquals(component.page.group?.path.orEmpty().map { it.id.replace('-', '_') }, directories, component.id)
            val sourceRoots = buildList {
                add(folder.resolve("commonMain"))
                // AI-chat parts use the public message and request models owned by the widget.
                if (component.page.group?.path?.firstOrNull()?.id == "ai-chat") {
                    add(folders.getValue("agent-chat").resolve("commonMain"))
                }
            }
            val declarations = sourceRoots.asSequence().flatMap { it.walkTopDown() }
                .filter { it.extension == "kt" }
                .flatMap { file ->
                    val source = file.readLines().joinToString("\n")
                    val functions = declaration.findAll(source)
                    val matches = if (includesModels) functions + constructor.findAll(source) + nested.findAll(source)
                    else functions
                    matches.mapNotNull { match ->
                        val name = match.groupValues[1]
                        val qualifier = if (match.value.startsWith("    ")) {
                            // An internal sealed type may also contain nested declarations.
                            val enclosing = owner.findAll(source.substring(0, match.range.first)).lastOrNull()
                                ?: return@mapNotNull null
                            enclosing.groupValues[1] + "."
                        } else ""
                        (qualifier + name) to match
                    }
                }
                .groupBy({ it.first }, { (_, match) ->
                    match.groupValues[2].trim().lines().filterNot { it.trimStart().startsWith("/**") }.map {
                        it.trim().removePrefix("override ").removePrefix("val ").removeSuffix(",").replace("->", "→")
                    }
                })
            val main = if (includesModels) requireNotNull(component.page.codeName)
            else declarations.keys.single {
                it.removePrefix("Aurora").lowercase() == component.id.replace("-", "")
            }
            // The main entry point may itself be overloaded. Compare complete
            // signatures including defaults, preserving counts but not file order.
            val documentedMain = listOf(spec.api) + spec.overloads.filter { it.name == main }.map { it.parameters }
            assertEquals(
                declarations.getValue(main).groupingBy { it }.eachCount(),
                documentedMain.map { it.map(ApiParameter::signature) }.groupingBy { it }.eachCount(),
                component.id,
            )
            if (component.id == "templates") {
                val documented = listOf(main) + spec.parts.map { it.name }
                assertEquals(declarations.keys.filter { it.endsWith("Template") }.sorted(), documented.sorted())
            }
            if (component.id == "dropdown-menu") {
                val documented = listOf(main) + (spec.overloads + spec.parts).map { it.name }
                assertEquals(declarations.flatMap { (name, functions) -> functions.map { name } }.sorted(), documented.sorted())
            }
            for (overload in spec.overloads + spec.parts) {
                val signatures = overload.parameters.map(ApiParameter::signature)
                assertTrue(signatures in declarations.getValue(overload.name), "${overload.name}: $signatures")
            }
        }
    }

    @Test
    fun focusGuideUsesTheThemeAndAllFieldDefaults() {
        val guide = requireNotNull(GalleryCatalog.requireById("focus").page.spec).api.map { it.signature }
        val theme = File("../uikit/core/src/commonMain/kotlin/ru/aequicor/uikit/theme/AuroraTheme.kt")
        val defaultFocus = theme.readLines().single { it.trimStart().startsWith("focus: AuroraFocus = ") }
            .substringAfter(" = ").removeSuffix(",")
        assertTrue("AuroraTheme(themeMode, focus = $defaultFocus)" in guide)
        val fields = GalleryCatalog.bySection(GallerySection.Components)
            .filter { it.page.stage == Stage.Input }
            .flatMap { requireNotNull(it.page.spec).api }
            .map { it.signature }
            .filter { it.startsWith("border:") || it.startsWith("focusIndicator:") }
        assertEquals(fields.toSet(), guide.filter { it.contains(": Field") }.toSet())
    }
}
