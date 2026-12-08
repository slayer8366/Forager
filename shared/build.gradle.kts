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
//
// The database (dispatch 2026-12-03-04; the owner, "Shape B (Recommended)", RECORD -2248): `ForagerDatabase`, its 18
// entities, 8 DAOs and 21 migrations live in `commonMain`, and Room's compiler runs here on KSP, once per target. The
// Android app takes the `jvm` target's generated code: its source is the same text Room generates for an Android target,
// and it compiles to the same bytecode (docs/audits/2026-12-03-shared-database.md, section 3).
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    // Room's compiler. Without a version for the same reason as the Kotlin plugin: the root build puts KSP on the
    // classpath (`alias(libs.plugins.ksp) apply false`) at the catalog's `ksp` version.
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

    compilerOptions {
        // `ForagerDatabaseConstructor` is an `expect object` whose `actual` Room's KSP writes for each target (Room requires
        // it on a non-Android target). Kotlin marks expect/actual classes Beta and warns on each; this accepts that.
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    sourceSets {
        commonMain {
            dependencies {
                // Room 3 (androidx.room3) at the catalog's version. `:app` resolves it to its Android artifact; `:shared`
                // compiles against the `jvm` one, which has the same signatures for everything the generated code calls.
                implementation(libs.androidx.room.runtime)
                // Flow and StateFlow in PressureProvider, RecordingHalts and LiveHeight (dispatch 2026-12-03-03; the owner:
                // "Accept all four (Recommended)", RECORD -2248). The catalog's version, the one :app already resolves.
                implementation(libs.kotlinx.coroutines.core)
                // ReturnWatch's lock, SynchronizedObject (dispatch 2026-12-04-01; the owner: "atomicfu lock (Recommended)", RECORD -2267).
                implementation(libs.atomicfu)
            }
        }
        // Dispatch 2026-12-06-02, independent review S1: common tests for rules both phones apply (RenameTrackUseCase first).
        // kotlin("test") takes the Kotlin plugin's own version; coroutines-test is the catalog's, as :app's tests use.
        commonTest {
            dependencies {
                implementation(kotlin("test"))
                implementation(libs.kotlinx.coroutines.test)
            }
        }
    }
}

// Room's compiler for each target. The iOS two cannot run on Linux (Kotlin/Native's Apple targets need a macOS host), so
// in this repository only `kspJvm` runs; the iOS repository's build runs the other two.
dependencies {
    add("kspJvm", libs.androidx.room.compiler)
    add("kspIosArm64", libs.androidx.room.compiler)
    add("kspIosSimulatorArm64", libs.androidx.room.compiler)
}

// The schema export stays where it has always been, so app/schemas/ remains the one copy: the migration tests read it
// there, and it must come out byte for byte the same (`24.json`, identity hash e8c001f1a8a70ffbc9b34c7818d045c5).
//
// Only the `jvm` target's KSP writes it there (the owner, "Fix S1 and S2, then PR and merge (Recommended)", RECORD -2250).
// With one shared location the three KSP tasks raced to write a missing file (the first build after a version bump),
// and one read another's half-written JSON ("JsonDecodingException … 'EOF'", 2 builds in 16 with the file removed;
// docs/audits/2026-12-03-shared-database.md, step 4). Every other KSP task (the iOS two, and any test compilation's)
// exports to its own folder under build/, which nothing reads. The schema is the same for every target: Room derives it
// from the entities in commonMain (each iOS target's export was byte-equal to the jvm one, step 3 item 11).
tasks.withType<com.google.devtools.ksp.gradle.KspAATask>().configureEach {
    val schemaLocation = if (name == "kspKotlinJvm") {
        rootProject.file("app/schemas").path
    } else {
        layout.buildDirectory.dir("room-schemas/$name").get().asFile.path
    }
    kspConfig.processorOptions.put("room.schemaLocation", schemaLocation)
}
