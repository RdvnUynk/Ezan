package com.example.ezan

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.widget.RemoteViews
import java.util.Calendar

class PrayerWidget : AppWidgetProvider() {

    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        Thread {
            try {
                if (Repo.next(c) == null) Repo.fetch(c)
                render(c, m, ids)
            } finally { pending.finish() }
        }.start()
    }

    companion object {
        fun refreshAll(c: Context) {
            val m = AppWidgetManager.getInstance(c)
            val ids = m.getAppWidgetIds(ComponentName(c, PrayerWidget::class.java))
            if (ids.isNotEmpty()) render(c, m, ids)
        }

        fun render(c: Context, m: AppWidgetManager, ids: IntArray) {
            val v = RemoteViews(c.packageName, R.layout.widget)
            val n = Repo.next(c)
            if (n == null) {
                v.setTextViewText(R.id.name, "Uygulamayı açıp şehir seçin")
                v.setTextViewText(R.id.time, "")
                v.setChronometer(R.id.timer, SystemClock.elapsedRealtime(), null, false)
            } else {
                val left = n.second.timeInMillis - System.currentTimeMillis()
                v.setTextViewText(R.id.name, "${Repo.names[n.first]} vaktine kalan")
                v.setChronometerCountDown(R.id.timer, true)
                v.setChronometer(R.id.timer, SystemClock.elapsedRealtime() + left, null, true)
                v.setTextViewText(R.id.time, "%02d:%02d".format(n.second.get(Calendar.HOUR_OF_DAY), n.second.get(Calendar.MINUTE)))

                // Vakit girince widget'ı yenile
                val i = Intent(c, PrayerWidget::class.java).setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                val pi = PendingIntent.getBroadcast(c, 0, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                (c.getSystemService(Context.ALARM_SERVICE) as AlarmManager)
                    .setAndAllowWhileIdle(AlarmManager.RTC, n.second.timeInMillis + 1000, pi)
            }
            val open = PendingIntent.getActivity(c, 1, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            v.setOnClickPendingIntent(R.id.root, open)
            m.updateAppWidget(ids, v)
        }
    }
}
