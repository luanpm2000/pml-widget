package vn.pml.widget.pml_widget

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.os.PowerManager

class WidgetRefreshJobService : JobService() {

    companion object {
        private const val JOB_ID = 7301
        private const val PREF_SCHEDULED_MODE = "job_scheduled_weather_interval"

        fun weatherMode(context: Context): String {
            val prefs = context.getSharedPreferences("HomeWidgetPreferences", Context.MODE_PRIVATE)
            return prefs.getString("cfg_weatherInterval", null)
                ?: when (prefs.getString("cfg_updateInterval", "30m")) {
                    "60m" -> "60m"
                    "120m" -> "120m"
                    else -> "30m"
                }
        }

        fun weatherIntervalMs(context: Context): Long {
            return when (weatherMode(context)) {
                "120m" -> 120 * 60 * 1000L
                "60m" -> 60 * 60 * 1000L
                else -> 30 * 60 * 1000L
            }
        }

        fun schedule(context: Context, forceReschedule: Boolean = false) {
            val prefs = context.getSharedPreferences("HomeWidgetPreferences", Context.MODE_PRIVATE)
            val mode = weatherMode(context)
            val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
            val prevScheduled = prefs.getString(PREF_SCHEDULED_MODE, null)
            if (!forceReschedule && scheduler.getPendingJob(JOB_ID) != null && prevScheduled == mode) {
                return
            }

            val periodMs = weatherIntervalMs(context)
            val component = ComponentName(context, WidgetRefreshJobService::class.java)
            val info = JobInfo.Builder(JOB_ID, component)
                .setPeriodic(periodMs)
                .setRequiresBatteryNotLow(true)
                .setPersisted(true)
                .build()
            scheduler.schedule(info)
            prefs.edit().putString(PREF_SCHEDULED_MODE, mode).apply()
        }

        fun cancel(context: Context) {
            val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
            scheduler.cancel(JOB_ID)
        }
    }

    override fun onStartJob(params: JobParameters?): Boolean {
        // Khi màn hình đang tắt (trong túi hoặc ban đêm), bỏ qua hoàn toàn để tiết kiệm pin 100%
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (!pm.isInteractive) {
            return false
        }

        Thread {
            try {
                SystemStatsHelper.fetchAndSaveWeather(applicationContext, force = false)
                PmlAppWidgetProvider.updateAllWidgets(applicationContext)
            } finally {
                jobFinished(params, false)
            }
        }.start()
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean = false
}
