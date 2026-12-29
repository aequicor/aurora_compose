package ru.aequicor.uikit.gallery

import kotlin.test.*
import ru.aequicor.uikit.tokens.AuroraStrings
import ru.aequicor.uikit.tokens.GalleryLanguage

class LocalizationTest {
    @Test
    fun languageTagsAndTranslations() {
        assertNull(GalleryLanguage.fromCode("unknown"))
        assertNull(GalleryLanguage.fromCode(null))
        for (language in GalleryLanguage.entries) {
            assertEquals(language, GalleryLanguage.fromCode(" ${language.code.uppercase()}-XX "))
            assertEquals(language, GalleryLanguage.fromCode("${language.code}_XX"))
            for (key in AuroraStrings.entries) {
                val value = key.resolve(language)
                assertTrue(value.isNotBlank() && !value.startsWith("TODO_"), "$language $key")
            }
            for (entry in GalleryCatalog.components) {
                val title = entry.page.title.resolve(language)
                assertTrue(entry.matches(title, language), "$language $title")
                assertTrue(entry.matches(entry.page.title.en, language), "$language ${entry.id}")
                val aliases = entry.page.searchAliases
                assertTrue(aliases.resolve(language).isNotBlank(), "${entry.id} $language")
                assertTrue(entry.matches(aliases.resolve(language), language), "${entry.id} $language")
                assertTrue(entry.matches(aliases.en, language), "${entry.id} $language")
                entry.motionSource?.let { source ->
                    val event = source.page.spec!!.motion!!.title.resolve(language)
                    assertEquals("${source.page.title.resolve(language)} · $event", title)
                }
            }
        }
    }

    @Test
    fun translatedArgumentsCanChangePosition() {
        assertEquals("¡Hola, Ada!", ru.aequicor.sayHello("Ada", GalleryLanguage.Spanish))
        assertEquals("Gruppe Kontakte aufklappen",
            AuroraStrings.ExpandGroup.resolve(GalleryLanguage.German).replace("{title}", "Kontakte"))
    }

    @Test
    fun languagesMatchTheirResourceFiles() {
        val expected = mapOf("ru" to "Главная", "en" to "Home", "es" to "Inicio",
            "fr" to "Accueil", "de" to "Startseite", "pt" to "Início")
        assertEquals(expected, GalleryLanguage.entries.associate { it.code to AuroraStrings.Home.resolve(it) })
        assertTrue(GalleryCatalog.requireById("dropdown-menu").matches("MENÚ desplegable", GalleryLanguage.Spanish))
        assertTrue(GalleryCatalog.requireById("motion-button").matches("Schaltfläche Drücken", GalleryLanguage.German))
        assertTrue(GalleryCatalog.requireById("button").matches("composants bouton", GalleryLanguage.French))
    }

    @Test
    fun componentGuidesCoverTheSameParametersInEveryLanguage() {
        val fields = mutableListOf<Label>()
        for (entry in GalleryCatalog.bySection(GallerySection.Components)) {
            val spec = requireNotNull(entry.page.spec)
            val sizing = assertNotNull(spec.sizing, entry.id)
            val expected = spec.overviewProperties.map { it.name }
            assertEquals(expected.distinct(), expected, entry.id)
            assertTrue(expected.size >= 2, entry.id)
            assertFalse("modifier" in expected || "interactionSource" in expected, entry.id)
            if (entry.page.stage == Stage.Input) {
                fields += entry.page.description
                assertTrue(expected.containsAll(listOf("value", "onValueChange", "label", "placeholder", "errorText", "enabled")))
            }
            for (language in GalleryLanguage.entries) {
                val guide = spec.overviewProperties.map { it.description } +
                    listOf(sizing.width, sizing.height, sizing.padding, sizing.margin)
                for (label in guide) {
                    val text = label.resolve(language)
                    assertTrue(text.isNotBlank() && !text.startsWith("TODO_"), "${entry.id} $language")
                }
            }
        }
        for (language in GalleryLanguage.entries) {
            assertEquals(fields.size, fields.map { it.resolve(language) }.distinct().size, language.code)
        }
    }

    @Test
    fun everyComponentHasLocalizedUseCasesAndAnExample() {
        fun identifiers(text: String) = text.split('`').filterIndexed { i, _ -> i % 2 == 1 }.sorted()
        for (entry in GalleryCatalog.bySection(GallerySection.Components)) {
            val topics = requireNotNull(entry.page.spec).usage
            assertTrue(topics.size >= 2, entry.id)
            assertEquals(topics.size, topics.map { it.example }.distinct().size, entry.id)
            for (language in GalleryLanguage.entries) {
                val titles = topics.map { it.title.resolve(language) }
                assertTrue(titles.none { it.isBlank() }, entry.id)
                assertEquals(topics.size, titles.distinct().size, "${entry.id} $language")
                for (topic in topics) {
                    val parts = topic.body.resolve(language).split('`')
                    assertTrue(parts.size % 2 == 1 && parts.joinToString("").isNotBlank(), "${entry.id} $language")
                    assertEquals(identifiers(topic.body.en), identifiers(topic.body.resolve(language)),
                        "${entry.id} $language ${topic.title.en}")
                }
            }
        }
    }

    @Test
    fun searchCombinesOnlyEnglishAndTheChosenLocale() {
        val badge = GalleryCatalog.requireById("badge")
        assertTrue(badge.matches("PILL-счётчик", GalleryLanguage.Russian))
        assertTrue(badge.matches("pill Zähler", GalleryLanguage.German))
        assertFalse(badge.matches("счетчик", GalleryLanguage.English))
        assertFalse(badge.matches("Zähler", GalleryLanguage.Russian))
        assertFalse(badge.matches("Метка", GalleryLanguage.French))
        assertFalse(badge.matches("composants", GalleryLanguage.Spanish))
        assertTrue(GalleryCatalog.requireById("dropdown-menu").matches("menu seleccion", GalleryLanguage.Spanish))
        assertTrue(GalleryCatalog.requireById("plain-text-area").matches("borderless комментарий"))
        assertTrue(GalleryCatalog.requireById("underlined-text-field").matches("нижняя линия single"))
        assertTrue(GalleryCatalog.requireById("motion-material-text-field").matches("AuroraMaterialTextField фокус"))
        assertTrue(GalleryCatalog.components.none { it.matches("not-a-component", GalleryLanguage.English) })
        assertTrue(GalleryCatalog.requireById("motion-todo-list").matches("анимация checklist счетчик"))
        assertTrue(GalleryCatalog.requireById("motion-dropdown-menu").matches("glide селект"))
        assertTrue(GalleryCatalog.components.all { it.matches("   ", GalleryLanguage.French) })
    }

    @Test
    fun everyApiEntryHasLocalizedKDocContent() {
        for (component in GalleryCatalog.components) {
            val spec = component.page.spec ?: continue
            for (parameters in listOf(spec.api) + (spec.overloads + spec.parts).map { it.parameters }) {
                assertTrue(parameters.isNotEmpty(), component.id)
                assertEquals(parameters.size, parameters.distinctBy { it.signature }.size, component.id)
                for (parameter in parameters) {
                    val values = GalleryLanguage.entries.map { parameter.description.resolve(it) }
                    assertTrue(values.all { it.isNotBlank() && "/*" !in it && "*/" !in it },
                        "${component.id} ${parameter.signature}")
                    assertTrue(values.distinct().size > 1, "${component.id} ${parameter.signature}")
                }
            }
        }
    }
}
