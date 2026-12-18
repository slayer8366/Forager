package com.zynergylabs.forager.app.domain.mapdata

/** The copy as the way-to reads it: any area's tile, since areas overlap and the reader asks by tile alone. */
interface DropOffTileCopy {
    /** Tile [id] as decompressed MVT bytes from whichever area holds it, or null when none does. A copy that can't be read fails. */
    suspend fun tile(id: TileId): Result<ByteArray?>

    /** Removes [id] from every area that holds it, and their whole records, so the next pass fetches it again. Logs [reason]. */
    suspend fun discard(id: TileId, reason: String)
}
