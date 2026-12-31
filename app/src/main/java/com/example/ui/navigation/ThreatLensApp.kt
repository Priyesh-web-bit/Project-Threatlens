package com.example.ui.navigation

import android.annotation.SuppressLint
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.components.PriyeshWatermark
import com.example.ui.components.liquidPressScale
import com.example.ui.screens.AnalystScreen
import com.example.ui.screens.CveDetailScreen
import com.example.ui.screens.CveTrackerScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.NewsDetailScreen
import com.example.ui.screens.NewsFeedScreen
import com.example.ui.screens.SecurityCheckupScreen
import com.example.ui.screens.SimulatorScreen
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.DeepBlueContainer
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceNavy
import com.example.ui.viewmodel.ThreatLensViewModel

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_CVES = "cves"
const val ROUTE_SIMULATOR = "simulator"
const val ROUTE_NEWS = "news"
const val ROUTE_ANALYST = "analyst"
const val ROUTE_CHECKUP = "checkup"
const val ROUTE_CVE_DETAIL = "cve_detail/{cveId}"
const val ROUTE_NEWS_DETAIL = "news_detail/{articleId}"

private data class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val topLevelDestinations = listOf(
    TopLevelDestination(ROUTE_DASHBOARD, "Home", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    TopLevelDestination(ROUTE_CVES, "CVEs", Icons.Filled.BugReport, Icons.Outlined.BugReport),
    TopLevelDestination(ROUTE_SIMULATOR, "Sim", Icons.Filled.Security, Icons.Outlined.Security),
    TopLevelDestination(ROUTE_NEWS, "News", Icons.Filled.Newspaper, Icons.Outlined.Newspaper),
    TopLevelDestination(ROUTE_ANALYST, "AI", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome)
)

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun ThreatLensApp(
    viewModel: ThreatLensViewModel
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val allCves by viewModel.allCves.collectAsStateWithLifecycle()
    val filteredCves by viewModel.filteredCves.collectAsStateWithLifecycle()
    val allNews by viewModel.allNews.collectAsStateWithLifecycle()
    val filteredNews by viewModel.filteredNews.collectAsStateWithLifecycle()
    val newsSources by viewModel.newsSources.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val checkupHistory by viewModel.checkupHistory.collectAsStateWithLifecycle()
    val checkupChecklist by viewModel.checkupChecklist.collectAsStateWithLifecycle()
    val unlockedBadges by viewModel.unlockedBadges.collectAsStateWithLifecycle()

    val isTopLevel = topLevelDestinations.any { dest ->
        currentDestination?.hierarchy?.any { it.route == dest.route } == true
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ObsidianBg,
                        Color(0xFF071124),
                        ObsidianBg
                    )
                )
            )
    ) {
        val useRail = maxWidth >= 600.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (isTopLevel && useRail) {
                    NavigationRail(
                        containerColor = SurfaceNavy.copy(alpha = 0.85f),
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        topLevelDestinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElectricBlue,
                                    selectedTextColor = ElectricBlue,
                                    indicatorColor = DeepBlueContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("rail_${dest.route}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_DASHBOARD,
                        enterTransition = { fadeIn(animationSpec = tween(200)) },
                        exitTransition = { fadeOut(animationSpec = tween(150)) },
                        modifier = Modifier
                            .fillMaxHeight()
                            .widthIn(max = 900.dp)
                    ) {
                        composable(ROUTE_DASHBOARD) {
                            DashboardScreen(
                                uiState = uiState,
                                telemetry = telemetry,
                                topCves = allCves,
                                latestNews = allNews,
                                onRefresh = viewModel::refreshFeeds,
                                onDismissBanner = viewModel::dismissBanner,
                                onOpenCveFilter = { filter ->
                                    viewModel.selectCveFilter(filter)
                                    navigateTopLevel(ROUTE_CVES)
                                },
                                onOpenCveDetail = { cveId ->
                                    navController.navigate("cve_detail/${Uri.encode(cveId)}")
                                },
                                onToggleCveTrack = viewModel::toggleCveTracked,
                                onOpenSimulator = { navigateTopLevel(ROUTE_SIMULATOR) },
                                latestCheckupScore = checkupHistory.firstOrNull()?.overallScore,
                                unlockedBadgeCount = unlockedBadges.size,
                                onOpenCheckup = { navController.navigate(ROUTE_CHECKUP) },
                                onOpenNewsTab = { navigateTopLevel(ROUTE_NEWS) },
                                onOpenNewsDetail = { articleId ->
                                    navController.navigate("news_detail/${Uri.encode(articleId)}")
                                },
                                onToggleNewsBookmark = viewModel::toggleNewsBookmarked,
                                onOpenAnalyst = { navigateTopLevel(ROUTE_ANALYST) }
                            )
                        }

                        composable(ROUTE_CVES) {
                            CveTrackerScreen(
                                uiState = uiState,
                                cves = filteredCves,
                                onQueryChange = viewModel::updateCveQuery,
                                onSelectFilter = viewModel::selectCveFilter,
                                onSelectSort = viewModel::selectCveSort,
                                onRefresh = viewModel::refreshFeeds,
                                onOpenCveDetail = { cveId ->
                                    navController.navigate("cve_detail/${Uri.encode(cveId)}")
                                },
                                onToggleTrack = viewModel::toggleCveTracked
                            )
                        }

                        composable(ROUTE_SIMULATOR) {
                            SimulatorScreen(
                                onAskAiDebrief = { debriefPrompt ->
                                    viewModel.sendStandalonePrompt(debriefPrompt)
                                    navigateTopLevel(ROUTE_ANALYST)
                                }
                            )
                        }

                        composable(ROUTE_NEWS) {
                            val indiaCount = remember(allNews) { allNews.count { it.region == "INDIA" } }
                            NewsFeedScreen(
                                uiState = uiState,
                                sources = newsSources,
                                articles = filteredNews,
                                indiaCount = indiaCount,
                                onQueryChange = viewModel::updateNewsQuery,
                                onSelectRegion = viewModel::selectNewsRegion,
                                onSelectSource = viewModel::selectNewsSource,
                                onToggleBookmarkedOnly = viewModel::toggleBookmarkedNewsFilter,
                                onRefresh = viewModel::refreshFeeds,
                                onOpenArticle = { articleId ->
                                    navController.navigate("news_detail/${Uri.encode(articleId)}")
                                },
                                onToggleBookmark = viewModel::toggleNewsBookmarked
                            )
                        }

                        composable(ROUTE_ANALYST) {
                            AnalystScreen(
                                uiState = uiState,
                                messages = chatMessages,
                                onSendPrompt = viewModel::sendAnalystPrompt,
                                onClearContext = viewModel::clearAnalystContext,
                                onClearChat = viewModel::clearAnalystChat
                            )
                        }

                        composable(ROUTE_CHECKUP) {
                            SecurityCheckupScreen(
                                uiState = uiState,
                                history = checkupHistory,
                                checklist = checkupChecklist,
                                unlockedBadges = unlockedBadges,
                                onBack = { navController.popBackStack() },
                                onSubmitCheckup = viewModel::submitCheckupResult,
                                onGenerateAiRecommendations = viewModel::generateCheckupAiRecommendations,
                                onClearAiError = viewModel::clearCheckupAiError,
                                onToggleChecklistItem = viewModel::toggleChecklistItem,
                                onDeleteChecklistItem = viewModel::deleteChecklistItem
                            )
                        }

                        composable(
                            route = ROUTE_CVE_DETAIL,
                            arguments = listOf(navArgument("cveId") { type = NavType.StringType })
                        ) { entry ->
                            val cveId = Uri.decode(entry.arguments?.getString("cveId").orEmpty())
                            val cve by viewModel.observeCveById(cveId)
                                .collectAsStateWithLifecycle(initialValue = allCves.firstOrNull { it.id == cveId })
                            CveDetailScreen(
                                cve = cve,
                                onBack = { navController.popBackStack() },
                                onToggleTrack = viewModel::toggleCveTracked,
                                onAnalyzeWithAi = { selectedCve ->
                                    viewModel.focusAnalystOnCve(
                                        cve = selectedCve,
                                        autoAskPrompt = "Explain ${selectedCve.id} and suggest immediate defensive steps."
                                    )
                                    navigateTopLevel(ROUTE_ANALYST)
                                }
                            )
                        }

                        composable(
                            route = ROUTE_NEWS_DETAIL,
                            arguments = listOf(navArgument("articleId") { type = NavType.StringType })
                        ) { entry ->
                            val articleId = Uri.decode(entry.arguments?.getString("articleId").orEmpty())
                            val article by viewModel.observeNewsById(articleId)
                                .collectAsStateWithLifecycle(initialValue = allNews.firstOrNull { it.id == articleId })
                            NewsDetailScreen(
                                article = article,
                                onBack = { navController.popBackStack() },
                                onToggleBookmark = viewModel::toggleNewsBookmarked,
                                onAskAnalyst = { selectedArticle ->
                                    viewModel.focusAnalystOnArticle(
                                        article = selectedArticle,
                                        autoAskPrompt = "Summarize the risks and blue-team actions from this security brief."
                                    )
                                    navigateTopLevel(ROUTE_ANALYST)
                                }
                            )
                        }
                    }
                }
            }

            // Floating iOS Liquid Glass Bottom Dock + subtle bottom-right watermark
            if (isTopLevel && !useRail) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    LiquidGlassBottomDock(
                        destinations = topLevelDestinations,
                        isSelected = { route ->
                            currentDestination?.hierarchy?.any { it.route == route } == true
                        },
                        onNavigate = ::navigateTopLevel
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    PriyeshWatermark(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .testTag("developer_watermark")
                    )
                }
            } else {
                PriyeshWatermark(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(end = 12.dp, bottom = 6.dp)
                        .testTag("developer_watermark")
                )
            }
        }
    }
}

@Composable
private fun LiquidGlassBottomDock(
    destinations: List<TopLevelDestination>,
    isSelected: (String) -> Boolean,
    onNavigate: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.32f),
                    Color.White.copy(alpha = 0.1f),
                    ElectricBlue.copy(alpha = 0.28f)
                )
            )
        ),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF152544).copy(alpha = 0.86f),
                            Color(0xFF0A1426).copy(alpha = 0.92f)
                        )
                    )
                )
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            destinations.forEach { dest ->
                val selected = isSelected(dest.route)
                val interactionSource = remember { MutableInteractionSource() }
                val contentColor by animateColorAsState(
                    targetValue = if (selected) ElectricBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "dockItemColor"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .liquidPressScale(interactionSource, pressedScale = 0.92f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            if (selected) {
                                Brush.verticalGradient(
                                    colors = listOf(
                                        ElectricBlue.copy(alpha = 0.24f),
                                        CobaltPrimary.copy(alpha = 0.32f)
                                    )
                                )
                            } else {
                                Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                            }
                        )
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(color = ElectricBlue.copy(alpha = 0.25f)),
                            onClick = { onNavigate(dest.route) }
                        )
                        .padding(vertical = 8.dp)
                        .testTag("nav_${dest.route}"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = dest.label,
                            tint = contentColor,
                            modifier = Modifier.size(21.dp)
                        )
                        Text(
                            text = dest.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
