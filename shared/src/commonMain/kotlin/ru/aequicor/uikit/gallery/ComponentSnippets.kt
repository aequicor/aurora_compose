package ru.aequicor.uikit.gallery

object ComponentSnippets {

    val todoList: String = """
        TodoList(
            title = "Implementation plan",
            items = listOf(
                TodoItem(
                    id = "inspect",
                    title = "Inspect the current data flow",
                    status = TodoStatus.InProgress,
                    progress = 0.25f,
                    detail = "25%",
                ),
                TodoItem(id = "tokens", title = "Design the token set"),
                TodoItem(id = "build", title = "Build the component library"),
                TodoItem(
                    id = "verify",
                    title = "Verify on device",
                    status = TodoStatus.Completed,
                ),
            ),
        )
    """.trimIndent()

    val button: String = """
        AuroraButton(text = "Primary", onClick = { })
        AuroraButton(text = "Secondary", onClick = { }, style = AuroraButtonStyle.Secondary)
        AuroraButton(text = "Ghost", onClick = { }, style = AuroraButtonStyle.Ghost)
        AuroraButton(
            text = "Play demo",
            onClick = { },
            leadingIcon = AuroraIcons.Play,
        )
    """.trimIndent()

    val card: String = """
        AuroraCard(onClick = { }) {
            Text("Card title", style = Aurora.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Card body goes here.",
                style = Aurora.typography.bodySmall,
                color = Aurora.colors.textSecondary,
            )
        }
    """.trimIndent()

    val badge: String = """
        AuroraBadge(text = "New")
        AuroraBadge(
            text = "Done",
            containerColor = Aurora.colors.success.copy(alpha = 0.15f),
            contentColor = Aurora.colors.success,
        )
    """.trimIndent()

    val dropdownMenu: String = """
        var statusBar by remember { mutableStateOf(true) }
        var panel by remember { mutableStateOf("bottom") }

        AuroraDropdownMenu {
            AuroraDropdownMenuTrigger(text = "Options")
            AuroraDropdownMenuContent(modifier = Modifier.width(224.dp)) {
                AuroraDropdownMenuLabel(text = "My account")
                AuroraDropdownMenuItem(
                    text = "Profile",
                    onClick = { },
                    leadingIcon = AuroraIcons.User,
                    shortcut = "⇧⌘P",
                )
                AuroraDropdownMenuSub {
                    AuroraDropdownMenuSubTrigger(
                        text = "Share",
                        leadingIcon = AuroraIcons.Share,
                    )
                    AuroraDropdownMenuSubContent(modifier = Modifier.width(192.dp)) {
                        AuroraDropdownMenuItem(text = "Email", onClick = { })
                        AuroraDropdownMenuItem(text = "Copy link", onClick = { })
                    }
                }
                AuroraDropdownMenuSeparator()
                AuroraDropdownMenuLabel(text = "View")
                AuroraDropdownMenuCheckboxItem(
                    text = "Status bar",
                    checked = statusBar,
                    onCheckedChange = { statusBar = it },
                )
                AuroraDropdownMenuSeparator()
                AuroraDropdownMenuRadioGroup(
                    value = panel,
                    onValueChange = { panel = it },
                ) {
                    AuroraDropdownMenuRadioItem(text = "Bottom", value = "bottom")
                    AuroraDropdownMenuRadioItem(text = "Right", value = "right")
                }
                AuroraDropdownMenuSeparator()
                AuroraDropdownMenuItem(
                    text = "Log out",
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

    val typography: String = """
        Text("Display", style = Aurora.typography.display)
        Text("Title", style = Aurora.typography.titleLarge)
        Text("Body", style = Aurora.typography.body)
        Text("Caption", style = Aurora.typography.caption)
    """.trimIndent()

    val spacing: String = """
        Column(
            verticalArrangement = Arrangement.spacedBy(Aurora.spacing.medium),
        ) {
            Text("First")
            Spacer(Modifier.height(Aurora.spacing.large))
            Text("Second")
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

    val templates: String = """
        CatalogTemplate(
            title = "Animated Compose components",
            description = "Pick a card to preview it live.",
        ) {
            items(components) { component ->
                ComponentCard(component = component, onClick = { })
            }
        }

        DetailTemplate(
            title = component.title,
            description = component.description,
            tabs = listOf("Preview", "Code"),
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
