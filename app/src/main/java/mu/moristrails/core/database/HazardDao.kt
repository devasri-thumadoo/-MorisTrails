package mu.moristrails.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface HazardDao {

    @Query("SELECT * FROM hazards WHERE status = 'ACTIVE' AND trailId = :trailId ORDER BY createdAt DESC")
    fun observeActiveForTrail(trailId: String): Flow<List<HazardEntity>>

    @Query("SELECT * FROM hazards WHERE status = 'ACTIVE' ORDER BY createdAt DESC")
    fun observeAllActive(): Flow<List<HazardEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(hazards: List<HazardEntity>)

    @Query("DELETE FROM hazards WHERE trailId = :trailId")
    suspend fun clearForTrail(trailId: String)

    @Query("DELETE FROM hazards")
    suspend fun clearAll()

    @Transaction
    suspend fun replaceForTrail(trailId: String, hazards: List<HazardEntity>) {
        clearForTrail(trailId)
        insertAll(hazards)
    }

    @Transaction
    suspend fun replaceAll(hazards: List<HazardEntity>) {
        clearAll()
        insertAll(hazards)
    }
}
