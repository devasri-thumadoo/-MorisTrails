package mu.moristrails.feature.hikes.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import mu.moristrails.feature.hikes.domain.CompletedHike
import mu.moristrails.feature.hikes.domain.CompletedHikeRepository
import mu.moristrails.feature.trails.domain.TrailRepository

data class CompletedHikeItem(
    val id: String,
    val trailId: String,
    val trailName: String,
    val startedAt: Long,
    val completedAt: Long,
    val durationMinutes: Int
)

data class CompletedHikesUiState(
    val loading: Boolean = true,
    val hikes: List<CompletedHikeItem> = emptyList(),
    val error: String? = null
)

@HiltViewModel
class CompletedHikesViewModel @Inject constructor(
    private val completedHikeRepository: CompletedHikeRepository,
    private val trailRepository: TrailRepository
) : ViewModel() {

    var state =
        androidx.compose.runtime.mutableStateOf(
            CompletedHikesUiState()
        )
        private set

    init {
        observeCompletedHikes()
    }

    private fun observeCompletedHikes() {

        viewModelScope.launch {

            completedHikeRepository
                .observeCompletedHikes()
                .catch { throwable ->

                    state.value =
                        CompletedHikesUiState(
                            loading = false,
                            error =
                                throwable.message
                                    ?: "Unable to load completed hikes."
                        )
                }
                .collect { completedHikes ->

                    val items =
                        completedHikes.map { hike ->

                            hike.toUiItem()
                        }

                    state.value =
                        CompletedHikesUiState(
                            loading = false,
                            hikes = items,
                            error = null
                        )
                }
        }
    }

    private suspend fun CompletedHike.toUiItem():
            CompletedHikeItem {

        val trail =
            runCatching {
                trailRepository.getTrail(
                    trailId
                )
            }.getOrNull()

        return CompletedHikeItem(
            id = id,
            trailId = trailId,
            trailName =
                trail?.name
                    ?: trailId
                        .replace("_", " ")
                        .split(" ")
                        .joinToString(" ") { word ->
                            word.replaceFirstChar {
                                it.uppercase()
                            }
                        },
            startedAt = startedAt,
            completedAt = completedAt,
            durationMinutes = durationMinutes
        )
    }
}