package mu.moristrails.core.navigation

object AppDestination {

    const val SPLASH = "splash"

    const val ONBOARDING = "onboarding"

    const val LOGIN = "login"

    const val REGISTER = "register"

    const val FORGOT_PASSWORD = "forgot_password"

    const val HOME = "home"

    const val EXPLORE = "explore"

    const val MAP = "map?trailId={trailId}"

    const val FAVORITES = "favorites"

    const val PROFILE = "profile"

    const val SETTINGS = "settings"

    const val TRAIL_DETAILS = "trail_details/{trailId}"

    const val COMPLETED_HIKES = "completed_hikes"

    const val COMPLETED_HIKE_DETAILS = "completed_hike_details/{hikeId}"

    const val HIKE_TRACKING = "hike_tracking/{trailId}?trailName={trailName}"

    const val ADMIN_DASHBOARD = "admin_dashboard"

    const val ADMIN_TRAIL_EDITOR = "admin_trail_editor?trailId={trailId}"

    const val CALENDAR = "calendar?trailId={trailId}&trailName={trailName}"

    const val GALLERY = "gallery"

    const val CAMERA = "camera?trailId={trailId}&trailName={trailName}&hikeId={hikeId}&photoId={photoId}"

    const val CHATBOT = "chatbot?trailId={trailId}"

    fun calendar(trailId: String? = null, trailName: String? = null): String {
        if (trailId == null) return "calendar"
        val name = android.net.Uri.encode(trailName ?: trailId)
        return "calendar?trailId=$trailId&trailName=$name"
    }

    fun camera(trailId: String = "", trailName: String = "", hikeId: String = "", photoId: String = ""): String =
        "camera?trailId=$trailId&trailName=${android.net.Uri.encode(trailName)}&hikeId=$hikeId&photoId=$photoId"

    fun chatbot(trailId: String? = null): String =
        if (trailId != null) "chatbot?trailId=$trailId" else "chatbot"

    fun trailDetails(trailId: String): String =
        "trail_details/$trailId"

    fun map(trailId: String? = null): String =
        if (trailId != null) "map?trailId=$trailId" else "map"

    fun completedHikeDetails(hikeId: String): String =
        "completed_hike_details/$hikeId"

    fun hikeTracking(trailId: String, trailName: String): String =
        "hike_tracking/$trailId?trailName=${android.net.Uri.encode(trailName)}"

    fun adminTrailEditor(trailId: String? = null): String =
        if (trailId != null) "admin_trail_editor?trailId=$trailId" else "admin_trail_editor"

    val bottomNavRoutes = setOf(HOME, EXPLORE, "map", FAVORITES, PROFILE)
}
