package mu.moristrails.feature.hazards.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import mu.moristrails.core.data.launchSafeCacheWrite
import mu.moristrails.core.database.HazardDao
import mu.moristrails.core.database.toDomain
import mu.moristrails.core.database.toEntity
import mu.moristrails.feature.hazards.domain.HazardRepository
import mu.moristrails.feature.hazards.domain.HazardReport
import mu.moristrails.feature.hazards.domain.HazardStatus
import mu.moristrails.feature.hazards.domain.HazardType

@Singleton
class DefaultHazardRepository @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val hazardDao: HazardDao
) : HazardRepository {

    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun observeActiveHazards(
        trailId: String
    ): Flow<List<HazardReport>> =
        callbackFlow {

            val registration =
                firestore
                    .collection(HAZARDS_COLLECTION)
                    .whereEqualTo(TRAIL_ID_FIELD, trailId)
                    .whereEqualTo(STATUS_FIELD, HazardStatus.ACTIVE.name)
                    .addSnapshotListener { snapshot, error ->

                        if (error != null) {
                            close(error)
                            return@addSnapshotListener
                        }

                        val hazards =
                            snapshot
                                ?.documents
                                .orEmpty()
                                .mapNotNull { it.toHazard() }
                                .sortedByDescending { it.createdAt }

                        trySend(hazards)

                        repositoryScope.launchSafeCacheWrite {
                            hazardDao.replaceForTrail(trailId, hazards.map { it.toEntity() })
                        }
                    }

            awaitClose { registration.remove() }
        }.catch { emitAll(hazardDao.observeActiveForTrail(trailId).map { entities -> entities.map { it.toDomain() } }) }

    override fun observeAllActiveHazards(): Flow<List<HazardReport>> =
        callbackFlow {

            val registration =
                firestore
                    .collection(HAZARDS_COLLECTION)
                    .whereEqualTo(STATUS_FIELD, HazardStatus.ACTIVE.name)
                    .addSnapshotListener { snapshot, error ->

                        if (error != null) {
                            close(error)
                            return@addSnapshotListener
                        }

                        val hazards =
                            snapshot
                                ?.documents
                                .orEmpty()
                                .mapNotNull { it.toHazard() }
                                .sortedByDescending { it.createdAt }

                        trySend(hazards)

                        repositoryScope.launchSafeCacheWrite {
                            hazardDao.replaceAll(hazards.map { it.toEntity() })
                        }
                    }

            awaitClose { registration.remove() }
        }.catch { emitAll(hazardDao.observeAllActive().map { entities -> entities.map { it.toDomain() } }) }

    override fun observeMyReports(): Flow<List<HazardReport>> =
        callbackFlow {

            val userId = firebaseAuth.currentUser?.uid

            if (userId == null) {
                trySend(emptyList())
                close()
                return@callbackFlow
            }

            val registration =
                firestore
                    .collection(HAZARDS_COLLECTION)
                    .whereEqualTo(USER_ID_FIELD, userId)
                    .addSnapshotListener { snapshot, error ->

                        if (error != null) {
                            close(error)
                            return@addSnapshotListener
                        }

                        trySend(
                            snapshot
                                ?.documents
                                .orEmpty()
                                .mapNotNull { it.toHazard() }
                                .sortedByDescending { it.createdAt }
                        )
                    }

            awaitClose { registration.remove() }
        }

    override suspend fun reportHazard(
        trailId: String,
        type: HazardType,
        description: String,
        latitude: Double,
        longitude: Double
    ) {

        val userId =
            firebaseAuth.currentUser?.uid
                ?: throw IllegalStateException(
                    "You must be signed in to report a hazard."
                )

        require(trailId.isNotBlank()) {
            "Trail ID cannot be empty."
        }

        require(description.isNotBlank()) {
            "Please describe the hazard."
        }

        val data =
            hashMapOf<String, Any>(
                TRAIL_ID_FIELD to trailId,
                USER_ID_FIELD to userId,
                TYPE_FIELD to type.name,
                DESCRIPTION_FIELD to description,
                LATITUDE_FIELD to latitude,
                LONGITUDE_FIELD to longitude,
                STATUS_FIELD to HazardStatus.ACTIVE.name,
                CREATED_AT_FIELD to FieldValue.serverTimestamp()
            )

        firestore
            .collection(HAZARDS_COLLECTION)
            .add(data)
            .await()
    }

    override suspend fun resolveHazard(hazardId: String) {

        firestore
            .collection(HAZARDS_COLLECTION)
            .document(hazardId)
            .update(STATUS_FIELD, HazardStatus.RESOLVED.name)
            .await()
    }

    override suspend fun deleteHazard(hazardId: String) {

        firestore
            .collection(HAZARDS_COLLECTION)
            .document(hazardId)
            .delete()
            .await()
    }

    private fun com.google.firebase.firestore.DocumentSnapshot.toHazard(): HazardReport? {

        val trailId = getString(TRAIL_ID_FIELD) ?: return null

        return HazardReport(
            id = id,
            trailId = trailId,
            userId = getString(USER_ID_FIELD).orEmpty(),
            type = runCatching {
                HazardType.valueOf(getString(TYPE_FIELD).orEmpty())
            }.getOrDefault(HazardType.OTHER),
            description = getString(DESCRIPTION_FIELD).orEmpty(),
            latitude = getDouble(LATITUDE_FIELD) ?: 0.0,
            longitude = getDouble(LONGITUDE_FIELD) ?: 0.0,
            status = runCatching {
                HazardStatus.valueOf(getString(STATUS_FIELD).orEmpty())
            }.getOrDefault(HazardStatus.ACTIVE),
            createdAt = getTimestamp(CREATED_AT_FIELD)?.toDate()?.time ?: 0L
        )
    }

    private companion object {
        const val HAZARDS_COLLECTION = "HazardReports"
        const val TRAIL_ID_FIELD = "trailId"
        const val USER_ID_FIELD = "userId"
        const val TYPE_FIELD = "type"
        const val DESCRIPTION_FIELD = "description"
        const val LATITUDE_FIELD = "latitude"
        const val LONGITUDE_FIELD = "longitude"
        const val STATUS_FIELD = "status"
        const val CREATED_AT_FIELD = "createdAt"
    }
}
