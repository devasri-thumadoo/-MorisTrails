package mu.moristrails.feature.home.presentation

import androidx.compose.foundation.clickable

import androidx.compose.foundation.layout.Arrangement

import androidx.compose.foundation.layout.Box

import androidx.compose.foundation.layout.Column

import androidx.compose.foundation.layout.PaddingValues

import androidx.compose.foundation.layout.Row

import androidx.compose.foundation.layout.Spacer

import androidx.compose.foundation.layout.fillMaxSize

import androidx.compose.foundation.layout.fillMaxWidth

import androidx.compose.foundation.layout.height

import androidx.compose.foundation.layout.padding

import androidx.compose.foundation.layout.size

import androidx.compose.foundation.lazy.LazyColumn

import androidx.compose.foundation.lazy.LazyRow

import androidx.compose.foundation.lazy.items

import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.foundation.text.KeyboardOptions

import androidx.compose.material.icons.Icons

import androidx.compose.material.icons.rounded.Explore

import androidx.compose.material.icons.rounded.Landscape

import androidx.compose.material.icons.rounded.LocationOn

import androidx.compose.material.icons.rounded.Person

import androidx.compose.material.icons.rounded.Search

import androidx.compose.material.icons.rounded.Star

import androidx.compose.material3.AssistChip

import androidx.compose.material3.Card

import androidx.compose.material3.CardDefaults

import androidx.compose.material3.CircularProgressIndicator

import androidx.compose.material3.ExperimentalMaterial3Api

import androidx.compose.material3.Icon

import androidx.compose.material3.IconButton

import androidx.compose.material3.MaterialTheme

import androidx.compose.material3.OutlinedTextField

import androidx.compose.material3.Scaffold

import androidx.compose.material3.Text

import androidx.compose.material3.TextButton

import androidx.compose.material3.TopAppBar

import androidx.compose.runtime.Composable

import androidx.compose.runtime.getValue

import androidx.compose.runtime.mutableStateOf

import androidx.compose.runtime.setValue

import androidx.compose.ui.Alignment

import androidx.compose.ui.Modifier

import androidx.compose.ui.text.font.FontWeight

import androidx.compose.ui.text.input.KeyboardType

import androidx.compose.ui.unit.dp

import androidx.hilt.navigation.compose.hiltViewModel

import androidx.lifecycle.ViewModel

import androidx.lifecycle.viewModelScope

import dagger.hilt.android.lifecycle.HiltViewModel

import javax.inject.Inject

import kotlinx.coroutines.Job

import kotlinx.coroutines.flow.catch

import kotlinx.coroutines.launch

import mu.moristrails.feature.auth.domain.AuthRepository

import mu.moristrails.feature.auth.domain.AuthUser

import mu.moristrails.feature.profile.domain.UserProfileRepository

import mu.moristrails.feature.trails.domain.Trail

import mu.moristrails.feature.trails.domain.TrailRepository

data class HomeUiState(

    val loading: Boolean = true,

    val user: AuthUser? = null,

    val trails: List<Trail> = emptyList(),

    val query: String = "",

    val error: String? = null

) {

    val filteredTrails: List<Trail>

        get() =

            if (query.isBlank()) {

                trails

            } else {

                trails.filter { trail ->

                    trail.name.contains(

                        query,

                        ignoreCase = true

                    ) ||

                            trail.location.contains(

                                query,

                                ignoreCase = true

                            ) ||

                            trail.difficulty.contains(

                                query,

                                ignoreCase = true

                            ) ||

                            trail.sceneryTypes.any { scenery ->

                                scenery.contains(

                                    query,

                                    ignoreCase = true

                                )

                            }

                }

            }

    val popularTrails: List<Trail>

        get() =

            trails

                .sortedByDescending(

                    Trail::popularityScore

                )

                .take(5)

}

@HiltViewModel

class HomeViewModel @Inject constructor(

    private val authRepository: AuthRepository,

    private val trailRepository: TrailRepository,

    private val profileRepository: UserProfileRepository

) : ViewModel() {

    var state by mutableStateOf(

        HomeUiState()

    )

        private set

    private var trailJob: Job? = null

    init {

        viewModelScope.launch {

            authRepository

                .currentUser

                .collect { user ->

                    state =

                        state.copy(

                            user = user

                        )

                    if (user != null) {

                        profileRepository

                            .ensureProfile(user)

                    }

                }

        }

        observeTrails()

    }

    private fun observeTrails() {

        trailJob?.cancel()

        trailJob =

            viewModelScope.launch {

                trailRepository

                    .observeTrails()

                    .catch { throwable ->

                        state =

                            state.copy(

                                loading = false,

                                error =

                                    throwable.message

                                        ?: "Unable to load trails."

                            )

                    }

                    .collect { trails ->

                        state =

                            state.copy(

                                loading = false,

                                trails = trails,

                                error = null

                            )

                    }

            }

    }

    fun updateQuery(

        value: String

    ) {

        state =

            state.copy(

                query = value

            )

    }

    fun retry() {

        state =

            state.copy(

                loading = true,

                error = null

            )

        observeTrails()

    }

    fun logout(

        done: () -> Unit

    ) =

        viewModelScope.launch {

            authRepository.signOut()

            done()

        }

}

@OptIn(

    ExperimentalMaterial3Api::class

)

@Composable

fun HomeRoute(

    onLoggedOut: () -> Unit,

    onTrailSelected: (String) -> Unit,

    onProfile: () -> Unit,

    viewModel: HomeViewModel =

        hiltViewModel()

) {

    val state =

        viewModel.state

    Scaffold(

        topBar = {

            TopAppBar(

                title = {

                    Text(

                        "MorisTrails"

                    )

                },

                actions = {

                    IconButton(

                        onClick =

                            onProfile

                    ) {

                        Icon(

                            imageVector =

                                Icons.Rounded.Person,

                            contentDescription =

                                "Profile"

                        )

                    }

                    TextButton(

                        onClick = {

                            viewModel.logout(

                                onLoggedOut

                            )

                        }

                    ) {

                        Text(

                            "Logout"

                        )

                    }

                }

            )

        }

    ) { padding ->

        when {

            state.loading ->

                LoadingState(

                    modifier =

                        Modifier.padding(

                            padding

                        )

                )

            state.error != null &&

                    state.trails.isEmpty() ->

                ErrorState(

                    message =

                        state.error

                            ?: "Unable to load trails.",

                    onRetry =

                        viewModel::retry,

                    modifier =

                        Modifier.padding(

                            padding

                        )

                )

            else ->

                HomeContent(

                    state = state,

                    onQueryChange =

                        viewModel::updateQuery,

                    onTrailSelected =

                        onTrailSelected,

                    modifier =

                        Modifier.padding(

                            padding

                        )

                )

        }

    }

}

@Composable

private fun HomeContent(

    state: HomeUiState,

    onQueryChange: (String) -> Unit,

    onTrailSelected: (String) -> Unit,

    modifier: Modifier = Modifier

) {

    LazyColumn(

        modifier =

            modifier.fillMaxSize(),

        contentPadding =

            PaddingValues(

                bottom = 32.dp

            ),

        verticalArrangement =

            Arrangement.spacedBy(

                16.dp

            )

    ) {

        item {

            Column(

                modifier =

                    Modifier.padding(

                        horizontal = 20.dp,

                        vertical = 12.dp

                    )

            ) {

                Text(

                    text =

                        "Welcome, ${

                            state.user

                                ?.displayName

                                ?.ifBlank {

                                    "Hiker"

                                }

                                ?: "Hiker"

                        }",

                    style =

                        MaterialTheme

                            .typography

                            .headlineSmall,

                    fontWeight =

                        FontWeight.Bold

                )

                Text(

                    text =

                        "Discover Mauritius, one trail at a time.",

                    style =

                        MaterialTheme

                            .typography

                            .bodyMedium,

                    color =

                        MaterialTheme

                            .colorScheme

                            .onSurfaceVariant

                )

            }

        }

        item {

            Card(

                modifier =

                    Modifier

                        .padding(

                            horizontal = 20.dp

                        )

                        .fillMaxWidth(),

                shape =

                    RoundedCornerShape(

                        24.dp

                    ),

                colors =

                    CardDefaults.cardColors(

                        containerColor =

                            MaterialTheme

                                .colorScheme

                                .primaryContainer

                    )

            ) {

                Row(

                    modifier =

                        Modifier.padding(

                            20.dp

                        ),

                    verticalAlignment =

                        Alignment.CenterVertically

                ) {

                    Icon(

                        imageVector =

                            Icons.Rounded.Explore,

                        contentDescription =

                            null,

                        modifier =

                            Modifier.size(

                                48.dp

                            ),

                        tint =

                            MaterialTheme

                                .colorScheme

                                .primary

                    )

                    Spacer(

                        modifier =

                            Modifier.size(

                                16.dp

                            )

                    )

                    Column {

                        Text(

                            text =

                                "${state.trails.size} trails ready to explore",

                            fontWeight =

                                FontWeight.Bold,

                            style =

                                MaterialTheme

                                    .typography

                                    .titleMedium

                        )

                        Text(

                            text =

                                "Search by trail, location, difficulty or scenery."

                        )

                    }

                }

            }

        }

        item {

            OutlinedTextField(

                value =

                    state.query,

                onValueChange =

                    onQueryChange,

                modifier =

                    Modifier

                        .padding(

                            horizontal = 20.dp

                        )

                        .fillMaxWidth(),

                leadingIcon = {

                    Icon(

                        imageVector =

                            Icons.Rounded.Search,

                        contentDescription =

                            null

                    )

                },

                label = {

                    Text(

                        "Search trails"

                    )

                },

                singleLine = true,

                keyboardOptions =

                    KeyboardOptions(

                        keyboardType =

                            KeyboardType.Text

                    )

            )

        }

        if (

            state.query.isBlank() &&

            state.popularTrails.isNotEmpty()

        ) {

            item {

                SectionTitle(

                    "Popular trails"

                )

            }

            item {

                LazyRow(

                    contentPadding =

                        PaddingValues(

                            horizontal = 20.dp

                        ),

                    horizontalArrangement =

                        Arrangement.spacedBy(

                            12.dp

                        )

                ) {

                    items(

                        items =

                            state.popularTrails,

                        key =

                            Trail::id

                    ) { trail ->

                        PopularTrailCard(

                            trail =

                                trail,

                            onTrailSelected =

                                onTrailSelected

                        )

                    }

                }

            }

        }

        item {

            SectionTitle(

                if (

                    state.query.isBlank()

                ) {

                    "All trails"

                } else {

                    "Search results"

                }

            )

        }

        if (

            state.filteredTrails.isEmpty()

        ) {

            item {

                EmptyState(

                    message =

                        if (

                            state.query.isBlank()

                        ) {

                            "No trails available yet."

                        } else {

                            "No trails match \"${state.query}\"."

                        }

                )

            }

        } else {

            items(

                items =

                    state.filteredTrails,

                key =

                    Trail::id

            ) { trail ->

                TrailListCard(

                    trail =

                        trail,

                    onClick = {

                        onTrailSelected(

                            trail.id

                        )

                    },

                    modifier =

                        Modifier.padding(

                            horizontal = 20.dp

                        )

                )

            }

        }

    }

}
@Composable

private fun SectionTitle(

    text: String

) {

    Text(

        text = text,

        modifier =

            Modifier.padding(

                horizontal = 20.dp

            ),

        style =

            MaterialTheme

                .typography

                .titleLarge,

        fontWeight =

            FontWeight.Bold

    )

}

@Composable

private fun PopularTrailCard(

    trail: Trail,

    onTrailSelected: (String) -> Unit

) {

    Card(

        modifier =

            Modifier

                .size(

                    width = 250.dp,

                    height = 170.dp

                )

                .clickable {

                    onTrailSelected(

                        trail.id

                    )

                },

        shape =

            RoundedCornerShape(

                22.dp

            )

    ) {

        Column(

            modifier =

                Modifier.padding(

                    18.dp

                ),

            verticalArrangement =

                Arrangement.SpaceBetween

        ) {

            Icon(

                imageVector =

                    Icons.Rounded.Landscape,

                contentDescription =

                    null,

                modifier =

                    Modifier.size(

                        42.dp

                    ),

                tint =

                    MaterialTheme

                        .colorScheme

                        .primary

            )

            Column {

                Text(

                    text =

                        trail.name,

                    fontWeight =

                        FontWeight.Bold

                )

                Text(

                    text =

                        trail.location,

                    style =

                        MaterialTheme

                            .typography

                            .bodySmall

                )

                Spacer(

                    modifier =

                        Modifier.height(

                            6.dp

                        )

                )

                Text(

                    text =

                        "${trail.distanceKm} km • ${trail.difficulty}"

                )

            }

        }

    }

}

@Composable

private fun TrailListCard(

    trail: Trail,

    onClick: () -> Unit,

    modifier: Modifier = Modifier

) {

    Card(

        modifier =

            modifier

                .fillMaxWidth()

                .clickable(

                    onClick = onClick

                ),

        shape =

            RoundedCornerShape(

                20.dp

            )

    ) {

        Column(

            modifier =

                Modifier.padding(

                    18.dp

                )

        ) {

            Row(

                verticalAlignment =

                    Alignment.CenterVertically

            ) {

                Icon(

                    imageVector =

                        Icons.Rounded.Landscape,

                    contentDescription =

                        null,

                    modifier =

                        Modifier.size(

                            42.dp

                        ),

                    tint =

                        MaterialTheme

                            .colorScheme

                            .primary

                )

                Spacer(

                    modifier =

                        Modifier.size(

                            14.dp

                        )

                )

                Column(

                    modifier =

                        Modifier.weight(

                            1f

                        )

                ) {

                    Text(

                        text =

                            trail.name,

                        fontWeight =

                            FontWeight.Bold

                    )

                    Row(

                        verticalAlignment =

                            Alignment.CenterVertically

                    ) {

                        Icon(

                            imageVector =

                                Icons.Rounded.LocationOn,

                            contentDescription =

                                null,

                            modifier =

                                Modifier.size(

                                    16.dp

                                )

                        )

                        Text(

                            text =

                                trail.location,

                            style =

                                MaterialTheme

                                    .typography

                                    .bodySmall

                        )

                    }

                }

                Column(

                    horizontalAlignment =

                        Alignment.End

                ) {

                    Row(

                        verticalAlignment =

                            Alignment.CenterVertically

                    ) {

                        Icon(

                            imageVector =

                                Icons.Rounded.Star,

                            contentDescription =

                                null,

                            modifier =

                                Modifier.size(

                                    16.dp

                                )

                        )

                        Text(

                            text =

                                String.format(

                                    "%.1f",

                                    trail.averageRating

                                )

                        )

                    }

                    Text(

                        text =

                            "${trail.distanceKm} km",

                        style =

                            MaterialTheme

                                .typography

                                .bodySmall

                    )

                }

            }

            Spacer(

                modifier =

                    Modifier.height(

                        12.dp

                    )

            )

            Row(

                horizontalArrangement =

                    Arrangement.spacedBy(

                        8.dp

                    )

            ) {

                AssistChip(

                    onClick = {},

                    label = {

                        Text(

                            trail.difficulty

                        )

                    }

                )

                AssistChip(

                    onClick = {},

                    label = {

                        Text(

                            trail.durationLabel

                        )

                    }

                )

                if (

                    trail.familyFriendly

                ) {

                    AssistChip(

                        onClick = {},

                        label = {

                            Text(

                                "Family"

                            )

                        }

                    )

                }

            }

        }

    }

}

@Composable

private fun LoadingState(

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

private fun ErrorState(

    message: String,

    onRetry: () -> Unit,

    modifier: Modifier = Modifier

) {

    Column(

        modifier =

            modifier

                .fillMaxSize()

                .padding(

                    24.dp

                ),

        horizontalAlignment =

            Alignment.CenterHorizontally,

        verticalArrangement =

            Arrangement.Center

    ) {

        Text(

            text =

                "Unable to load trails",

            fontWeight =

                FontWeight.Bold

        )

        Spacer(

            modifier =

                Modifier.height(

                    8.dp

                )

        )

        Text(

            text = message

        )

        TextButton(

            onClick =

                onRetry

        ) {

            Text(

                "Retry"

            )

        }

    }

}

@Composable

private fun EmptyState(

    message: String

) {

    Card(

        modifier =

            Modifier

                .padding(

                    horizontal = 20.dp

                )

                .fillMaxWidth()

    ) {

        Text(

            text = message,

            modifier =

                Modifier.padding(

                    24.dp

                )

        )

    }

}
