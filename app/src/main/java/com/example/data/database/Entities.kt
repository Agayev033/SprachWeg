package com.example.data.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "vocab_entries",
    indices = [Index("cefrLevel"), Index("category"), Index("german")]
)
data class VocabEntry(
    @PrimaryKey val id: String,
    val german: String,
    val article: String = "", // "der", "die", "das", or ""
    val gender: String = "", // "m", "f", "n", or ""
    val plural: String = "",
    val wordClass: String, // "noun", "verb", "adj", "phrase", "prep", "letter"
    val verbForms: String = "", // e.g., "gehen • geht • ging • ist gegangen"
    val ipa: String,
    val cefrLevel: String,
    val category: String,
    val meaningEn: String,
    val meaningAz: String,
    val meaningTr: String,
    val exampleDe: String,
    val exampleEn: String,
    val exampleAz: String,
    val exampleTr: String,
    val compoundNote: String = "",
    val commonMistake: String = "",
    val relatedWords: String = "",
    val isFavorite: Boolean = false,
    val personalNote: String = "",
    val difficulty: Int = 1,
    val listName: String = "",
)

@Entity(
    tableName = "lessons",
    indices = [Index("cefrLevel"), Index("unitIndex")]
)
data class LessonEntity(
    @PrimaryKey val id: String,
    val cefrLevel: String,
    val unitIndex: Int,
    val unitTitleEn: String,
    val unitTitleAz: String,
    val unitTitleTr: String,
    val unitTitleDe: String,
    val lessonIndex: Int,
    val titleDe: String,
    val titleEn: String,
    val titleAz: String,
    val titleTr: String,
    val objectivesEn: String,
    val objectivesAz: String,
    val objectivesTr: String,
    val introEn: String,
    val introAz: String,
    val introTr: String,
    val grammarTipEn: String,
    val grammarTipAz: String,
    val grammarTipTr: String,
    val audioScriptDe: String,
    val speakingPromptDe: String,
    val vocabIdsCsv: String,
    val quizQuestion: String,
    val quizOptionsCsv: String,
    val quizCorrectIndex: Int,
    val fillBlankPromptDe: String,
    val fillBlankAnswer: String,
    val revisionHintEn: String,
    val revisionHintAz: String,
    val revisionHintTr: String,
    val isCompleted: Boolean = false,
    val bestScore: Int = 0,
    val lastStep: Int = 0,
    val completedAt: Long = 0L,
)

@Entity(
    tableName = "grammar_topics",
    indices = [Index("cefrLevel"), Index("category")]
)
data class GrammarTopicEntity(
    @PrimaryKey val id: String,
    val cefrLevel: String,
    val category: String,
    val titleDe: String,
    val titleEn: String,
    val titleAz: String,
    val titleTr: String,
    val summaryEn: String,
    val summaryAz: String,
    val summaryTr: String,
    val rulesEn: String,
    val rulesAz: String,
    val rulesTr: String,
    val examplesFormatted: String, // pipe-separated "DE || EN || AZ || TR" per line
    val conjugationTitle: String = "",
    val conjugationRows: String = "", // lines of "pronoun|present|past|perfect"
    val isBookmarked: Boolean = false,
)

@Entity(
    tableName = "flashcards",
    indices = [Index("nextReviewAt"), Index("cefrLevel"), Index("vocabId")]
)
data class FlashcardEntity(
    @PrimaryKey val id: String,
    val vocabId: String,
    val cefrLevel: String,
    val cardType: String, // "de_to_support", "reverse", "article", "cloze", "verb", "audio"
    val frontText: String,
    val promptHint: String,
    val backEn: String,
    val backAz: String,
    val backTr: String,
    val article: String = "",
    val ipa: String = "",
    val exampleDe: String = "",
    val exampleEn: String = "",
    val exampleAz: String = "",
    val exampleTr: String = "",
    val easeFactor: Double = 2.5,
    val intervalDays: Int = 0,
    val repetitions: Int = 0,
    val lapses: Int = 0,
    val nextReviewAt: Long = 0L,
    val lastRating: String = "",
)

@Entity(tableName = "review_logs")
data class ReviewLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val flashcardId: String,
    val rating: String,
    val timestamp: Long,
)

@Entity(
    tableName = "dw_resources",
    indices = [Index("courseKey"), Index("cefrLevel")]
)
data class DwResourceEntity(
    @PrimaryKey val id: String,
    val courseKey: String,
    val courseTitle: String,
    val title: String,
    val cefrLevel: String,
    val category: String,
    val descriptionEn: String,
    val descriptionAz: String,
    val descriptionTr: String,
    val officialUrl: String,
    val mediaType: String, // "video_course", "audio_news", "vocabulary", "reading"
    val hasSubtitles: Boolean,
    val licenseStatus: String,
    val isOfflinePermitted: Boolean,
    val isBookmarked: Boolean = false,
    val isCompleted: Boolean = false,
    val verifiedDate: String,
)

@Entity(
    tableName = "download_items",
    indices = [Index("category"), Index("status")]
)
data class DownloadItemEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subtitle: String,
    val category: String, // "course_pack", "audio_pack", "gguf_model", "local_import"
    val cefrLevel: String = "",
    val remoteUrl: String,
    val localPath: String = "",
    val totalBytes: Long = 0L,
    val downloadedBytes: Long = 0L,
    val status: String = "available", // available, queued, downloading, paused, completed, failed
    val mimeType: String = "application/octet-stream",
    val integrityNote: String = "",
    val ramHint: String = "",
    val errorMessage: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "listening_reading_items", indices = [Index("kind"), Index("cefrLevel")])
data class ListeningReadingEntity(
    @PrimaryKey val id: String,
    val kind: String, // "listening" or "reading"
    val cefrLevel: String,
    val titleDe: String,
    val titleEn: String,
    val titleAz: String,
    val titleTr: String,
    val transcriptDe: String,
    val translationEn: String,
    val translationAz: String,
    val translationTr: String,
    val question: String,
    val optionsCsv: String,
    val correctIndex: Int,
    val dictationSentence: String,
    val isCompleted: Boolean = false,
    val bestScore: Int = 0,
)

@Entity(tableName = "exam_attempts")
data class ExamAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val board: String, // "Goethe", "TELC", "ÖSD"
    val cefrLevel: String,
    val skill: String, // "Lesen", "Hören", "Schreiben", "Sprechen"
    val score: Int,
    val totalQuestions: Int,
    val durationSeconds: Int,
    val timestamp: Long,
)

@Entity(tableName = "writing_submissions")
data class WritingSubmissionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cefrLevel: String,
    val taskType: String,
    val promptDe: String,
    val userText: String,
    val feedbackText: String,
    val providerUsed: String,
    val score: Int,
    val timestamp: Long,
)

@Entity(tableName = "ai_messages", indices = [Index("sessionId")])
data class AiMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val role: String, // "user" or "assistant"
    val text: String,
    val correctionNote: String = "",
    val providerUsed: String = "",
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "daily_activity")
data class DailyActivityEntity(
    @PrimaryKey val dateIso: String,
    val minutesStudied: Int = 0,
    val wordsLearned: Int = 0,
    val cardsReviewed: Int = 0,
    val lessonsCompleted: Int = 0,
    val writingCount: Int = 0,
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val titleEn: String,
    val titleAz: String,
    val titleTr: String,
    val descriptionEn: String,
    val descriptionAz: String,
    val descriptionTr: String,
    val iconKey: String,
    val targetValue: Int,
    val currentValue: Int = 0,
    val isUnlocked: Boolean = false,
    val unlockedAt: Long = 0L,
)

@Entity(tableName = "research_items")
data class ResearchItemEntity(
    @PrimaryKey val id: String,
    val sourceName: String,
    val sourceUrl: String,
    val cefrLevel: String,
    val topic: String,
    val contentType: String,
    val summaryEn: String,
    val summaryAz: String,
    val summaryTr: String,
    val verificationStatus: String,
    val licenseNote: String,
    val retrievedDate: String,
)

@Entity(tableName = "user_vocab_lists")
data class UserVocabListEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)
