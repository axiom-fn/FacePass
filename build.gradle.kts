plugins {
    alias(libs.plugins.android.application) apply false
    // Not applied: it only sets the Kotlin that AGP's built-in Kotlin compiles with, the one Miuix needs.
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
