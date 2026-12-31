package ru.aequicor.uikit.pages.text

import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    addedAt = kotlin.time.Instant.parse("2026-12-31T17:00:07.429136Z"),
    section = GallerySection.Components,
    title = AuroraStrings.TextTitle,
    codeName = "AuroraText",
    description = AuroraStrings.TextDescription,
    searchAliases = AuroraStrings.TextKeywords,
    content = { TextDemo() },
    related = listOf("typography", "streaming-text"),
    preview = { ru.aequicor.uikit.components.AuroraText(AuroraStrings.TextSample.text) },
    spec = Specification(
        usage = listOf(
            UsageTopic(AuroraStrings.TextBody, AuroraStrings.TextBehavior, UsageExamples.TextReadingExample),
            UsageTopic(AuroraStrings.TextHeading, AuroraStrings.TextAnatomy, UsageExamples.TextHeadingExample),
        ),
        anatomy = AuroraStrings.TextAnatomy,
        variants = AuroraStrings.TextVariants,
        states = AuroraStrings.TextStates,
        sizing = ComponentSizing(
            width = AuroraStrings.TextLayoutWidth,
            height = AuroraStrings.TextLayoutHeight,
            padding = AuroraStrings.TextLayoutPadding,
        ),
        behavior = AuroraStrings.TextBehavior,
        accessibility = AuroraStrings.TextAccessibility,
        api = listOf(
            ApiParameter("text: String", AuroraStrings.TextApiParameter),
            ApiParameter("modifier: Modifier = Modifier", AuroraStrings.ApiModifier, inOverview = false),
            ApiParameter("style: TextStyle = Aurora.typography.body", AuroraStrings.TextRole),
            ApiParameter("onTextLayout: ((TextLayoutResult) → Unit)? = null", AuroraStrings.TextMeasure),
            ApiParameter("overflow: TextOverflow = TextOverflow.Clip", AuroraStrings.TextWrap),
            ApiParameter("softWrap: Boolean = true", AuroraStrings.TextWrap),
            ApiParameter("maxLines: Int = Int.MAX_VALUE", AuroraStrings.TextLayoutHeight),
            ApiParameter("minLines: Int = 1", AuroraStrings.TextLayoutHeight),
            ApiParameter("color: ColorProducer? = null", AuroraStrings.TextInk),
            ApiParameter("autoSize: TextAutoSize? = null", AuroraStrings.TextScalePolicy),
        ),
        overloads = listOf(
            ApiOverload("AuroraText", listOf(
                ApiParameter("text: AnnotatedString", AuroraStrings.TextApiParameter),
                ApiParameter("modifier: Modifier = Modifier", AuroraStrings.ApiModifier, inOverview = false),
                ApiParameter("style: TextStyle = Aurora.typography.body", AuroraStrings.TextRole),
                ApiParameter("onTextLayout: ((TextLayoutResult) → Unit)? = null", AuroraStrings.TextMeasure),
                ApiParameter("overflow: TextOverflow = TextOverflow.Clip", AuroraStrings.TextWrap),
                ApiParameter("softWrap: Boolean = true", AuroraStrings.TextWrap),
                ApiParameter("maxLines: Int = Int.MAX_VALUE", AuroraStrings.TextLayoutHeight),
                ApiParameter("minLines: Int = 1", AuroraStrings.TextLayoutHeight),
                ApiParameter("inlineContent: Map<String, InlineTextContent> = emptyMap()", AuroraStrings.TextVariants),
                ApiParameter("color: ColorProducer? = null", AuroraStrings.TextInk),
                ApiParameter("autoSize: TextAutoSize? = null", AuroraStrings.TextScalePolicy),
            )),
        ),
        tokens = listOf(Token.Text, Token.Body, Token.Caption),
    ),
)
