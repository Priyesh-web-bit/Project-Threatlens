package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.NewsArticleEntity
import com.example.ui.components.EmptyIntelligenceState
import com.example.ui.components.NewsArticleCard
import com.example.ui.theme.DeepBlueContainer
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.HighOrange
import com.example.ui.viewmodel.NewsRegionFilter
import com.example.ui.viewmodel.ThreatLensUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewsFeedScreen(
    uiState: ThreatLensUiState,
    sources: List<String>,
    articles: List<NewsArticleEntity>,
    indiaCount: Int,
    onQueryChange: (String) -> Unit,
    onSelectRegion: (NewsRegionFilter) -> Unit,
    onSelectSource: (String) -> Unit,
    onToggleBookmarkedOnly: () -> Unit,
    onRefresh: () -> Unit,
    onOpenArticle: (String) -> Unit,
    onToggleBookmark: (NewsArticleEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.news_screen_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${articles.size} live briefs · $indiaCount India focus",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onToggleBookmarkedOnly,
                modifier = Modifier.testTag("news_saved_filter_button")
            ) {
                Icon(
                    imageVector = if (uiState.showBookmarkedNewsOnly) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = stringResource(R.string.action_bookmark),
                    tint = if (uiState.showBookmarkedNewsOnly) ElectricBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
            IconButton(
                onClick = onRefresh,
                modifier = Modifier.testTag("news_refresh_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(R.string.action_refresh),
                    tint = ElectricBlue,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        OutlinedTextField(
            value = uiState.newsQuery,
            onValueChange = onQueryChange,
            placeholder = { Text(stringResource(R.string.news_search_hint)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            trailingIcon = {
                if (uiState.newsQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.testTag("news_clear_search")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.action_clear),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = ElectricBlue,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("news_search_input")
        )

        // Region priority filter pills (All, India Focus, Global)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 6.dp)
        ) {
            items(NewsRegionFilter.entries) { region ->
                val selected = uiState.selectedNewsRegion == region
                val accent = if (region == NewsRegionFilter.INDIA) HighOrange else ElectricBlue
                FilterChip(
                    selected = selected,
                    onClick = { onSelectRegion(region) },
                    label = {
                        Text(
                            text = if (region == NewsRegionFilter.INDIA && indiaCount > 0) {
                                "${region.label} ($indiaCount)"
                            } else {
                                region.label
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent.copy(alpha = 0.2f),
                        selectedLabelColor = accent,
                        containerColor = MaterialTheme.colorScheme.surface,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        selectedBorderColor = accent.copy(alpha = 0.65f)
                    ),
                    modifier = Modifier.testTag("news_region_${region.name.lowercase()}")
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            items(sources) { source ->
                val selected = uiState.selectedNewsSource == source
                FilterChip(
                    selected = selected,
                    onClick = { onSelectSource(source) },
                    label = {
                        Text(
                            text = source,
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DeepBlueContainer,
                        selectedLabelColor = ElectricBlue,
                        containerColor = MaterialTheme.colorScheme.surface,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        selectedBorderColor = ElectricBlue.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.testTag("news_source_${source.lowercase().replace(" ", "_")}")
                )
            }
        }

        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.weight(1f)
        ) {
            if (articles.isEmpty()) {
                EmptyIntelligenceState(
                    title = stringResource(R.string.news_empty_title),
                    subtitle = stringResource(R.string.news_empty_subtitle),
                    modifier = Modifier.fillMaxSize(),
                    action = {
                        Button(
                            onClick = {
                                onQueryChange("")
                                onSelectSource("All")
                                onRefresh()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricBlue,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("news_refresh_empty_button")
                        ) {
                            Text("Sync Security Feeds")
                        }
                    }
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("news_list"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(items = articles, key = { it.id }) { article ->
                        NewsArticleCard(
                            article = article,
                            onClick = { onOpenArticle(article.id) },
                            onToggleBookmark = { onToggleBookmark(article) }
                        )
                    }
                    item(key = "bottom_space") {
                        Spacer(modifier = Modifier.height(96.dp))
                    }
                }
            }
        }
    }
}
