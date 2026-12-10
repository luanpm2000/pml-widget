package vn.pml.widget.pml_widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import java.util.Calendar
import java.util.Locale

class PmlMiniWidgetProvider : AppWidgetProvider() {

    companion object {
        fun updateAllMiniWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, PmlMiniWidgetProvider::class.java))
            if (ids.isEmpty()) return

            val now = Calendar.getInstance()
            val weekday = LunarCalendarHelper.weekdayName(now).uppercase(Locale.US)
            val day = now.get(Calendar.DAY_OF_MONTH).toString()
            val lunar = LunarCalendarHelper.solarToLunar(now)

            val views = RemoteViews(context.packageName, R.layout.widget_layout_mini_1x1).apply {
                setTextViewText(R.id.mini_weekday, weekday)
                setTextViewText(R.id.mini_day, day)
                setTextViewText(R.id.mini_lunar, "${lunar.shortLabel()} ÂL")

                val launch = Intent(context, MainActivity::class.java).apply {
                    action = Intent.ACTION_VIEW
                    data = Uri.parse("pmlwidget://open?tab=calendar")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
                val pi = PendingIntent.getActivity(
                    context,
                    4410,
                    launch,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                setOnClickPendingIntent(R.id.mini_widget_root, pi)
            }
            for (id in ids) {
                manager.updateAppWidget(id, views)
            }
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateAllMiniWidgets(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            AppWidgetManager.ACTION_APPWIDGET_UPDATE -> updateAllMiniWidgets(context)
        }
    }
}
