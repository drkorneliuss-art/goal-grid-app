package com.shamil.goalgrid.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.shamil.goalgrid.MainActivity
import com.shamil.goalgrid.R
import com.shamil.goalgrid.data.Repository
import com.shamil.goalgrid.data.SettingsStore
import com.shamil.goalgrid.logic.DayClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

object ReminderScheduler {
    const val CHANNEL = "daily_reminder"
    const val EXTRA_SCREEN = "screen"
    const val SCREEN_TODAY = "today"
    private const val REQ_ALARM = 1001
    private const val NOTIF_ID = 2001

    /** Ближайший момент hh:mm строго позже now в часовом поясе zone (с учётом перехода на летнее время). */
    fun nextTrigger(nowMillis: Long, hour: Int, minute: Int, zone: ZoneId = ZoneId.systemDefault()): Long {
        val now = Instant.ofEpochMilli(nowMillis).atZone(zone)
        var t: ZonedDateTime = now.toLocalDate().atTime(hour, minute).atZone(zone)
        if (!t.isAfter(now)) t = now.toLocalDate().plusDays(1).atTime(hour, minute).atZone(zone)
        return t.toInstant().toEpochMilli()
    }

    fun canExact(context: Context): Boolean {
        val am = context.getSystemService(AlarmManager::class.java) ?: return false
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
    }

    private fun alarmIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(context, REQ_ALARM, Intent(context, ReminderReceiver::class.java).setAction("com.shamil.goalgrid.REMIND"),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    /** Ставит или снимает ежедневное напоминание по текущим настройкам. Возвращает время срабатывания или null. */
    fun reschedule(context: Context): Long? {
        val s = SettingsStore(context).read()
        val am = context.getSystemService(AlarmManager::class.java) ?: return null
        val pi = alarmIntent(context)
        am.cancel(pi)
        if (!s.reminderEnabled) return null
        val at = nextTrigger(System.currentTimeMillis(), s.reminderHour, s.reminderMinute)
        if (canExact(context)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        else am.setWindow(AlarmManager.RTC_WAKEUP, at, 10 * 60 * 1000L, pi) // без точных будильников — окно 10 минут
        return at
    }

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "Ежедневное напоминание", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Напоминание отметить привычки за сегодня"
            })
        }
    }

    fun openTodayIntent(context: Context): PendingIntent =
        PendingIntent.getActivity(context, 3001,
            Intent(context, MainActivity::class.java).putExtra(EXTRA_SCREEN, SCREEN_TODAY).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    fun reminderText(done: Int, total: Int): String = when {
        total == 0 -> "Заполни сетку: начни с одной привычки."
        done == 0 -> "Сегодня ещё ничего не отмечено. Сделай хотя бы одно действие из $total."
        done >= total -> "Все $total привычек выполнены. Отличный день!"
        else -> "Отмечено $done из $total. Посмотри, что ещё успеешь сегодня."
    }

    fun show(context: Context, done: Int, total: Int) {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Сетка целей: отметь привычки")
            .setContentText(reminderText(done, total))
            .setStyle(NotificationCompat.BigTextStyle().bigText(reminderText(done, total)))
            .setContentIntent(openTodayIntent(context))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        NotificationManagerCompat.from(context).notify(NOTIF_ID, n)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val repo = Repository.get(app)
                val focusMode = SettingsStore(app).read().focusMode
                val habits = repo.dao.habitsNow().filter { it.title.isNotBlank() }
                val tracked = habits.filter { it.focus }.takeIf { focusMode && it.isNotEmpty() } ?: habits
                val today = DayClock.today()
                val marked = repo.dao.marksOn(today).map { it.habitId }.toSet()
                ReminderScheduler.show(app, tracked.count { it.id in marked }, tracked.size)
            } finally {
                ReminderScheduler.reschedule(app)
                pending.finish()
            }
        }
    }
}

/** Восстанавливает будильник после перезагрузки, обновления приложения, смены времени и разрешения на точные будильники. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.reschedule(context.applicationContext)
    }
}
