package com.example.data.repository

import android.util.Log
import com.example.data.local.ChatMessageEntity
import com.example.data.local.CheckupAiReport
import com.example.data.local.CheckupBadgeEntity
import com.example.data.local.CheckupCategory
import com.example.data.local.CheckupChecklistEntity
import com.example.data.local.CheckupHistoryEntity
import com.example.data.local.CveEntity
import com.example.data.local.NewsArticleEntity
import com.example.data.local.SecurityCheckupCatalog
import com.example.data.local.Severity
import com.example.data.local.ThreatLensDao
import com.example.data.local.ThreatTelemetry
import com.example.data.local.VelocityPoint
import com.example.data.remote.ThreatFeedService
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

private const val TAG = "ThreatRepository"

data class SyncOutcome(
    val cvesLoaded: Int,
    val newsLoaded: Int,
    val isLive: Boolean,
    val message: String? = null
)

class ThreatRepository(
    private val dao: ThreatLensDao,
    private val feedService: ThreatFeedService
) {
    val cves: Flow<List<CveEntity>> = dao.observeAllCves()
    val news: Flow<List<NewsArticleEntity>> = dao.observeAllNews()
    val chatMessages: Flow<List<ChatMessageEntity>> = dao.observeChatMessages()
    val checkupHistory: Flow<List<CheckupHistoryEntity>> = dao.observeCheckupHistory()
    val checkupChecklist: Flow<List<CheckupChecklistEntity>> = dao.observeChecklist()
    val unlockedBadges: Flow<List<CheckupBadgeEntity>> = dao.observeUnlockedBadges()

    val telemetry: Flow<ThreatTelemetry> = combine(cves, news) { cveList, newsList ->
        computeTelemetry(cveList, newsList)
    }

    fun observeCve(id: String): Flow<CveEntity?> = dao.observeCveById(id)

    fun observeNewsArticle(id: String): Flow<NewsArticleEntity?> = dao.observeNewsById(id)

    suspend fun toggleCveTracked(id: String, tracked: Boolean) {
        dao.setCveTracked(id, tracked)
    }

    suspend fun toggleNewsBookmarked(id: String, bookmarked: Boolean) {
        dao.setNewsBookmarked(id, bookmarked)
    }

    suspend fun insertChatMessage(message: ChatMessageEntity): Long {
        return dao.insertChatMessage(message)
    }

    suspend fun updateChatMessageContent(id: Long, content: String) {
        dao.updateChatMessageContent(id, content)
    }

    suspend fun clearChat() {
        dao.clearChatMessages()
    }

    // Personal Security Checkup persistence
    suspend fun saveCheckupResult(
        overallScore: Int,
        categoryScores: Map<CheckupCategory, Int>
    ): Pair<Long, List<String>> {
        val entry = CheckupHistoryEntity(
            overallScore = overallScore,
            authScore = categoryScores[CheckupCategory.AUTH] ?: 0,
            deviceScore = categoryScores[CheckupCategory.DEVICE] ?: 0,
            networkScore = categoryScores[CheckupCategory.NETWORK] ?: 0,
            phishingScore = categoryScores[CheckupCategory.PHISHING] ?: 0,
            privacyScore = categoryScores[CheckupCategory.PRIVACY] ?: 0
        )
        val entryId = dao.insertCheckupHistory(entry)

        val defaultTasks = SecurityCheckupCatalog.defaultChecklistForWeakCategories(categoryScores)
        if (defaultTasks.isNotEmpty()) {
            dao.insertChecklistItems(defaultTasks)
        }

        val badgesToUnlock = buildList {
            add("first_checkup")
            if ((categoryScores[CheckupCategory.AUTH] ?: 0) >= 80) add("mfa_guardian")
            if ((categoryScores[CheckupCategory.DEVICE] ?: 0) >= 80) add("patch_sentinel")
            if ((categoryScores[CheckupCategory.PHISHING] ?: 0) >= 80) add("phish_shield")
            if (overallScore >= 85) add("cyber_sentinel")
        }
        dao.unlockBadges(badgesToUnlock.map { CheckupBadgeEntity(badgeId = it) })
        return entryId to badgesToUnlock
    }

    suspend fun saveCheckupAiReport(historyId: Long, report: CheckupAiReport) {
        dao.updateCheckupAiSummary(historyId, report.summary)
        val now = System.currentTimeMillis()
        val aiTasks = report.recommendations.mapIndexed { idx, rec ->
            val slug = rec.title.lowercase().replace(Regex("[^a-z0-9]+"), "_").take(28)
            CheckupChecklistEntity(
                id = "ai_${historyId}_${idx}_$slug",
                category = rec.category,
                title = rec.title,
                description = rec.action,
                isCompleted = false,
                isFromAi = true,
                createdAt = now - idx
            )
        }
        if (aiTasks.isNotEmpty()) {
            dao.insertChecklistItems(aiTasks)
        }
    }

    suspend fun toggleChecklistItem(id: String, completed: Boolean, totalCompletedAfter: Int) {
        dao.setChecklistItemCompleted(id, completed)
        if (completed && totalCompletedAfter >= 3) {
            dao.unlockBadges(listOf(CheckupBadgeEntity(badgeId = "action_taker")))
        }
    }

    suspend fun deleteChecklistItem(id: String) {
        dao.deleteChecklistItem(id)
    }

    suspend fun refreshAll(): SyncOutcome = coroutineScope {
        val trackedIds = dao.getTrackedCveIds().toSet()
        val bookmarkedIds = dao.getBookmarkedNewsIds().toSet()

        val kevDeferred = async {
            runCatching { feedService.fetchCisaKevCves(limit = 60) }
                .onFailure { Log.w(TAG, "CISA KEV sync failed: ${it.message}") }
        }
        val nvdDeferred = async {
            runCatching { feedService.fetchNvdRecentCves(limit = 30) }
                .onFailure { Log.w(TAG, "NVD sync failed: ${it.message}") }
        }
        val newsDeferred = async {
            runCatching { feedService.fetchLiveNews() }
                .onFailure { Log.w(TAG, "News RSS sync failed: ${it.message}") }
        }

        val kevResult = kevDeferred.await()
        val nvdResult = nvdDeferred.await()
        val newsResult = newsDeferred.await()

        val kevList = kevResult.getOrDefault(emptyList())
        val nvdList = nvdResult.getOrDefault(emptyList())
        val newsList = newsResult.getOrDefault(emptyList())

        // Merge CISA KEV and NVD CVEs, enriching KEV entries with NVD CVSS score when IDs overlap
        val nvdById = nvdList.associateBy { it.id }
        val mergedCves = linkedMapOf<String, CveEntity>()

        for (kev in kevList) {
            val enrichment = nvdById[kev.id]
            val merged = if (enrichment != null) {
                val score = enrichment.cvssScore
                val severity = if (kev.ransomwareUse) {
                    Severity.CRITICAL.label
                } else {
                    Severity.fromScoreOrLabel(score, enrichment.severity).label
                }
                kev.copy(
                    cvssScore = score,
                    cvssVector = enrichment.cvssVector.ifBlank { kev.cvssVector },
                    severity = severity,
                    cwes = kev.cwes.ifBlank { enrichment.cwes },
                    referenceUrls = (kev.referenceList + enrichment.referenceList).distinct().take(6).joinToString("|"),
                    source = "CISA KEV + NVD"
                )
            } else {
                kev
            }
            mergedCves[merged.id] = merged.copy(isTracked = merged.id in trackedIds)
        }
        for (nvd in nvdList) {
            if (nvd.id !in mergedCves) {
                mergedCves[nvd.id] = nvd.copy(isTracked = nvd.id in trackedIds)
            }
        }

        if (mergedCves.isNotEmpty()) {
            dao.upsertCves(mergedCves.values.toList())
        }
        if (newsList.isNotEmpty()) {
            dao.upsertNews(newsList.map { it.copy(isBookmarked = it.id in bookmarkedIds) })
        }

        val errors = listOfNotNull(
            kevResult.exceptionOrNull()?.message?.let { "KEV: $it" },
            nvdResult.exceptionOrNull()?.message?.let { "NVD: $it" },
            newsResult.exceptionOrNull()?.message?.let { "RSS: $it" }
        )

        val anySuccess = mergedCves.isNotEmpty() || newsList.isNotEmpty()
        SyncOutcome(
            cvesLoaded = mergedCves.size,
            newsLoaded = newsList.size,
            isLive = anySuccess,
            message = when {
                !anySuccess && errors.isNotEmpty() -> "Offline or feed unreachable. Showing cached data."
                errors.isNotEmpty() -> "Partial live sync (${errors.size} feed(s) unavailable)."
                else -> null
            }
        )
    }

    private fun computeTelemetry(cves: List<CveEntity>, news: List<NewsArticleEntity>): ThreatTelemetry {
        if (cves.isEmpty() && news.isEmpty()) {
            return ThreatTelemetry()
        }

        var critical = 0
        var high = 0
        var medium = 0
        var low = 0
        var kev = 0
        var tracked = 0
        var ransomware = 0

        for (item in cves) {
            when (item.severityEnum) {
                Severity.CRITICAL -> critical++
                Severity.HIGH -> high++
                Severity.MEDIUM -> medium++
                Severity.LOW -> low++
                Severity.UNKNOWN -> medium++
            }
            if (item.isKev) kev++
            if (item.isTracked) tracked++
            if (item.ransomwareUse) ransomware++
        }

        // Compute deterministic Threat Posture Index (0..100) from real loaded counts
        val rawIndex = (critical * 2.2 + ransomware * 3.5 + kev * 0.65 + high * 0.5).toInt()
        val threatIndex = rawIndex.coerceIn(18, 97)
        val postureLabel = when {
            threatIndex >= 80 -> "ELEVATED"
            threatIndex >= 55 -> "GUARDED"
            else -> "MODERATE"
        }

        // Group real CVE published dates into the most recent 10 active dates for the velocity spline
        val dateCounts = cves
            .mapNotNull { it.publishedDate.take(10).takeIf { d -> d.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) } }
            .groupingBy { it }
            .eachCount()

        val sortedDates = dateCounts.keys.sorted().takeLast(10)
        val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val outFmt = SimpleDateFormat("MMM d", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val velocityPoints = sortedDates.map { key ->
            val label = runCatching {
                val date = inFmt.parse(key)
                if (date != null) outFmt.format(date) else key.takeLast(5)
            }.getOrDefault(key.takeLast(5))
            VelocityPoint(dayLabel = label, dateKey = key, count = dateCounts[key] ?: 0)
        }

        return ThreatTelemetry(
            threatIndex = threatIndex,
            threatPostureLabel = postureLabel,
            totalCves = cves.size,
            criticalCount = critical,
            highCount = high,
            mediumCount = medium,
            lowCount = low,
            kevCount = kev,
            trackedCount = tracked,
            ransomwareLinkedCount = ransomware,
            newsCount = news.size,
            velocityPoints = if (velocityPoints.size >= 2) velocityPoints else buildFallbackEmptyBuckets()
        )
    }

    private fun buildFallbackEmptyBuckets(): List<VelocityPoint> {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        val outFmt = SimpleDateFormat("MMM d", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return (6 downTo 0).map { offset ->
            val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
            VelocityPoint(
                dayLabel = outFmt.format(c.time),
                dateKey = keyFmt.format(c.time),
                count = 0
            )
        }
    }
}
