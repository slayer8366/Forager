// The domain code shared with the iOS app (dispatch 2026-11-30-05; RECORD -2216). The owner: the module lives "In
// Forager (Recommended)", and the first piece is "SoilMoistureScale (Recommended)". The proposal behind it is
// docs/research/2026-11-29-sharing-proposal.md in the iOS repository, parts 2, 4 and 6.
//
// Kotlin Multiplatform with a `jvm` target and the two iOS targets, and no Android target: an Android app takes the
// `jvm` variant through Kotlin's attribute rule (`jvm` producer, `androidJvm` consumer), so `:app` needs nothing more,
// and nothing here needs an Android SDK. The iOS targets cannot be built on Linux and are not built in this
// repository's CI; the iOS repository builds them.
//
// The plugin is applied without a version on purpose. The root build already puts the Kotlin Gradle plugin on its
// classpath (`kotlin-android`, `apply false`, at the catalog's `kotlin` version), and one Gradle build runs one Kotlin
// plugin, whatever a module asks for. A version here could only restate that one or be refused.
//
// No tests live here: the Android tests of what moves stay in `:app` by name, so CI's test list and counts cannot
// silently drop (the proposal's finding F3, and `.github/workflows/ci.yml` reads XML from `app/` only).
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.multiplatform")
}

kotlin {
    // 17, as `:app`'s own Kotlin and Java (app/build.gradle.kts), so the classes `:app` dexes are no newer.
    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }
    iosArm64()
    iosSimulatorArm64()
    sourceSets {
        commonMain.dependencies {
            // Flow and StateFlow in PressureProvider, RecordingHalts and LiveHeight (dispatch 2026-12-03-03; the owner:
            // "Accept all four (Recommended)", RECORD -2248). The catalog's version, the one :app already resolves.
            implementation(libs.kotlinx.coroutines.core)
        }
    }
}
