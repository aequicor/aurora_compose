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
    private val declaration = Regex("""(?ms)^fun (?:<[^>]+> )?(?:Modifier\.)?(\w+)\(\n(.*?)^\)""")

    @Test
    fun documentedParametersMatchKotlinDeclarations() {
        val folders = File("uikit").walkTopDown().maxDepth(2)
            .filter { it.resolve("docs/Page.kt").isFile }.associateBy { it.name }
        for (component in GalleryCatalog.components) {
            val spec = component.page.spec ?: continue
            // The design guide combines examples from several APIs.
            if (component.section == GallerySection.Design) continue
            val declarations = folders.getValue(component.id).resolve("commonMain").walkTopDown()
                .filter { it.extension == "kt" }
                .flatMap { declaration.findAll(it.readLines().joinToString("\n")) }
                .groupBy({ it.groupValues[1] }, { match ->
                    match.groupValues[2].trim().lines().map { it.trim().removeSuffix(",").replace("->", "→") }
                })
            val main = declarations.keys.single {
                it.removePrefix("Aurora").lowercase() == component.id.replace("-", "")
            }
            assertEquals(declarations.getValue(main).single(), spec.api.map(ApiParameter::signature), component.id)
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
        val theme = File("src/commonMain/kotlin/ru/aequicor/uikit/theme/AuroraTheme.kt")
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
