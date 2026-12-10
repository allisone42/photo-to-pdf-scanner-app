// Plugins are declared once here and applied in the modules that need them.
// Declaring the Kotlin plugins also pins the Kotlin version that AGP's built-in Kotlin support uses.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}
