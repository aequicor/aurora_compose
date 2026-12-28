package ru.aequicor

interface Platform {
    val name: String
    val usesTouchLayout: Boolean get() = false
}

expect fun getPlatform(): Platform
