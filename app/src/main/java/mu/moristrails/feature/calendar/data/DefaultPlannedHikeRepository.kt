package mu.moristrails.feature.calendar.data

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
import mu.moristrails.core.data.launchSafeCacheWrite
import kotlinx.coroutines.tasks.await
import mu.moristrails.core.database.PlannedHikeDao
import mu.moristrails.core.database.toDomain
import mu.moristrails.core.database.toEntity
import mu.moristrails.feature.calendar.domain.PlannedHike
import mu.moristrails.feature.calendar.domain.PlannedHikeRepository

@Singleton
class DefaultPlannedHikeRepository @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val plannedHikeDao: PlannedHikeDao
) : PlannedHikeRepository {

    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun observeUpcoming(): Flow<List<PlannedHike>> = callbackFlow {

        val userId = firebaseAuth.currentUser?.uid

        if (userId == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val registration = collection(userId)
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val hikes = snapshot
                    ?.documents
                    .orEmpty()
                    .mapNotNull { it.toPlannedHike() }
                    .sortedBy { it.dateMillis }

                trySend(hikes)

                repositoryScope.launchSafeCacheWrite {
                    hikes.forEach { plannedHikeDao.insert(it.toEntity()) }
                }
            }

        awaitClose { registration.remove() }
    }.catch { emitAll(plannedHikeDao.observeAll().map { entities -> entities.map { it.toDomain() } }) }

    override suspend fun planHike(
        trailId: String,
        trailName: String,
        dateMillis: Long,
        reminderHour: Int
    ): Result<PlannedHike> = runCatching {

        val userId = firebaseAuth.currentUser?.uid
            ?: throw IllegalStateException("You must be signed in to plan a hike.")

        val id = collection(userId).document().id

        val data = hashMapOf<String, Any>(
            TRAIL_ID_FIELD to trailId,
            TRAIL_NAME_FIELD to trailName,
            DATE_MILLIS_FIELD to dateMillis,
            REMINDER_HOUR_FIELD to reminderHour,
            CREATED_AT_FIELD to FieldValue.serverTimestamp()
        )

        collection(userId).document(id).set(data).await()

        val hike = PlannedHike(
            id = id,
            trailId = trailId,
            trailName = trailName,
            dateMillis = dateMillis,
            reminderHour = reminderHour,
            createdAt = System.currentTimeMillis()
        )

        plannedHikeDao.insert(hike.toEntity())

        hike
    }

    override suspend fun cancelHike(id: String): Result<Unit> = runCatching {
        val userId = firebaseAuth.currentUser?.uid
            ?: throw IllegalStateException("You must be signed in to cancel a planned hike.")

        collection(userId).document(id).delete().await()
        plannedHikeDao.deleteById(id)
    }

    override suspend fun getById(id: String): PlannedHike? {
        return plannedHikeDao.getById(id)?.toDomain()
    }

    private fun collection(userId: String) =
        firestore.collection("Users").document(userId).collection(PLANNED_HIKES_COLLECTION)

    private fun com.google.firebase.firestore.DocumentSnapshot.toPlannedHike(): PlannedHike? {
        val trailId = getString(TRAIL_ID_FIELD) ?: return null
        return PlannedHike(
            id = id,
            trailId = trailId,
            trailName = getString(TRAIL_NAME_FIELD).orEmpty(),
            dateMillis = getLong(DATE_MILLIS_FIELD) ?: 0L,
            reminderHour = getLong(REMINDER_HOUR_FIELD)?.toInt() ?: 7,
            createdAt = getTimestamp(CREATED_AT_FIELD)?.toDate()?.time ?: 0L
        )
    }

    private companion object {
        const val PLANNED_HIKES_COLLECTION = "PlannedHikes"
        const val TRAIL_ID_FIELD = "trailId"
        const val TRAIL_NAME_FIELD = "trailName"
        const val DATE_MILLIS_FIELD = "dateMillis"
        const val REMINDER_HOUR_FIELD = "reminderHour"
        const val CREATED_AT_FIELD = "createdAt"
    }
}
