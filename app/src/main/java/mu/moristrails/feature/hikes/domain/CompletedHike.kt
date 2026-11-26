package mu.moristrails.feature.hikes.domain

data class RoutePoint(

    val latitude: Double = 0.0,

    val longitude: Double = 0.0,

    val altitude: Double = 0.0,

    val timestamp: Long = 0L

)

data class CompletedHike(

    val id: String = "",

    val userId: String = "",

    val trailId: String = "",

    val startedAt: Long = 0L,

    val completedAt: Long = 0L,

    val durationMinutes: Int = 0,

    // Added for live GPS tracking (Phase H). Older Firestore documents predate
    // these fields, so every reader must default them safely instead of failing.
    val distanceKm: Double = 0.0,

    val elevationGainM: Int = 0,

    val routePoints: List<RoutePoint> = emptyList(),

    val averagePaceMinPerKm: Double = 0.0

)
