package mu.moristrails.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import mu.moristrails.feature.reviews.domain.Review

@Entity(tableName = "reviews")
data class ReviewEntity(
    @PrimaryKey val id: String,
    val trailId: String,
    val userId: String,
    val userDisplayName: String,
    val rating: Int,
    val comment: String,
    val createdAt: Long,
    val updatedAt: Long
)

fun Review.toEntity(): ReviewEntity = ReviewEntity(
    id = id,
    trailId = trailId,
    userId = userId,
    userDisplayName = userDisplayName,
    rating = rating,
    comment = comment,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun ReviewEntity.toDomain(): Review = Review(
    id = id,
    trailId = trailId,
    userId = userId,
    userDisplayName = userDisplayName,
    rating = rating,
    comment = comment,
    createdAt = createdAt,
    updatedAt = updatedAt
)
