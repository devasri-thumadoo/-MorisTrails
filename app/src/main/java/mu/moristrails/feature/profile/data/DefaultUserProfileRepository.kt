package mu.moristrails.feature.profile.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import mu.moristrails.feature.auth.domain.AuthUser
import mu.moristrails.feature.profile.domain.UserProfile
import mu.moristrails.feature.profile.domain.UserProfileRepository

@Singleton
class DefaultUserProfileRepository @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : UserProfileRepository {

    override suspend fun ensureProfile(user: AuthUser): Result<Unit> = runCatching {
        val data = mapOf(
            "uid" to user.id,
            "email" to user.email,
            "displayName" to user.displayName,
            "profileImageUrl" to "",
            "role" to "user",
            "updatedAt" to FieldValue.serverTimestamp()
        )

        firestore.collection(USERS_COLLECTION)
            .document(user.id)
            .set(data, SetOptions.merge())
            .await()
    }

    override fun observeUserProfile(): Flow<UserProfile?> = callbackFlow {
        val userId = firebaseAuth.currentUser?.uid

        if (userId == null) {
            trySend(null)
            close()
            return@callbackFlow
        }

        val registration = firestore.collection(USERS_COLLECTION)
            .document(userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val profile = snapshot?.takeIf { it.exists() }?.let { document ->
                    UserProfile(
                        uid = userId,
                        displayName = document.getString(DISPLAY_NAME_FIELD).orEmpty(),
                        email = document.getString(EMAIL_FIELD).orEmpty(),
                        profileImageUrl = document.getString(PROFILE_IMAGE_URL_FIELD).orEmpty(),
                        role = document.getString(ROLE_FIELD)?.takeIf { it.isNotBlank() } ?: "user"
                    )
                }

                trySend(profile)
            }

        awaitClose { registration.remove() }
    }

    override suspend fun updateProfileImage(url: String): Result<Unit> = runCatching {
        val userId = firebaseAuth.currentUser?.uid
            ?: throw IllegalStateException("You must be signed in to update your profile photo.")

        firestore.collection(USERS_COLLECTION)
            .document(userId)
            .set(
                mapOf(
                    PROFILE_IMAGE_URL_FIELD to url,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )
            .await()
    }

    private companion object {
        const val USERS_COLLECTION = "Users"
        const val DISPLAY_NAME_FIELD = "displayName"
        const val EMAIL_FIELD = "email"
        const val PROFILE_IMAGE_URL_FIELD = "profileImageUrl"
        const val ROLE_FIELD = "role"
    }
}
