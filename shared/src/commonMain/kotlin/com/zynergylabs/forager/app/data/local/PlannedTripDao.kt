package com.zynergylabs.forager.app.data.local

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query

@Dao
interface PlannedTripDao {
    @Query("SELECT * FROM planned_trips")
    suspend fun getAll(): List<PlannedTripEntity>

    /** Replace-on-conflict rather than plain insert: [RoomPlannedTripRepository] saves and updates through the same call. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(trip: PlannedTripEntity)

    @Query("DELETE FROM planned_trips WHERE id = :id")
    suspend fun deleteById(id: String)
}
