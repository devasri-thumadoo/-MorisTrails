package mu.moristrails.feature.map.presentation

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.RectF
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import mu.moristrails.feature.trails.domain.Trail
import mu.moristrails.feature.trails.domain.TrailRepository
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.location.LocationComponentActivationOptions
import org.maplibre.android.location.LocationComponentOptions
import org.maplibre.android.location.modes.CameraMode
import org.maplibre.android.location.modes.RenderMode
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.layers.PropertyFactory.lineCap
import org.maplibre.android.style.layers.PropertyFactory.lineColor
import org.maplibre.android.style.layers.PropertyFactory.lineJoin
import org.maplibre.android.style.layers.PropertyFactory.lineWidth
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point


/*
* Free OpenFreeMap style.
*/
private const val MAP_STYLE_URL =
    "https://tiles.openfreemap.org/styles/liberty"


/*
* IDs used by the MapLibre style.
*/
private const val TRAIL_SOURCE_ID =
    "moristrails-trails-source"

private const val TRAIL_LAYER_ID =
    "moristrails-trails-layer"

private const val PROPERTY_TRAIL_ID =
    "trail_id"

private const val ROUTE_SOURCE_ID =
    "moristrails-route-source"

private const val ROUTE_LAYER_ID =
    "moristrails-route-layer"


/*
* Initial camera position over Mauritius.
*/
private val MAURITIUS_CENTER =
    LatLng(
        -20.25,
        57.55
    )


/*
* ============================================================
* VIEW MODEL
* ============================================================
*/

@HiltViewModel
class MapViewModel @Inject constructor(
    trailRepository: TrailRepository
) : ViewModel() {

    val trails: StateFlow<List<Trail>> =
        trailRepository
            .observeTrails()
            .catch {
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started =
                    SharingStarted.WhileSubscribed(
                        5_000
                    ),
                initialValue =
                    emptyList()
            )
}


/*
* ============================================================
* MAP ROUTE
* ============================================================
*/

@Composable
fun MapRoute(
    focusedTrailId: String?,
    onTrailSelected: (String) -> Unit,
    viewModel: MapViewModel = hiltViewModel()
) {

    val trails by
    viewModel.trails.collectAsState()

    val context =
        LocalContext.current


    var selectedTrail by remember {
        mutableStateOf<Trail?>(null)
    }


    var mapLibreMap by remember {
        mutableStateOf<MapLibreMap?>(null)
    }


    var mapStyle by remember {
        mutableStateOf<Style?>(null)
    }


    /*
     * --------------------------------------------------------
     * LOCATION PERMISSION
     * --------------------------------------------------------
     */

    var hasLocationPermission by remember {

        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
        )
    }


    val locationPermissionLauncher =
        rememberLauncherForActivityResult(
            contract =
                ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->

            hasLocationPermission =
                permissions[
                    Manifest.permission.ACCESS_FINE_LOCATION
                ] == true ||
                        permissions[
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ] == true
        }


    /*
     * Ask for location permission when opening Map.
     */
    LaunchedEffect(Unit) {

        if (!hasLocationPermission) {

            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }


    /*
     * --------------------------------------------------------
     * FOCUSED TRAIL
     * --------------------------------------------------------
     *
     * Used when opening the map from Trail Details.
     */

    LaunchedEffect(
        trails,
        focusedTrailId
    ) {

        if (!focusedTrailId.isNullOrBlank()) {

            selectedTrail =
                trails.firstOrNull { trail ->
                    trail.id == focusedTrailId
                }
        }
    }


    /*
     * --------------------------------------------------------
     * LOCATION COMPONENT
     * --------------------------------------------------------
     */

    LaunchedEffect(
        hasLocationPermission,
        mapLibreMap,
        mapStyle
    ) {

        val map =
            mapLibreMap
                ?: return@LaunchedEffect

        val style =
            mapStyle
                ?: return@LaunchedEffect


        if (hasLocationPermission) {

            enableLocationComponent(
                map = map,
                style = style,
                context = context
            )
        }
    }


    /*
     * --------------------------------------------------------
     * SELECTED TRAIL CAMERA
     * --------------------------------------------------------
     */

    LaunchedEffect(
        mapLibreMap,
        selectedTrail
    ) {

        val map =
            mapLibreMap
                ?: return@LaunchedEffect

        val trail =
            selectedTrail
                ?: return@LaunchedEffect


        /*
         * With a route: fit the camera so the marker AND the whole route are
         * visible (bottom padding leaves room for the trail info card).
         * Without a route: centre on the marker as before.
         */
        if (trail.routePoints.size >= 2) {

            val bounds =
                LatLngBounds.Builder()
                    .include(trail.markerLatLng())
                    .apply {
                        trail.routePoints.forEach { point ->
                            include(LatLng(point.latitude, point.longitude))
                        }
                    }
                    .build()

            map.cameraPosition =
                map.getCameraForLatLngBounds(
                    bounds,
                    intArrayOf(120, 260, 120, 700)
                ) ?: CameraPosition.Builder()
                    .target(LatLng(trail.latitude, trail.longitude))
                    .zoom(13.0)
                    .build()

        } else {

            map.cameraPosition =
                CameraPosition.Builder()
                    .target(
                        LatLng(
                            trail.latitude,
                            trail.longitude
                        )
                    )
                    .zoom(13.0)
                    .build()
        }
    }


    /*
     * --------------------------------------------------------
     * ACTUAL HIKING ROUTE (selected trail's route polyline)
     * --------------------------------------------------------
     */

    LaunchedEffect(
        mapStyle,
        selectedTrail
    ) {

        val style =
            mapStyle
                ?: return@LaunchedEffect

        updateRouteLayer(
            style = style,
            trail = selectedTrail
        )
    }


    /*
     * --------------------------------------------------------
     * SCREEN
     * --------------------------------------------------------
     */

    Scaffold { padding ->

        Box(
            modifier =
                Modifier
                    .padding(padding)
                    .fillMaxSize()
        ) {

            MorisTrailsMap(
                trails = trails,

                onMapReady = { map, style ->
                    mapLibreMap = map
                    mapStyle = style
                },

                onTrailSelected = { trail ->
                    selectedTrail = trail
                },

                modifier =
                    Modifier.fillMaxSize()
            )


            /*
             * ------------------------------------------------
             * MY LOCATION BUTTON
             * ------------------------------------------------
             */

            FloatingActionButton(
                onClick = {

                    if (!hasLocationPermission) {

                        locationPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )

                    } else {

                        centerOnUserLocation(
                            map = mapLibreMap
                        )
                    }
                },

                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
            ) {

                Icon(
                    imageVector =
                        Icons.Default.MyLocation,
                    contentDescription =
                        "My location"
                )
            }


            /*
             * ------------------------------------------------
             * SELECTED TRAIL CARD
             * ------------------------------------------------
             */

            selectedTrail?.let { trail ->

                TrailInfoCard(
                    trail = trail,

                    onOpenDetails = {
                        onTrailSelected(
                            trail.id
                        )
                    },

                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(16.dp)
                )
            }
        }
    }
}


/*
* ============================================================
* MAP
* ============================================================
*/

@Composable
private fun MorisTrailsMap(
    trails: List<Trail>,
    onMapReady: (
        MapLibreMap,
        Style
    ) -> Unit,
    onTrailSelected: (Trail) -> Unit,
    modifier: Modifier = Modifier
) {

    val context =
        LocalContext.current

    val lifecycleOwner =
        LocalLifecycleOwner.current


    /*
     * --------------------------------------------------------
     * KEEP MAPLIBRE CALLBACKS UP TO DATE
     * --------------------------------------------------------
     *
     * MapLibre creates its click listener when the style loads.
     *
     * Firestore may still have an empty trail list at that time.
     *
     * rememberUpdatedState allows that native callback to always
     * access the newest Compose values.
     */

    val currentTrails =
        rememberUpdatedState(
            newValue = trails
        )

    val currentOnTrailSelected =
        rememberUpdatedState(
            newValue = onTrailSelected
        )

    val currentOnMapReady =
        rememberUpdatedState(
            newValue = onMapReady
        )


    /*
     * Initialise MapLibre once.
     */
    remember {

        MapLibre.getInstance(
            context.applicationContext
        )

        true
    }


    /*
     * Create the native MapLibre MapView once.
     */
    val mapView =
        remember {

            MapView(context).apply {
                onCreate(Bundle())
            }
        }


    /*
     * Keep reference to loaded style.
     */
    var loadedStyle by remember {
        mutableStateOf<Style?>(null)
    }


    /*
     * ========================================================
     * MAPVIEW LIFECYCLE
     * ========================================================
     */

    DisposableEffect(
        lifecycleOwner,
        mapView
    ) {

        val observer =
            LifecycleEventObserver { _, event ->

                when (event) {

                    Lifecycle.Event.ON_START -> {
                        mapView.onStart()
                    }

                    Lifecycle.Event.ON_RESUME -> {
                        mapView.onResume()
                    }

                    Lifecycle.Event.ON_PAUSE -> {
                        mapView.onPause()
                    }

                    Lifecycle.Event.ON_STOP -> {
                        mapView.onStop()
                    }

                    else -> Unit
                }
            }


        lifecycleOwner.lifecycle
            .addObserver(observer)


        onDispose {

            lifecycleOwner.lifecycle
                .removeObserver(observer)

            mapView.onDestroy()
        }
    }


    /*
     * ========================================================
     * CREATE MAP
     * ========================================================
     */

    LaunchedEffect(mapView) {

        mapView.getMapAsync { map ->


            /*
             * Initial camera over Mauritius.
             */
            map.cameraPosition =
                CameraPosition.Builder()
                    .target(MAURITIUS_CENTER)
                    .zoom(9.5)
                    .build()


            /*
             * Load OpenFreeMap.
             */
            map.setStyle(
                MAP_STYLE_URL
            ) { style ->


                /*
                 * Save loaded style.
                 */
                loadedStyle = style


                /*
                 * Create the persistent trail source
                 * and CircleLayer.
                 */
                createTrailLayer(
                    style = style,
                    trails = currentTrails.value
                )


                /*
                 * ------------------------------------------------
                 * TRAIL CLICK LISTENER
                 * ------------------------------------------------
                 */

                map.addOnMapClickListener { latLng ->


                    /*
                     * Convert the geographic tap position into
                     * a screen position.
                     */
                    val screenPoint =
                        map.projection
                            .toScreenLocation(latLng)


                    /*
                     * Create a larger touch target around the
                     * user's finger.
                     *
                     * This gives approximately an 80 x 80 px
                     * clickable area.
                     */
                    val tapArea =
                        RectF(
                            screenPoint.x - 40f,
                            screenPoint.y - 40f,
                            screenPoint.x + 40f,
                            screenPoint.y + 40f
                        )


                    /*
                     * Query only our trail CircleLayer.
                     */
                    val features =
                        map.queryRenderedFeatures(
                            tapArea,
                            TRAIL_LAYER_ID
                        )


                    /*
                     * Read the first matching trail ID.
                     */
                    val trailId =
                        features
                            .firstOrNull()
                            ?.getStringProperty(
                                PROPERTY_TRAIL_ID
                            )


                    /*
                     * IMPORTANT:
                     *
                     * Use currentTrails.value.
                     *
                     * Do NOT use the original "trails" parameter
                     * here because it may have been empty when
                     * the style originally loaded.
                     */
                    val trail =
                        currentTrails.value
                            .firstOrNull { item ->
                                item.id == trailId
                            }


                    if (trail != null) {

                        /*
                         * Tell MapRoute which trail was selected.
                         *
                         * MapRoute will:
                         *
                         * 1. store selectedTrail
                         * 2. move camera
                         * 3. display TrailInfoCard
                         */
                        currentOnTrailSelected.value(
                            trail
                        )

                        true

                    } else {

                        false
                    }
                }


                /*
                 * Tell MapRoute that map + style are ready.
                 */
                currentOnMapReady.value(
                    map,
                    style
                )
            }
        }
    }


    /*
     * ========================================================
     * UPDATE TRAIL DATA
     * ========================================================
     *
     * Only update the existing GeoJSON source.
     *
     * The CircleLayer remains alive, which prevents the
     * blinking problem from returning.
     */

    LaunchedEffect(
        trails,
        loadedStyle
    ) {

        val style =
            loadedStyle
                ?: return@LaunchedEffect


        updateTrailSource(
            style = style,
            trails = trails
        )
    }


    /*
     * ========================================================
     * DISPLAY MAPVIEW
     * ========================================================
     */

    AndroidView(
        factory = {
            mapView
        },

        modifier =
            modifier
    )
}


/*
* ============================================================
* CREATE TRAIL LAYER
* ============================================================
*/

private fun createTrailLayer(
    style: Style,
    trails: List<Trail>
) {

    /*
     * --------------------------------------------------------
     * GEOJSON SOURCE
     * --------------------------------------------------------
     */

    if (
        style.getSource(
            TRAIL_SOURCE_ID
        ) == null
    ) {

        val source =
            GeoJsonSource(
                TRAIL_SOURCE_ID,
                createTrailFeatureCollection(
                    trails
                )
            )


        style.addSource(
            source
        )
    }


    /*
     * --------------------------------------------------------
     * CIRCLE LAYER
     * --------------------------------------------------------
     */

    if (
        style.getLayer(
            TRAIL_LAYER_ID
        ) == null
    ) {

        val trailLayer =
            CircleLayer(
                TRAIL_LAYER_ID,
                TRAIL_SOURCE_ID
            )
                .withProperties(

                    /*
                     * Circle size.
                     */
                    circleRadius(
                        10f
                    ),

                    /*
                     * MorisTrails green.
                     */
                    circleColor(
                        Color.rgb(
                            46,
                            125,
                            50
                        )
                    ),

                    /*
                     * White outline.
                     */
                    circleStrokeColor(
                        Color.WHITE
                    ),

                    /*
                     * Outline thickness.
                     */
                    circleStrokeWidth(
                        3f
                    )
                )


        style.addLayer(
            trailLayer
        )
    }
}


/*
* ============================================================
* UPDATE TRAIL SOURCE
* ============================================================
*/

private fun updateTrailSource(
    style: Style,
    trails: List<Trail>
) {

    val source =
        style.getSourceAs<GeoJsonSource>(
            TRAIL_SOURCE_ID
        )
            ?: return


    /*
     * Update ONLY the GeoJSON data.
     *
     * Do not:
     *
     * - map.clear()
     * - remove the layer
     * - recreate the layer
     * - add legacy MarkerOptions
     */
    source.setGeoJson(
        createTrailFeatureCollection(
            trails
        )
    )
}


/*
* ============================================================
* UPDATE ROUTE LAYER
* ============================================================
*
* Draws the selected trail's actual hiking route (a manually
* mapped list of waypoints) as a line on the map. Clears the
* line when no trail is selected or it has no route yet.
*/

private fun updateRouteLayer(
    style: Style,
    trail: Trail?
) {

    // The native style can be released (screen navigated away, MapView torn
    // down) between the async callback that scheduled this call and its
    // actual execution; MapLibre throws in that case, so this must never
    // propagate and crash the app.
    runCatching {

        val routePoints =
            trail
                ?.routePoints
                .orEmpty()

        val geoJson =
            if (routePoints.size < 2) {
                FeatureCollection.fromFeatures(emptyArray())
            } else {
                FeatureCollection.fromFeature(
                    Feature.fromGeometry(
                        LineString.fromLngLats(
                            routePoints.map { point ->
                                Point.fromLngLat(point.longitude, point.latitude)
                            }
                        )
                    )
                )
            }

        val existingSource =
            style.getSourceAs<GeoJsonSource>(ROUTE_SOURCE_ID)

        if (existingSource != null) {
            existingSource.setGeoJson(geoJson)
            return@runCatching
        }

        style.addSource(GeoJsonSource(ROUTE_SOURCE_ID, geoJson))

        if (style.getLayer(ROUTE_LAYER_ID) == null) {
            val routeLayer =
                LineLayer(ROUTE_LAYER_ID, ROUTE_SOURCE_ID)
                    .withProperties(
                        lineColor(Color.rgb(46, 125, 50)),
                        lineWidth(4f),
                        lineCap(Property.LINE_CAP_ROUND),
                        lineJoin(Property.LINE_JOIN_ROUND)
                    )

            // Insert below the trail marker layer so markers stay on top of the line.
            style.addLayerBelow(routeLayer, TRAIL_LAYER_ID)
        }
    }
}

/*
* ============================================================
* MARKER POSITION
* ============================================================
*
* When a trail has a mapped route, its marker sits on the route's
* first point (the trailhead) so the circle and the line meet.
* Otherwise the trail's stored latitude/longitude is used.
* Map display only; the stored coordinates are not changed.
*/

private fun Trail.markerLatLng(): LatLng =
    routePoints
        .takeIf { it.size >= 2 }
        ?.first()
        ?.let { LatLng(it.latitude, it.longitude) }
        ?: LatLng(latitude, longitude)


/*
* ============================================================
* CREATE GEOJSON FEATURE COLLECTION
* ============================================================
*/

private fun createTrailFeatureCollection(
    trails: List<Trail>
): FeatureCollection {

    val features =
        trails
            .filter { trail ->

                /*
                 * Validate coordinates.
                 */
                trail.latitude in -90.0..90.0 &&
                        trail.longitude in -180.0..180.0
            }
            .map { trail ->


                /*
                 * GeoJSON coordinate order:
                 *
                 * longitude FIRST
                 * latitude SECOND
                 */
                val marker =
                    trail.markerLatLng()

                val point =
                    Point.fromLngLat(
                        marker.longitude,
                        marker.latitude
                    )


                /*
                 * Create GeoJSON feature.
                 */
                Feature.fromGeometry(
                    point
                ).apply {


                    /*
                     * This ID is used when the user taps
                     * the point.
                     */
                    addStringProperty(
                        PROPERTY_TRAIL_ID,
                        trail.id
                    )


                    addStringProperty(
                        "name",
                        trail.name
                    )


                    addStringProperty(
                        "difficulty",
                        trail.difficulty
                    )


                    addNumberProperty(
                        "distance_km",
                        trail.distanceKm
                    )
                }
            }


    return FeatureCollection.fromFeatures(
        features
    )
}


/*
* ============================================================
* LOCATION COMPONENT
* ============================================================
*/

@SuppressLint("MissingPermission")
private fun enableLocationComponent(
    map: MapLibreMap,
    style: Style,
    context: android.content.Context
) {

    val locationComponent =
        map.locationComponent


    /*
     * Activate the MapLibre location component once.
     */
    if (
        !locationComponent
            .isLocationComponentActivated
    ) {

        val locationOptions =
            LocationComponentOptions
                .builder(context)
                .pulseEnabled(true)
                .build()


        val activationOptions =
            LocationComponentActivationOptions
                .builder(
                    context,
                    style
                )
                .locationComponentOptions(
                    locationOptions
                )
                .useDefaultLocationEngine(true)
                .build()


        locationComponent
            .activateLocationComponent(
                activationOptions
            )
    }


    /*
     * Enable current location.
     */
    locationComponent
        .isLocationComponentEnabled =
        true


    /*
     * Standard location indicator.
     */
    locationComponent.renderMode =
        RenderMode.NORMAL


    /*
     * Do not permanently lock camera to user.
     */
    locationComponent.cameraMode =
        CameraMode.NONE
}


/*
* ============================================================
* CENTER ON USER LOCATION
* ============================================================
*/

@SuppressLint("MissingPermission")
private fun centerOnUserLocation(
    map: MapLibreMap?
) {

    val mapLibreMap =
        map
            ?: return


    val locationComponent =
        mapLibreMap.locationComponent


    /*
     * Location component must already be active.
     */
    if (
        !locationComponent
            .isLocationComponentActivated
    ) {

        return
    }


    val location =
        locationComponent
            .lastKnownLocation
            ?: return


    /*
     * Move camera to current location.
     */
    mapLibreMap.cameraPosition =
        CameraPosition.Builder()
            .target(
                LatLng(
                    location.latitude,
                    location.longitude
                )
            )
            .zoom(15.0)
            .build()
}


/*
* ============================================================
* TRAIL INFORMATION CARD
* ============================================================
*/

@Composable
private fun TrailInfoCard(
    trail: Trail,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier
) {

    Card(
        modifier =
            modifier.fillMaxWidth()
    ) {

        Column(
            modifier =
                Modifier.padding(16.dp),

            verticalArrangement =
                Arrangement.spacedBy(6.dp)
        ) {


            /*
             * Trail name.
             */
            Text(
                text =
                    trail.name,

                style =
                    MaterialTheme
                        .typography
                        .titleMedium,

                fontWeight =
                    FontWeight.Bold
            )


            /*
             * Trail information.
             */
            Text(
                text =
                    "${trail.location} · " +
                            "${trail.difficulty} · " +
                            "${trail.distanceKm} km",

                style =
                    MaterialTheme
                        .typography
                        .bodySmall
            )


            /*
             * Navigate to your existing TrailDetailsRoute.
             */
            Button(
                onClick =
                    onOpenDetails,

                modifier =
                    Modifier.fillMaxWidth()
            ) {

                Text(
                    text =
                        "View trail details"
                )
            }
        }
    }
}