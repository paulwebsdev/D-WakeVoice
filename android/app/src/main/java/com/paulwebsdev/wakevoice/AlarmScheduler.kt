package com.paulwebsdev.wakevoice

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

class AlarmScheduler(private val context: Context) {
    fun schedule(alarm: AlarmItem) {
        if (!alarm.enabled) return
        val calendar = Calendar.getInstance()
        val exactDate = alarm.scheduledAtMillis
        if (exactDate != null) {
            if (exactDate <= System.currentTimeMillis()) return
            calendar.timeInMillis = exactDate
        } else {
            calendar.set(Calendar.HOUR_OF_DAY, alarm.hour)
            calendar.set(Calendar.MINUTE, alarm.minute)
            calendar.set(Calendar.SECOND, 0)
            calendar.set(Calendar.MILLISECOND, 0)
            if (alarm.repeatDays.isEmpty()) {
                if (calendar.timeInMillis <= System.currentTimeMillis()) calendar.add(Calendar.DAY_OF_YEAR, 1)
            } else {
                var attempts = 0
                while (calendar.get(Calendar.DAY_OF_WEEK) !in alarm.repeatDays || calendar.timeInMillis <= System.currentTimeMillis()) {
                    calendar.add(Calendar.DAY_OF_YEAR, 1)
                    attempts++
                    if (attempts > 8) break
                }
            }
        }
        val pending = PendingIntent.getBroadcast(context, alarm.id,
            Intent(context, AlarmReceiver::class.java).putExtra(AlarmReceiver.EXTRA_ID, alarm.id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !manager.canScheduleExactAlarms())
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pending)
        else manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pending)
    }
    fun cancel(alarm: AlarmItem) {
        val pending = PendingIntent.getBroadcast(context, alarm.id, Intent(context, AlarmReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
        pending.cancel()
    }
    fun rescheduleAll() = AlarmStore(context).getAll().filter { it.enabled }.forEach(::schedule)
}
