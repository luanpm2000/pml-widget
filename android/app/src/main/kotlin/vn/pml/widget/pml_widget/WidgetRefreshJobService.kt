package vn.pml.widget.pml_widget

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context

class WidgetRefreshJobService : JobService() {

    companion object {
        private const val JOB_ID = 7301

        fun schedule(context: Context) {
            val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
            val existing = scheduler.getPendingJob(JOB_ID)
            if (existing != null) return

            val component = ComponentName(context, WidgetRefreshJobService::class.java)
            val info = JobInfo.Builder(JOB_ID, component)
                .setPeriodic(15 * 60 * 1000L) // Android tự tối ưu chạy mỗi ~15 phút, tốn gần 0 RAM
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
        Thread {
            try {
                SystemStatsHelper.fetchAndSaveWeather(applicationContext)
                PmlAppWidgetProvider.updateAllWidgets(applicationContext)
            } finally {
                jobFinished(params, false)
            }
        }.start()
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean = false
}
