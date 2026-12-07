# Independent review: the GPX writer and delete-track into `:shared` (dispatch 2026-12-07-01)

Reviewed: branch `shared-gpx-delete`, head `0a6102179` (renames `4daf40815`, edits `fdb5551f0`, vectors `bb4d7fb66`, pin
`cef64118f`), against `pre-main` `959cb67b3`. Read: the dispatch on `records-after-173`, RECORD -2314 and -2315, the report
`docs/audits/2026-12-07-shared-gpx-delete.md`, every moved or new source file, the tests, and the CI logs named below.

Marks: **(read)** opened at the commit; **(run)** I ran it today; **(inferred)**; **(unverified)**.

## Verdict

No blocking finding. The change does what the dispatch and RECORD -2315 ask. Two should-fix items (both about how the
evidence is described, not about the code) and some notes. Nothing in the code needs to change before iOS pins it.

## Blocking

None.

## Should-fix

**S1. The report's compile prediction names a "metadata compile" that the CI logs do not show.** Report section 7 (line
209) predicts "`:shared`'s jvm and metadata compiles"; section 12 does not say it was observed. In the head run's log
(47810743811) the only `:shared` compile task is `compileKotlinJvm`; no `compileCommonMainKotlinMetadata` and no
`compileKotlinIos*` task appears (run: `grep` over the job log; the iOS tests are reported "disabled, cannot run on
linux"). So CI alone does not prove the new common code compiles for iOS. I closed the gap myself (run, on the
review worktree, Linux host): `:shared:compileCommonMainKotlinMetadata` and `:shared:compileKotlinIosSimulatorArm64`
both succeed. Ask: state in section 12 that these two were run locally (or add them to CI), so the claim is
evidenced rather than predicted.

**S2. Only four plants, none on `ExactNatural`, `gpxExportFileName` or `GpxEncoder`'s escaping.** Run 47806006066
(`ea8f9bdcc`) shows exactly 13 reds (build job "7765 tests completed, 13 failed"), matching the prediction (read, log).
The four plants (`ea8f9bdcc` vs head, read): detach/delete order in `DeleteTrackUseCase`, the `+` past 9999 in
`IsoInstantText.appendYear`, the tie parity in `JavaNumberText.closer`, big-endian to little-endian in
`TrackPathCodec`. The dispatch asks for "planted controls", not one per file, so this is not a failure; but three
risky pieces have no demonstrated red: the limb arithmetic in `ExactNatural` (shiftLeft/subtract carries), the
offset/era arithmetic in `gpxExportFileName`, and XML escaping. They are guarded in practice (46M-value fuzz below, 1,256
name vectors, seven golden documents with every escaped character), but "can this test turn red" was not shown for them.
Low cost to fix: one more plant each on the revert branch (for example `0 until size` to `1 until size` in
`ExactNatural.subtract`; `1 - date.year` to `-date.year` in the file name; drop `&apos;` from `escapeXml`).

## Notes

**N1. No verbatim copying; no licence issue found (item 1).** I fetched OpenJDK 21's `FloatingDecimal`, `DoubleToDecimal`,
`FDBigInteger` and `MathUtils` and compared token streams of the three new files after stripping comments (run).
Shared 10-token runs: 0 against every OpenJDK file, for `JavaNumberText`, `ExactNatural` and `IsoInstantText`; shared
6-token runs: at most 5 (the `ExactNatural` and `FDBigInteger` pair, which is the generic `copyOf`/`append`/`shiftLeft`
idiom). Shared long identifiers are common words (`digits`, `exponent`, `shiftLeft`, `borrow`). The structure is
different in kind: OpenJDK 21 uses Schubfach (`DoubleToDecimal`) with 128-bit tables, and the old `FloatingDecimal` uses
`FDBigInteger` with a double-based estimate and Quick/Bignum paths; this is Steele and White's free-format loop over a
small bignum, as the KDoc says. `IsoInstantText` cites Hinnant's `civil_from_days` (public domain) and names it. (read, run)

**N2. Correctness argument for the shortest-representation loop (item 1).** (read, `JavaNumberText.kt`, `ExactNatural.kt`)
- Scaling: the value is 4c units of 2^(e-2); the upper midpoint is 2 units above, the lower 2 below, or 1 at a power of two
  with a lower neighbour (`biased > 1 && fraction == 0`, correct: at `biased == 1` the neighbour below is subnormal and
  equally spaced). Interval ends are inclusive only for an even significand (`fitsUnder(..., even)`), which is
  round-to-nearest-even.
- The one floating-point step is `estimateDecimalExponent`, `floor((bitLength + exponent) * 0.30103...)`. Both exact
  loops after it (`while remainder >= scale` then `while remainder*10 < scale`) force 1/10 <= value/10^k < 1, so a wrong
  guess by one or two costs a pass of the loop, never a digit. The estimate cannot be wildly off (product of an integer
  below about 1,200 and a constant).
- A digit stops the loop when the truncation or the truncation plus one lies in the interval; when both do, the closer
  wins, a tie going to the even last digit (`closer`; tie reachable and guarded, plant 3 turned it red). Roll-over (digit 9
  plus one) is handled by `normalised()`.
- The one-digit case takes one more digit and picks the closer of the two-digit decimals that fit, matching the Java 19+
  rule that a one-digit shortest is replaced by the closest of the one- and two-digit ones (`4.9E-324` is covered).
- Format: plain for exponents -3..6, scientific otherwise, `d.0E` for one digit, `-0.0`, `NaN`, `Infinity`; compared with
  the JDK's output in the tests and in the fuzz below.
- **Integer width (item 1, Native).** `ExactNatural.multiplyBy` computes `(limb as unsigned Long) * factor + carry` with
  `factor <= 10^9 < 2^30`: below 2^62, no overflow. `shiftLeft` shifts an unsigned 32-bit limb by under 32 into a `Long`.
  `of(4 * significand)`: significand under 2^53, so under 2^55. `digits` holds at most 17 digits. `Int`/`Long` wrap the
  same on every Kotlin target; `Double` is used once (the estimate), IEEE on every target.

**N3. I ran it more, and on Kotlin/Native (run).** (a) A fresh fuzz outside the repo's tests, JavaNumberText against the
JDK's `Double.toString`/`Float.toString`: the first 3,000,000 subnormal doubles, the first 3,000,000 subnormal floats,
3,000,000 short-decimal doubles and floats (ties, boundaries, all decades), 4,000,000 doubles from 2^50 to 2^75 with
halves and random mantissas, 30,000,000 random float bit patterns: 46,000,000 values, 0 differences. (b) The committed
vectors (29,800 numbers, 1,516 times, 1,256 file names) run through `JavaNumberText`, `IsoInstantText` and
`gpxExportFileName` compiled with the Kotlin/Native compiler for the Linux target and executed: 0 differences in all
three files. This is real Kotlin/Native evidence for the printer, which the report said only iOS could give; it is not
the iPhone (different target, same compiler front end and runtime), so iOS running the golden files stays the proof.
(c) Speed: 0.68 microseconds per double against the JDK's 0.04 on this machine; a 100,000-point track writes about
300,000 numbers, so about 0.2 s more. Acceptable; noted for the owner only if exports of very long tracks matter.

**N4. A dead branch with a different tie rule (item 1).** `lengthOneOrTwo` breaks an exact two-digit tie by
`stripZeros(digits) % 2`, while the JDK rule is the even last digit of the two-digit decimal (they differ at, say, 10 and 11).
It is unreachable: a tie there needs a value with exactly three significant digits whose neighbour of one digit still
rounds to it, and no binary float or double is that (the exhaustive float run in the report, and the subnormal fuzz above,
found none). Harmless today; worth one line of KDoc or a `digits % 2` so a reader does not wonder.

**N5. `IsoInstantText` against `Instant.toString` (item 2).** (read) `floorDiv`/`mod` for negatives; `.SSS` only when
milliseconds are not zero (what ISO_INSTANT prints for a millisecond-precision instant); years above 9999 with `+`; year
0 to 9999 padded to four; negative years as `-` and at least four digits. The unit test spans all of `Long` (300,000 random
`Long`, 300,000 in plus or minus 4e14 ms, the year-0000/-10000 edges, both ends of `Long`), the vector file is checked
against the JDK, and plant 2 (drop the `+`) turned the instant test red. I found no difference.

**N6. `GpxEncoder` against the old `GpxCodec.encode` (item 3).** (read, diff of the two bodies) The method bodies are
identical except the six `Double` templates (now `JavaNumberText.ofDouble`), three `Float` templates
(`ofFloat`) and the two `Instant` templates (`IsoInstantText`). `escapeXml` is character for character the same (the five
replacements, `&` first). `Long`, `Int`, `Boolean` templates untouched. `<ele>` is the same expression on the `Double?` altitude.
Byte equality is shown by the three golden-document cases: green on the old `GpxCodec` at `527b15167` (run 47804914733)
and still green on the head, where the committed files were made before the move (read, report section 12 item 3; the
edits run 47805900141 shows only the two vector cases red, as predicted). On Android 8-15 the `<ele>`, `lat`, `lon` and
float attributes can now differ from what the phone's own runtime printed, in the ranges the report names (floats from
2^25 up and below 2^-26, doubles from 2^54 up); the owner accepted that in RECORD -2315 ("One printer everywhere
(Recommended)"). That departs from the dispatch's literal "stop if Android's output would change at all", which the owner
then overrode: consistent, but anyone reading the dispatch alone would think it was broken, so the report's section 4 is
the place to point at.

**N7. `TrackPathCodec` (item 4).** (read) `putDouble` writes `toRawBits()` most significant byte first; `getDouble` reads
the same order; sixteen bytes a point; `require(size % 16 == 0)` and its message are unchanged. `ByteBuffer.putDouble`
uses the raw bits (NaN payloads kept) and is big-endian by default, so equal. `TrackPathCodecBytesTest` compares to
`ByteBuffer` over 2,002 paths including NaN payloads, infinities and signed zeros, and plant 4 (little-endian) turned both its
cases red. `RoomKeptTrackPathRepository`, `DeleteTrackUseCase`, `KeptTrackPathRepository`, `GpxSeaLevel` and
`GpxDocument` are 100% renames (git: `rename ... (100%)`, run). `DeleteTrackUseCase`'s chain is
copy kept path, then detach waypoints, then delete the track, each in `mapCatching`, so a failure stops the rest; unchanged
in the rename, and plant 1 (delete before detach) turned five cases red (two in `DeleteTrackUseCaseTest`, three in
`TrackDeleteTest`).

**N8. `gpxExportFileName` (item 5).** (read) The local time is the start in seconds plus `offsetSecondsAt(start)`; Android
passes `ZoneId.systemDefault().rules.getOffset(Instant.ofEpochMilli(it)).totalSeconds`, which is the offset
`Instant.atZone` uses, so DST and half-hour or 45-minute zones follow. The year follows `yyyy` (year of era, `+` past 9999,
year 0 is 1 BC and prints `0001`). The test compares with `DateTimeFormatter` in seven zones (UTC, Los Angeles, Lord
Howe, Kathmandu, Kiritimati, Pago Pago, Dublin) over 22,000 moments including pre-1900 local-mean offsets with seconds.
It is not locale dependent (the old `ofPattern` used standard ASCII digits). Equal.

**N9. The move (item 6).** (read, run) Renames: six, all 100%; edits: `GpxCodec.kt` (encoder removed, one-line delegate),
`TrackGpxExporter.kt` (file name), `TrackPathCodec.kt` (the only content edit to a moved file, in the edits commit),
`app/compose-stability-shared.conf` (two lines). The renames commit does not compile, as the report says, and is not run;
the edits commit and the head are. Imports in every file now in `commonMain`: only `com.zynergylabs...`; no `java.`
or `android.` reference (grep, run; the `java.` hits are in comments). The metadata compile and the iOS-simulator klib
compile both succeed (S1). New files are 22 to 192 lines, so the modular-code limit is fine.

**N10. Evidence (item 7).** (read, `gh run view`) Baseline 47755920558 on `pre-main` `959cb67b3`: success, all jobs.
Head run 47810743811 is for `cef64118f`, not `0a6102179`; the five commits between are one file (the report, +75 lines;
`git diff --stat cef64118f..HEAD`), so the green stands for the head. All eight jobs green (one skipped, the
debug-only-sources check, which only runs on `pre-main`/`main`). Test-first A 47804914733 (`527b15167`): green on the old
code, so the golden documents describe today's writer. Test-first B 47805895140 (`d413781e9`): red at compile with nine
"Unresolved reference" errors; a compile error is a weak red (it proves the symbols were missing, not that the oracles can
fail) but the plants run 47806006066 supply the stronger evidence. Edits 47805900141: red, 2 failures, both the vectors
test, as predicted (the vector files arrived in the next commit). Plants 47806006066: 13 failures in the build job
("7765 tests completed, 13 failed, 24 skipped") and the same 13 test names in the Street job: `DeleteTrackUseCaseTest` 2,
`TrackDeleteTest` 3, `GpxGoldenDocumentsTest` 2, `GpxGoldenVectorsTest` 1, `IsoInstantTextTest` 1, `JavaNumberTextTest` 2,
`TrackPathCodecBytesTest` 2. The report notes reruns after infrastructure failures (plugin lookup, a 429); reruns
that read a different attempt are disclosed, which is the right way to do it.

**N11. The expected GPX files are `.xml`.** `.gitignore` line 18 (`*.gpx`) keeps every GPX out of the repository, so
`documents/<name>.xml` holds the GPX text. The test KDoc and the report both say so. The iOS side must read the `.xml` names.
The fixtures directory has `.gitattributes` `* -text` so one document with a carriage return keeps its bytes; the fixtures
are 2.0 MB. No place names, accounts or local paths in the fixtures or tests (grep, run); values are seeded arithmetic.

**N12. Smaller points.** (a) `GpxEncoder`'s KDoc keeps the old `GpxCodec` text, including `[decode]` and
`[excludeNetworkProviderFixes]` links that no longer resolve in that file; it says it is a copy, but a reader of the
encoder meets a description of a decoder. (b) Inherited, not new: `escapeXml` does not escape control characters, and
`NaN`/`Infinity` print as such in `lat`/`lon`, neither valid in GPX; the golden files now pin that behaviour for both phones,
so a later fix changes the golden files on purpose. (c) The pin the report gives for iOS is `cef64118f`; the branch head is
a later docs-only commit, so iOS should pin `cef64118f` as stated and not the head.

## For the owner

1. Older Androids (8 to 11, and 12 to 15 on an older Google Play ART module) now write some very large or very small floats
   and doubles differently from before (never coordinates, heights, accuracies below 100, times or file names, by the
   report's emulator measurements); this is RECORD -2315, already accepted. Not measured on real phones.
2. Whether to ask for the extra plants (S2) before merging.
3. Whether to add the metadata and iOS-klib compile to CI (S1), since only a Mac otherwise tells the next change that
   breaks common code for iOS.
