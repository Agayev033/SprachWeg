package com.example.core

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.extras.LearnerExtrasStore
import com.example.data.extras.WidgetSnapshot

object SprachWegWidgetData {
    fun saveSnapshot(
        context: Context,
        level: String,
        streakDays: Int,
        dueCards: Int,
        wordDe: String,
        wordMeaning: String,
    ) {
        val parts = wordDe.trim().split(" ", limit = 2)
        val first = parts.firstOrNull().orEmpty().lowercase()
        val (article, noun) = if (parts.size == 2 && first in listOf("der", "die", "das")) {
            first to parts[1]
        } else {
            level to wordDe.trim()
        }
        LearnerExtrasStore.saveWidgetSnapshot(
            context = context,
            snapshot = WidgetSnapshot(
                germanWord = noun.ifBlank { "Willkommen" },
                article = article,
                meaning = wordMeaning.ifBlank { "Welcome" },
                streakDays = streakDays,
                dueCards = dueCards,
            ),
        )
    }
}

class SprachWegWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { widgetId ->
            updateWidget(context, appWidgetManager, widgetId)
        }
    }

    companion object {
        fun refreshAll(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, SprachWegWidgetProvider::class.java))
                ids.forEach { updateWidget(context, manager, it) }
            }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val snap = LearnerExtrasStore.loadWidgetSnapshot(context)
            val views = RemoteViews(context.packageName, R.layout.widget_sprachweg)

            val badgeText = snap.article.ifBlank { "DE" }.uppercase()
            val badgeColor = when (snap.article.lowercase()) {
                "der" -> Color.parseColor("#2563EB")
                "die" -> Color.parseColor("#E11D48")
                "das" -> Color.parseColor("#059669")
                else -> Color.parseColor("#334155")
            }

            views.setTextViewText(R.id.widget_article_badge, badgeText)
            views.setInt(R.id.widget_article_badge, "setBackgroundColor", badgeColor)
            views.setTextViewText(R.id.widget_word, snap.germanWord)
            views.setTextViewText(R.id.widget_meaning, snap.meaning)
            views.setTextViewText(
                R.id.widget_stats,
                "Streak: ${snap.streakDays}d  ·  ${snap.dueCards} due",
            )

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pending = PendingIntent.getActivity(
                context,
                widgetId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            manager.updateAppWidget(widgetId, views)
        }
    }
}
