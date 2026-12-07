# Independent review: `shared-mgrs` (MGRS into `:shared`)

Reviewed: branch `shared-mgrs` at `f87b2e860` against `pre-main` at `5ab4ed49f` (port `68ace2592`, renames `18ca0452a`,
edits `7410a4f8e`; the commits after `7410a4f8e` change only the report). Sources read: the dispatch
(`prompts/preserved/2026-12-06-01-mgrs-shared.md` on `records-after-173`), RECORD -2305 and -2306, the report
`docs/audits/2026-12-06-shared-mgrs.md`, and NGA's MIT sources from Maven Central: `mil.nga:mgrs` 2.1.3, `mil.nga:grid` 1.1.2
and `mil.nga:sf` 2.2.2 (sources jars). I did not run Gradle locally; test results below are read from CI logs.

## Verdict

No blocking findings. The port is a faithful, branch-for-branch copy of NGA's path, the oracle test is dense and not vacuous,
the move is clean, and the CI evidence matches the report. Two should-fix items (licence notice in the source file; one
unproven cross-platform claim that the report already discloses) and several notes. Items for the owner are listed last.

## Blocking

None.

## Should-fix

**S1. The ported file carries no NGA copyright line.** `shared/.../domain/MgrsGrid.kt:34-48` (the KDoc) says the three sources
are MIT and "their notices are in the app's credits". The in-app credits do carry them (`app/src/main/assets/credits/software.json`,
entries for `mil.nga:mgrs`, `grid`, `sf`, each "Copyright (c) 2022 National Geospatial-Intelligence Agency", and the MIT text in
`credits/licenses/mit.txt`). That covers the shipped Android app. MIT requires the notice "in all copies or substantial portions
of the Software", and `MgrsGrid.kt` is a substantial portion (the two UTM expressions are copied term for term). The file will
also be consumed by the iPhone through `:shared`, where the Android credits asset does not travel. Suggest a short header in
`MgrsGrid.kt` with the copyright line and the MIT permission sentence, and a note to Forager-iOS that its credits need the same
three entries. If D3 below goes ahead (library removed), the credits entries must remain as "ported source" (the report,
section 12, already says so).

**S2. Bit-identical results on Kotlin/Native are unproven, and the oracle cannot prove them.** The oracle compares the port to
NGA only on the JVM, where `kotlin.math.sin/cos/tan/ln/atan/pow/floor` compile to `java.lang.Math` (the same calls NGA makes;
nothing uses `StrictMath`, so there is no JVM-specific `StrictMath` reliance). On iOS these call the platform libm, which can
differ in the last bit from HotSpot's intrinsics. Two cases deserve naming: `pow(x, 2.0)` (HotSpot treats it as `x * x`) and
`pow(x, 0.5)` (HotSpot can turn it into `sqrt`; a libm `pow` may not be bit-equal), both used in `utmEasting`
(`MgrsGrid.kt:~187`), and `cos(..).pow(2.0)` in `utmNorthing`. A last-bit difference reaches a printed metre only when a value
lies within that bit of a whole-metre boundary after rounding to the centimetre, so it is very rare, but the dispatch asked for
byte-equal strings on both phones and that is not shown for iOS. The report discloses this (section 5, lines ~132-134, and the
"not verified" list, ~502-503). Recommendation: keep the disclosure, and give Forager-iOS a golden-vector test (the strings from
the JVM oracle at the edge points) to run on `iosSimulatorArm64` before the strip ships. A local mitigation, if wanted: replace
`x.pow(2.0)` by `x * x` and `.pow(0.5)` by `sqrt(...)`. That is the same on HotSpot (which makes those substitutions) but would be
a deliberate departure from "NGA's expressions term for term", so it is the owner's or planner's call, not mine.

## Notes

**N1. Port fidelity, verified branch by branch against NGA's sources.**
- `MgrsGrid.from` vs `MGRS.from(Point)` (mgrs `MGRS.java:462-490`): latitude clamp to -80/84, longitude `normalize(x, 180)`
  (sf `GeometryUtils.java:789-796`, one wrap only, same), zone, band, column, row, `% 100000` then `toLong()`. Match.
- `zoneNumber` vs `GridZones.getZoneNumber(lon, lat)` and `(lon, eastern=true)` (`GridZones.java:266-327`): the modulo branch,
  `1 + (int) zoneValue`, the `> 60` decrement, Svalbard (31-37, band X) and Norway (31-32, band V) tests. Match. The
  `eastern=false` branch is not ported and is not reached from `from(Point)`.
- `bandLetter` vs `getBandLetter(lat, northern=true)` (`:382-410`): clamp, `(lat+80)/8`, the `>= 20` decrement, the I/O skips
  (`> 10` adds 2, `> 5` adds 1). Match; the `!northern` branch is correctly omitted.
- `svalbardZone` (`:485`) uses `Math.round` then the odd-zone rule; the port uses `roundToLong().toInt()`. Both round ties toward
  positive infinity (documented for Kotlin's `roundToLong`; on Native I read the documentation only, not the implementation).
  `norwayZone` (`:565`) matches. `westLongitude` equals the strip construction `MIN_LON + (zone-1)*ZONE_WIDTH`.
- Hemisphere: `latitude >= 0` after the clamp, as `Hemisphere.fromLatitude`. Match.
- UTM easting and northing: I compared the two expressions against `UTM.from` (`UTM.java`, the `from(Point, int, Hemisphere)`
  method) by eye, term for term and in the same grouping and order, including constants (6399593.62 for easting vs 6399593.625
  for northing, 0.0820944379, 0.006739496742, 0.005054622556, 4.258201531e-05, 1.674057895e-07), the southern `+ 10000000`, and
  `round(x*100) * 0.01`. Match. The oracle (below) is the stronger check.
- Column and row letter tables and indexing match `MGRS.java:781-815`; the `% 20`, `% 3` and `% 2` tables are the same strings.
- Digits: `fiveDigits` pads to 5 in ASCII; NGA's `getEastingAndNorthing` takes `substring(0, 5 - log10(precision))`, the port takes
  `substring(0, digits)`; same for 5, 4, 3.
- Differences, all outside the converter's reachable range: NGA accepts accuracy 0-2 (grid zone, 100 km square); the port's
  `MgrsReference.coordinate` accepts 1-5 only (`checkDigits`). NaN or infinite inputs: NGA's `Math.round(NaN)` is 0, Kotlin's
  `roundToLong()` throws; both end in an exception for a NaN latitude (an index error versus an `IllegalArgumentException`),
  and `MgrsConverter.convert` does not screen NaN (its range test is false for NaN). I did not check whether `LatLng` can hold
  NaN (unverified).
- JVM-only API in `commonMain`: none. `MgrsGrid.kt` imports only `kotlin.math.*`; there is no `Math.`, `String.format`,
  `java.` or `Locale` in `MgrsGrid.kt` or `MgrsConverter.kt` (the only `String.format` mentions are in KDoc). `padStart`,
  `substring`, `require`, `Char + Int` and `roundToLong` are common stdlib. Whether the file compiles for the iOS targets was not
  checked by CI (no macOS runner is described); it is the one place I cannot rule out a Native-only compile problem (unverified).

**N2. The oracle test is not vacuous, and its coverage matches the claim.** `MgrsGridOracleTest.kt`.
- The point count is right: 657x1441 + 393x928 + (61x7x328 + 22x7x720) + 551x751 + 261x881 + 13x3601 + 200,000 = 2,452,932. Each
  family asserts its own count, so a shrunken grid fails.
- Coverage: a quarter-degree lattice over all longitudes and -80 to 84 (all 60 zones, both hemispheres); an offset lattice that
  hits no round value; every zone edge (-180 to 180 step 6) and every band edge (-80 to 80 step 8, plus 84) with nudges of 1e-6,
  1e-9, 1e-12 and exact; the Norway and Svalbard windows at 0.02 and 0.05 degree steps, where I confirmed by arithmetic that the
  exception boundaries (3, 9, 21 and 33 degrees longitude, the half-way ties of the Svalbard rounding) are hit exactly; the 80 S
  and 84 N limits and clamping past them; 200,000 fixed-seed pseudo-random points (an LCG with fixed constants). Deterministic, no
  files, no clock; every value is made by arithmetic, none is a place.
- It compares against the real library (`MGRS.from` then `coordinate(GridType)`), so a wrong port cannot pass by agreeing with
  itself. A thrown exception also fails the test. The planted run (below) shows it goes red.
- Gaps (all small): longitudes outside +-180 (the normalise branches and the zone modulo branch run only at exactly +-180);
  precisions 1 and 2 and the `MgrsReference` letters are compared only through the string; the Norway test covers only band V, as
  the report says. None changes a reachable output for app input.

**N3. `MgrsConverterAsciiDigitsTest` restores the locale.** `inLocale` sets the default in a `try` and restores the saved value
in `finally`, so a failing assertion cannot leak a locale. It also asserts that the locale really writes other digits through
`String.format` (`assertNotEquals`), so it can fail; CI shows those six cases passing, so the JDK there does write non-ASCII
digits for ar, fa, mr, ne, bn, my. The oracle test pins `Locale.US` around NGA's call the same way. `Locale.setDefault` is
process-wide, so a leak could matter only if test classes ran in parallel in one JVM; I saw no parallel-class setting
(unverified for the Robolectric run). The digits change follows the owner's ruling (RECORD -2306).

**N4. The move.** `git diff -M --stat 5ab4ed49f 18ca0452a` shows the two renames (`MgrsConverter.kt`, `model/MgrsCoordinate.kt`)
at 0 insertions and 0 deletions. The edit commit `7410a4f8e` touches only `MgrsConverter.kt` (imports, the call, the digits, the
KDoc ruling, and the PlannedTripRow link turned to plain text because `:shared` cannot link to `:app`) and three stability lines
in `app/compose-stability-shared.conf`. `MgrsReference` (eastingText, northingText, `coordinate(digits)`) exists so the owner's
"1, 10 and 100 m precisions" test has a ported function to call; nothing in the app uses 10 or 100 m. That is justified by the
ruling's own list, and the report flags it as beyond scope. It is small (a data class and three functions). Stale text to tidy:
`gradle/libs.versions.toml:66` and `:137` still describe the library as the converter's call from `domain/`.

**N5. The library stays in the APK, unused by app code (D3).** `app/build.gradle.kts:582` is `implementation(libs.nga.mgrs)`;
`isMinifyEnabled = false` (`:307`). The only references to `mil.nga` outside the dependency are in `MgrsGridOracleTest.kt`
(imports) and in KDoc in `MgrsConverter.kt`, `MgrsGrid.kt` and `MgrsConverterTest.kt`; no `main` code calls it. So the roughly
100 NGA classes (the report counts 102 `mil/nga` classes in both APKs) ship but never run. Moving it to `testImplementation`
would remove four modules from the release classpath (the report infers 198 to 194), the credits verifier would then demand the
`modules` lines go, `SoftwareCreditsCatalogTest.kt:39` (which asserts NGA Color is credited) would need an edit, and the
licence notices must stay as ported-source credits. The coder was right to stop: that is a test edit, and RECORD -2306 reads
"kept in `:app` as a test oracle", which can mean test scope or just "in `:app`". Not decided, so it stays open.

**N6. Evidence checks (read from GitHub).**
- Head run 47736270721: head SHA `7410a4f8e`, conclusion success. Attempts 1 and 2 failed only in "Build, test, publish APK" (the
  unit-test step); attempt 3 succeeded. The report attributes attempts 1 and 2 to Robolectric failing to fetch an SDK jar over the
  network; I did not see an MGRS class among the failures I could read. Attempt 3's green is a full re-run of that job, so the
  claim stands. The later commits `2059efd8a` to `f87b2e860` change only the report (one file).
- Plant run 47736308500: `shared-mgrs-revert` at `2e472422d`, failure. The diff against `7410a4f8e` shows only `MgrsGrid.kt`
  changed (one insertion, two deletions, matching the two plants). The log shows exactly 11 failed tests in each of the two jobs
  that run `testDebugUnitTest`: 5 in `MgrsConverterTest` (the 80 S limit case, three southern cases, the 84 N limit case) and 6 in
  `MgrsGridOracleTest` (all but the Norway test). The ASCII-digits tests stayed green. This matches the report's prediction.
- Test-first run 47736150662 at `17a2d75ce`: cancelled (one job failed at configuration on a missing plugin, the rest cancelled by
  the concurrency rule), so no CI red shows the oracle failing against the placeholder; the red is local only, as the report
  states. Baseline 47610477046 on `pre-main` `5ab4ed49f`: success.
- The plant's value is real but narrower than the oracle: it shows two plants are caught, not that every branch is. The Norway
  branch was not planted (an earlier try crashed with an index error, per the report).

**N7. Privacy.** Commit `9992c78b8` described three southern-hemisphere test cases by whole-degree latitudes. They are the existing
`MgrsConverterTest` cases (public landmarks already in the repository before this branch; see `MgrsConverterTest.kt`), so nothing
private. The wording was changed in `2059efd8a` and `f87b2e860`, but `9992c78b8` stays in history; it holds nothing secret, so I do
not recommend a rewrite. Other coordinates added by the branch: the ASCII test's one made-up point and the oracle's lattice
constants (arithmetic, not places). I found no other coordinates, names or paths in the added lines.

## For the owner

1. **D3**: should `mil.nga:mgrs` move to `testImplementation` (dropping about 100 unused classes from both APKs)? It needs your
   approval to edit one credits test assertion and rewrite the credits entries as ported-source. Still open.
2. **S2**: whether to substitute `x * x` and `sqrt` for `pow(x, 2.0)` and `pow(x, 0.5)` to narrow the iOS risk, or leave NGA's
   text exactly and have Forager-iOS verify with golden vectors.
3. **S1**: approve adding the NGA notice to the head of `MgrsGrid.kt`, and ask Forager-iOS to carry the three NGA credits.
