package mu.moristrails.core.storage

import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Saves images to the app's own persistent local storage (`filesDir`, which
 * survives app restarts and is only cleared on uninstall) instead of
 * Firebase Storage. Firebase Storage now requires the paid Blaze plan for a
 * new bucket, so profile avatars, admin trail images and hike gallery photos
 * are all local-only: they do not sync across devices or survive a
 * reinstall, which is an accepted trade-off for this project.
 */
@Singleton
class LocalImageStore @Inject constructor(
    @ApplicationContext private val context: Context
) {

    /**
     * Copies [source] (a content:// picker Uri or a file:// path) into
     * `filesDir/[subdirectory]/[fileName]`, returning the saved file's
     * file:// URI string.
     */
    suspend fun save(source: Uri, subdirectory: String, fileName: String): Result<String> = runCatching {
        val directory = File(context.filesDir, subdirectory).apply { mkdirs() }
        val destination = File(directory, fileName)

        val input = context.contentResolver.openInputStream(source)
            ?: throw IllegalStateException("Unable to read the selected image.")

        input.use { stream ->
            destination.outputStream().use { output -> stream.copyTo(output) }
        }

        Uri.fromFile(destination).toString()
    }

    /** Deletes a file previously saved by [save], given its file:// URI string. */
    suspend fun delete(localUri: String): Result<Unit> = runCatching {
        val path = runCatching { localUri.toUri().path }.getOrNull() ?: localUri
        File(path).takeIf { it.exists() }?.delete()
        Unit
    }
}
