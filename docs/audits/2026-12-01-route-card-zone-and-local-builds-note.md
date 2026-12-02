# Note for Rowan (planner) and Hazel (coder): timezone tests, hidden leg row, local builds

**Written against:** `kotlin-2-4-21` at `94f219410` (pre-main is its ancestor, and `app/src` is the same on both). Read 2026-12-01.
**Branch:** `route-card-sundown-zone`, cut from `94f219410`, pushed: `183ca34b0`, `1a7e19bc8`. No PR. CI has not run on it.
**Status:** nothing here is in RECORD.md or the audit index; no dispatch number. The owner asked for the fix and both commits in a
local session. Marks: **measured** (run locally), **read** (from code), **inferred**.

## 1. Needs the owner's ruling: leg row hidden at a one-digit sunset hour
- **Measured (Robolectric, not a device):** 823 x 384, font 2.0, sunset 4:50 PM, six stops, expanded: `leg row 0 shows, height 0.0.dp`
  (`RouteCardSundownStepsAsideTest.kt:105`). Three stops pass. The sundown line shows, then steps aside as intended.
- `1a7e19bc8` is that test, **red on purpose**, alone in its commit. CI will be red on the branch while it is there.
- **Not known:** the cause. The file already says font 1.75 "cuts the expanded card's leg row" in this window; may be related.
- **Ask the owner:** is a hidden leg row acceptable there? If yes, drop the commit or change what it expects. If no, dispatch a
  diagnosis first. Do not weaken the assertion to get green.
- **Device-only:** whether the S22 shows it at font 2.0 with a one-digit sunset hour.

## 2. Needs the owner's ruling: should the line's room depend on today's time?
- **Read:** the card's widths use the widest clock time (`NavigationCardEvening.kt`, `widestClockTime`), but the height check measures
  the time actually shown (`NavigationInfo.kt`, `stackPiecesPx`). **Inferred:** at font 2.0 the line shows at 4:52 PM and is gone at
  10:52 PM. Either could be intended.

## 3. Review and merge: `183ca34b0`, the timezone fix (test code only)
- **Cause:** the route-card clocks were pinned UTC instants, but the app formats in the machine's zone. At font 2.0 the hour's digits
  decide whether the line fits. Five tests passed in UTC (CI) and failed in Pacific; unrelated to the Kotlin move as far as was checked.
- **Measured before the fix, by zone:** two-digit sunset hour 0 of 5 fail (UTC, Brisbane, GMT+1, GMT+2); one-digit 5 of 5 (Pacific, New
  York, Paris, Dhaka); one-digit sunset with two-digit dusk 1 of 5 (Tokyo, São Paulo).
- **The change:** `RouteCardBarRig` provides `LocalSundownClock` in a fixed zone, UTC by default; three one-digit-hour classes added.
  No existing assertion changed.
- **Measured after:** full suite, Pacific and UTC: 7,682 tests each, 0 failures, 24 skipped. Fix reverted: the 5 fail in Pacific, the 3 new
  fail in UTC, no compile errors. Restored from a saved copy and compared equal.
- **Planner:** assign the record entry and index row. **Coder:** confirm the head SHAs above before citing any of this.

## 4. Build hygiene
- Building leaves `third_party/brouter/build/` untracked, so the version stamps `.dirty`. `.gitignore` has no rule for it. Not changed.

## 5. Running tests on the owner's desktop (24 cores, 62 GB)
- `source Labs/Android/env.sh`, then `./gradlew`. Home's Gradle folder has an init script: 8 test processes and
  `-XX:ReservedCodeCacheSize=512m`. Full suite about 2m 40s including Gradle startup, against about 10m in one process. Nothing in the
  repo or CI changed.
- Every completed parallel run matched the single-process baseline test for test (7,682; the only addition is section 1's red test).
  That does not rule out rare timing flakes: rerun a local-only failure with `ZYNERGY_TEST_FORKS=0` before blaming the code.
- **Do not repeat:** splitting "heavy" tests into their own batch. Measured: no class of a second or longer uses over 2 cores by
  itself; the load is JIT and GC threads. And not `-XX:TieredStopAtLevel=1`: on this JVM it cuts the code cache to 48 MB, 609 tests
  failed with JVM errors and the run hung.
- **Never read `build/test-results` without checking the run happened.** It happened again here: Gradle never started and old results
  were copied. Delete the results first, as CLAUDE.md's revert-runner rule implies.

## Addendum, same day: the S22 check of section 1
This supersedes section 1's "Device-only" line; nothing above is edited. One run, the owner's go, driven over adb.

- **Setup:** S22 (SM-S908U, Android 16) at font 2.0, landscape ROTATION_90, debug build `1.0.5105+g1a7e19bc.dirty` (app code
  as pre-main), phone clock set back to 3:16 PM (sunset 4:29 PM, a one-digit hour), recording, navigating home, six waypoints
  routed (2.3 mi), card expanded. Location from the network, not GPS.
- **Measured:** the first leg row shows but is cut. Its bounds are 57 px tall (about 15 dp at 3.75 px/dp); its text,
  "S22 test 1 to S22" and "1.0 mi", is clipped through the letters. No other leg row shows. Robolectric measured 0 dp, so the phone
  is less severe than the test, and still not whole.
- **Observed before it:** the sundown line showed, then stepped aside when the route card opened (D42 as intended). Its text was
  "Sunset 4:29 PM · start back by 3:29": the start-back form, because a real track was recording. The rig's is the
  "Sunset: ▪︎ Dark:" form, so the two cards do not hold the same text.
- **Seen once, not diagnosed:**
  1. At font 2.0 in landscape, the three-line sundown strip pushed Record and Return off the screen's bottom; 12 px of Return showed,
     and navigation could only be started from that sliver.
  2. After each waypoint drop, the map's search box took focus and opened the keyboard.
- **Not tested:** three stops, other fonts, a real afternoon, a GPS fix.
- **Evidence:** screenshots and UI dumps are on the owner's desktop, not committed: they show the owner's location.
- **Phone afterwards:** the app's data restored from a snapshot taken before the run, all 631 files byte-identical; time, font
  and rotation settings as before. The new debug build stays installed.
- **Still the owner's ruling,** now with the device result: is a cut leg row acceptable there?
