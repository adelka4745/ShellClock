package com.sova.shellclock

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.Configuration
import android.os.Bundle
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.sova.shellclock.ui.theme.schemeFor

// Время и дата обновляются самим виджетом через TextClock, поэтому приложение не будит виджет каждую минуту.
class ShellClockWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle
    ) {
        updateAppWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        // Вызывается после смены темы в приложении, чтобы виджет сразу получил новые цвета
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ShellClockWidget::class.java))
            for (appWidgetId in ids) {
                updateAppWidget(context, manager, appWidgetId)
            }
        }

        fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val prefs = context.getSharedPreferences("shellclock_prefs", Context.MODE_PRIVATE)
            val scheme = widgetScheme(context, prefs)
            val accent = prefs.widgetColorOrNull("icon_accent_color")?.let { Color(it) } ?: prefs.customColorOrNull() ?: scheme.primary
            val size = sizeFor(appWidgetManager.getAppWidgetOptions(appWidgetId))

            val views = RemoteViews(context.packageName, R.layout.shellclock_widget)
            val opacity = prefs.getInt("widget_opacity", 100).coerceIn(20, 100) / 100f
            val backgroundColor = prefs.widgetColorOrNull("widget_background_color") ?: prefs.widgetColorOrNull("icon_background_color") ?: scheme.background.toArgb()
            val borderColor = prefs.widgetColorOrNull("widget_border_color") ?: scheme.primary.toArgb()
            val borderWidthDp = prefs.getInt("widget_border_width", 0).coerceIn(0, 8)
            val density = context.resources.displayMetrics.density
            val borderPx = (borderWidthDp * density).toInt()
            views.setInt(R.id.widget_root, "setBackgroundColor", if (borderWidthDp > 0) borderColor else android.graphics.Color.TRANSPARENT)
            views.setViewPadding(R.id.widget_root, borderPx, borderPx, borderPx, borderPx)
            views.setInt(R.id.widget_container, "setBackgroundColor", Color(backgroundColor).copy(alpha = opacity).toArgb())
            views.setViewVisibility(R.id.widget_date, if (prefs.getBoolean("widget_show_date", true)) android.view.View.VISIBLE else android.view.View.GONE)

            val shapes = prefs.getString("icon_shapes", null)?.split(';')?.mapNotNull { IconShape.decode(it) }.orEmpty()
            val sidePx = (minOf(
                appWidgetManager.getAppWidgetOptions(appWidgetId).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH),
                appWidgetManager.getAppWidgetOptions(appWidgetId).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
            ) * density).toInt().coerceAtLeast(1)
            // Импортированная PNG-иконка важнее конструктора; иначе виджет рисует иконку сам по текущей заготовке и фигурам
            val importedIcon = if (prefs.getBoolean("icon_custom_imported", false)) {
                IconRenderer.customIconFile(context).takeIf { it.exists() }?.let { android.graphics.BitmapFactory.decodeFile(it.path) }
            } else null
            val iconEnabled = prefs.getBoolean("icon_enabled", false) || shapes.isNotEmpty()
            val iconBitmap = importedIcon ?: if (iconEnabled) {
                val iconSettings = AppSettings(
                    iconBackgroundColor = prefs.widgetColorOrNull("icon_background_color"),
                    iconFaceColor = prefs.widgetColorOrNull("icon_face_color"),
                    iconHandColor = prefs.widgetColorOrNull("icon_hand_color"),
                    iconAccentColor = prefs.widgetColorOrNull("icon_accent_color"),
                    iconTemplate = IconTemplate.entries.getOrElse(prefs.getInt("icon_template", IconTemplate.CLOCK.ordinal)) { IconTemplate.CLOCK },
                    iconShapes = shapes
                )
                IconRenderer.render(context, sidePx, iconSettings)
            } else null
            if (iconBitmap != null) {
                views.setImageViewBitmap(R.id.widget_shapes, iconBitmap)
                views.setViewVisibility(R.id.widget_shapes, android.view.View.VISIBLE)
            } else {
                views.setViewVisibility(R.id.widget_shapes, android.view.View.GONE)
            }
            views.setTextColor(R.id.widget_time, (prefs.widgetColorOrNull("icon_face_color")?.let { Color(it) } ?: scheme.onBackground).toArgb())
            views.setTextColor(R.id.widget_date, accent.toArgb())
            views.setTextViewTextSize(R.id.widget_time, TypedValue.COMPLEX_UNIT_SP, size.timeSp)
            views.setTextViewTextSize(R.id.widget_date, TypedValue.COMPLEX_UNIT_SP, size.dateSp)

            val intent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_container, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        // AUTO без системной динамической палитры: светлая или тёмная схема по системной ночной теме
        private fun widgetScheme(context: Context, prefs: SharedPreferences): ColorScheme {
            val style = ThemeStyle.entries.getOrElse(prefs.getInt("theme_style", 0)) { ThemeStyle.AUTO }
            if (style != ThemeStyle.AUTO) return schemeFor(style)
            val nightMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            return schemeFor(if (nightMode == Configuration.UI_MODE_NIGHT_YES) ThemeStyle.CLASSIC_DARK else ThemeStyle.LIGHT)
        }

        private fun SharedPreferences.customColorOrNull(): Color? =
            if (contains("custom_color")) Color(getInt("custom_color", -1)) else null

        private fun SharedPreferences.widgetColorOrNull(key: String): Int? =
            if (contains(key)) getInt(key, -1) else null

        private fun sizeFor(options: Bundle): WidgetSize {
            val widthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
            val heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
            return when {
                widthDp >= 250 && heightDp >= 180 -> WidgetSize(timeSp = 56f, dateSp = 20f)
                widthDp >= 180 && heightDp >= 110 -> WidgetSize(timeSp = 36f, dateSp = 14f)
                else -> WidgetSize(timeSp = 20f, dateSp = 10f)
            }
        }
    }

    private class WidgetSize(val timeSp: Float, val dateSp: Float)
}
