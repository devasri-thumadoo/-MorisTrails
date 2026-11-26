package mu.moristrails.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import mu.moristrails.feature.trails.domain.Trail
import mu.moristrails.feature.trails.domain.TrailPoint

private val trailPointsJson = Json { ignoreUnknownKeys = true }

@Entity(tableName = "trails")
data class TrailEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val difficulty: String,
    val distanceKm: Double,
    val durationMinutes: Int,
    val elevationGainM: Int,
    val highestElevationM: Int,
    val location: String,
    val sceneryTypes: String,
    val familyFriendly: Boolean,
    val dogFriendly: Boolean,
    val wheelchairAccessible: Boolean,
    val averageRating: Double,
    val reviewCount: Int,
    val popularityScore: Int,
    val latitude: Double,
    val longitude: Double,
    val imageUrl: String,
    val routePointsJson: String = "[]"
)

fun Trail.toEntity(): TrailEntity = TrailEntity(
    id = id,
    name = name,
    description = description,
    difficulty = difficulty,
    distanceKm = distanceKm,
    durationMinutes = durationMinutes,
    elevationGainM = elevationGainM,
    highestElevationM = highestElevationM,
    location = location,
    sceneryTypes = sceneryTypes.joinToString(separator = "|"),
    familyFriendly = familyFriendly,
    dogFriendly = dogFriendly,
    wheelchairAccessible = wheelchairAccessible,
    averageRating = averageRating,
    reviewCount = reviewCount,
    popularityScore = popularityScore,
    latitude = latitude,
    longitude = longitude,
    imageUrl = imageUrl,
    routePointsJson = trailPointsJson.encodeToString(routePoints)
)

fun TrailEntity.toDomain(): Trail = Trail(
    id = id,
    name = name,
    description = description,
    difficulty = difficulty,
    distanceKm = distanceKm,
    durationMinutes = durationMinutes,
    elevationGainM = elevationGainM,
    highestElevationM = highestElevationM,
    location = location,
    sceneryTypes = if (sceneryTypes.isBlank()) emptyList() else sceneryTypes.split("|"),
    familyFriendly = familyFriendly,
    dogFriendly = dogFriendly,
    wheelchairAccessible = wheelchairAccessible,
    averageRating = averageRating,
    reviewCount = reviewCount,
    popularityScore = popularityScore,
    latitude = latitude,
    longitude = longitude,
    imageUrl = imageUrl,
    routePoints = runCatching { trailPointsJson.decodeFromString<List<TrailPoint>>(routePointsJson) }.getOrDefault(emptyList())
)
