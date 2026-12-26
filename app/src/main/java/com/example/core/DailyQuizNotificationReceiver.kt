package com.example.core

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.R

data class DailyNotifWord(val noun: String, val article: String, val meaning: String)

class DailyQuizNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureChannel(manager)

        val picked = intent.getStringExtra(EXTRA_PICKED)
        val correct = intent.getStringExtra(EXTRA_CORRECT)
        val noun = intent.getStringExtra(EXTRA_NOUN)
        val meaning = intent.getStringExtra(EXTRA_MEANING)

        if (!picked.isNullOrBlank() && !correct.isNullOrBlank() && !noun.isNullOrBlank()) {
            val isRight = picked.equals(correct, ignoreCase = true)
            val title = if (isRight) "Richtig! $correct $noun" else "Fast! It's $correct $noun"
            val body = if (isRight) "\"$noun\" ($meaning) is $correct. Keep going!" else "You tapped '$picked'. \"$noun\" ($meaning) takes '$correct'."
            val resultNotif = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setAutoCancel(true)
                .build()
            manager.notify(NOTIF_ID, resultNotif)
            return
        }

        postQuizNotification(context)
    }

    companion object {
        const val CHANNEL_ID = "sprachweg_daily_quiz"
        private const val NOTIF_ID = 4108
        private const val EXTRA_PICKED = "extra_picked"
        private const val EXTRA_CORRECT = "extra_correct"
        private const val EXTRA_NOUN = "extra_noun"
        private const val EXTRA_MEANING = "extra_meaning"

        private val quizWords = listOf(
            DailyNotifWord("Bahnhof", "der", "train station"),
            DailyNotifWord("Wohnung", "die", "apartment"),
            DailyNotifWord("Krankenhaus", "das", "hospital"),
            DailyNotifWord("Termin", "der", "appointment"),
            DailyNotifWord("Zeitung", "die", "newspaper"),
            DailyNotifWord("Fahrrad", "das", "bicycle"),
            DailyNotifWord("Schlüssel", "der", "key"),
            DailyNotifWord("Entscheidung", "die", "decision"),
        )

        private fun ensureChannel(manager: NotificationManager) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Daily der/die/das Quiz",
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply { description = "Interactive German article quiz in the notification shade" }
                manager.createNotificationChannel(channel)
            }
        }

        fun postQuizNotification(context: Context) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            ensureChannel(manager)
            val word = quizWords[(System.currentTimeMillis() / 1000L).toInt().mod(quizWords.size)]

            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Quick German Quiz: ___ ${word.noun}")
                .setContentText("Meaning: ${word.meaning} · Tap der, die, or das")
                .setAutoCancel(true)

            listOf("der", "die", "das").forEachIndexed { idx, opt ->
                val actionIntent = Intent(context, DailyQuizNotificationReceiver::class.java).apply {
                    putExtra(EXTRA_PICKED, opt)
                    putExtra(EXTRA_CORRECT, word.article)
                    putExtra(EXTRA_NOUN, word.noun)
                    putExtra(EXTRA_MEANING, word.meaning)
                }
                val pi = PendingIntent.getBroadcast(
                    context,
                    4200 + idx,
                    actionIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                builder.addAction(0, opt, pi)
            }

            manager.notify(NOTIF_ID, builder.build())
        }
    }
}
