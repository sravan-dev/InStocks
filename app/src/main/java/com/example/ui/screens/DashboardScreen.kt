package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MarketIndex
import com.example.data.model.Stock
import com.example.ui.components.StockChart
import com.example.ui.viewmodel.MarketViewModel

// Styling Colors for Professional Polish Terminal
val BullGreen = Color(0xFF006B5E) // Mint Green for Gains
val BearRed = Color(0xFFBA1A1A) // Red for Losses
val SurfaceSlate = Color(0xFFF7FBF8) // Warm Soft Gray/Green
val TextLight = Color(0xFF191C1B) // Deep Slate Charcoal Text
val AccentTeal = Color(0xFF006A6A) // Deep Teal Accent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: MarketViewModel,
    onNavigateToAiAnalyst: () -> Unit,
    modifier: Modifier = Modifier
) {
    val indices by viewModel.indices.collectAsState()
    val stocks by viewModel.stocks.collectAsState()
    val watchlistSymbols by viewModel.watchlistSymbols.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val selectedStock by viewModel.selectedStock.collectAsState()
    
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchResult by viewModel.searchResult.collectAsState()
    val isSearching by viewModel.isSearching.collectAsState()
    val tickSpeed by viewModel.simulationMultiplier.collectAsState()

    var showDetailsSheet by remember { mutableStateOf(false) }

    LaunchedEffect(selectedStock) {
        if (selectedStock != null) {
            showDetailsSheet = true
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            
            // INDICES HEADER GRID
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "INDIAN BENCHMARKS (NSE / BSE)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        letterSpacing = 1.2.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        indices.forEach { index ->
                            IndexCard(
                                index = index,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // SIMULATION & CONTROLS CONTROL PANEL
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageOfTickState(tickSpeed),
                        contentDescription = "Simulation Status",
                        tint = colorOfTickState(tickSpeed),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Simulation: ",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                    )
                    
                    // Simulation control chip
                    FilterChip(
                        selected = tickSpeed == 0.0,
                        onClick = { viewModel.setSimulationMultiplier(0.0) },
                        label = { Text("Pause") },
                        modifier = Modifier.testTag("sim_pause")
                    )
                    FilterChip(
                        selected = tickSpeed == 1.0,
                        onClick = { viewModel.setSimulationMultiplier(1.0) },
                        label = { Text("1x Live") },
                        modifier = Modifier.testTag("sim_1x")
                    )
                    FilterChip(
                        selected = tickSpeed == 2.0,
                        onClick = { viewModel.setSimulationMultiplier(2.0) },
                        label = { Text("2x Fast") },
                        modifier = Modifier.testTag("sim_2x")
                    )
                }

                // Force Refresh button
                IconButton(
                    onClick = { viewModel.fetchMarketData() },
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(10.dp))
                        .size(36.dp)
                        .testTag("refresh_market"),
                    enabled = !isLoading
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 1.6.dp)
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Sync Market Data",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // SEARCH BAR CONTAINER
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.onSearchQueryChanged(it) },
                placeholder = { Text("Search Indian Tickers (e.g. TATAMOTORS, HUL)", style = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFF6F7976))) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search Ticker", tint = Color(0xFF191C1B)) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear Input", tint = Color(0xFF191C1B))
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .background(Color.White, RoundedCornerShape(16.dp))
                    .testTag("search_bar"),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentTeal,
                    unfocusedBorderColor = Color(0xFFDDE4E1),
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                ),
                singleLine = true
            )

            // DYNAMIC LIST ZONE (SEARCH RESULTS OR LIST OF TOP STOCKS)
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 80.dp)
            ) {
                if (searchQuery.isNotEmpty()) {
                    item {
                        Text(
                            text = "SEARCH RESULTS",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = AccentTeal,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }

                    if (isSearching) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = AccentTeal)
                            }
                        }
                    } else if (searchResult != null) {
                        val stock = searchResult!!
                        item {
                            StockCard(
                                stock = stock,
                                isWatched = watchlistSymbols.contains(stock.symbol),
                                onToggleWatchlist = { viewModel.toggleWatchlist(stock) },
                                onClick = { viewModel.selectStock(stock) },
                                modifier = Modifier.testTag("search_result_item")
                            )
                        }
                    } else {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No NSE listed ticker matches yours.\nTry standard symbols like INFY, ITC or SBIN.",
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                                )
                            }
                        }
                    }
                } else {
                    item {
                        Text(
                            text = "TOP HIGH-CAP STOCKS",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }

                    items(stocks, key = { it.symbol }) { stock ->
                        StockCard(
                            stock = stock,
                            isWatched = watchlistSymbols.contains(stock.symbol),
                            onToggleWatchlist = { viewModel.toggleWatchlist(stock) },
                            onClick = { viewModel.selectStock(stock) },
                            modifier = Modifier.testTag("stock_item_${stock.symbol}")
                        )
                    }
                }
            }
        }

        // SLIDING BOTTOM SHEET / CARD OVERLAY FOR DETAILS
        if (showDetailsSheet && selectedStock != null) {
            val stock = selectedStock!!
            val isWatched = watchlistSymbols.contains(stock.symbol)
            
            ModalBottomSheet(
                onDismissRequest = {
                    showDetailsSheet = false
                    viewModel.selectStock(null)
                },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxHeight(0.88f)
            ) {
                StockDetailSheetContent(
                    stock = stock,
                    isWatched = isWatched,
                    onToggleWatchlist = { viewModel.toggleWatchlist(stock) },
                    viewModel = viewModel,
                    onNavigateToAi = {
                        showDetailsSheet = false
                        viewModel.selectStock(null)
                        onNavigateToAiAnalyst()
                    }
                )
            }
        }
    }
}

@Composable
fun IndexCard(
    index: MarketIndex,
    modifier: Modifier = Modifier
) {
    val isNifty = index.symbol.contains("NIFTY", ignoreCase = true)
    val containerColor = if (isNifty) Color(0xFFE6F3EF) else Color(0xFFF2F1F9)
    val borderColor = if (isNifty) Color(0xFFCCE8E0) else Color(0xFFE1E0F9)
    val trendColor = if (index.isPositive) Color(0xFF006B5E) else Color(0xFFBA1A1A)

    Card(
        modifier = modifier.height(138.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        text = index.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF191C1B),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = index.symbol,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF3F4947)
                    )
                }

                Icon(
                    imageVector = if (index.isPositive) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = trendColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Beautiful micro mini-trend line chart for immediate identification
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(45.dp)
            ) {
                if (index.history.isNotEmpty()) {
                    StockChart(
                        history = index.history,
                        isPositive = index.isPositive,
                        showGrid = false
                    )
                }
            }

            // Price indicators
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = "₹${String.format("%,.2f", index.price)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF191C1B),
                    fontFamily = FontFamily.Monospace
                )

                Text(
                    text = "${if (index.isPositive) "+" else ""}${String.format("%.2f", index.changePercent)}%",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = trendColor,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier
                        .background(trendColor.copy(alpha = 0.08f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
fun StockCard(
    stock: Stock,
    isWatched: Boolean,
    onToggleWatchlist: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val trendColor = if (stock.isPositive) BullGreen else BearRed
    val firstChar = stock.symbol.firstOrNull()?.toString() ?: ""

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFFDDE4E1))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            
            // Left letter badge & text block
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1.3f)
            ) {
                // Professional Logo/Letter Badge
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (stock.isPositive) AccentTeal else Color(0xFF4A6363)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = firstChar,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Column {
                    Text(
                        text = stock.symbol,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF191C1B),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stock.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF6F7976),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Glowing mini-sparkline for trend visualization
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .padding(horizontal = 12.dp)
            ) {
                if (stock.history.isNotEmpty()) {
                    StockChart(
                        history = stock.history,
                        isPositive = stock.isPositive,
                        showGrid = false
                    )
                }
            }

            // Price tags & actions
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1.1f, fill = false)
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Text(
                        text = "₹${String.format("%,.2f", stock.price)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF191C1B),
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${if (stock.isPositive) "+" else ""}${String.format("%.2f", stock.changePercent)}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = trendColor,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Add to watchlist
                IconButton(
                    onClick = onToggleWatchlist,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = if (isWatched) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Watchlist toggle",
                        tint = if (isWatched) BearRed else Color(0xFF6F7976),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun StockDetailSheetContent(
    stock: Stock,
    isWatched: Boolean,
    onToggleWatchlist: () -> Unit,
    viewModel: MarketViewModel,
    onNavigateToAi: () -> Unit,
    modifier: Modifier = Modifier
) {
    val trendColor = if (stock.isPositive) BullGreen else BearRed
    val aiResponse by viewModel.aiStockAnswer.collectAsState()
    val isAiGenerating by viewModel.isGeneratingStockAns.collectAsState()
    
    var userQuestion by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        
        // Stock Identifiers
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stock.name,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Symbol: ${stock.symbol} | NSE Listed",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
            }

            Button(
                onClick = onToggleWatchlist,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isWatched) BearRed.copy(alpha = 0.1f) else MaterialTheme.colorScheme.primaryContainer,
                    contentColor = if (isWatched) BearRed else MaterialTheme.colorScheme.onPrimaryContainer
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(
                    imageVector = if (isWatched) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = if (isWatched) "Watching" else "Watch")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Price Block
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "₹${String.format("%,.2f", stock.price)}",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = trendColor
            )

            Column {
                Text(
                    text = "${if (stock.isPositive) "▲" else "▼"} ₹${String.format("%.2f", Math.abs(stock.change))}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = trendColor
                )
                Text(
                    text = "${if (stock.isPositive) "+" else ""}${String.format("%.2f", stock.changePercent)}% Today",
                    style = MaterialTheme.typography.bodySmall,
                    color = trendColor,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Large Premium Chart Drawing zone
        Text(
            text = "INTRADAY HISTORICAL DRIFT (CONSOLIDATED)",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .padding(vertical = 8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp)
            ) {
                if (stock.history.isNotEmpty()) {
                    StockChart(
                        history = stock.history,
                        isPositive = stock.isPositive,
                        showGrid = true
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Stat Grid Box
        StatGridBlock(stock = stock)

        Spacer(modifier = Modifier.height(20.dp))

        // AI TECHNICAL ANALYST SECTION
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, AccentTeal.copy(alpha = 0.25f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Face,
                        contentDescription = "AI face icon",
                        tint = AccentTeal
                    )
                    Text(
                        text = "NSE GEMINI AI ANALYST",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = AccentTeal
                    )
                }

                Text(
                    text = "Request personalized equity analysis. Ask technical, fundamental or risk advisory questions for ${stock.symbol}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                )

                // Quick prompts
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val prompts = listOf(
                        "Should I buy for long term?",
                        "What is resistance level?",
                        "Volatility risk assessment"
                    )
                    
                    prompts.forEach { text ->
                        SuggestionChip(
                            onClick = { 
                                userQuestion = text
                                viewModel.askAIAboutStock(stock, text) 
                            },
                            label = { Text(text) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Question Box
                OutlinedTextField(
                    value = userQuestion,
                    onValueChange = { userQuestion = it },
                    placeholder = { Text("Ask Gemini about ${stock.symbol} trends...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_stock_question"),
                    singleLine = false,
                    maxLines = 3,
                    trailingIcon = {
                        IconButton(
                            onClick = { viewModel.askAIAboutStock(stock, userQuestion) },
                            enabled = userQuestion.isNotEmpty() && !isAiGenerating
                        ) {
                            Icon(Icons.Default.Send, contentDescription = "Query AI Analyst")
                        }
                    }
                )

                // Output zone
                if (aiResponse.isNotEmpty() || isAiGenerating) {
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                MaterialTheme.colorScheme.background.copy(alpha = 0.5f),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(12.dp)
                    ) {
                        Column {
                            Text(
                                text = "ANALYSIS RESPONSE:",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = AccentTeal
                            )
                            
                            Spacer(modifier = Modifier.height(6.dp))

                            if (isAiGenerating) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(vertical = 8.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 1.6.dp, color = AccentTeal)
                                    Text(
                                        text = aiResponse, // Contains loading msg
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                                    )
                                }
                            } else {
                                Text(
                                    text = aiResponse,
                                    style = MaterialTheme.typography.bodyMedium,
                                    lineHeight = 20.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onNavigateToAi,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onSurfaceVariant)
                ) {
                    Icon(Icons.Default.Star, contentDescription = "Full Report icon", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Read Broad Indian Market AI Report")
                }
            }
        }

        Spacer(modifier = Modifier.height(48.dp))
    }
}

@Composable
fun StatGridBlock(stock: Stock) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "FUNDAMENTALS & TECHNICAL SUMMARY",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Stat records row
            Row(modifier = Modifier.fillMaxWidth()) {
                StatItem(label = "Day Range High", value = "₹${String.format("%.2f", stock.high)}", modifier = Modifier.weight(1f))
                StatItem(label = "Day Range Low", value = "₹${String.format("%.2f", stock.low)}", modifier = Modifier.weight(1f))
            }

            Divider(modifier = Modifier.padding(vertical = 10.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                StatItem(label = "Volume", value = String.format("%,d", stock.volume), modifier = Modifier.weight(1f))
                StatItem(label = "Market Cap", value = stock.marketCap, modifier = Modifier.weight(1f))
            }

            Divider(modifier = Modifier.padding(vertical = 10.dp))

            // Premium visual bar showing buying vs selling ratio
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Buyer volume", style = MaterialTheme.typography.bodySmall)
                    Text("Seller volume", style = MaterialTheme.typography.bodySmall)
                }

                Spacer(modifier = Modifier.height(4.dp))

                // buyer volume is randomly proportional to change percentage
                val limit = 0.35f + ((stock.changePercent + 5.0) / 10.0).toFloat().coerceIn(0.15f, 0.45f)
                val sliderBuy = limit + 0.1f // center around 50%
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(sliderBuy)
                            .background(BullGreen)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(1f - sliderBuy)
                            .background(BearRed)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${String.format("%.0f", sliderBuy * 100)}%", style = MaterialTheme.typography.labelSmall, color = BullGreen, fontWeight = FontWeight.Bold)
                    Text("${String.format("%.0f", (1f - sliderBuy) * 100)}%", style = MaterialTheme.typography.labelSmall, color = BearRed, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun StatItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

fun imageOfTickState(multiplier: Double): androidx.compose.ui.graphics.vector.ImageVector {
    return if (multiplier > 0.0) Icons.Default.PlayArrow else Icons.Default.Favorite
}

fun colorOfTickState(multiplier: Double): Color {
    return if (multiplier == 0.0) BearRed else if (multiplier == 2.0) Color(0xFFF59E0B) else BullGreen
}
