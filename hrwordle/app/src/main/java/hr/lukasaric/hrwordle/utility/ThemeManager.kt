package hr.lukasaric.hrwordle.utility

import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.edit
import hr.lukasaric.hrwordle.R

class ThemeManager(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private companion object {
        const val APP_MODE = "dark_mode"
        fun widgetKey(id: Int) = "widget_dark_$id"
    }

    private val mode get() = prefs.getInt(APP_MODE, AppCompatDelegate.MODE_NIGHT_NO)
    val appDark get() = mode == AppCompatDelegate.MODE_NIGHT_YES

    fun applyAppTheme() = AppCompatDelegate.setDefaultNightMode(mode)

    fun setAppDark(dark: Boolean) {
        prefs.edit {
            putInt(APP_MODE, if (dark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO)
        }
        applyAppTheme()
    }

    fun icon(dark: Boolean) = if (dark) R.string.chip_dark else R.string.chip_light

    fun widgetDark(id: Int) = prefs.getBoolean(widgetKey(id), appDark)

    fun toggleWidget(id: Int) {
        prefs.edit { putBoolean(widgetKey(id), !widgetDark(id)) }
    }

    fun removeWidgets(ids: IntArray) {
        prefs.edit { ids.forEach { remove(widgetKey(it)) } }
    }

    // The launcher may use a different night mode from the widget.
    fun themedContext(context: Context, dark: Boolean): Context {
        val config = Configuration(context.resources.configuration)
        val night = if (dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
        config.uiMode = (config.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or night
        return context.createConfigurationContext(config)
    }
}
