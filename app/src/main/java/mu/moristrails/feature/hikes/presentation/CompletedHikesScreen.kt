package mu.moristrails.feature.hikes.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Timer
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompletedHikesRoute(
    onBack: () -> Unit,
    onHikeSelected: (String) -> Unit = {},
    viewModel: CompletedHikesViewModel = hiltViewModel()
) {

    val state by viewModel.state

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("Completed Hikes")
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { padding ->

        when {

            state.loading -> {
                CompletedHikesLoading(
                    modifier =
                        Modifier.padding(padding)
                )
            }

            state.error != null -> {
                CompletedHikesError(
                    message =
                        state.error
                            ?: "Unable to load completed hikes.",
                    modifier =
                        Modifier.padding(padding)
                )
            }

            state.hikes.isEmpty() -> {
                CompletedHikesEmpty(
                    modifier =
                        Modifier.padding(padding)
                )
            }

            else -> {
                CompletedHikesContent(
                    hikes = state.hikes,
                    onHikeSelected = onHikeSelected,
                    modifier =
                        Modifier.padding(padding)
                )
            }
        }
    }
}

@Composable
private fun CompletedHikesContent(
    hikes: List<CompletedHikeItem>,
    onHikeSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {

    LazyColumn(
        modifier =
            modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
        verticalArrangement =
            Arrangement.spacedBy(14.dp)
    ) {

        item {

            Spacer(
                modifier =
                    Modifier.height(8.dp)
            )

            Text(
                text =
                    if (hikes.size == 1) {
                        "1 hike completed"
                    } else {
                        "${hikes.size} hikes completed"
                    },
                style =
                    MaterialTheme
                        .typography
                        .titleMedium,
                fontWeight =
                    FontWeight.SemiBold
            )

            Spacer(
                modifier =
                    Modifier.height(4.dp)
            )

            Text(
                text =
                    "Your hiking history is saved here.",
                style =
                    MaterialTheme
                        .typography
                        .bodyMedium,
                color =
                    MaterialTheme
                        .colorScheme
                        .onSurfaceVariant
            )

            Spacer(
                modifier =
                    Modifier.height(10.dp)
            )
        }

        items(
            items = hikes,
            key = { hike ->
                hike.id
            }
        ) { hike ->

            CompletedHikeCard(
                hike = hike,
                onClick = { onHikeSelected(hike.id) }
            )
        }

        item {
            Spacer(
                modifier =
                    Modifier.height(20.dp)
            )
        }
    }
}

@Composable
private fun CompletedHikeCard(
    hike: CompletedHikeItem,
    onClick: () -> Unit
) {

    Card(
        onClick = onClick,
        modifier =
            Modifier.fillMaxWidth(),
        shape =
            RoundedCornerShape(20.dp),
        colors =
            CardDefaults.cardColors(
                containerColor =
                    MaterialTheme
                        .colorScheme
                        .surfaceContainer
            )
    ) {

        Column(
            modifier =
                Modifier.padding(18.dp),
            verticalArrangement =
                Arrangement.spacedBy(12.dp)
        ) {

            Row(
                modifier =
                    Modifier.fillMaxWidth(),
                verticalAlignment =
                    Alignment.CenterVertically
            ) {

                Icon(
                    imageVector =
                        Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint =
                        MaterialTheme
                            .colorScheme
                            .primary,
                    modifier =
                        Modifier.size(28.dp)
                )

                Spacer(
                    modifier =
                        Modifier.size(10.dp)
                )

                Column(
                    modifier =
                        Modifier.weight(1f)
                ) {

                    Text(
                        text = hike.trailName,
                        style =
                            MaterialTheme
                                .typography
                                .titleMedium,
                        fontWeight =
                            FontWeight.Bold
                    )

                    Text(
                        text =
                            formatCompletedDate(
                                hike.completedAt
                            ),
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

            Row(
                verticalAlignment =
                    Alignment.CenterVertically
            ) {

                Icon(
                    imageVector =
                        Icons.Rounded.Timer,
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
                        Modifier.size(8.dp)
                )

                Text(
                    text =
                        "Duration: ${formatDuration(hike.durationMinutes)}"
                )
            }

            Row(
                verticalAlignment =
                    Alignment.CenterVertically
            ) {

                Icon(
                    imageVector =
                        Icons.Rounded.Landscape,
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
                        Modifier.size(8.dp)
                )

                Text(
                    text =
                        "Trail ID: ${hike.trailId}"
                )
            }
        }
    }
}

@Composable
private fun CompletedHikesLoading(
    modifier: Modifier = Modifier
) {

    Column(
        modifier =
            modifier.fillMaxSize(),
        verticalArrangement =
            Arrangement.Center,
        horizontalAlignment =
            Alignment.CenterHorizontally
    ) {

        CircularProgressIndicator()

        Spacer(
            modifier =
                Modifier.height(12.dp)
        )

        Text(
            text =
                "Loading completed hikes..."
        )
    }
}

@Composable
private fun CompletedHikesEmpty(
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

        Icon(
            imageVector =
                Icons.Rounded.Landscape,
            contentDescription = null,
            modifier =
                Modifier.size(64.dp),
            tint =
                MaterialTheme
                    .colorScheme
                    .primary
        )

        Spacer(
            modifier =
                Modifier.height(16.dp)
        )

        Text(
            text =
                "No completed hikes yet",
            style =
                MaterialTheme
                    .typography
                    .titleLarge,
            fontWeight =
                FontWeight.Bold
        )

        Spacer(
            modifier =
                Modifier.height(8.dp)
        )

        Text(
            text =
                "Complete your first trail and it will appear here.",
            style =
                MaterialTheme
                    .typography
                    .bodyMedium
        )
    }
}

@Composable
private fun CompletedHikesError(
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
                "Unable to load hiking history",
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

private fun formatCompletedDate(
    timestamp: Long
): String {

    if (timestamp <= 0L) {
        return "Unknown date"
    }

    val formatter =
        SimpleDateFormat(
            "dd MMMM yyyy, HH:mm",
            Locale.getDefault()
        )

    return formatter.format(
        Date(timestamp)
    )
}

private fun formatDuration(
    minutes: Int
): String {

    if (minutes <= 0) {
        return "Less than 1 min"
    }

    if (minutes < 60) {
        return "$minutes min"
    }

    val hours =
        minutes / 60

    val remainingMinutes =
        minutes % 60

    return if (remainingMinutes == 0) {
        "$hours h"
    } else {
        "$hours h $remainingMinutes min"
    }
}