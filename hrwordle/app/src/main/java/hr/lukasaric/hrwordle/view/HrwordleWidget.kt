package hr.lukasaric.hrwordle.view

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import hr.lukasaric.hrwordle.R
import java.time.LocalDate
import androidx.core.content.edit

class HrwordleWidget : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_hrwordle)

            val prefs = context.getSharedPreferences("daily_prefs", Context.MODE_PRIVATE)
            val savedDate = prefs.getString("saved_date", null)
            val today = LocalDate.now().toString()

            val dailyString: String? = if (savedDate == today) {
                prefs.getString("daily_string", context.getString(R.string.no_play_day))
            } else {
                prefs.edit() { clear() }
                context.getString(R.string.no_play_day)
            }

            views.setTextViewText(R.id.widget_text, dailyString)

            val intent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}