package hr.lukasaric.hrwordle.view

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import hr.lukasaric.hrwordle.utility.ThemeManager
import hr.lukasaric.hrwordle.model.GamePreferences
import hr.lukasaric.hrwordle.R

class HrwordleWidget : AppWidgetProvider() {
    companion object {
        private const val TOGGLE_THEME = "hr.lukasaric.hrwordle.TOGGLE_WIDGET_THEME"

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, HrwordleWidget::class.java))
            if (ids.isNotEmpty()) HrwordleWidget().onUpdate(context, manager, ids)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TOGGLE_THEME) return super.onReceive(context, intent)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val manager = AppWidgetManager.getInstance(context)
        if (id !in manager.getAppWidgetIds(ComponentName(context, HrwordleWidget::class.java))) return
        ThemeManager(context).toggleWidget(id)
        onUpdate(context, manager, intArrayOf(id))
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        ThemeManager(context).removeWidgets(appWidgetIds)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val themes = ThemeManager(context)
        val tiles = context.resources.getStringArray(R.array.score_tiles)
        val progress = GamePreferences(context).loadToday().joinToString("\n") { guess ->
            guess.scores.joinToString("") { tiles.getOrElse(it) { tiles.first() } }
        }.ifEmpty { context.getString(R.string.no_play_day) }

        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_hrwordle)
            val dark = themes.widgetDark(appWidgetId)
            val themed = themes.themedContext(context, dark)
            views.setInt(R.id.widget_root, "setBackgroundColor", themed.getColor(R.color.paper))
            views.setTextColor(R.id.mainTitle, themed.getColor(R.color.ink))
            views.setTextColor(R.id.widget_text, themed.getColor(R.color.ink))
            views.setTextViewText(R.id.widget_theme, context.getString(themes.icon(dark)))
            views.setContentDescription(R.id.widget_theme, context.getString(R.string.widget_toggle_theme))
            val toggle = Intent(context, HrwordleWidget::class.java).apply {
                action = TOGGLE_THEME
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            views.setOnClickPendingIntent(R.id.widget_theme, PendingIntent.getBroadcast(
                context, appWidgetId, toggle, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            ))

            views.setTextViewText(R.id.widget_text, progress)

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
