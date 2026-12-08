package com.ahmed.gizaweather

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.ahmed.gizaweather.data.WeatherRepository
import com.ahmed.gizaweather.data.conditionKind
import com.ahmed.gizaweather.data.weatherDescription
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/** Home-screen widget: Giza weather at a glance. */
class WeatherWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        // Show the cached reading right away, then fetch fresh data.
        updateAllWidgets(context)
        RefreshWorker.refreshNow(context)
    }

    override fun onEnabled(context: Context) {
        RefreshWorker.schedulePeriodic(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WIDGET) {
            RefreshWorker.refreshNow(context)
        }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.ahmed.gizaweather.ACTION_REFRESH_WIDGET"

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, WeatherWidgetProvider::class.java),
            )
            if (ids.isEmpty()) return
            val snapshot = WeatherRepository(context).cached()
            val cityName = snapshot?.cityName
                ?: WeatherRepository(context).currentCity().nameAr
            ids.forEach { id ->
                manager.updateAppWidget(id, buildViews(context, snapshot, cityName))
            }
        }

        private fun buildViews(
            context: Context,
            snapshot: com.ahmed.gizaweather.data.WeatherSnapshot?,
            cityName: String,
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_giza_weather)

            // Tap the widget body -> open the app.
            val openApp = PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, openApp)

            // Tap the refresh icon -> fetch fresh weather now.
            val refresh = PendingIntent.getBroadcast(
                context, 1,
                Intent(context, WeatherWidgetProvider::class.java)
                    .setAction(ACTION_REFRESH_WIDGET),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_refresh, refresh)

            views.setTextViewText(R.id.widget_city, cityName)

            // RemoteViews cannot run continuous animation, so the widget's
            // background tint and icon change with the condition instead —
            // the full animation lives in the app screen.
            val kind = snapshot?.let { conditionKind(it.weatherCode) }
            val bgRes = when (kind) {
                com.ahmed.gizaweather.data.ConditionKind.SUNNY -> R.drawable.widget_bg_sunny
                com.ahmed.gizaweather.data.ConditionKind.PARTLY -> R.drawable.widget_bg_partly
                com.ahmed.gizaweather.data.ConditionKind.CLOUDY -> R.drawable.widget_bg_cloudy
                com.ahmed.gizaweather.data.ConditionKind.FOG -> R.drawable.widget_bg_fog
                com.ahmed.gizaweather.data.ConditionKind.DRIZZLE,
                com.ahmed.gizaweather.data.ConditionKind.RAIN -> R.drawable.widget_bg_rain
                com.ahmed.gizaweather.data.ConditionKind.SNOW -> R.drawable.widget_bg_snow
                com.ahmed.gizaweather.data.ConditionKind.STORM -> R.drawable.widget_bg_storm
                null -> R.drawable.widget_background
            }
            views.setInt(R.id.widget_root, "setBackgroundResource", bgRes)

            if (snapshot == null) {
                views.setTextViewText(R.id.widget_temp, "--°")
                views.setTextViewText(R.id.widget_condition, "جارٍ تحميل الطقس…")
                views.setTextViewText(R.id.widget_high_low, "— / —")
                views.setTextViewText(R.id.widget_rain, "المطر —٪")
                views.setTextViewText(R.id.widget_wind, "الرياح —")
                views.setTextViewText(R.id.widget_updated, "")
                views.setImageViewResource(R.id.widget_icon, R.drawable.ic_cloud)
            } else {
                views.setTextViewText(
                    R.id.widget_temp,
                    "${snapshot.temperature.roundToInt()}°",
                )
                views.setTextViewText(
                    R.id.widget_condition,
                    weatherDescription(snapshot.weatherCode),
                )
                views.setTextViewText(
                    R.id.widget_high_low,
                    "↑ ${snapshot.high.roundToInt()}°  ↓ ${snapshot.low.roundToInt()}°",
                )
                views.setTextViewText(R.id.widget_rain, "المطر ${snapshot.rainChance}٪")
                views.setTextViewText(
                    R.id.widget_wind,
                    "الرياح ${snapshot.windSpeed.roundToInt()} كم/س",
                )
                val time = SimpleDateFormat("HH:mm", Locale("ar")).format(Date(snapshot.fetchedAt))
                views.setTextViewText(R.id.widget_updated, "آخر تحديث $time")
                views.setImageViewResource(
                    R.id.widget_icon,
                    when (conditionKind(snapshot.weatherCode)) {
                        com.ahmed.gizaweather.data.ConditionKind.SUNNY -> R.drawable.ic_sun
                        com.ahmed.gizaweather.data.ConditionKind.PARTLY -> R.drawable.ic_partly
                        com.ahmed.gizaweather.data.ConditionKind.CLOUDY -> R.drawable.ic_cloud
                        com.ahmed.gizaweather.data.ConditionKind.FOG -> R.drawable.ic_fog
                        com.ahmed.gizaweather.data.ConditionKind.DRIZZLE -> R.drawable.ic_drizzle
                        com.ahmed.gizaweather.data.ConditionKind.RAIN -> R.drawable.ic_rain
                        com.ahmed.gizaweather.data.ConditionKind.SNOW -> R.drawable.ic_snow
                        com.ahmed.gizaweather.data.ConditionKind.STORM -> R.drawable.ic_storm
                    },
                )
            }
            return views
        }
    }
}
