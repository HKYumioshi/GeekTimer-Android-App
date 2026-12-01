package com.geektimer.app.ui.onboarding

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.geektimer.app.AppContainer
import com.geektimer.app.engine.PermissionKind
import com.geektimer.app.engine.Permissions
import com.geektimer.app.engine.SettingsStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnboardingUi(
    val granted: Map<PermissionKind, Boolean> = PermissionKind.entries.associateWith { false },
    val isXiaomi: Boolean = false,
) {
    val left: Int get() = granted.count { !it.value }
}

class OnboardingViewModel(
    private val context: Context,
    private val settings: SettingsStore,
) : ViewModel() {

    private val _ui = MutableStateFlow(
        OnboardingUi(granted = Permissions.snapshot(context), isXiaomi = Permissions.isXiaomiFamily),
    )
    val ui: StateFlow<OnboardingUi> = _ui.asStateFlow()

    /** Проверяем заново: вызывается каждый раз, когда студент вернулся из настроек. */
    fun refresh() {
        _ui.update { it.copy(granted = Permissions.snapshot(context)) }
    }

    fun finish(onDone: () -> Unit) {
        viewModelScope.launch {
            settings.setOnboardingDone()
            onDone()
        }
    }

    companion object {
        fun factory(c: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { OnboardingViewModel(c.appContext, c.settings) }
        }
    }
}
