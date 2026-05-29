package com.example.data.network

import android.util.Log
import com.example.data.model.MarketIndex
import com.example.data.model.Stock
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit
import kotlin.random.Random

object IndianMarketDataClient {
    private const val TAG = "MarketDataClient"
    
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    // Pre-populate realistic base prices, names, and visual scales
    private val defaultIndexBases = mapOf(
        "^NSEI" to Triple("NIFTY 50", 23215.40, Pair(22950.0, 23350.0)),
        "^BSESN" to Triple("SENSEX", 76310.15, Pair(75600.0, 76800.0))
    )

    private val defaultStockBases = mapOf(
        "RELIANCE" to Triple("Reliance Industries Ltd", 2485.50, "₹17.1 T"),
        "TCS" to Triple("Tata Consultancy Services", 3840.10, "₹13.9 T"),
        "HDFCBANK" to Triple("HDFC Bank Ltd", 1582.30, "₹12.0 T"),
        "INFY" to Triple("Infosys Ltd", 1450.40, "₹6.0 T"),
        "ICICIBANK" to Triple("ICICI Bank Ltd", 1115.00, "₹7.8 T"),
        "SBIN" to Triple("State Bank of India", 830.25, "₹7.4 T"),
        "BHARTIARTL" to Triple("Bharti Airtel Ltd", 1375.10, "₹8.2 T"),
        "LT" to Triple("Larsen & Toubro Ltd", 3520.60, "₹4.9 T"),
        "HUL" to Triple("Hindustan Unilever Ltd", 2380.00, "₹5.6 T"),
        "ITC" to Triple("ITC Ltd", 432.80, "₹5.4 T")
    )

    // Store in-memory current state to feed simulated flows organically
    private val indexStates = mutableMapOf<String, MarketIndex>()
    private val stockStates = mutableMapOf<String, Stock>()

    init {
        // Hydrate initial states with randomized historical curves
        resetToDefault()
    }

    fun resetToDefault() {
        defaultIndexBases.forEach { (symbol, triple) ->
            val (name, basePrice, bounds) = triple
            val history = generateSimulatedHistory(basePrice, 24)
            val currentPrice = history.last()
            val change = currentPrice - basePrice
            val changePercent = (change / basePrice) * 100
            indexStates[symbol] = MarketIndex(
                symbol = symbol,
                name = name,
                price = currentPrice,
                change = change,
                changePercent = changePercent,
                high = bounds.second,
                low = bounds.first,
                history = history
            )
        }

        defaultStockBases.forEach { (symbol, triple) ->
            val (name, basePrice, marketCap) = triple
            val history = generateSimulatedHistory(basePrice, 24)
            val currentPrice = history.last()
            val change = currentPrice - basePrice
            val changePercent = (change / basePrice) * 100
            stockStates[symbol] = Stock(
                symbol = symbol,
                name = name,
                price = currentPrice,
                change = change,
                changePercent = changePercent,
                high = currentPrice * 1.015,
                low = currentPrice * 0.985,
                volume = Random.nextLong(200000, 1500000),
                marketCap = marketCap,
                history = history
            )
        }
    }

    // Helper to generate elegant realistic brownian motion history for stock price charts
    private fun generateSimulatedHistory(basePrice: Double, dataPoints: Int): List<Double> {
        val list = mutableListOf<Double>()
        var price = basePrice * 0.98 // Start slightly lower
        list.add(price)
        val rand = Random(System.currentTimeMillis() + basePrice.toInt())
        for (i in 1 until dataPoints) {
            val drift = 0.0002 // slight upward trend
            val shock = (rand.nextDouble() - 0.49) * 0.012 // relative shock
            price = price * (1.0 + drift + shock)
            list.add(price)
        }
        return list
    }

    suspend fun getIndices(): List<MarketIndex> = withContext(Dispatchers.IO) {
        val list = mutableListOf<MarketIndex>()
        
        // Let's attempt Yahoo Finance for Nifty and Sensex
        val nioNSEI = fetchYahooIndex("^NSEI", "NIFTY 50")
        val nioBSESN = fetchYahooIndex("^BSESN", "SENSEX")

        if (nioNSEI != null) {
            indexStates["^NSEI"] = nioNSEI
        }
        if (nioBSESN != null) {
            indexStates["^BSESN"] = nioBSESN
        }

        list.add(indexStates["^NSEI"]!!)
        list.add(indexStates["^BSESN"]!!)
        list
    }

    suspend fun getTopStocks(): List<Stock> = withContext(Dispatchers.IO) {
        val list = mutableListOf<Stock>()
        
        defaultStockBases.keys.forEach { symbol ->
            // Try fetching from Yahoo Finance with standard .NS suffix for NSE India
            val fetchedStock = fetchYahooStock(symbol)
            if (fetchedStock != null) {
                stockStates[symbol] = fetchedStock
            }
            list.add(stockStates[symbol]!!)
        }
        list
    }

    // Tick-By-Tick Organic Simulated Movements (Updates state values by minor offsets)
    fun simulatePriceTicks(multiplier: Double = 1.0) {
        val rand = Random(System.currentTimeMillis())
        
        // Simulating indexes
        indexStates.forEach { (symbol, index) ->
            val volatility = if (symbol == "^NSEI") 4.5 else 15.0
            val tickChange = (rand.nextDouble() - 0.485) * volatility * multiplier
            val updatedPrice = index.price + tickChange
            val originalBase = defaultIndexBases[symbol]?.second ?: index.price
            val change = updatedPrice - originalBase
            val changePercent = (change / originalBase) * 100
            
            val updatedHistory = index.history.toMutableList()
            if (updatedHistory.isNotEmpty()) {
                updatedHistory.removeAt(0)
                updatedHistory.add(updatedPrice)
            }
            
            indexStates[symbol] = index.copy(
                price = updatedPrice,
                change = change,
                changePercent = changePercent,
                high = maxOf(index.high, updatedPrice),
                low = minOf(index.low, updatedPrice),
                history = updatedHistory
            )
        }

        // Simulating stocks
        stockStates.forEach { (symbol, stock) ->
            val relativeVolatility = 0.0012 // relative standard deviation
            val changePercentFactor = (rand.nextDouble() - 0.49) * relativeVolatility * multiplier
            val updatedPrice = stock.price * (1.0 + changePercentFactor)
            val originalBase = defaultStockBases[symbol]?.second ?: stock.price
            val change = updatedPrice - originalBase
            val changePercent = (change / originalBase) * 100
            
            val updatedHistory = stock.history.toMutableList()
            if (updatedHistory.isNotEmpty()) {
                updatedHistory.removeAt(0)
                updatedHistory.add(updatedPrice)
            }
            
            stockStates[symbol] = stock.copy(
                price = updatedPrice,
                change = change,
                changePercent = changePercent,
                high = maxOf(stock.high, updatedPrice),
                low = minOf(stock.low, updatedPrice),
                history = updatedHistory,
                volume = stock.volume + rand.nextLong(100, 1500)
            )
        }
    }

    // Perform Custom Search for Indian Stock Symbol
    suspend fun searchIndianStock(query: String): Stock? = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim().uppercase()
        
        // Match in predefined stocks first
        val stockKey = defaultStockBases.keys.firstOrNull { it == cleanQuery || defaultStockBases[it]?.first?.uppercase()?.contains(cleanQuery) == true }
        if (stockKey != null) {
            return@withContext stockStates[stockKey]
        }

        // Attempt Yahoo Finance dynamic fetch for ticker directly (e.g. RELIANCE.NS, TATAMOTORS.NS)
        val searchTicker = if (cleanQuery.endsWith(".NS") || cleanQuery.endsWith(".BO")) {
            cleanQuery
        } else {
            "$cleanQuery.NS"
        }

        try {
            val fetched = fetchYahooStockGeneric(searchTicker, query)
            if (fetched != null) {
                return@withContext fetched
            }
        } catch (e: Exception) {
            Log.e(TAG, "Search fetch exception", e)
        }

        // Generate synthetic search stock for realistic sandbox interactions
        if (query.length in 2..10) {
            val syntheticPrice = Random.nextDouble(50.0, 5000.0)
            val baseHistory = generateSimulatedHistory(syntheticPrice, 24)
            val stockName = "$cleanQuery Enterprises Ltd"
            return@withContext Stock(
                symbol = cleanQuery,
                name = stockName,
                price = baseHistory.last(),
                change = baseHistory.last() - syntheticPrice,
                changePercent = ((baseHistory.last() - syntheticPrice) / syntheticPrice) * 100,
                high = baseHistory.last() * 1.02,
                low = baseHistory.last() * 0.98,
                volume = Random.nextLong(50000, 800000),
                marketCap = "₹" + String.format("%.1f", Random.nextDouble(50.0, 950.0)) + " B",
                history = baseHistory
            )
        }

        null
    }

    // Yahoo Finance Network Index Fetcher
    private fun fetchYahooIndex(ticker: String, indexName: String): MarketIndex? {
        try {
            // Yahoo API for chart data (5 days, 15-minute intervals is perfect for detail)
            val request = Request.Builder()
                .url("https://query1.finance.yahoo.com/v8/finance/chart/$ticker?range=5d&interval=15m")
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                .header("Accept", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val bodyStr = response.body?.string() ?: return null

                val json = JSONObject(bodyStr)
                val chart = json.getJSONObject("chart")
                val result = chart.getJSONArray("result").getJSONObject(0)
                val meta = result.getJSONObject("meta")
                
                val currentPrice = meta.getDouble("regularMarketPrice")
                val prevClose = meta.optDouble("chartPreviousClose", currentPrice)
                val change = currentPrice - prevClose
                val changePercent = (change / prevClose) * 100
                
                val high = meta.optDouble("regularMarketDayHigh", currentPrice * 1.01)
                val low = meta.optDouble("regularMarketDayLow", currentPrice * 0.99)

                val indicators = result.getJSONObject("indicators")
                val quote = indicators.getJSONArray("quote").getJSONObject(0)
                val closeArray = quote.getJSONArray("close")
                
                val historyList = mutableListOf<Double>()
                for (i in 0 until closeArray.length()) {
                    if (!closeArray.isNull(i)) {
                        historyList.add(closeArray.getDouble(i))
                    }
                }

                // Fallback history if closed array is empty
                val finalHistory = if (historyList.isEmpty()) {
                    indexStates[ticker]?.history ?: generateSimulatedHistory(currentPrice, 24)
                } else {
                    // downsample if too large, say take latest 24 elements or spaced values
                    if (historyList.size > 24) historyList.takeLast(24) else historyList
                }

                return MarketIndex(
                    symbol = ticker,
                    name = indexName,
                    price = currentPrice,
                    change = change,
                    changePercent = changePercent,
                    high = high,
                    low = low,
                    history = finalHistory
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to fetch index $ticker from Yahoo Finance: ${e.message}")
        }
        return null
    }

    // Yahoo Finance Stock Fetcher (specific to listed ticker symbol map)
    private fun fetchYahooStock(symbol: String): Stock? {
        val ySymbol = "$symbol.NS" // standard Indian stock symbol suffix on NSE
        val baseName = defaultStockBases[symbol]?.first ?: "$symbol Ltd"
        val mCap = defaultStockBases[symbol]?.third ?: "unknown"
        return fetchYahooStockGeneric(ySymbol, baseName, mCap)
    }

    // Generic Yahoo Finance Stock Fetcher
    private fun fetchYahooStockGeneric(ticker: String, customName: String? = null, customMarketCap: String? = null): Stock? {
        try {
            val request = Request.Builder()
                .url("https://query1.finance.yahoo.com/v8/finance/chart/$ticker?range=5d&interval=15m")
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                .header("Accept", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val bodyStr = response.body?.string() ?: return null

                val json = JSONObject(bodyStr)
                val chart = json.getJSONObject("chart")
                val result = chart.getJSONArray("result").getJSONObject(0)
                val meta = result.getJSONObject("meta")
                
                val currentPrice = meta.getDouble("regularMarketPrice")
                val prevClose = meta.optDouble("chartPreviousClose", currentPrice)
                val change = currentPrice - prevClose
                val changePercent = (change / prevClose) * 100
                
                val high = meta.optDouble("regularMarketDayHigh", currentPrice * 1.01)
                val low = meta.optDouble("regularMarketDayLow", currentPrice * 0.99)
                val volume = meta.optLong("regularMarketVolume", 500000L)

                val indicators = result.getJSONObject("indicators")
                val quote = indicators.getJSONArray("quote").getJSONObject(0)
                val closeArray = quote.getJSONArray("close")
                
                val historyList = mutableListOf<Double>()
                for (i in 0 until closeArray.length()) {
                    if (!closeArray.isNull(i)) {
                        historyList.add(closeArray.getDouble(i))
                    }
                }

                val finalHistory = if (historyList.isEmpty()) {
                    val cleanSymbol = ticker.removeSuffix(".NS")
                    stockStates[cleanSymbol]?.history ?: generateSimulatedHistory(currentPrice, 24)
                } else {
                    if (historyList.size > 24) historyList.takeLast(24) else historyList
                }

                val displayName = customName ?: ticker.removeSuffix(".NS")
                val displayCap = customMarketCap ?: run {
                    val approxCapVal = (currentPrice * volume * 0.001 * Random.nextDouble(500.0, 2000.0)) / 1e7
                    "₹" + String.format("%.1f", approxCapVal) + " B"
                }

                return Stock(
                    symbol = ticker.removeSuffix(".NS"),
                    name = displayName,
                    price = currentPrice,
                    change = change,
                    changePercent = changePercent,
                    high = high,
                    low = low,
                    volume = volume,
                    marketCap = displayCap,
                    history = finalHistory
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to fetch stock $ticker from Yahoo Finance: ${e.message}")
        }
        return null
    }
}
