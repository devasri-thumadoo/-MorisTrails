package mu.moristrails.core.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PlannedHikeDao {

    @Query("SELECT * FROM planned_hikes ORDER BY dateMillis ASC")
    fun observeAll(): Flow<List<PlannedHikeEntity>>

    @Query("SELECT * FROM planned_hikes WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): PlannedHikeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: PlannedHikeEntity)

    @Query("DELETE FROM planned_hikes WHERE id = :id")
    suspend fun deleteById(id: String)
}
