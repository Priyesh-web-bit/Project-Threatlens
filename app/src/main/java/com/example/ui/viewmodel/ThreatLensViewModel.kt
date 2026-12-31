package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ChatMessageEntity
import com.example.data.local.CheckupBadgeEntity
import com.example.data.local.CheckupCategory
import com.example.data.local.CheckupChecklistEntity
import com.example.data.local.CheckupHistoryEntity
import com.example.data.local.CveEntity
import com.example.data.local.NewsArticleEntity
import com.example.data.local.Severity
import com.example.data.local.ThreatLensDatabase
import com.example.data.local.ThreatTelemetry
import com.example.data.remote.ThreatFeedService
import com.example.data.repository.AiRepository
import com.example.data.repository.FirebaseAiRepository
import com.example.data.repository.ThreatRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CveFilter(val label: String) {
    ALL("All"),
    CRITICAL("Critical"),
    HIGH("High"),
    MEDIUM("Medium"),
    KEV("KEV"),
    WATCHLIST("Watchlist")
}

enum class CveSort(val label: String) {
    PRIORITY("Priority"),
    NEWEST("Newest"),
    CVSS("CVSS")
}

enum class NewsRegionFilter(val label: String) {
    ALL("All"),
    INDIA("India Focus"),
    GLOBAL("Global")
}

enum class SyncBadgeState {
    SYNCING, LIVE, CACHED
}

data class AnalystFocusContext(
    val cve: CveEntity? = null,
    val article: NewsArticleEntity? = null
) {
    val label: String?
        get() = cve?.id ?: article?.let { "${it.sourceName}: ${it.title.take(36)}" }
}

data class ThreatLensUiState(
    val syncState: SyncBadgeState = SyncBadgeState.SYNCING,
    val statusBanner: String? = null,
    val isRefreshing: Boolean = false,
    val lastSyncMillis: Long? = null,
    val cveQuery: String = "",
    val cveFilter: CveFilter = CveFilter.ALL,
    val cveSort: CveSort = CveSort.PRIORITY,
    val newsQuery: String = "",
    val selectedNewsRegion: NewsRegionFilter = NewsRegionFilter.ALL,
    val selectedNewsSource: String = "All",
    val showBookmarkedNewsOnly: Boolean = false,
    val analystContext: AnalystFocusContext? = null,
    val isGeneratingAnalysis: Boolean = false,
    val isGeneratingCheckupAi: Boolean = false,
    val checkupAiError: String? = null,
    val isLiveGeminiEnabled: Boolean = false
)

class AppContainer(context: Context) {
    private val database = ThreatLensDatabase.getInstance(context)
    private val feedService = ThreatFeedService()
    val threatRepository = ThreatRepository(database.threatLensDao(), feedService)
    val aiRepository: AiRepository = FirebaseAiRepository()
}

class ThreatLensViewModel(
    private val threatRepository: ThreatRepository,
    private val aiRepository: AiRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ThreatLensUiState(isLiveGeminiEnabled = aiRepository.isLiveGeminiEnabled)
    )
    val uiState: StateFlow<ThreatLensUiState> = _uiState.asStateFlow()

    val allCves: StateFlow<List<CveEntity>> = threatRepository.cves
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allNews: StateFlow<List<NewsArticleEntity>> = threatRepository.news
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val telemetry: StateFlow<ThreatTelemetry> = threatRepository.telemetry
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThreatTelemetry())

    val chatMessages: StateFlow<List<ChatMessageEntity>> = threatRepository.chatMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val checkupHistory: StateFlow<List<CheckupHistoryEntity>> = threatRepository.checkupHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val checkupChecklist: StateFlow<List<CheckupChecklistEntity>> = threatRepository.checkupChecklist
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val unlockedBadges: StateFlow<List<CheckupBadgeEntity>> = threatRepository.unlockedBadges
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filteredCves: StateFlow<List<CveEntity>> = combine(allCves, _uiState) { list, state ->
        val query = state.cveQuery.trim().lowercase()
        val filtered = list.filter { item ->
            val matchesFilter = when (state.cveFilter) {
                CveFilter.ALL -> true
                CveFilter.CRITICAL -> item.severityEnum == Severity.CRITICAL
                CveFilter.HIGH -> item.severityEnum == Severity.HIGH
                CveFilter.MEDIUM -> item.severityEnum == Severity.MEDIUM
                CveFilter.KEV -> item.isKev
                CveFilter.WATCHLIST -> item.isTracked
            }
            val matchesQuery = query.isEmpty() ||
                item.id.lowercase().contains(query) ||
                item.title.lowercase().contains(query) ||
                item.vendor.lowercase().contains(query) ||
                item.product.lowercase().contains(query) ||
                item.description.lowercase().contains(query)
            matchesFilter && matchesQuery
        }
        when (state.cveSort) {
            CveSort.PRIORITY -> filtered.sortedWith(
                compareByDescending<CveEntity> { it.isKev }
                    .thenByDescending { it.ransomwareUse }
                    .thenByDescending { it.severityEnum.priority }
                    .thenByDescending { it.publishedDate }
            )
            CveSort.NEWEST -> filtered.sortedByDescending { it.publishedDate }
            CveSort.CVSS -> filtered.sortedWith(
                compareByDescending<CveEntity> { it.cvssScore ?: -1.0 }
                    .thenByDescending { it.severityEnum.priority }
                    .thenByDescending { it.isKev }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filteredNews: StateFlow<List<NewsArticleEntity>> = combine(allNews, _uiState) { list, state ->
        val query = state.newsQuery.trim().lowercase()
        list.filter { item ->
            val matchesRegion = when (state.selectedNewsRegion) {
                NewsRegionFilter.ALL -> true
                NewsRegionFilter.INDIA -> item.region == "INDIA"
                NewsRegionFilter.GLOBAL -> item.region != "INDIA"
            }
            val matchesSource = state.selectedNewsSource == "All" ||
                item.sourceName.equals(state.selectedNewsSource, ignoreCase = true)
            val matchesBookmark = !state.showBookmarkedNewsOnly || item.isBookmarked
            val matchesQuery = query.isEmpty() ||
                item.title.lowercase().contains(query) ||
                item.summary.lowercase().contains(query) ||
                item.sourceName.lowercase().contains(query) ||
                item.category.lowercase().contains(query) ||
                item.region.lowercase().contains(query)
            matchesRegion && matchesSource && matchesBookmark && matchesQuery
        }.sortedWith(
            compareByDescending<NewsArticleEntity> {
                if (state.selectedNewsRegion == NewsRegionFilter.ALL) it.region == "INDIA" else false
            }.thenByDescending { it.publishedAtMillis }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val newsSources: StateFlow<List<String>> = allNews
        .combine(_uiState) { list, _ ->
            listOf("All") + list.map { it.sourceName }.distinct().sorted()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), listOf("All"))

    init {
        refreshFeeds()
    }

    fun refreshFeeds() {
        if (_uiState.value.isRefreshing) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isRefreshing = true,
                    syncState = SyncBadgeState.SYNCING
                )
            }
            val outcome = threatRepository.refreshAll()
            _uiState.update {
                it.copy(
                    isRefreshing = false,
                    syncState = if (outcome.isLive) SyncBadgeState.LIVE else SyncBadgeState.CACHED,
                    statusBanner = outcome.message,
                    lastSyncMillis = if (outcome.isLive) System.currentTimeMillis() else it.lastSyncMillis
                )
            }
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    fun updateCveQuery(query: String) {
        _uiState.update { it.copy(cveQuery = query) }
    }

    fun selectCveFilter(filter: CveFilter) {
        _uiState.update { it.copy(cveFilter = filter) }
    }

    fun selectCveSort(sort: CveSort) {
        _uiState.update { it.copy(cveSort = sort) }
    }

    fun toggleCveTracked(cve: CveEntity) {
        viewModelScope.launch {
            threatRepository.toggleCveTracked(cve.id, !cve.isTracked)
        }
    }

    fun updateNewsQuery(query: String) {
        _uiState.update { it.copy(newsQuery = query) }
    }

    fun selectNewsRegion(region: NewsRegionFilter) {
        _uiState.update { it.copy(selectedNewsRegion = region) }
    }

    fun selectNewsSource(source: String) {
        _uiState.update { it.copy(selectedNewsSource = source) }
    }

    fun toggleBookmarkedNewsFilter() {
        _uiState.update { it.copy(showBookmarkedNewsOnly = !it.showBookmarkedNewsOnly) }
    }

    fun toggleNewsBookmarked(article: NewsArticleEntity) {
        viewModelScope.launch {
            threatRepository.toggleNewsBookmarked(article.id, !article.isBookmarked)
        }
    }

    fun observeCveById(id: String) = threatRepository.observeCve(id)

    fun observeNewsById(id: String) = threatRepository.observeNewsArticle(id)

    fun focusAnalystOnCve(cve: CveEntity, autoAskPrompt: String? = null) {
        _uiState.update { it.copy(analystContext = AnalystFocusContext(cve = cve)) }
        if (!autoAskPrompt.isNullOrBlank()) {
            sendAnalystPrompt(autoAskPrompt)
        }
    }

    fun focusAnalystOnArticle(article: NewsArticleEntity, autoAskPrompt: String? = null) {
        _uiState.update { it.copy(analystContext = AnalystFocusContext(article = article)) }
        if (!autoAskPrompt.isNullOrBlank()) {
            sendAnalystPrompt(autoAskPrompt)
        }
    }

    fun clearAnalystContext() {
        _uiState.update { it.copy(analystContext = null) }
    }

    fun sendStandalonePrompt(prompt: String) {
        _uiState.update { it.copy(analystContext = null) }
        sendAnalystPrompt(prompt)
    }

    fun sendAnalystPrompt(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty() || _uiState.value.isGeneratingAnalysis) return

        val context = _uiState.value.analystContext
        viewModelScope.launch {
            _uiState.update { it.copy(isGeneratingAnalysis = true) }
            var assistantId: Long? = null
            try {
                threatRepository.insertChatMessage(
                    ChatMessageEntity(
                        role = "user",
                        content = prompt,
                        contextLabel = context?.label,
                        isSamplePreview = false
                    )
                )
                assistantId = threatRepository.insertChatMessage(
                    ChatMessageEntity(
                        role = "assistant",
                        content = "",
                        contextLabel = context?.label,
                        isSamplePreview = !aiRepository.isLiveGeminiEnabled
                    )
                )
                aiRepository.streamAnalysis(
                    userPrompt = prompt,
                    contextCve = context?.cve,
                    contextArticle = context?.article
                ).collect { accumulated ->
                    threatRepository.updateChatMessageContent(assistantId, accumulated)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e("ThreatLensViewModel", "Gemini analysis failed", e)
                val message = "Analysis error: ${e.localizedMessage ?: e.javaClass.simpleName}"
                val targetId = assistantId
                if (targetId != null) {
                    threatRepository.updateChatMessageContent(targetId, message)
                } else {
                    threatRepository.insertChatMessage(
                        ChatMessageEntity(
                            role = "assistant",
                            content = message,
                            contextLabel = context?.label,
                            isSamplePreview = false
                        )
                    )
                }
            } finally {
                _uiState.update { it.copy(isGeneratingAnalysis = false) }
            }
        }
    }

    fun clearAnalystChat() {
        viewModelScope.launch {
            threatRepository.clearChat()
        }
    }

    fun submitCheckupResult(
        overallScore: Int,
        categoryScores: Map<CheckupCategory, Int>,
        onSaved: (Long, List<String>) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            val (historyId, unlocked) = threatRepository.saveCheckupResult(overallScore, categoryScores)
            onSaved(historyId, unlocked)
        }
    }

    fun generateCheckupAiRecommendations(entry: CheckupHistoryEntity) {
        if (_uiState.value.isGeneratingCheckupAi) return
        viewModelScope.launch {
            _uiState.update { it.copy(isGeneratingCheckupAi = true, checkupAiError = null) }
            try {
                val report = aiRepository.generateCheckupRecommendations(
                    overallScore = entry.overallScore,
                    categoryScores = entry.scoreMap()
                )
                threatRepository.saveCheckupAiReport(entry.id, report)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e("ThreatLensViewModel", "Checkup AI recommendations failed", e)
                _uiState.update {
                    it.copy(
                        checkupAiError = e.localizedMessage ?: "Failed to generate Gemini recommendations."
                    )
                }
            } finally {
                _uiState.update { it.copy(isGeneratingCheckupAi = false) }
            }
        }
    }

    fun clearCheckupAiError() {
        _uiState.update { it.copy(checkupAiError = null) }
    }

    fun toggleChecklistItem(item: CheckupChecklistEntity) {
        val nextCompleted = !item.isCompleted
        val totalCompletedAfter = checkupChecklist.value.count {
            if (it.id == item.id) nextCompleted else it.isCompleted
        }
        viewModelScope.launch {
            threatRepository.toggleChecklistItem(item.id, nextCompleted, totalCompletedAfter)
        }
    }

    fun deleteChecklistItem(item: CheckupChecklistEntity) {
        viewModelScope.launch {
            threatRepository.deleteChecklistItem(item.id)
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ThreatLensViewModel(
                        threatRepository = container.threatRepository,
                        aiRepository = container.aiRepository
                    ) as T
                }
            }
        }
    }
}
