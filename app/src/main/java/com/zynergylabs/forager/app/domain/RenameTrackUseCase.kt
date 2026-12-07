package com.zynergylabs.forager.app.domain

/**
 * Renames a track (dispatch 2026-12-06-02; the owner: **"Rename on both"**, Forager-iOS RECORD -338, and **"All tracks"**,
 * RECORD -2309). The name is trimmed; an empty or blank one is saved as no name (`null`), so the track reads its start time
 * again wherever its title shows. No length limit: a long name is kept whole. A failed write is
 * returned as the repository's failure, for the caller to show.
 */
class RenameTrackUseCase(private val trackRepository: TrackRepository) {
    suspend operator fun invoke(trackId: String, name: String?): Result<Unit> =
        trackRepository.rename(trackId, name?.trim()?.takeIf { it.isNotEmpty() })
}
