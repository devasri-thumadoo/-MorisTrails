package mu.moristrails.feature.auth.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import mu.moristrails.BuildConfig
import mu.moristrails.feature.auth.domain.AuthRepository
import mu.moristrails.feature.auth.domain.AuthUser

@Singleton
class DefaultAuthRepository @Inject constructor() : AuthRepository {

    private val state = MutableStateFlow<AuthUser?>(null)
    override val currentUser: Flow<AuthUser?> = state.asStateFlow()

    override val isFirebaseConfigured: Boolean = listOf(
        BuildConfig.FIREBASE_API_KEY,
        BuildConfig.FIREBASE_APP_ID,
        BuildConfig.FIREBASE_PROJECT_ID
    ).all { it.isNotBlank() }

    private val auth: FirebaseAuth? = if (isFirebaseConfigured) {
        FirebaseAuth.getInstance().also { firebaseAuth ->
            state.value = firebaseAuth.currentUser?.toDomain()
            firebaseAuth.addAuthStateListener {
                state.value = it.currentUser?.toDomain()
            }
        }
    } else {
        null
    }

    override suspend fun signIn(email: String, password: String): Result<AuthUser> = runCatching {
        val user = requireNotNull(
            requireConfigured().signInWithEmailAndPassword(email, password).await().user
        )
        user.toDomain().also { state.value = it }
    }

    override suspend fun register(
        name: String,
        email: String,
        password: String
    ): Result<AuthUser> = runCatching {
        val user = requireNotNull(
            requireConfigured().createUserWithEmailAndPassword(email, password).await().user
        )
        user.updateProfile(
            UserProfileChangeRequest.Builder().setDisplayName(name).build()
        ).await()
        user.toDomain().copy(displayName = name).also { state.value = it }
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> = runCatching {
        requireConfigured().sendPasswordResetEmail(email).await()
    }

    override suspend fun signInWithGoogleIdToken(idToken: String): Result<AuthUser> = runCatching {
        val result = requireConfigured().signInWithCredential(
            GoogleAuthProvider.getCredential(idToken, null)
        ).await()
        requireNotNull(result.user).toDomain().also { state.value = it }
    }

    override suspend fun signOut() {
        auth?.signOut()
        state.value = null
    }

    private fun requireConfigured(): FirebaseAuth = auth ?: error(
        "Firebase is not configured. Check google-services.json and local.properties."
    )

    private fun com.google.firebase.auth.FirebaseUser.toDomain() = AuthUser(
        id = uid,
        email = email.orEmpty(),
        displayName = displayName.orEmpty().ifBlank {
            email.orEmpty().substringBefore('@')
        }
    )
}
