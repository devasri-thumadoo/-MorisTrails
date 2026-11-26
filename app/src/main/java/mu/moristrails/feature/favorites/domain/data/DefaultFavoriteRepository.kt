package mu.moristrails.feature.favorites.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import mu.moristrails.feature.favorites.domain.FavoriteRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultFavoriteRepository @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : FavoriteRepository {

    override fun observeFavoriteTrailIds(): Flow<Set<String>> =
        callbackFlow {

            val userId = firebaseAuth.currentUser?.uid

            if (userId == null) {
                trySend(emptySet())
                close()
                return@callbackFlow
            }

            val registration =
                firestore
                    .collection(FAVORITES_COLLECTION)
                    .whereEqualTo(USER_ID_FIELD, userId)
                    .addSnapshotListener { snapshot, error ->

                        if (error != null) {
                            close(error)
                            return@addSnapshotListener
                        }

                        val trailIds =
                            snapshot
                                ?.documents
                                .orEmpty()
                                .mapNotNull { document ->
                                    document
                                        .getString(TRAIL_ID_FIELD)
                                        ?.takeIf { it.isNotBlank() }
                                }
                                .toSet()

                        trySend(trailIds)
                    }

            awaitClose {
                registration.remove()
            }
        }

    override suspend fun addFavorite(
        trailId: String
    ) {

        val userId = requireUserId()

        require(trailId.isNotBlank()) {
            "Trail ID cannot be empty."
        }

        val data =
            hashMapOf<String, Any>(
                USER_ID_FIELD to userId,
                TRAIL_ID_FIELD to trailId,
                CREATED_AT_FIELD to FieldValue.serverTimestamp()
            )

        firestore
            .collection(FAVORITES_COLLECTION)
            .document(
                createDocumentId(
                    userId = userId,
                    trailId = trailId
                )
            )
            .set(data)
            .await()
    }

    override suspend fun removeFavorite(
        trailId: String
    ) {

        val userId = requireUserId()

        require(trailId.isNotBlank()) {
            "Trail ID cannot be empty."
        }

        firestore
            .collection(FAVORITES_COLLECTION)
            .document(
                createDocumentId(
                    userId = userId,
                    trailId = trailId
                )
            )
            .delete()
            .await()
    }

    override suspend fun toggleFavorite(
        trailId: String
    ) {

        val userId = requireUserId()

        require(trailId.isNotBlank()) {
            "Trail ID cannot be empty."
        }

        val reference =
            firestore
                .collection(FAVORITES_COLLECTION)
                .document(
                    createDocumentId(
                        userId = userId,
                        trailId = trailId
                    )
                )

        val snapshot =
            reference
                .get()
                .await()

        if (snapshot.exists()) {
            reference.delete().await()
        } else {

            val data =
                hashMapOf<String, Any>(
                    USER_ID_FIELD to userId,
                    TRAIL_ID_FIELD to trailId,
                    CREATED_AT_FIELD to FieldValue.serverTimestamp()
                )

            reference
                .set(data)
                .await()
        }
    }

    private fun requireUserId(): String =
        firebaseAuth.currentUser?.uid
            ?: throw IllegalStateException(
                "You must be signed in to manage favourites."
            )

    private fun createDocumentId(
        userId: String,
        trailId: String
    ): String =
        "${userId}_$trailId"

    private companion object {
        const val FAVORITES_COLLECTION = "Favorites"
        const val USER_ID_FIELD = "userId"
        const val TRAIL_ID_FIELD = "trailId"
        const val CREATED_AT_FIELD = "createdAt"
    }
}