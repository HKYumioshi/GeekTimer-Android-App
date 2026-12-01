package com.geektimer.app.engine

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** Выбор студента. Всё, что он настроил, — здесь. */
data class UserSettings(
    /** Приложения, которые разрешены во время сессии (кроме всегда разрешённых). */
    val allowedPackages: Set<String> = emptySet(),
    val emergencyPackages: Set<String> = emptySet(),
    val skipStartWarning: Boolean = false,
    val onboardingDone: Boolean = false,
    val demoMode: Boolean = false,
    /** До трёх последних тем — для чипов «Недавние». */
    val recentSubjects: List<String> = emptyList(),
)

/** «Пульт»: маленький блокнот «название — значение» на DataStore. */
class SettingsStore(context: Context) {
    private val dataStore = context.applicationContext.settingsDataStore

    val settings: Flow<UserSettings> = dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { p ->
            UserSettings(
                allowedPackages = p[Keys.ALLOWED] ?: emptySet(),
                emergencyPackages = p[Keys.EMERGENCY] ?: emptySet(),
                skipStartWarning = p[Keys.SKIP_START_WARNING] ?: false,
                onboardingDone = p[Keys.ONBOARDING_DONE] ?: false,
                demoMode = p[Keys.DEMO] ?: false,
                recentSubjects = splitRecent(p[Keys.RECENT]),
            )
        }

    suspend fun current(): UserSettings = settings.first()

    suspend fun setAllowed(packageName: String, allowed: Boolean) {
        dataStore.edit { p ->
            val current = p[Keys.ALLOWED] ?: emptySet()
            p[Keys.ALLOWED] = if (allowed) current + packageName else current - packageName
        }
    }

    suspend fun setEmergency(packageName: String, enabled: Boolean) {
        dataStore.edit { p ->
            val current = p[Keys.EMERGENCY].orEmpty()
            p[Keys.EMERGENCY] = if (enabled) current + packageName else current - packageName
        }
    }

    suspend fun setOnboardingDone() {
        dataStore.edit { it[Keys.ONBOARDING_DONE] = true }
    }

    suspend fun hideStartWarning() {
        dataStore.edit { it[Keys.SKIP_START_WARNING] = true }
    }

    suspend fun setDemoMode(on: Boolean) {
        dataStore.edit { it[Keys.DEMO] = on }
    }

    suspend fun rememberSubject(subject: String) {
        val clean = subject.replace('\n', ' ').trim()
        if (clean.isEmpty()) return
        dataStore.edit { p ->
            val previous = splitRecent(p[Keys.RECENT]).filterNot { it.equals(clean, ignoreCase = true) }
            p[Keys.RECENT] = (listOf(clean) + previous).take(MAX_RECENT).joinToString(SEPARATOR)
        }
    }

    private fun splitRecent(raw: String?): List<String> =
        raw?.split(SEPARATOR)?.filter { it.isNotBlank() } ?: emptyList()

    private object Keys {
        val ALLOWED = stringSetPreferencesKey("allowed_packages")
        val EMERGENCY = stringSetPreferencesKey("emergency_packages")
        val SKIP_START_WARNING = booleanPreferencesKey("skip_start_warning")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val DEMO = booleanPreferencesKey("demo_mode")
        val RECENT = stringPreferencesKey("recent_subjects")
    }

    private companion object {
        const val SEPARATOR = "\n"
        const val MAX_RECENT = 3
    }
}
