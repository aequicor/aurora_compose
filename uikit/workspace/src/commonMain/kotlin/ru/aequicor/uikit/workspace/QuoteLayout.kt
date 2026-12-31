package ru.aequicor.uikit.workspace

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.tokens.AuroraColors
import ru.aequicor.uikit.tokens.auroraLightColors

/** Static geometry and the default light values for non-composable, offline rendering.
 * On a screen read [current] once to resolve the active palette. */
object QuoteLayout : QuoteLayoutRoles(auroraLightColors()) {
    val current: QuoteLayoutRoles
        @Composable @ReadOnlyComposable get() = LocalWorkspace.current.quoteLayout

    val DraftTile = 32.dp
    val TileRadius = 4.dp
    val AccentTop = 2.dp
    val CardRadius = 6.dp
    val ContentInset = 2.dp
    val Tile = 28.dp
    val FileLine = 16.dp
    val ActionTarget = 28.dp
    val AccentWidth = 2.dp
    val EndInset = 20.dp
}

open class QuoteLayoutRoles internal constructor(private val c: AuroraColors) {
    val UserFocus = c.chatQuoteUserFocus
    val UserHover = c.chatQuoteUserHover
    val UserFill = c.chatQuoteUser
    val ReplyFocus = c.chatQuoteReplyFocus
    val ReplyHover = c.chatQuoteReplyHover
    val ReplyFill = c.chatQuoteReply
    val UserAccent = c.chatQuoteUserAccent
    val SourceHighlight = c.chatSourceHighlight
}
