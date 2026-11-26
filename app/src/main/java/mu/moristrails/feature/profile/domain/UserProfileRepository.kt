package mu.moristrails.feature.profile.domain

import kotlinx.coroutines.flow.Flow
import mu.moristrails.feature.auth.domain.AuthUser

data class UserProfile(
    val uid: String,
    val displayName: String,
    val email: String,
    val profileImageUrl: String,
    val role: String
)

interface UserProfileRepository {
    suspend fun ensureProfile(user: AuthUser): Result<Unit>
    fun observeUserProfile(): Flow<UserProfile?>
    suspend fun updateProfileImage(url: String): Result<Unit>
}
