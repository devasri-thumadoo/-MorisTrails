package mu.moristrails.feature.hazards.domain

enum class HazardType {
    FALLEN_TREE,
    LANDSLIDE,
    FLOODING,
    DANGEROUS_TERRAIN,
    CLOSED_PATH,
    OTHER
}

enum class HazardStatus {
    ACTIVE,
    RESOLVED
}

data class HazardReport(

    val id: String = "",

    val trailId: String = "",

    val userId: String = "",

    val type: HazardType = HazardType.OTHER,

    val description: String = "",

    val latitude: Double = 0.0,

    val longitude: Double = 0.0,

    val status: HazardStatus = HazardStatus.ACTIVE,

    val createdAt: Long = 0L

)
