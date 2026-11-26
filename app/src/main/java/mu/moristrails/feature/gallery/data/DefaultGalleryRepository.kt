package mu.moristrails.feature.gallery.data

import android.net.Uri
import com.google.firebase.auth.FirebaseAuth
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import mu.moristrails.core.database.HikePhotoDao
import mu.moristrails.core.database.toDomain
import mu.moristrails.core.database.toEntity
import mu.moristrails.feature.gallery.domain.GalleryRepository
import mu.moristrails.feature.gallery.domain.HikePhoto
import mu.moristrails.feature.storage.domain.StorageRepository

/**
 * Hike photos are fully local: Firebase Storage requires the paid Blaze
 * plan, so photo bytes are copied into the app's local storage
 * ([mu.moristrails.core.storage.LocalImageStore] via [StorageRepository])
 * and indexed in Room only — no Firestore document, no cross-device sync.
 * A reinstall or a different device starts with an empty album; that is an
 * accepted trade-off for this project.
 */
@Singleton
class DefaultGalleryRepository @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val storageRepository: StorageRepository,
    private val hikePhotoDao: HikePhotoDao
) : GalleryRepository {

    override fun observeMyPhotos(): Flow<List<HikePhoto>> {
        val userId = firebaseAuth.currentUser?.uid ?: return flowOf(emptyList())
        return hikePhotoDao.observeForUser(userId).map { entities -> entities.map { it.toDomain() } }
    }

    override suspend fun addPhoto(
        localFilePath: String,
        trailId: String,
        trailName: String,
        hikeId: String
    ): Result<HikePhoto> = runCatching {
        val userId = firebaseAuth.currentUser?.uid
            ?: throw IllegalStateException("You must be signed in to save hike photos.")

        val photoId = UUID.randomUUID().toString()

        val (localUri, storagePath) = storageRepository
            .uploadGalleryPhoto(photoId, Uri.fromFile(File(localFilePath)))
            .getOrThrow()

        val photo = HikePhoto(
            id = photoId,
            userId = userId,
            trailId = trailId,
            trailName = trailName,
            hikeId = hikeId,
            photoUrl = localUri,
            storagePath = storagePath,
            createdAt = System.currentTimeMillis()
        )

        hikePhotoDao.insertAll(listOf(photo.toEntity()))

        photo
    }

    override suspend fun updatePhoto(photoId: String, newLocalFilePath: String): Result<HikePhoto> = runCatching {
        val existing = hikePhotoDao.getById(photoId)?.toDomain()
            ?: throw IllegalStateException("Photo not found.")

        // Replace the old file only after the new one is safely saved, so a
        // failed save never leaves the photo with no image at all.
        val (localUri, storagePath) = storageRepository
            .uploadGalleryPhoto(photoId, Uri.fromFile(File(newLocalFilePath)))
            .getOrThrow()

        if (existing.storagePath.isNotBlank() && existing.storagePath != storagePath) {
            storageRepository.deleteGalleryPhoto(existing.storagePath)
        }

        val updated = existing.copy(
            photoUrl = localUri,
            storagePath = storagePath,
            createdAt = System.currentTimeMillis()
        )

        hikePhotoDao.insertAll(listOf(updated.toEntity()))

        updated
    }

    override suspend fun deletePhoto(photo: HikePhoto): Result<Unit> = runCatching {
        storageRepository.deleteGalleryPhoto(photo.storagePath).getOrThrow()
        hikePhotoDao.deleteById(photo.id)
    }
}
