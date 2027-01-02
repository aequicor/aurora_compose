package ru.aequicor.specimens

import androidx.compose.runtime.*
import ru.aequicor.uikit.composer.AuroraAvatarGroup

@Composable
fun AvatarGroupSample() {
    var expanded by remember { mutableStateOf(false) }
    AuroraAvatarGroup("Участники",
        listOf("Mia Park", "Leo Rossi", "Aya Kim", "Sam Lee", "Alex Chen"),
        expanded, { expanded = it })
}
