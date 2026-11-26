package mu.moristrails.feature.favorites.domain

import kotlinx.coroutines.flow.Flow

interface FavoriteRepository {

    fun observeFavoriteTrailIds(): Flow<Set<String>>

    suspend fun addFavorite(
        trailId: String
    )

    suspend fun removeFavorite(
        trailId: String
    )

    suspend fun toggleFavorite(
        trailId: String
    )
}