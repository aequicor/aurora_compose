package ru.aequicor.uikit.pages.reader_screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import ru.aequicor.uikit.components.AuroraTabs
import ru.aequicor.uikit.composer.*
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.illustrations.*
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    preview = {
        ReaderScreen(
            AuroraStrings.Journal.text, ReaderState.Ready,
            modifier = Modifier.height(168.dp),
            loading = "", error = "", retry = "", onRetry = {}, illustration = {},
            webView = { AuroraBanner(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) },
        )
    },
    section = GallerySection.Composer,
    codeName = "ReaderScreen",
    spec = Specification(
        anatomy = AuroraStrings.ReaderAnatomy,
        variants = AuroraStrings.ReaderVariants,
        states = AuroraStrings.ReaderStates,
        behavior = AuroraStrings.ReaderBehavior,
        keyboard = AuroraStrings.ReaderKeyboard,
        accessibility = AuroraStrings.ReaderAccessibility,
        sizing = ComponentSizing(AuroraStrings.ReaderLayoutWidth, AuroraStrings.ReaderLayoutHeight,
            AuroraStrings.ReaderLayoutPadding),
        requirements = listOf(WidgetRequirement("READ-01", AuroraStrings.ReaderCheck, AuroraStrings.ReaderExpectation)),
        api = listOf(
            ApiParameter("title: String", AuroraStrings.ReaderApiTitle),
            ApiParameter("state: ReaderState", AuroraStrings.ReaderApiState),
            ApiParameter("loading: String", AuroraStrings.ReaderApiLoading),
            ApiParameter("error: String", AuroraStrings.ReaderApiError),
            ApiParameter("retry: String", AuroraStrings.ReaderApiRetry),
            ApiParameter("onRetry: () → Unit", AuroraStrings.ReaderApiRequest),
            ApiParameter("illustration: @Composable () → Unit", AuroraStrings.ReaderApiImage),
            ApiParameter("modifier: Modifier = Modifier", AuroraStrings.ApiModifier),
            ApiParameter("webView: @Composable () → Unit", AuroraStrings.ReaderApiContent),
        ),
        tokens = listOf(Token.Body, Token.Padding, Token.Secondary, Token.Text, Token.Primary),
    ),
    title = AuroraStrings.ReaderScreen,
    keywords = "ReaderScreen",
    searchAliases = AuroraStrings.ReaderKeywords,
    description = AuroraStrings.ReaderDescription,
    stage = Stage.Screen,
    content = { ReaderDemo() },
    snippet = { """
        ReaderScreen(
            title, state, loading, error, retry, onRetry,
            illustration = { EmptyTasksIllustration(Modifier.size(120.dp)) },
            webView = { EmbeddedArticle() },
        )
    """.trimIndent() },
    related = listOf("banner", "illustrations", "button", "address-field"),
)

@Composable
private fun ReaderDemo() {
    var state by remember { mutableStateOf(ReaderState.Error) }
    var retrying by remember { mutableStateOf(false) }
    LaunchedEffect(retrying) {
        if (retrying) {
            delay(850)
            state = ReaderState.Ready
            retrying = false
        }
    }
    Column(Modifier.fillMaxSize().padding(8.dp)) {
        val tabs = listOf(AuroraStrings.Loading, AuroraStrings.Article, AuroraStrings.Error)
        AuroraTabs(tabs.map { it.text }, state.ordinal, {
            retrying = false
            state = ReaderState.entries[it]
        }, labelWidths = tabs.map { it.widestLabel() }, compact = true)
        ReaderScreen(
            AuroraStrings.Journal.text, state,
            AuroraStrings.LoadingArticle.text,
            AuroraStrings.ArticleUnavailable.text,
            AuroraStrings.Retry.text,
            { retrying = true; state = ReaderState.Loading },
            illustration = { EmptyTasksIllustration(Modifier.size(158.dp, 112.dp)) },
        ) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)) {
                AuroraBanner(Modifier.fillMaxWidth().height(172.dp))
                Text(AuroraStrings.ArticleTitle.text, style = Aurora.typography.display)
                for (block in listOf(
                    AuroraStrings.ArticleTiming,
                    AuroraStrings.ArticleMenu,
                    AuroraStrings.ArticleMotion,
                )) Text(block.text, style = Aurora.typography.body)
            }
        }
    }
}
