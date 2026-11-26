package mu.moristrails.feature.explore.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import mu.moristrails.feature.trails.domain.Trail
import mu.moristrails.feature.trails.domain.TrailRepository

enum class SortOption(val label: String) {
    POPULARITY("Popular"),
    RATING("Top rated"),
    DISTANCE_ASC("Shortest"),
    DISTANCE_DESC("Longest"),
    DURATION_ASC("Quickest")
}

data class ExploreFilters(
    val difficulties: Set<String> = emptySet(),
    val familyFriendly: Boolean = false,
    val dogFriendly: Boolean = false,
    val wheelchairAccessible: Boolean = false,
    val sort: SortOption = SortOption.POPULARITY
)

data class ExploreUiState(
    val loading: Boolean = true,
    val allTrails: List<Trail> = emptyList(),
    val query: String = "",
    val filters: ExploreFilters = ExploreFilters(),
    val error: String? = null
) {
    val availableDifficulties: List<String>
        get() = allTrails.map { it.difficulty }.distinct().sorted()

    val results: List<Trail>
        get() {
            var trails = allTrails.asSequence()

            if (query.isNotBlank()) {
                trails = trails.filter { trail ->
                    trail.name.contains(query, ignoreCase = true) ||
                        trail.location.contains(query, ignoreCase = true) ||
                        trail.sceneryTypes.any { it.contains(query, ignoreCase = true) }
                }
            }

            if (filters.difficulties.isNotEmpty()) {
                trails = trails.filter { it.difficulty in filters.difficulties }
            }
            if (filters.familyFriendly) {
                trails = trails.filter { it.familyFriendly }
            }
            if (filters.dogFriendly) {
                trails = trails.filter { it.dogFriendly }
            }
            if (filters.wheelchairAccessible) {
                trails = trails.filter { it.wheelchairAccessible }
            }

            val sorted = when (filters.sort) {
                SortOption.POPULARITY -> trails.sortedByDescending { it.popularityScore }
                SortOption.RATING -> trails.sortedByDescending { it.averageRating }
                SortOption.DISTANCE_ASC -> trails.sortedBy { it.distanceKm }
                SortOption.DISTANCE_DESC -> trails.sortedByDescending { it.distanceKm }
                SortOption.DURATION_ASC -> trails.sortedBy { it.durationMinutes }
            }

            return sorted.toList()
        }
}

@HiltViewModel
class ExploreViewModel @Inject constructor(
    private val trailRepository: TrailRepository
) : ViewModel() {

    var state by mutableStateOf(ExploreUiState())
        private set

    init {
        viewModelScope.launch {
            trailRepository.observeTrails()
                .catch { throwable ->
                    state = state.copy(loading = false, error = throwable.message ?: "Unable to load trails.")
                }
                .collect { trails ->
                    state = state.copy(loading = false, allTrails = trails, error = null)
                }
        }
    }

    fun updateQuery(value: String) {
        state = state.copy(query = value)
    }

    fun toggleDifficulty(difficulty: String) {
        val current = state.filters.difficulties
        val updated = if (difficulty in current) current - difficulty else current + difficulty
        state = state.copy(filters = state.filters.copy(difficulties = updated))
    }

    fun toggleFamilyFriendly() {
        state = state.copy(filters = state.filters.copy(familyFriendly = !state.filters.familyFriendly))
    }

    fun toggleDogFriendly() {
        state = state.copy(filters = state.filters.copy(dogFriendly = !state.filters.dogFriendly))
    }

    fun toggleWheelchairAccessible() {
        state = state.copy(filters = state.filters.copy(wheelchairAccessible = !state.filters.wheelchairAccessible))
    }

    fun setSort(option: SortOption) {
        state = state.copy(filters = state.filters.copy(sort = option))
    }

    fun clearFilters() {
        state = state.copy(filters = ExploreFilters(), query = "")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreRoute(
    onTrailSelected: (String) -> Unit,
    viewModel: ExploreViewModel = hiltViewModel()
) {
    val state = viewModel.state

    Scaffold(
        topBar = { TopAppBar(title = { Text("Explore") }) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = viewModel::updateQuery,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    label = { Text("Search trails, locations or scenery") },
                    singleLine = true
                )
            }

            item {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.FilterList, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                    Text("Filters", fontWeight = FontWeight.Bold)
                }
            }

            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.availableDifficulties) { difficulty ->
                        FilterChip(
                            selected = difficulty in state.filters.difficulties,
                            onClick = { viewModel.toggleDifficulty(difficulty) },
                            label = { Text(difficulty) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = state.filters.familyFriendly,
                            onClick = viewModel::toggleFamilyFriendly,
                            label = { Text("Family friendly") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = state.filters.dogFriendly,
                            onClick = viewModel::toggleDogFriendly,
                            label = { Text("Dog friendly") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = state.filters.wheelchairAccessible,
                            onClick = viewModel::toggleWheelchairAccessible,
                            label = { Text("Wheelchair accessible") }
                        )
                    }
                }
            }

            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(SortOption.entries) { option ->
                        FilterChip(
                            selected = state.filters.sort == option,
                            onClick = { viewModel.setSort(option) },
                            label = { Text(option.label) }
                        )
                    }
                }
            }

            item {
                Text(
                    text = "${state.results.size} trail${if (state.results.size == 1) "" else "s"} found",
                    modifier = Modifier.padding(horizontal = 20.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (state.loading) {
                item {
                    Card(modifier = Modifier.padding(horizontal = 20.dp).fillMaxWidth()) {
                        Text("Loading trails...", modifier = Modifier.padding(20.dp))
                    }
                }
            } else if (state.results.isEmpty()) {
                item {
                    Card(modifier = Modifier.padding(horizontal = 20.dp).fillMaxWidth()) {
                        Text(
                            "No trails match your filters. Try clearing some.",
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(state.results, key = { it.id }) { trail ->
                    ExploreTrailCard(
                        trail = trail,
                        onClick = { onTrailSelected(trail.id) },
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ExploreTrailCard(
    trail: Trail,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(trail.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            Text(trail.location, style = MaterialTheme.typography.bodySmall)
            Text(
                "${trail.difficulty} · ${trail.distanceKm} km · ${trail.durationLabel} · ★ ${trail.averageRating}",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
