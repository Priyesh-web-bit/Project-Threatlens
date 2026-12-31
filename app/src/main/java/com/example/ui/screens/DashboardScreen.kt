package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.CveEntity
import com.example.data.local.NewsArticleEntity
import com.example.data.local.ThreatTelemetry
import com.example.ui.components.CveSummaryCard
import com.example.ui.components.EmptyIntelligenceState
import com.example.ui.components.LiveSyncBadge
import com.example.ui.components.NewsArticleCard
import com.example.ui.components.SeverityDistributionChart
import com.example.ui.components.ThreatIndexGauge
import com.example.ui.components.ThreatVelocityChart
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CriticalRed
import com.example.ui.theme.DeepBlueContainer
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.HighOrange
import com.example.ui.theme.LowEmerald
import com.example.ui.theme.ObsidianBg
import com.example.ui.viewmodel.CveFilter
import com.example.ui.viewmodel.ThreatLensUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    uiState: ThreatLensUiState,
    telemetry: ThreatTelemetry,
    topCves: List<CveEntity>,
    latestNews: List<NewsArticleEntity>,
    onRefresh: () -> Unit,
    onDismissBanner: () -> Unit,
    onOpenCveFilter: (CveFilter) -> Unit,
    onOpenCveDetail: (String) -> Unit,
    onToggleCveTrack: (CveEntity) -> Unit,
    onOpenSimulator: () -> Unit,
    latestCheckupScore: Int?,
    unlockedBadgeCount: Int,
    onOpenCheckup: () -> Unit,
    onOpenNewsTab: () -> Unit,
    onOpenNewsDetail: (String) -> Unit,
    onToggleNewsBookmark: (NewsArticleEntity) -> Unit,
    onOpenAnalyst: () -> Unit,
    modifier: Modifier = Modifier
) {
    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("dashboard_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header row
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.dashboard_title),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LiveSyncBadge(state = uiState.syncState)
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("dashboard_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.action_refresh),
                            tint = ElectricBlue,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Optional network/partial sync banner
            item(key = "status_banner") {
                AnimatedVisibility(
                    visible = uiState.statusBanner != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    uiState.statusBanner?.let { banner ->
                        Surface(
                            color = HighOrange.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, HighOrange.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = banner,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = HighOrange,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = onDismissBanner,
                                    modifier = Modifier.testTag("dismiss_sync_banner")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.action_clear),
                                        tint = HighOrange,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Hero Radar Threat Posture Banner
            item(key = "hero_banner") {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_hero_radar)
                } else null

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(186.dp),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.3f)),
                    color = ObsidianBg
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AsyncImage(
                            model = R.drawable.img_hero_radar,
                            contentDescription = stringResource(R.string.cd_hero_radar),
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        // Atmospheric scrim so foreground telemetry pops crisply
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            ObsidianBg.copy(alpha = 0.94f),
                                            ObsidianBg.copy(alpha = 0.72f),
                                            ObsidianBg.copy(alpha = 0.25f)
                                        )
                                    )
                                )
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.dashboard_threat_index).uppercase(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ElectricBlue,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (telemetry.totalCves > 0) {
                                        "${telemetry.kevCount} active exploits\nmonitored live"
                                    } else if (uiState.isRefreshing) {
                                        "Synchronizing live\nthreat feeds…"
                                    } else {
                                        "Ready to sync\nlive intelligence"
                                    },
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "CISA KEV · NVD 2.0 · 4 Security Feeds",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            ThreatIndexGauge(
                                score = telemetry.threatIndex,
                                postureLabel = telemetry.threatPostureLabel,
                                size = 114.dp
                            )
                        }
                    }
                }
            }

            // 2x2 KPI Grid
            item(key = "kpi_grid") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiMetricCard(
                            label = stringResource(R.string.kpi_critical),
                            value = telemetry.criticalCount.toString(),
                            accent = CriticalRed,
                            icon = Icons.Outlined.BugReport,
                            onClick = { onOpenCveFilter(CveFilter.CRITICAL) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_critical_card")
                        )
                        KpiMetricCard(
                            label = stringResource(R.string.kpi_kev),
                            value = telemetry.kevCount.toString(),
                            accent = HighOrange,
                            icon = Icons.Outlined.Security,
                            onClick = { onOpenCveFilter(CveFilter.KEV) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_kev_card")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiMetricCard(
                            label = stringResource(R.string.kpi_advisories),
                            value = telemetry.newsCount.toString(),
                            accent = ElectricBlue,
                            icon = Icons.Outlined.Newspaper,
                            onClick = onOpenNewsTab,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_advisories_card")
                        )
                        KpiMetricCard(
                            label = stringResource(R.string.kpi_watchlist),
                            value = telemetry.trackedCount.toString(),
                            accent = LowEmerald,
                            icon = Icons.Outlined.TrackChanges,
                            onClick = { onOpenCveFilter(CveFilter.WATCHLIST) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_watchlist_card")
                        )
                    }
                }
            }

            // Interactive AI Analyst Promo Banner
            item(key = "analyst_cta") {
                val orbPreview = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_analyst_orb)
                } else null

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenAnalyst)
                        .testTag("dashboard_open_analyst"),
                    shape = RoundedCornerShape(20.dp),
                    color = DeepBlueContainer.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        CobaltPrimary.copy(alpha = 0.25f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = R.drawable.img_analyst_orb,
                            contentDescription = stringResource(R.string.cd_analyst_orb),
                            placeholder = orbPreview,
                            error = orbPreview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = ElectricBlue,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Ask the ThreatLens AI",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Voice-enabled Gemini analyst & report explainer",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = ElectricBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Cyber Attack Simulator Quick-Launch Card
            item(key = "simulator_cta") {
                com.example.ui.components.LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_open_simulator"),
                    borderAccent = HighOrange,
                    borderAlphaTop = 0.42f,
                    tint = HighOrange.copy(alpha = 0.14f),
                    onClick = onOpenSimulator
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(HighOrange.copy(alpha = 0.16f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Security,
                                contentDescription = null,
                                tint = HighOrange,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Cyber Attack Simulator",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Stop simulated incidents with defensive decisions",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = HighOrange,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Personal Security Checkup Quick-Launch Card
            item(key = "checkup_cta") {
                val accent = if (latestCheckupScore != null) {
                    com.example.ui.components.checkupScoreColor(latestCheckupScore)
                } else {
                    LowEmerald
                }
                com.example.ui.components.LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_open_checkup"),
                    borderAccent = accent,
                    borderAlphaTop = 0.44f,
                    tint = accent.copy(alpha = 0.14f),
                    onClick = onOpenCheckup
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(accent.copy(alpha = 0.16f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.TrackChanges,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Personal Security Checkup",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (latestCheckupScore != null) {
                                    "Score: $latestCheckupScore/100 · $unlockedBadgeCount badge(s) earned"
                                } else {
                                    "Check your cyber hygiene, score & get AI tips"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Loading state when no data yet
            if (telemetry.totalCves == 0 && telemetry.newsCount == 0 && uiState.isRefreshing) {
                item(key = "initial_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = ElectricBlue)
                            Text(
                                text = "Fetching live CISA KEV, NVD & RSS feeds…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else if (telemetry.totalCves == 0 && telemetry.newsCount == 0) {
                item(key = "empty_dashboard") {
                    EmptyIntelligenceState(
                        title = "No threat intelligence loaded yet",
                        subtitle = "Connect to the internet and pull down or tap refresh to download real-time CVEs and security advisories."
                    )
                }
            }

            // Interactive Charts when data is available
            if (telemetry.velocityPoints.size >= 2) {
                item(key = "velocity_chart") {
                    ThreatVelocityChart(points = telemetry.velocityPoints)
                }
            }

            if (telemetry.totalCves > 0) {
                item(key = "severity_chart") {
                    SeverityDistributionChart(
                        telemetry = telemetry,
                        onSegmentTap = onOpenCveFilter
                    )
                }
            }

            // Top Priority CVEs
            if (topCves.isNotEmpty()) {
                item(key = "top_cves_header") {
                    SectionHeaderRow(
                        title = stringResource(R.string.dashboard_top_cves),
                        actionText = stringResource(R.string.dashboard_view_all),
                        onAction = { onOpenCveFilter(CveFilter.KEV) }
                    )
                }
                items(items = topCves.take(4), key = { "dash_cve_${it.id}" }) { cve ->
                    CveSummaryCard(
                        cve = cve,
                        onClick = { onOpenCveDetail(cve.id) },
                        onToggleTrack = { onToggleCveTrack(cve) }
                    )
                }
            }

            // Latest Security News
            if (latestNews.isNotEmpty()) {
                item(key = "latest_news_header") {
                    SectionHeaderRow(
                        title = stringResource(R.string.dashboard_latest_news),
                        actionText = stringResource(R.string.dashboard_view_all),
                        onAction = onOpenNewsTab
                    )
                }
                items(items = latestNews.take(3), key = { "dash_news_${it.id}" }) { article ->
                    NewsArticleCard(
                        article = article,
                        onClick = { onOpenNewsDetail(article.id) },
                        onToggleBookmark = { onToggleNewsBookmark(article) }
                    )
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(96.dp))
            }
        }
    }
}

@Composable
private fun KpiMetricCard(
    label: String,
    value: String,
    accent: Color,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    com.example.ui.components.LiquidGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        borderAccent = accent,
        borderAlphaTop = 0.34f,
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(accent.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    actionText: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        TextButton(onClick = onAction) {
            Text(
                text = actionText,
                style = MaterialTheme.typography.labelLarge,
                color = ElectricBlue
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = ElectricBlue,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
