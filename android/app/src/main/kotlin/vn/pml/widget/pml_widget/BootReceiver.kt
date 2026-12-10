package vn.pml.widget.pml_widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val prefs = context.getSharedPreferences("HomeWidgetPreferences", Context.MODE_PRIVATE)
            val savedNotes = prefs.getString("saved_notes_json", "[]") ?: "[]"
            ReminderReceiver.syncRemindersFromJson(context, savedNotes)
            PmlAppWidgetProvider.updateAllWidgets(context)
            PmlMiniWidgetProvider.updateAllMiniWidgets(context)
            PmlAppWidgetProvider.scheduleMidnightRefresh(context)
            WidgetRefreshJobService.schedule(context)
            WidgetRealtimeService.syncServiceState(context)
        }
    }
}
