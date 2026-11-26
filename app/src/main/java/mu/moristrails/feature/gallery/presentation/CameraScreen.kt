package mu.moristrails.feature.gallery.presentation

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Camera
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.launch
import mu.moristrails.feature.gallery.domain.GalleryRepository

@HiltViewModel
class CameraViewModel @Inject constructor(
    private val galleryRepository: GalleryRepository
) : ViewModel() {

    fun savePhoto(
        filePath: String,
        trailId: String,
        trailName: String,
        hikeId: String,
        onDone: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val result = galleryRepository.addPhoto(filePath, trailId, trailName, hikeId)
            onDone(result.isSuccess)
        }
    }

    fun replacePhoto(
        photoId: String,
        filePath: String,
        onDone: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val result = galleryRepository.updatePhoto(photoId, filePath)
            onDone(result.isSuccess)
        }
    }
}

@Composable
fun CameraRoute(
    trailId: String,
    trailName: String,
    hikeId: String,
    editPhotoId: String = "",
    onDone: () -> Unit,
    viewModel: CameraViewModel = hiltViewModel()
) {
    val context = LocalContext.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    var isSaving by remember { mutableStateOf(false) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (!hasCameraPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    Scaffold { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (!hasCameraPermission) {
                Text(
                    "Camera permission is required to take hike photos.",
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                CameraPreview(
                    onImageCaptureReady = { imageCapture = it },
                    onError = { message -> errorMessage = message }
                )

                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                } else {
                    Button(
                        onClick = {
                            val capture = imageCapture ?: return@Button
                            errorMessage = null

                            val photoFile = runCatching {
                                File(context.cacheDir, "hike_photo_${System.currentTimeMillis()}.jpg")
                            }.getOrNull()

                            if (photoFile == null) {
                                errorMessage = "Unable to prepare storage for the photo."
                                return@Button
                            }

                            val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

                            isSaving = true

                            capture.takePicture(
                                outputOptions,
                                ContextCompat.getMainExecutor(context),
                                object : ImageCapture.OnImageSavedCallback {
                                    override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                        val onResult: (Boolean) -> Unit = { success ->
                                            isSaving = false
                                            if (success) {
                                                onDone()
                                            } else {
                                                errorMessage = "Unable to save the photo. Please try again."
                                            }
                                        }

                                        if (editPhotoId.isBlank()) {
                                            viewModel.savePhoto(photoFile.absolutePath, trailId, trailName, hikeId, onResult)
                                        } else {
                                            viewModel.replacePhoto(editPhotoId, photoFile.absolutePath, onResult)
                                        }
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        isSaving = false
                                        errorMessage = exception.message ?: "Unable to capture photo."
                                    }
                                }
                            )
                        },
                        modifier = Modifier.align(Alignment.BottomCenter).padding(32.dp)
                    ) {
                        Icon(Icons.Rounded.Camera, contentDescription = null)
                        Text(if (editPhotoId.isBlank()) "  Capture" else "  Retake")
                    }
                }

                errorMessage?.let { message ->
                    Card(modifier = Modifier.align(Alignment.TopCenter).padding(16.dp)) {
                        Text(
                            message,
                            modifier = Modifier.padding(12.dp),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraPreview(
    onImageCaptureReady: (ImageCapture) -> Unit,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }

    LaunchedEffect(previewView) {
        runCatching {
            val cameraProvider = ProcessCameraProvider.awaitInstance(context)

            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }

            val imageCapture = ImageCapture.Builder().build()

            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                imageCapture
            )

            imageCapture
        }.onSuccess { imageCapture ->
            onImageCaptureReady(imageCapture)
        }.onFailure { throwable ->
            onError(throwable.message ?: "Unable to start the camera.")
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { previewView }
    )
}
