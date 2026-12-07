# The GPX writer and delete-track into `:shared`, with one number printer: pre-build report (dispatch 2026-12-07-01)

Dispatch: `prompts/preserved/2026-12-07-01-gpx-and-delete-shared.md` on `records-after-173`, read from the file itself.
Intent RECORD -2314; Forager-iOS RECORD -348, read on `records-after-236`. The owner's words, verbatim, as -348 records
them: **"Shared writer + own printer (Recommended)"** ("Android's GPX writer moves to `:shared` with one number printer both
phones use; an Android-made golden file proves the iPhone byte for byte"; the words in brackets are the planner's
gloss in -348, not the owner's) and **"No heights for now (Recommended)"**. Delete-track in the same piece is the planner's
ruling (-348, Q-J10). Rules as dispatch 2026-12-04-04 and its chain (2026-12-04-01, 2026-12-03-05, 2026-12-03-03,
2026-12-02-02), all read. Read as well: `CLAUDE.md` and `.claude/skills/modular-code/SKILL.md` at `origin/pre-main`; the
MGRS report `docs/audits/2026-12-06-shared-mgrs.md` (its golden-file and oracle approach); the iOS coder's measurement,
Forager-iOS `app-journal` 4b40917, `docs/audits/2026-12-07-journal-ios.md` section 3.

Marks: (read) opened at the commit named; (measured) run by me today, how and where given; (inferred) my reasoning.

**Outcome of this report: stopped before anything moves.** The dispatch says "Stop and report if Android's output would
change at all". It would, on some phones, for some values (section 4). One question and one smaller one go to the
planner (section 9). Nothing has been staged, moved or renamed on this branch; this file is its only commit.

## 1. Base and branch

- `origin/pre-main` is `959cb67b3` (read, fetched at the start and again before this commit), the merge of PR #533
  (MGRS). The dispatch asks for 959cb67b3 or later.
- `records-track-rows-rename` (0d9eeff5f) has **not** merged into `pre-main` (read: `git log origin/pre-main` holds
  neither it nor its tip). So no merge. Its diff against `pre-main` touches none of the files this piece would move
  or edit (read, `git diff --stat origin/pre-main...origin/records-track-rows-rename`): it edits `TrackExportPanel.kt`,
  which calls `gpxHeightsAboveSeaLevel` and `TrackGpxExporter`, but by names and packages this piece leaves unchanged.
- Branch `shared-gpx-delete` cut from `origin/pre-main` in its own worktree; this report is its first commit.

## 2. The files (read at 959cb67b3; paths under `app/src/main/java/com/zynergylabs/forager/app/`)

| File | Lines | Platform dependencies | `$stable` in `:app` (measured, `javap -c` on `:app`'s debug classes) |
|---|---|---|---|
| `domain/GpxCodec.kt` | 301 | `java.time.Instant` (encode `:148`, `:167`; decode `:248`, `:264`); `java.util.UUID` (decode `:190`, `:273`); `javax.xml.parsers`, `org.w3c.dom` (decode only, `:11`-`:12`, `:179`-`:286`); string templates on `Double` and `Float` (`:133`-`:139`, `:146`-`:147`, `:165`-`:166`) | 0 (no initialiser) |
| `domain/model/GpxDocument.kt` | 32 | none (KDoc links only) | 8 (unstable: holds `Track`) |
| `domain/GpxSeaLevel.kt` | 28 | none | no class (top-level functions) |
| `export/TrackGpxExporter.kt` | 116 | `android.content.Context`, `android.util.Log`, `java.io.File`, `java.nio.file.Files`, `java.time.*` (the file name, `:155`-`:160`), `System.currentTimeMillis` | stays |
| `domain/DeleteTrackUseCase.kt` | 54 | none | 0 |
| `domain/KeptTrackPathRepository.kt` | 23 | none (interface) | interface |
| `data/repository/RoomKeptTrackPathRepository.kt` | 19 | none of its own; `TrackPathCodec` | 8 |
| `domain/TrackPathCodec.kt` | 44 | `java.nio.ByteBuffer` (`:4`, `:24`-`:29`, `:41`-`:42`) | 0 |

What each needs that is already in `:shared` (read): `Track`, `TrackPoint`, `TrackPointRecord`, `Waypoint`,
`WaypointDesignation`, `LatLng`, `TrackRepository`, `WaypointRepository`, `SeaLevelConverter`, `SeaLevelHeight`,
`NETWORK_FIX_EXCLUSION_RULES`, `runCatchingCancellable`, `CartographyEntryDao` (with `copyTrackPathToEveryRef` and
`getTrackPaths`). No `internal` declaration in any file above (read, `grep -n internal`).

## 3. How each platform dependency is left behind (the proposal)

1. **`GpxCodec.kt` splits.** The decoder needs JAXP and cannot go to common code; the encoder needs only text. The
   encoder half (`encode`, the four private `encode*` functions, `escapeXml`, `FORAGER_NAMESPACE`) goes to
   `shared/.../domain/GpxEncoder.kt` as `object GpxEncoder`. `GpxCodec` stays in `:app` with `decode` and a one-line
   `fun encode(document: GpxDocument): String = GpxEncoder.encode(document)`, so its 14 callers in tests and
   `TrackGpxExporter` do not change and E1 compares the same rows. The split is: `git mv` of the file to `:shared` as
   `GpxEncoder.kt` (history follows the encoder, the bigger half), then, in a separate commit, the decoder written
   back into `:app`'s `GpxCodec.kt` unchanged and the encoder's edits below.
2. **Numbers.** In the encoder, the six `Double` templates (`lat`, `lon`, `ele`, three places) become
   `JavaNumberText.ofDouble(...)` and the three `Float` ones (`accuracyMeters`, `speedMetersPerSecond`,
   `speedAccuracyMetersPerSecond`) `JavaNumberText.ofFloat(...)`. `Long`, `Int` and `Boolean` templates stay (integer
   and boolean text is the same on every Kotlin platform; the golden file shows it on iOS).
3. **Times.** `Instant.ofEpochMilli(x)` in the two `<time>` elements becomes `IsoInstantText.ofEpochMilli(x)`.
4. **The file name.** `TrackGpxExporter.fileNameFor` (`:155`) uses `DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss")`
   in `ZoneId.systemDefault()`. The rule moves as `gpxExportFileName(startedAtEpochMillis, offsetSecondsAt)` in
   `shared/.../domain/GpxExportFileName.kt`, where `offsetSecondsAt: (Long) -> Int` is the platform's UTC offset at
   that moment. `:app` passes `{ ZoneId.systemDefault().rules.getOffset(Instant.ofEpochMilli(it)).totalSeconds }`;
   `atZone` takes its offset from the same `rules.getOffset(instant)` (read, the JDK's `ZonedDateTime.ofInstant`), so
   the name is the same. `yyyy` is year-of-era, at least four digits, `+` past 9999 (measured on the JDK and on every
   emulator below for five fixed offsets). The file, the folder, the hour's sweep and `Log` stay in `:app`.
5. **`GpxDocument.kt`, `GpxSeaLevel.kt`:** `git mv`, no edit. **`DeleteTrackUseCase.kt`, `KeptTrackPathRepository.kt`,
   `RoomKeptTrackPathRepository.kt`:** `git mv`, no edit.
6. **`TrackPathCodec.kt`:** `git mv`, then one edit: `ByteBuffer` (big-endian by default) replaced by the same bytes
   written by hand from `Double.toRawBits()` (which `ByteBuffer.putDouble` uses) and read back with
   `Double.fromBits`. The bytes are the saved-path column in the database and in backups, so the test is byte
   equality with `ByteBuffer` on the JVM over a large random set, NaN payloads and signed zeros included, in `:app`'s
   tests. This file is in the piece only because `RoomKeptTrackPathRepository` needs it; question Q2.
7. **New files** (each one job, each under 200 lines): `JavaNumberText.kt` (the printer), `ExactNatural.kt` (the
   whole-number arithmetic it needs; `internal`), `IsoInstantText.kt` (the instant), `GpxExportFileName.kt`.
8. **`app/compose-stability-shared.conf`:** add `DeleteTrackUseCase` and `TrackPathCodec` (stable in `:app`, as the
   file's rule asks); not `GpxDocument` or `RoomKeptTrackPathRepository` (unstable in `:app`). No composable takes
   any of them (read: they are held by `TrackRecordingViewModel`, `TrackRecordingPendingDeletes` and `AppContainer`).
   `GpxEncoder` is new and held by nothing.

Modular-code answers: the files touched are all under 400 lines except none; nothing crosses 800; `GpxCodec.kt` shrinks
to about 130 lines; no order-sensitive code (composition, Back, effects) is touched.

## 4. The number printer, and the finding that stops this

### 4.1 What Android prints today is not one thing

Android's file is written on the phone by ART's `StringBuilder.append(double)` and `append(float)` (Kotlin's templates;
D8 turns the JVM's string concatenation into `StringBuilder` calls). I measured it on five emulator images, with one
probe program: the same bit patterns, printed on the phone and on the JDK the tests run on (Temurin 21.0.13, also CI's
`java-version: "21"`, `.github/workflows/ci.yml:116`), and the files compared.

The probe (scratch, not committed; a `--release 8` Java class dexed with D8 for `--min-api 26`, run with `dalvikvm`):
1,000,000 doubles of random bits; 1,000,000 latitudes and 1,000,000 longitudes, uniform; 250,000 heights from -500 to
9,000 m; 1,000,000 floats of random bits; 1,000,000 floats uniform from 0 to 100; every hundredth from 0 to 500 as a
float; every seventh float from 32 to 64 (299,593); 250,015 instants (`Instant.ofEpochMilli(..).toString()`, random
and 1970-2100, both kinds of millisecond, the extremes of `Long`); 162,550 file names in five fixed UTC offsets.
Also: whether `Double.toString` and `"" + d` ever differ (they never did, on any image).

| Image (measured) | Printing classes present | Differences from JDK 21 |
|---|---|---|
| API 37, Google Play image, ART module 372899999 | `jdk.internal.math.DoubleToDecimal` | **none**: the files are byte-equal (7,310,969 lines) |
| API 35, AOSP image (factory ART) | `jdk.internal.math.FloatingDecimal` only | 2,942 random-bit doubles, 108,016 random-bit floats |
| API 33, AOSP image | `jdk.internal.math.FloatingDecimal` only | the same 2,942 and 108,016 |
| API 30, AOSP image | `sun.misc.FloatingDecimal` | the same |
| API 26, AOSP image (`minSdk`) | `sun.misc.FloatingDecimal` | the same |

On every image: **no difference** in the latitudes, longitudes, heights, the floats below 100, the hundredths, the
floats from 32 to 64, the instants or the file names. Every difference is in the random-bit sets, and every one is at a
large magnitude: floats from about 10^7 up, doubles from about 10^16 up (the exhaustive run below finds tiny floats too).
Mostly the old algorithm prints one digit too many (`1.72517792E8` against JDK 21's `1.725178E8`; 107,618 of the float
differences are longer), sometimes a different last digit at the same length (398 floats, 13 doubles).

**Every positive float, on API 26 and API 37 (measured):** all 2,139,095,040 finite positive floats, hashed per binary
exponent on the phone and on the JDK (a 64-bit FNV-style hash of every printed text, 255 groups; equal hashes are taken as
equal texts, a collision being negligible but not excluded); and 4,096 random doubles in each of the 2,047 finite binary
exponents, hashed the same way. API 37: every group equal to JDK 21, floats and doubles. API 26 (15 min on the
emulator): **floats differ in 60 of the 255 groups**: the subnormals and the smallest normals (exponents 0 and 1), seven
groups from 2^-96 to 2^-90, two at 2^-84 and 2^-83, two at 2^-38 and 2^-37, one at 2^-27, and from 2^25 (33,554,432) up: 2^25 to 2^62
whole, then eight groups between 2^65 and 2^97. **Every float from 2^-26 (about 1.5 x 10^-8) to below 2^25 prints the
same on API 26 as on JDK 21**, exhaustively. Doubles differ, on this sample, only from 2^54 (about 1.8 x 10^16) to below
2^81, in 16 of those 27 groups.

So: the JDK the tests use, and the newest ART, print as Java 19 and later specify; Android 8 to 15 as shipped
print as the old `FloatingDecimal` did. A phone from Android 12 on takes ART from Google Play (the `com.google.android.art`
module), so what a given Android 12 to 15 phone prints today depends on which module version it has: **not measured**,
and not measurable from here. Android 8 to 11 phones cannot take the module and print the old way (inferred from the
images measured).

### 4.2 Why that stops the piece

The owner's "one number printer both phones use" (the planner's gloss in -348 of "Shared writer + own printer
(Recommended)") means one function in common code. Whatever that function prints, some Android phones print something
else today for some values. A printer equal to JDK 21 (which the dispatch asks for, and which the golden file made on the
JVM would hold) changes the file written by an Android 8 to 11 phone, and possibly an Android 12 to 15 phone, wherever
a value lands in the ranges above. In a real track that would be an accuracy or a speed of 33,554,432 or more or below
about 1.5 x 10^-8 (a non-zero speed accuracy that small, say), or a height of 1.8 x 10^16 m or more: values a GPS fix does not produce (inferred: `Location.getAccuracy()` and
`getSpeed()` are metres and metres per second; nothing in this codebase bounds them, read `TrackPoint.kt`). But the
dispatch's line is "at all", so this goes back.

### 4.3 The printer (built in a scratch worktree, not committed)

`JavaNumberText.ofDouble` and `ofFloat`, written **from the specification** in the Java 21 documentation of
`Double.toString(double)` (the shortest decimal that rounds back under round-to-nearest-even; when that is one digit,
the closest of the one- and two-digit ones; ties to the even significand; plain from 10^-3 to below 10^7, otherwise
`d.dddE±n`), **not from OpenJDK's source**, which is GPL version 2 with the Classpath exception: copying it into the app
would be a licence question for the owner. The arithmetic is exact: Steele and White's digit generation on a small
whole-number type (`ExactNatural`, 32-bit limbs in an `IntArray`), so no floating-point step can round a digit; the one
floating-point step, a guess at the decimal exponent, is corrected exactly before use. Nothing in it depends on the
platform's maths library (inferred from the code: integer arithmetic only after that guess), which is what makes it the
same on Kotlin/Native.

**Proved against JDK 21 (measured, Temurin 21.0.13, on this machine):**
- **Every float bit pattern with a positive sign: 2,147,483,648 of 2,147,483,648 equal** (zeros, subnormals, normals,
  `Infinity`, every NaN; eight threads, 8 min). A negative float is the same text after a `-`, by construction.
- **Doubles: 502,350,000 of 502,350,000 equal**: 50,000 random significands in every one of the 2,047 binary exponents
  of finite doubles (the subnormals' among them; infinities and NaN are in the unit test below), and 100,000,000 each of latitudes,
  longitudes, heights from -1,000 to 10,000 m and longitudes rounded to seven decimals (eight threads, 65 s). Doubles
  cannot be run exhaustively; this is a sample, the largest I could run.
- In a JVM unit test of `:app`: 2,000,000 random-bit doubles, 6,000,000 coordinates and heights, 400,000 rounded ones,
  every power of two and its neighbours from 2^-1074 to 2^1023, every power of ten and its neighbours from 10^-325 to
  10^308, every integer to 100,000 and the edge values: all equal. 2,000,000 random-bit floats, 2,000,000 floats from 0
  to 100, every hundredth to 10,000, the edge values and the iOS coder's 56.976562: all equal.

`IsoInstantText.ofEpochMilli`, written from the format's description (date by Howard Hinnant's public-domain
`civil_from_days`): 6,000,017 instants equal to `Instant.ofEpochMilli(..).toString()` on JDK 21, among them both ends of
`Long`, years past 9999 and before 0000, and 2,000,000 from 1970 to 2100 (measured, same test).

The iOS coder's measurement (13 of 250,007 floats different between Kotlin/Native's own printing and the JDK's) is why
the printer cannot be Kotlin's own `toString` on iOS (read, Forager-iOS 4b40917, section 3). The port does not use it.

## 5. The golden file for Forager-iOS (proposed; built after the answers)

Under `app/src/test/resources/fixtures/gpx-golden/`, from synthetic data only, inputs as IEEE-754 bit patterns in hex so
no platform's decimal parsing matters:
- `gpx-number-vectors.tsv`: kind, bits, text: about 20,000 doubles and 20,000 floats in families (coordinates, heights,
  accuracies and speeds as a phone gives them, powers of two and ten with neighbours, subnormals, the extremes, the
  ties, the values ART 8-15 prints differently, `NaN`, the infinities, both zeros).
- `gpx-instant-vectors.tsv`: millis and text, about 2,000 (the extremes, each kind of millisecond, the year edges).
- `gpx-file-name-vectors.tsv`: millis, offset seconds and name.
- `gpx-golden-documents/`: about six whole documents (a track with a full record of kept and set-aside points, `null`
  heights, accuracies and speeds, a whole-second and a millisecond time, names and notes needing every escape, a
  waypoint with each designation and one with none, a document with no track), each as its input in a TSV and its
  `.gpx` text.

A test makes each file from the code and compares it byte for byte with the committed one, and a second case checks
every committed row against the JDK (`Double.toString`, `Float.toString`, `Instant`, `DateTimeFormatter`), as the MGRS
golden test checks NGA's library. The JVM is JDK 21, so the file is also what API 37's ART prints (section 4.1); which
Android file it stands for is question Q1.

## 6. Tests that exercise each file (read, `git grep`, `app/src/test`)

- Encoder: `GpxCodecTest` (14 uses, round trips through `decode`), `TrackGpxExporterTest`, `ImportGpxUseCaseTest`,
  `NetworkFixExclusionPerConsumerTest`.
- `gpxHeightsAboveSeaLevel`: no direct test; reached through `TrackExportPanel` (`TrackExportSeaLevelTest`).
- `DeleteTrackUseCase`: `DeleteTrackUseCaseTest`, `TrackDeleteEntryRefsTest`, `TrackDeleteTest`,
  `JournalPendingDeleteTest`, `NetworkFixExclusionPerConsumerTest`, and the `TrackRecording*` ViewModel tests through
  their constructors.
- `RoomKeptTrackPathRepository`: `TrackDeleteEntryRefsTest`, `GetCartographyEntryMapDataUseCaseTest`,
  `FindPhotosOffEntryMapTest`.
- `TrackPathCodec`: `TrackPathCodecTest`, `JournalBackupTest`, `RouteStopLinkMigrationTest`, `StoredRouteRefusalTest`,
  `GetCartographyEntryMapDataUseCaseTest`, `TrackDeleteEntryRefsTest`.

No test moves (`shared/build.gradle.kts` holds none, and CI reads XML from `app/` only).

## 7. Mechanism prediction (for after the answers)

- Compile: no `e:` line; `:shared`'s jvm and metadata compiles, `:app` debug and release, androidTest. **Corrected in section 13:** CI runs only
  `:shared:compileKotlinJvm`; the metadata and iOS compiles were run locally, not in CI.
- E1: the per-case rows equal the baseline's, plus the new cases (the printer's oracle, the instant's, the file name's,
  `TrackPathCodec`'s byte equality, the golden files'), all passing.
- E2, on `shared-gpx-delete-revert`, reds named before the run: a tie broken to the odd digit in `JavaNumberText`
  (reds: the oracle case for doubles and the golden number vectors; not the documents, unless a tie lands in one);
  `IsoInstantText` dropping the `+` past 9999 (reds: the instant oracle and the instant vectors); `TrackPathCodec`
  written little-endian (reds: its byte-equality case, `TrackPathCodecTest`'s fixed-bytes case if it pins bytes, and
  the backup tests that read a blob written by the old code, if any; to be read before the plant).
- E3: the moved classes leave `:app`'s dex for the dex holding `:shared`; `GpxCodec` stays, smaller.
- `$stable`: `DeleteTrackUseCase` and `TrackPathCodec` kept stable by the stability file; nothing else.
- Android's GPX bytes on a JDK-21 JVM: unchanged (the golden documents, made before and after the move).

## 8. Disclosures

**Confirmed against inferred.**
- Read: every file in section 2 at 959cb67b3; the JDK's `Double.toString` specification; `ci.yml:116`.
- Measured: the five emulator images and the JDK 21 probe; the port against JDK 21; `$stable` from `:app`'s classes.
- Inferred: that an Android 8 to 11 phone prints as its AOSP image does; that no GPS fix carries the large values; that
  the port prints the same on Kotlin/Native (it uses integer arithmetic only; shown only when iOS runs the golden file).

**Could not determine.**
- Which ART module real Android 12 to 15 phones run today, and so what they print.
- Anything on iOS, or on a real phone.
- Whether a Google Play image of API 33 or 35, updated, prints as API 37 (only AOSP images of those were measured).

**Premises that were wrong or incomplete.**
- The dispatch's "the printer must reproduce the JDK's `Float.toString`/`Double.toString` exactly" and "Android's file
  must stay byte-equal to today's on Android" cannot both hold on every Android phone (section 4).
- "`GpxCodec.encode`... in `:app`": true, but `GpxCodec` also holds the JAXP decoder, which cannot move; the split in
  section 3 is mine.
- "the kept-path repository": its Room implementation needs `TrackPathCodec`, which needs an edit (section 3, item 6).

**Decided beyond scope (proposed, not built):** the encoder/decoder split and its delegating `encode`; the file-name
rule's offset function rather than a time-zone dependency (no `kotlinx-datetime`); writing the printer from the
specification rather than porting OpenJDK's GPL source; the scratch printer, instant and oracle test pushed as one
commit on a draft branch `shared-gpx-delete-printer-draft` (so the work is not only on this machine; never to merge;
the build would start again from section 3 with tests first); the scratch emulator images (API 26, 30, 33, 35, AOSP
`default`) installed into the shared SDK and their four AVDs `gpxprobe_*`.

## 9. Questions for the planner

**Q1. Android's numbers (section 4.2).** The owner's words: "Shared writer + own printer (Recommended)". Options as I see
them, the owner's own first:
- (a) **One printer on both phones, equal to JDK 21.** Every Android phone and the iPhone write the same text for every
  value. Android 8 to 11 phones (and Android 12 to 15 phones on an older ART module) change only for values in the
  ranges of section 4.1 (a float accuracy or speed of 2^25 or more or below about 1.5 x 10^-8 but not zero; a double
  from about 1.8 x 10^16 up, on the sample), mostly to the shorter form. The golden file is then Android's file on every phone.
- (b) **Android keeps its own printing; the iPhone uses the port.** Android's bytes do not change on any phone. The
  iPhone matches the JDK, API 37 and the golden file; an old-ART Android phone and an iPhone differ in those ranges.
  This is not "one number printer both phones use".
- (c) as (a), plus a clamp or a refusal of out-of-range values in the writer: a behaviour change, not proposed.

**Q2. `TrackPathCodec`.** Move it with `RoomKeptTrackPathRepository` (section 3, item 6; one edit, byte equality
proved), so iOS runs the same Room repository; or move only `DeleteTrackUseCase` and the `KeptTrackPathRepository`
interface and leave the Room implementation and the codec in `:app` (no edit; iOS writes its own implementation, whose
blob bytes must then match Android's for backups both ways).

# The answers, and the build

## 10. The rulings, the plan and the prediction

Relayed by the planner (Forager RECORD -2315), verbatim where they are the owner's:
- **Q1, the owner: "One printer everywhere (Recommended)".** `JavaNumberText`, written from the Java 21 specification and
  not from OpenJDK's source, on both phones. Android's file changes only in the ranges section 4.1 names (no GPS fix
  reaches them), on older phones; this report states it.
- **Q2, the planner's ruling:** `TrackPathCodec` and `RoomKeptTrackPathRepository` move with `DeleteTrackUseCase`, the
  `ByteBuffer` replaced by hand-written big-endian bytes proved byte-equal over a large set.
- Accepted as proposed: the decoder stays in `:app`; `GpxCodec.encode` delegates to `GpxEncoder`; the platform's
  UTC-offset function for the file name; the two stability lines.

Further instructions: tests first, marked so a later dispatch does not cancel them; renames apart from edits; the golden
file for Forager-iOS; planted controls on `shared-gpx-delete-revert`; CI green; the new `HEAD:shared`;
`--max-workers=8`. The four probe AVDs may go when done; the SDK images stay.

### The commits, in order

1. This section, alone.
2. **Test first, A: the golden documents of today's writer.** `GpxGoldenDocuments.kt` (seven synthetic documents and
   the text form of their inputs), `GpxGoldenDocumentsTest.kt` (three cases) and the eight files under
   `app/src/test/resources/fixtures/gpx-golden/` written by `GpxCodec.encode` **as it stands at 959cb67b3**, with a
   `.gitattributes` there (`* -text`, so no checkout ever rewrites a line ending; one document holds a carriage return).
   This is the dispatch's "golden file of today's output": the same files must still pass after the move.
3. **Test first, B: the new functions' tests,** naming functions that do not exist yet: `JavaNumberTextTest`,
   `IsoInstantTextTest`, `GpxExportFileNameTest`, `GpxGoldenVectorsTest` (without its three files), and
   `TrackPathCodecBytesTest` (which compiles today, against the `ByteBuffer` codec, and passes).
4. **Renames only** (`git mv`, no content change; this commit does not compile and is not run):
   `domain/GpxCodec.kt` to `shared/.../domain/GpxEncoder.kt`; `domain/model/GpxDocument.kt`, `domain/GpxSeaLevel.kt`,
   `domain/DeleteTrackUseCase.kt`, `domain/KeptTrackPathRepository.kt`, `domain/TrackPathCodec.kt` and
   `data/repository/RoomKeptTrackPathRepository.kt` to the same paths under `shared/src/commonMain/kotlin/`.
5. **The edits:** `GpxEncoder.kt` cut to the encoder, with the six `Double` and three `Float` templates through
   `JavaNumberText` and the two `<time>` through `IsoInstantText`; `GpxCodec.kt` written back into `:app` with the
   decoder unchanged and `encode` delegating; `TrackPathCodec.kt` without `ByteBuffer`; the new `JavaNumberText.kt`,
   `ExactNatural.kt`, `IsoInstantText.kt`, `GpxExportFileName.kt`; `TrackGpxExporter.fileNameFor` through
   `gpxExportFileName`; the two lines in `app/compose-stability-shared.conf`. Nothing else.
6. **The vector files** `gpx-number-vectors.tsv`, `gpx-time-vectors.tsv`, `gpx-file-name-vectors.tsv`.

CI is started by hand (`workflow_dispatch`) on commits 2, 3, 5 and 6, one at a time: each after the previous run has
finished, since a new run on the branch cancels the one in flight (`ci.yml`, `concurrency`). Commit 4 is not run.

### Prediction for CI. Nothing below has run in CI yet.

Baseline: run 47755920558 on `pre-main` 959cb67b3 (build and Street green; Street "1173 suites: {'tests': 7748, ...}";
"covers all 194 modules").
1. **Commit 2:** green. 3 rows added to the baseline's, all passing; every other row as the baseline's.
2. **Commit 3:** red at compile, before any test runs: `e:` lines "Unresolved reference" for `JavaNumberText`
   (`JavaNumberTextTest.kt`), `IsoInstantText` (`IsoInstantTextTest.kt`, `GpxGoldenVectorsTest.kt`), `gpxExportFileName`
   (`GpxExportFileNameTest.kt`, `GpxGoldenVectorsTest.kt`), in `:app`'s `compileDebugUnitTestKotlin`; none in
   `TrackPathCodecBytesTest.kt` or `GpxGoldenDocuments*.kt`; the debug APK still assembles.
3. **Commit 5:** red with exactly 2 failing cases, both `GpxGoldenVectorsTest` ("the committed vectors are exactly what
   Android computes", "every committed row matches the JDK"), each saying a golden file "is not committed". Passing:
   the three golden-document cases unchanged (Android's file is byte-equal after the move), `JavaNumberTextTest` (2),
   `IsoInstantTextTest` (1), `GpxExportFileNameTest` (1), `TrackPathCodecBytesTest` (2), and every baseline row. No `e:`.
4. **Commit 6 (the head):** green; the baseline's rows plus 11 added (3 + 2 + 1 + 1 + 2 + 2), all passing; Street the
   same 11 more than 7,748; "covers all 194 modules"; the other verifiers as the baseline; lint equal.
5. **The APK (head against the baseline):** `GpxDocument`, `GpxSeaLevelKt`, `DeleteTrackUseCase`, `TrackPathCodec`,
   `RoomKeptTrackPathRepository` (and `KeptTrackPathRepository`) leave `:app`'s dex for the one holding `:shared`;
   `GpxEncoder`, `JavaNumberText`, `ExactNatural`, `IsoInstantText`, `CivilDate`, `GpxExportFileNameKt` are added there;
   `GpxCodec` stays in `:app`, smaller. Version-string classes differ as always.
6. **The plants**, on `shared-gpx-delete-revert` from the head, one run, each in its own commit, reds named here:
   - `JavaNumberText`: a tie between two candidates broken to the odd one. Reds: `JavaNumberTextTest`'s doubles case
     (powers of two and ten reach ties) and `GpxGoldenVectorsTest`'s "exactly what Android computes"; perhaps its
     floats case and the golden documents if a tie lands there (not predicted).
   - `IsoInstantText`: no `+` before a year past 9999. Reds: `IsoInstantTextTest`, `GpxGoldenVectorsTest`'s "exactly
     what Android computes", and `GpxGoldenDocumentsTest`'s two encoding cases (the `extremes` document has such a
     year).
   - `TrackPathCodec`: the bytes of each double written little-endian. Reds: both `TrackPathCodecBytesTest` cases and
     `TrackPathCodecTest` if it pins bytes; read before the plant, and named in section 11 before the run.
   - `DeleteTrackUseCase`: the detach run after the delete. Reds: `DeleteTrackUseCaseTest`'s order case, if it has one;
     read before the plant.
7. **The pin:** the head commit and `git rev-parse <head>:shared`.

## 11. As built, so far, and the plants' prediction

### Commits on `shared-gpx-delete` (`git diff --cached --stat` read before each)

- `c99de1f8c`: section 10, alone.
- `527b15167`: test first A (11 files, 4,829 insertions): `GpxGoldenDocuments.kt`, `GpxGoldenDocumentsTest.kt`, the
  `.gitattributes`, the input file and seven expected files, written by `GpxCodec.encode` at 959cb67b3.
- `d413781e9`: test first B (5 files, 338 insertions). Locally, `compileDebugUnitTestKotlin` gives the nine `e:` lines
  section 10 predicted (four files, "Unresolved reference"; one of them `'it'` inside the unresolved call's lambda).
- `4daf40815`: the seven renames, no content change (7 files, 0 insertions, 0 deletions).
- `fdb5551f0`: the edits (9 files, 578 insertions, 150 deletions). Locally, the domain, export, data, log and track
  packages (1,762 cases): exactly the 2 predicted reds, `GpxGoldenVectorsTest`'s, "gpx-number-vectors.tsv is not
  committed"; the three golden-document cases pass, so Android's file is byte-equal after the move on the JVM.
- `bb4d7fb66`: the three vector files (3 files, 32,581 insertions; 29,800 numbers, 1,516 times, 1,256 file names).

**Departures from section 10, both mine:**
- The expected documents are `documents/<name>.xml`, not `.gpx`: the repository's `.gitignore` (`*.gpx`, line 18)
  carries the owner's rule that no GPX file goes into the repository, because an export is a trace of where someone
  walked. These are synthetic GPX text. I did not force them past the rule; the planner may want the owner to see this.
- Commits 3 to 6 were pushed together before their runs, and a `workflow_dispatch` run takes the branch's head. So
  commit 3 runs on a ref of its own, `shared-gpx-delete-test-first` (at `d413781e9`), and commit 5 on
  `shared-gpx-delete-edits` (at `fdb5551f0`); the same commits, in their own cancel groups. Commit 2 runs on
  `shared-gpx-delete` (started before the rest was pushed), and the head runs there after it ends.

### The plants: `shared-gpx-delete-revert`, from `bb4d7fb66`, four commits, one run

1. `a61de0609` `JavaNumberText`: a tie broken to the odd digit.
2. `ad3f3ea1f` `IsoInstantText`: no `+` before a year past 9999.
3. `48ff59d77` `TrackPathCodec`: each double written and read little-endian.
4. `ea8f9bdcc` `DeleteTrackUseCase`: the track deleted before its waypoints are detached.

**Measured locally** (same six packages, 2,840 cases, no `e:` line): 13 red, each read for its cause.
- Plant 1: `JavaNumberTextTest` both cases (the doubles' first difference is 2^-25, "2.9802322387695312E-8" against
  "...313E-8"; the floats' is the iOS coder's 56.976562, a tie), `GpxGoldenVectorsTest` "exactly what Android computes"
  (line 3,173, the same power of two), and `GpxGoldenDocumentsTest`'s two encoding cases (the `extremes` document's
  56.976562).
- Plant 2: `IsoInstantTextTest` (the first difference `Long.MAX_VALUE`, "+292278994-08-17..."). It also reaches the
  `extremes` document and the time vectors, behind plant 1's failures there.
- Plant 3: both `TrackPathCodecBytesTest` cases. `TrackPathCodecTest` stays green: it checks round trips and sizes
  only, and a codec wrong in both directions round-trips.
- Plant 4: `DeleteTrackUseCaseTest` "waypoints are detached before the track is deleted..." and "a failed delete after
  a successful detach is reported as a failure"; `TrackDeleteTest` "a second swipe commits the first track...", "when
  the snackbar times out the track's waypoints are detached and then it is deleted, once" and "the details Delete
  deletes through the use case only when the Undo window closes" (each "expected [detach, delete] but was [delete,
  detach]").

**Prediction for the CI run on the revert branch:** build and Street fail in the unit-test step with exactly these 13
cases and no others; no `e:` line; release, lint and the other jobs as on the head.

## 12. Evidence, against sections 10 and 11

### Runs (all `workflow_dispatch`; jobs read are named)

| Run | Ref, commit | Result |
|---|---|---|
| 47804914733 | `shared-gpx-delete` `527b15167` (test first A) | green; attempt 1's release job failed on the Kotlin plugin "was not found" (outside), rerun alone: green |
| 47805895140 | `shared-gpx-delete-test-first` `d413781e9` (test first B) | red at compile, as predicted; attempt 1's build job hit the same plugin lookup, attempt 2 read |
| 47805900141 | `shared-gpx-delete-edits` `fdb5551f0` (the edits) | red, as predicted; attempt 1's Street and lint jobs hit a Maven 429 and the plugin lookup, attempt 2 read |
| 47810743811 | `shared-gpx-delete` `cef64118f` (the head) | **green, every job**; attempt 1's Street job hit the plugin lookup, attempt 2 all green |
| 47806006066 | `shared-gpx-delete-revert` `ea8f9bdcc` (the four plants) | red, as planted; attempt 1's older-SDK step had Robolectric fetch failures (outside), attempt 2 read |

### Against the predictions

1. **Test first A: held exactly.** Per case, against run 47755920558: 7,781 rows against 7,778, exactly the 3 golden-
   document cases added, all passing, nothing else changed. Street: "1174 suites: {'tests': 7751, 'failures': 0, ...}".
2. **Test first B: held.** Build and Street: the nine `e:` lines, all "Unresolved reference" (`JavaNumberText`,
   `IsoInstantText`, `gpxExportFileName`, and `'it'` in the lambda of the unresolved call), in the four files named;
   `assembleDebug` ran before `compileDebugUnitTestKotlin` failed.
3. **The edits: held exactly.** Build "7765 tests completed, 2 failed, 24 skipped"; Street "7735 tests completed, 2
   failed" and "1179 suites: {'tests': 7759, 'failures': 2, ...}". The two are `GpxGoldenVectorsTest`'s. No `e:`.
   **The three golden-document cases pass in both jobs after the move: Android's file is byte-equal to the one
   `GpxCodec.encode` wrote at 959cb67b3, for all seven documents, on JDK 21.**
4. **The head: held.** No `e:`. Per case (build, attempt 1's report): 7,789 rows against the baseline's 7,778, exactly
   the 11 predicted added, all passing; none gone; none changed. Street: "1179 suites: {'tests': 7759, 'failures': 0,
   ...}" (7,748 + 11). "Verified: credits/software.json covers all 194 modules ...", the test-only and schema verifiers
   as the baseline's. Lint: 15 issues in both, equal by id, severity, message, file and line.
5. **The APK: held, with one class not predicted.** Debug APKs of runs 47755920558 and 47810743811: 27 dex files each;
   46,725 classes, then 46,735. Moved from `:app`'s dexes (`classes12`, `classes13`, `classes21`) to `classes2.dex`
   (which holds `GeoDistance`, `:shared`'s): `GpxDocument`, `GpxSeaLevelKt` and its two coroutine classes,
   `DeleteTrackUseCase` and its `invoke` class, `KeptTrackPathRepository`, `TrackPathCodec`, `RoomKeptTrackPathRepository`
   and its two coroutine classes (11). Added: `GpxEncoder`, `JavaNumberText` (and `$Decimal`), `ExactNatural` (and
   `$Companion`), `IsoInstantText`, `CivilDate` (and `$Ymd`), `GpxExportFileNameKt` (9), and **not predicted**
   `TrackGpxExporter$$ExternalSyntheticLambda1`, D8's class for the offset lambda in `:app`. None gone. `GpxCodec` stays
   in `classes12.dex`.
6. **The plants: held exactly.** Build "7765 tests completed, 13 failed"; Street "1179 suites: {'tests': 7759,
   'failures': 13, ...}". The 13 are section 11's, in both jobs. Per case against the baseline (the comparer's control:
   it reports them): the 8 new cases red and 5 baseline cases changed from passed to failed (`DeleteTrackUseCaseTest` 2,
   `TrackDeleteTest` 3). The real branch holds none of the four edits (`git diff bb4d7fb66 ea8f9bdcc` is the four
   plants' 5 lines; `shared-gpx-delete` is unchanged by them).

### Older Android and the committed vectors (measured, after the build)

`gpx-number-vectors.tsv` printed on the emulators by the platform (`Double.toString`, `Float.toString`): API 37, 0 of
29,800 rows differ; API 26, 2,686 differ, all in families outside GPS values (older-android-large 369 doubles and 1,448
floats, powers of two 378 and 95, powers of ten 7 and 20, random bits 10 and 358, one special float). None in
latitudes, longitudes, heights, rounded values or phone floats. This is the change section 4 states and the owner
accepted: an Android 8 to 11 phone now writes these values as the iPhone and API 37 do.

### For Forager-iOS

- **Pin** commit **`cef64118f1ada2e9efb1839ca017a59d298a0b46`** (run 47810743811, green), with `git rev-parse
  cef64118f:shared` = **`a7273ffb58105f257e01a7981f4cd32bccaa9337`**.
- The golden files, under `app/src/test/resources/fixtures/gpx-golden/`: `gpx-golden-documents.tsv` (inputs, form in
  `GpxGoldenDocuments.kt`) with `documents/<name>.xml` (seven expected GPX files); `gpx-number-vectors.tsv`,
  `gpx-time-vectors.tsv`, `gpx-file-name-vectors.tsv`. Compare bytes; a `.gitattributes` there keeps line endings.
- The iPhone's own pieces: a `(Long) -> Int` giving the zone's UTC offset in seconds for `gpxExportFileName`;
  `NoSeaLevelConverter` for "No heights for now (Recommended)", which leaves `<ele>` out of `<trkpt>` and `<wpt>`.

### Disclosures for sections 10 to 12

**Confirmed against inferred.** Read: every run, job and log named; both APKs' dex class lists; both lint reports; the
per-case XML of four runs. Measured locally: the compile errors, the 2 reds, the 13 plant reds, the vectors on two
emulators. Inferred: that the printer prints the same on Kotlin/Native (integer arithmetic only); the iPhone's golden
run shows it.

**Could not determine.** Anything on iOS or a real phone; which ART module real Android 12 to 15 phones run.

**Premises that were wrong.** Mine: that the documents could be `.gpx` files (the `.gitignore`); that I could push
commits 3 to 6 before their runs on one ref (section 11).

**Decided beyond scope.** The two extra refs `shared-gpx-delete-test-first` and `shared-gpx-delete-edits` (never to
merge); the expected documents as `.xml`; the `.gitattributes`; `shared-gpx-delete-printer-draft` (section 8). The four
probe AVDs were deleted, as the planner allowed; the four system images stay in the SDK.

# After the review: the owner's answer

## 13. The rulings, the corrections, the plan and the prediction

The review is `docs/audits/2026-12-07-shared-gpx-delete-review.md` on `review-gpx-delete` (`b83d2738b`), read whole. No
blocking finding; two should-fix items (S1, S2) and notes N1 to N12. The owner, verbatim (Forager RECORD -2316): **"Fix S1,
S2, then merge (Recommended)"**. The planner adds: N4 (a comment on the unreached two-digit tie, or `digits % 2` if
provably equal) and a refreshed `GpxEncoder` KDoc (N12a); plant and test-first commits marked so they are not cancelled;
CI green on the head; the final pin.

### S1, corrected

Section 7 predicted "`:shared`'s jvm and metadata compiles", and section 12 did not separate what CI ran from what I ran.
The facts: **CI compiles `:shared` only for the JVM** (`:shared:compileKotlinJvm`; no metadata or iOS task in run
47810743811's logs, the reviewer's grep). The common code was compiled for the other targets **locally**:
`:shared:compileCommonMainKotlinMetadata` and `:shared:compileKotlinIosSimulatorArm64` by the reviewer at `0a6102179`, and
by me at `2761623017` (the head after N4 and N12a): `compileCommonMainKotlinMetadata`, `compileKotlinIosSimulatorArm64`,
`compileKotlinIosArm64` and `compileKotlinJvm`, "BUILD SUCCESSFUL", no `e:` line (Linux host; the iOS klibs fetched from
Maven Central). **The CI proof for iOS is Forager-iOS's own run at its pin**, which builds `:shared` for the simulator and
runs the golden files there. Adding the metadata and iOS-klib compiles to this repository's CI is the review's
"For the owner" item 3, not done here.

### N4 and N12a: `2761623017`, comments only

- `JavaNumberText.lengthOneOrTwo`: the tie rule `stripZeros(digits) % 2` stays, with a comment that the branch is not
  reached by any float or by the doubles sampled, and that it follows the specification's words ("the even
  significand"). I did not change it to `digits % 2`: the two differ (at 10 against 11, as the review says), so they are
  not provably equal, and an unreached branch is no reason to depart from the specification.
- `GpxEncoder`'s KDoc now describes the writer; the copied decoder paragraphs and the two links that no longer resolve
  (`[decode]`, `[excludeNetworkProviderFixes]`) are gone or plain text. The `forager:` extension paragraph stays.
- No code line changes, so the golden files and every test are unaffected; the `:shared` tree changes, so the pin moves.

### S2: three more plants on `shared-gpx-delete-revert`

The branch now reads, after the four earlier plants (`ea8f9bdcc`, run 47806006066):
- `a3c74b454`: plants 1 to 4 withdrawn (`git revert`, one commit), so the new plants are read alone.
- `5379b0274`: `shared-gpx-delete` at `2761623017` merged in; the branch's tree then equals the head's (`git diff`
  empty).
- `bab136d8a` plant 5, first form: `ExactNatural.subtract` skipping its lowest limb. Locally it hung: `divideDigit`
  loops forever when both numbers fit one limb, and a hang is no red. I stopped that local run.
- `e0417de65` plant 6: `gpxExportFileName` counting years before the era from 0 (`-date.year` for `1 - date.year`).
- `0bf4ad99c` plant 7: `GpxEncoder.escapeXml` no longer escaping the apostrophe.
- `f9f93793d` plant 5, second form: `subtract` restored, `shiftLeft` dropping the bits carried into the next limb. Not
  run: reading it, it can shift a number to zero, and the exponent loop then never ends.
- `0d3a51c74` plant 5, third form, the one read: **`compareTo` reading limbs from the least significant.** Every loop
  still ends: the exponent loops grow a number until the sizes differ, and a subtraction the wrong comparison lets
  through throws "a subtraction below zero".
- `865281cf8`: plant 5 set aside (one commit), for run A.
- Plant 5 breaks every encode (it throws), which would hide plant 7's reds. So **two runs**: run A with plants 6 and 7
  (plant 5 set aside in one commit), then run B with plant 5 put back on top.

**Measured locally** (the six packages, 2,840 cases, no `e:` line):
- Plants 6 and 7: 4 red. Plant 6: `GpxExportFileNameTest` ("-62135596800001 in UTC: java.time
  'forager-track-0001-12-31-235959.gpx', ours '...0000-12-31...'") and `GpxGoldenVectorsTest` "the committed vectors are
  exactly what Android computes" ("gpx-file-name-vectors.tsv line 8 differs"). Plant 7: `GpxGoldenDocumentsTest`'s two
  encoding cases (`recorded-walk`'s name, `&apos;two&apos;` against `'two'`). "every committed row matches the JDK" stays
  green: it reads only the committed files and the JDK.
- Plants 5, 6 and 7: 32 red. The 4 above (the documents and vectors now by plant 5's exception), and plant 5's: both
  `JavaNumberTextTest` cases ("a subtraction below zero"), and every test that writes a GPX file: `GpxCodecTest` 8,
  `TrackGpxExporterTest` 6, `RecordDetailsSheetTest` 4, `TrackExportSeaLevelTest` 3, `TrackExportPartialTest` 2,
  `NetworkFixExclusionPerConsumerTest` 2, `ImportGpxUseCaseTest` 1.

### Prediction for CI. Nothing below has run in CI yet.

1. **The head** (`shared-gpx-delete`, this section's commit; `:shared` as at `2761623017`): green, every job; the 7,789
   rows of run 47810743811's build, outcome for outcome; Street 7,759; verifiers and lint as there.
2. **Run A** (`shared-gpx-delete-revert`, plants 6 and 7): build and Street fail in the unit-test step with exactly the 4
   cases above; no `e:`; the other jobs green.
3. **Run B** (plant 5 put back): exactly the 32 cases above, in build and Street; no `e:`. The older-SDK step's cases
   that write a GPX file (if any) are named after the run, as found.
4. **The pin:** the head commit run 1 reads, and its `:shared` tree.

## 14. Evidence, against section 13

| Run | Ref, commit | Result |
|---|---|---|
| 47824317982 | `shared-gpx-delete` `5fdee8dd7` (the head) | **green, every job**, on attempt 2; attempt 1's build job lost two older-SDK classes to Robolectric's download (`MavenArtifactFetcher`, outside) |
| 47824322245 | `shared-gpx-delete-revert` `865281cf8` (run A, plants 6 and 7) | red, as planted; attempt 1 read (its Street job's older-SDK step also lost two classes to the same download) |
| 47829431506 | `shared-gpx-delete-revert` `6b2610ed2` (run B, plants 5 to 7) | red, as planted; attempt 3 read (attempt 1's Street job lost 754 classes to the download, attempt 2's to the Kotlin plugin lookup) |

`gh run rerun --job` reran every job of the run each time, not the one named; each attempt's jobs were read whole.

1. **The head: held exactly.** No `e:`. Per case: 7,789 rows, outcome for outcome equal to run 47810743811's (0
   added, 0 gone, 0 changed), and so the baseline's 7,778 plus the same 11. Street: "1179 suites: {'tests': 7759,
   'failures': 0, ...}". "covers all 194 modules"; the test-only and schema verifiers as before; lint 15 issues, equal
   to the baseline's by id, severity, message, file and line.
2. **Run A: held exactly.** Build: "7765 tests completed, 4 failed"; the four of section 13. Street: the same four in
   the unit-test step; its older-SDK step failed `AlertDeliveryOutcomeTest` and `AndroidAlertDeliveryTest` at
   `classMethod`, both `MavenArtifactFetcher` (outside; not rerun, since the build job's read is clean).
3. **Run B: held exactly.** Build "7765 tests completed, 32 failed"; Street "1179 suites: {'tests': 7759, 'failures':
   32, ...}". In both jobs the 32 failing names equal, line for line, the 32 measured locally (section 13). No
   older-SDK case writes a GPX file: none failed there.
4. **S1** is section 13's correction; nothing in CI changed.

### For Forager-iOS: the final pin

- Commit **`5fdee8dd7fcaa812f765037526ff73a37c81d016`** (run 47824317982, green), `git rev-parse 5fdee8dd7:shared` =
  **`925c866bd65b63cb6fc51fa2ca3704bce64c94d9`**. It replaces `cef64118f` / `a7273ffb5`: the `:shared` tree differs only
  in comments (`GpxEncoder`'s KDoc, the tie comment in `JavaNumberText`), so the golden files are unchanged.
- Forager-iOS's run at this pin (the `:shared` simulator build and the golden files) is the CI proof for iOS (S1).

### Disclosures for sections 13 and 14

**Premises that were wrong.** Mine: plant 5's first form, which hung instead of failing (found locally, never run in CI),
and its second, which could have; and that `gh run rerun --job` reruns one job.

**Decided beyond scope.** Plants 6 and 7 read in one run and plant 5 in a second, so plant 7's reds are not hidden by
plant 5's exceptions; the withdrawal of plants 1 to 4 and the merge of the head into the revert branch (never to merge).
`digits % 2` not adopted for N4 (section 13).
