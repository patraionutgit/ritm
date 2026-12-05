package app.ritm.habits

import android.app.Application
import android.content.Context
import androidx.glance.appwidget.updateAll
import app.ritm.habits.data.AppSettings
import app.ritm.habits.data.HabitStore
import app.ritm.habits.reminders.Reminders
import app.ritm.habits.widget.HabitsWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class RitmApp : Application() {

    lateinit var store: HabitStore
        private set
    /** For work that must outlive a screen, e.g. redrawing the widget while the activity is recreated. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    lateinit var settings: AppSettings
        private set

    override fun onCreate() {
        super.onCreate()
        settings = AppSettings(this)
        store = HabitStore(this) { data ->
            Reminders.scheduleAll(this, data)
            HabitsWidget().updateAll(this)
        }
        Reminders.createChannel(this)
        Reminders.scheduleAll(this, store.data.value)
    }
}

val Context.store: HabitStore get() = (applicationContext as RitmApp).store
val Context.settings: AppSettings get() = (applicationContext as RitmApp).settings
