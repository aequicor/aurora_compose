package ru.aequicor.uikit.tokens

/** Shared by the Aurora modules that ship together. Not part of the application API. */
@RequiresOptIn(
    message = "Aurora implementation API. Use the documented component entry points in applications.",
    level = RequiresOptIn.Level.ERROR,
)
@Retention(AnnotationRetention.BINARY)
annotation class AuroraInternalApi
