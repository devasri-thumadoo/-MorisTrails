package mu.moristrails.feature.gallery.domain

data class HikePhoto(
    val id: String = "",
    val userId: String = "",
    val trailId: String = "",
    val trailName: String = "",
    val hikeId: String = "",
    val photoUrl: String = "",
    val storagePath: String = "",
    val createdAt: Long = 0L
)

interface GalleryRepository {

    fun observeMyPhotos(): kotlinx.coroutines.flow.Flow<List<HikePhoto>>

    suspend fun addPhoto(
        localFilePath: String,
        trailId: String,
        trailName: String,
        hikeId: String
    ): Result<HikePhoto>

    /** Replaces an existing photo's image with a newly captured/picked one, keeping its id and tags. */
    suspend fun updatePhoto(photoId: String, newLocalFilePath: String): Result<HikePhoto>

    suspend fun deletePhoto(photo: HikePhoto): Result<Unit>
}
