package ru.aequicor.uikit.workspace

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import ru.aequicor.uikit.tokens.AuroraColors
import ru.aequicor.uikit.tokens.auroraLightColors

/** Static geometry and the default light values for non-composable, offline rendering.
 * On a screen read [current] once to resolve the active palette. */
object WorkspaceColors : WorkspaceColorsRoles(auroraLightColors()) {
    val current: WorkspaceColorsRoles
        @Composable @ReadOnlyComposable get() = LocalWorkspace.current.workspaceColors
}

open class WorkspaceColorsRoles internal constructor(private val c: AuroraColors) {
    val Scrim = Color.Black
    val SyntaxKeyword = c.brandViolet
    val SyntaxString = c.success
    val SyntaxComment = c.textTertiary
    val SyntaxNumber = c.warning
    val DiffAddedInk = c.diffAdded
    val DiffAddedSurface = c.diffAddedSurface
    val DiffAddedHighlight = c.diffAdded.copy(alpha = .2f)
    val DiffDeletedInk = c.diffRemoved
    val DiffDeletedSurface = c.diffRemovedSurface
    val DiffDeletedHighlight = c.diffRemoved.copy(alpha = .2f)
    val Canvas = c.surface
    val DesktopCanvas = c.surfaceContainer
    val Pearl = c.surface
    val AgentMessage = c.surfaceContainer
    val MessageOutline = c.border
    val MessageDivider = c.borderStrong
    val HeaderOutline = c.border
    val HeaderAccessSurface = c.surfaceContainer
    val HeaderAccessOutline = c.borderStrong
    val HeaderShadow = c.chatHeaderShadow
    val HeaderContactShadow = c.chatHeaderContact
    val ViewerSurface = c.surfaceContainer
    val ViewerToolbar = c.surfaceInset
    val ViewerLineNumbers = c.surfaceInset
    val ActiveSearchMatch = c.warning.copy(alpha = .13f)
    val ViewerDivider = c.borderStrong
    val ViewerCloseInk = c.textTertiary
    val FileBackInk = c.textTertiary
    val FileTypeSurface = c.surfaceInset
    val FilePaneTile = c.surfaceInset
    val FileLocation = c.onPrimaryContainer
    val FileIssueSurface = c.danger.copy(alpha = .09f)
    val FileIssueTile = c.danger.copy(alpha = .09f)
    val FileIssueInk = c.danger
    val HeaderMetricTrack = c.primaryContainer
    val HeaderMetricAccent = c.primary
    val TouchHeaderMetricAccent = c.primary
    val ContentMask = c.background
    val ComposerSurface = c.chatComposer
    val ComposerRim = c.onPrimary.copy(alpha = .5f)
    val ComposerPlaceholder = c.fieldHint
    val ComposerAttachment = c.chatAttach
    val DraftAttachmentSurface = c.chatFileHover
    val PromptReferenceOutline = c.border
    val PromptReferenceSelected = c.primaryContainer
    val PromptReferenceChip = c.chatQuoteReply
    val PromptReferenceShadow = c.chatHeaderShadow
    val ComposerSend = c.chatSend
    val ComposerShadow = c.chatHeaderShadow
    val ComposerContactShadow = c.chatHeaderContact
    val User = c.chatOutgoing
    val DesktopInk = c.textPrimary
    val DesktopPrimaryAction = c.primary
    val DesktopOnPrimaryAction = c.onPrimary
    val DesktopWorkMuted = c.textTertiary
    val MessageInk = c.textPrimary
    val MessageActionSurface = c.primaryContainer
    val MessageActionBadge = c.primaryContainer
    val MessageActionOutline = c.textTertiary.copy(alpha = .3f)
    val MessageActionHover = c.chatActionTint
    val MessageActionError = c.danger
    val MessageMuted = c.textTertiary
    val Ink = c.textPrimary
    val Muted = c.textSecondary
    val Primary = c.primary
    val Lavender = c.primaryContainer
    val Line = c.border
    val Green = c.onPrimaryContainer
    val Current = c.navigationSelected
    val Error = c.danger
    val Warning = c.warning
    val Request = c.surface
    val RequestField = c.surfaceInset
    val Amber = c.warning
    val RequestText = c.textPrimary
    val RequestSelected = c.navigationSelected
    val RequestSecondary = c.textSecondary
    val RequestOnAccent = c.background
    val RequestBorder = c.warning.copy(alpha = .3f)
    val RequestTrack = c.warning.copy(alpha = .3f)
    val RequestError = c.danger
    val ChatPanelShadow = c.chatHeaderShadow
    val ChatPanelContactShadow = c.chatHeaderContact
    val ChatBackdrop = c.chatBackdrop
    val WorkspaceRail = c.primaryContainer
    val WorkspaceDisabled = c.textTertiary.copy(alpha = .64f)
    val WorkspaceFooterInk = c.textTertiary
    val NavigationPanelOutline = c.borderStrong
    val NavigationPanelShadow = c.chatHeaderShadow
    val FloatingHeaderSurface = c.chatComposer
    val FloatingHeaderRim = c.onPrimary.copy(alpha = .5f)
    val WorkspaceDivider = c.border
    val WorkspaceActive = c.textPrimary
    val WorkspaceInactive = c.textTertiary
    val NavigationHover = c.navigationHover
    val NavigationPrimaryAction = c.primary
    val NavigationOnPrimaryAction = c.onPrimary
    val NavigationSearchSurface = c.surfaceContainer
    val NavigationSearchOutline = c.border
    val NavigationInk = c.textPrimary
    val NavigationIcon = c.textTertiary
    val NavigationFolderActive = c.brandLapis
    val NavigationMuted = c.textSecondary
    val NavigationSelected = c.navigationSelected
    val NavigationSelectedHover = c.navigationSelectedHover
    val NavigationBranch = c.textTertiary
    val SessionWorking = c.primary
    val SessionAttention = c.warning
    val SessionUnread = c.success
    val StageComplete = c.chatStep
    val StageLine = c.chatTimeline
    val WorkDivider = c.chatDivider
    val WorkInk = c.textPrimary
    val WorkMuted = c.textSecondary
    val WorkRunning = c.primary
    val WorkHistory = c.chatWorkSurface
    val WorkAccess = c.surfaceInset
    val WorkAccessHover = c.navigationHover
    val WorkHover = c.surfaceInset
    val ComposerSheen = Brush.horizontalGradient(listOf(c.chatComposer, c.chatComposer))

    fun windowFrame(start: Offset, end: Offset): Brush = Brush.linearGradient(
        colors = listOf(c.primaryContainer, c.surface, c.navigationSelected, c.primaryContainer),
        start = start,
        end = end,
    )
}
