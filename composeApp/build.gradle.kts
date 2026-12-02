import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    android {
        namespace = "app.vjezbenica.ui"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        androidResources {
            enable = true
        }
    }

    jvm()

    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser {
            commonWebpackConfig {
                outputFileName = "composeApp-wasm.js"
            }
        }
        binaries.executable()
    }

    js {
        browser {
            commonWebpackConfig {
                outputFileName = "composeApp-js.js"
            }
        }
        binaries.executable()
    }

    // Two groupings on top of the default hierarchy: Skia-drawn targets (desktop, browser, iOS)
    // share image encoding, and phones (Android, iOS) share camera and share-sheet code.
    @OptIn(ExperimentalKotlinGradlePluginApi::class)
    applyDefaultHierarchyTemplate {
        common {
            group("skiko") {
                withJvm()
                withWasmJs()
                withJs()
                group("ios") { withIos() }
            }
            group("mobile") {
                withCompilations { it.target.name == "android" }
                group("ios") { withIos() }
            }
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.shared)
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.material3)
            implementation(libs.compose.material.icons.core)
            implementation(libs.compose.components.resources)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.filekit.dialogs.compose)
        }
        jvmTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
        jvmMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.kotlinx.coroutines.swing)
        }
    }
}

compose.resources {
    packageOfResClass = "app.vjezbenica.ui.resources"
}

compose.desktop {
    application {
        mainClass = "app.vjezbenica.ui.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Dmg, TargetFormat.Deb)
            packageName = "MyFirstWorkbook"
            packageVersion = "1.0.0"
            description = "Personalized printable A4 activity workbooks for young children."
            vendor = "My first workbook"
            modules("java.instrument", "jdk.security.auth", "jdk.unsupported")
            windows {
                menu = true
                shortcut = true
                perUserInstall = true
                upgradeUuid = "9e7b18e4-5f34-4a2b-8f1a-6c2d3e9f4b10"
                iconFile.set(project.file("src/jvmMain/resources/icons/icon.ico"))
            }
            macOS {
                bundleID = "app.vjezbenica.MyFirstWorkbook"
                iconFile.set(project.file("src/jvmMain/resources/icons/icon.icns"))
            }
            linux {
                shortcut = true
                iconFile.set(project.file("src/jvmMain/resources/icons/icon.png"))
            }
        }
    }
}

// Combines the Kotlin/Wasm and Kotlin/JS browser builds into one static directory so index.html
// serves Wasm on Chrome/Firefox and falls back to JS on Safari/WebKit and older browsers.
tasks.register<Sync>("webDistribution") {
    dependsOn("jsBrowserDistribution", "wasmJsBrowserDistribution")
    duplicatesStrategy = DuplicatesStrategy.INCLUDE
    from(layout.buildDirectory.dir("dist/js/productionExecutable"))
    from(layout.buildDirectory.dir("dist/wasmJs/productionExecutable"))
    into(layout.buildDirectory.dir("dist/web"))
}
