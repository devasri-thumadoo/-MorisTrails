package mu.moristrails.feature.trails.domain

import kotlinx.coroutines.flow.Flow

interface TrailRepository {

    fun observeTrails(): Flow<List<Trail>>

    suspend fun getTrail(id: String): Trail?

    suspend fun seedBundledTrails(): Result<Int>

    /** Admin only; enforced by Firestore security rules. */
    suspend fun saveTrail(trail: Trail): Result<Unit>

    /** Admin only; enforced by Firestore security rules. */
    suspend fun deleteTrail(id: String): Result<Unit>

    /**
     * Admin only; enforced by Firestore security rules.
     * Replaces only the trail's routePoints field, leaving every other field untouched.
     */
    suspend fun updateTrailRoute(trailId: String, routePoints: List<TrailPoint>): Result<Unit>

}
