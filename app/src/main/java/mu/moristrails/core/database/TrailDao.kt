package mu.moristrails.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TrailDao {

    @Query("SELECT * FROM trails ORDER BY popularityScore DESC")
    fun observeAll(): Flow<List<TrailEntity>>

    @Query("SELECT * FROM trails WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TrailEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(trails: List<TrailEntity>)

    @Query("DELETE FROM trails")
    suspend fun clearAll()

    @Transaction
    suspend fun replaceAll(trails: List<TrailEntity>) {
        clearAll()
        insertAll(trails)
    }
}
