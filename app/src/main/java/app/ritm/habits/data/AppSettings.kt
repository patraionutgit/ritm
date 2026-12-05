package app.ritm.habits.data

import android.content.Context
import android.content.res.Configuration
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class ThemeMode(val key: String) { System("system"), Light("light"), Dark("dark") }

/** The languages the app is translated into. The app starts in English, whatever the phone language. */
enum class AppLanguage(val tag: String) { English("en"), Romanian("ro") }

/**
 * The user's preferences: theme and language. Kept in SharedPreferences because the
 * language must be read synchronously, before an activity's resources are created.
 */
class AppSettings(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val _theme = MutableStateFlow(readTheme(prefs.getString(KEY_THEME, null)))
    val theme: StateFlow<ThemeMode> = _theme.asStateFlow()

    private val _language = MutableStateFlow(readLanguage(prefs.getString(KEY_LANGUAGE, null)))
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    fun setTheme(mode: ThemeMode) {
        prefs.edit { putString(KEY_THEME, mode.key) }
        _theme.value = mode
    }

    fun setLanguage(language: AppLanguage) {
        prefs.edit { putString(KEY_LANGUAGE, language.tag) }
        _language.value = language
    }

    companion object {
        private const val PREFS = "settings"
        private const val KEY_THEME = "theme"
        private const val KEY_LANGUAGE = "language"

        private fun readTheme(key: String?) = ThemeMode.entries.firstOrNull { it.key == key } ?: ThemeMode.System
        private fun readLanguage(tag: String?) = AppLanguage.entries.firstOrNull { it.tag == tag } ?: AppLanguage.English

        /**
         * [context] with its resources in the chosen app language. Used for the activity
         * (attachBaseContext) and for texts shown outside it: widget and notifications.
         */
        fun localized(context: Context): Context {
            val tag = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_LANGUAGE, null)
            val locale = Locale.forLanguageTag(readLanguage(tag).tag)
            val config = Configuration(context.resources.configuration).apply { setLocale(locale) }
            return context.createConfigurationContext(config)
        }
    }
}
