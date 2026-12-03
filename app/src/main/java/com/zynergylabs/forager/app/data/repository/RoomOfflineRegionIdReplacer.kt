package com.zynergylabs.forager.app.data.repository

import androidx.room3.PooledConnection
import androidx.room3.Transactor
import androidx.room3.useWriterConnection
import com.zynergylabs.forager.app.data.local.ForagerDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * After a "Download again" finished under a new MapLibre id: points every reference to the old id at the new one and
 * removes the old row, in one transaction (owner, "1 B"; the same rewrite Merge does for an incoming region, dispatch
 * 2026-09-28-137 item 2). The references are the finds' `offlineRegionId` and the entries' offline-region ref rows; an
 * entry that already names the new region keeps its one reference. The old row goes only here, on the person's own
 * "Download again", and by their own delete; nothing else removes a region row (dispatch -106).
 */
class RoomOfflineRegionIdReplacer(private val database: ForagerDatabase) {

    suspend fun replace(oldId: Long, newId: Long): Result<Unit> = runCatchingCancellable {
        if (oldId == newId) return@runCatchingCancellable
        withContext(Dispatchers.IO) {
            // One IMMEDIATE transaction on the writer connection (Room 3, dispatch 2026-12-03-01): what Room 2's runInTransaction
            // began under WAL, and useWriterConnection refreshes the invalidation tracker afterwards as runInTransaction did.
            database.useWriterConnection { connection ->
                connection.withTransaction(Transactor.SQLiteTransactionType.IMMEDIATE) {
                    execute("UPDATE mushroom_log_entries SET offlineRegionId = ? WHERE offlineRegionId = ?", newId, oldId)
                    execute("UPDATE OR IGNORE cartography_entry_offline_region_refs SET offlineRegionId = ? WHERE offlineRegionId = ?", newId, oldId)
                    execute("DELETE FROM cartography_entry_offline_region_refs WHERE offlineRegionId = ?", oldId)
                    execute("DELETE FROM offline_regions WHERE id = ?", oldId)
                }
            }
        }
    }
}

/** Runs one statement with [args] bound as Longs, the only kind this file binds. */
private suspend fun PooledConnection.execute(sql: String, vararg args: Long) {
    usePrepared(sql) { statement ->
        args.forEachIndexed { i, value -> statement.bindLong(i + 1, value) }
        statement.step()
    }
}
