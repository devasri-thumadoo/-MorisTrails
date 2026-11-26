package mu.moristrails.feature.hazards.domain

import kotlinx.coroutines.flow.Flow

interface HazardRepository {

    fun observeActiveHazards(trailId: String): Flow<List<HazardReport>>

    /** Admin only; enforced by Firestore security rules. */
    fun observeAllActiveHazards(): Flow<List<HazardReport>>

    fun observeMyReports(): Flow<List<HazardReport>>

    suspend fun reportHazard(
        trailId: String,
        type: HazardType,
        description: String,
        latitude: Double,
        longitude: Double
    )

    /** Owner or admin only; enforced by Firestore security rules. */
    suspend fun resolveHazard(hazardId: String)

    /** Owner or admin only; enforced by Firestore security rules. */
    suspend fun deleteHazard(hazardId: String)
}
