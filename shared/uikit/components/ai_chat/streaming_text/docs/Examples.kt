package ru.aequicor.uikit.pages.ai_chat.streaming_text

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun StreamingMarkupExample() {
    val note = AuroraStrings.StreamingTextDemoB.text
    val details = AuroraStrings.StreamingTextDemoF.text
    var destination by remember { mutableStateOf("") }.forCode("destination")
    Column {
        AuroraStreamingText(
            text = note + "\n\n" + details,
            streaming = false,
            presentation = StreamingTextPresentation.Response,
            markdown = true,
            onLink = { destination = it },
        )
        if (destination.isNotEmpty()) Text(destination)
    }
}

@Composable
internal fun StreamingDisclosureExample() {
    val first = AuroraStrings.StreamingTextDemoA.text
    val second = AuroraStrings.StreamingTextDemoD.text
    var expanded by remember { mutableStateOf(true) }.forCode("expanded")
    AuroraStreamingText(
        text = first + "\n" + second,
        streaming = false,
        expanded = expanded,
        onExpandedChange = { expanded = it },
        maxHeight = 120.dp,
    )
}
