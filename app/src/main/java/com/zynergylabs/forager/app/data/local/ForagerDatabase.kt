package com.zynergylabs.forager.app.data.local

import android.content.Context
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.zynergylabs.forager.app.BuildConfig

/**
 * The app's only local database, holding planned trips, the offline search cache, and the
 * mushroom log.
 *
 * [version] 2 adds `planned_trips.name` (see [PlannedTripEntity.name]) — the first real schema
 * change this database has had. The judgment call it raises — write a real [androidx.room3.migration.Migration]
 * to keep any version-1 rows already on a device, or fall back to
 * [androidx.room3.RoomDatabase.Builder.fallbackToDestructiveMigration] and drop them — was put to
 * the user rather than decided silently, per CLAUDE.md. Their answer: the only version-1 data in
 * the wild is their own on-device testing, not anything worth preserving, so
 * `fallbackToDestructiveMigration()` is used here instead of a hand-written migration — simpler,
 * and with no subtle migration-SQL bug to get wrong for data nobody needs kept.
 *
 * [version] 3 adds `cached_searches` ([CachedSearchEntity]). Unlike the version-2 bump this one was
 * **not** put to the user, and the difference is what the data is rather than who decided: a
 * planned trip is something the user created and cannot get back, whereas every row in
 * `cached_searches` is a copy of an answer iNaturalist will give again. Losing the cache on a
 * schema change costs one repopulating search and nothing else, so the destructive fallback is not
 * a trade-off worth anyone's time to weigh.
 *
 * [version] 4 adds `mushroom_log_entries`/`log_photos` ([MushroomLogEntryEntity], [LogPhotoEntity])
 * via a real [MIGRATION_3_4] — **not** `fallbackToDestructiveMigration()`. Field notes are neither
 * disposable (like the search cache) nor trivially re-creatable (like a handful of test planned
 * trips): losing a season of them would be entirely this app's fault, so this is the first bump
 * this database ships an actual hand-written migration for, added to [create] below alongside the
 * unchanged destructive fallback that still covers any device on version 1 or 2.
 *
 * `exportSchema` is `true` as of this bump, reversing the reasoning the version-1/2 comment above
 * gave for `false`: that reasoning ("a destructive fallback never reads a prior version") stops
 * applying the moment any migration on this database actually does — [MIGRATION_3_4] does, and a
 * later migration will need this version's schema history to migrate from. The schema JSON lands
 * under `app/schemas/` (see `room.schemaLocation` in `app/build.gradle.kts`); only version 4 onward
 * is exported, since versions 1-3 were never captured while `exportSchema` was `false`.
 *
 * [version] 5 adds `tracks`, `track_points`, and `waypoints` ([TrackEntity], [TrackPointEntity],
 * [WaypointEntity]) via a real [MIGRATION_4_5], for the same reason [MIGRATION_3_4] exists: a
 * recorded track or a dropped waypoint is irreplaceable field data, not something a destructive
 * fallback may drop.
 *
 * [version] 6 adds `offline_regions` ([OfflineRegionEntity]) and
 * [MushroomLogEntryEntity.offlineRegionId] via a real [MIGRATION_5_6] — same reasoning as
 * [MIGRATION_4_5]: a downloaded region is costly to recreate, not something to drop on a schema
 * bump. [OfflineRegionEntity] and [OfflineRegionDao] were added to this codebase before this
 * version but never registered here, so `offline_regions` has never existed in a real install
 * until this bump.
 *
 * [version] 7 makes `mushroom_log_entries.lat`/`.lng` nullable via a real [MIGRATION_6_7] —
 * Workstream L3 (`docs/plans/pr26-rework.md`): a log entry must be able to exist with no
 * location, since L4 routes entry creation to the entry page rather than through a
 * location-placement step first. Existing entries and their coordinates are not something a
 * schema bump may drop, same reasoning as every hand-written migration above.
 *
 * [version] 8 inverts photo ownership via a real [MIGRATION_7_8] — owner decision, 2026-08-22:
 * "photos live in a gallery in their own right; log entries reference them, they do not own them."
 * `log_photos` loses its required `entryId` and gains [LogPhotoEntity.createdAtEpochMillis]; a new
 * [LogEntryPhotoCrossRef] table (`log_entry_photos`) carries the entry↔photo relationship,
 * many-to-many rather than one-to-many (owner decision: "the album model"). Every existing
 * relationship is preserved as a cross-reference row before the old column is gone, same
 * no-data-loss reasoning as every hand-written migration above.
 *
 * [version] 9 adds [MushroomLogEntryEntity.isDraft]/[MushroomLogEntryEntity.draftOfEntryId] via a
 * real [MIGRATION_8_9] — Workstream L4b, owner decision, 2026-08-22: persisted drafts, **corrected
 * 2026-08-25 (L4b-R)**: a draft is a standalone row with a nullable pointer to the entry it drafts,
 * not the committed entry itself wearing a flag — see [MIGRATION_8_9]'s own doc comment for the full
 * reasoning, including why the single-row shape was rejected and why this codebase's legacy-fixture
 * pitfall (see `docs/audits/2026-08-24-migration-fixture-entity-reuse-pitfall.md`) does not recur
 * here. Nothing shipped between the two passes, so this amends `MIGRATION_8_9` in place rather than
 * stacking a 9→10 on a version that was never released. Every pre-existing row is a real,
 * previously-committed entry, never a draft under the pre-L4b model, so this migration marks every
 * one of them `isDraft = 0`/`draftOfEntryId = NULL` explicitly.
 *
 * [version] 10 adds indexes on [MushroomLogEntryEntity.foundOn], [TrackEntity.startedAtEpochMillis]/
 * [TrackEntity.endedAtEpochMillis], [WaypointEntity.createdAtEpochMillis], and
 * [OfflineRegionEntity.createdAtEpochMillis] via a real [MIGRATION_9_10] — Journal Stage 2a dispatch,
 * owner decision #2: "indexed queries, not in-memory filtering" for the derived-trip day-scoped
 * reads this bump exists to support. A real migration, not `fallbackToDestructiveMigration()`,
 * despite that same dispatch explicitly permitting a destructive one ("there are no users and no
 * existing installs... a destructive migration is acceptable") — adding an index is `CREATE INDEX IF
 * NOT EXISTS`, strictly simpler and strictly safer than reasoning about what a destructive fallback
 * would need to preserve, and it keeps this database's own established pattern (every bump since
 * version 4 ships a real migration) unbroken rather than carving out an exception for the one bump
 * where an exception happened to be offered.
 *
 * [version] 11 adds `cartography_entries` and its four kept-item ref tables ([CartographyEntryEntity],
 * [CartographyEntryTrackRefEntity], [CartographyEntryWaypointRefEntity],
 * [CartographyEntryOfflineRegionRefEntity], [CartographyEntryFindRefEntity]) via a real
 * [MIGRATION_10_11] — Journal Stage 2b, `amendment-2b-entry-definition.md`: the Cartography entry, a
 * new authored entity distinct from [MushroomLogEntryEntity]. A written entry is irreplaceable field
 * data, the same reasoning behind every hand-written migration above.
 *
 * [version] 12 adds nullable `latitude`/`longitude` to `log_photos` via a real [MIGRATION_11_12] —
 * the photo-geodata dispatch: camera-capture GPS and import EXIF, never interchangeable, never
 * required. See [LogPhotoEntity]'s own doc comment for the columns and [MIGRATION_11_12]'s own for
 * why this rebuilds the table rather than `ALTER TABLE ... ADD COLUMN`.
 *
 * [version] 13 adds nullable `trackId` (indexed) to `waypoints` and nullable `originWaypointId` to
 * `tracks` via a real [MIGRATION_12_13] — the HUD-foundations dispatch's origin-waypoint schema,
 * owner decisions on both columns' meaning and on nulling the link when a track is deleted. See
 * [WaypointEntity]/[TrackEntity] for the columns and [MIGRATION_12_13]'s own doc comment for why
 * this too is a rebuild. Version 13 was checked against every branch on `origin` before being
 * claimed (the highest elsewhere was 10) — CLAUDE.md's schema-version collision rule.
 *
 * [version] 14 adds nullable `designation` to `waypoints` via a real [MIGRATION_13_14] —
 * navigation HUD stage one's origin/end field (see
 * [com.zynergylabs.forager.app.domain.model.WaypointDesignation] for why it is a field, not a name). Version
 * 14 was checked against every branch on `origin` (none above 13) before being claimed.
 *
 * [version] 15 adds nullable `speedMetersPerSecond`/`speedAccuracyMetersPerSecond` to
 * `track_points` via a real [MIGRATION_14_15] — the return-estimate dispatch's Doppler speed
 * columns, authorised after the instrument walk (see [TrackPointEntity] and
 * [com.zynergylabs.forager.app.domain.model.TrackPoint] for the `null` rule and the reader). Version 15 was
 * checked against every branch on `origin` (none above 14) before being claimed.
 *
 * [version] 16 adds `shownOnMap` to `cartography_entries` via a real [MIGRATION_15_16] — J8, Journal
 * entries on the main map (owner: "Yes, keep them"): whether a saved entry's kept records are
 * highlighted on the Maps tab, stored with the entry because it belongs to one (CLAUDE.md, Room for
 * data that relates). Every existing entry gets `false`. A rebuild, like 12 to 13 and 14 to 15,
 * because the legacy fixtures declare [CartographyEntryEntity] directly. Version 16 was checked
 * against every branch on both remotes (none above 15, no `MIGRATION_15_*`) before being claimed,
 * and again at the final push.
 *
 * [version] 18 adds `importedAtEpochMillis` and `importedWithoutTimes` to `tracks` via a real
 * [MIGRATION_17_18] — plan T16, GPX import (the owner's answers in RECORD -636). A rebuild, like 12 to 13,
 * because the legacy fixtures declare [TrackEntity] directly. Version 18 was checked against every branch
 * on both remotes (none above 17, no `MIGRATION_17_*`) on 2026-10-07 before being claimed.
 *
 * [version] 19 adds nullable `speciesIconicTaxonName` to `cached_searches` via a real [MIGRATION_18_19] —
 * dispatch 2026-09-28-695, amendment 1 (RECORD -696; the owner, "Save it with the search"): a species
 * reopened from a recent search keeps its group, and so its weather guidance. Old rows stay null. A
 * rebuild, like 17 to 18, because the legacy fixtures declare [CachedSearchEntity] directly. Version 19
 * was checked by the planner against every open branch (back-by and small-fixes at 18) and against
 * `origin/main` (at 18, `b71c1569`) on 2026-10-08 before being claimed; re-check at build time.
 *
 * [version] 20 adds nullable `foundAtEpochMillis` to `mushroom_log_entries` via a real [MIGRATION_19_20] — data part D,
 * dispatch 2026-09-28-697 Amendment 4 (RECORD -703; the owner, "Option 1, but keep it blank instead of showing "Unnamed
 * find""): when a find was found, written at creation and read by its title. Old rows stay null. A rebuild, like 18 to 19,
 * because the legacy fixtures declare [MushroomLogEntryEntity] directly. Built on guidance-text's 18 to 19 (merged into
 * search-order before it reached main, as the planner directed). Version 20 was checked against every branch on the remote
 * (none above 19, no `MIGRATION_19_*`) on 2026-10-08 before being claimed; re-check at build time. `20.json`'s identity hash was
 * computed by hand with Room 2.8.5's own rule (reproducing 18's and 19's exactly); the build's own export must match it.
 *
 * [version] 21 adds nullable `pressureHpa` to `track_points` via a real [MIGRATION_20_21] — the barometer (RECORD -864,
 * -867): the raw hPa each point was made at, read by `domain.trackHeights` for Climb and the height chart. Old rows stay
 * null and read smoothed GPS height. A rebuild, like 14 to 15, because the legacy fixtures declare [TrackPointEntity]
 * directly. Version 21 was checked unclaimed on every remote branch on 2026-10-11 (`git log --remotes -S "version = 21,"`
 * finds nothing); re-check before merge. `21.json`'s identity hash was computed by hand with Room 2.8.4's rule, read from
 * the compiler jar with `javap` (`SchemaIdentityKey`, and the id keys of `Entity`, `Property`, `PrimaryKey` and `Index`),
 * after the same script reproduced the hashes of 15.json, 18.json, 19.json and 20.json exactly. (The note above says
 * 2.8.5; the version catalog pins Room at 2.8.4, and the rule is the jar's.)
 *
 * [version] 22 adds nullable `rawRelativePath` to `log_photos` via a real [MIGRATION_21_22] — RAW pipeline stage 2
 * (dispatch 2026-10-15-01, Amendment 1 item 6): a RAW shot's DNG beside its JPG, read by export, backup, restore and
 * delete. Old rows stay null: every photo before it is a JPG or an import. A rebuild, like 11 to 12, because the legacy
 * fixtures declare [LogPhotoEntity] directly. Version 22 was checked unclaimed on every remote branch on 2026-10-15
 * (`git log --remotes -S "version = 22,"` and `-S "Migration(21, 22)"` find nothing; the only mention of
 * `MIGRATION_21_22` is the dispatch's own draft, `eb6b5ae4`, a records commit); re-check before merge. `22.json` was made
 * from `21.json` with the one column added, and its identity hash computed by hand with the same Room 2.8.4 rule, by a
 * script that first reproduced 19.json's, 20.json's and 21.json's hashes exactly.
 *
 * [version] 23 lets a planned trip carry a route and makes its date optional, via a real [MIGRATION_22_23] (its own file,
 * `MigrationRouteTrips.kt`) — route plotting step 1 (dispatch 2026-10-30-02, RECORD -1826, -1827): `planned_trips` is
 * rebuilt with `date` nullable, and `planned_trip_route_stops` and `planned_trip_route_legs` are added, read by
 * `RoomPlannedTripRepository` through [PlannedTripRouteDao] and by backup and restore. Version 23 was checked unclaimed on
 * every remote ref on 2026-10-30. `23.json` is Room's own export from a CI build of this change, not written by hand.
 *
 * [version] 24 adds `linkedWaypointId` and `linkedTripId` (each indexed, nullable) to `planned_trip_route_stops` via a real
 * [MIGRATION_23_24] (in `MigrationRouteTrips.kt`) — dispatch 2026-11-06-05, Amendment 2: a route's stop keeps a soft link to the
 * waypoint or trip it came from, read by `RoomPlannedTripRepository` for the route card's Navigate. Checked unclaimed on every
 * remote ref on 2026-11-07. `24.json` is Room's own export from a CI build of this change.
 *
 * ## Destructive fallback, debug-only (corrected 2026-08-27, ahead of beta)
 *
 * [create] used to chain `fallbackToDestructiveMigration(true)` unconditionally, "harmless" only
 * because the migration chain above covers every version this database has ever shipped and
 * nothing has been distributed. That framing stops holding the moment a real device exists: the
 * fallback doesn't just cover *old* installs missing a migration, it silently wipes the database
 * for *any future* version jump nobody wrote a migration for — a schema change lands, someone
 * forgets to register the migration, every test passes because the fixtures register everything,
 * and the first person to find out is a beta user whose journal is gone. That inverts this
 * project's own standing preference for a loud failure over a quiet one, and beta is exactly when
 * a quiet one starts costing real data.
 *
 * The fallback now applies only to debug builds ([BuildConfig.DEBUG]). Release builds get none: a
 * missing migration path throws instead of wiping the database, the same way any other unhandled
 * error would. Kept for debug because alpha-cycle schema experiments are routine here and a
 * crash-and-reinstall loop on every one of them is friction with no safety value on a device that,
 * by policy, holds no real data yet. **Do not "fix" this asymmetry by making the two build types
 * match** — it's the point, not an oversight.
 */
@Database(
    entities = [
        PlannedTripEntity::class,
        CachedSearchEntity::class,
        MushroomLogEntryEntity::class,
        LogPhotoEntity::class,
        LogEntryPhotoCrossRef::class,
        TrackEntity::class,
        TrackPointEntity::class,
        WaypointEntity::class,
        OfflineRegionEntity::class,
        CartographyEntryEntity::class,
        CartographyEntryTrackRefEntity::class,
        CartographyEntryWaypointRefEntity::class,
        CartographyEntryOfflineRegionRefEntity::class,
        CartographyEntryFindRefEntity::class,
        CartographyEntryPhotoRefEntity::class,
        CartographyEntryTrackPathEntity::class,
        PlannedTripRouteStopEntity::class,
        PlannedTripRouteLegEntity::class,
    ],
    version = 24,
    exportSchema = true,
)
abstract class ForagerDatabase : RoomDatabase() {
    abstract fun plannedTripDao(): PlannedTripDao

    abstract fun plannedTripRouteDao(): PlannedTripRouteDao

    abstract fun cachedSearchDao(): CachedSearchDao

    abstract fun mushroomLogDao(): MushroomLogDao

    abstract fun trackDao(): TrackDao

    abstract fun waypointDao(): WaypointDao

    abstract fun offlineRegionDao(): OfflineRegionDao

    abstract fun cartographyEntryDao(): CartographyEntryDao

    companion object {
        // The driver (Room 3, dispatch 2026-12-03-01): AndroidSQLiteDriver, the platform's own SQLite, the one Room 2.8.4 reached
        // through its open helper and the one RoomJournalBackup folds and reads snapshots with. Room 3 picks it by default on
        // Android; it is named here so the choice is visible. Not the bundled driver, which would ship a second SQLite in the APK.
        /**
         * [isDebug] defaults to [BuildConfig.DEBUG] — the parameter exists so a test can force the
         * release path (`isDebug = false`) against a real missing-migration scenario without needing
         * an actual release build variant, not so a caller has a reason to override it.
         */
        fun create(context: Context, isDebug: Boolean = BuildConfig.DEBUG, name: String = DATABASE_NAME): ForagerDatabase {
            val builder = Room.databaseBuilder(
                context.applicationContext,
                ForagerDatabase::class.java,
                name,
            ).setDriver(AndroidSQLiteDriver()).addMigrations(*ALL_MIGRATIONS)
            // Debug-only — see this class's own doc comment ("Destructive fallback, debug-only") for
            // why release must never wipe a database instead of crashing on a missing migration.
            if (isDebug) {
                builder.fallbackToDestructiveMigration(true)
            }
            return builder.build()
        }

        /**
         * A database opened over the file at [absolutePath], for **restoring a backup**: the registered
         * migrations run on that file (a scratch copy, never the live database) and there is **no
         * destructive fallback in any build**. The debug fallback would answer a missing migration by
         * silently handing back an empty database, which for a restore is the worst outcome: the user's
         * backup would be "restored" into nothing. A missing path throws instead.
         */
        fun openForRestore(context: Context, absolutePath: String): ForagerDatabase =
            Room.databaseBuilder(context.applicationContext, ForagerDatabase::class.java, absolutePath)
                .setDriver(AndroidSQLiteDriver())
                .addMigrations(*ALL_MIGRATIONS)
                .build()

        /** The file name of the app's database under `databases/` (the backup snapshots exactly this file). */
        const val DATABASE_NAME = "forager.db"

        /**
         * Every registered migration, in one place so the app's database and a restore's scratch copy cannot drift apart.
         * Internal, not private (dispatch 2026-09-28-658, F9), so the migration tests open their databases with this
         * list rather than each restating it: a test then migrates through exactly what the app registers.
         */
        internal val ALL_MIGRATIONS = arrayOf(
            MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9,
            MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15,
            MIGRATION_15_16, MIGRATION_16_17, MIGRATION_17_18, MIGRATION_18_19, MIGRATION_19_20, MIGRATION_20_21,
            MIGRATION_21_22, MIGRATION_22_23, MIGRATION_23_24,
        )

        /** The schema version this build writes and can restore up to; the source of truth is the `@Database` annotation's `version`. */
        const val SCHEMA_VERSION = 24
    }
}
