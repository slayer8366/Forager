# Android-made fixture databases

Two SQLite files with the same known contents (`app/src/test/java/com/zynergylabs/forager/app/data/repository/AndroidMadeDatabase.kt`),
written through the app's own builder (`ForagerDatabase.create`, `AndroidSQLiteDriver`) and the repositories shared with
Forager-iOS. Dispatch 2026-12-04-02; the owner, RECORD -2268: "Emulator file + Robolectric check (Recommended)"; this note,
RECORD -2270: "Fix S1 and S2, keep S3, merge (Recommended)". Full account: `docs/audits/2026-12-04-shared-repositories.md`,
sections 12 to 15 and 18.

Both files: schema 24 (`user_version` 24, Room identity hash `e8c001f1a8a70ffbc9b34c7818d045c5`), page size 4,096, UTF-8,
249,856 bytes, **WAL mode** (header bytes 18-19 are `2 2`, as the app's live database). Copy a file to a writable place
before opening it; SQLite makes `-wal` and `-shm` beside it.

## `forager-emulator.db`: the fixture for Forager-iOS (Android's own SQLite)

| | |
|---|---|
| Written by | `app/src/androidTest/java/com/zynergylabs/forager/app/data/repository/AndroidMadeDatabaseOnEmulatorTest.kt` |
| AVD | `Labs_API37`, booted headless with `-wipe-data -no-snapshot`, KVM, `-gpu swiftshader_indirect` |
| System image | `system-images/android-37.2/google_apis_playstore_ps16k/x86_64` (Google APIs PlayStore, 16 KB page size) |
| Fingerprint | `google/sdk_gphone16k_x86_64/emu64xa16k:17/CP41.260831.015/16516427:user/dev-keys`, `SDK_INT` 37 |
| SQLite | `sqlite_version()` 3.50.6; header bytes 96-99 read 3050006 |
| SHA-256 | `f835ed4ce3e2015b3e1b50170f7b437cbbfc35607771301634bf901ce940c463` |
| Repeatability | identical bytes in two runs on 2026-12-04 (each deletes and rewrites the file), and again in two runs after the writer's checkpoint check changed (section 18 of the report) |

CI cannot write this file. Every CI run holds it to the SHA-256 above
(`AndroidMadeDatabaseTest`, "the committed emulator fixture is the file the emulator wrote") and reads it back through the
shared repositories ("the emulator fixture reads back through the shared repositories"). CI compiles its writer
(`:app:assembleDebugAndroidTest`) but does not run it, so the file can go stale while green after a schema or write-path
change; the Robolectric file below is what sees such a change.

**To regenerate** (from the repository root, `source Android/env.sh` or an equivalent SDK set-up, an API 37 AVD):

```
emulator -avd Labs_API37 -no-window -no-audio -no-boot-anim -gpu swiftshader_indirect -no-snapshot -wipe-data &
adb wait-for-device; until [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = 1 ]; do sleep 5; done; sleep 30
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest
adb install -r -t app/build/outputs/apk/debug/app-debug.apk
adb install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -e class com.zynergylabs.forager.app.data.repository.AndroidMadeDatabaseOnEmulatorTest \
  com.zynergylabs.forager.app.test/androidx.test.runner.AndroidJUnitRunner
adb logcat -d -s AndroidMadeDatabase:I          # device, sqlite version, bytes, sha256
adb exec-out run-as com.zynergylabs.forager.app cat databases/forager-emulator.db \
  > app/src/test/resources/fixtures/android-made-database/forager-emulator.db
```

Not `connectedDebugAndroidTest`: it uninstalls the app, and the database with it, when the run ends. Run the instrument
step twice and compare; then update `EMULATOR_SHA256` in `AndroidMadeDatabaseTest.kt` and the table above in the same
commit. Once, straight after boot without the 30 s wait, the instrumentation reported "Process crashed" and wrote nothing;
the next boot ran cleanly (cause not determined).

## `forager-robolectric.db`: the check on Forager's write path

| | |
|---|---|
| Written by | `AndroidMadeDatabaseTest`, "the committed Robolectric fixture is exactly what Android's driver writes here", on every unit-test run |
| Runs on | Robolectric 4.16.1, `SQLiteMode` NATIVE, Android SDK 36 framework classes, Linux amd64: Android's framework Java and `AndroidSQLiteDriver` over Robolectric's own native SQLite, not Android's library |
| SQLite | `sqlite_version()` 3.44.3; header bytes 96-99 read 3044003 |
| SHA-256 | `ec1fd87e1ca57b7540613c4a78aaba214bec01a6db698219c03ca0a4580341c3` |

The test compares **every byte, the SQLite version stamp at 96-99 included**. So a Robolectric or `nativeruntime` upgrade
that changes its SQLite turns it red with no change in Forager. The failure names the first differing byte and leaves the
bytes this build wrote at `app/build/android-made-database/forager-robolectric.db`; once the difference is understood,
copy that file here.

Against the emulator's file, as written on 2026-12-04, this file differs in two bytes only, 98 and 99 (the low half of the
version stamp); every row and the whole schema are equal.
