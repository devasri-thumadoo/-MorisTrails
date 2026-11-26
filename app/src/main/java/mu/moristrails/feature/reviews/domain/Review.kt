package mu.moristrails.feature.reviews.domain

data class Review(

    val id: String = "",

    val trailId: String = "",

    val userId: String = "",

    val userDisplayName: String = "",

    val rating: Int = 0,

    val comment: String = "",

    val createdAt: Long = 0L,

    val updatedAt: Long = 0L

)

data class ReviewSummary(

    val averageRating: Double = 0.0,

    val reviewCount: Int = 0

)
