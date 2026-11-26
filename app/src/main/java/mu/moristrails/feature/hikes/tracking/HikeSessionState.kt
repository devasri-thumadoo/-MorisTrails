package mu.moristrails.feature.hikes.tracking

import mu.moristrails.feature.hikes.domain.RoutePoint

data class HikeSessionState(

    val trailId: String? = null,

    val isTracking: Boolean = false,

    val isPaused: Boolean = false,

    val startedAt: Long = 0L,

    val elapsedMillis: Long = 0L,

    val distanceMeters: Double = 0.0,

    val elevationGainMeters: Double = 0.0,

    val currentAltitudeMeters: Double = 0.0,

    val currentSpeedKmh: Double = 0.0,

    val path: List<RoutePoint> = emptyList(),

    val hasGpsFix: Boolean = false

) {
    val distanceKm: Double
        get() = distanceMeters / 1000.0

    val elapsedMinutes: Int
        get() = (elapsedMillis / 60_000L).toInt()

    val averagePaceMinPerKm: Double
        get() = if (distanceKm > 0.0) elapsedMinutes / distanceKm else 0.0
}
