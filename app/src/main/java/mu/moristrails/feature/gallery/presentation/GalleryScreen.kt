package mu.moristrails.feature.gallery.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mu.moristrails.feature.gallery.domain.GalleryRepository
import mu.moristrails.feature.gallery.domain.HikePhoto

@HiltViewModel
class GalleryViewModel @Inject constructor(
    private val galleryRepository: GalleryRepository
) : ViewModel() {

    val photos: StateFlow<List<HikePhoto>> = galleryRepository.observeMyPhotos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun deletePhoto(photo: HikePhoto) {
        viewModelScope.launch { galleryRepository.deletePhoto(photo) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryRoute(
    onBack: () -> Unit,
    onOpenCamera: () -> Unit,
    onEditPhoto: (photoId: String) -> Unit,
    viewModel: GalleryViewModel = hiltViewModel()
) {
    val photos by viewModel.photos.collectAsState()
    var fullScreenPhoto by remember { mutableStateOf<HikePhoto?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Hiking album") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onOpenCamera) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = "Take a photo")
            }
        }
    ) { padding ->
        if (photos.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                Text(
                    "No hike photos yet. Tap the camera button to take one.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(4.dp)
            ) {
                items(photos, key = { it.id }) { photo ->
                    AsyncImage(
                        model = photo.photoUrl,
                        contentDescription = photo.trailName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .padding(2.dp)
                            .aspectRatio(1f)
                            .fillMaxWidth()
                            .clickable { fullScreenPhoto = photo }
                    )
                }
            }
        }
    }

    fullScreenPhoto?.let { photo ->
        FullScreenPhotoDialog(
            photo = photo,
            onDismiss = { fullScreenPhoto = null },
            onEdit = {
                fullScreenPhoto = null
                onEditPhoto(photo.id)
            },
            onDelete = {
                viewModel.deletePhoto(photo)
                fullScreenPhoto = null
            }
        )
    }
}

@Composable
private fun FullScreenPhotoDialog(
    photo: HikePhoto,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = photo.photoUrl,
                contentDescription = photo.trailName,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
            IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.TopStart)) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = androidx.compose.ui.graphics.Color.White)
            }
            Box(modifier = Modifier.align(Alignment.TopEnd)) {
                androidx.compose.foundation.layout.Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Retake photo", tint = androidx.compose.ui.graphics.Color.White)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete photo", tint = androidx.compose.ui.graphics.Color.White)
                    }
                }
            }
        }
    }
}
