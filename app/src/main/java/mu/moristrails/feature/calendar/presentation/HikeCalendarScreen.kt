package mu.moristrails.feature.calendar.presentation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.lifecycle.HiltViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mu.moristrails.core.work.HikeReminderWorker
import mu.moristrails.feature.calendar.domain.PlannedHike
import mu.moristrails.feature.calendar.domain.PlannedHikeRepository

@HiltViewModel
class HikeCalendarViewModel @Inject constructor(
    private val plannedHikeRepository: PlannedHikeRepository
) : ViewModel() {

    val plannedHikes: StateFlow<List<PlannedHike>> = plannedHikeRepository.observeUpcoming()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun planHike(
        trailId: String,
        trailName: String,
        dateMillis: Long,
        reminderHour: Int,
        onScheduled: (PlannedHike) -> Unit
    ) {
        viewModelScope.launch {
            plannedHikeRepository.planHike(trailId, trailName, dateMillis, reminderHour)
                .onSuccess(onScheduled)
        }
    }

    fun cancelHike(id: String) {
        viewModelScope.launch { plannedHikeRepository.cancelHike(id) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HikeCalendarRoute(
    trailId: String?,
    trailName: String?,
    onBack: () -> Unit,
    viewModel: HikeCalendarViewModel = hiltViewModel()
) {
    val plannedHikes by viewModel.plannedHikes.collectAsState()
    val context = LocalContext.current
    var showDatePicker by remember { mutableStateOf(false) }

    var hasNotificationPermission by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                androidx.core.content.ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> hasNotificationPermission = granted }

    fun schedule(hike: PlannedHike) {
        // Best-effort: the hike is already saved by this point, so a scheduling
        // failure here (WorkManager not yet initialized, etc.) must not crash
        // the screen — the reminder simply won't fire.
        runCatching {
        val delayMillis = (hike.dateMillis - System.currentTimeMillis()).coerceAtLeast(0L)

        val request = OneTimeWorkRequestBuilder<HikeReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(Data.Builder().putString(HikeReminderWorker.KEY_PLANNED_HIKE_ID, hike.id).build())
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            HikeReminderWorker.uniqueWorkName(hike.id),
            ExistingWorkPolicy.REPLACE,
            request
        )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Hike calendar") },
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
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!trailId.isNullOrBlank()) {
                Button(
                    onClick = {
                        if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        showDatePicker = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
                    Text("  Plan a hike for ${trailName ?: trailId}")
                }
            }

            Text("Upcoming hikes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            if (plannedHikes.isEmpty()) {
                Text(
                    "No hikes planned yet. Open a trail's details and tap \"Plan this hike\" to book a date.",
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(plannedHikes, key = { it.id }) { hike ->
                        PlannedHikeCard(hike = hike, onCancel = { viewModel.cancelHike(hike.id) })
                    }
                }
            }
        }
    }

    if (showDatePicker && !trailId.isNullOrBlank()) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = System.currentTimeMillis()
        )

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val selected = datePickerState.selectedDateMillis
                    if (selected != null) {
                        viewModel.planHike(
                            trailId = trailId,
                            trailName = trailName ?: trailId,
                            dateMillis = selected,
                            reminderHour = 7,
                            onScheduled = { hike -> schedule(hike) }
                        )
                    }
                    showDatePicker = false
                }) { Text("Book") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun PlannedHikeCard(hike: PlannedHike, onCancel: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(hike.trailName, fontWeight = FontWeight.Bold)
                Text(
                    formatDate(hike.dateMillis),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            IconButton(onClick = onCancel) {
                Icon(Icons.Rounded.Delete, contentDescription = "Cancel planned hike")
            }
        }
    }
}

private fun formatDate(dateMillis: Long): String {
    val formatter = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault())
    return formatter.format(Calendar.getInstance().apply { timeInMillis = dateMillis }.time)
}
