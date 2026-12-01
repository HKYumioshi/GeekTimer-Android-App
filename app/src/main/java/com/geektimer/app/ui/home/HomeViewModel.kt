package com.geektimer.app.ui.home

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.geektimer.app.AppContainer
import com.geektimer.app.engine.Permissions
import com.geektimer.app.engine.SessionCommands
import com.geektimer.app.engine.SettingsStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUi(
    val skipStartWarning: Boolean? = false,
    val demoMode: Boolean = false,
    val recent: List<String> = emptyList(),
    /** Сколько разрешений не хватает. Больше нуля — показываем предупреждение. */
    val missingPermissions: Int = 0,
)

class HomeViewModel(
    private val engine: SessionCommands,
    private val settings: SettingsStore,
    private val context: Context,
) : ViewModel() {

    var subject by mutableStateOf("")
        private set

    private val missing = MutableStateFlow(0)

    val ui: StateFlow<HomeUi> = combine(settings.settings, missing) { s, m ->
        HomeUi(skipStartWarning = s.skipStartWarning, recent = s.recentSubjects, demoMode = s.demoMode, missingPermissions = m)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUi(skipStartWarning = null))

    fun onSubjectChange(value: String) {
        subject = value.replace('\n', ' ').take(MAX_SUBJECT)
    }

    fun refreshPermissions() {
        missing.value = Permissions.snapshot(context).count { !it.value }
    }

    /** Запускаем сессию. Экран сам перейдёт, когда двигатель сменит фазу. */
    fun start(workMin: Int, breakMin: Int) {
        val clean = subject.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch { settings.rememberSubject(clean) }
        engine.start(clean, workMin, breakMin)
        subject = ""
    }

    companion object {
        private const val MAX_SUBJECT = 80

        fun factory(c: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { HomeViewModel(c.engine, c.settings, c.appContext) }
        }
    }
}
