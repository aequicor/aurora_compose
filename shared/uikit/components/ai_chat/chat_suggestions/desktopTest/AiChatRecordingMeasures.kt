@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.*

internal fun DesktopComposeUiTest.captureSize(tag: String): Map<String, Float> {
    val size = onNodeWithTag(tag).fetchSemanticsNode().size
    return mapOf("width" to size.width.toFloat(), "height" to size.height.toFloat())
}

internal fun DesktopComposeUiTest.captureInk(tag: String? = null): Map<String, Float> {
    val pixels = (if (tag == null) captureToImage() else onNodeWithTag(tag).captureToImage()).toPixelMap()
    var ink = 0.0
    var count = 0
    for (y in 0 until pixels.height step 4) {
        for (x in 0 until pixels.width step 4) {
            ink += pixels[x, y].luminance()
            count++
        }
    }
    return mapOf("luminance" to (ink / count).toFloat())
}
