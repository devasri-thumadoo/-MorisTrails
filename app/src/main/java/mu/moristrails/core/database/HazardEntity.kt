package mu.moristrails.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import mu.moristrails.feature.hazards.domain.HazardReport
import mu.moristrails.feature.hazards.domain.HazardStatus
import mu.moristrails.feature.hazards.domain.HazardType

@Entity(tableName = "hazards")
data class HazardEntity(
    @PrimaryKey val id: String,
    val trailId: String,
    val userId: String,
    val type: String,
    val description: String,
    val latitude: Double,
    val longitude: Double,
    val status: String,
    val createdAt: Long
)

fun HazardReport.toEntity(): HazardEntity = HazardEntity(
    id = id,
    trailId = trailId,
    userId = userId,
    type = type.name,
    description = description,
    latitude = latitude,
    longitude = longitude,
    status = status.name,
    createdAt = createdAt
)

fun HazardEntity.toDomain(): HazardReport = HazardReport(
    id = id,
    trailId = trailId,
    userId = userId,
    type = runCatching { HazardType.valueOf(type) }.getOrDefault(HazardType.OTHER),
    description = description,
    latitude = latitude,
    longitude = longitude,
    status = runCatching { HazardStatus.valueOf(status) }.getOrDefault(HazardStatus.ACTIVE),
    createdAt = createdAt
)
