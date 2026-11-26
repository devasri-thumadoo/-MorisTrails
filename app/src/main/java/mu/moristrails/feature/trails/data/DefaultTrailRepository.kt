package mu.moristrails.feature.trails.data

import android.content.Context
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import mu.moristrails.core.database.TrailDao
import mu.moristrails.core.database.toDomain
import mu.moristrails.core.database.toEntity
import mu.moristrails.feature.trails.domain.Trail
import mu.moristrails.feature.trails.domain.TrailPoint
import mu.moristrails.feature.trails.domain.TrailRepository
import org.json.JSONArray

/**
 * Remote/local source-of-truth strategy: Firestore is authoritative whenever
 * reachable, and every successful read is written through to Room so the app
 * still has a real "last known" trail list offline. The bundled asset JSON is
 * the last-resort seed used only if both Firestore and the Room cache are
 * empty (e.g. first ever launch with no connectivity).
 */
@Singleton
class DefaultTrailRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val trailDao: TrailDao,
    @ApplicationContext private val context: Context
) : TrailRepository {

    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun observeTrails(): Flow<List<Trail>> = callbackFlow {

        val fallback = readBundledTrails()

        trySend(fallback)

        val cacheJob = repositoryScope.launch {
            trailDao.observeAll().collect { entities ->
                if (entities.isNotEmpty()) {
                    trySend(entities.map { it.toDomain() }.withBundledRoutes(fallback))
                }
            }
        }

        var registration: ListenerRegistration? = null

        registration = firestore
            .collection(TRAILS_COLLECTION)
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    return@addSnapshotListener
                }

                val remoteTrails =
                    snapshot
                        ?.documents
                        .orEmpty()
                        .mapNotNull { document ->
                            document.toTrail()
                        }
                        .sortedByDescending { trail ->
                            trail.popularityScore
                        }
                        .withBundledRoutes(fallback)

                if (remoteTrails.isNotEmpty()) {
                    trySend(remoteTrails)
                    repositoryScope.launch {
                        trailDao.replaceAll(remoteTrails.map { it.toEntity() })
                    }
                }
            }

        awaitClose {
            registration?.remove()
            cacheJob.cancel()
        }
    }

    override suspend fun getTrail(
        id: String
    ): Trail? {

        val remote =
            runCatching {

                firestore
                    .collection(TRAILS_COLLECTION)
                    .document(id)
                    .get()
                    .await()
                    .toTrail()

            }.getOrNull()

        val bundled = readBundledTrails()

        return remote
            ?.let { listOf(it).withBundledRoutes(bundled).first() }
            ?: bundled
                .firstOrNull { trail ->
                    trail.id == id
                }
    }

    /**
     * Firestore trail documents created before routePoints existed have no route.
     * Fill those gaps from the bundled seed (matched by trail id) so the Map can
     * still draw the hiking route line. A route saved in Firestore always wins.
     */
    private fun List<Trail>.withBundledRoutes(bundled: List<Trail>): List<Trail> {
        val routesById = bundled
            .filter { it.routePoints.size >= 2 }
            .associate { it.id to it.routePoints }

        return map { trail ->
            if (trail.routePoints.size >= 2) {
                trail
            } else {
                routesById[trail.id]?.let { trail.copy(routePoints = it) } ?: trail
            }
        }
    }

    private fun DocumentSnapshot.toTrail(): Trail? {

        if (!exists()) {
            return null
        }

        val name =
            getString("name")
                .orEmpty()

        if (name.isBlank()) {
            return null
        }

        return Trail(
            id = id,
            name = name,
            description =
                getString("description")
                    .orEmpty(),
            difficulty =
                getString("difficulty")
                    .orEmpty()
                    .ifBlank {
                        "Moderate"
                    },
            distanceKm =
                getDouble("distanceKm")
                    ?: 0.0,
            durationMinutes =
                getLong("durationMinutes")
                    ?.toInt()
                    ?: 0,
            elevationGainM =
                getLong("elevationGainM")
                    ?.toInt()
                    ?: 0,
            highestElevationM =
                getLong("highestElevationM")
                    ?.toInt()
                    ?: 0,
            location =
                getString("location")
                    .orEmpty(),
            sceneryTypes =
                (get("sceneryTypes") as? List<*>)
                    ?.filterIsInstance<String>()
                    .orEmpty(),
            familyFriendly =
                getBoolean("familyFriendly")
                    ?: false,
            dogFriendly =
                getBoolean("dogFriendly")
                    ?: false,
            wheelchairAccessible =
                getBoolean(
                    "wheelchairAccessible"
                ) ?: false,
            averageRating =
                getDouble("averageRating")
                    ?: 0.0,
            reviewCount =
                getLong("reviewCount")
                    ?.toInt()
                    ?: 0,
            popularityScore =
                getLong("popularityScore")
                    ?.toInt()
                    ?: 0,
            latitude =
                getDouble("latitude")
                    ?: 0.0,
            longitude =
                getDouble("longitude")
                    ?: 0.0,
            imageUrl =
                getString("imageUrl")
                    .orEmpty(),
            routePoints =
                (get("routePoints") as? List<*>)
                    ?.filterIsInstance<Map<*, *>>()
                    ?.mapNotNull { point ->
                        val lat = (point["latitude"] as? Number)?.toDouble()
                        val lng = (point["longitude"] as? Number)?.toDouble()
                        if (lat != null && lng != null) TrailPoint(lat, lng) else null
                    }
                    .orEmpty()
        )
    }

    private fun readBundledTrails(): List<Trail> =
        runCatching {

            val json =
                context
                    .assets
                    .open(SEED_FILE)
                    .bufferedReader()
                    .use { reader ->
                        reader.readText()
                    }

            val array =
                JSONArray(json)

            buildList {

                for (
                index in 0 until array.length()
                ) {

                    val item =
                        array.getJSONObject(index)

                    val scenery =
                        item.getJSONArray(
                            "sceneryTypes"
                        )

                    add(
                        Trail(
                            id =
                                item.getString(
                                    "id"
                                ),
                            name =
                                item.getString(
                                    "name"
                                ),
                            description =
                                item.getString(
                                    "description"
                                ),
                            difficulty =
                                item.getString(
                                    "difficulty"
                                ),
                            distanceKm =
                                item.getDouble(
                                    "distanceKm"
                                ),
                            durationMinutes =
                                item.getInt(
                                    "durationMinutes"
                                ),
                            elevationGainM =
                                item.getInt(
                                    "elevationGainM"
                                ),
                            highestElevationM =
                                item.getInt(
                                    "highestElevationM"
                                ),
                            location =
                                item.getString(
                                    "location"
                                ),
                            sceneryTypes =
                                buildList {

                                    for (
                                    sceneryIndex
                                    in
                                    0 until scenery.length()
                                    ) {

                                        add(
                                            scenery.getString(
                                                sceneryIndex
                                            )
                                        )
                                    }
                                },
                            familyFriendly =
                                item.getBoolean(
                                    "familyFriendly"
                                ),
                            dogFriendly =
                                item.getBoolean(
                                    "dogFriendly"
                                ),
                            wheelchairAccessible =
                                item.getBoolean(
                                    "wheelchairAccessible"
                                ),
                            averageRating =
                                item.getDouble(
                                    "averageRating"
                                ),
                            reviewCount =
                                item.getInt(
                                    "reviewCount"
                                ),
                            popularityScore =
                                item.getInt(
                                    "popularityScore"
                                ),
                            latitude =
                                item.getDouble(
                                    "latitude"
                                ),
                            longitude =
                                item.getDouble(
                                    "longitude"
                                ),
                            routePoints =
                                item.optJSONArray("routePoints")
                                    ?.let { points ->
                                        buildList {
                                            for (pointIndex in 0 until points.length()) {
                                                val point = points.getJSONObject(pointIndex)
                                                add(
                                                    TrailPoint(
                                                        latitude = point.getDouble("latitude"),
                                                        longitude = point.getDouble("longitude")
                                                    )
                                                )
                                            }
                                        }
                                    }
                                    .orEmpty()
                        )
                    )
                }
            }

        }.getOrDefault(
            emptyList()
        )
    override suspend fun seedBundledTrails(): Result<Int> =
        runCatching {

            val trails = readBundledTrails()

            var uploadedCount = 0

            for (trail in trails) {

                val data = hashMapOf<String, Any>(
                    "name" to trail.name,
                    "description" to trail.description,
                    "difficulty" to trail.difficulty,
                    "distanceKm" to trail.distanceKm,
                    "durationMinutes" to trail.durationMinutes,
                    "elevationGainM" to trail.elevationGainM,
                    "highestElevationM" to trail.highestElevationM,
                    "location" to trail.location,
                    "sceneryTypes" to trail.sceneryTypes,
                    "familyFriendly" to trail.familyFriendly,
                    "dogFriendly" to trail.dogFriendly,
                    "wheelchairAccessible" to trail.wheelchairAccessible,
                    "averageRating" to trail.averageRating,
                    "reviewCount" to trail.reviewCount,
                    "popularityScore" to trail.popularityScore,
                    "latitude" to trail.latitude,
                    "longitude" to trail.longitude,
                    "imageUrl" to trail.imageUrl,
                    "routePoints" to trail.routePoints.map { point ->
                        mapOf("latitude" to point.latitude, "longitude" to point.longitude)
                    }
                )

                firestore
                    .collection(TRAILS_COLLECTION)
                    .document(trail.id)
                    .set(data)
                    .await()

                uploadedCount++
            }

            uploadedCount
        }

    override suspend fun saveTrail(trail: Trail): Result<Unit> = runCatching {

        val data = hashMapOf<String, Any>(
            "name" to trail.name,
            "description" to trail.description,
            "difficulty" to trail.difficulty,
            "distanceKm" to trail.distanceKm,
            "durationMinutes" to trail.durationMinutes,
            "elevationGainM" to trail.elevationGainM,
            "highestElevationM" to trail.highestElevationM,
            "location" to trail.location,
            "sceneryTypes" to trail.sceneryTypes,
            "familyFriendly" to trail.familyFriendly,
            "dogFriendly" to trail.dogFriendly,
            "wheelchairAccessible" to trail.wheelchairAccessible,
            "averageRating" to trail.averageRating,
            "reviewCount" to trail.reviewCount,
            "popularityScore" to trail.popularityScore,
            "latitude" to trail.latitude,
            "longitude" to trail.longitude,
            "imageUrl" to trail.imageUrl,
            "routePoints" to trail.routePoints.map { point ->
                mapOf("latitude" to point.latitude, "longitude" to point.longitude)
            }
        )

        val id = trail.id.ifBlank { firestore.collection(TRAILS_COLLECTION).document().id }

        firestore
            .collection(TRAILS_COLLECTION)
            .document(id)
            .set(data)
            .await()
    }

    override suspend fun deleteTrail(id: String): Result<Unit> = runCatching {
        firestore.collection(TRAILS_COLLECTION).document(id).delete().await()
    }

    override suspend fun updateTrailRoute(
        trailId: String,
        routePoints: List<TrailPoint>
    ): Result<Unit> = runCatching {
        require(routePoints.size >= 2) { "A route needs at least 2 points." }

        // update() (not set()) so only routePoints changes and it fails if the
        // trail document does not exist in Firestore, instead of creating a stub.
        firestore
            .collection(TRAILS_COLLECTION)
            .document(trailId)
            .update(
                "routePoints",
                routePoints.map { point ->
                    mapOf("latitude" to point.latitude, "longitude" to point.longitude)
                }
            )
            .await()
    }

    private companion object {

        const val TRAILS_COLLECTION =
            "Trails"

        const val SEED_FILE =
            "trails_seed.json"
    }
}