package mu.moristrails.feature.reviews.domain

import kotlinx.coroutines.flow.Flow

interface ReviewRepository {

    fun observeReviews(trailId: String): Flow<List<Review>>

    fun observeMyReview(trailId: String): Flow<Review?>

    suspend fun submitReview(
        trailId: String,
        rating: Int,
        comment: String
    )

    suspend fun deleteReview(trailId: String)
}
