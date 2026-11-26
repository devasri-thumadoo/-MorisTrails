package mu.moristrails.core.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Launches a fire-and-forget local cache write (Room) without letting a
 * failure (e.g. a disk/SQLite error) crash the app. These writes are always
 * a best-effort mirror of data that is already authoritative elsewhere
 * (Firestore), so a failure here should be swallowed, not propagated.
 */
fun CoroutineScope.launchSafeCacheWrite(block: suspend () -> Unit) {
    launch { runCatching { block() } }
}
