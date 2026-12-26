package com.example.core

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.example.data.books.BookReadingStats
import com.example.data.books.ReadingListStatus
import com.example.data.database.DailyActivityEntity
import com.example.data.database.ExamAttemptEntity
import com.example.data.database.FlashcardEntity
import com.example.data.database.LessonEntity
import com.example.data.preferences.UserSettings
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ProgressReportGenerator {

    fun writeWeeklyPdfReport(
        context: Context,
        targetUri: Uri,
        settings: UserSettings,
        lessons: List<LessonEntity>,
        flashcards: List<FlashcardEntity>,
        examAttempts: List<ExamAttemptEntity>,
        activity: List<DailyActivityEntity>,
        streakDays: Int,
        bookStats: List<Pair<String, BookReadingStats>>,
    ): Result<Unit> = runCatching {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 portrait
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 26, 44)
            textSize = 24f
            isFakeBoldText = true
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(90, 99, 120)
            textSize = 12f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(29, 78, 216)
            textSize = 14f
            isFakeBoldText = true
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 35, 48)
            textSize = 11.5f
        }
        val linePaint = Paint().apply {
            color = Color.rgb(215, 222, 235)
            strokeWidth = 1f
        }
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(29, 78, 216)
        }
        val barBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(230, 236, 248)
        }

        val todayLabel = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date())
        var y = 60f

        canvas.drawText("SprachWeg — Weekly German Progress Report", 42f, y, titlePaint)
        y += 20f
        canvas.drawText("Generated $todayLabel  ·  Current Level: ${settings.currentLevel.code}  ·  Streak: $streakDays days", 42f, y, subtitlePaint)
        y += 18f
        canvas.drawLine(42f, y, 553f, y, linePaint)
        y += 28f

        val completedLessons = lessons.count { it.isCompleted }
        val masteredCards = flashcards.count { it.repetitions >= 2 }
        val recent7 = activity.sortedByDescending { it.dateIso }.take(7).reversed()
        val weekMinutes = recent7.sumOf { it.minutesStudied }
        val booksFinished = bookStats.count { it.second.status == ReadingListStatus.FINISHED }
        val booksReading = bookStats.count { it.second.status == ReadingListStatus.READING }

        canvas.drawText("Summary Snapshot", 42f, y, sectionPaint)
        y += 22f
        listOf(
            "Minutes studied (last 7 days): $weekMinutes min  (daily goal: ${settings.dailyGoalMinutes} min)",
            "Lessons completed: $completedLessons / ${lessons.size}",
            "Flashcards mastered (SM-2 reps ≥ 2): $masteredCards / ${flashcards.size}",
            "Exams & tests taken: ${examAttempts.size}",
            "Books finished: $booksFinished  ·  Currently reading: $booksReading",
        ).forEach { line ->
            canvas.drawText("•  $line", 48f, y, bodyPaint)
            y += 19f
        }

        y += 16f
        canvas.drawText("Last 7 Days — Minutes Studied", 42f, y, sectionPaint)
        y += 22f
        val maxMin = maxOf(settings.dailyGoalMinutes, recent7.maxOfOrNull { it.minutesStudied } ?: 10).coerceAtLeast(1)
        val chartBaseY = y + 95f
        val slotW = 66f
        if (recent7.isEmpty()) {
            canvas.drawText("No study activity logged yet this week.", 48f, y + 20f, subtitlePaint)
        } else {
            recent7.forEachIndexed { idx, day ->
                val bx = 48f + idx * slotW
                val h = ((day.minutesStudied.toFloat() / maxMin) * 80f).coerceIn(4f, 80f)
                canvas.drawRect(bx, chartBaseY - 80f, bx + 42f, chartBaseY, barBgPaint)
                canvas.drawRect(bx, chartBaseY - h, bx + 42f, chartBaseY, barPaint)
                canvas.drawText("${day.minutesStudied}m", bx + 6f, chartBaseY - h - 5f, subtitlePaint)
                canvas.drawText(day.dateIso.takeLast(5), bx + 4f, chartBaseY + 14f, subtitlePaint)
            }
        }
        y = chartBaseY + 38f

        canvas.drawText("Recent Exam & Test Scores", 42f, y, sectionPaint)
        y += 22f
        if (examAttempts.isEmpty()) {
            canvas.drawText("No exam attempts recorded yet.", 48f, y, subtitlePaint)
            y += 20f
        } else {
            examAttempts.sortedByDescending { it.timestamp }.take(6).forEach { ex ->
                val pct = if (ex.totalQuestions > 0) (ex.score * 100 / ex.totalQuestions) else 0
                canvas.drawText("•  ${ex.cefrLevel} · ${ex.board} (${ex.skill}) — ${ex.score}/${ex.totalQuestions} ($pct%)", 48f, y, bodyPaint)
                y += 18f
            }
        }

        y += 14f
        canvas.drawText("Books & Reading Speed", 42f, y, sectionPaint)
        y += 22f
        val activeBooks = bookStats.filter { it.second.pagesRead > 0 || it.second.status != ReadingListStatus.NONE }.take(6)
        if (activeBooks.isEmpty()) {
            canvas.drawText("Open the Book Library to start tracking pages, highlights & WPM.", 48f, y, subtitlePaint)
        } else {
            activeBooks.forEach { (title, st) ->
                val wpmTxt = if (st.wpm > 0) " · ~${st.wpm} WPM" else ""
                canvas.drawText("•  ${title.take(40)} — ${st.status.label} (${st.pagesRead}p read$wpmTxt)", 48f, y, bodyPaint)
                y += 18f
            }
        }

        canvas.drawLine(42f, 792f, 553f, 792f, linePaint)
        canvas.drawText("SprachWeg · Offline-First German Learning Companion", 42f, 810f, subtitlePaint)

        doc.finishPage(page)
        context.contentResolver.openOutputStream(targetUri)?.use { out: OutputStream ->
            doc.writeTo(out)
        } ?: error("Could not open target PDF file.")
        doc.close()
    }
}
