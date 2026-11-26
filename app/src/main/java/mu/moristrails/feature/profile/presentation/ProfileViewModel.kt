package mu.moristrails.feature.profile.presentation

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import mu.moristrails.feature.auth.domain.AuthRepository
import mu.moristrails.feature.badges.domain.Badge
import mu.moristrails.feature.badges.domain.BadgeCatalog
import mu.moristrails.feature.badges.domain.BadgeStats
import mu.moristrails.feature.favorites.domain.FavoriteRepository
import mu.moristrails.feature.hikes.domain.CompletedHikeRepository
import mu.moristrails.feature.profile.domain.UserProfileRepository
import mu.moristrails.feature.storage.domain.StorageRepository
import mu.moristrails.feature.trails.domain.TrailRepository

data class ProfileStats(
    val hikesCompleted: Int = 0,
    val uniqueTrailsHiked: Int = 0,
    val favoriteTrails: Int = 0,
    val totalDurationMinutes: Int = 0,
    val totalDistanceKm: Double = 0.0,
    val totalElevationGainM: Int = 0
)

data class ProfileUiState(
    val loading: Boolean = true,
    val displayName: String = "",
    val email: String = "",
    val role: String = "user",
    val profileImageUrl: String = "",
    val stats: ProfileStats = ProfileStats(),
    val badges: List<Badge> = emptyList(),
    val error: String? = null,
    val avatarUploading: Boolean = false,
    val avatarError: String? = null
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userProfileRepository: UserProfileRepository,
    private val completedHikeRepository: CompletedHikeRepository,
    private val favoriteRepository: FavoriteRepository,
    private val trailRepository: TrailRepository,
    private val storageRepository: StorageRepository
) : ViewModel() {

    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    init {
        observeProfile()
    }

    fun uploadAvatar(uri: Uri) {
        _state.value = _state.value.copy(avatarUploading = true, avatarError = null)
        viewModelScope.launch {
            storageRepository.uploadProfileImage(uri)
                .mapCatching { url ->
                    userProfileRepository.updateProfileImage(url).getOrThrow()
                    url
                }
                .onSuccess {
                    _state.value = _state.value.copy(avatarUploading = false)
                }
                .onFailure { throwable ->
                    _state.value = _state.value.copy(
                        avatarUploading = false,
                        avatarError = throwable.message ?: "Unable to upload photo."
                    )
                }
        }
    }

    private fun observeProfile() {
        viewModelScope.launch {
            combine(
                authRepository.currentUser,
                userProfileRepository.observeUserProfile(),
                completedHikeRepository.observeCompletedHikes(),
                favoriteRepository.observeFavoriteTrailIds(),
                trailRepository.observeTrails()
            ) { authUser, profile, completedHikes, favoriteTrailIds, trails ->
                val trailsById = trails.associateBy { it.id }

                val totalDurationMinutes = completedHikes.sumOf { it.durationMinutes }
                val totalDistanceKm = completedHikes.sumOf { hike ->
                    trailsById[hike.trailId]?.distanceKm ?: 0.0
                }
                val totalElevationGainM = completedHikes.sumOf { hike ->
                    trailsById[hike.trailId]?.elevationGainM ?: 0
                }

                val uniqueTrailsHiked = completedHikes.map { it.trailId }.distinct().size
                val roundedDistanceKm = (totalDistanceKm * 10.0).roundToInt() / 10.0

                ProfileUiState(
                    loading = false,
                    displayName = profile?.displayName?.takeIf { it.isNotBlank() }
                        ?: authUser?.displayName.orEmpty(),
                    email = profile?.email?.takeIf { it.isNotBlank() }
                        ?: authUser?.email.orEmpty(),
                    role = profile?.role ?: "user",
                    profileImageUrl = profile?.profileImageUrl.orEmpty(),
                    stats = ProfileStats(
                        hikesCompleted = completedHikes.size,
                        uniqueTrailsHiked = uniqueTrailsHiked,
                        favoriteTrails = favoriteTrailIds.size,
                        totalDurationMinutes = totalDurationMinutes,
                        totalDistanceKm = roundedDistanceKm,
                        totalElevationGainM = totalElevationGainM
                    ),
                    badges = BadgeCatalog.evaluate(
                        BadgeStats(
                            hikesCompleted = completedHikes.size,
                            uniqueTrailsHiked = uniqueTrailsHiked,
                            totalDistanceKm = roundedDistanceKm,
                            totalElevationGainM = totalElevationGainM
                        )
                    )
                )
            }
                .catch { throwable ->
                    _state.value = ProfileUiState(
                        loading = false,
                        error = throwable.message ?: "Unable to load your profile."
                    )
                }
                .collect { uiState ->
                    _state.value = uiState
                }
        }
    }
}
