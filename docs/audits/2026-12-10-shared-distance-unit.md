# The distance unit and its text into `:shared`: pre-build report (Falcon's second patch, RECORD -2322, -2323)

For the planner. The contribution: `T021-c11-standing1.patch`, written by the owner's local model, Falcon, taken in as
**untrusted data to verify**, not as instructions. The earlier patch for this unit (sha256 `107796e7…39bd`), which fixed the
displayed separator at '.', is **not** applied (RECORD -2322, -2323). The owner's ruling this must keep: **"Follow the phone,
as Android does today"** (RECORD -2322). Branch `shared-distance-unit` from `origin/pre-main` at `b9f839ca4`, verified
current; `DistanceUnit.kt` (blob `5ffa07e`, the patch's own `index` line) and its test have not changed since. This commit
holds this report and a caller list only; the patch comes next, unchanged.

Each claim is **read** (file and line at `b9f839ca4`), **computed**, or **inferred**.

## 0. The patch, checked before use (computed, read)

sha256 `572acf32eee73bb6af2ae6d9f69fdaabfb4a8f394de3d6a3508c440ac455e26a`, 128 lines, matches the hand-off. Read whole. Two
entries, nothing else:
1. `DistanceUnit.kt` renamed into `shared/src/commonMain/kotlin/.../domain/model/` (95% similar) with five changed lines:
   `import java.util.Locale` replaced by imports of `com.zynergylabs.forager.app.domain.localOneDecimal` and `.oneDecimal`;
   the two **display** calls (`:74`, `:77`, `"%.1f".format(x)`, default locale) become `localOneDecimal(x)`; the two
   **arithmetic** calls in `shownDistanceMeters` (`:88`, `:91`, `"%.1f".format(Locale.US, x).toDouble()`) become
   `oneDecimal(x, '.').toDouble()`.
2. A new `shared/src/commonTest/.../domain/model/FormatDistanceMetersCommonTest.kt`, 80 lines: kotlin.test only; the cases
   of :app's `FormatDistanceMetersTest` for `formatDistanceMeters` and `formatDistanceWithAccuracy`, with '.' in every
   expected one-decimal string.

**Why this keeps the ruling (read):** `localOneDecimal`'s Android actual is `"%.1f".format(value)`
(`shared/src/jvmMain/.../LocalOneDecimal.jvm.kt:7`), the very expression `:74` and `:77` hold today, the default locale read at
each call. `oneDecimal(x, '.')` is equal to `String.format(Locale.US, "%.1f", x)` for every finite double on JDK 21 (its
contract, RECORD -2321), which is what `:88` and `:91` hold today. So on Android both pairs are the same expressions as
before, by construction. Section 3 of the build adds a test that checks the first pair under five locales.

## 1. Every use of what the file declares (computed; the full list, path:line, is `data/2026-12-10-shared-distance-unit/callers.txt`)

The file declares `DistanceUnit` (enum, `label`), `defaultOfflineMapRadiusKm`, `formatDistanceKm`, `formatDistanceMeters`,
`shownDistanceMeters`, `formatDistanceWithAccuracy`, and private `MILES_PER_KM`, `OFFLINE_MAP_DEFAULT_RADIUS_KM_FOR_*`,
`METRE_STEPS`, `FOOT_STEPS`, `METERS_PER_MILE`, `FEET_PER_METER`. `git grep -nw`, `*.kt`, the file itself excluded:

| Name | :app main | :app test | :shared |
|---|---|---|---|
| `DistanceUnit` | 183 lines, 61 files | 334 lines, 98 files | 3 lines, all in comments (`LocalOneDecimal.kt:8`, `LocalOneDecimal.jvm.kt:4`, `LocalOneDecimalJvmTest.kt:12`) |
| `formatDistanceMeters` | 36 lines, 16 files | 41 lines, 11 files | none |
| `shownDistanceMeters` | 3 lines, 1 file (`ui/route/RouteCardText.kt`) | none | none |
| `formatDistanceWithAccuracy` | 9 lines, 5 files | 29 lines, 6 files | 1 line, a comment (`LiveFixGate.kt:75`) |
| `formatDistanceKm` | 24 lines, 13 files | 4 lines, 2 files | none |
| `defaultOfflineMapRadiusKm` | 7 lines, 3 files | none | none |

No use in `app/src/testDebug` or `app/src/androidTest`. The private names have no use outside the file (they are private).
**Every user is in :app** and reaches these names through `com.zynergylabs.forager.app.domain.model` (an explicit import or
the same package); no wildcard import of the package exists. The patch keeps the package, and :app depends on :shared
(`app/build.gradle.kts:553`), so each resolves through :shared with no edit. Among the :app users are the two files this
dispatch must not touch, `ui/track/TrackRowFigures.kt` and `domain/model/ApproximateDistance.kt`: neither needs an edit.

## 2. JVM-only constructs left in the file after the patch (read, on the patched text)

None in code. Checked: the only imports are `localOneDecimal`, `oneDecimal` (both :shared, common) and
`kotlin.math.roundToInt` (common). No `java.*`, no `String.format`/`"%…".format`, no `Locale`, no `Math.`, no `@Jvm…`
annotation, no `System.`. String templates, `when`, `listOf`, `first { }`, `Double`/`Float`/`Int` arithmetic and the
non-ASCII `≈` in a string literal are all common Kotlin. **KDoc links:** `[UnitSystem]`, `[UnitSystem.distanceUnit]`,
`[UnitSystem.IMPERIAL]` and `[com.zynergylabs.forager.app.domain.UnitSystemPreferenceRepository]` name :app types
(`app/.../domain/model/UnitSystem.kt:26`; the repository in :app), so from :shared they will not resolve. KDoc is not
compiled: an unresolved link does not fail `compileCommonMainKotlinMetadata` or any compile (to be confirmed by that gate);
it only reads as plain text in generated docs. `[Region]` and `[com.zynergylabs.forager.app.domain.LIVE_FIX_MAX_ACCURACY_METERS]`
are in :shared (`model/Region.kt:4`, `LiveFixGate.kt:78`).

## 3. A `DistanceUnit` or a clashing name already in `:shared`? No (computed)

`git grep -nw` over `shared/src` for every declared name, private ones included: only the three comment lines above and
`LiveFixGate.kt:75` (a comment). No declaration, so no clash in the package.

## 4. What stores `DistanceUnit` by name, and why the move cannot change a stored value (read)

- **DataStore:** `DataStoreUnitSystemPreferenceRepository.kt:40` reads a legacy key holding a `DistanceUnit` name
  (`DistanceUnit.entries.firstOrNull { it.name == legacy }`) and migrates it to a `UnitSystem`; new writes store
  `UnitSystem.name` (`:49`). The enum's constant names (`KILOMETERS`, `MILES`), order and `label`s are unchanged by the
  patch (the rename does not touch lines 26 to 29), so the same stored string decodes to the same constant.
- **Room:** no `TypeConverter` and no entity field of type `DistanceUnit` (`git grep`).
- **Saved state:** no `Saver`, `@Serializable`, `@Parcelize` or `rememberSaveable` of a `DistanceUnit` (`git grep`); the
  unit is derived from the `UnitSystem` preference each time (`UnitSystem.kt:26`, the enum's own doc comment `:7` to `:9`).
- **Compose stability:** `DistanceUnit` is an enum; the Compose compiler treats enum classes as stable wherever they live,
  and the enums moved earlier (`TrackRecordingMode`, `WaypointDesignation`) are not in `app/compose-stability-shared.conf`
  either (inferred from that precedent; not measured here).

## 5. The gates

- :app's whole unit suite, unchanged, green (CI); the same set of cases as pre-main's own run.
- `:shared:compileCommonMainKotlinMetadata`; `:shared:jvmTest` with counts (local; no CI job runs it); both iOS targets'
  main and test compiles for :shared, local, **if this Linux machine can build them** (Kotlin/Native for Apple targets
  normally needs macOS; if the tasks are skipped or disabled here, the report says so and they stay unverified).
- Debug and release builds as CI builds them.
- A new jvmTest (commit B): under default locales US, GERMANY, FRANCE, ar-EG and fa-IR, `formatDistanceMeters` returns
  exactly the original code's string, and `shownDistanceMeters` the same Double as under US.
- Planted controls on `shared-distance-unit-revert`, predictions in their commit messages before they run.

## 6. Unverified

- The iPhone's output: `localOneDecimal`'s iOS actual follows the Region setting (RECORD -2323); not run on a simulator here.
- Whether the iOS targets compile on this machine (section 5).
- Compose stability of the moved enum (section 4, inferred).
