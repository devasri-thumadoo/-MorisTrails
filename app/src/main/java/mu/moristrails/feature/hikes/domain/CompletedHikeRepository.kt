package mu.moristrails.feature.hikes.domain

import kotlinx.coroutines.flow.Flow

interface CompletedHikeRepository {

    fun observeCompletedHikes(): Flow<List<CompletedHike>>

    suspend fun getCompletedHike(id: String): CompletedHike?

    suspend fun saveCompletedHike(
        trailId: String,
        startedAt: Long,
        completedAt: Long,
        distanceKm: Double = 0.0,
        elevationGainM: Int = 0,
        routePoints: List<RoutePoint> = emptyList()
    )
}
