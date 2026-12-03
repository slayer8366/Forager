package com.zynergylabs.forager.app.data.local

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

/**
 * Room's on-disk shape for one [com.zynergylabs.forager.app.domain.model.TrackPoint], keyed to its owning
 * [TrackEntity] by [trackId] — the same entry:photos split [LogPhotoEntity] uses, one level up in
 * row count: a multi-hour recording writes a point every few seconds (see
 * [com.zynergylabs.forager.app.domain.model.TrackRecordingMode]), so [trackId] is indexed — unlike
 * [LogPhotoEntity.entryId], which never has enough rows per entry for a missing index to matter.
 *
 * No `@ForeignKey` constraint, matching [LogPhotoEntity]'s precedent: `TrackDao.deleteTrack`'s own
 * `@Transaction` is what keeps a track's row and its points in sync, the same place
 * [MushroomLogDao] does it for an entry and its photos, rather than leaning on SQLite's cascade
 * behaviour for an invariant the DAO already owns.
 *
 * [id] is an auto-generated `Long`, not the `UUID` string every other table in this database uses
 * — a deliberate departure for this one table, since it is the only one written at a point-every-
 * few-seconds rate: a generated 64-bit rowid costs nothing to produce and eight bytes to store,
 * against a `UUID.randomUUID()` call and a 36-byte string per point. Nothing outside this table
 * ever needs to address one point by id, so there is no round-trip cost to the simpler key.
 *
 * [speedMetersPerSecond] / [speedAccuracyMetersPerSecond] — nullable `REAL`, added by
 * [MIGRATION_14_15] (return-estimate dispatch, Item 3). Every row from before version 15 holds
 * `NULL` in both, which is the honest value: nothing was recorded. Not indexed — the only reader
 * loads a whole track's points through `getPointsForTrack` and never filters on speed in SQL. See
 * [com.zynergylabs.forager.app.domain.model.TrackPoint] for the field's meaning and its `null` rule.
 */
@Entity(tableName = "track_points", indices = [Index("trackId")])
data class TrackPointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trackId: String,
    val lat: Double,
    val lng: Double,
    val altitude: Double?,
    val accuracyMeters: Float?,
    val timestampEpochMillis: Long,
    val speedMetersPerSecond: Float?,
    val speedAccuracyMetersPerSecond: Float?,
    /** Nullable `REAL`, added by [MIGRATION_20_21] (RECORD -867): the barometer's raw hPa. `NULL` on every older row. */
    val pressureHpa: Float? = null,
)
