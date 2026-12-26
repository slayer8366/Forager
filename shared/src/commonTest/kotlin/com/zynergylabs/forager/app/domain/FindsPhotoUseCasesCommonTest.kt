package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.GalleryPhoto
import com.zynergylabs.forager.app.domain.model.LogPhoto
import com.zynergylabs.forager.app.domain.model.MushroomLogEntry
import com.zynergylabs.forager.app.domain.model.PhotoSource
import com.zynergylabs.forager.app.domain.time.localDateOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The photo use cases' rules on both phones (piece B): common copies of `:app`'s `AddPhotoToGalleryUseCaseTest`,
 * `AddAndRemovePhotoUseCaseTest`, `PullPhotoIntoEntryUseCaseTest` and `DeleteGalleryPhotoUseCaseTest`, case for case, which
 * stay in `:app` by name. The find has no place (the `:app` copies' coordinates are not repeated here).
 */
class FindsPhotoUseCasesCommonTest {

    private object Source : PhotoSource
    private val photo = LogPhoto(id = "p1", relativePath = "photos/p1.jpg", createdAtEpochMillis = 1_000L)
    private val entry = MushroomLogEntry.draft(id = "e1", location = null, date = localDateOf(2026, 8, 1))

    @Test
    fun addToGalleryPersistsAddsAndReturnsWithoutAttaching() = runTest {
        val repository = FindsFakeMushroomLogRepository()
        val result = AddPhotoToGalleryUseCase(FindsFakePhotoStore(Result.success(photo)), repository)(Source)
        assertEquals(photo, result.getOrThrow())
        assertEquals(listOf(photo), repository.addedToGallery)
        assertTrue(repository.attached.isEmpty(), "must never attach; there is no entry to attach to")
    }

    @Test
    fun addToGalleryDoesNotTouchTheGalleryWhenPersistFails() = runTest {
        val failure = RuntimeException("disk full")
        val repository = FindsFakeMushroomLogRepository()
        val result = AddPhotoToGalleryUseCase(FindsFakePhotoStore(Result.failure(failure)), repository)(Source)
        assertEquals(failure, result.exceptionOrNull())
        assertTrue(repository.addedToGallery.isEmpty())
    }

    @Test
    fun addToGalleryReportsAFailedGalleryAdd() = runTest {
        val failure = RuntimeException("database busy")
        val repository = FindsFakeMushroomLogRepository(addToGalleryResult = Result.failure(failure))
        val result = AddPhotoToGalleryUseCase(FindsFakePhotoStore(Result.success(photo)), repository)(Source)
        assertEquals(failure, result.exceptionOrNull())
    }

    @Test
    fun addToEntryPersistsAddsAttachesAndReturnsTheUpdatedEntry() = runTest {
        val repository = FindsFakeMushroomLogRepository()
        val updated = AddPhotoToLogEntryUseCase(FindsFakePhotoStore(Result.success(photo)), repository)(entry, Source).getOrThrow()
        assertEquals(listOf(photo), updated.photos)
        assertEquals(listOf(photo), repository.addedToGallery)
        assertEquals(listOf(entry.id to photo.id), repository.attached)
    }

    @Test
    fun addToEntryTouchesNothingWhenPersistFails() = runTest {
        val failure = RuntimeException("disk full")
        val repository = FindsFakeMushroomLogRepository()
        val result = AddPhotoToLogEntryUseCase(FindsFakePhotoStore(Result.failure(failure)), repository)(entry, Source)
        assertEquals(failure, result.exceptionOrNull())
        assertTrue(repository.addedToGallery.isEmpty() && repository.attached.isEmpty())
    }

    @Test
    fun addToEntryDoesNotAttachWhenTheGalleryAddFails() = runTest {
        val repository = FindsFakeMushroomLogRepository(addToGalleryResult = Result.failure(RuntimeException("disk full")))
        val result = AddPhotoToLogEntryUseCase(FindsFakePhotoStore(Result.success(photo)), repository)(entry, Source)
        assertTrue(result.isFailure)
        assertTrue(repository.attached.isEmpty())
    }

    @Test
    fun removeDetachesAndReturnsTheUpdatedEntry() = runTest {
        val repository = FindsFakeMushroomLogRepository()
        val updated = RemovePhotoFromLogEntryUseCase(repository)(entry.copy(photos = listOf(photo)), photo).getOrThrow()
        assertTrue(updated.photos.isEmpty())
        assertEquals(listOf(entry.id to photo.id), repository.detached)
    }

    @Test
    fun removeReportsAFailedDetach() = runTest {
        val failure = RuntimeException("database busy")
        val repository = FindsFakeMushroomLogRepository(detachResult = Result.failure(failure))
        assertEquals(failure, RemovePhotoFromLogEntryUseCase(repository)(entry.copy(photos = listOf(photo)), photo).exceptionOrNull())
    }

    @Test
    fun pullAttachesAReferenceOnlyAndReturnsTheEntryWithIt() = runTest {
        val repository = FindsFakeMushroomLogRepository()
        val updated = PullPhotoIntoEntryUseCase(repository)(entry, photo).getOrThrow()
        assertEquals(listOf(photo), updated.photos)
        assertEquals(listOf(entry.id to photo.id), repository.attached)
        assertTrue(repository.addedToGallery.isEmpty())
    }

    @Test
    fun pullingTheSamePhotoTwiceDoesNotDuplicateIt() = runTest {
        val repository = FindsFakeMushroomLogRepository()
        val once = PullPhotoIntoEntryUseCase(repository)(entry, photo).getOrThrow()
        assertEquals(listOf(photo), PullPhotoIntoEntryUseCase(repository)(once, photo).getOrThrow().photos)
    }

    @Test
    fun pullReportsAFailedAttach() = runTest {
        val failure = RuntimeException("database busy")
        assertEquals(failure, PullPhotoIntoEntryUseCase(FindsFakeMushroomLogRepository(attachResult = Result.failure(failure)))(entry, photo).exceptionOrNull())
    }

    @Test
    fun deleteRemovesTheRowBeforeTheFile() = runTest {
        val calls = mutableListOf<String>()
        val repository = FindsFakeMushroomLogRepository(onDeletePhoto = { calls += "row" })
        val store = FindsFakePhotoStore(Result.success(photo), onDelete = { calls += "file" })
        assertTrue(DeleteGalleryPhotoUseCase(repository, store)(photo).isSuccess)
        assertEquals(listOf("row", "file"), calls)
    }

    @Test
    fun aFailedFileDeleteStillSucceedsAndIsReported() = runTest {
        val fileFailure = RuntimeException("permission denied")
        var reported: Throwable? = null
        val store = FindsFakePhotoStore(Result.success(photo), deleteResult = Result.failure(fileFailure))
        val result = DeleteGalleryPhotoUseCase(FindsFakeMushroomLogRepository(), store)(photo) { reported = it }
        assertTrue(result.isSuccess)
        assertEquals(fileFailure, reported)
    }

    @Test
    fun aFailedRowDeleteFailsAndNeverDeletesTheFile() = runTest {
        val rowFailure = RuntimeException("database busy")
        var fileDeleted = false
        val store = FindsFakePhotoStore(Result.success(photo), onDelete = { fileDeleted = true })
        val result = DeleteGalleryPhotoUseCase(FindsFakeMushroomLogRepository(deletePhotoResult = Result.failure(rowFailure)), store)(photo)
        assertEquals(rowFailure, result.exceptionOrNull())
        assertTrue(!fileDeleted)
    }
}

/** A `PhotoStore` that answers `persist` with [persistResult] and `delete` with [deleteResult]. */
internal class FindsFakePhotoStore(
    private val persistResult: Result<LogPhoto>,
    private val deleteResult: Result<Unit> = Result.success(Unit),
    private val onDelete: () -> Unit = {},
) : PhotoStore {
    override suspend fun persist(source: PhotoSource): Result<LogPhoto> = persistResult
    override suspend fun delete(photo: LogPhoto): Result<Unit> {
        onDelete()
        return deleteResult
    }
}

/** A `MushroomLogRepository` that records the photo calls and answers each with the result it was given. */
internal class FindsFakeMushroomLogRepository(
    private val stored: List<MushroomLogEntry> = emptyList(),
    private val addToGalleryResult: Result<Unit> = Result.success(Unit),
    private val attachResult: Result<Unit> = Result.success(Unit),
    private val detachResult: Result<Unit> = Result.success(Unit),
    private val deletePhotoResult: Result<Unit> = Result.success(Unit),
    private val onDeletePhoto: () -> Unit = {},
) : MushroomLogRepository {
    val addedToGallery = mutableListOf<LogPhoto>()
    val attached = mutableListOf<Pair<String, String>>()
    val detached = mutableListOf<Pair<String, String>>()
    override suspend fun getAll(): Result<List<MushroomLogEntry>> = Result.success(stored)
    override suspend fun getForDay(foundOnKey: String): Result<List<MushroomLogEntry>> =
        Result.success(stored.filter { it.foundOn.toString() == foundOnKey })
    override suspend fun getAllPhotos(): Result<List<GalleryPhoto>> = Result.success(emptyList())
    override suspend fun save(entry: MushroomLogEntry): Result<Unit> = Result.success(Unit)
    override suspend fun commitDraft(draftId: String, committed: MushroomLogEntry): Result<Unit> = Result.success(Unit)
    override suspend fun delete(id: String): Result<Unit> = Result.success(Unit)
    override suspend fun addPhotoToGallery(photo: LogPhoto): Result<Unit> {
        if (addToGalleryResult.isSuccess) addedToGallery += photo
        return addToGalleryResult
    }
    override suspend fun updatePhotoLocation(photoId: String, latitude: Double, longitude: Double): Result<Unit> = Result.success(Unit)
    override suspend fun attachPhotoToEntry(entryId: String, photoId: String): Result<Unit> {
        if (attachResult.isSuccess) attached += entryId to photoId
        return attachResult
    }
    override suspend fun detachPhotoFromEntry(entryId: String, photoId: String): Result<Unit> {
        if (detachResult.isSuccess) detached += entryId to photoId
        return detachResult
    }
    override suspend fun deletePhotoFromGallery(photoId: String): Result<Unit> {
        if (deletePhotoResult.isSuccess) onDeletePhoto()
        return deletePhotoResult
    }
}
