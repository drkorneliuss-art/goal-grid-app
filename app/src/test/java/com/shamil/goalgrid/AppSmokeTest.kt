package com.shamil.goalgrid

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.shamil.goalgrid.data.SettingsStore
import com.shamil.goalgrid.reminders.BootReceiver
import com.shamil.goalgrid.reminders.ReminderScheduler
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@LooperMode(LooperMode.Mode.PAUSED)
class AppSmokeTest {
    private val app: Application = ApplicationProvider.getApplicationContext()

    @Test fun activityStartsAndOpensTodayFromNotification() {
        val intent = Intent(app, MainActivity::class.java).putExtra(ReminderScheduler.EXTRA_SCREEN, ReminderScheduler.SCREEN_TODAY)
        val ctrl = Robolectric.buildActivity(MainActivity::class.java, intent).setup()
        assertFalse(ctrl.get().isFinishing)
        ctrl.pause().stop().destroy()
    }

    @Test fun reminderScheduledAndCanceled() {
        val store = SettingsStore(app)
        store.update { it.copy(reminderEnabled = true, reminderHour = 21, reminderMinute = 0) }
        val at = ReminderScheduler.reschedule(app)
        assertNotNull(at)
        val am = shadowOf(app.getSystemService(AlarmManager::class.java))
        assertEquals(at, am.nextScheduledAlarm?.triggerAtTime)
        store.update { it.copy(reminderEnabled = false) }
        assertNull(ReminderScheduler.reschedule(app))
        assertNull(am.nextScheduledAlarm)
    }

    @Test fun bootReceiverReschedules() {
        SettingsStore(app).update { it.copy(reminderEnabled = true, reminderHour = 7, reminderMinute = 15) }
        BootReceiver().onReceive(app, Intent(Intent.ACTION_BOOT_COMPLETED))
        assertNotNull(shadowOf(app.getSystemService(AlarmManager::class.java)).nextScheduledAlarm)
    }

    @Test fun notificationShownWithPermissionAndOpensToday() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        ReminderScheduler.show(app, 2, 8)
        val nm = shadowOf(app.getSystemService(NotificationManager::class.java))
        val n = nm.allNotifications.single()
        val pi = shadowOf(n.contentIntent)
        assertTrue(pi.isActivityIntent)
        assertEquals(ReminderScheduler.SCREEN_TODAY, pi.savedIntent.getStringExtra(ReminderScheduler.EXTRA_SCREEN))
    }

    @Test fun noNotificationWithoutPermission() {
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        ReminderScheduler.show(app, 0, 8)
        assertTrue(shadowOf(app.getSystemService(NotificationManager::class.java)).allNotifications.isEmpty())
    }
}
