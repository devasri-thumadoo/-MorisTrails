package mu.moristrails.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface HikePhotoDao {

    @Query("SELECT * FROM hike_photos WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeForUser(userId: String): Flow<List<HikePhotoEntity>>

    @Query("SELECT * FROM hike_photos WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): HikePhotoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(photos: List<HikePhotoEntity>)

    @Query("DELETE FROM hike_photos WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM hike_photos WHERE userId = :userId")
    suspend fun clearForUser(userId: String)

    @Transaction
    suspend fun replaceForUser(userId: String, photos: List<HikePhotoEntity>) {
        clearForUser(userId)
        insertAll(photos)
    }
}
