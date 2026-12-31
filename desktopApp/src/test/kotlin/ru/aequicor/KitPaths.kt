package ru.aequicor

import java.io.File

private val kitFolders by lazy {
    val pages = File("../shared/uikit").walkTopDown().filter { it.isFile && it.name == "Page.kt" && it.parentFile.name == "docs" }
    pages.map { it.parentFile.parentFile }.associateBy { it.name.replace('_', '-') }
}

internal fun kitFolder(id: String): File = kitFolders.getValue(id)
