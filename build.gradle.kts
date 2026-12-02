plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.kmp.library) apply false
    alias(libs.plugins.ktlint) apply false
}

// Every module is checked against the Kotlin coding conventions: ./gradlew ktlintCheck
subprojects {
    // Generated sources under build/ are switched off in .editorconfig.
    apply(plugin = "org.jlleitschuh.gradle.ktlint")
}
