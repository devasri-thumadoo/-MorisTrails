package mu.moristrails.feature.hikes.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import mu.moristrails.feature.hikes.domain.CompletedHike
import mu.moristrails.feature.hikes.domain.CompletedHikeRepository
import mu.moristrails.feature.hikes.domain.RoutePoint

@Singleton
class DefaultCompletedHikeRepository @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : CompletedHikeRepository {

    override fun observeCompletedHikes(): Flow<List<CompletedHike>> =
        callbackFlow {

            val userId =
                firebaseAuth.currentUser?.uid

            if (userId == null) {
                trySend(emptyList())
                close()
                return@callbackFlow
            }

            val registration: ListenerRegistration =
                firestore
                    .collection(COMPLETED_HIKES_COLLECTION)
                    .whereEqualTo(USER_ID_FIELD, userId)
                    .addSnapshotListener { snapshot, error ->

                        if (error != null) {
                            close(error)
                            return@addSnapshotListener
                        }

                        val hikes =
                            snapshot
                                ?.documents
                                .orEmpty()
                                .mapNotNull { document ->
                                    document.toCompletedHike()
                                }
                                .sortedByDescending {
                                    it.completedAt
                                }

                        trySend(hikes)
                    }

            awaitClose {
                registration.remove()
            }
        }

    override suspend fun getCompletedHike(
        id: String
    ): CompletedHike? {

        val document =
            firestore
                .collection(COMPLETED_HIKES_COLLECTION)
                .document(id)
                .get()
                .await()

        return document.toCompletedHike()
    }

    override suspend fun saveCompletedHike(
        trailId: String,
        startedAt: Long,
        completedAt: Long,
        distanceKm: Double,
        elevationGainM: Int,
        routePoints: List<RoutePoint>
    ) {

        val userId =
            firebaseAuth.currentUser?.uid
                ?: throw IllegalStateException(
                    "You must be signed in to save a completed hike."
                )

        require(trailId.isNotBlank()) {
            "Trail ID cannot be empty."
        }

        require(completedAt >= startedAt) {
            "Completion time cannot be before start time."
        }

        val durationMinutes =
            ((completedAt - startedAt) / 60_000L)
                .toInt()
                .coerceAtLeast(0)

        val averagePace =
            if (distanceKm > 0.0) {
                durationMinutes / distanceKm
            } else {
                0.0
            }

        val data =
            hashMapOf<String, Any>(
                USER_ID_FIELD to userId,
                TRAIL_ID_FIELD to trailId,
                STARTED_AT_FIELD to startedAt,
                COMPLETED_AT_FIELD to completedAt,
                DURATION_MINUTES_FIELD to durationMinutes,
                DISTANCE_KM_FIELD to distanceKm,
                ELEVATION_GAIN_FIELD to elevationGainM,
                AVERAGE_PACE_FIELD to averagePace,
                ROUTE_POINTS_FIELD to routePoints.map { point ->
                    hashMapOf(
                        "latitude" to point.latitude,
                        "longitude" to point.longitude,
                        "altitude" to point.altitude,
                        "timestamp" to point.timestamp
                    )
                },
                CREATED_AT_FIELD to FieldValue.serverTimestamp()
            )

        firestore
            .collection(COMPLETED_HIKES_COLLECTION)
            .add(data)
            .await()
    }

    private fun com.google.firebase.firestore.DocumentSnapshot.toCompletedHike(): CompletedHike? {

        val trailId =
            getString(TRAIL_ID_FIELD) ?: return null

        @Suppress("UNCHECKED_CAST")
        val rawPoints =
            get(ROUTE_POINTS_FIELD) as? List<Map<String, Any?>>

        val routePoints =
            rawPoints
                .orEmpty()
                .map { raw ->
                    RoutePoint(
                        latitude = (raw["latitude"] as? Number)?.toDouble() ?: 0.0,
                        longitude = (raw["longitude"] as? Number)?.toDouble() ?: 0.0,
                        altitude = (raw["altitude"] as? Number)?.toDouble() ?: 0.0,
                        timestamp = (raw["timestamp"] as? Number)?.toLong() ?: 0L
                    )
                }

        return CompletedHike(
            id = id,
            userId = getString(USER_ID_FIELD).orEmpty(),
            trailId = trailId,
            startedAt = getLong(STARTED_AT_FIELD) ?: 0L,
            completedAt = getLong(COMPLETED_AT_FIELD) ?: 0L,
            durationMinutes = getLong(DURATION_MINUTES_FIELD)?.toInt() ?: 0,
            distanceKm = getDouble(DISTANCE_KM_FIELD) ?: 0.0,
            elevationGainM = getLong(ELEVATION_GAIN_FIELD)?.toInt() ?: 0,
            routePoints = routePoints,
            averagePaceMinPerKm = getDouble(AVERAGE_PACE_FIELD) ?: 0.0
        )
    }

    private companion object {

        const val COMPLETED_HIKES_COLLECTION =
            "CompletedHikes"

        const val USER_ID_FIELD =
            "userId"

        const val TRAIL_ID_FIELD =
            "trailId"

        const val STARTED_AT_FIELD =
            "startedAt"

        const val COMPLETED_AT_FIELD =
            "completedAt"

        const val DURATION_MINUTES_FIELD =
            "durationMinutes"

        const val DISTANCE_KM_FIELD =
            "distanceKm"

        const val ELEVATION_GAIN_FIELD =
            "elevationGainM"

        const val ROUTE_POINTS_FIELD =
            "routePoints"

        const val AVERAGE_PACE_FIELD =
            "averagePaceMinPerKm"

        const val CREATED_AT_FIELD =
            "createdAt"
    }
}
