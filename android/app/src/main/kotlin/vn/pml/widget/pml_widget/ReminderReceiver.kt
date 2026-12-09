package vn.pml.widget.pml_widget

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class ReminderReceiver : BroadcastReceiver() {

    companion object {
        private const val CHANNEL_ID = "pml_calendar_reminders"

        fun syncRemindersFromJson(context: Context, notesJson: String) {
            val prefs = context.getSharedPreferences("HomeWidgetPreferences", Context.MODE_PRIVATE)
            prefs.edit().putString("saved_notes_json", notesJson).apply()

            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val nowMs = System.currentTimeMillis()

            try {
                val arr = JSONArray(notesJson)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    if (!obj.optBoolean("reminderEnabled", false)) continue
                    val idStr = obj.optString("id", i.toString())
                    val reqCode = idStr.hashCode()
                    val dateKey = obj.optString("dateKey", "")
                    val hour = obj.optInt("reminderHour", 7)
                    val minute = obj.optInt("reminderMinute", 30)
                    val title = obj.optString("title", "Nhắc lịch Việt")
                    val detail = obj.optString("detail", "")

                    val parsed = sdf.parse(dateKey) ?: continue
                    val cal = Calendar.getInstance().apply {
                        time = parsed
                        set(Calendar.HOUR_OF_DAY, hour)
                        set(Calendar.MINUTE, minute)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    if (cal.timeInMillis <= nowMs) continue

                    val intent = Intent(context, ReminderReceiver::class.java).apply {
                        putExtra("title", title)
                        putExtra("detail", detail)
                        putExtra("notiId", reqCode)
                    }
                    val pi = PendingIntent.getBroadcast(
                        context,
                        reqCode,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    am.set(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
                }
            } catch (_: Exception) {
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: "Nhắc lịch Việt"
        val detail = intent.getStringExtra("detail") ?: ""
        val notiId = intent.getIntExtra("notiId", 5001)

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "Nhắc lịch & Ghi chú",
                NotificationManager.IMPORTANCE_HIGH
            )
            nm.createNotificationChannel(ch)
        }

        val openIntent = Intent(context, MainActivity::class.java)
        val pi = PendingIntent.getActivity(
            context,
            notiId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(if (detail.isNotEmpty()) detail else "Sự kiện Lịch Việt hôm nay")
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pi)
            .build()

        nm.notify(notiId, notif)
    }
}
