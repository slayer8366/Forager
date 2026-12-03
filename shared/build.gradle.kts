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
    // PROBE (shared-database-probe, throwaway): Room's compiler over the database moved here. KSP is on the root
    // classpath already (`alias(libs.plugins.ksp) apply false`), so no version here, as for the Kotlin plugin.
    id("com.google.devtools.ksp")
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
        commonMain {
            dependencies {
                implementation(libs.androidx.room.runtime)
            }
        }
    }
}

// PROBE: the jvm target only. The iOS targets cannot be built on Linux; their KSP configurations would be
// kspIosArm64 and kspIosSimulatorArm64, as the Forager-iOS probe B2 uses.
dependencies {
    add("kspJvm", libs.androidx.room.compiler)
}

// PROBE: the schema export kept where it is today, so app/schemas/ is the one copy and must come out byte-equal.
ksp {
    arg("room.schemaLocation", rootProject.file("app/schemas").path)
}
