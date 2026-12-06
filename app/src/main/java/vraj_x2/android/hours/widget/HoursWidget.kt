package vraj_x2.android.hours.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import vraj_x2.android.hours.R
import vraj_x2.android.hours.domain.PayPeriod
import vraj_x2.android.hours.domain.formatHours
import vraj_x2.android.hours.hoursApp
import vraj_x2.android.hours.notifications.Notifications
import vraj_x2.android.hours.notifications.QuickLogReceiver
import java.time.LocalDate

/**
 * Home-screen widget: today's and this period's hours, plus a one-tap "Log 8 h" button.
 * The button is hidden once today has hours, so a stray tap can't double-log.
 */
class HoursWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                refresh(context)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private const val TAG = "HoursWidget"

        suspend fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, HoursWidget::class.java))
            if (ids.isEmpty()) return
            try {
                manager.updateAppWidget(ids, render(context))
            } catch (e: Exception) {
                Log.e(TAG, "Widget refresh failed", e)
            }
        }

        private suspend fun render(context: Context): RemoteViews {
            val app = context.hoursApp
            val today = LocalDate.now()
            val period = PayPeriod.containing(today)
            val todayHours = app.repository.totalHoursOn(today)
            val periodHours = app.repository.totalHoursBetween(period.start, period.end)
            val defaultHours = app.preferences.settings.first().defaultHours

            return RemoteViews(context.packageName, R.layout.widget_hours).apply {
                setTextViewText(R.id.widget_today, "${todayHours.formatHours()} h")
                setTextViewText(R.id.widget_period, "${periodHours.formatHours()} h this pay period")
                setOnClickPendingIntent(R.id.widget_root, Notifications.openAppIntent(context))
                if (todayHours > 0) {
                    setViewVisibility(R.id.widget_log, View.GONE)
                } else {
                    setViewVisibility(R.id.widget_log, View.VISIBLE)
                    setTextViewText(R.id.widget_log, "Log ${defaultHours.formatHours()} h")
                    setOnClickPendingIntent(
                        R.id.widget_log,
                        PendingIntent.getBroadcast(
                            context,
                            Notifications.WIDGET_ID,
                            QuickLogReceiver.intent(context, defaultHours, Notifications.WIDGET_ID),
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                    )
                }
            }
        }
    }
}
