package mu.moristrails.feature.trails.presentation

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Wc
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mu.moristrails.feature.favorites.domain.FavoriteRepository
import mu.moristrails.feature.hazards.domain.HazardRepository
import mu.moristrails.feature.hazards.domain.HazardReport
import mu.moristrails.feature.hazards.domain.HazardType
import mu.moristrails.feature.hikes.domain.CompletedHikeRepository
import mu.moristrails.feature.reviews.domain.Review
import mu.moristrails.feature.reviews.domain.ReviewRepository
import mu.moristrails.feature.trails.domain.Trail
import mu.moristrails.feature.trails.domain.TrailRepository
import mu.moristrails.feature.weather.domain.TrailWeather
import mu.moristrails.feature.weather.domain.WeatherRepository

data class TrailDetailsUiState(
    val loading: Boolean = true,
    val trail: Trail? = null,
    val error: String? = null,

    val isFavorite: Boolean = false,
    val favoriteLoading: Boolean = false,
    val favoriteError: String? = null,

    val weather: TrailWeather? = null,
    val weatherLoading: Boolean = false,
    val weatherError: String? = null
)

data class ReviewsUiState(
    val reviews: List<Review> = emptyList(),
    val myReview: Review? = null,
    val averageRating: Double = 0.0,
    val reviewCount: Int = 0
)

@HiltViewModel
class TrailDetailsViewModel @Inject constructor(
    private val repository: TrailRepository,
    private val favoriteRepository: FavoriteRepository,
    private val weatherRepository: WeatherRepository,
    private val reviewRepository: ReviewRepository,
    private val hazardRepository: HazardRepository
) : ViewModel() {

    var state by mutableStateOf(
        TrailDetailsUiState()
    )
        private set

    private var favoriteJob: Job? = null
    private var weatherJob: Job? = null

    val reviewsState: StateFlow<ReviewsUiState> get() = _reviewsState
    private val _reviewsState = kotlinx.coroutines.flow.MutableStateFlow(ReviewsUiState())

    val activeHazards: StateFlow<List<HazardReport>> get() = _activeHazards
    private val _activeHazards = kotlinx.coroutines.flow.MutableStateFlow<List<HazardReport>>(emptyList())

    fun load(trailId: String) {

        if (state.trail?.id == trailId) {
            observeFavoriteStatus(trailId)
            observeReviews(trailId)
            observeHazards(trailId)
            return
        }

        viewModelScope.launch {

            state = TrailDetailsUiState(
                loading = true
            )

            runCatching {
                repository.getTrail(trailId)
            }
                .onSuccess { trail ->

                    state =
                        if (trail == null) {
                            TrailDetailsUiState(
                                loading = false,
                                error = "Trail not found."
                            )
                        } else {
                            TrailDetailsUiState(
                                loading = false,
                                trail = trail
                            )
                        }

                    if (trail != null) {
                        observeFavoriteStatus(trail.id)
                        observeReviews(trail.id)
                        observeHazards(trail.id)
                        loadWeather(trail.id, trail.latitude, trail.longitude)
                    }
                }
                .onFailure { throwable ->

                    state = TrailDetailsUiState(
                        loading = false,
                        error =
                            throwable.message
                                ?: "Unable to load trail."
                    )
                }
        }
    }

    private fun observeFavoriteStatus(
        trailId: String
    ) {

        favoriteJob?.cancel()

        favoriteJob =
            viewModelScope.launch {

                favoriteRepository
                    .observeFavoriteTrailIds()
                    .catch { throwable ->

                        state =
                            state.copy(
                                favoriteError =
                                    throwable.message
                                        ?: "Unable to load favourite status."
                            )
                    }
                    .collect { favoriteIds ->

                        state =
                            state.copy(
                                isFavorite =
                                    trailId in favoriteIds,
                                favoriteError = null
                            )
                    }
            }
    }

    fun toggleFavorite() {

        val trailId =
            state.trail?.id
                ?: return

        if (state.favoriteLoading) {
            return
        }

        val currentlyFavorite =
            state.isFavorite

        state =
            state.copy(
                favoriteLoading = true,
                favoriteError = null
            )

        viewModelScope.launch {

            runCatching {

                if (currentlyFavorite) {
                    favoriteRepository.removeFavorite(trailId)
                } else {
                    favoriteRepository.addFavorite(trailId)
                }

            }
                .onSuccess {

                    state =
                        state.copy(
                            favoriteLoading = false
                        )
                }
                .onFailure { throwable ->

                    state =
                        state.copy(
                            favoriteLoading = false,
                            favoriteError =
                                throwable.message
                                    ?: "Unable to update favourite."
                        )
                }
        }
    }

    private fun loadWeather(trailId: String, latitude: Double, longitude: Double) {
        weatherJob?.cancel()
        weatherJob = viewModelScope.launch {
            state = state.copy(weatherLoading = true, weatherError = null)
            weatherRepository.getWeather(trailId, latitude, longitude)
                .onSuccess { weather ->
                    state = state.copy(weatherLoading = false, weather = weather)
                }
                .onFailure { throwable ->
                    state = state.copy(
                        weatherLoading = false,
                        weatherError = throwable.message ?: "Weather unavailable."
                    )
                }
        }
    }

    private fun observeReviews(trailId: String) {
        viewModelScope.launch {
            combine(
                reviewRepository.observeReviews(trailId),
                reviewRepository.observeMyReview(trailId)
            ) { reviews, myReview ->
                ReviewsUiState(
                    reviews = reviews,
                    myReview = myReview,
                    averageRating = if (reviews.isEmpty()) 0.0 else reviews.map { it.rating }.average(),
                    reviewCount = reviews.size
                )
            }
                .catch { }
                .collect { _reviewsState.value = it }
        }
    }

    private fun observeHazards(trailId: String) {
        viewModelScope.launch {
            hazardRepository.observeActiveHazards(trailId)
                .catch { }
                .collect { _activeHazards.value = it }
        }
    }

    fun submitReview(rating: Int, comment: String) {
        val trailId = state.trail?.id ?: return
        viewModelScope.launch {
            runCatching { reviewRepository.submitReview(trailId, rating, comment) }
        }
    }

    fun deleteMyReview() {
        val trailId = state.trail?.id ?: return
        viewModelScope.launch {
            runCatching { reviewRepository.deleteReview(trailId) }
        }
    }

    fun reportHazard(type: HazardType, description: String) {
        val trail = state.trail ?: return
        viewModelScope.launch {
            runCatching {
                hazardRepository.reportHazard(
                    trailId = trail.id,
                    type = type,
                    description = description,
                    latitude = trail.latitude,
                    longitude = trail.longitude
                )
            }
        }
    }

    override fun onCleared() {
        favoriteJob?.cancel()
        weatherJob?.cancel()
        super.onCleared()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrailDetailsRoute(
    trailId: String,
    onBack: () -> Unit,
    onStartHike: (String) -> Unit = {},
    onViewOnMap: (String) -> Unit = {},
    onPlanHike: (String, String) -> Unit = { _, _ -> },
    onAskChatbot: (String) -> Unit = {},
    viewModel: TrailDetailsViewModel = hiltViewModel()
) {

    LaunchedEffect(trailId) {
        viewModel.load(trailId)
    }

    val state = viewModel.state
    val reviewsState by viewModel.reviewsState.collectAsState()
    val activeHazards by viewModel.activeHazards.collectAsState()
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        state.trail?.name
                            ?: "Trail details"
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { padding ->

        when {

            state.loading -> {
                LoadingTrailDetails(
                    modifier = Modifier.padding(padding)
                )
            }

            state.trail != null -> {
                TrailDetailsContent(
                    trail = state.trail,
                    isFavorite = state.isFavorite,
                    favoriteLoading = state.favoriteLoading,
                    favoriteError = state.favoriteError,
                    onToggleFavorite = viewModel::toggleFavorite,

                    weather = state.weather,
                    weatherLoading = state.weatherLoading,
                    weatherError = state.weatherError,

                    reviewsState = reviewsState,
                    onSubmitReview = viewModel::submitReview,
                    onDeleteMyReview = viewModel::deleteMyReview,

                    activeHazards = activeHazards,
                    onReportHazard = viewModel::reportHazard,

                    onStartHike = { onStartHike(state.trail.id) },
                    onViewOnMap = { onViewOnMap(state.trail.id) },
                    onPlanHike = { onPlanHike(state.trail.id, state.trail.name) },
                    onAskChatbot = { onAskChatbot(state.trail.id) },
                    onShare = {
                        val shareText = "Check out ${state.trail.name} on MorisTrails! " +
                            "${state.trail.location} · ${state.trail.difficulty} · ${state.trail.distanceKm} km\n" +
                            "moristrails://trail/${state.trail.id}"
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share trail"))
                    },

                    modifier = Modifier.padding(padding)
                )
            }

            else -> {
                TrailDetailsError(
                    message =
                        state.error
                            ?: "Unable to load trail.",
                    modifier = Modifier.padding(padding)
                )
            }
        }
    }
}

@Composable
private fun TrailDetailsContent(
    trail: Trail,

    isFavorite: Boolean,
    favoriteLoading: Boolean,
    favoriteError: String?,
    onToggleFavorite: () -> Unit,

    weather: TrailWeather?,
    weatherLoading: Boolean,
    weatherError: String?,

    reviewsState: ReviewsUiState,
    onSubmitReview: (Int, String) -> Unit,
    onDeleteMyReview: () -> Unit,

    activeHazards: List<HazardReport>,
    onReportHazard: (HazardType, String) -> Unit,

    onStartHike: () -> Unit,
    onViewOnMap: () -> Unit,
    onPlanHike: () -> Unit,
    onAskChatbot: () -> Unit,
    onShare: () -> Unit,

    modifier: Modifier = Modifier
) {

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(
                    rememberScrollState()
                )
                .padding(20.dp),
        verticalArrangement =
            Arrangement.spacedBy(18.dp)
    ) {

        TrailHeroCard(trail)

        TrailPrimaryActions(
            isFavorite = isFavorite,
            favoriteLoading = favoriteLoading,
            onToggleFavorite = onToggleFavorite,
            onStartHike = onStartHike,
            onViewOnMap = onViewOnMap,
            onPlanHike = onPlanHike,
            onAskChatbot = onAskChatbot,
            onShare = onShare
        )

        favoriteError?.let { message ->
            MessageCard(
                message = message,
                isError = true
            )
        }

        WeatherSection(weather = weather, loading = weatherLoading, error = weatherError)

        HazardsSection(hazards = activeHazards, onReportHazard = onReportHazard)

        TrailSummaryCard(trail)

        DescriptionSection(trail)

        TrailStatisticsCard(trail)

        AccessibilitySection(trail)

        ScenerySection(trail)

        ReviewsSection(
            reviewsState = reviewsState,
            fallbackRating = trail.averageRating,
            fallbackCount = trail.reviewCount,
            onSubmitReview = onSubmitReview,
            onDeleteMyReview = onDeleteMyReview
        )

        CoordinatesSection(trail)

        Spacer(
            modifier = Modifier.height(8.dp)
        )
    }
}

@Composable
private fun WeatherSection(
    weather: TrailWeather?,
    loading: Boolean,
    error: String?
) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.size(8.dp))
                Text("Weather", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            when {
                loading -> Text("Loading weather...", style = MaterialTheme.typography.bodySmall)
                weather != null -> {
                    Text(
                        "${weather.temperatureC.toInt()}°C · ${weather.condition}",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        "Humidity ${weather.humidityPercent}% · Wind ${weather.windSpeedKmh.toInt()} km/h",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (weather.isStale) {
                        Text(
                            "Showing last known reading (offline).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                error != null -> Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun HazardsSection(
    hazards: List<HazardReport>,
    onReportHazard: (HazardType, String) -> Unit
) {
    var showDialog by remember { androidx.compose.runtime.mutableStateOf(false) }
    var selectedType by remember { androidx.compose.runtime.mutableStateOf(HazardType.OTHER) }
    var description by remember { androidx.compose.runtime.mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Hazards", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = { showDialog = true }) { Text("Report") }
        }

        if (hazards.isEmpty()) {
            Text("No active hazards reported for this trail.", style = MaterialTheme.typography.bodySmall)
        } else {
            hazards.forEach { hazard ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.size(8.dp))
                        Column {
                            Text(hazard.type.name.replace('_', ' '), fontWeight = FontWeight.Bold)
                            Text(hazard.description, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Report a hazard") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HazardType.entries.forEach { type ->
                            AssistChip(
                                onClick = { selectedType = type },
                                label = { Text(type.name.replace('_', ' ')) },
                                colors = if (type == selectedType) {
                                    androidx.compose.material3.AssistChipDefaults.assistChipColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer
                                    )
                                } else {
                                    androidx.compose.material3.AssistChipDefaults.assistChipColors()
                                }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onReportHazard(selectedType, description)
                    showDialog = false
                    description = ""
                }) { Text("Submit") }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ReviewsSection(
    reviewsState: ReviewsUiState,
    fallbackRating: Double,
    fallbackCount: Int,
    onSubmitReview: (Int, String) -> Unit,
    onDeleteMyReview: () -> Unit
) {
    var showDialog by remember { androidx.compose.runtime.mutableStateOf(false) }
    var rating by remember { androidx.compose.runtime.mutableStateOf(5) }
    var comment by remember { androidx.compose.runtime.mutableStateOf("") }

    val displayRating = if (reviewsState.reviewCount > 0) reviewsState.averageRating else fallbackRating
    val displayCount = if (reviewsState.reviewCount > 0) reviewsState.reviewCount else fallbackCount

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Reviews", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("★ %.1f (%d)".format(displayRating, displayCount), style = MaterialTheme.typography.bodyMedium)
            }
            TextButton(onClick = {
                rating = reviewsState.myReview?.rating ?: 5
                comment = reviewsState.myReview?.comment.orEmpty()
                showDialog = true
            }) {
                Icon(Icons.Rounded.RateReview, contentDescription = null)
                Text(if (reviewsState.myReview != null) "  Edit" else "  Write")
            }
        }

        if (reviewsState.reviews.isEmpty()) {
            Text("No reviews yet. Be the first to share your experience.", style = MaterialTheme.typography.bodySmall)
        } else {
            reviewsState.reviews.take(5).forEach { review ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row {
                            Text(review.userDisplayName.ifBlank { "MorisTrails hiker" }, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text("★ ${review.rating}")
                        }
                        if (review.comment.isNotBlank()) {
                            Text(review.comment, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Your review") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row {
                        (1..5).forEach { value ->
                            IconButton(onClick = { rating = value }) {
                                Icon(
                                    if (value <= rating) Icons.Rounded.Star else Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = if (value <= rating) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text("Comment") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSubmitReview(rating, comment)
                    showDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                if (reviewsState.myReview != null) {
                    TextButton(onClick = {
                        onDeleteMyReview()
                        showDialog = false
                    }) { Text("Delete") }
                } else {
                    TextButton(onClick = { showDialog = false }) { Text("Cancel") }
                }
            }
        )
    }
}

@Composable
private fun TrailHeroCard(
    trail: Trail
) {

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors =
            CardDefaults.cardColors(
                containerColor =
                    MaterialTheme
                        .colorScheme
                        .primaryContainer
            )
    ) {

        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement =
                Arrangement.spacedBy(14.dp)
        ) {

            Icon(
                imageVector =
                    Icons.Rounded.Landscape,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint =
                    MaterialTheme
                        .colorScheme
                        .primary
            )

            Text(
                text = trail.name,
                style =
                    MaterialTheme
                        .typography
                        .headlineMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                verticalAlignment =
                    Alignment.CenterVertically
            ) {

                Icon(
                    imageVector =
                        Icons.Rounded.LocationOn,
                    contentDescription = "Location",
                    modifier = Modifier.size(18.dp)
                )

                Spacer(
                    modifier = Modifier.size(6.dp)
                )

                Text(trail.location)

                Spacer(
                    modifier = Modifier.weight(1f)
                )

                Icon(
                    imageVector =
                        Icons.Rounded.Star,
                    contentDescription = "Rating",
                    modifier = Modifier.size(18.dp)
                )

                Spacer(
                    modifier = Modifier.size(4.dp)
                )

                Text(
                    "${String.format("%.1f", trail.averageRating)} (${trail.reviewCount})"
                )
            }

            FlowRow(
                horizontalArrangement =
                    Arrangement.spacedBy(8.dp),
                verticalArrangement =
                    Arrangement.spacedBy(8.dp)
            ) {

                AssistChip(
                    onClick = {},
                    label = {
                        Text(trail.difficulty)
                    }
                )

                AssistChip(
                    onClick = {},
                    label = {
                        Text("${trail.distanceKm} km")
                    }
                )

                AssistChip(
                    onClick = {},
                    label = {
                        Text(trail.durationLabel)
                    }
                )
            }
        }
    }
}
@Composable
private fun TrailPrimaryActions(
    isFavorite: Boolean,
    favoriteLoading: Boolean,
    onToggleFavorite: () -> Unit,
    onStartHike: () -> Unit,
    onViewOnMap: () -> Unit,
    onPlanHike: () -> Unit,
    onAskChatbot: () -> Unit,
    onShare: () -> Unit
) {

    Column(
        verticalArrangement =
            Arrangement.spacedBy(10.dp)
    ) {

        Button(
            onClick = onStartHike,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
        ) {

            Icon(
                imageVector = Icons.Rounded.Route,
                contentDescription = null
            )

            Spacer(
                modifier =
                    Modifier.size(8.dp)
            )

            Text("Start Hike")
        }

        Row(
            horizontalArrangement =
                Arrangement.spacedBy(10.dp)
        ) {

            OutlinedButton(
                onClick = onToggleFavorite,
                enabled = !favoriteLoading,
                modifier =
                    Modifier.weight(1f)
            ) {

                if (favoriteLoading) {

                    CircularProgressIndicator(
                        modifier =
                            Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )

                } else {

                    Icon(
                        imageVector =
                            if (isFavorite) {
                                Icons.Rounded.Favorite
                            } else {
                                Icons.Rounded.FavoriteBorder
                            },
                        contentDescription =
                            if (isFavorite) {
                                "Remove from favourites"
                            } else {
                                "Save trail"
                            }
                    )
                }

                Spacer(
                    modifier =
                        Modifier.size(6.dp)
                )

                Text(
                    if (isFavorite) {
                        "Saved"
                    } else {
                        "Save"
                    }
                )
            }

            OutlinedButton(
                onClick = onShare,
                modifier =
                    Modifier.weight(1f)
            ) {

                Icon(
                    imageVector =
                        Icons.Rounded.Share,
                    contentDescription = null
                )

                Spacer(
                    modifier =
                        Modifier.size(6.dp)
                )

                Text("Share")
            }
        }

        OutlinedButton(
            onClick = onViewOnMap,
            modifier =
                Modifier.fillMaxWidth()
        ) {

            Icon(
                imageVector =
                    Icons.Rounded.Map,
                contentDescription = null
            )

            Spacer(
                modifier =
                    Modifier.size(8.dp)
            )

            Text(
                "View on MorisTrails Map"
            )
        }

        Row(
            horizontalArrangement =
                Arrangement.spacedBy(10.dp)
        ) {

            OutlinedButton(
                onClick = onPlanHike,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text("Plan this hike")
            }

            OutlinedButton(
                onClick = onAskChatbot,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Chat,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text("Ask assistant")
            }
        }
    }
}

@Composable
private fun MessageCard(
    message: String,
    isError: Boolean
) {

    Card(
        modifier =
            Modifier.fillMaxWidth(),
        colors =
            CardDefaults.cardColors(
                containerColor =
                    if (isError) {
                        MaterialTheme
                            .colorScheme
                            .errorContainer
                    } else {
                        MaterialTheme
                            .colorScheme
                            .secondaryContainer
                    }
            )
    ) {

        Text(
            text = message,
            modifier =
                Modifier.padding(14.dp),
            color =
                if (isError) {
                    MaterialTheme
                        .colorScheme
                        .onErrorContainer
                } else {
                    MaterialTheme
                        .colorScheme
                        .onSecondaryContainer
                }
        )
    }
}

@Composable
private fun TrailSummaryCard(
    trail: Trail
) {

    Card(
        modifier =
            Modifier.fillMaxWidth(),
        shape =
            RoundedCornerShape(20.dp)
    ) {

        Column(
            modifier =
                Modifier.padding(18.dp),
            verticalArrangement =
                Arrangement.spacedBy(14.dp)
        ) {

            Text(
                text = "Trail summary",
                style =
                    MaterialTheme
                        .typography
                        .titleMedium,
                fontWeight =
                    FontWeight.Bold
            )

            DetailRow(
                icon =
                    Icons.Rounded.Route,
                label = "Distance",
                value =
                    "${trail.distanceKm} km"
            )

            DetailRow(
                icon =
                    Icons.Rounded.Timer,
                label =
                    "Estimated duration",
                value =
                    trail.durationLabel
            )

            DetailRow(
                icon =
                    Icons.Rounded.Landscape,
                label = "Difficulty",
                value =
                    trail.difficulty
            )
        }
    }
}

@Composable
private fun DescriptionSection(
    trail: Trail
) {

    Column(
        verticalArrangement =
            Arrangement.spacedBy(8.dp)
    ) {

        Text(
            text =
                "About this trail",
            style =
                MaterialTheme
                    .typography
                    .titleLarge,
            fontWeight =
                FontWeight.Bold
        )

        Text(
            text =
                trail.description,
            style =
                MaterialTheme
                    .typography
                    .bodyLarge
        )
    }
}

@Composable
private fun TrailStatisticsCard(
    trail: Trail
) {

    Card(
        modifier =
            Modifier.fillMaxWidth(),
        shape =
            RoundedCornerShape(20.dp)
    ) {

        Column(
            modifier =
                Modifier.padding(18.dp),
            verticalArrangement =
                Arrangement.spacedBy(14.dp)
        ) {

            Text(
                text = "Elevation",
                style =
                    MaterialTheme
                        .typography
                        .titleMedium,
                fontWeight =
                    FontWeight.Bold
            )

            DetailRow(
                icon =
                    Icons.Rounded.Landscape,
                label =
                    "Elevation gain",
                value =
                    "${trail.elevationGainM} m"
            )

            DetailRow(
                icon =
                    Icons.Rounded.Landscape,
                label =
                    "Highest elevation",
                value =
                    "${trail.highestElevationM} m"
            )
        }
    }
}

@Composable
private fun AccessibilitySection(
    trail: Trail
) {

    Column(
        verticalArrangement =
            Arrangement.spacedBy(10.dp)
    ) {

        Text(
            text = "Accessibility",
            style =
                MaterialTheme
                    .typography
                    .titleLarge,
            fontWeight =
                FontWeight.Bold
        )

        DetailRow(
            icon =
                Icons.Rounded.Landscape,
            label =
                "Family friendly",
            value =
                yesNo(
                    trail.familyFriendly
                )
        )

        DetailRow(
            icon =
                Icons.Rounded.Pets,
            label =
                "Dog friendly",
            value =
                yesNo(
                    trail.dogFriendly
                )
        )

        DetailRow(
            icon =
                Icons.Rounded.Wc,
            label =
                "Wheelchair accessible",
            value =
                yesNo(
                    trail.wheelchairAccessible
                )
        )
    }
}

@Composable
private fun ScenerySection(
    trail: Trail
) {

    if (trail.sceneryTypes.isEmpty()) {
        return
    }

    Column(
        verticalArrangement =
            Arrangement.spacedBy(10.dp)
    ) {

        Text(
            text = "Scenery",
            style =
                MaterialTheme
                    .typography
                    .titleLarge,
            fontWeight =
                FontWeight.Bold
        )

        FlowRow(
            horizontalArrangement =
                Arrangement.spacedBy(8.dp),
            verticalArrangement =
                Arrangement.spacedBy(8.dp)
        ) {

            trail.sceneryTypes
                .forEach { type ->

                    AssistChip(
                        onClick = {},
                        label = {
                            Text(type)
                        }
                    )
                }
        }
    }
}

@Composable
private fun CoordinatesSection(
    trail: Trail
) {

    Card(
        modifier =
            Modifier.fillMaxWidth(),
        shape =
            RoundedCornerShape(20.dp)
    ) {

        Column(
            modifier =
                Modifier.padding(18.dp),
            verticalArrangement =
                Arrangement.spacedBy(8.dp)
        ) {

            Text(
                text =
                    "Location coordinates",
                style =
                    MaterialTheme
                        .typography
                        .titleMedium,
                fontWeight =
                    FontWeight.Bold
            )

            Text(
                text =
                    "Latitude: ${trail.latitude}"
            )

            Text(
                text =
                    "Longitude: ${trail.longitude}"
            )
        }
    }
}

@Composable
private fun DetailRow(
    icon: ImageVector,
    label: String,
    value: String
) {

    Row(
        modifier =
            Modifier.fillMaxWidth(),
        verticalAlignment =
            Alignment.CenterVertically
    ) {

        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier =
                Modifier.size(20.dp),
            tint =
                MaterialTheme
                    .colorScheme
                    .primary
        )

        Spacer(
            modifier =
                Modifier.size(10.dp)
        )

        Text(
            text = label,
            modifier =
                Modifier.weight(1f),
            fontWeight =
                FontWeight.SemiBold
        )

        Text(
            text = value
        )
    }
}

@Composable
private fun LoadingTrailDetails(
    modifier: Modifier = Modifier
) {

    Box(
        modifier =
            modifier.fillMaxSize(),
        contentAlignment =
            Alignment.Center
    ) {

        CircularProgressIndicator()
    }
}

@Composable
private fun TrailDetailsError(
    message: String,
    modifier: Modifier = Modifier
) {

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .padding(24.dp),
        verticalArrangement =
            Arrangement.Center,
        horizontalAlignment =
            Alignment.CenterHorizontally
    ) {

        Text(
            text =
                "Unable to load trail",
            style =
                MaterialTheme
                    .typography
                    .titleMedium,
            fontWeight =
                FontWeight.Bold
        )

        Spacer(
            modifier =
                Modifier.height(8.dp)
        )

        Text(
            text = message
        )
    }
}

private fun yesNo(
    value: Boolean
): String {

    return if (value) {
        "Yes"
    } else {
        "No"
    }
}