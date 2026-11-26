package mu.moristrails.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import mu.moristrails.feature.gallery.domain.HikePhoto

@Entity(tableName = "hike_photos")
data class HikePhotoEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val trailId: String,
    val trailName: String,
    val hikeId: String,
    val photoUrl: String,
    val storagePath: String,
    val createdAt: Long
)

fun HikePhoto.toEntity(): HikePhotoEntity = HikePhotoEntity(
    id = id,
    userId = userId,
    trailId = trailId,
    trailName = trailName,
    hikeId = hikeId,
    photoUrl = photoUrl,
    storagePath = storagePath,
    createdAt = createdAt
)

fun HikePhotoEntity.toDomain(): HikePhoto = HikePhoto(
    id = id,
    userId = userId,
    trailId = trailId,
    trailName = trailName,
    hikeId = hikeId,
    photoUrl = photoUrl,
    storagePath = storagePath,
    createdAt = createdAt
)
