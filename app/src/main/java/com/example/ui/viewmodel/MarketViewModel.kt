package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.MarketIndex
import com.example.data.model.Stock
import com.example.data.repository.MarketRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MarketViewModel(private val repository: MarketRepository) : ViewModel() {
    private val TAG = "MarketViewModel"

    private val _indices = MutableStateFlow<List<MarketIndex>>(emptyList())
    val indices: StateFlow<List<MarketIndex>> = _indices.asStateFlow()

    private val _stocks = MutableStateFlow<List<Stock>>(emptyList())
    val stocks: StateFlow<List<Stock>> = _stocks.asStateFlow()

    val watchlistSymbols: StateFlow<Set<String>> = repository.allWatchedSymbols
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptySet()
        )

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _selectedStock = MutableStateFlow<Stock?>(null)
    val selectedStock: StateFlow<Stock?> = _selectedStock.asStateFlow()

    // Search and dynamic watch states
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResult = MutableStateFlow<Stock?>(null)
    val searchResult: StateFlow<Stock?> = _searchResult.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    // AI States
    private val _aiMarketSummary = MutableStateFlow<String>("")
    val aiMarketSummary: StateFlow<String> = _aiMarketSummary.asStateFlow()

    private val _isGeneratingSummary = MutableStateFlow(false)
    val isGeneratingSummary: StateFlow<Boolean> = _isGeneratingSummary.asStateFlow()

    private val _aiStockAnswer = MutableStateFlow<String>("")
    val aiStockAnswer: StateFlow<String> = _aiStockAnswer.asStateFlow()

    private val _isGeneratingStockAns = MutableStateFlow(false)
    val isGeneratingStockAns: StateFlow<Boolean> = _isGeneratingStockAns.asStateFlow()

    // Simulation settings
    private val _simulationMultiplier = MutableStateFlow(1.0) // 0.0 means paused
    val simulationMultiplier: StateFlow<Double> = _simulationMultiplier.asStateFlow()

    private var simulationJob: Job? = null

    init {
        fetchMarketData()
        startSimulationTicks()
    }

    fun setSimulationMultiplier(multiplier: Double) {
        _simulationMultiplier.value = multiplier
    }

    fun fetchMarketData() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val indicesList = repository.getIndices()
                val stocksList = repository.getTopStocks()
                _indices.value = indicesList
                _stocks.value = stocksList
                
                // Keep selected stock synchronized with updated listing
                val selected = _selectedStock.value
                if (selected != null) {
                    val matchingStock = stocksList.firstOrNull { it.symbol == selected.symbol }
                    if (matchingStock != null) {
                        _selectedStock.value = matchingStock
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error fetching from network layer", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun startSimulationTicks() {
        simulationJob?.cancel()
        simulationJob = viewModelScope.launch {
            while (true) {
                delay(4000) // update tick every 4 seconds for immediate user feedback
                val multiplier = _simulationMultiplier.value
                if (multiplier > 0.0) {
                    repository.tickSimulatedPrices(multiplier)
                    
                    // Force state emissions with newly ticked memory states
                    val freshIndices = repository.getIndices()
                    val freshStocks = repository.getTopStocks()
                    _indices.value = freshIndices
                    _stocks.value = freshStocks

                    // Sync currently selected or searched stocks with live tick values
                    val selected = _selectedStock.value
                    if (selected != null) {
                        val matchingStock = freshStocks.firstOrNull { it.symbol == selected.symbol }
                        if (matchingStock != null) {
                            _selectedStock.value = matchingStock
                        } else if (selected.symbol == _searchResult.value?.symbol) {
                            // Checked if searched stock was modified
                            _searchResult.value?.let { searchS ->
                                val updatedSearch = repository.searchStock(searchS.symbol)
                                if (updatedSearch != null) {
                                    _searchResult.value = updatedSearch
                                    _selectedStock.value = updatedSearch
                                }
                            }
                        }
                    }

                    _searchResult.value?.let { searchS ->
                        val updatedSearch = repository.searchStock(searchS.symbol)
                        if (updatedSearch != null) {
                            _searchResult.value = updatedSearch
                        }
                    }
                }
            }
        }
    }

    fun selectStock(stock: Stock?) {
        _selectedStock.value = stock
        _aiStockAnswer.value = "" // Reset chatbot answer when stock changes
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
        if (query.trim().isEmpty()) {
            _searchResult.value = null
            return
        }
        executeSearch()
    }

    private var searchJob: Job? = null
    fun executeSearch() {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _isSearching.value = true
            delay(300) // debounce search
            try {
                val result = repository.searchStock(_searchQuery.value)
                _searchResult.value = result
            } catch (e: Exception) {
                _searchResult.value = null
            } finally {
                _isSearching.value = false
            }
        }
    }

    fun toggleWatchlist(stock: Stock) {
        viewModelScope.launch {
            val watched = watchlistSymbols.value.contains(stock.symbol)
            if (watched) {
                repository.removeFromWatchlist(stock.symbol)
            } else {
                repository.addToWatchlist(stock.symbol, stock.name)
            }
        }
    }

    fun generateAIMarketAnalysis() {
        if (_isGeneratingSummary.value) return
        viewModelScope.launch {
            _isGeneratingSummary.value = true
            _aiMarketSummary.value = "Requesting analysis from Dalal Street Senior Analyst..."
            try {
                val indicesList = _indices.value
                val sortedStocks = _stocks.value.sortedByDescending { it.changePercent }
                val gainersList = sortedStocks.filter { it.changePercent > 0 }
                val losersList = sortedStocks.filter { it.changePercent < 0 }.reversed()
                
                val report = repository.getAIMarketTrendSummary(indicesList, gainersList, losersList)
                _aiMarketSummary.value = report
            } catch (e: Exception) {
                _aiMarketSummary.value = "Unable to connect to AI strategist: ${e.localizedMessage}"
            } finally {
                _isGeneratingSummary.value = false
            }
        }
    }

    fun askAIAboutStock(stock: Stock, question: String) {
        if (_isGeneratingStockAns.value || question.trim().isEmpty()) return
        viewModelScope.launch {
            _isGeneratingStockAns.value = true
            _aiStockAnswer.value = "Analyzing data trend for ${stock.name}..."
            try {
                val ans = repository.askGeminiAboutStock(stock, question)
                _aiStockAnswer.value = ans
            } catch (e: Exception) {
                _aiStockAnswer.value = "AI analyst is busy right now: ${e.localizedMessage}"
            } finally {
                _isGeneratingStockAns.value = false
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        simulationJob?.cancel()
    }
}

class MarketViewModelFactory(private val repository: MarketRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MarketViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MarketViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
