package mu.moristrails.feature.hikes.presentation

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import mu.moristrails.feature.hikes.domain.CompletedHikeRepository
import mu.moristrails.feature.hikes.tracking.HikeSessionState
import mu.moristrails.feature.hikes.tracking.HikeTrackingManager
import mu.moristrails.feature.hikes.tracking.HikeTrackingService
import mu.moristrails.feature.trails.domain.Trail
import mu.moristrails.feature.trails.domain.TrailRepository
import kotlin.math.cos

@HiltViewModel
class HikeTrackingViewModel @Inject constructor(
    val trackingManager: HikeTrackingManager,
    private val completedHikeRepository: CompletedHikeRepository,
    private val trailRepository: TrailRepository
) : ViewModel() {

    /** The trail being hiked: gives the real name and the planned route to follow. */
    var trail by mutableStateOf<Trail?>(null)
        private set

    fun loadTrail(trailId: String) {
        if (trail?.id == trailId) return
        viewModelScope.launch {
            trail = runCatching { trailRepository.getTrail(trailId) }.getOrNull()
        }
    }

    var saving by mutableStateOf(false)
        private set

    var saveError by mutableStateOf<String?>(null)
        private set

    fun finishHike(onSaved: () -> Unit) {

        val finalState = trackingManager.stop()

        if (finalState.startedAt == 0L) {
            onSaved()
            return
        }

        saving = true

        viewModelScope.launch {

            runCatching {
                completedHikeRepository.saveCompletedHike(
                    trailId = finalState.trailId.orEmpty(),
                    startedAt = finalState.startedAt,
                    completedAt = System.currentTimeMillis(),
                    distanceKm = finalState.distanceKm,
                    elevationGainM = finalState.elevationGainMeters.toInt(),
                    routePoints = finalState.path
                )
            }
                .onSuccess {
                    saving = false
                    trackingManager.reset()
                    onSaved()
                }
                .onFailure { throwable ->
                    saving = false
                    saveError = throwable.message ?: "Unable to save this hike."
                }
        }
    }

    fun discardHike(onDiscarded: () -> Unit) {
        trackingManager.stop()
        trackingManager.reset()
        onDiscarded()
    }
}

private val requiredLocationPermissions = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION
)

@Composable
fun HikeTrackingRoute(
    trailId: String,
    trailName: String,
    onFinished: () -> Unit,
    viewModel: HikeTrackingViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val state by viewModel.trackingManager.state.collectAsState()

    var permissionDenied by remember { mutableStateOf(false) }

    LaunchedEffect(trailId) { viewModel.loadTrail(trailId) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results.values.any { it }
        if (granted) {
            HikeTrackingService.start(context, trailId)
        } else {
            permissionDenied = true
        }
    }

    val hasPermission = requiredLocationPermissions.any {
        androidx.core.content.ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

    LaunchedEffect(Unit) {
        if (!state.isTracking) {
            if (hasPermission) {
                HikeTrackingService.start(context, trailId)
            } else {
                permissionLauncher.launch(requiredLocationPermissions)
            }
        }
    }

    LaunchedEffect(state.isTracking, state.isPaused) {
        while (state.isTracking && !state.isPaused) {
            delay(1000)
            viewModel.trackingManager.tick()
        }
    }

    Scaffold { padding ->
        when {
            permissionDenied && !hasPermission -> {
                PermissionRationale(
                    modifier = Modifier.padding(padding),
                    onRetry = { permissionLauncher.launch(requiredLocationPermissions) },
                    onCancel = onFinished
                )
            }

            !state.isTracking && !state.hasGpsFix && state.startedAt == 0L -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            else -> {
                HikeTrackingContent(
                    trailName = viewModel.trail?.name?.takeIf { it.isNotBlank() } ?: trailName,
                    plannedRoute = viewModel.trail?.routePoints.orEmpty()
                        .map { LatLngPoint(it.latitude, it.longitude) },
                    state = state,
                    saving = viewModel.saving,
                    saveError = viewModel.saveError,
                    onPause = viewModel.trackingManager::pause,
                    onResume = viewModel.trackingManager::resume,
                    onFinish = {
                        HikeTrackingService.stop(context)
                        viewModel.finishHike(onFinished)
                    },
                    onDiscard = {
                        HikeTrackingService.stop(context)
                        viewModel.discardHike(onFinished)
                    },
                    modifier = Modifier.padding(padding)
                )
            }
        }
    }
}

@Composable
private fun PermissionRationale(
    onRetry: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "Location access needed",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "MorisTrails needs location access to record your route, distance and elevation while you hike.",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(20.dp))
        Button(onClick = onRetry) { Text("Grant location access") }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onCancel) { Text("Cancel") }
    }
}

@Composable
private fun HikeTrackingContent(
    trailName: String,
    plannedRoute: List<LatLngPoint>,
    state: HikeSessionState,
    saving: Boolean,
    saveError: String?,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onFinish: () -> Unit,
    onDiscard: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(trailName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        RoutePathCanvas(
            plannedRoute = plannedRoute,
            walkedPath = state.path.map { LatLngPoint(it.latitude, it.longitude) }
        )

        if (plannedRoute.size >= 2) {
            Text(
                "Light line: trail route · Dark line: your path",
                style = MaterialTheme.typography.bodySmall
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatTile(modifier = Modifier.weight(1f), label = "Distance", value = "%.2f km".format(state.distanceKm))
            StatTile(modifier = Modifier.weight(1f), label = "Elapsed", value = formatElapsed(state.elapsedMillis))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatTile(modifier = Modifier.weight(1f), label = "Elevation gain", value = "${state.elevationGainMeters.toInt()} m")
            StatTile(modifier = Modifier.weight(1f), label = "Pace", value = if (state.averagePaceMinPerKm > 0) "%.1f min/km".format(state.averagePaceMinPerKm) else "--")
        }

        if (!state.hasGpsFix) {
            Text("Waiting for GPS fix...", style = MaterialTheme.typography.bodySmall)
        }

        saveError?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
        }

        Spacer(Modifier.weight(1f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = if (state.isPaused) onResume else onPause,
                modifier = Modifier.weight(1f)
            ) {
                Icon(if (state.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, contentDescription = null)
                Text(if (state.isPaused) "  Resume" else "  Pause")
            }

            Button(
                onClick = onFinish,
                enabled = !saving,
                modifier = Modifier.weight(1f)
            ) {
                if (saving) {
                    CircularProgressIndicator(modifier = Modifier.height(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.Stop, contentDescription = null)
                    Text("  Finish")
                }
            }
        }

        OutlinedButton(onClick = onDiscard, modifier = Modifier.fillMaxWidth()) {
            Text("Discard hike")
        }
    }
}

private data class LatLngPoint(val latitude: Double, val longitude: Double)

/** Rough distance in km; accurate enough to tell "near the trail" from "far away". */
private fun approxKm(a: LatLngPoint, b: LatLngPoint): Double {
    val dLat = (a.latitude - b.latitude) * 111.32
    val dLng = (a.longitude - b.longitude) * 111.32 * cos(Math.toRadians((a.latitude + b.latitude) / 2))
    return kotlin.math.sqrt(dLat * dLat + dLng * dLng)
}

/**
 * Draws the trail's planned route (light) with the hiker's walked path (dark) on top,
 * plus a dot at the current position. Both share one scale with equal metres on each
 * axis, so the route keeps its real shape and the walked path lines up with it.
 */
@Composable
private fun RoutePathCanvas(
    plannedRoute: List<LatLngPoint>,
    walkedPath: List<LatLngPoint>,
    modifier: Modifier = Modifier
) {
    // If the hiker is far from the trail (e.g. not there yet), fitting both would shrink the
    // route to a dot, so show only the route and say how far away they are.
    val kmFromTrail: Double? = walkedPath.lastOrNull()
        ?.takeIf { plannedRoute.size >= 2 }
        ?.let { current -> plannedRoute.minOf { approxKm(it, current) } }
    val farFromTrail = kmFromTrail != null && kmFromTrail > 5.0
    val pathToDraw = if (farFromTrail) emptyList() else walkedPath

    val routeColor = Color(0xFF2E7D32).copy(alpha = 0.35f)
    val pathColor = Color(0xFF1B5E20)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.4f),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {

            if (plannedRoute.size < 2 && walkedPath.isEmpty()) {
                Text(
                    "No route mapped for this trail yet. Your path will appear here as you walk.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.align(Alignment.Center).padding(16.dp)
                )
            }

            if (farFromTrail) {
                Text(
                    "You are %.0f km from this trail".format(kmFromTrail),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.align(Alignment.TopCenter).padding(8.dp)
                )
            }

            Canvas(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                val all = plannedRoute + pathToDraw
                if (all.isEmpty()) return@Canvas

                val minLat = all.minOf { it.latitude }
                val maxLat = all.maxOf { it.latitude }
                val minLng = all.minOf { it.longitude }
                val maxLng = all.maxOf { it.longitude }

                // Equal-metre scale on both axes (longitude degrees shrink with latitude).
                val lngFactor = cos(Math.toRadians((minLat + maxLat) / 2))
                val widthUnits = ((maxLng - minLng) * lngFactor).coerceAtLeast(0.00001)
                val heightUnits = (maxLat - minLat).coerceAtLeast(0.00001)
                val scale = minOf(size.width / widthUnits, size.height / heightUnits)
                val offsetX = (size.width - widthUnits * scale) / 2
                val offsetY = (size.height - heightUnits * scale) / 2

                fun toOffset(p: LatLngPoint) = Offset(
                    x = (offsetX + (p.longitude - minLng) * lngFactor * scale).toFloat(),
                    y = (offsetY + (maxLat - p.latitude) * scale).toFloat()
                )

                fun drawPolyline(points: List<LatLngPoint>, color: Color, width: Float) {
                    val offsets = points.map(::toOffset)
                    for (i in 0 until offsets.size - 1) {
                        drawLine(color = color, start = offsets[i], end = offsets[i + 1], strokeWidth = width,
                            cap = androidx.compose.ui.graphics.StrokeCap.Round)
                    }
                }

                if (plannedRoute.size >= 2) {
                    drawPolyline(plannedRoute, routeColor, 10f)
                    // Trailhead marker.
                    drawCircle(color = routeColor.copy(alpha = 0.8f), radius = 10f, center = toOffset(plannedRoute.first()))
                }

                if (pathToDraw.size >= 2) {
                    drawPolyline(pathToDraw, pathColor, 6f)
                }

                pathToDraw.lastOrNull()?.let { current ->
                    val c = toOffset(current)
                    drawCircle(color = Color.White, radius = 14f, center = c)
                    drawCircle(color = Color(0xFF1565C0), radius = 10f, center = c)
                }
            }
        }
    }
}

@Composable
private fun StatTile(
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

private fun formatElapsed(millis: Long): String {
    val totalSeconds = millis / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}
