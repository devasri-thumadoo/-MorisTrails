package mu.moristrails.feature.reviews.data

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
import mu.moristrails.core.database.ReviewDao
import mu.moristrails.core.database.toDomain
import mu.moristrails.core.database.toEntity
import mu.moristrails.feature.reviews.domain.Review
import mu.moristrails.feature.reviews.domain.ReviewRepository

/**
 * Offline strategy mirrors [mu.moristrails.feature.trails.data.DefaultTrailRepository]:
 * Firestore is authoritative, every successful read is written through to Room, and a
 * listener failure (e.g. no connectivity) falls back to the last cached list for that trail.
 */
@Singleton
class DefaultReviewRepository @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val reviewDao: ReviewDao
) : ReviewRepository {

    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun observeReviews(
        trailId: String
    ): Flow<List<Review>> =
        callbackFlow {

            val registration =
                firestore
                    .collection(REVIEWS_COLLECTION)
                    .whereEqualTo(TRAIL_ID_FIELD, trailId)
                    .addSnapshotListener { snapshot, error ->

                        if (error != null) {
                            close(error)
                            return@addSnapshotListener
                        }

                        val reviews =
                            snapshot
                                ?.documents
                                .orEmpty()
                                .mapNotNull { it.toReview() }
                                .sortedByDescending { it.updatedAt }

                        trySend(reviews)

                        repositoryScope.launchSafeCacheWrite {
                            reviewDao.replaceForTrail(trailId, reviews.map { it.toEntity() })
                        }
                    }

            awaitClose {
                registration.remove()
            }
        }.catch { emitAll(reviewDao.observeForTrail(trailId).map { entities -> entities.map { it.toDomain() } }) }

    override fun observeMyReview(
        trailId: String
    ): Flow<Review?> =
        callbackFlow {

            val userId = firebaseAuth.currentUser?.uid

            if (userId == null) {
                trySend(null)
                close()
                return@callbackFlow
            }

            val registration =
                firestore
                    .collection(REVIEWS_COLLECTION)
                    .document(documentId(trailId, userId))
                    .addSnapshotListener { snapshot, error ->

                        if (error != null) {
                            close(error)
                            return@addSnapshotListener
                        }

                        trySend(
                            snapshot?.takeIf { it.exists() }?.toReview()
                        )
                    }

            awaitClose {
                registration.remove()
            }
        }

    override suspend fun submitReview(
        trailId: String,
        rating: Int,
        comment: String
    ) {

        val user =
            firebaseAuth.currentUser
                ?: throw IllegalStateException(
                    "You must be signed in to leave a review."
                )

        require(trailId.isNotBlank()) {
            "Trail ID cannot be empty."
        }

        require(rating in 1..5) {
            "Rating must be between 1 and 5."
        }

        val reference =
            firestore
                .collection(REVIEWS_COLLECTION)
                .document(documentId(trailId, user.uid))

        val existing =
            reference.get().await()

        val data =
            hashMapOf<String, Any>(
                TRAIL_ID_FIELD to trailId,
                USER_ID_FIELD to user.uid,
                USER_DISPLAY_NAME_FIELD to (user.displayName ?: "MorisTrails hiker"),
                RATING_FIELD to rating,
                COMMENT_FIELD to comment,
                UPDATED_AT_FIELD to FieldValue.serverTimestamp()
            )

        if (!existing.exists()) {
            data[CREATED_AT_FIELD] = FieldValue.serverTimestamp()
        }

        reference.set(data, com.google.firebase.firestore.SetOptions.merge()).await()
    }

    override suspend fun deleteReview(trailId: String) {

        val userId =
            firebaseAuth.currentUser?.uid
                ?: throw IllegalStateException(
                    "You must be signed in to delete a review."
                )

        firestore
            .collection(REVIEWS_COLLECTION)
            .document(documentId(trailId, userId))
            .delete()
            .await()
    }

    private fun documentId(trailId: String, userId: String) =
        "${trailId}_$userId"

    private fun com.google.firebase.firestore.DocumentSnapshot.toReview(): Review? {

        val trailId = getString(TRAIL_ID_FIELD) ?: return null

        return Review(
            id = id,
            trailId = trailId,
            userId = getString(USER_ID_FIELD).orEmpty(),
            userDisplayName = getString(USER_DISPLAY_NAME_FIELD).orEmpty(),
            rating = getLong(RATING_FIELD)?.toInt() ?: 0,
            comment = getString(COMMENT_FIELD).orEmpty(),
            createdAt = getTimestamp(CREATED_AT_FIELD)?.toDate()?.time ?: 0L,
            updatedAt = getTimestamp(UPDATED_AT_FIELD)?.toDate()?.time ?: 0L
        )
    }

    private companion object {
        const val REVIEWS_COLLECTION = "Reviews"
        const val TRAIL_ID_FIELD = "trailId"
        const val USER_ID_FIELD = "userId"
        const val USER_DISPLAY_NAME_FIELD = "userDisplayName"
        const val RATING_FIELD = "rating"
        const val COMMENT_FIELD = "comment"
        const val CREATED_AT_FIELD = "createdAt"
        const val UPDATED_AT_FIELD = "updatedAt"
    }
}
