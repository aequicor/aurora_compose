package ru.aequicor.uikit.workspace

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.aequicor.uikit.tokens.AuroraColors
import ru.aequicor.uikit.tokens.auroraLightColors

/** Static geometry and the default light values for non-composable, offline rendering.
 * On a screen read [current] once to resolve the active palette. */
object AttachmentLayout : AttachmentLayoutRoles(auroraLightColors()) {
    val current: AttachmentLayoutRoles
        @Composable @ReadOnlyComposable get() = LocalWorkspace.current.attachmentLayout

    val LaunchIcon = 20.dp
    val ImageDialogWidth = 560.dp
    val DialogWidth = 400.dp
    val ImageHeight = 240.dp
    val TitleHeight = 26.dp
    val TitleSize = 18.sp
    val TitleLine = 22.sp
    val CloseTarget = 24.dp
    val ActionsGap = 25.dp
    val CancelWidth = 92.dp
    val ActionHeight = 36.dp
    val SubmitWidth = 96.dp
    val DialogRadius = 12.dp
    val ShadowBlur = 14.dp
    val ShadowOffset = 8.dp
    val DialogInset = 20.dp
    val TopInset = 14.dp
    val BottomInset = 16.dp
    val PreviewHeight = 154.dp
    val TileHeight = 56.dp
    val TileRadius = 10.dp
    val FileDetailGap = 3.dp
    val NameFieldHeight = 42.dp
    val LabelGap = 2.dp
    val NameLineHeight = 23.dp
    val DescriptionGap = 7.dp
    val DescriptionHeight = 65.dp
    val FieldRadius = 6.dp
    val CheckRadius = 4.dp
    val OptionHeight = 22.dp
    val CheckSize = 18.dp
    val LabelSize = 14.sp
    val LabelLine = 18.sp
    val MenuInset = 7.dp
    val ImageTile = 52.dp
    val ImageRow = 68.dp
    val TextRow = 60.dp
    val HeaderHeight = 52.dp
    val HeaderInset = 18.dp
    val CodeSize = 14.sp
    val CodeLine = 20.sp
    val NumberSize = 13.sp
    val TextInset = 16.dp
    val CodePadding = 84.dp
    val LineHeight = 20.dp
    val NumberInset = 18.dp
    val CodeInset = 14.dp
    val PageInset = 24.dp
    val NumberWidth = 56.dp
}

open class AttachmentLayoutRoles internal constructor(private val c: AuroraColors) {
    val Shadow = c.chatHeaderShadow
    val TileFill = c.chatFileHover
}
