package com.zynergylabs.forager.app.data.local

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Adds the mushroom log's two tables (`mushroom_log_entries`, `log_photos`) on top of version 3's
 * `planned_trips`/`cached_searches`. A real, hand-written migration — not
 * `fallbackToDestructiveMigration()` — see [ForagerDatabase]'s doc comment for why: this is the
 * first schema bump since field notes became storable, and losing a season of them on an app
 * update would be entirely this app's fault, unlike the disposable/re-creatable data the earlier
 * destructive fallback was judged acceptable for.
 *
 * Column types and nullability here must match [MushroomLogEntryEntity]/[LogPhotoEntity] exactly —
 * see [MushroomLogEntryEntity]'s doc comment for what each column encodes and why. Covered by
 * `MushroomLogMigrationTest`, which builds a real version-3 database, migrates it, and asserts the
 * pre-existing rows survive and the new tables are queryable.
 */
val MIGRATION_3_4: Migration = object : Migration(3, 4) {
    override suspend fun migrate(db: SQLiteConnection) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `mushroom_log_entries` (
            `id` TEXT NOT NULL,
            `lat` REAL NOT NULL,
            `lng` REAL NOT NULL,
            `foundOn` TEXT NOT NULL,
            `entryNotes` TEXT NOT NULL,
            `ownIdentification` TEXT,
            `syncStateKind` TEXT NOT NULL,
            `syncProgress` REAL,
            `syncRemoteObservationId` TEXT,
            `syncUploadedAtEpochMillis` INTEGER,
            `syncFailureReason` TEXT,
            `capShape` TEXT,
            `capSurface` TEXT,
            `capDecorationsState` TEXT NOT NULL,
            `capDecorationsValue` TEXT,
            `capMargin` TEXT,
            `capNotes` TEXT NOT NULL,
            `hymenophoreKind` TEXT,
            `gillAttachment` TEXT,
            `gillSpacing` TEXT,
            `gillEdge` TEXT,
            `hymenophoreNotes` TEXT NOT NULL,
            `stipeKind` TEXT,
            `stipePosition` TEXT,
            `stipeInterior` TEXT,
            `stipeBase` TEXT,
            `stipeNotes` TEXT NOT NULL,
            `annulusState` TEXT NOT NULL,
            `annulusValue` TEXT,
            `volvaState` TEXT NOT NULL,
            `volvaValue` TEXT,
            `veilNotes` TEXT NOT NULL,
            `fleshTexture` TEXT,
            `colorChangeState` TEXT NOT NULL,
            `colorChangeValue` TEXT,
            `exudateState` TEXT NOT NULL,
            `exudateValue` TEXT,
            `contextFleshNotes` TEXT NOT NULL,
            `sporePrintColorKind` TEXT,
            `sporePrintOtherText` TEXT,
            `sporePrintReadOn` TEXT,
            `sporePrintNotes` TEXT NOT NULL,
            `associationKind` TEXT,
            `associationHostSpecies` TEXT,
            `associationOtherText` TEXT,
            `forestType` TEXT,
            `hostHealth` TEXT,
            `hostSubstrateNotes` TEXT NOT NULL,
            PRIMARY KEY(`id`))
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `log_photos` (
            `id` TEXT NOT NULL,
            `entryId` TEXT NOT NULL,
            `relativePath` TEXT NOT NULL,
            PRIMARY KEY(`id`))
            """.trimIndent(),
        )
    }
}

/**
 * Adds `tracks`, `track_points`, and `waypoints` on top of version 4's tables — Phase 1a of the
 * Forager Navigator plan (`docs/navigation/forager-navigator-plan.md`). A real, hand-written migration,
 * not `fallbackToDestructiveMigration()`: recorded tracks and dropped waypoints are irreplaceable
 * field data in exactly the way mushroom-log entries are — see [ForagerDatabase]'s doc comment and
 * [MIGRATION_3_4]'s for the precedent this follows.
 *
 * Column types and nullability here must match [TrackEntity]/[TrackPointEntity]/[WaypointEntity]
 * exactly. `track_points.id` is `INTEGER PRIMARY KEY AUTOINCREMENT`, not `TEXT`, matching
 * [TrackPointEntity]'s doc comment on why that one table departs from this database's usual `UUID`
 * key. The index on `track_points.trackId` uses Room's standard generated name
 * (`index_<table>_<column>`) so Room's own schema validation at app startup recognizes it as the
 * one [TrackPointEntity]'s `@Index` declares, rather than flagging a schema mismatch.
 */
val MIGRATION_4_5: Migration = object : Migration(4, 5) {
    override suspend fun migrate(db: SQLiteConnection) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `tracks` (
            `id` TEXT NOT NULL,
            `name` TEXT,
            `startedAtEpochMillis` INTEGER NOT NULL,
            `endedAtEpochMillis` INTEGER,
            PRIMARY KEY(`id`))
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `track_points` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `trackId` TEXT NOT NULL,
            `lat` REAL NOT NULL,
            `lng` REAL NOT NULL,
            `altitude` REAL,
            `accuracyMeters` REAL,
            `timestampEpochMillis` INTEGER NOT NULL)
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_track_points_trackId` ON `track_points` (`trackId`)",
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `waypoints` (
            `id` TEXT NOT NULL,
            `lat` REAL NOT NULL,
            `lng` REAL NOT NULL,
            `altitude` REAL,
            `name` TEXT NOT NULL,
            `note` TEXT NOT NULL,
            `createdAtEpochMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`))
            """.trimIndent(),
        )
    }
}

/**
 * Adds `offline_regions` on top of version 5's tables — the region index the design doc's
 * "Region management" section calls for (see [OfflineRegionEntity]'s own doc comment for the
 * table's purpose and why its `id` is MapLibre's native region id, not a generated one). A real,
 * hand-written migration, not `fallbackToDestructiveMigration()`, for the same reason
 * [MIGRATION_3_4] and [MIGRATION_4_5] are: a downloaded region is costly to recreate (network,
 * time), so a schema bump must not casually wipe the table that indexes them.
 *
 * `offline_regions` was never wired into [ForagerDatabase]'s entity list before this version —
 * `OfflineRegionEntity`/`OfflineRegionDao` landed in an earlier pass but weren't registered with
 * Room, so this table has never existed in a real install. `isEntryCapture` distinguishes the
 * small, automatic per-log-entry tile captures (added when a log entry is created, see
 * `docs/plans/pr26-rework.md`'s Workstream B) from user-picked regions, so the region-management
 * list can filter them out without a second table — `INTEGER NOT NULL DEFAULT 0` here must match
 * [OfflineRegionEntity.isEntryCapture]'s `@ColumnInfo(defaultValue = "0")` exactly, or Room's
 * schema validation at app startup sees a declared-default mismatch and fails to open the database
 * — this is a runtime failure, not a compile-time one, which is why the two sides are called out
 * together rather than trusted to stay in sync.
 *
 * Also adds `mushroom_log_entries.offlineRegionId` — a nullable reference to the region an entry's
 * capture belongs to (or that it happened to be inside, once that linkage exists) — and its index.
 * **Deliberately not a `@ForeignKey`.** See [MushroomLogEntryEntity.offlineRegionId]'s own doc
 * comment for the full rationale; the short version is that nothing about a log entry may change
 * as a side effect of something happening to a region, and any FK action (`SET_NULL`, `RESTRICT`,
 * cascading delete) would do exactly that.
 */
val MIGRATION_5_6: Migration = object : Migration(5, 6) {
    override suspend fun migrate(db: SQLiteConnection) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `offline_regions` (
            `id` INTEGER NOT NULL,
            `name` TEXT NOT NULL,
            `lat` REAL NOT NULL,
            `lng` REAL NOT NULL,
            `radiusKm` INTEGER NOT NULL,
            `minZoom` REAL NOT NULL,
            `maxZoom` REAL NOT NULL,
            `createdAtEpochMillis` INTEGER NOT NULL,
            `isEntryCapture` INTEGER NOT NULL DEFAULT 0,
            PRIMARY KEY(`id`))
            """.trimIndent(),
        )
        db.execSQL(
            "ALTER TABLE `mushroom_log_entries` ADD COLUMN `offlineRegionId` INTEGER",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_mushroom_log_entries_offlineRegionId` " +
                "ON `mushroom_log_entries` (`offlineRegionId`)",
        )
    }
}

/**
 * Makes `mushroom_log_entries.lat`/`.lng` nullable — Workstream L3
 * (`docs/plans/pr26-rework.md`), so a log entry can exist with no location at all. L4 routes entry
 * creation to the entry page rather than through a location-placement step first, so an entry will
 * routinely start without one; see [com.zynergylabs.forager.app.domain.model.MushroomLogEntry.foundAt]'s own
 * doc comment.
 *
 * SQLite has no `ALTER TABLE ... ALTER COLUMN`, so a `NOT NULL` constraint cannot be dropped in
 * place — this uses the standard SQLite table-rebuild instead: create the new shape under a
 * temporary name, copy every row across by explicit column list (never `SELECT *`, so a future
 * column reorder can't silently misalign the copy), drop the old table, then rename. Every other
 * column, and the [MushroomLogEntryEntity.offlineRegionId] index Workstream A added in
 * [MIGRATION_5_6], must survive this rebuild unchanged — the index is dropped along with the old
 * table (SQLite indices don't survive a table drop) and explicitly recreated on the new one below.
 */
val MIGRATION_6_7: Migration = object : Migration(6, 7) {
    override suspend fun migrate(db: SQLiteConnection) {
        db.execSQL(
            """
            CREATE TABLE `mushroom_log_entries_new` (
            `id` TEXT NOT NULL,
            `lat` REAL,
            `lng` REAL,
            `foundOn` TEXT NOT NULL,
            `entryNotes` TEXT NOT NULL,
            `ownIdentification` TEXT,
            `syncStateKind` TEXT NOT NULL,
            `syncProgress` REAL,
            `syncRemoteObservationId` TEXT,
            `syncUploadedAtEpochMillis` INTEGER,
            `syncFailureReason` TEXT,
            `capShape` TEXT,
            `capSurface` TEXT,
            `capDecorationsState` TEXT NOT NULL,
            `capDecorationsValue` TEXT,
            `capMargin` TEXT,
            `capNotes` TEXT NOT NULL,
            `hymenophoreKind` TEXT,
            `gillAttachment` TEXT,
            `gillSpacing` TEXT,
            `gillEdge` TEXT,
            `hymenophoreNotes` TEXT NOT NULL,
            `stipeKind` TEXT,
            `stipePosition` TEXT,
            `stipeInterior` TEXT,
            `stipeBase` TEXT,
            `stipeNotes` TEXT NOT NULL,
            `annulusState` TEXT NOT NULL,
            `annulusValue` TEXT,
            `volvaState` TEXT NOT NULL,
            `volvaValue` TEXT,
            `veilNotes` TEXT NOT NULL,
            `fleshTexture` TEXT,
            `colorChangeState` TEXT NOT NULL,
            `colorChangeValue` TEXT,
            `exudateState` TEXT NOT NULL,
            `exudateValue` TEXT,
            `contextFleshNotes` TEXT NOT NULL,
            `sporePrintColorKind` TEXT,
            `sporePrintOtherText` TEXT,
            `sporePrintReadOn` TEXT,
            `sporePrintNotes` TEXT NOT NULL,
            `associationKind` TEXT,
            `associationHostSpecies` TEXT,
            `associationOtherText` TEXT,
            `forestType` TEXT,
            `hostHealth` TEXT,
            `hostSubstrateNotes` TEXT NOT NULL,
            `offlineRegionId` INTEGER,
            PRIMARY KEY(`id`))
            """.trimIndent(),
        )
        db.execSQL(
            """
            INSERT INTO `mushroom_log_entries_new` (
            `id`, `lat`, `lng`, `foundOn`, `entryNotes`, `ownIdentification`,
            `syncStateKind`, `syncProgress`, `syncRemoteObservationId`, `syncUploadedAtEpochMillis`, `syncFailureReason`,
            `capShape`, `capSurface`, `capDecorationsState`, `capDecorationsValue`, `capMargin`, `capNotes`,
            `hymenophoreKind`, `gillAttachment`, `gillSpacing`, `gillEdge`, `hymenophoreNotes`,
            `stipeKind`, `stipePosition`, `stipeInterior`, `stipeBase`, `stipeNotes`,
            `annulusState`, `annulusValue`, `volvaState`, `volvaValue`, `veilNotes`,
            `fleshTexture`, `colorChangeState`, `colorChangeValue`, `exudateState`, `exudateValue`, `contextFleshNotes`,
            `sporePrintColorKind`, `sporePrintOtherText`, `sporePrintReadOn`, `sporePrintNotes`,
            `associationKind`, `associationHostSpecies`, `associationOtherText`, `forestType`, `hostHealth`, `hostSubstrateNotes`,
            `offlineRegionId`
            )
            SELECT
            `id`, `lat`, `lng`, `foundOn`, `entryNotes`, `ownIdentification`,
            `syncStateKind`, `syncProgress`, `syncRemoteObservationId`, `syncUploadedAtEpochMillis`, `syncFailureReason`,
            `capShape`, `capSurface`, `capDecorationsState`, `capDecorationsValue`, `capMargin`, `capNotes`,
            `hymenophoreKind`, `gillAttachment`, `gillSpacing`, `gillEdge`, `hymenophoreNotes`,
            `stipeKind`, `stipePosition`, `stipeInterior`, `stipeBase`, `stipeNotes`,
            `annulusState`, `annulusValue`, `volvaState`, `volvaValue`, `veilNotes`,
            `fleshTexture`, `colorChangeState`, `colorChangeValue`, `exudateState`, `exudateValue`, `contextFleshNotes`,
            `sporePrintColorKind`, `sporePrintOtherText`, `sporePrintReadOn`, `sporePrintNotes`,
            `associationKind`, `associationHostSpecies`, `associationOtherText`, `forestType`, `hostHealth`, `hostSubstrateNotes`,
            `offlineRegionId`
            FROM `mushroom_log_entries`
            """.trimIndent(),
        )
        db.execSQL("DROP TABLE `mushroom_log_entries`")
        db.execSQL("ALTER TABLE `mushroom_log_entries_new` RENAME TO `mushroom_log_entries`")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_mushroom_log_entries_offlineRegionId` " +
                "ON `mushroom_log_entries` (`offlineRegionId`)",
        )
    }
}

/**
 * Photo gallery ownership — owner decision, 2026-08-22: "photos live in a gallery in their own
 * right; log entries reference them, they do not own them." Before this migration, `log_photos`
 * carried a required `entryId` column — one row per photo, always exactly one owning entry, gone
 * (both the row and the file) the moment that entry was deleted ([MIGRATION_3_4]'s original shape).
 * That model is why L1 (photo file cleanup on entry delete) made sense at the time it landed — it
 * was the correct behavior for the model that then existed, not a bug this migration is fixing.
 *
 * `log_photos` loses `entryId` and gains `createdAtEpochMillis` (nullable — see
 * [com.zynergylabs.forager.app.domain.model.LogPhoto]'s own doc comment for why a migrated row's creation time
 * is left an honest unknown rather than fabricated). A new join table,
 * [LogEntryPhotoCrossRef]'s `log_entry_photos`, carries the entry↔photo relationship instead —
 * **many-to-many** (owner decision: "the album model," matching how photo apps behave, and
 * avoiding a second migration over the same tables to get there later), not one-to-many. Every
 * pre-existing `log_photos` row's `(id, entryId)` pair is preserved as a `log_entry_photos` row
 * before the old table is dropped, so no existing entry↔photo relationship is lost — only the
 * *ownership* direction inverts, not the data.
 *
 * `log_photos` gets a full SQLite table rebuild (create the new shape, copy by explicit column
 * list, drop the old table, rename) rather than `ALTER TABLE ... DROP COLUMN` — this project's own
 * standing practice already favors the rebuild shape uniformly (L3's `MIGRATION_6_7` used it for a
 * nullability change `DROP COLUMN` couldn't have expressed at all), and `DROP COLUMN` itself needs
 * SQLite 3.35.0+, unverified against every Android SQLite build this app must run on. Every
 * pre-existing entry<->photo relationship is captured into `log_entry_photos` while the old
 * `log_photos` (the only place that relationship was recorded) is still intact, before it's
 * dropped. `mushroom_log_entries` itself is untouched by this migration — only `log_photos` changes
 * shape; `log_entry_photos` is a brand-new table, the same "just `CREATE TABLE`" shape
 * [MIGRATION_5_6]'s `offline_regions` used.
 *
 * **The legacy-fixture problem, third occurrence — recurred, in the opposite direction, and L3's
 * narrowed rule missed it.** L3 narrowed the rule from "any migration that alters an existing
 * entity" to specifically `ALTER TABLE ... ADD COLUMN` against an entity a legacy test fixture
 * already declares (see `docs/audits/2026-08-24-migration-fixture-entity-reuse-pitfall.md`) — this
 * migration contains no `ALTER TABLE ... ADD COLUMN` at all, so that narrowed rule predicted no
 * recurrence. **Checked anyway, not trusted on the rule's say-so — and the check found a real
 * failure the rule didn't predict.** [LogPhotoEntity] no longer declares `entryId` on the shared
 * production class as of this migration, so every legacy fixture that reuses it (`LegacyForagerDatabaseV4`/
 * `V5`/`V6`/`V7`, one per existing migration test plus `LogPhotoMigrationTest`'s own) builds
 * `log_photos` *without* that column — a column a real install at any of those versions always
 * had. This migration's own `SELECT entryId, id FROM log_photos` then fails at runtime with
 * `no such column: entryId` against every one of them. Not a duplicate-column failure (the
 * `ADD COLUMN` shape L3's rule covers) — a *missing*-column failure, the mirror image, caused by a
 * column *leaving* the shared class rather than joining it. Fixed the same way as the original
 * `offlineRegionId` case, just inverted: each legacy fixture restores `log_photos.entryId` with a
 * plain `ALTER TABLE ... ADD COLUMN` (no `DROP INDEX` needed first this time — nothing leaked in to
 * conflict with) before being handed to the real migration chain. `log_entry_photos` needed no such
 * correction: this migration's own `CREATE TABLE IF NOT EXISTS` already tolerates every fixture
 * having built that table too early (via the same `LogEntryPhotoCrossRef` reuse, needed purely so
 * `MushroomLogDao`'s cross-reference methods compile against each fixture's `@Database` at all).
 * The takeaway for the next migration that hits this: narrow rules about *when* the legacy-fixture
 * problem recurs are worth having, but don't skip running the fixtures because a rule says a
 * particular shape of migration shouldn't need it.
 */
val MIGRATION_7_8: Migration = object : Migration(7, 8) {
    override suspend fun migrate(db: SQLiteConnection) {
        db.execSQL(
            """
            CREATE TABLE `log_photos_new` (
            `id` TEXT NOT NULL,
            `relativePath` TEXT NOT NULL,
            `createdAtEpochMillis` INTEGER,
            PRIMARY KEY(`id`))
            """.trimIndent(),
        )
        db.execSQL(
            """
            INSERT INTO `log_photos_new` (`id`, `relativePath`, `createdAtEpochMillis`)
            SELECT `id`, `relativePath`, NULL FROM `log_photos`
            """.trimIndent(),
        )

        // Preserve every existing entry<->photo relationship as a cross-reference row before the
        // old log_photos (the only place that relationship is currently recorded) is dropped.
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `log_entry_photos` (
            `entryId` TEXT NOT NULL,
            `photoId` TEXT NOT NULL,
            PRIMARY KEY(`entryId`, `photoId`))
            """.trimIndent(),
        )
        db.execSQL(
            """
            INSERT INTO `log_entry_photos` (`entryId`, `photoId`)
            SELECT `entryId`, `id` FROM `log_photos`
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_log_entry_photos_photoId` ON `log_entry_photos` (`photoId`)",
        )

        db.execSQL("DROP TABLE `log_photos`")
        db.execSQL("ALTER TABLE `log_photos_new` RENAME TO `log_photos`")
    }
}

/**
 * Persisted drafts — owner decision, 2026-08-22 (Workstream L4b), **corrected 2026-08-25 (L4b-R)**:
 * a draft is a **standalone row**, not the committed entry itself wearing a flag. The first pass
 * shipped a single discriminator column and flipped the *same* row between draft and committed —
 * this migration replaces that with `isDraft` **plus** a nullable [MushroomLogEntryEntity.draftOfEntryId]
 * pointer. A brand-new entry's draft has no parent (`draftOfEntryId = null`) and becomes the
 * committed row in place on Save. A re-edit's draft is a *second* row, `draftOfEntryId` pointing at
 * the untouched committed row, so the committed entry keeps showing its last-saved values in the
 * log for the entire time it's being edited — see [MushroomLogViewModel]'s own doc comment for the
 * full state machine this drives, and the L4b-R dispatch (2026-08-25) for why the single-row shape
 * was rejected on its consequences, not just its merits: it let an interrupted edit overwrite a
 * committed entry in place.
 *
 * Nothing shipped between the first pass and this correction (this migration was never released),
 * so this amends `MIGRATION_8_9`/version 9 directly rather than stacking a 9→10 on top of a version
 * that never existed in the wild. Every pre-existing row is a real, previously-committed entry —
 * none of them were ever a draft under the pre-L4b (autosave-always-commits) model — so every row
 * this migration copies gets `isDraft = 0` and `draftOfEntryId = NULL` explicitly, never left to an
 * implicit default. No committed entry is lost or marked draft by this migration.
 *
 * A full SQLite table rebuild (create the new shape, copy by explicit column list, drop, rename),
 * not `ALTER TABLE ... ADD COLUMN` — this project's standing practice for `mushroom_log_entries`
 * (`MIGRATION_6_7` used it for a nullability change; see that migration's own doc comment for why
 * `ADD COLUMN` alone isn't trusted here even where SQLite would allow it).
 *
 * **The legacy-fixture problem, checked rather than assumed.** [MushroomLogEntryEntity] gains
 * `isDraft`/`draftOfEntryId` here, the same *kind* of change that broke `MIGRATION_5_6` against
 * `LegacyForagerDatabaseV4`/`V5` (see `docs/audits/2026-08-24-migration-fixture-entity-reuse-pitfall.md`)
 * — every `LegacyForagerDatabaseVn` fixture that declares [MushroomLogEntryEntity] (`V4` through
 * `V8`) now bakes in both columns too, at a version that never had them. Unlike the `offlineRegionId`
 * case, this does **not** need the drop-index-then-drop-column treatment: that fix was necessary
 * because `MIGRATION_5_6` uses `ALTER TABLE ... ADD COLUMN`, which fails outright against a column
 * already present. This migration follows the *rebuild* pattern instead — its `INSERT ... SELECT`
 * names an explicit column list that never mentions either leaked column on the source side, so
 * whatever a fixture's table already has is silently ignored, not conflicted with. More concretely:
 * every fixture older than version 7 passes through `MIGRATION_6_7`'s own rebuild (a stricter
 * explicit-column-list `CREATE`) before ever reaching this one, which drops any such leaked columns
 * along the way regardless of this migration; `LegacyForagerDatabaseV7`/`V8` reach this migration
 * directly (only `MIGRATION_7_8`, which never touches `mushroom_log_entries`, sits between V7 and
 * here) but are equally unaffected, for the same "explicit list, ignores extras" reason. Verified by
 * running every `LegacyForagerDatabaseVn` migration test with this migration appended to its chain,
 * not assumed from the reasoning above — see this migration's own test coverage for confirmation
 * none needed the treatment.
 */
val MIGRATION_8_9: Migration = object : Migration(8, 9) {
    override suspend fun migrate(db: SQLiteConnection) {
        db.execSQL(
            """
            CREATE TABLE `mushroom_log_entries_new` (
            `id` TEXT NOT NULL,
            `lat` REAL,
            `lng` REAL,
            `foundOn` TEXT NOT NULL,
            `entryNotes` TEXT NOT NULL,
            `ownIdentification` TEXT,
            `syncStateKind` TEXT NOT NULL,
            `syncProgress` REAL,
            `syncRemoteObservationId` TEXT,
            `syncUploadedAtEpochMillis` INTEGER,
            `syncFailureReason` TEXT,
            `capShape` TEXT,
            `capSurface` TEXT,
            `capDecorationsState` TEXT NOT NULL,
            `capDecorationsValue` TEXT,
            `capMargin` TEXT,
            `capNotes` TEXT NOT NULL,
            `hymenophoreKind` TEXT,
            `gillAttachment` TEXT,
            `gillSpacing` TEXT,
            `gillEdge` TEXT,
            `hymenophoreNotes` TEXT NOT NULL,
            `stipeKind` TEXT,
            `stipePosition` TEXT,
            `stipeInterior` TEXT,
            `stipeBase` TEXT,
            `stipeNotes` TEXT NOT NULL,
            `annulusState` TEXT NOT NULL,
            `annulusValue` TEXT,
            `volvaState` TEXT NOT NULL,
            `volvaValue` TEXT,
            `veilNotes` TEXT NOT NULL,
            `fleshTexture` TEXT,
            `colorChangeState` TEXT NOT NULL,
            `colorChangeValue` TEXT,
            `exudateState` TEXT NOT NULL,
            `exudateValue` TEXT,
            `contextFleshNotes` TEXT NOT NULL,
            `sporePrintColorKind` TEXT,
            `sporePrintOtherText` TEXT,
            `sporePrintReadOn` TEXT,
            `sporePrintNotes` TEXT NOT NULL,
            `associationKind` TEXT,
            `associationHostSpecies` TEXT,
            `associationOtherText` TEXT,
            `forestType` TEXT,
            `hostHealth` TEXT,
            `hostSubstrateNotes` TEXT NOT NULL,
            `offlineRegionId` INTEGER,
            `isDraft` INTEGER NOT NULL,
            `draftOfEntryId` TEXT,
            PRIMARY KEY(`id`))
            """.trimIndent(),
        )
        db.execSQL(
            """
            INSERT INTO `mushroom_log_entries_new` (
            `id`, `lat`, `lng`, `foundOn`, `entryNotes`, `ownIdentification`,
            `syncStateKind`, `syncProgress`, `syncRemoteObservationId`, `syncUploadedAtEpochMillis`, `syncFailureReason`,
            `capShape`, `capSurface`, `capDecorationsState`, `capDecorationsValue`, `capMargin`, `capNotes`,
            `hymenophoreKind`, `gillAttachment`, `gillSpacing`, `gillEdge`, `hymenophoreNotes`,
            `stipeKind`, `stipePosition`, `stipeInterior`, `stipeBase`, `stipeNotes`,
            `annulusState`, `annulusValue`, `volvaState`, `volvaValue`, `veilNotes`,
            `fleshTexture`, `colorChangeState`, `colorChangeValue`, `exudateState`, `exudateValue`, `contextFleshNotes`,
            `sporePrintColorKind`, `sporePrintOtherText`, `sporePrintReadOn`, `sporePrintNotes`,
            `associationKind`, `associationHostSpecies`, `associationOtherText`, `forestType`, `hostHealth`, `hostSubstrateNotes`,
            `offlineRegionId`, `isDraft`, `draftOfEntryId`
            )
            SELECT
            `id`, `lat`, `lng`, `foundOn`, `entryNotes`, `ownIdentification`,
            `syncStateKind`, `syncProgress`, `syncRemoteObservationId`, `syncUploadedAtEpochMillis`, `syncFailureReason`,
            `capShape`, `capSurface`, `capDecorationsState`, `capDecorationsValue`, `capMargin`, `capNotes`,
            `hymenophoreKind`, `gillAttachment`, `gillSpacing`, `gillEdge`, `hymenophoreNotes`,
            `stipeKind`, `stipePosition`, `stipeInterior`, `stipeBase`, `stipeNotes`,
            `annulusState`, `annulusValue`, `volvaState`, `volvaValue`, `veilNotes`,
            `fleshTexture`, `colorChangeState`, `colorChangeValue`, `exudateState`, `exudateValue`, `contextFleshNotes`,
            `sporePrintColorKind`, `sporePrintOtherText`, `sporePrintReadOn`, `sporePrintNotes`,
            `associationKind`, `associationHostSpecies`, `associationOtherText`, `forestType`, `hostHealth`, `hostSubstrateNotes`,
            `offlineRegionId`, 0, NULL
            FROM `mushroom_log_entries`
            """.trimIndent(),
        )
        db.execSQL("DROP TABLE `mushroom_log_entries`")
        db.execSQL("ALTER TABLE `mushroom_log_entries_new` RENAME TO `mushroom_log_entries`")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_mushroom_log_entries_offlineRegionId` " +
                "ON `mushroom_log_entries` (`offlineRegionId`)",
        )
    }
}

/**
 * Journal Stage 2a (derived-trip data layer): indexes supporting a day-scoped lookup on each of the
 * four entities a derived trip gathers — [MushroomLogEntryEntity.foundOn],
 * [TrackEntity.startedAtEpochMillis]/[TrackEntity.endedAtEpochMillis], [WaypointEntity.createdAtEpochMillis],
 * and [OfflineRegionEntity.createdAtEpochMillis]. Owner decision #2 for this dispatch: "indexed
 * queries, not in-memory filtering" — every existing query in this database reads a whole table
 * unconditionally (see [MushroomLogDao]/[TrackDao]/[WaypointDao]/[OfflineRegionDao]'s own doc
 * comments), so this is the first migration whose entire purpose is making a `WHERE` clause cheap
 * rather than adding a table or column.
 *
 * **No `ALTER TABLE`, no table rebuild — pure `CREATE INDEX IF NOT EXISTS`.** Unlike every migration
 * above, this changes no column's shape or nullability, so none of the rebuild machinery
 * [MIGRATION_6_7]/[MIGRATION_7_8]/[MIGRATION_8_9] needed applies here, and none of the
 * `ALTER TABLE ... ADD COLUMN` failure mode [MIGRATION_5_6] hit against a legacy fixture applies
 * either — `CREATE INDEX IF NOT EXISTS` is a genuine no-op against an index that's already there,
 * which is exactly the shape a legacy `LegacyForagerDatabaseVn` fixture produces when it shares
 * these entity classes (now carrying the same `@Index` annotations) at an old declared version: see
 * `DayScopedIndexMigrationTest`'s own `LegacyForagerDatabaseV9` fixture, run through this migration
 * to confirm that directly rather than assumed from this reasoning.
 *
 * Index names match Room's own generated convention (`index_<table>_<column>`) — see [MIGRATION_4_5]'s
 * doc comment for why that matters: Room's schema validation at app startup checks the on-disk index
 * name against what the `@Index` annotation declares, not just that *an* index covers the column.
 */
val MIGRATION_9_10: Migration = object : Migration(9, 10) {
    override suspend fun migrate(db: SQLiteConnection) {
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_mushroom_log_entries_foundOn` " +
                "ON `mushroom_log_entries` (`foundOn`)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_tracks_startedAtEpochMillis` " +
                "ON `tracks` (`startedAtEpochMillis`)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_tracks_endedAtEpochMillis` " +
                "ON `tracks` (`endedAtEpochMillis`)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_waypoints_createdAtEpochMillis` " +
                "ON `waypoints` (`createdAtEpochMillis`)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_offline_regions_createdAtEpochMillis` " +
                "ON `offline_regions` (`createdAtEpochMillis`)",
        )
    }
}

/**
 * Journal Stage 2b: adds `cartography_entries` and its five ref tables ([CartographyEntryEntity],
 * [CartographyEntryTrackRefEntity], [CartographyEntryWaypointRefEntity],
 * [CartographyEntryOfflineRegionRefEntity], [CartographyEntryFindRefEntity],
 * [CartographyEntryPhotoRefEntity]) — a brand-new entity family, not a change to any existing table,
 * per `amendment-2b-entry-definition.md`: a Cartography entry is authored, not derived, and
 * [com.zynergylabs.forager.app.domain.model.MushroomLogEntry] stays untouched.
 *
 * Amended twice after the initial six-table shape, both times in place rather than as a second
 * migration, since nothing built on this one had shipped yet either time (same precedent
 * [MIGRATION_8_9]'s own doc comment sets for amending an unreleased migration directly):
 * - The photo-ref table, per `amendment-2b-optional-writing.md`'s "photo attachment is load-bearing."
 * - `kept: Boolean` on the four trip-report-derived ref tables (track/waypoint/offline-region/find —
 *   not photo, which has no candidate pool to be undecided about), per the Stage 2b follow-up
 *   dispatch's point 2: withholding needed to become a persisted, revisitable decision, not an
 *   in-memory-only default that a reopen couldn't tell apart from "never considered." Row presence
 *   still means "decided one way or the other"; [kept] carries which way.
 *
 * A real, hand-written migration, not `fallbackToDestructiveMigration()` (release path) — a written
 * entry is exactly as irreplaceable as a log entry or a recorded track, the same reasoning
 * [MIGRATION_3_4]/[MIGRATION_4_5] give.
 *
 * **Pure `CREATE TABLE`, no rebuild** — every one of these six tables is new, so there is nothing to
 * copy forward and none of the rebuild machinery [MIGRATION_6_7]/[MIGRATION_7_8]/[MIGRATION_8_9]
 * needed applies here — the same shape [MIGRATION_5_6]'s `offline_regions` table used. **Zero
 * `@ForeignKey` anywhere**, per this database's standing rule (see [MushroomLogEntryEntity.offlineRegionId]'s
 * own doc comment) — every kept-item ref column is a plain, unconstrained, indexed id.
 */
val MIGRATION_10_11: Migration = object : Migration(10, 11) {
    override suspend fun migrate(db: SQLiteConnection) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `cartography_entries` (
            `id` TEXT NOT NULL,
            `date` TEXT NOT NULL,
            `text` TEXT NOT NULL,
            `tags` TEXT NOT NULL,
            `isDraft` INTEGER NOT NULL,
            `updatedAtEpochMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`))
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_cartography_entries_date` ON `cartography_entries` (`date`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_cartography_entries_isDraft` ON `cartography_entries` (`isDraft`)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `cartography_entry_track_refs` (
            `entryId` TEXT NOT NULL,
            `trackId` TEXT NOT NULL,
            `name` TEXT,
            `distanceMeters` REAL NOT NULL,
            `durationMillis` INTEGER NOT NULL,
            `pointCount` INTEGER NOT NULL,
            `kept` INTEGER NOT NULL,
            PRIMARY KEY(`entryId`, `trackId`))
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_cartography_entry_track_refs_trackId` " +
                "ON `cartography_entry_track_refs` (`trackId`)",
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `cartography_entry_waypoint_refs` (
            `entryId` TEXT NOT NULL,
            `waypointId` TEXT NOT NULL,
            `name` TEXT NOT NULL,
            `lat` REAL NOT NULL,
            `lng` REAL NOT NULL,
            `kept` INTEGER NOT NULL,
            PRIMARY KEY(`entryId`, `waypointId`))
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_cartography_entry_waypoint_refs_waypointId` " +
                "ON `cartography_entry_waypoint_refs` (`waypointId`)",
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `cartography_entry_offline_region_refs` (
            `entryId` TEXT NOT NULL,
            `offlineRegionId` INTEGER NOT NULL,
            `name` TEXT NOT NULL,
            `lat` REAL NOT NULL,
            `lng` REAL NOT NULL,
            `radiusKm` INTEGER NOT NULL,
            `kept` INTEGER NOT NULL,
            PRIMARY KEY(`entryId`, `offlineRegionId`))
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_cartography_entry_offline_region_refs_offlineRegionId` " +
                "ON `cartography_entry_offline_region_refs` (`offlineRegionId`)",
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `cartography_entry_find_refs` (
            `entryId` TEXT NOT NULL,
            `findId` TEXT NOT NULL,
            `foundOn` TEXT NOT NULL,
            `ownIdentification` TEXT,
            `hasPhotos` INTEGER NOT NULL,
            `kept` INTEGER NOT NULL,
            PRIMARY KEY(`entryId`, `findId`))
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_cartography_entry_find_refs_findId` " +
                "ON `cartography_entry_find_refs` (`findId`)",
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `cartography_entry_photo_refs` (
            `entryId` TEXT NOT NULL,
            `photoId` TEXT NOT NULL,
            `attachedAtEpochMillis` INTEGER NOT NULL,
            PRIMARY KEY(`entryId`, `photoId`))
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_cartography_entry_photo_refs_photoId` " +
                "ON `cartography_entry_photo_refs` (`photoId`)",
        )
    }
}

/**
 * Adds nullable `latitude`/`longitude` to `log_photos` — the photo-geodata dispatch, and its own
 * amendment's decision 3: camera captures and gallery imports read a coordinate from two different,
 * non-interchangeable sources (device GPS at the shutter vs. EXIF on import, never one substituting
 * for the other), never written into the image file itself — see [LogPhotoEntity]'s own doc comment
 * for the full reasoning. Every existing row gets `NULL` for both, explicitly, not left to an
 * implicit default: no location is knowable for a photo this app persisted before this migration
 * existed, the same "honest unknown, never fabricated" reasoning [MIGRATION_7_8] already applied to
 * `createdAtEpochMillis`.
 *
 * **A full rebuild (`log_photos_new`, explicit column list, drop, rename), not
 * `ALTER TABLE ... ADD COLUMN`** — the same choice [MIGRATION_8_9] made for
 * [com.zynergylabs.forager.app.data.local.MushroomLogEntryEntity], and for the same reason: `LogPhotoEntity` is
 * declared directly (not copied) by several `LegacyForagerDatabaseVn` migration-test fixtures at
 * versions well before this one, so those fixtures' generated `CREATE TABLE` already carries
 * `latitude`/`longitude` the moment [LogPhotoEntity] itself gains them — an `ALTER TABLE ... ADD COLUMN`
 * here would fail outright against a column those fixtures already have. The rebuild's own explicit
 * `INSERT ... SELECT` column list never names either new column on the source side, so it's silently
 * ignored there regardless of what a given fixture's own copy of the table already has — the same
 * "explicit list, ignores extras" property [MIGRATION_8_9]'s own doc comment describes. Verified by
 * running every `LegacyForagerDatabaseVn` migration test with this migration appended to its chain,
 * not assumed from the reasoning above (`docs/audits/2026-08-24-migration-fixture-entity-reuse-pitfall.md`
 * names this exact failure mode).
 */
val MIGRATION_11_12: Migration = object : Migration(11, 12) {
    override suspend fun migrate(db: SQLiteConnection) {
        db.execSQL(
            """
            CREATE TABLE `log_photos_new` (
            `id` TEXT NOT NULL,
            `relativePath` TEXT NOT NULL,
            `createdAtEpochMillis` INTEGER,
            `latitude` REAL,
            `longitude` REAL,
            PRIMARY KEY(`id`))
            """.trimIndent(),
        )
        db.execSQL(
            """
            INSERT INTO `log_photos_new` (`id`, `relativePath`, `createdAtEpochMillis`, `latitude`, `longitude`)
            SELECT `id`, `relativePath`, `createdAtEpochMillis`, NULL, NULL FROM `log_photos`
            """.trimIndent(),
        )
        db.execSQL("DROP TABLE `log_photos`")
        db.execSQL("ALTER TABLE `log_photos_new` RENAME TO `log_photos`")
    }
}

/**
 * Adds nullable `trackId` (indexed) to `waypoints` and nullable `originWaypointId` to `tracks` —
 * HUD-foundations dispatch, Item 3, the navigation HUD's origin-waypoint schema, added now rather
 * than with the HUD because CLAUDE.md requires a relationship to be designed at creation, not
 * retrofitted. See [WaypointEntity.trackId]/[TrackEntity.originWaypointId] and their domain
 * counterparts for what each column means; every existing row gets `NULL` for both — no track
 * recorded before this migration has an origin waypoint, and no waypoint was dropped "while
 * recording" in a sense the schema could record, so `NULL` is the honest value, not a guess.
 *
 * **Two full rebuilds (`_new` table, explicit `INSERT ... SELECT` column list, drop, rename, then
 * the indexes), not `ALTER TABLE ... ADD COLUMN`** — the same choice [MIGRATION_11_12] and
 * [MIGRATION_8_9] made, for the same reason: [TrackEntity] and [WaypointEntity] are declared
 * directly (not copied) by every `LegacyForagerDatabaseVn` migration-test fixture from version 5
 * on, so those fixtures' generated `CREATE TABLE` already carries both new columns the moment the
 * entities gain them — an `ADD COLUMN` here would fail against a column those fixtures already
 * have (`docs/audits/2026-08-24-migration-fixture-entity-reuse-pitfall.md`). The explicit source
 * column lists below never name either new column, so a leaked one is ignored on the source side.
 * The indexes are recreated because `DROP TABLE` takes the old table's indexes with it; their
 * names match what Room generates for the entities' `@Index` declarations, which Room validates on
 * open. `track_points.trackId` is a plain column with no constraint on `tracks`, so rebuilding
 * `tracks` underneath it needs no cascade handling. Verified by running every existing
 * `LegacyForagerDatabaseVn` migration test with this migration appended to its chain, plus
 * `TrackOriginWaypointMigrationTest` from a real version-12 file.
 */
val MIGRATION_12_13: Migration = object : Migration(12, 13) {
    override suspend fun migrate(db: SQLiteConnection) {
        db.execSQL(
            """
            CREATE TABLE `waypoints_new` (
            `id` TEXT NOT NULL,
            `lat` REAL NOT NULL,
            `lng` REAL NOT NULL,
            `altitude` REAL,
            `name` TEXT NOT NULL,
            `note` TEXT NOT NULL,
            `createdAtEpochMillis` INTEGER NOT NULL,
            `trackId` TEXT,
            PRIMARY KEY(`id`))
            """.trimIndent(),
        )
        db.execSQL(
            """
            INSERT INTO `waypoints_new` (`id`, `lat`, `lng`, `altitude`, `name`, `note`, `createdAtEpochMillis`, `trackId`)
            SELECT `id`, `lat`, `lng`, `altitude`, `name`, `note`, `createdAtEpochMillis`, NULL FROM `waypoints`
            """.trimIndent(),
        )
        db.execSQL("DROP TABLE `waypoints`")
        db.execSQL("ALTER TABLE `waypoints_new` RENAME TO `waypoints`")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_waypoints_createdAtEpochMillis` ON `waypoints` (`createdAtEpochMillis`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_waypoints_trackId` ON `waypoints` (`trackId`)")

        db.execSQL(
            """
            CREATE TABLE `tracks_new` (
            `id` TEXT NOT NULL,
            `name` TEXT,
            `startedAtEpochMillis` INTEGER NOT NULL,
            `endedAtEpochMillis` INTEGER,
            `originWaypointId` TEXT,
            PRIMARY KEY(`id`))
            """.trimIndent(),
        )
        db.execSQL(
            """
            INSERT INTO `tracks_new` (`id`, `name`, `startedAtEpochMillis`, `endedAtEpochMillis`, `originWaypointId`)
            SELECT `id`, `name`, `startedAtEpochMillis`, `endedAtEpochMillis`, NULL FROM `tracks`
            """.trimIndent(),
        )
        db.execSQL("DROP TABLE `tracks`")
        db.execSQL("ALTER TABLE `tracks_new` RENAME TO `tracks`")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracks_startedAtEpochMillis` ON `tracks` (`startedAtEpochMillis`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracks_endedAtEpochMillis` ON `tracks` (`endedAtEpochMillis`)")
    }
}

/**
 * Adds nullable `designation` to `waypoints` — navigation HUD stage one: the field that says an
 * auto-created waypoint is a track's origin or end (see
 * [com.zynergylabs.forager.app.domain.model.WaypointDesignation] for why this is a column and not a naming
 * convention). Every existing row gets `NULL`: nothing recorded before this migration was created
 * by the app on the user's behalf, so "ordinary waypoint" is the honest value.
 *
 * A full rebuild rather than `ALTER TABLE ... ADD COLUMN`, for exactly the reason [MIGRATION_12_13]
 * records: [WaypointEntity] is shared by every `LegacyForagerDatabaseVn` fixture, so their generated
 * tables already carry this column, and the explicit source column list below ignores it there.
 * The two indexes are recreated because `DROP TABLE` takes them with it. Verified by running every
 * existing migration test with this appended to its chain, plus `WaypointDesignationMigrationTest`
 * from a real version-13 file.
 */
val MIGRATION_13_14: Migration = object : Migration(13, 14) {
    override suspend fun migrate(db: SQLiteConnection) {
        db.execSQL(
            """
            CREATE TABLE `waypoints_new` (
            `id` TEXT NOT NULL,
            `lat` REAL NOT NULL,
            `lng` REAL NOT NULL,
            `altitude` REAL,
            `name` TEXT NOT NULL,
            `note` TEXT NOT NULL,
            `createdAtEpochMillis` INTEGER NOT NULL,
            `trackId` TEXT,
            `designation` TEXT,
            PRIMARY KEY(`id`))
            """.trimIndent(),
        )
        db.execSQL(
            """
            INSERT INTO `waypoints_new` (`id`, `lat`, `lng`, `altitude`, `name`, `note`, `createdAtEpochMillis`, `trackId`, `designation`)
            SELECT `id`, `lat`, `lng`, `altitude`, `name`, `note`, `createdAtEpochMillis`, `trackId`, NULL FROM `waypoints`
            """.trimIndent(),
        )
        db.execSQL("DROP TABLE `waypoints`")
        db.execSQL("ALTER TABLE `waypoints_new` RENAME TO `waypoints`")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_waypoints_createdAtEpochMillis` ON `waypoints` (`createdAtEpochMillis`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_waypoints_trackId` ON `waypoints` (`trackId`)")
    }
}

/**
 * Adds nullable `speedMetersPerSecond` and `speedAccuracyMetersPerSecond` to `track_points` —
 * return-estimate dispatch, Item 3: the platform's Doppler speed and its accuracy, persisted so
 * the pace can rest on a measurement that does not inherit position error. Authorised by the owner
 * after the instrument walk showed speed populated on 289 of 289 GPS fixes and absent on 55 of 55
 * network fixes on one device (`docs/audits/2026-09-07-fix-log-walk-findings.md`). Every existing
 * row gets `NULL` in both: nothing before this version recorded a speed, and `NULL` is the value
 * the reader ([com.zynergylabs.forager.app.domain.movingPace]) treats as "use point differencing", not as
 * zero. Nullable is not a convenience — see [TrackPointEntity].
 *
 * A full rebuild rather than `ALTER TABLE ... ADD COLUMN`, for the reason [MIGRATION_12_13]
 * records: [TrackPointEntity] is declared directly by every `LegacyForagerDatabaseVn` fixture from
 * version 5 on, so their generated tables already carry both columns and an `ADD COLUMN` would fail
 * against them; the explicit source column list below ignores the leaked columns. `id` is copied
 * so existing rowids survive (`INTEGER PRIMARY KEY AUTOINCREMENT`, as Room declares it, keeps
 * accepting explicit values), and the one index is recreated because `DROP TABLE` takes it. Verified
 * by running every existing migration test with this appended to its chain, plus
 * `TrackPointSpeedMigrationTest` from a real version-14 file.
 */
val MIGRATION_14_15: Migration = object : Migration(14, 15) {
    override suspend fun migrate(db: SQLiteConnection) {
        db.execSQL(
            """
            CREATE TABLE `track_points_new` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `trackId` TEXT NOT NULL,
            `lat` REAL NOT NULL,
            `lng` REAL NOT NULL,
            `altitude` REAL,
            `accuracyMeters` REAL,
            `timestampEpochMillis` INTEGER NOT NULL,
            `speedMetersPerSecond` REAL,
            `speedAccuracyMetersPerSecond` REAL)
            """.trimIndent(),
        )
        db.execSQL(
            """
            INSERT INTO `track_points_new` (`id`, `trackId`, `lat`, `lng`, `altitude`, `accuracyMeters`, `timestampEpochMillis`, `speedMetersPerSecond`, `speedAccuracyMetersPerSecond`)
            SELECT `id`, `trackId`, `lat`, `lng`, `altitude`, `accuracyMeters`, `timestampEpochMillis`, NULL, NULL FROM `track_points`
            """.trimIndent(),
        )
        db.execSQL("DROP TABLE `track_points`")
        db.execSQL("ALTER TABLE `track_points_new` RENAME TO `track_points`")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_track_points_trackId` ON `track_points` (`trackId`)")
    }
}

/**
 * Adds `shownOnMap` to `cartography_entries` — J8, Journal entries on the main map (owner: "Yes, keep
 * them", stored with the entry). Every existing row gets `0`: nothing was shown on the map before
 * this version, so "not shown" is the honest value, and it is written explicitly rather than left to
 * a column default, as [MIGRATION_8_9] writes `isDraft`.
 *
 * A full rebuild rather than `ALTER TABLE ... ADD COLUMN`, for the reason [MIGRATION_12_13] records:
 * [CartographyEntryEntity] is declared directly by the `LegacyForagerDatabaseV12` to `V15` fixtures, so
 * their generated tables already carry the column and an `ADD COLUMN` would fail against them; the
 * explicit source column list below never names it, so a leaked one is ignored. The four ref tables
 * hold `entryId` as a plain column with no constraint on this table, so rebuilding it underneath them
 * needs no cascade handling, and both indexes are recreated because `DROP TABLE` takes them with it.
 * Verified by `SchemaMigrationTest` (15 to 16 against `16.json`, and the chain from 4),
 * `CartographyEntryShownOnMapMigrationTest` from a real version-15 file, and every existing migration
 * test with this appended to its chain.
 */
val MIGRATION_15_16: Migration = object : Migration(15, 16) {
    override suspend fun migrate(db: SQLiteConnection) {
        db.execSQL(
            """
            CREATE TABLE `cartography_entries_new` (
            `id` TEXT NOT NULL,
            `date` TEXT NOT NULL,
            `text` TEXT NOT NULL,
            `tags` TEXT NOT NULL,
            `isDraft` INTEGER NOT NULL,
            `updatedAtEpochMillis` INTEGER NOT NULL,
            `shownOnMap` INTEGER NOT NULL,
            PRIMARY KEY(`id`))
            """.trimIndent(),
        )
        db.execSQL(
            """
            INSERT INTO `cartography_entries_new` (`id`, `date`, `text`, `tags`, `isDraft`, `updatedAtEpochMillis`, `shownOnMap`)
            SELECT `id`, `date`, `text`, `tags`, `isDraft`, `updatedAtEpochMillis`, 0 FROM `cartography_entries`
            """.trimIndent(),
        )
        db.execSQL("DROP TABLE `cartography_entries`")
        db.execSQL("ALTER TABLE `cartography_entries_new` RENAME TO `cartography_entries`")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_cartography_entries_date` ON `cartography_entries` (`date`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_cartography_entries_isDraft` ON `cartography_entries` (`isDraft`)")
    }
}

/**
 * Adds `cartography_entry_track_paths` — F3, a kept track keeps its path (dispatch 2026-09-28-195; owner,
 * 2026-09-29: "Option B" and "All recommended"). A new table, not a column on the ref table: a column would need
 * a rebuild of `cartography_entry_track_refs` (the V12-V15 fixtures declare that entity directly, see
 * [MIGRATION_12_13]), and would be loaded for every entry and rewritten on every draft save.
 *
 * Created empty and **not backfilled**: the table is written when a track is deleted, and no track has ever been
 * deletable, so no entry has a path that needs saving. The SQL is `17.json`'s `createSql` and index, as Room
 * exported them; [SchemaMigrationTest] validates the result against that file. Nothing else is touched, so no
 * existing row is read or rewritten.
 */
val MIGRATION_16_17: Migration = object : Migration(16, 17) {
    override suspend fun migrate(db: SQLiteConnection) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `cartography_entry_track_paths` (
            `entryId` TEXT NOT NULL,
            `trackId` TEXT NOT NULL,
            `path` BLOB NOT NULL,
            PRIMARY KEY(`entryId`, `trackId`))
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_cartography_entry_track_paths_trackId` ON `cartography_entry_track_paths` (`trackId`)")
    }
}

/**
 * Adds `importedAtEpochMillis` (nullable) and `importedWithoutTimes` (`NOT NULL DEFAULT 0`) to `tracks` —
 * plan T16, GPX import (dispatch 2026-09-28-634, the owner's answers in -636). The first says a track came
 * from a GPX file and when (the "Imported" label; kept out of the Journal's derived trips); the second
 * says the file gave it no times ("No times in file"). Every existing row is a recorded walk: `NULL` and
 * `0`, written explicitly in the copy rather than left to the default, as [MIGRATION_15_16] writes
 * `shownOnMap`. Version 18 was checked against every branch on both remotes (none above 17, no
 * `MIGRATION_17_*`) before being claimed.
 *
 * A full rebuild rather than `ALTER TABLE ... ADD COLUMN`, for the reason [MIGRATION_12_13] records:
 * [TrackEntity] is declared directly by every `LegacyForagerDatabaseVn` fixture, so their generated
 * `tracks` tables already carry both columns and an `ADD COLUMN` would fail against them; the explicit
 * source column list below never names either, so a leaked one is ignored. `track_points.trackId` and
 * `waypoints.trackId` are plain columns with no constraint on this table, so rebuilding it needs no
 * cascade handling, and both indexes are recreated because `DROP TABLE` takes them with it. The table's
 * SQL is `18.json`'s `createSql`; [SchemaMigrationTest] validates the result against that file.
 */
val MIGRATION_17_18: Migration = object : Migration(17, 18) {
    override suspend fun migrate(db: SQLiteConnection) {
        db.execSQL(
            """
            CREATE TABLE `tracks_new` (
            `id` TEXT NOT NULL,
            `name` TEXT,
            `startedAtEpochMillis` INTEGER NOT NULL,
            `endedAtEpochMillis` INTEGER,
            `originWaypointId` TEXT,
            `importedAtEpochMillis` INTEGER,
            `importedWithoutTimes` INTEGER NOT NULL DEFAULT 0,
            PRIMARY KEY(`id`))
            """.trimIndent(),
        )
        db.execSQL(
            """
            INSERT INTO `tracks_new` (`id`, `name`, `startedAtEpochMillis`, `endedAtEpochMillis`, `originWaypointId`, `importedAtEpochMillis`, `importedWithoutTimes`)
            SELECT `id`, `name`, `startedAtEpochMillis`, `endedAtEpochMillis`, `originWaypointId`, NULL, 0 FROM `tracks`
            """.trimIndent(),
        )
        db.execSQL("DROP TABLE `tracks`")
        db.execSQL("ALTER TABLE `tracks_new` RENAME TO `tracks`")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracks_startedAtEpochMillis` ON `tracks` (`startedAtEpochMillis`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracks_endedAtEpochMillis` ON `tracks` (`endedAtEpochMillis`)")
    }
}

/**
 * Adds nullable `speciesIconicTaxonName` to `cached_searches` — dispatch 2026-09-28-695, amendment 1 (RECORD
 * -696; the owner, "Save it with the search"). It holds a species row's iNaturalist group, so a species reopened
 * from a recent search keeps its weather guidance (see [CachedSearchEntity.speciesIconicTaxonName]).
 *
 * **Not backfilled.** Every existing row is copied with `NULL`, written explicitly in the copy as
 * [MIGRATION_17_18] writes its new columns: nothing stored says which group an old species row belongs to, and
 * guessing one would show a pattern the user never had. Such a row shows no guidance until the species is
 * searched by name again.
 *
 * A full rebuild rather than the `ALTER TABLE ... ADD COLUMN` the amendment named, for the reason
 * [MIGRATION_12_13] records: [CachedSearchEntity] is declared directly by every `LegacyForagerDatabaseVn`
 * fixture, so their generated `cached_searches` tables already carry this column and an `ADD COLUMN` would fail
 * against them with a duplicate column; the explicit source column list below never names it, so a leaked one is
 * ignored. The table has no index. Its SQL is `19.json`'s `createSql`; [SchemaMigrationTest] validates the result
 * against that file.
 */
val MIGRATION_18_19: Migration = object : Migration(18, 19) {
    override suspend fun migrate(db: SQLiteConnection) {
        db.execSQL(
            """
            CREATE TABLE `cached_searches_new` (
            `key` TEXT NOT NULL,
            `lat` REAL NOT NULL,
            `lng` REAL NOT NULL,
            `radiusKm` INTEGER NOT NULL,
            `month` INTEGER NOT NULL,
            `filterLabel` TEXT NOT NULL,
            `filterIconicTaxonName` TEXT,
            `filterTaxonId` INTEGER,
            `filterExcludedTaxonId` INTEGER,
            `speciesIconicTaxonName` TEXT,
            `entriesJson` TEXT NOT NULL,
            `fetchedAtEpochMillis` INTEGER NOT NULL,
            `lastAccessedAtEpochMillis` INTEGER NOT NULL,
            PRIMARY KEY(`key`))
            """.trimIndent(),
        )
        db.execSQL(
            """
            INSERT INTO `cached_searches_new` (`key`, `lat`, `lng`, `radiusKm`, `month`, `filterLabel`, `filterIconicTaxonName`, `filterTaxonId`, `filterExcludedTaxonId`, `speciesIconicTaxonName`, `entriesJson`, `fetchedAtEpochMillis`, `lastAccessedAtEpochMillis`)
            SELECT `key`, `lat`, `lng`, `radiusKm`, `month`, `filterLabel`, `filterIconicTaxonName`, `filterTaxonId`, `filterExcludedTaxonId`, NULL, `entriesJson`, `fetchedAtEpochMillis`, `lastAccessedAtEpochMillis` FROM `cached_searches`
            """.trimIndent(),
        )
        db.execSQL("DROP TABLE `cached_searches`")
        db.execSQL("ALTER TABLE `cached_searches_new` RENAME TO `cached_searches`")
    }
}

/**
 * Version 19 to 20: nullable `foundAtEpochMillis` on `mushroom_log_entries`, when a find was found (data part D, dispatch
 * 2026-09-28-697 Amendment 4, RECORD -703; the owner: "Option 1, but keep it blank instead of showing "Unnamed find""). Written
 * when a find is created ([com.zynergylabs.forager.app.domain.CreateMushroomLogEntryUseCase]) and read by the find's title
 * (`ui/log/FindTitles.kt`). Every existing row gets `NULL`: no time of day is known for it, and the title then falls back to the
 * find's earliest photo of the day, else nothing.
 *
 * A full rebuild rather than `ALTER TABLE ... ADD COLUMN`, for the reason [MIGRATION_12_13] records and 17 to 18 and 18 to 19
 * followed: [MushroomLogEntryEntity] is declared directly by the `LegacyForagerDatabaseVn` fixtures, so their generated tables
 * already carry this column and an `ADD COLUMN` would fail on them; the explicit source column list below ignores it there. The
 * two indexes are recreated because `DROP TABLE` takes them with it. No `@ForeignKey` points at this table (this database
 * declares none), so nothing else is touched. Version 20 was checked against every branch on the remote (only
 * `guidance-text`, at 19, above `main`'s 18; no `MIGRATION_19_*` anywhere) on 2026-10-08 before being claimed; re-check at build.
 */
val MIGRATION_19_20: Migration = object : Migration(19, 20) {
    override suspend fun migrate(db: SQLiteConnection) {
        db.execSQL(
            """
            CREATE TABLE `mushroom_log_entries_new` (
            `id` TEXT NOT NULL,
            `lat` REAL,
            `lng` REAL,
            `foundOn` TEXT NOT NULL,
            `entryNotes` TEXT NOT NULL,
            `ownIdentification` TEXT,
            `syncStateKind` TEXT NOT NULL,
            `syncProgress` REAL,
            `syncRemoteObservationId` TEXT,
            `syncUploadedAtEpochMillis` INTEGER,
            `syncFailureReason` TEXT,
            `capShape` TEXT,
            `capSurface` TEXT,
            `capDecorationsState` TEXT NOT NULL,
            `capDecorationsValue` TEXT,
            `capMargin` TEXT,
            `capNotes` TEXT NOT NULL,
            `hymenophoreKind` TEXT,
            `gillAttachment` TEXT,
            `gillSpacing` TEXT,
            `gillEdge` TEXT,
            `hymenophoreNotes` TEXT NOT NULL,
            `stipeKind` TEXT,
            `stipePosition` TEXT,
            `stipeInterior` TEXT,
            `stipeBase` TEXT,
            `stipeNotes` TEXT NOT NULL,
            `annulusState` TEXT NOT NULL,
            `annulusValue` TEXT,
            `volvaState` TEXT NOT NULL,
            `volvaValue` TEXT,
            `veilNotes` TEXT NOT NULL,
            `fleshTexture` TEXT,
            `colorChangeState` TEXT NOT NULL,
            `colorChangeValue` TEXT,
            `exudateState` TEXT NOT NULL,
            `exudateValue` TEXT,
            `contextFleshNotes` TEXT NOT NULL,
            `sporePrintColorKind` TEXT,
            `sporePrintOtherText` TEXT,
            `sporePrintReadOn` TEXT,
            `sporePrintNotes` TEXT NOT NULL,
            `associationKind` TEXT,
            `associationHostSpecies` TEXT,
            `associationOtherText` TEXT,
            `forestType` TEXT,
            `hostHealth` TEXT,
            `hostSubstrateNotes` TEXT NOT NULL,
            `offlineRegionId` INTEGER,
            `isDraft` INTEGER NOT NULL,
            `draftOfEntryId` TEXT,
            `foundAtEpochMillis` INTEGER,
            PRIMARY KEY(`id`))
            """.trimIndent(),
        )
        db.execSQL(
            """
            INSERT INTO `mushroom_log_entries_new` (`id`, `lat`, `lng`, `foundOn`, `entryNotes`, `ownIdentification`, `syncStateKind`, `syncProgress`, `syncRemoteObservationId`, `syncUploadedAtEpochMillis`, `syncFailureReason`, `capShape`, `capSurface`, `capDecorationsState`, `capDecorationsValue`, `capMargin`, `capNotes`, `hymenophoreKind`, `gillAttachment`, `gillSpacing`, `gillEdge`, `hymenophoreNotes`, `stipeKind`, `stipePosition`, `stipeInterior`, `stipeBase`, `stipeNotes`, `annulusState`, `annulusValue`, `volvaState`, `volvaValue`, `veilNotes`, `fleshTexture`, `colorChangeState`, `colorChangeValue`, `exudateState`, `exudateValue`, `contextFleshNotes`, `sporePrintColorKind`, `sporePrintOtherText`, `sporePrintReadOn`, `sporePrintNotes`, `associationKind`, `associationHostSpecies`, `associationOtherText`, `forestType`, `hostHealth`, `hostSubstrateNotes`, `offlineRegionId`, `isDraft`, `draftOfEntryId`, `foundAtEpochMillis`)
            SELECT `id`, `lat`, `lng`, `foundOn`, `entryNotes`, `ownIdentification`, `syncStateKind`, `syncProgress`, `syncRemoteObservationId`, `syncUploadedAtEpochMillis`, `syncFailureReason`, `capShape`, `capSurface`, `capDecorationsState`, `capDecorationsValue`, `capMargin`, `capNotes`, `hymenophoreKind`, `gillAttachment`, `gillSpacing`, `gillEdge`, `hymenophoreNotes`, `stipeKind`, `stipePosition`, `stipeInterior`, `stipeBase`, `stipeNotes`, `annulusState`, `annulusValue`, `volvaState`, `volvaValue`, `veilNotes`, `fleshTexture`, `colorChangeState`, `colorChangeValue`, `exudateState`, `exudateValue`, `contextFleshNotes`, `sporePrintColorKind`, `sporePrintOtherText`, `sporePrintReadOn`, `sporePrintNotes`, `associationKind`, `associationHostSpecies`, `associationOtherText`, `forestType`, `hostHealth`, `hostSubstrateNotes`, `offlineRegionId`, `isDraft`, `draftOfEntryId`, NULL FROM `mushroom_log_entries`
            """.trimIndent(),
        )
        db.execSQL("DROP TABLE `mushroom_log_entries`")
        db.execSQL("ALTER TABLE `mushroom_log_entries_new` RENAME TO `mushroom_log_entries`")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_mushroom_log_entries_offlineRegionId` ON `mushroom_log_entries` (`offlineRegionId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_mushroom_log_entries_foundOn` ON `mushroom_log_entries` (`foundOn`)")
    }
}

/**
 * Adds nullable `pressureHpa` to `track_points` — the barometer (RECORD -864, the owner: "Use the barometer
 * (Recommended)"; RECORD -867, the planner's call: "a raw pressureHpa column on track_points via MIGRATION_20_21").
 * The pressure the phone's barometer read when each point was made, in hPa, raw, so the height rule
 * (`com.zynergylabs.forager.app.domain.trackHeights`, its one reader) can change later without touching stored data.
 * Every existing row gets `NULL`: nothing before this version read a barometer, and a walk with no pressure reads
 * smoothed GPS height. GPS `altitude` is not touched, so a GPX export is unchanged.
 *
 * A full rebuild rather than `ALTER TABLE ... ADD COLUMN`, for the reason [MIGRATION_14_15] records: [TrackPointEntity]
 * is declared directly by every `LegacyForagerDatabaseVn` fixture from version 5 on, so their generated tables already
 * carry the column and an `ADD COLUMN` would fail against them; the explicit source column list below ignores it.
 * `id` is copied so rowids survive, and the one index is recreated because `DROP TABLE` takes it. Version 21 was
 * checked unclaimed on every remote branch at step 0 (2026-10-11, `git log --remotes -S "version = 21,"`) and again
 * when this was built; re-check before merge (RECORD -867).
 */
val MIGRATION_20_21: Migration = object : Migration(20, 21) {
    override suspend fun migrate(db: SQLiteConnection) {
        db.execSQL(
            """
            CREATE TABLE `track_points_new` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `trackId` TEXT NOT NULL,
            `lat` REAL NOT NULL,
            `lng` REAL NOT NULL,
            `altitude` REAL,
            `accuracyMeters` REAL,
            `timestampEpochMillis` INTEGER NOT NULL,
            `speedMetersPerSecond` REAL,
            `speedAccuracyMetersPerSecond` REAL,
            `pressureHpa` REAL)
            """.trimIndent(),
        )
        db.execSQL(
            """
            INSERT INTO `track_points_new` (`id`, `trackId`, `lat`, `lng`, `altitude`, `accuracyMeters`, `timestampEpochMillis`, `speedMetersPerSecond`, `speedAccuracyMetersPerSecond`, `pressureHpa`)
            SELECT `id`, `trackId`, `lat`, `lng`, `altitude`, `accuracyMeters`, `timestampEpochMillis`, `speedMetersPerSecond`, `speedAccuracyMetersPerSecond`, NULL FROM `track_points`
            """.trimIndent(),
        )
        db.execSQL("DROP TABLE `track_points`")
        db.execSQL("ALTER TABLE `track_points_new` RENAME TO `track_points`")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_track_points_trackId` ON `track_points` (`trackId`)")
    }
}

/**
 * Adds nullable `rawRelativePath` to `log_photos` — RAW pipeline stage 2 (dispatch 2026-10-15-01, Amendment 1 item 6: "the
 * nullable `log_photos` column, version 22, `MIGRATION_21_22`"). A RAW shot's DNG, beside its JPG under `photos/`; the JPG
 * stays in `relativePath` and is what every screen shows (RECORD -1004). Its readers land with it (CLAUDE.md): export
 * (`LogPhoto.exportRelativePath`), backup and restore (`RoomJournalBackup`) and delete (`FilePhotoStore.delete`). Every
 * existing row gets `NULL`: nothing before this version saved a DNG.
 *
 * A full rebuild rather than `ALTER TABLE ... ADD COLUMN`, for the reason [MIGRATION_11_12] records: [LogPhotoEntity] is
 * declared directly by `LegacyForagerDatabaseVn` fixtures, so their generated tables already carry the column and an
 * `ADD COLUMN` would fail against them; the explicit source column list below ignores it. Version 22 was checked unclaimed
 * on every remote branch (2026-10-15); re-check before merge.
 */
val MIGRATION_21_22: Migration = object : Migration(21, 22) {
    override suspend fun migrate(db: SQLiteConnection) {
        db.execSQL(
            """
            CREATE TABLE `log_photos_new` (
            `id` TEXT NOT NULL,
            `relativePath` TEXT NOT NULL,
            `createdAtEpochMillis` INTEGER,
            `latitude` REAL,
            `longitude` REAL,
            `rawRelativePath` TEXT,
            PRIMARY KEY(`id`))
            """.trimIndent(),
        )
        db.execSQL(
            """
            INSERT INTO `log_photos_new` (`id`, `relativePath`, `createdAtEpochMillis`, `latitude`, `longitude`, `rawRelativePath`)
            SELECT `id`, `relativePath`, `createdAtEpochMillis`, `latitude`, `longitude`, NULL FROM `log_photos`
            """.trimIndent(),
        )
        db.execSQL("DROP TABLE `log_photos`")
        db.execSQL("ALTER TABLE `log_photos_new` RENAME TO `log_photos`")
    }
}
