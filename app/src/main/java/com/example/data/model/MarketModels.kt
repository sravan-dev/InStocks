package com.example.data.model

data class Stock(
    val symbol: String,
    val name: String,
    val price: Double,
    val change: Double,
    val changePercent: Double,
    val high: Double = price * 1.015,
    val low: Double = price * 0.985,
    val open: Double = price - change,
    val volume: Long,
    val marketCap: String,
    val history: List<Double> = emptyList()
) {
    val isPositive: Boolean get() = change >= 0
}

data class MarketIndex(
    val symbol: String,
    val name: String,
    val price: Double,
    val change: Double,
    val changePercent: Double,
    val high: Double,
    val low: Double,
    val history: List<Double> = emptyList()
) {
    val isPositive: Boolean get() = change >= 0
}

enum class MarketSentiment {
    BULLISH, BEARISH, NEUTRAL, EXTREME_BULLISH, EXTREME_BEARISH
}

data class MarketStatus(
    val isOpen: Boolean = true,
    val sentiment: MarketSentiment = MarketSentiment.BULLISH,
    val volumeTrend: String = "Normal"
)
