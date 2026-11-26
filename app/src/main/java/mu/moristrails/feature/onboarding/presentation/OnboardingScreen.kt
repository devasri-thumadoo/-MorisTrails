package mu.moristrails.feature.onboarding.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch
import mu.moristrails.core.datastore.UserPreferencesRepository

private data class Page(val title: String, val body: String, val icon: ImageVector)
private val pages = listOf(
    Page("Discover Mauritius", "Explore hand-picked trails, waterfalls, mountains and coastal routes.", Icons.Rounded.Landscape),
    Page("Navigate safely", "Follow trail routes, check weather and keep important safety information close.", Icons.Rounded.Navigation),
    Page("Track every adventure", "Save favourites, record completed hikes and build your personal hiking history.", Icons.Rounded.EmojiEvents)
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(private val preferences: UserPreferencesRepository) : ViewModel() {
    fun finish(onDone: () -> Unit) = viewModelScope.launch { preferences.completeOnboarding(); onDone() }
}

@Composable
fun OnboardingRoute(onFinished: () -> Unit, viewModel: OnboardingViewModel = hiltViewModel()) {
    val pager = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            TextButton(onClick = { viewModel.finish(onFinished) }, modifier = Modifier.align(Alignment.End)) { Text("Skip") }
            HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { index ->
                val page = pages[index]
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Box(Modifier.size(150.dp).background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.extraLarge), contentAlignment = Alignment.Center) {
                        Icon(page.icon, null, Modifier.size(76.dp), tint = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.height(36.dp))
                    Text(page.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(12.dp))
                    Text(page.body, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pages.indices.forEach { i -> Box(Modifier.size(if (i == pager.currentPage) 24.dp else 8.dp, 8.dp).background(if (i == pager.currentPage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small)) }
            }
            Spacer(Modifier.height(24.dp))
            Button(onClick = {
                if (pager.currentPage == pages.lastIndex) viewModel.finish(onFinished)
                else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
            }, modifier = Modifier.fillMaxWidth().height(54.dp)) { Text(if (pager.currentPage == pages.lastIndex) "Get started" else "Next") }
        }
    }
}
