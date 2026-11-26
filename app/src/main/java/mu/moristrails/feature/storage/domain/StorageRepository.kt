package mu.moristrails.feature.storage.domain

import android.net.Uri

/**
 * Images are saved to the device's local storage (see `LocalImageStore`)
 * rather than uploaded to Firebase Storage, which requires the paid Blaze
 * plan. The returned "URL" is a local file:// URI valid only on this device.
 */
interface StorageRepository {

    /** Saves a profile avatar locally and returns its local file:// URI. */
    suspend fun uploadProfileImage(uri: Uri): Result<String>

    /** Saves a trail image (admin trail management) locally and returns its local file:// URI. */
    suspend fun uploadTrailImage(trailId: String, uri: Uri): Result<String>

    /** Saves a hike gallery photo locally, returning its file:// URI and local path (needed for deletion). */
    suspend fun uploadGalleryPhoto(photoId: String, uri: Uri): Result<Pair<String, String>>

    /** Deletes a previously saved gallery photo by its local path. */
    suspend fun deleteGalleryPhoto(storagePath: String): Result<Unit>
}
