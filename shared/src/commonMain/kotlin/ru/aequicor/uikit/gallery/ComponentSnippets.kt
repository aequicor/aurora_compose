package ru.aequicor.uikit.gallery

import androidx.compose.runtime.Composable
import ru.aequicor.uikit.tokens.AuroraStrings

object ComponentSnippets {

    val todoList: String @Composable get() = """
        TodoList(
            title = "${AuroraStrings.Plan.text}",
            items = listOf(
                TodoItem(
                    id = "inspect",
                    title = "${AuroraStrings.Inspect.text}",
                    status = TodoStatus.InProgress,
                    progress = 0.25f,
                    detail = "25%",
                ),
                TodoItem(id = "tokens", title = "${AuroraStrings.Design.text}"),
                TodoItem(id = "build", title = "${AuroraStrings.Build.text}"),
                TodoItem(
                    id = "verify",
                    title = "${AuroraStrings.Verify.text}",
                    status = TodoStatus.Completed,
                ),
            ),
        )
    """.trimIndent()

    val button: String @Composable get() = """
        AuroraButton(text = "${AuroraStrings.Primary.text}", onClick = { })
        AuroraButton(text = "${AuroraStrings.Secondary.text}", onClick = { }, style = AuroraButtonStyle.Secondary)
        AuroraButton(text = "${AuroraStrings.Ghost.text}", onClick = { }, style = AuroraButtonStyle.Ghost)
        AuroraButton(
            text = "${AuroraStrings.PlayDemo.text}",
            onClick = { },
            leadingIcon = AuroraIcons.Play,
        )
    """.trimIndent()

    val card: String @Composable get() = """
        AuroraCard(onClick = { }) {
            Text("${AuroraStrings.CardTitle.text}", style = Aurora.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "${AuroraStrings.CardExample.text}",
                style = Aurora.typography.bodySmall,
                color = Aurora.colors.textSecondary,
            )
        }
    """.trimIndent()

    val badge: String @Composable get() = """
        AuroraBadge(text = "${AuroraStrings.New.text}")
        AuroraBadge(
            text = "${AuroraStrings.Done.text}",
            containerColor = Aurora.colors.success.copy(alpha = 0.15f),
            contentColor = Aurora.colors.success,
        )
    """.trimIndent()

    val dropdownMenu: String @Composable get() = """
        var statusBar by remember { mutableStateOf(true) }
        var panel by remember { mutableStateOf("bottom") }

        AuroraDropdownMenu {
            AuroraDropdownMenuTrigger(text = "${AuroraStrings.Options.text}")
            AuroraDropdownMenuContent(modifier = Modifier.width(224.dp)) {
                AuroraDropdownMenuLabel(text = "${AuroraStrings.Account.text}")
                AuroraDropdownMenuItem(
                    text = "${AuroraStrings.Profile.text}",
                    onClick = { },
                    leadingIcon = AuroraIcons.User,
                    shortcut = "⇧⌘P",
                )
                AuroraDropdownMenuSub {
                    AuroraDropdownMenuSubTrigger(
                        text = "${AuroraStrings.Share.text}",
                        leadingIcon = AuroraIcons.Share,
                    )
                    AuroraDropdownMenuSubContent(modifier = Modifier.widthIn(min = 192.dp).width(IntrinsicSize.Max)) {
                        AuroraDropdownMenuItem(text = "${AuroraStrings.Email.text}", onClick = { })
                        AuroraDropdownMenuItem(text = "${AuroraStrings.CopyLink.text}", onClick = { })
                    }
                }
                AuroraDropdownMenuSeparator()
                AuroraDropdownMenuLabel(text = "${AuroraStrings.View.text}")
                AuroraDropdownMenuCheckboxItem(
                    text = "${AuroraStrings.StatusBar.text}",
                    checked = statusBar,
                    onCheckedChange = { statusBar = it },
                )
                AuroraDropdownMenuSeparator()
                AuroraDropdownMenuRadioGroup(
                    value = panel,
                    onValueChange = { panel = it },
                ) {
                    AuroraDropdownMenuRadioItem(text = "${AuroraStrings.Bottom.text}", value = "bottom")
                    AuroraDropdownMenuRadioItem(text = "${AuroraStrings.Right.text}", value = "right")
                }
                AuroraDropdownMenuSeparator()
                AuroraDropdownMenuItem(
                    text = "${AuroraStrings.Logout.text}",
                    onClick = { },
                    leadingIcon = AuroraIcons.LogOut,
                    tone = AuroraDropdownMenuTone.Destructive,
                )
            }
        }
    """.trimIndent()

    val colors: String = """
        val colors = Aurora.colors

        Box(
            modifier = Modifier
                .size(30.dp)
                .background(colors.primary, Aurora.shapes.small),
        )
    """.trimIndent()

    val typography: String @Composable get() = """
        Text("${AuroraStrings.Display.text}", style = Aurora.typography.display)
        Text("${AuroraStrings.Title.text}", style = Aurora.typography.titleLarge)
        Text("${AuroraStrings.Body.text}", style = Aurora.typography.body)
        Text("${AuroraStrings.Caption.text}", style = Aurora.typography.caption)
    """.trimIndent()

    val spacing: String @Composable get() = """
        Column(
            verticalArrangement = Arrangement.spacedBy(Aurora.spacing.medium),
        ) {
            Text("${AuroraStrings.First.text}")
            Spacer(Modifier.height(Aurora.spacing.large))
            Text("${AuroraStrings.Second.text}")
        }
    """.trimIndent()

    val shapes: String = """
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(Aurora.colors.primaryContainer, Aurora.shapes.rounded(14.dp)),
        )
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(Aurora.colors.primary, Aurora.shapes.pill),
        )
    """.trimIndent()

    val motion: String = """
        val scale by animateFloatAsState(
            targetValue = if (pressed) 0.97f else 1f,
            animationSpec = Aurora.motion.gentleSpring,
            label = "scale",
        )

        val color by animateColorAsState(
            targetValue = if (hovered) colors.surfaceInset else colors.surfaceContainer,
            animationSpec = tween(Aurora.motion.fast.toMillisInt()),
            label = "color",
        )
    """.trimIndent()

    val icons: String = """
        Icon(
            imageVector = AuroraIcons.Sparkles,
            contentDescription = null,
            tint = Aurora.colors.textSecondary,
            modifier = Modifier.size(16.dp),
        )
    """.trimIndent()

    val templates: String @Composable get() = """
        CatalogTemplate(
            title = "${AuroraStrings.CatalogTitle.text}",
            description = "${AuroraStrings.PickCard.text}",
        ) {
            items(components) { component ->
                ComponentCard(component = component, onClick = { })
            }
        }

        DetailTemplate(
            title = component.title,
            description = component.description,
            tabs = listOf("${AuroraStrings.PreviewTab.text}", "${AuroraStrings.CodeTab.text}"),
            selectedTabIndex = selectedTab,
            onTabSelected = { selectedTab = it },
        ) {
            component.content()
        }
    """.trimIndent()

    val illustrations: String = """
        AuroraBlobs(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .clip(Aurora.shapes.medium),
        )

        EmptyTasksIllustration(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp),
        )
    """.trimIndent()
}
