package app.ritm.habits

import android.app.Application
import android.content.Context
import androidx.glance.appwidget.updateAll
import app.ritm.habits.data.HabitStore
import app.ritm.habits.reminders.Reminders
import app.ritm.habits.widget.HabitsWidget

class RitmApp : Application() {

    lateinit var store: HabitStore
        private set

    override fun onCreate() {
        super.onCreate()
        store = HabitStore(this) { data ->
            Reminders.scheduleAll(this, data)
            HabitsWidget().updateAll(this)
        }
        Reminders.createChannel(this)
        Reminders.scheduleAll(this, store.data.value)
    }
}

val Context.store: HabitStore get() = (applicationContext as RitmApp).store
