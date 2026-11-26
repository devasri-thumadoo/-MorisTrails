package mu.moristrails.feature.badges.domain

data class Badge(

    val id: String,

    val title: String,

    val description: String,

    val progress: Int,

    val goal: Int

) {
    val unlocked: Boolean
        get() = progress >= goal
}

data class BadgeStats(

    val hikesCompleted: Int = 0,

    val uniqueTrailsHiked: Int = 0,

    val totalDistanceKm: Double = 0.0,

    val totalElevationGainM: Int = 0

)

/**
 * Badges are derived purely from real activity totals every time they are
 * requested, so unlocked state can never drift from the underlying data.
 */
object BadgeCatalog {

    fun evaluate(stats: BadgeStats): List<Badge> =
        listOf(
            Badge(
                id = "first_hike",
                title = "First Hike",
                description = "Complete your first hike.",
                progress = stats.hikesCompleted.coerceAtMost(1),
                goal = 1
            ),
            Badge(
                id = "three_trails",
                title = "Trailblazer",
                description = "Hike 3 different trails.",
                progress = stats.uniqueTrailsHiked.coerceAtMost(3),
                goal = 3
            ),
            Badge(
                id = "five_trails",
                title = "Explorer",
                description = "Hike 5 different trails.",
                progress = stats.uniqueTrailsHiked.coerceAtMost(5),
                goal = 5
            ),
            Badge(
                id = "ten_trails",
                title = "Island Explorer",
                description = "Hike all 10+ MorisTrails trails.",
                progress = stats.uniqueTrailsHiked.coerceAtMost(10),
                goal = 10
            ),
            Badge(
                id = "distance_25",
                title = "Distance Runner",
                description = "Hike a cumulative 25 km.",
                progress = stats.totalDistanceKm.toInt().coerceAtMost(25),
                goal = 25
            ),
            Badge(
                id = "mountain_climber",
                title = "Mountain Climber",
                description = "Gain 1000 m of cumulative elevation.",
                progress = stats.totalElevationGainM.coerceAtMost(1000),
                goal = 1000
            )
        )
}
