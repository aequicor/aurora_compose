package ru.aequicor.uikit.workspace

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.aequicor.uikit.tokens.AuroraColors
import ru.aequicor.uikit.tokens.auroraLightColors

/** Static geometry and the default light values for non-composable, offline rendering.
 * On a screen read [current] once to resolve the active palette. */
object AuthoringLayout : AuthoringLayoutRoles(auroraLightColors()) {
    val current: AuthoringLayoutRoles
        @Composable @ReadOnlyComposable get() = LocalWorkspace.current.authoringLayout

    val MatrixSummarySurface = ControlSurface.copy(alpha = 0.65f)

    val CriterionCompactWidth = 520.dp
    val CriterionBar = 2.dp
    val CriterionGateBar = 3.dp
    val CriterionToggleWidth = 34.dp
    val CriterionToggleHeight = 18.dp
    val CriterionToggleInset = 2.dp
    val CriterionToggleKnob = 14.dp
    val CriterionWeightBar = 12.dp
    val CriterionWeightGap = 2.dp
    val CriterionWeightRadius = 1.dp
    val CriterionLogHeight = 280.dp
    val HeaderProfileHeight = 39.dp
    val HeaderStageHeight = 29.dp
    val HeaderTabGap = 19.dp
    val HeaderProfileRadius = 11.dp
    val HeaderTitleTracking = (-0.35).sp
    val HeaderTitleLimit = 400.dp
    val HeaderTabHeight = 50.dp
    val HeaderStepSize = 13.sp
    val HeaderTitleText = 17.sp
    val HeaderActionWidth = 36.dp
    val HeaderCompact = 1072.dp
    val HeaderSmall = 800.dp
    val HeaderRule = 2.dp
    val HeaderEffortCompact = 91.dp
    val HeaderModelCompact = 124.dp
    val HeaderStageCompact = 146.dp
    val HeaderEngineCompact = 194.dp
    val SidebarLabelSize = 13.sp
    val DiffLineNumber = 38.dp
    val DiffSign = 22.dp
    val DiffInset = 3.dp
    val SettingLabel = 162.dp
    val SettingLabelWidth = 580.dp
    val PanelInset = 16.dp
    val FieldMinHeight = 44.dp
    val CountWidth = 70.dp
    val CountHeight = 34.dp
    val SidebarRowHeight = 33.dp
    val SidebarActionHeight = 34.dp
    val SidebarActionGap = 10.dp
    val SidebarInset = 9.dp
    val PrimaryWidth = 188.dp
    val ComposerButtonHeight = 28.dp
    val ComposerPreviewWidth = 36.dp
    val ComposerButtonRadius = 5.dp
    val ComposerRadius = 8.dp
    val RulesHeight = 111.dp
    val RoleOrigin = 0.dp
    val RoleSegmentWidth = 120.dp
    val RoleMark = 5.dp
    val RoleShadow = 2.dp
    val TaskHeight = 126.dp
    val HeaderTitleSize = 13.sp
    val HeaderControlHeight = 38.dp
    val HeaderInset = 24.dp
    val HeaderVertical = 18.dp
    val HeaderRowGap = 13.dp
    val HeaderProject = 198.dp
    val HeaderMenuWidth = 300.dp
    val SecondaryInset = 6.dp
    val HeaderIcon = 17.dp
    val HeaderStageWidth = 152.dp
    val HeaderEngineWidth = 204.dp
    val HeaderModelWidth = 148.dp
    val HeaderEffortWidth = 112.dp

    val ControlRadius = 7.dp
    val ChoiceRadius = 3.dp
    val DialogRadius = 14.dp
    val FloatingActionRadius = 22.dp
    val CompactGap = 5.dp
    val HeaderGap = 7.dp
    val NavigationActionGap = 9.dp
    val ActionHorizontalInset = 11.dp
    val DialogInset = 22.dp
    val HypothesisTextIndent = 29.dp
    val IconTarget = 31.dp
    val SelectionTarget = 19.dp
    val StatusDot = 7.dp
    val StepIndicator = 21.dp
    val StepRadius = 10.dp
    val ActionHeight = 32.dp
    val FloatingActionHeight = 40.dp
    val FloatingActionMinWidth = 148.dp
    val FloatingActionShadow = 2.dp
    val PageInset = 20.dp
    val FooterHeight = 64.dp
    val PageBottomInset = 94.dp
    val ComparisonBottomInset = 84.dp
    val PageMaxWidth = 900.dp
    val SidebarBreakpoint = 930.dp
    val RequestsWidth = 400.dp
    val RequestsShadow = 10.dp
    val AgentDialogBlur = 3.dp
    val AgentDialogWidth = 620.dp
    val AgentDialogRadius = 19.dp
    val AgentDialogInset = 24.dp
    val AgentFieldHeight = 39.dp
    val AgentActionHeight = 35.dp
    val AgentWorkExpandedMaxWidth = 1440.dp
    val AgentWorkExpandedMinWidth = 760.dp
    val AgentWorkExpandedInset = 20.dp
    val AgentWorkChatMinWidth = 360.dp
    val AgentWorkChangesMinWidth = 320.dp
    val DialogMaxWidth = 740.dp
    val DialogMaxHeight = 640.dp
    val ApplyMaxWidth = 680.dp
    val ApplyMaxHeight = 680.dp
    val FieldMaxHeight = 380.dp
    val MatrixCriteriaWidth = 236.dp
    val MatrixEnvironmentMinWidth = 160.dp
    val MatrixEnvironmentMaxWidth = 200.dp
    val MatrixRowHeight = 31.dp
    val MatrixSummaryHeight = 42.dp

    val DetailSize = 12.sp
    val BodySize = 14.sp
    val BodyLineHeight = 20.sp
    val CodeSize = 12.sp
    val CodeLineHeight = 18.sp
    val MarkdownLabelMinWidth = 100.dp
    val MarkdownPictureMinWidth = 160.dp

    // Execution queue and inline breakpoint review.
    val QueueRowMin = 55.dp
    val QueueCardRadius = 14.dp
    val QueueButtonRadius = 9.dp
    val QueueMarker = 11.dp
    val QueueMarkerTarget = 36.dp
    val QueueMarkerHalo = 19.dp
    val QueueMarkerHover = 23.dp
    val QueueMenuWidth = 298.dp
    val QueuePillPadding = 3.dp
    val QueuePillRadius = 6.dp
    const val QueueChevronClosed = -90f
    val QueuePrimaryIcon = 15.dp
    val QueueClockSize = 14.dp
    val QueueGroupGap = 26.dp
    val QueueCardElevation = 3.dp
    val QueueReviewInset = 14.dp
    val QueueCardPadding = 17.dp
    val QueueFilesIconWidth = 31.dp
    val QueueFilesIconHeight = 34.dp
    val QueueNode = 21.dp
    val QueuePhaseHeight = 34.dp
    val QueuePhaseTextGap = 15.dp
    val QueueConnectorGap = 11.dp
    val SubagentListHeight = 200.dp
    val QueueMaxWidth = 1016.dp
    val QueueMaxInset = 44.dp
    val QueueCompactInset = 13.dp
    val QueueMainTop = 28.dp
    val QueueStacked = 710.dp
    val QueueCompact = 522.dp
    val QueueControlsNarrow = 430.dp

    val QueueTitleHeight = 30.dp
    val QueueRowHeight = 38.dp
    val QueueStepInset = 36.dp
    val QueueLogSlot = 38.dp
    val QueueFooterBreakpoint = 510.dp
    val QueueInfoBreakpoint = 740.dp
    val QueueBackWidth = 104.dp
    val QueueRunWidth = 150.dp
    val ComparisonApplyWidth = 124.dp
    val ComparisonChoiceWidth = 120.dp
    val ComparisonChoiceHeight = 36.dp
    val ComparisonColHeaderSize = 13.sp
    val ComparisonDetailLine = 16.sp
    val ComparisonSectionGap = 50.dp
    val ComparisonReportBreakpoint = 650.dp
    val ComparisonMatrixBreakpoint = 450.dp
    val ComparisonDialogWidth = 1000.dp
    val ComparisonDialogHeight = 660.dp

    // Aurora 1454:12865, request popover and controls.
    val RequestPanelWidth = 426.dp
    val RequestPanelTop = 113.dp
    val RequestPanelEnd = 24.dp
    val RequestPanelInset = 14.dp
    val RequestPanelRadius = 10.dp
    val RequestGap = 12.dp
    val RequestSmallGap = 3.dp
    val RequestTabGap = 4.dp
    val RequestTabHeight = 34.dp
    val RequestTabRadius = 5.dp
    val RequestControlRadius = 6.dp
    val RequestControlSize = 28.dp
    val RequestOperationInset = 10.dp
    val RequestOperationGap = 6.dp
    val RequestAnswerHeight = 33.dp
    val RequestAnswerGap = 9.dp
    val RequestRadioSize = 16.dp
    val RequestRadioMark = 8.dp
    val RequestActionGap = 8.dp
    val RequestActionHeight = 36.dp
    val RequestTitle = 17.sp
    val RequestQuestion = 15.sp
    val RequestEmpty = 14.sp
    val RequestBody = 13.sp
    val RequestLabel = 12.sp
    val RequestCaption = 11.sp
    const val RequestLineHeight = 1.4f
    val RequestTriggerWidth = 128.dp
    val RequestBadge = 19.dp

    // Skill wizard input workspace, approved Desktop v3.
    val InputsSplit = 970.dp
    val InputsCompact = 620.dp
    val InputsColumnGap = 28.dp
    const val InputsTaskShare = 0.4012f
    val InputsPromptHeight = 97.dp
    val InputsExpectedHeight = 113.dp
    val InputsEditorMinHeight = 76.dp
    val InputsCountHeight = 46.dp
    val InputsCountRadius = 9.dp
    val InputsTextInset = 13.dp
    val InputsTextLine = 22.sp
    val InputsToolHeight = 30.dp
    val InputsButtonHeight = 39.dp
    val HeaderWrapAt = 970.dp
    val HeaderNarrowAt = 620.dp
    val HeaderTabsWidth = 655.dp
    val HeaderNavHeight = 45.dp
    val HeaderProfileMaxWidth = 608.dp
    val HeaderProfileWrapAt = 458.dp
    val PromptTextLine = 27.sp
    val PromptBarHeight = 46.dp
    val PromptBodyHeight = 274.dp
    val PromptEditorMaxHeight = 440.dp
    val PreviewMinHeight = 245.dp
    val PreviewMaxHeight = 460.dp
    val PreviewTextLine = 24.sp
    val PromptControlSize = 16.dp
    val PromptTokenLine = 21.dp
    val PromptTokenRadius = 6.dp
    val PromptMenuHeight = 310.dp
    val PromptMenuWidth = 395.dp
    val PromptPreviewInset = 17.dp
    val PromptTokenEdge = 1.dp
    val PromptNavNumber = 11.sp
}

open class AuthoringLayoutRoles internal constructor(private val c: AuroraColors) {
    val Canvas = c.surface
    val OnAction = c.onPrimary
    val Action = c.primary
    val ActionHover = lerp(c.primary, c.onPrimary, .08f)
    val ControlSurface = c.surfaceContainer
    val Ink = c.textPrimary
    val Outline = c.border
    val DisabledAction = c.surfaceInset
    val OnDisabledAction = c.textTertiary
    val FieldOutline = c.borderStrong
    val NoticeSurface = c.surfaceInset
    val SelectionSurface = c.navigationSelected
    val MatrixInk = c.textPrimary
    val MatrixMarker = c.brandLapis
    val MatrixOutline = c.borderStrong
    val CodeSurface = c.surfaceInset
    val SidebarScrim = Color.Black.copy(alpha = .28f)
    val RequestsScrim = Color.Black.copy(alpha = .28f)
    val FieldMuted = c.textTertiary
    val SidebarCanvas = c.primaryContainer
    val HeaderDisabled = c.textTertiary.copy(alpha = .64f)
    val HeaderMuted = c.textTertiary
    val HeaderEdge = c.border
    val HeaderHover = c.navigationSelected
    val HeaderInk = c.textPrimary
    val HeaderGeneration = c.brandViolet
    val HeaderCriteria = c.brandViolet
    val HeaderExecution = c.brandLapis
    val HeaderAssessment = c.success
    val CriterionScaleStart = c.primary
    val CriterionScaleEnd = c.success
    val CriterionGate = c.warning
    val SidebarSearchSurface = c.surfaceContainer
    val AgentDialogScrim = Color.Black.copy(alpha = .28f)
    val QueueSurface = c.surfaceContainer
    val QueueEdge = c.border
    val QueueText = c.textPrimary
    val QueueSecondary = c.textTertiary
    val QueueSubtle = c.primary.copy(alpha = .10f)
    val QueueInactive = c.textTertiary
    val BreakpointInk = c.textPrimary
    val BreakpointDot = c.warning
    val BreakpointSurface = c.warning.copy(alpha = .13f)
    val QueueSuccess = c.success
    val QueueFileAdded = c.brandLapis
    val QueueStatusInk = c.textSecondary
    val QueueRepeatSurface = c.surface
    val QueueRepeatBorder = c.border
    val ComparisonChoiceOutline = c.borderStrong
    val ComparisonNoteInk = c.textTertiary
    val ComparisonColumnSelection = c.navigationSelected
    val ComparisonSummary = c.brandLapis
    val RequestPanelOutline = c.border
    val RequestTabSurface = c.surfaceInset
    val RequestControlSurface = c.surfaceContainer
    val RequestControlOutline = c.borderStrong
    val RequestPrimary = c.textPrimary
    val RequestMuted = c.textTertiary
    val RequestSource = c.brandLapis
    val RequestProject = c.warning
    val RequestHint = c.textTertiary
    val RequestOperationOutline = c.border
    val RequestAnswerOutline = c.borderStrong
    val RequestSelectedOutline = c.primary
    val RequestRadioOutline = c.borderStrong
    val RequestTriggerSurface = c.surfaceInset
    val RequestTriggerActive = c.onPrimaryContainer
    val InputsBorder = c.border
    val InputsLabel = c.textSecondary
    val InputsInk = c.textPrimary
    val InputsMuted = c.textTertiary
    val InputsFocus = c.primary
    val InputsDivider = c.border
    val InputsAction = c.primary
    val PromptTabFill = c.surfaceInset
    val VariableInk = c.brandViolet
    val VariableFill = c.chatLink.copy(alpha = .12f)
    val VariableEdge = c.brandViolet.copy(alpha = .25f)
    val PreviewFill = c.primaryContainer
    val PreviewInk = c.textSecondary
    val PreviewWaitFill = c.warning.copy(alpha = .13f)
    val PreviewWaitInk = c.warning
    val PreviewUnknownFill = c.surfaceInset
    val PreviewUnknownInk = c.textTertiary
    val PromptIconInk = c.textTertiary
    val PromptMutedText = c.textTertiary
}
