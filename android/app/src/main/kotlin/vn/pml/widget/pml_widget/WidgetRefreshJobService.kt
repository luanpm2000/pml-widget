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

        fun schedule(context: Context) {
            val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
            if (scheduler.getPendingJob(JOB_ID) != null) return

            val component = ComponentName(context, WidgetRefreshJobService::class.java)
            val info = JobInfo.Builder(JOB_ID, component)
                .setPeriodic(30 * 60 * 1000L) // 30 phút nhẹ nhàng, tối ưu Doze
                .setRequiresBatteryNotLow(true)
                .setPersisted(true)
                .build()
            scheduler.schedule(info)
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
