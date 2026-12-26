# Finds and their photos' records into `:shared`: piece B of the journal's storage (dispatch 2026-12-26-02)

Dispatch: `prompts/preserved/2026-12-26-02-journal-storage-shared.md` on `records-after-173`; its rules are dispatch
2026-12-03-01's. Intent RECORD -2333. The plan and the planner's rulings this piece builds on are in
`docs/audits/2026-12-26-shared-journal-storage.md` (sections 4.B, 6, 12 to 15); piece A (the date seam) merged into
`pre-main` as 206cb2bbd (PR #543, the owner's "Merge (Recommended)"; RECORD -2334). The planner's brief for this piece
(relayed 2026-12-26): a short pre-build section first; stop only if something needs a ruling; plants at least "a find's
delete that leaves its photo rows; a use case that returns finds of the wrong day; the sort's tie order reversed".

Marks: (read) opened at the commit named; (measured) run or counted by me; (inferred) my reasoning, not checked.

## 1. Pre-build

**Base and branch.** `origin/pre-main` is `98b0ffb3b` (read, after `git fetch`), the merge of routing's move 1 (PR #544) on top
of piece A. Branch `shared-journal-finds` cut from it in `Forager/work/fg-journal-finds`, pushed at its base.

**The files** (measured, `wc -l` at 98b0ffb3b; 32 files, 1,626 lines, the same as the plan's section 4.B; no `://` in any).
Paths under `app/src/main/java/com/zynergylabs/forager/app/`, each to the same path under
`shared/src/commonMain/kotlin/com/zynergylabs/forager/app/`, packages kept:
- `domain/model/`: `CapSection`, `HymenophoreSection`, `StipeSection`, `VeilSection`, `ContextFleshSection`,
  `HostSubstrateSection`, `SporePrintSection`, `Feature`, `Observed`, `LogPhoto`, `GalleryPhoto`, `PhotoSource`, `LogSyncState`,
  `MushroomLogEntry`;
- `domain/`: `MushroomLogRepository`, `PhotoStore`, `GetMushroomLogEntriesUseCase`, `GetDraftEntriesUseCase`,
  `CreateMushroomLogEntryUseCase`, `SaveMushroomLogEntryUseCase`, `CommitDraftEntryUseCase`, `DeleteMushroomLogEntryUseCase`,
  `StartEditingLogEntryUseCase`, `AddPhotoToGalleryUseCase`, `AddPhotoToLogEntryUseCase`, `RemovePhotoFromLogEntryUseCase`,
  `PullPhotoIntoEntryUseCase`, `UpdatePhotoLocationUseCase`, `DeleteGalleryPhotoUseCase`, `GetGalleryPhotosUseCase`,
  `FindLinkedPhotos`;
- `data/repository/RoomMushroomLogRepository.kt`.

Also touched: new files in `shared/src/{commonMain,jvmMain,iosMain}/.../domain/time/` (`Instant`, `SystemClock`), new tests,
a golden fixture under `app/src/test/resources/fixtures/`, and only my own lines appended to `app/compose-stability-shared.conf`.
No other `:app` main file is planned to change (packages kept, every moved declaration already public, the JVM types kept by
typealias); if the compiler asks for one, it is named in the as-built section.

**`Instant`, for `LogSyncState.Uploaded.uploadedAt`** (`domain/model/LogSyncState.kt:19`). It must cross, since
`MushroomLogEntry.syncState` holds it. Only the repository reads or writes it today (`RoomMushroomLogRepository.kt:208`,
`toEpochMilli()`; `:438`, `Instant.ofEpochMilli`; nothing in main code builds an `Uploaded`, read). One way meets the
brief's "the JVM side must keep `java.time.Instant` and today's stored bytes": **an `expect class Instant` whose JVM actual
is `actual typealias Instant = java.time.Instant`**, with `toEpochMilli()` and `compareTo` declared and
`instantOfEpochMilli` (JVM: `Instant.ofEpochMilli`). Measured first, before anything else: `:shared:compileKotlinJvm`,
`compileCommonMainKotlinMetadata`, `compileKotlinIosSimulatorArm64` and `compileKotlinIosArm64` all compile it (unlike
`LocalDate`, `java.time.Instant` is `Comparable<Instant>`, so the expect side may declare `Comparable`). The iPhone's class
holds epoch milliseconds, prints with the shared `IsoInstantText` and hashes with the JDK's formula. The alternatives, not
proposed: a `Long` field (changes the model's type on Android, against the brief), or keeping `LogSyncState` in `:app`
(impossible: the moved `MushroomLogEntry` holds it).

**The clock.** `CreateMushroomLogEntryUseCase.kt:46` defaults `nowEpochMillis` to `System::currentTimeMillis`. Common code
gets `expect fun systemCurrentTimeMillis(): Long` (JVM: `System.currentTimeMillis()`), in a new file of its own. Piece C needs
the same default three times (`CreateCartographyEntryUseCase.kt:18`, `SaveCartographyEntryUseCase.kt:29`,
`CommitCartographyEntryUseCase.kt:13`), so both pieces adding one would collide; reported to the planner at once, with this
proposal: B adds it in its own commit, C uses that name.

**The other platform calls** (read): `LocalDate::now` becomes `::localDateNow`, `ZoneId::systemDefault` `::systemDefaultZone`,
`Instant.ofEpochMilli(it).atZone(zone()).toLocalDate()` `localDateAt(it, zone())`, `UUID.randomUUID().toString()`
`newRecordId()` (piece A's seam; each JVM actual is the same JDK call); `LocalDate.parse` and `.toString()` in the repository
stay as they are, since on the JVM `parseLocalDate` is `LocalDate.parse` (the edit names the common function). Constructor
parameter names and types stay, so the eight `:app` tests that pass `today = { ... }` and `idGenerator = { ... }` compile
unchanged.

**The sort at `GetMushroomLogEntriesUseCase.kt:24`:** `entries.filterNot { it.isDraft }.sortedByDescending { it.foundOn }`
becomes `sortedByDescending { it.foundOn.toEpochDay() }`. **Today's tie order:** Kotlin's `sortedByDescending` is stable, so
finds of the same day keep the order `MushroomLogRepository.getAll()` gives them, which is `dao.getAllEntries()`,
`SELECT * FROM mushroom_log_entries` with no `ORDER BY` (`MushroomLogDao.kt:28`): SQLite's scan order, unspecified by SQL
(inferred: rowid order in practice). The edit keeps it because the key orders exactly as `LocalDate` does (ISO dates order
as their epoch days; piece A's goldens) and the sort is the same stable one. **Pinned by a new test, written first and green
on today's code:** a fake repository returns days and same-day finds in a fixed order, and the use case's output is asserted
whole (days newest first, same-day finds in input order, drafts left out).

**What stays on Android behind interfaces** (read): the image files and their store, `photo/FilePhotoStore.kt` (`Context`, `Uri`,
`MediaStore`, `ExifInterface`, `java.io.File`), behind `domain/PhotoStore`; the photo sources, `GalleryImportPhotoSource`
(the phone's gallery) and `CameraCapturePhotoSource` (the camera), behind `domain/model/PhotoSource`; `PhotoExporter`,
`PhotoMetadataScrub`, `PhotoOrientation`, the album and viewer UI, and every camera file. `PhotoStore` and `PhotoSource` were
already interfaces; they move, their implementations do not.

**Collision with piece C:** no file of this piece is in C's list, and none names a C type (measured with the plan's
declaration index); the shared points are `app/compose-stability-shared.conf` (append only) and the clock above. Common fakes
added here are named with a `Finds` prefix.

**Order of commits:** (1) this section; (2) the seam additions (`Instant`, `SystemClock`) and their tests; (3) tests first, at
today's code: the tie-order pin and a golden of the rows today's repository writes and the values it reads; (4) the renames
alone; (5) the edits; (6) the common tests, including the database contract that Forager-iOS runs; (7) predictions; (8) CI,
the plants on `shared-journal-finds-revert`, and the evidence.

Nothing here needs a ruling, so the build goes on.
