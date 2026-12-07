package com.zynergylabs.forager.app.domain

/** STUB for the red run. */
class RenameTrackUseCase(private val trackRepository: TrackRepository) {
    suspend operator fun invoke(trackId: String, name: String?): Result<Unit> = trackRepository.rename(trackId, name)
}
