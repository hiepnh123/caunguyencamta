package com.prayergratitude.app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val label = intent.getStringExtra("slot_label") ?: "Giờ cầu nguyện"
        val time = intent.getStringExtra("slot_time") ?: ""

        showNotificationAndLaunch(context, "Đến giờ cầu nguyện ($time)", label)
        playSelectedAudio(context)

        // Schedule next day's alarms
        PrayerAlarmScheduler.rescheduleAll(context)
    }

    private fun showNotificationAndLaunch(context: Context, title: String, text: String) {
        val channelId = "prayer_reminder_channel"
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Nhắc nhở cầu nguyện",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(channel)
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("open_player", true)
        }
        val pi = PendingIntent.getActivity(
            context,
            1001,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .setFullScreenIntent(pi, true)
            .build()

        nm.notify(System.currentTimeMillis().toInt(), notification)

        try {
            context.startActivity(openIntent)
        } catch (_: Exception) {
        }
    }

    private fun playSelectedAudio(context: Context) {
        val prefs = context.getSharedPreferences(PrayerAlarmScheduler.PREFS_NAME, Context.MODE_PRIVATE)
        val uriStr = prefs.getString(PrayerAlarmScheduler.KEY_AUDIO_URI, null) ?: return
        val mode = prefs.getString(PrayerAlarmScheduler.KEY_PRAYER_MODE, "private")
        val groupUriStr = prefs.getString(PrayerAlarmScheduler.KEY_GROUP_AUDIO_URI, null)

        playUri(context, uriStr) {
            if (mode == "group" && !groupUriStr.isNullOrEmpty()) {
                playUri(context, groupUriStr, null)
            }
        }
    }

    private fun playUri(context: Context, uriStr: String, onComplete: (() -> Unit)?) {
        try {
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context, Uri.parse(uriStr))
                setOnCompletionListener {
                    it.release()
                    onComplete?.invoke()
                }
                setOnErrorListener { mp, _, _ ->
                    mp.release()
                    true
                }
                prepareAsync()
                setOnPreparedListener { it.start() }
            }
        } catch (_: Exception) {
        }
    }
}
