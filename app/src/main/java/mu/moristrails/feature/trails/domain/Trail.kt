package mu.moristrails.feature.trails.domain

import kotlinx.serialization.Serializable

/** A single GPS waypoint along a trail's route, ordered from trailhead to end point. */
@Serializable
data class TrailPoint(
    val latitude: Double,
    val longitude: Double
)

data class Trail(
    val id: String,
    val name: String,
    val description: String,
    val difficulty: String,
    val distanceKm: Double,
    val durationMinutes: Int,
    val elevationGainM: Int,
    val highestElevationM: Int,
    val location: String,
    val sceneryTypes: List<String>,
    val familyFriendly: Boolean,
    val dogFriendly: Boolean,
    val wheelchairAccessible: Boolean,
    val averageRating: Double,
    val reviewCount: Int,
    val popularityScore: Int,
    val latitude: Double,
    val longitude: Double,
    val imageUrl: String = "",
    /** Ordered GPS waypoints for the actual hiking route, trailhead to end point. Empty when not yet mapped. */
    val routePoints: List<TrailPoint> = emptyList()
) {
    val durationLabel: String
        get() {
            val hours = durationMinutes / 60
            val minutes = durationMinutes % 60
            return when {
                hours == 0 -> "${minutes} min"
                minutes == 0 -> "${hours} hr"
                else -> "${hours} hr ${minutes} min"
            }
        }
}
