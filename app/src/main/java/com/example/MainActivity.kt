package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.AppDatabase
import com.example.data.repository.MarketRepository
import com.example.ui.screens.AIAnalystScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.WatchlistScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.MarketViewModel
import com.example.ui.viewmodel.MarketViewModelFactory

enum class MarketTab(val title: String, val icon: ImageVector, val tag: String) {
    MARKET("Market", Icons.Default.Home, "tab_market"),
    WATCHLIST("Watchlist", Icons.Default.Favorite, "tab_watchlist"),
    AI_ANALYST("AI Analyst", Icons.Default.Star, "tab_ai")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Edge to edge full screen compatibility
        enableEdgeToEdge()
        
        setContent {
            MyApplicationTheme {
                val context = LocalContext.current
                
                // Initialize Room DB and Repository directly in activity context
                val database = remember { AppDatabase.getDatabase(context.applicationContext) }
                val repository = remember { MarketRepository(database.watchlistDao()) }
                
                // Fetch ViewModel via factory
                val marketViewModel: MarketViewModel = viewModel(
                    factory = MarketViewModelFactory(repository)
                )

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainScreen(viewModel = marketViewModel)
                }
            }
        }
    }
}

@Composable
fun MainScreen(
    viewModel: MarketViewModel,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(MarketTab.MARKET) }
    
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            Surface(
                color = Color(0xFFF7FBF8),
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        // Profile Avatar & Brand Typography
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(Color(0xFFDBE5E0), androidx.compose.foundation.shape.CircleShape),
                                contentAlignment = androidx.compose.ui.Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = "Profile",
                                    tint = Color(0xFF191C1B),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Market Pulse",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color(0xFF191C1B),
                                    lineHeight = 20.sp
                                )
                                Text(
                                    text = "Live • NSE/BSE",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF3F4947)
                                )
                            }
                        }

                        // Top bar search & utility functions layout
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {},
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search stock ticker",
                                    tint = Color(0xFF191C1B),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = {},
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = "System notifications",
                                    tint = Color(0xFF191C1B),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Divider(
                        color = Color(0xFFDDE4E1),
                        thickness = 1.dp
                    )
                }
            }
        },
        bottomBar = {
            Column {
                Divider(
                    color = Color(0xFFDDE4E1),
                    thickness = 1.dp
                )
                NavigationBar(
                    containerColor = Color(0xFFF2F5F3),
                    tonalElevation = 0.dp,
                    windowInsets = WindowInsets.navigationBars,
                    modifier = Modifier.testTag("bottom_nav")
                ) {
                    MarketTab.values().forEach { tab ->
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.title
                                )
                            },
                            label = {
                                Text(
                                    text = tab.title,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            alwaysShowLabel = true,
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color(0xFF00201F),
                                selectedTextColor = Color(0xFF00201F),
                                indicatorColor = Color(0xFFCCE8E7),
                                unselectedIconColor = Color(0xFF3F4947),
                                unselectedTextColor = Color(0xFF3F4947)
                            ),
                            modifier = Modifier.testTag(tab.tag)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Crossfade(
            targetState = selectedTab,
            modifier = Modifier.padding(innerPadding),
            label = "tab_switch_animation"
        ) { tab ->
            when (tab) {
                MarketTab.MARKET -> {
                    DashboardScreen(
                        viewModel = viewModel,
                        onNavigateToAiAnalyst = { selectedTab = MarketTab.AI_ANALYST }
                    )
                }
                MarketTab.WATCHLIST -> {
                    WatchlistScreen(viewModel = viewModel)
                }
                MarketTab.AI_ANALYST -> {
                    AIAnalystScreen(viewModel = viewModel)
                }
            }
        }
    }
}
