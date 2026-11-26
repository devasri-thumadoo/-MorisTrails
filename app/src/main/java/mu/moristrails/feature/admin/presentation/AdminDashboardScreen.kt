package mu.moristrails.feature.admin.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mu.moristrails.feature.hazards.domain.HazardRepository
import mu.moristrails.feature.hazards.domain.HazardReport
import mu.moristrails.feature.trails.domain.Trail
import mu.moristrails.feature.trails.domain.TrailRepository

data class AdminDashboardUiState(
    val trails: List<Trail> = emptyList(),
    val activeHazards: List<HazardReport> = emptyList()
)

@HiltViewModel
class AdminDashboardViewModel @Inject constructor(
    private val trailRepository: TrailRepository,
    private val hazardRepository: HazardRepository
) : ViewModel() {

    val state: StateFlow<AdminDashboardUiState> = combine(
        trailRepository.observeTrails(),
        hazardRepository.observeAllActiveHazards()
    ) { trails, hazards ->
        AdminDashboardUiState(trails = trails, activeHazards = hazards)
    }
        .catch { emit(AdminDashboardUiState()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AdminDashboardUiState())

    fun resolveHazard(id: String) {
        viewModelScope.launch { runCatching { hazardRepository.resolveHazard(id) } }
    }

    fun deleteHazard(id: String) {
        viewModelScope.launch { runCatching { hazardRepository.deleteHazard(id) } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardRoute(
    onBack: () -> Unit,
    onEditTrail: (String?) -> Unit,
    viewModel: AdminDashboardViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Admin dashboard") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { onEditTrail(null) }) {
                Icon(Icons.Rounded.Add, contentDescription = "Add trail")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Active hazard reports (${state.activeHazards.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            if (state.activeHazards.isEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Text("No active hazard reports.", modifier = Modifier.padding(16.dp))
                    }
                }
            } else {
                items(state.activeHazards, key = { it.id }) { hazard ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row {
                                Icon(Icons.Rounded.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                Text("  ${hazard.type.name.replace('_', ' ')}", fontWeight = FontWeight.Bold)
                            }
                            Text(hazard.description, style = MaterialTheme.typography.bodySmall)
                            Text("Trail: ${hazard.trailId}", style = MaterialTheme.typography.bodySmall)
                            Row(modifier = Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { viewModel.resolveHazard(hazard.id) }) { Text("Mark resolved") }
                                OutlinedButton(onClick = { viewModel.deleteHazard(hazard.id) }) { Text("Delete") }
                            }
                        }
                    }
                }
            }

            item {
                Text("Trails (${state.trails.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            items(state.trails, key = { it.id }) { trail ->
                Card(
                    onClick = { onEditTrail(trail.id) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(trail.name, fontWeight = FontWeight.Bold)
                        Text("${trail.difficulty} · ${trail.distanceKm} km", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
