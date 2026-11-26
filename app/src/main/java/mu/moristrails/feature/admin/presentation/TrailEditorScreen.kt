package mu.moristrails.feature.admin.presentation

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch
import mu.moristrails.feature.storage.domain.StorageRepository
import mu.moristrails.feature.trails.domain.Trail
import mu.moristrails.feature.trails.domain.TrailPoint
import mu.moristrails.feature.trails.domain.TrailRepository

data class TrailEditorUiState(
    val trailId: String = "",
    val name: String = "",
    val description: String = "",
    val difficulty: String = "Moderate",
    val distanceKm: String = "0",
    val durationMinutes: String = "0",
    val elevationGainM: String = "0",
    val highestElevationM: String = "0",
    val location: String = "",
    val latitude: String = "0",
    val longitude: String = "0",
    val familyFriendly: Boolean = false,
    val dogFriendly: Boolean = false,
    val wheelchairAccessible: Boolean = false,
    val imageUrl: String = "",
    /** One "latitude,longitude" waypoint per line, trailhead to end point. */
    val routePointsText: String = "",
    val loading: Boolean = false,
    val saving: Boolean = false,
    val error: String? = null,
    val saved: Boolean = false
)

@HiltViewModel
class TrailEditorViewModel @Inject constructor(
    private val trailRepository: TrailRepository,
    private val storageRepository: StorageRepository
) : ViewModel() {

    var state by mutableStateOf(TrailEditorUiState())
        private set

    fun load(trailId: String?) {
        if (trailId.isNullOrBlank()) {
            state = TrailEditorUiState()
            return
        }
        state = state.copy(loading = true)
        viewModelScope.launch {
            val trail = trailRepository.getTrail(trailId)
            state = if (trail != null) trail.toUiState() else state.copy(loading = false, error = "Trail not found.")
        }
    }

    fun update(transform: (TrailEditorUiState) -> TrailEditorUiState) {
        state = transform(state)
    }

    fun uploadImage(uri: Uri) {
        viewModelScope.launch {
            val trailId = state.trailId.ifBlank { "new_${System.currentTimeMillis()}" }
            storageRepository.uploadTrailImage(trailId, uri)
                .onSuccess { url -> state = state.copy(imageUrl = url, trailId = if (state.trailId.isBlank()) trailId else state.trailId) }
                .onFailure { throwable -> state = state.copy(error = throwable.message ?: "Unable to upload image.") }
        }
    }

    fun save(onSaved: () -> Unit) {
        val trail = state.toDomainOrNull() ?: run {
            state = state.copy(error = "Please fill in name, location and difficulty.")
            return
        }

        state = state.copy(saving = true, error = null)

        viewModelScope.launch {
            trailRepository.saveTrail(trail)
                .onSuccess {
                    state = state.copy(saving = false, saved = true)
                    onSaved()
                }
                .onFailure { throwable ->
                    state = state.copy(saving = false, error = throwable.message ?: "Unable to save trail.")
                }
        }
    }

    private fun Trail.toUiState() = TrailEditorUiState(
        trailId = id,
        name = name,
        description = description,
        difficulty = difficulty,
        distanceKm = distanceKm.toString(),
        durationMinutes = durationMinutes.toString(),
        elevationGainM = elevationGainM.toString(),
        highestElevationM = highestElevationM.toString(),
        location = location,
        latitude = latitude.toString(),
        longitude = longitude.toString(),
        familyFriendly = familyFriendly,
        dogFriendly = dogFriendly,
        wheelchairAccessible = wheelchairAccessible,
        imageUrl = imageUrl,
        routePointsText = routePoints.joinToString("\n") { "${it.latitude},${it.longitude}" },
        loading = false
    )

    private fun TrailEditorUiState.toDomainOrNull(): Trail? {
        if (name.isBlank() || location.isBlank() || difficulty.isBlank()) return null

        return Trail(
            id = trailId,
            name = name,
            description = description,
            difficulty = difficulty,
            distanceKm = distanceKm.toDoubleOrNull() ?: 0.0,
            durationMinutes = durationMinutes.toIntOrNull() ?: 0,
            elevationGainM = elevationGainM.toIntOrNull() ?: 0,
            highestElevationM = highestElevationM.toIntOrNull() ?: 0,
            location = location,
            sceneryTypes = emptyList(),
            familyFriendly = familyFriendly,
            dogFriendly = dogFriendly,
            wheelchairAccessible = wheelchairAccessible,
            averageRating = 0.0,
            reviewCount = 0,
            popularityScore = 0,
            latitude = latitude.toDoubleOrNull() ?: 0.0,
            longitude = longitude.toDoubleOrNull() ?: 0.0,
            imageUrl = imageUrl,
            routePoints = routePointsText.lines()
                .mapNotNull { line ->
                    val parts = line.split(",").map { it.trim() }
                    if (parts.size != 2) return@mapNotNull null
                    val lat = parts[0].toDoubleOrNull()
                    val lng = parts[1].toDoubleOrNull()
                    if (lat != null && lng != null) TrailPoint(lat, lng) else null
                }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrailEditorRoute(
    trailId: String?,
    onBack: () -> Unit,
    viewModel: TrailEditorViewModel = hiltViewModel()
) {
    LaunchedEffect(trailId) { viewModel.load(trailId) }

    val state = viewModel.state

    val imageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri -> uri?.let(viewModel::uploadImage) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (trailId == null) "Add trail" else "Edit trail") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                value = state.name,
                onValueChange = { v -> viewModel.update { it.copy(name = v) } },
                label = { Text("Name") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.location,
                onValueChange = { v -> viewModel.update { it.copy(location = v) } },
                label = { Text("Location") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.description,
                onValueChange = { v -> viewModel.update { it.copy(description = v) } },
                label = { Text("Description") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )
            OutlinedTextField(
                value = state.difficulty,
                onValueChange = { v -> viewModel.update { it.copy(difficulty = v) } },
                label = { Text("Difficulty (Easy / Moderate / Hard)") },
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = state.distanceKm,
                    onValueChange = { v -> viewModel.update { it.copy(distanceKm = v) } },
                    label = { Text("Distance (km)") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = state.durationMinutes,
                    onValueChange = { v -> viewModel.update { it.copy(durationMinutes = v) } },
                    label = { Text("Duration (min)") },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = state.elevationGainM,
                    onValueChange = { v -> viewModel.update { it.copy(elevationGainM = v) } },
                    label = { Text("Elevation gain (m)") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = state.highestElevationM,
                    onValueChange = { v -> viewModel.update { it.copy(highestElevationM = v) } },
                    label = { Text("Highest elevation (m)") },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = state.latitude,
                    onValueChange = { v -> viewModel.update { it.copy(latitude = v) } },
                    label = { Text("Latitude") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = state.longitude,
                    onValueChange = { v -> viewModel.update { it.copy(longitude = v) } },
                    label = { Text("Longitude") },
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = state.routePointsText,
                onValueChange = { v -> viewModel.update { it.copy(routePointsText = v) } },
                label = { Text("Route waypoints (one \"lat,lng\" per line, trailhead to end)") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 4
            )

            SwitchOption("Family friendly", state.familyFriendly) { v -> viewModel.update { it.copy(familyFriendly = v) } }
            SwitchOption("Dog friendly", state.dogFriendly) { v -> viewModel.update { it.copy(dogFriendly = v) } }
            SwitchOption("Wheelchair accessible", state.wheelchairAccessible) { v -> viewModel.update { it.copy(wheelchairAccessible = v) } }

            OutlinedButton(onClick = { imageLauncher.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                Text(if (state.imageUrl.isBlank()) "Upload trail image" else "Replace trail image")
            }

            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            Button(
                onClick = { viewModel.save(onBack) },
                enabled = !state.saving,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state.saving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text("Save trail")
                }
            }
        }
    }
}

@Composable
private fun SwitchOption(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
