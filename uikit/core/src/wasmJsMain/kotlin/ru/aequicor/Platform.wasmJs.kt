package ru.aequicor

class WasmPlatform: Platform {
    override val isWeb = true
    override val name: String = "Web with Kotlin/Wasm"
}

actual fun getPlatform(): Platform = WasmPlatform()
