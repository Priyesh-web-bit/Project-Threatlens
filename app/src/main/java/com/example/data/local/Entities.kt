package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class Severity(val label: String, val priority: Int) {
    CRITICAL("CRITICAL", 4),
    HIGH("HIGH", 3),
    MEDIUM("MEDIUM", 2),
    LOW("LOW", 1),
    UNKNOWN("INFO", 0);

    companion object {
        fun fromScoreOrLabel(score: Double?, label: String?): Severity {
            val normalized = label?.uppercase()?.trim().orEmpty()
            return when {
                normalized == "CRITICAL" -> CRITICAL
                normalized == "HIGH" -> HIGH
                normalized == "MEDIUM" -> MEDIUM
                normalized == "LOW" -> LOW
                score != null && score >= 9.0 -> CRITICAL
                score != null && score >= 7.0 -> HIGH
                score != null && score >= 4.0 -> MEDIUM
                score != null && score > 0.0 -> LOW
                else -> UNKNOWN
            }
        }
    }
}

@Entity(tableName = "cves")
data class CveEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val vendor: String,
    val product: String,
    val severity: String,
    val cvssScore: Double?,
    val cvssVector: String,
    val isKev: Boolean,
    val ransomwareUse: Boolean,
    val publishedDate: String,
    val dueDate: String,
    val requiredAction: String,
    val cwes: String,
    val referenceUrls: String,
    val source: String,
    val isTracked: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val severityEnum: Severity
        get() = Severity.fromScoreOrLabel(cvssScore, severity)

    val referenceList: List<String>
        get() = referenceUrls.split("|").map { it.trim() }.filter { it.startsWith("http") }

    val cweList: List<String>
        get() = cwes.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}

@Entity(tableName = "news_articles")
data class NewsArticleEntity(
    @PrimaryKey val id: String,
    val title: String,
    val summary: String,
    val sourceName: String,
    val category: String,
    val region: String = "GLOBAL", // "INDIA" or "GLOBAL"
    val articleUrl: String,
    val publishedAtMillis: Long,
    val publishedDisplay: String,
    val isBookmarked: Boolean = false,
    val fetchedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val role: String, // "user" or "assistant"
    val content: String,
    val contextLabel: String? = null,
    val isSamplePreview: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

data class VelocityPoint(
    val dayLabel: String,
    val dateKey: String,
    val count: Int
)

data class ThreatTelemetry(
    val threatIndex: Int = 0,
    val threatPostureLabel: String = "MONITORING",
    val totalCves: Int = 0,
    val criticalCount: Int = 0,
    val highCount: Int = 0,
    val mediumCount: Int = 0,
    val lowCount: Int = 0,
    val kevCount: Int = 0,
    val trackedCount: Int = 0,
    val ransomwareLinkedCount: Int = 0,
    val newsCount: Int = 0,
    val velocityPoints: List<VelocityPoint> = emptyList()
)
