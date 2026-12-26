package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VocabDao {
    @Query("SELECT * FROM vocab_entries ORDER BY cefrLevel ASC, german ASC")
    fun observeAll(): Flow<List<VocabEntry>>

    @Query("SELECT * FROM vocab_entries WHERE isFavorite = 1 ORDER BY german ASC")
    fun observeFavorites(): Flow<List<VocabEntry>>

    @Query("SELECT * FROM vocab_entries WHERE cefrLevel = :level ORDER BY german ASC")
    fun observeByLevel(level: String): Flow<List<VocabEntry>>

    @Query("SELECT * FROM vocab_entries WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<String>): List<VocabEntry>

    @Query("SELECT * FROM vocab_entries WHERE LOWER(german) = LOWER(:word) LIMIT 1")
    suspend fun findByGerman(word: String): VocabEntry?

    @Query("SELECT * FROM vocab_entries")
    suspend fun getAllOnce(): List<VocabEntry>

    @Query("SELECT COUNT(*) FROM vocab_entries")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(items: List<VocabEntry>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<VocabEntry>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: VocabEntry)

    @Query("UPDATE vocab_entries SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    @Query("UPDATE vocab_entries SET personalNote = :note WHERE id = :id")
    suspend fun setNote(id: String, note: String)

    @Query("UPDATE vocab_entries SET listName = :listName WHERE id = :id")
    suspend fun assignList(id: String, listName: String)

    @Query("SELECT * FROM user_vocab_lists ORDER BY name ASC")
    fun observeLists(): Flow<List<UserVocabListEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertList(list: UserVocabListEntity)

    @Query("DELETE FROM user_vocab_lists WHERE id = :id")
    suspend fun deleteList(id: Long)
}

@Dao
interface LessonDao {
    @Query("SELECT * FROM lessons ORDER BY unitIndex ASC, lessonIndex ASC")
    fun observeAll(): Flow<List<LessonEntity>>

    @Query("SELECT * FROM lessons WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<LessonEntity?>

    @Query("SELECT COUNT(*) FROM lessons")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM lessons WHERE isCompleted = 1")
    fun observeCompletedCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(items: List<LessonEntity>)

    @Query("SELECT * FROM lessons")
    suspend fun getAllNow(): List<LessonEntity>

    @androidx.room.Update
    suspend fun updateAll(items: List<LessonEntity>)

    @Query("UPDATE lessons SET isCompleted = :completed, bestScore = CASE WHEN :score > bestScore THEN :score ELSE bestScore END, lastStep = :lastStep, completedAt = :completedAt WHERE id = :id")
    suspend fun updateProgress(id: String, completed: Boolean, score: Int, lastStep: Int, completedAt: Long)

    @Query("UPDATE lessons SET lastStep = :lastStep WHERE id = :id")
    suspend fun saveStep(id: String, lastStep: Int)

    @Query("UPDATE lessons SET isCompleted = 0, bestScore = 0, lastStep = 0, completedAt = 0")
    suspend fun resetAllProgress()

    @Query("DELETE FROM lessons WHERE id LIKE :prefix || '%'")
    suspend fun deleteByPrefix(prefix: String)

    @Query("SELECT * FROM lessons")
    suspend fun getAllOnce(): List<LessonEntity>
}

@Dao
interface GrammarDao {
    @Query("SELECT * FROM grammar_topics ORDER BY cefrLevel ASC, id ASC")
    fun observeAll(): Flow<List<GrammarTopicEntity>>

    @Query("SELECT COUNT(*) FROM grammar_topics")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(items: List<GrammarTopicEntity>)

    @Query("UPDATE grammar_topics SET isBookmarked = :bookmarked WHERE id = :id")
    suspend fun setBookmarked(id: String, bookmarked: Boolean)
}

@Dao
interface FlashcardDao {
    @Query("SELECT * FROM flashcards ORDER BY nextReviewAt ASC")
    fun observeAll(): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards WHERE nextReviewAt <= :now ORDER BY nextReviewAt ASC")
    fun observeDue(now: Long): Flow<List<FlashcardEntity>>

    @Query("SELECT COUNT(*) FROM flashcards WHERE nextReviewAt <= :now")
    fun observeDueCount(now: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM flashcards")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(items: List<FlashcardEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(card: FlashcardEntity)

    @Update
    suspend fun update(card: FlashcardEntity)

    @Insert
    suspend fun insertLog(log: ReviewLogEntity)

    @Query("SELECT * FROM review_logs ORDER BY timestamp DESC LIMIT 200")
    fun observeRecentLogs(): Flow<List<ReviewLogEntity>>

    @Query("SELECT * FROM flashcards")
    suspend fun getAllOnce(): List<FlashcardEntity>

    @Query("DELETE FROM flashcards WHERE id LIKE :prefix || '%'")
    suspend fun deleteByPrefix(prefix: String)
}

@Dao
interface DwDao {
    @Query("SELECT * FROM dw_resources ORDER BY cefrLevel ASC, courseTitle ASC, id ASC")
    fun observeAll(): Flow<List<DwResourceEntity>>

    @Query("SELECT COUNT(*) FROM dw_resources")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(items: List<DwResourceEntity>)

    @Query("UPDATE dw_resources SET isBookmarked = :bookmarked WHERE id = :id")
    suspend fun setBookmarked(id: String, bookmarked: Boolean)

    @Query("UPDATE dw_resources SET isCompleted = :completed WHERE id = :id")
    suspend fun setCompleted(id: String, completed: Boolean)
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM download_items ORDER BY category ASC, title ASC")
    fun observeAll(): Flow<List<DownloadItemEntity>>

    @Query("SELECT * FROM download_items")
    suspend fun getAllOnce(): List<DownloadItemEntity>

    @Query("SELECT * FROM download_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DownloadItemEntity?

    @Query("SELECT COUNT(*) FROM download_items")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(items: List<DownloadItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: DownloadItemEntity)

    @Query("UPDATE download_items SET status = :status, downloadedBytes = :downloaded, totalBytes = :total, localPath = :localPath, errorMessage = :error, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateState(
        id: String,
        status: String,
        downloaded: Long,
        total: Long,
        localPath: String,
        error: String,
        updatedAt: Long,
    )

    @Query("DELETE FROM download_items WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface MediaContentDao {
    @Query("SELECT * FROM listening_reading_items ORDER BY cefrLevel ASC, id ASC")
    fun observeAll(): Flow<List<ListeningReadingEntity>>

    @Query("SELECT COUNT(*) FROM listening_reading_items")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(items: List<ListeningReadingEntity>)

    @Query("UPDATE listening_reading_items SET isCompleted = 1, bestScore = CASE WHEN :score > bestScore THEN :score ELSE bestScore END WHERE id = :id")
    suspend fun markCompleted(id: String, score: Int)
}

@Dao
interface PracticeRecordsDao {
    @Query("SELECT * FROM exam_attempts ORDER BY timestamp DESC")
    fun observeExamAttempts(): Flow<List<ExamAttemptEntity>>

    @Insert
    suspend fun insertExamAttempt(attempt: ExamAttemptEntity)

    @Query("SELECT * FROM writing_submissions ORDER BY timestamp DESC")
    fun observeWritingSubmissions(): Flow<List<WritingSubmissionEntity>>

    @Insert
    suspend fun insertWritingSubmission(submission: WritingSubmissionEntity)

    @Query("SELECT * FROM ai_messages WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    fun observeMessages(sessionId: String): Flow<List<AiMessageEntity>>

    @Insert
    suspend fun insertMessage(msg: AiMessageEntity)

    @Query("DELETE FROM ai_messages WHERE sessionId = :sessionId")
    suspend fun clearSession(sessionId: String)

    @Query("DELETE FROM ai_messages")
    suspend fun clearAllMessages()

    @Query("DELETE FROM exam_attempts")
    suspend fun clearAllExams()

    @Query("DELETE FROM writing_submissions")
    suspend fun clearAllWriting()
}

@Dao
interface ProgressDao {
    @Query("SELECT * FROM daily_activity ORDER BY dateIso DESC LIMIT 30")
    fun observeRecentActivity(): Flow<List<DailyActivityEntity>>

    @Query("SELECT * FROM daily_activity WHERE dateIso = :dateIso LIMIT 1")
    suspend fun getActivityForDate(dateIso: String): DailyActivityEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertActivity(activity: DailyActivityEntity)

    @Query("SELECT * FROM achievements ORDER BY isUnlocked DESC, id ASC")
    fun observeAchievements(): Flow<List<AchievementEntity>>

    @Query("SELECT COUNT(*) FROM achievements")
    suspend fun achievementCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAchievementsIgnore(items: List<AchievementEntity>)

    @Query("UPDATE achievements SET currentValue = :current, isUnlocked = :unlocked, unlockedAt = :unlockedAt WHERE id = :id")
    suspend fun updateAchievement(id: String, current: Int, unlocked: Boolean, unlockedAt: Long)

    @Query("SELECT * FROM research_items ORDER BY retrievedDate DESC")
    fun observeResearchItems(): Flow<List<ResearchItemEntity>>

    @Query("SELECT COUNT(*) FROM research_items")
    suspend fun researchCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertResearchIgnore(items: List<ResearchItemEntity>)

    @Query("DELETE FROM daily_activity")
    suspend fun clearActivity()
}
