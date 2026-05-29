package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WatchlistDao {
    @Query("SELECT * FROM watchlist_stocks ORDER BY addedAt DESC")
    fun getAllWatchedStocks(): Flow<List<WatchlistStock>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStock(stock: WatchlistStock)

    @Delete
    suspend fun deleteStock(stock: WatchlistStock)

    @Query("SELECT EXISTS(SELECT 1 FROM watchlist_stocks WHERE symbol = :symbol)")
    suspend fun isWatched(symbol: String): Boolean
}
