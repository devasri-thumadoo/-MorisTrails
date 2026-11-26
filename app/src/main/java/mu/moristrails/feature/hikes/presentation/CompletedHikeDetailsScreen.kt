package mu.moristrails.feature.hikes.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import mu.moristrails.feature.hikes.domain.CompletedHike
import mu.moristrails.feature.hikes.domain.CompletedHikeRepository
import mu.moristrails.feature.profile.domain.UserProfileRepository
import mu.moristrails.feature.trails.domain.RouteSimplifier
import mu.moristrails.feature.trails.domain.TrailPoint
import mu.moristrails.feature.trails.domain.TrailRepository

data class CompletedHikeDetailsUiState(
    val loading: Boolean = true,
    val hike: CompletedHike? = null,
    val trailName: String = "",
    val error: String? = null,
    val isAdmin: Boolean = false,
    val savingRoute: Boolean = false,
    val routeMessage: String? = null
)

@HiltViewModel
class CompletedHikeDetailsViewModel @Inject constructor(
    private val completedHikeRepository: CompletedHikeRepository,
    private val trailRepository: TrailRepository,
    private val userProfileRepository: UserProfileRepository
) : ViewModel() {

    var state by mutableStateOf(CompletedHikeDetailsUiState())
        private set

    init {
        viewModelScope.launch {
            userProfileRepository.observeUserProfile()
                .catch { emit(null) }
                .collect { profile ->
                    state = state.copy(
                        isAdmin = profile?.role.equals("admin", ignoreCase = true)
                    )
                }
        }
    }

    /**
     * Admin only: replaces the trail's official route (shown on the Map) with
     * this hike's recorded GPS path, cleaned up by RouteSimplifier.
     */
    fun saveAsTrailRoute() {
        val hike = state.hike ?: return
        if (!state.isAdmin || state.savingRoute) return

        val simplified = RouteSimplifier.simplify(
            hike.routePoints.map { TrailPoint(it.latitude, it.longitude) }
        )
        if (simplified.size < 2) {
            state = state.copy(routeMessage = "This hike does not have enough GPS points to save as a route.")
            return
        }

        state = state.copy(savingRoute = true, routeMessage = null)
        viewModelScope.launch {
            val result = trailRepository.updateTrailRoute(hike.trailId, simplified)
            state = state.copy(
                savingRoute = false,
                routeMessage = result.fold(
                    onSuccess = { "Route saved (${simplified.size} points). It now shows on the map." },
                    onFailure = { "Could not save route: ${it.message ?: "unknown error"}" }
                )
            )
        }
    }

    fun load(hikeId: String) {
        viewModelScope.launch {
            val hike = completedHikeRepository.getCompletedHike(hikeId)
            if (hike == null) {
                state = state.copy(loading = false, hike = null, error = "Hike not found.")
                return@launch
            }
            val trail = trailRepository.getTrail(hike.trailId)
            state = state.copy(
                loading = false,
                hike = hike,
                trailName = trail?.name ?: hike.trailId,
                error = null
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompletedHikeDetailsRoute(
    hikeId: String,
    onBack: () -> Unit,
    onAddPhoto: (trailId: String, trailName: String, hikeId: String) -> Unit = { _, _, _ -> },
    viewModel: CompletedHikeDetailsViewModel = hiltViewModel()
) {
    LaunchedEffect(hikeId) { viewModel.load(hikeId) }

    val state = viewModel.state

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.trailName.ifBlank { "Hike details" }) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        when {
            state.loading -> {
                Box(modifier = Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            state.hike == null -> {
                Box(modifier = Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(state.error ?: "Unable to load hike.")
                }
            }
            else -> {
                CompletedHikeDetailsContent(
                    hike = state.hike,
                    trailName = state.trailName,
                    isAdmin = state.isAdmin,
                    savingRoute = state.savingRoute,
                    routeMessage = state.routeMessage,
                    onSaveAsTrailRoute = viewModel::saveAsTrailRoute,
                    modifier = Modifier.padding(padding),
                    onAddPhoto = { onAddPhoto(state.hike.trailId, state.trailName, state.hike.id) }
                )
            }
        }
    }
}

@Composable
private fun CompletedHikeDetailsContent(
    hike: CompletedHike,
    trailName: String,
    isAdmin: Boolean,
    savingRoute: Boolean,
    routeMessage: String?,
    onSaveAsTrailRoute: () -> Unit,
    onAddPhoto: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showConfirm by remember { mutableStateOf(false) }

    if (showConfirm) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showConfirm = false },
            title = { Text("Save as trail route?") },
            text = {
                Text(
                    "This replaces the route shown on the map for \"$trailName\" " +
                        "with the GPS path recorded on this hike. All users will see it."
                )
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    showConfirm = false
                    onSaveAsTrailRoute()
                }) { Text("Save route") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showConfirm = false }) { Text("Cancel") }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        val dateFormat = remember { SimpleDateFormat("EEEE, d MMMM yyyy · HH:mm", Locale.getDefault()) }

        Text(dateFormat.format(Date(hike.completedAt)), style = MaterialTheme.typography.bodyMedium)

        if (hike.routePoints.size >= 2) {
            Card(
                modifier = Modifier.fillMaxWidth().aspectRatio(1.4f),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    val lats = hike.routePoints.map { it.latitude }
                    val lngs = hike.routePoints.map { it.longitude }
                    val minLat = lats.min(); val maxLat = lats.max()
                    val minLng = lngs.min(); val maxLng = lngs.max()
                    val latRange = (maxLat - minLat).takeIf { it > 0.00001 } ?: 0.00001
                    val lngRange = (maxLng - minLng).takeIf { it > 0.00001 } ?: 0.00001

                    val points = hike.routePoints.map { point ->
                        Offset(
                            x = ((point.longitude - minLng) / lngRange * size.width).toFloat(),
                            y = (size.height - (point.latitude - minLat) / latRange * size.height).toFloat()
                        )
                    }
                    for (i in 0 until points.size - 1) {
                        drawLine(color = Color(0xFF2E7D32), start = points[i], end = points[i + 1], strokeWidth = 6f)
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatBlock(modifier = Modifier.weight(1f), label = "Distance", value = "%.2f km".format(hike.distanceKm))
            StatBlock(modifier = Modifier.weight(1f), label = "Duration", value = "${hike.durationMinutes} min")
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatBlock(modifier = Modifier.weight(1f), label = "Elevation gain", value = "${hike.elevationGainM} m")
            StatBlock(
                modifier = Modifier.weight(1f),
                label = "Average pace",
                value = if (hike.averagePaceMinPerKm > 0) "%.1f min/km".format(hike.averagePaceMinPerKm) else "--"
            )
        }

        androidx.compose.material3.OutlinedButton(onClick = onAddPhoto, modifier = Modifier.fillMaxWidth()) {
            Text("Add photo")
        }

        if (isAdmin && hike.routePoints.size >= 2) {
            androidx.compose.material3.Button(
                onClick = { showConfirm = true },
                enabled = !savingRoute,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (savingRoute) {
                    CircularProgressIndicator(modifier = Modifier.padding(end = 8.dp).size(18.dp), strokeWidth = 2.dp)
                }
                Text(if (savingRoute) "Saving route..." else "Save as trail route (admin)")
            }
        }

        routeMessage?.let { message ->
            Text(message, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun StatBlock(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier, shape = RoundedCornerShape(16.dp)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.bodySmall)
        }
    }
}
