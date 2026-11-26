package mu.moristrails.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import mu.moristrails.feature.calendar.domain.PlannedHike

@Entity(tableName = "planned_hikes")
data class PlannedHikeEntity(
    @PrimaryKey val id: String,
    val trailId: String,
    val trailName: String,
    val dateMillis: Long,
    val reminderHour: Int,
    val createdAt: Long
)

fun PlannedHike.toEntity(): PlannedHikeEntity = PlannedHikeEntity(
    id = id,
    trailId = trailId,
    trailName = trailName,
    dateMillis = dateMillis,
    reminderHour = reminderHour,
    createdAt = createdAt
)

fun PlannedHikeEntity.toDomain(): PlannedHike = PlannedHike(
    id = id,
    trailId = trailId,
    trailName = trailName,
    dateMillis = dateMillis,
    reminderHour = reminderHour,
    createdAt = createdAt
)
