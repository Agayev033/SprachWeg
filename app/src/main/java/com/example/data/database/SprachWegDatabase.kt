package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        VocabEntry::class,
        LessonEntity::class,
        GrammarTopicEntity::class,
        FlashcardEntity::class,
        ReviewLogEntity::class,
        DwResourceEntity::class,
        DownloadItemEntity::class,
        ListeningReadingEntity::class,
        ExamAttemptEntity::class,
        WritingSubmissionEntity::class,
        AiMessageEntity::class,
        DailyActivityEntity::class,
        AchievementEntity::class,
        ResearchItemEntity::class,
        UserVocabListEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class SprachWegDatabase : RoomDatabase() {
    abstract fun vocabDao(): VocabDao
    abstract fun lessonDao(): LessonDao
    abstract fun grammarDao(): GrammarDao
    abstract fun flashcardDao(): FlashcardDao
    abstract fun dwDao(): DwDao
    abstract fun downloadDao(): DownloadDao
    abstract fun mediaContentDao(): MediaContentDao
    abstract fun practiceRecordsDao(): PracticeRecordsDao
    abstract fun progressDao(): ProgressDao

    companion object {
        @Volatile
        private var instance: SprachWegDatabase? = null

        fun getInstance(context: Context): SprachWegDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SprachWegDatabase::class.java,
                    "sprachweg.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = false)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
