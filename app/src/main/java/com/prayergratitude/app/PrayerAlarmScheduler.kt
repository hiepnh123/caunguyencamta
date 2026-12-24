package com.prayergratitude.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import org.json.JSONArray
import java.util.Calendar

object PrayerAlarmScheduler {
    const val PREFS_NAME = "prayer_gratitude_prefs"
    const val KEY_SLOTS_JSON = "slots_json"
    const val KEY_AUDIO_URI = "audio_uri"
    const val KEY_GROUP_AUDIO_URI = "group_audio_uri"
    const val KEY_PRAYER_MODE = "prayer_mode" // "private" or "group"

    const val DEFAULT_SLOTS_JSON = """[
        {"id":"s1","label":"Buổi sáng","time":"10:00","enabled":true},
        {"id":"s2","label":"Buổi chiều","time":"14:30","enabled":true},
        {"id":"s3","label":"Buổi tối","time":"22:30","enabled":true}
    ]"""

    fun rescheduleAll(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_SLOTS_JSON, DEFAULT_SLOTS_JSON) ?: DEFAULT_SLOTS_JSON
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.optString("id", "s$i")
                val label = obj.optString("label", "Cầu nguyện")
                val time = obj.optString("time", "10:00")
                val enabled = obj.optBoolean("enabled", true)

                val requestCode = id.hashCode()
                val intent = Intent(context, AlarmReceiver::class.java).apply {
                    putExtra("slot_id", id)
                    putExtra("slot_label", label)
                    putExtra("slot_time", time)
                }
                val pi = PendingIntent.getBroadcast(
                    context,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                if (!enabled) {
                    alarmManager.cancel(pi)
                    continue
                }

                val parts = time.split(":")
                if (parts.size != 2) continue
                val hour = parts[0].toIntOrNull() ?: continue
                val minute = parts[1].toIntOrNull() ?: continue

                val cal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    if (timeInMillis <= System.currentTimeMillis()) {
                        add(Calendar.DAY_OF_YEAR, 1)
                    }
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
                } else {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
                }
            }
        } catch (_: Exception) {
        }
    }
}
