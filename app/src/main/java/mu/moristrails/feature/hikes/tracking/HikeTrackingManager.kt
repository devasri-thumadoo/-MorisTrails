package mu.moristrails.feature.hikes.tracking

import android.annotation.SuppressLint
import android.location.Location
import android.os.SystemClock
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.Priority
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import mu.moristrails.feature.hikes.domain.RoutePoint

/**
 * Single source of truth for an in-progress hike. Shared between the
 * foreground [HikeTrackingService] (which keeps GPS updates alive while the
 * app is backgrounded) and the live tracking UI, so both observe the same
 * state without needing a bound-service IPC contract.
 */
@Singleton
class HikeTrackingManager @Inject constructor(
    @ApplicationContext context: android.content.Context
) {

    private val fusedLocationClient: FusedLocationProviderClient =
        com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(context)

    private val _state = MutableStateFlow(HikeSessionState())
    val state: StateFlow<HikeSessionState> = _state.asStateFlow()

    private var lastLocation: Location? = null
    private var timerStartElapsedRealtime: Long = 0L
    private var accumulatedPausedMillis: Long = 0L
    private var pausedAtElapsedRealtime: Long? = null

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val location = result.lastLocation ?: return
            onNewLocation(location)
        }
    }

    @SuppressLint("MissingPermission")
    fun start(trailId: String) {

        val now = System.currentTimeMillis()

        _state.value = HikeSessionState(
            trailId = trailId,
            isTracking = true,
            isPaused = false,
            startedAt = now,
            path = emptyList()
        )

        lastLocation = null
        accumulatedPausedMillis = 0L
        pausedAtElapsedRealtime = null
        timerStartElapsedRealtime = SystemClock.elapsedRealtime()

        val request = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            LOCATION_UPDATE_INTERVAL_MS
        )
            .setMinUpdateIntervalMillis(MIN_UPDATE_INTERVAL_MS)
            .setMinUpdateDistanceMeters(MIN_UPDATE_DISTANCE_M)
            .build()

        fusedLocationClient.requestLocationUpdates(
            request,
            locationCallback,
            android.os.Looper.getMainLooper()
        )
    }

    fun pause() {
        if (!_state.value.isTracking || _state.value.isPaused) return
        pausedAtElapsedRealtime = SystemClock.elapsedRealtime()
        _state.value = _state.value.copy(isPaused = true)
    }

    fun resume() {
        if (!_state.value.isTracking || !_state.value.isPaused) return
        pausedAtElapsedRealtime?.let { pausedAt ->
            accumulatedPausedMillis += SystemClock.elapsedRealtime() - pausedAt
        }
        pausedAtElapsedRealtime = null
        _state.value = _state.value.copy(isPaused = false)
    }

    fun stop(): HikeSessionState {
        fusedLocationClient.removeLocationUpdates(locationCallback)
        val finalState = _state.value.copy(isTracking = false, isPaused = false)
        _state.value = finalState
        return finalState
    }

    fun reset() {
        _state.value = HikeSessionState()
        lastLocation = null
    }

    private fun onNewLocation(location: Location) {

        val current = _state.value

        if (!current.isTracking || current.isPaused) {
            return
        }

        val previous = lastLocation

        val addedDistance = previous?.distanceTo(location)?.toDouble() ?: 0.0

        val elevationDelta =
            if (previous != null && location.hasAltitude() && previous.hasAltitude()) {
                (location.altitude - previous.altitude).coerceAtLeast(0.0)
            } else {
                0.0
            }

        val elapsed = (SystemClock.elapsedRealtime() - timerStartElapsedRealtime - accumulatedPausedMillis)
            .coerceAtLeast(0L)

        val newPoint = RoutePoint(
            latitude = location.latitude,
            longitude = location.longitude,
            altitude = location.altitude,
            timestamp = System.currentTimeMillis()
        )

        lastLocation = location

        _state.value = current.copy(
            elapsedMillis = elapsed,
            distanceMeters = current.distanceMeters + addedDistance,
            elevationGainMeters = current.elevationGainMeters + elevationDelta,
            currentAltitudeMeters = location.altitude,
            currentSpeedKmh = (location.speed * 3.6).toDouble(),
            path = current.path + newPoint,
            hasGpsFix = true
        )
    }

    /** Called on a timer by the UI/service to keep elapsed time moving even without a new fix. */
    fun tick() {
        val current = _state.value
        if (!current.isTracking || current.isPaused) return
        val elapsed = (SystemClock.elapsedRealtime() - timerStartElapsedRealtime - accumulatedPausedMillis)
            .coerceAtLeast(0L)
        _state.value = current.copy(elapsedMillis = elapsed)
    }

    private companion object {
        const val LOCATION_UPDATE_INTERVAL_MS = 4_000L
        const val MIN_UPDATE_INTERVAL_MS = 2_000L
        const val MIN_UPDATE_DISTANCE_M = 3f
    }
}
