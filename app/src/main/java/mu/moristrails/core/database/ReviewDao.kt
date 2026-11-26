package mu.moristrails.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ReviewDao {

    @Query("SELECT * FROM reviews WHERE trailId = :trailId ORDER BY updatedAt DESC")
    fun observeForTrail(trailId: String): Flow<List<ReviewEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(reviews: List<ReviewEntity>)

    @Query("DELETE FROM reviews WHERE trailId = :trailId")
    suspend fun clearForTrail(trailId: String)

    @Transaction
    suspend fun replaceForTrail(trailId: String, reviews: List<ReviewEntity>) {
        clearForTrail(trailId)
        insertAll(reviews)
    }
}
