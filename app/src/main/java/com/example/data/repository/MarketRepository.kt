package com.example.data.repository

import com.example.data.local.WatchlistDao
import com.example.data.local.WatchlistStock
import com.example.data.model.MarketIndex
import com.example.data.model.Stock
import com.example.data.network.GeminiClient
import com.example.data.network.IndianMarketDataClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MarketRepository(private val watchlistDao: WatchlistDao) {

    val allWatchedSymbols: Flow<Set<String>> = watchlistDao.getAllWatchedStocks()
        .map { list -> list.map { it.symbol }.toSet() }

    suspend fun addToWatchlist(symbol: String, name: String) {
        watchlistDao.insertStock(WatchlistStock(symbol, name))
    }

    suspend fun removeFromWatchlist(symbol: String) {
        // Find if a stock exists by creating a dummy one to feed Delete
        watchlistDao.deleteStock(WatchlistStock(symbol, ""))
    }

    suspend fun getIndices(): List<MarketIndex> {
        return IndianMarketDataClient.getIndices()
    }

    suspend fun getTopStocks(): List<Stock> {
        return IndianMarketDataClient.getTopStocks()
    }

    suspend fun searchStock(query: String): Stock? {
        return IndianMarketDataClient.searchIndianStock(query)
    }

    fun tickSimulatedPrices(multiplier: Double) {
        IndianMarketDataClient.simulatePriceTicks(multiplier)
    }

    suspend fun getAIMarketTrendSummary(indices: List<MarketIndex>, topGainers: List<Stock>, topLosers: List<Stock>): String {
        val indicesBrief = indices.joinToString("\n") { 
            "${it.name}: Price ₹${String.format("%.2f", it.price)} (Change: ${String.format("%.2f", it.change)} [${String.format("%.2f", it.changePercent)}%])" 
        }
        val gainersBrief = topGainers.take(3).joinToString("\n") { 
            "${it.symbol} (${it.name}): ₹${String.format("%.2f", it.price)} (+${String.format("%.2f", it.changePercent)}%)" 
        }
        val losersBrief = topLosers.take(3).joinToString("\n") { 
            "${it.symbol} (${it.name}): ₹${String.format("%.2f", it.price)} (${String.format("%.2f", it.changePercent)}%)" 
        }

        val prompt = """
            Here is the latest snapshot of the Indian Stock Market:
            
            INDICES:
            $indicesBrief
            
            TOP ACTIVE GAINERS TODAY:
            $gainersBrief
            
            TOP ACTIVE LOSERS TODAY:
            $losersBrief
            
            Provide a professional, concise, financial analysis of the current market trend. Comment on:
            1. Sectoral rotation or driving indices (Nifty vs Sensex sentiment).
            2. Current market direction (Bullish, Bearish, or Consolidated).
            3. Essential psychological and technical levels (support/resistance expectations).
            4. Friendly commentary on global cues or macro events likely affecting traders today (e.g., inflation, FII/DII, oil, rupee speed).
            
            Keep your analysis highly engaging, informative, and formatted with clean bullet points. Speak as an elite Dalal Street market strategist. Avoid excessive length—keep the total word count around 120-150 words.
        """.trimIndent()

        val systemInstruction = "You are an elite Dalal Street senior financial analyst and fund manager who understands technical, fundamental, and sentiment indicators of Indian markets (NSE & BSE)."
        
        return GeminiClient.generateContent(prompt, systemInstruction)
    }

    suspend fun askGeminiAboutStock(stock: Stock, question: String): String {
        val stockBrief = """
            Stock Name: ${stock.name} (${stock.symbol})
            Current Price: ₹${String.format("%.2f", stock.price)} (Change: ${String.format("%.2f", stock.changePercent)}%)
            Day range: High ₹${String.format("%.2f", stock.high)}, Low ₹${String.format("%.2f", stock.low)}
            Volume: ${stock.volume}
            Market Cap: ${stock.marketCap}
        """.trimIndent()

        val prompt = """
            The user is asking about the following Indian stock:
            $stockBrief
            
            User's target question: "$question"
            
            Provide a highly expert, tailored technical & fundamental analysis answering the question under Indian market norms. Frame support/resistance guidelines, corporate factors (if known or typical for this stock), and give wise risk management warnings. Speak professionally, avoid financial advice disclaimers that make it sound sterile (state standard 'educational purpose only' in a single polite line at the end), and answer concisely within 100-120 words.
        """.trimIndent()

        val systemInstruction = "You are an intelligent, senior research analyst specializing in equity research on the National Stock Exchange (NSE) and Bombay Stock Exchange (BSE)."

        return GeminiClient.generateContent(prompt, systemInstruction)
    }
}
