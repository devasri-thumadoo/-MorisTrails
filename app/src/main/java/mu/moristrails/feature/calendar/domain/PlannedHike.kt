package mu.moristrails.feature.calendar.domain

data class PlannedHike(
    val id: String = "",
    val trailId: String = "",
    val trailName: String = "",
    /** Epoch millis, UTC midnight of the planned day. */
    val dateMillis: Long = 0L,
    /** Hour of day (0-23, local time) the reminder notification should fire. */
    val reminderHour: Int = 7,
    val createdAt: Long = 0L
)

interface PlannedHikeRepository {

    fun observeUpcoming(): kotlinx.coroutines.flow.Flow<List<PlannedHike>>

    suspend fun planHike(trailId: String, trailName: String, dateMillis: Long, reminderHour: Int): Result<PlannedHike>

    suspend fun cancelHike(id: String): Result<Unit>

    suspend fun getById(id: String): PlannedHike?
}
