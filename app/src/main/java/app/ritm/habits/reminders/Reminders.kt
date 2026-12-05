package app.ritm.habits.reminders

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
import androidx.core.content.edit
import androidx.glance.appwidget.updateAll
import app.ritm.habits.MainActivity
import app.ritm.habits.R
import app.ritm.habits.data.AppSettings
import app.ritm.habits.domain.Habit
import app.ritm.habits.domain.HabitsData
import app.ritm.habits.store
import app.ritm.habits.widget.HabitsWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Reminders: one inexact alarm per habit with a reminder (no exact-alarm permission needed;
 * Android may deliver it a few minutes late), plus a daily alarm just after midnight that
 * redraws the widget for the new day. The alarms are rebuilt after every data change,
 * after each reminder and after a reboot or a change of time.
 */
object Reminders {

    private const val CHANNEL_ID = "reminders"
    private const val PREFS = "reminders"
    private const val KEY_SCHEDULED = "scheduled"
    const val ACTION_REMIND = "app.ritm.habits.action.REMIND"
    const val ACTION_DONE = "app.ritm.habits.action.DONE"
    const val ACTION_NEW_DAY = "app.ritm.habits.action.NEW_DAY"
    const val EXTRA_HABIT = "habit"

    fun createChannel(context: Context) {
        val channel = NotificationChannel(CHANNEL_ID, AppSettings.localized(context).getString(R.string.channel_reminders), NotificationManager.IMPORTANCE_DEFAULT)
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun scheduleAll(context: Context, data: HabitsData) {
        val app = context.applicationContext
        val alarms = app.getSystemService(AlarmManager::class.java) ?: return
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = LocalDateTime.now()

        val withReminder = data.habits.filter { it.reminder != null }
        // Cancel the alarms of habits deleted or without a reminder now.
        val previous = prefs.getStringSet(KEY_SCHEDULED, emptySet()).orEmpty()
        (previous - withReminder.map { it.id }.toSet()).forEach { alarms.cancel(remindIntent(app, it)) }

        withReminder.forEach { habit ->
            val next = nextReminder(habit, now) ?: return@forEach
            val millis = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            alarms.setWindow(AlarmManager.RTC_WAKEUP, millis, 5 * 60_000L, remindIntent(app, habit.id))
        }
        prefs.edit { putStringSet(KEY_SCHEDULED, withReminder.map { it.id }.toSet()) }

        val midnight = LocalDate.now().plusDays(1).atStartOfDay().plusMinutes(1)
        alarms.set(AlarmManager.RTC, midnight.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), newDayIntent(app))
    }

    /** The next time the habit's reminder rings: its time, on the next day it is scheduled. */
    fun nextReminder(habit: Habit, now: LocalDateTime): LocalDateTime? {
        val time = habit.reminderTime ?: return null
        for (i in 0..7) {
            val date = now.toLocalDate().plusDays(i.toLong())
            val at = date.atTime(time)
            if (habit.isScheduledOn(date) && at.isAfter(now)) return at
        }
        return null
    }

    private fun remindIntent(context: Context, habitId: String) = PendingIntent.getBroadcast(
        context,
        habitId.hashCode(),
        Intent(context, ReminderReceiver::class.java).setAction(ACTION_REMIND).putExtra(EXTRA_HABIT, habitId),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun newDayIntent(context: Context) = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, ReminderReceiver::class.java).setAction(ACTION_NEW_DAY),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** Shows the reminder, unless the habit is already done today. */
    fun notify(context: Context, habit: Habit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val id = habit.id.hashCode()
        val texts = AppSettings.localized(context)
        val open = PendingIntent.getActivity(
            context,
            id,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val done = PendingIntent.getBroadcast(
            context,
            id,
            Intent(context, ReminderReceiver::class.java).setAction(ACTION_DONE).putExtra(EXTRA_HABIT, habit.id),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("${habit.emoji} ${habit.name}")
            .setContentText(texts.getString(R.string.reminder_text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .addAction(R.drawable.ic_check, texts.getString(R.string.mark_done), done)
            .build()
        NotificationManagerCompat.from(context).notify(id, notification)
    }
}

/** Reminder alarms, the "Done" button in the notification, the midnight tick, reboots and time changes. */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        scope.launch {
            try {
                val store = context.store
                val habitId = intent.getStringExtra(Reminders.EXTRA_HABIT)
                val today = LocalDate.now()
                when (intent.action) {
                    Reminders.ACTION_REMIND -> {
                        val habit = habitId?.let { store.data.value.habit(it) }
                        if (habit != null && habit.isScheduledOn(today) && !store.data.value.isDone(habit.id, today)) {
                            Reminders.notify(context, habit)
                        }
                    }
                    Reminders.ACTION_DONE -> if (habitId != null) {
                        NotificationManagerCompat.from(context).cancel(habitId.hashCode())
                        store.setDone(habitId, today, true)
                    }
                    else -> HabitsWidget().updateAll(context)
                }
                Reminders.scheduleAll(context, store.data.value)
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }
}
