package ru.aequicor.uikit.components.ai_chat.items

import kotlin.random.Random
import ru.aequicor.uikit.chat.WorkStep
import ru.aequicor.uikit.tokens.GalleryLanguage
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

private val neutralTitles = listOf(
    S.StreamingRequestTitle, S.WorkStepProcessing, S.WorkStepPreparing, S.WorkStepWorking,
)

private val genericTitles = buildSet {
    addAll(listOf("thinking", "running", "unknown", "null", "undefined"))
    for (language in GalleryLanguage.entries) {
        for (label in listOf(S.ChatToolReason, S.ChatToolRunning, S.ChatActiveGroup,
            S.ChatTool, S.ChatToolCommand, S.ChatStepOne, S.StreamingRequestTitle)) {
            add(label.resolve(language).lowercase())
        }
    }
}

internal fun String.isStageTitle(): Boolean {
    val name = trim().trimEnd('.', '…').trimEnd()
    return name.any(Char::isLetter) && name.lowercase() !in genericTitles
}

// A session seed keeps the choice stable across recycled rows, remeasurement and locale changes.
private val sessionSeed = Random.nextInt()

internal fun WorkStep.displayTitle(messageId: String, language: GalleryLanguage): String {
    if (title.isStageTitle()) return title.trim()
    val seed = 31 * messageId.hashCode() + id.hashCode()
    return neutralTitles.random(Random(seed xor sessionSeed)).resolve(language)
}
