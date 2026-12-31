package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ThreatLensDao {
    // CVEs
    @Query("SELECT * FROM cves ORDER BY isKev DESC, publishedDate DESC, COALESCE(cvssScore, 0) DESC")
    fun observeAllCves(): Flow<List<CveEntity>>

    @Query("SELECT id FROM cves WHERE isTracked = 1")
    suspend fun getTrackedCveIds(): List<String>

    @Query("SELECT * FROM cves WHERE id = :id LIMIT 1")
    fun observeCveById(id: String): Flow<CveEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCves(items: List<CveEntity>)

    @Query("UPDATE cves SET isTracked = :tracked WHERE id = :id")
    suspend fun setCveTracked(id: String, tracked: Boolean)

    // News
    @Query("SELECT * FROM news_articles ORDER BY publishedAtMillis DESC")
    fun observeAllNews(): Flow<List<NewsArticleEntity>>

    @Query("SELECT id FROM news_articles WHERE isBookmarked = 1")
    suspend fun getBookmarkedNewsIds(): List<String>

    @Query("SELECT * FROM news_articles WHERE id = :id LIMIT 1")
    fun observeNewsById(id: String): Flow<NewsArticleEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNews(items: List<NewsArticleEntity>)

    @Query("UPDATE news_articles SET isBookmarked = :bookmarked WHERE id = :id")
    suspend fun setNewsBookmarked(id: String, bookmarked: Boolean)

    // Chat History
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC, id ASC")
    fun observeChatMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: ChatMessageEntity): Long

    @Query("UPDATE chat_messages SET content = :content WHERE id = :id")
    suspend fun updateChatMessageContent(id: Long, content: String)

    @Query("DELETE FROM chat_messages")
    suspend fun clearChatMessages()

    // Personal Security Checkup
    @Query("SELECT * FROM checkup_history ORDER BY timestampMillis DESC")
    fun observeCheckupHistory(): Flow<List<CheckupHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCheckupHistory(entry: CheckupHistoryEntity): Long

    @Query("UPDATE checkup_history SET aiSummary = :summary WHERE id = :id")
    suspend fun updateCheckupAiSummary(id: Long, summary: String)

    @Query("SELECT * FROM checkup_checklist ORDER BY isCompleted ASC, createdAt DESC")
    fun observeChecklist(): Flow<List<CheckupChecklistEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertChecklistItems(items: List<CheckupChecklistEntity>)

    @Query("UPDATE checkup_checklist SET isCompleted = :completed WHERE id = :id")
    suspend fun setChecklistItemCompleted(id: String, completed: Boolean)

    @Query("DELETE FROM checkup_checklist WHERE id = :id")
    suspend fun deleteChecklistItem(id: String)

    @Query("SELECT * FROM checkup_badges ORDER BY unlockedAtMillis DESC")
    fun observeUnlockedBadges(): Flow<List<CheckupBadgeEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun unlockBadges(badges: List<CheckupBadgeEntity>)
}
