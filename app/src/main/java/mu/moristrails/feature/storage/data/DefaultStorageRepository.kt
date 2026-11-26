package mu.moristrails.feature.storage.data

import android.net.Uri
import com.google.firebase.auth.FirebaseAuth
import javax.inject.Inject
import javax.inject.Singleton
import mu.moristrails.core.storage.LocalImageStore
import mu.moristrails.feature.storage.domain.StorageRepository

@Singleton
class DefaultStorageRepository @Inject constructor(
    private val localImageStore: LocalImageStore,
    private val firebaseAuth: FirebaseAuth
) : StorageRepository {

    override suspend fun uploadProfileImage(uri: Uri): Result<String> {
        val userId = firebaseAuth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("You must be signed in to upload a profile photo."))

        return localImageStore.save(uri, "profile_images", "$userId.jpg")
    }

    override suspend fun uploadTrailImage(trailId: String, uri: Uri): Result<String> =
        localImageStore.save(uri, "trail_images", "$trailId.jpg")

    override suspend fun uploadGalleryPhoto(photoId: String, uri: Uri): Result<Pair<String, String>> =
        localImageStore.save(uri, "gallery", "$photoId.jpg").map { localUri -> localUri to localUri }

    override suspend fun deleteGalleryPhoto(storagePath: String): Result<Unit> =
        localImageStore.delete(storagePath)
}
