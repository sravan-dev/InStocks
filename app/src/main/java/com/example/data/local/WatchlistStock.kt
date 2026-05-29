package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "watchlist_stocks")
data class WatchlistStock(
    @PrimaryKey val symbol: String,
    val name: String,
    val addedAt: Long = System.currentTimeMillis()
)
