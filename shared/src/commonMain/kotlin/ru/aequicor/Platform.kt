package ru.aequicor

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
