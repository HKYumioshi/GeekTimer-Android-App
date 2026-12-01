package com.geektimer.app.ui.settings

import android.content.Context
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.geektimer.app.AppContainer
import com.geektimer.app.engine.Permissions
import com.geektimer.app.engine.SettingsStore
import com.geektimer.app.engine.Whitelist
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Строка списка приложений в настройках. */
data class AppRow(val packageName: String, val label: String, val icon: ImageBitmap?, val allowed: Boolean, val emergency: Boolean = false)

data class SettingsUi(
    val demoMode: Boolean = false,
    /** null — список ещё загружается. */
    val apps: List<AppRow>? = null,
    val grantedPermissions: Int = 0,
)

private data class LoadedApp(val packageName: String, val label: String, val icon: ImageBitmap?)

class SettingsViewModel(
    private val context: Context,
    private val settings: SettingsStore,
    private val whitelist: Whitelist,
) : ViewModel() {

    private val installed = MutableStateFlow<List<LoadedApp>?>(null)
    private val granted = MutableStateFlow(0)

    val ui: StateFlow<SettingsUi> = combine(settings.settings, installed, granted) { s, apps, g ->
        SettingsUi(
            demoMode = s.demoMode,
            apps = apps?.map { AppRow(it.packageName, it.label, it.icon, it.packageName in s.allowedPackages, it.packageName in s.emergencyPackages) },
            grantedPermissions = g,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUi())

    init {
        // Список приложений и иконки грузим в фоне: на телефоне их может быть сотня.
        viewModelScope.launch(Dispatchers.IO) {
            val pm = context.packageManager
            val iconPx = (32 * context.resources.displayMetrics.density).toInt().coerceAtLeast(32)
            installed.value = whitelist.selectableApps().map { app ->
                val icon = runCatching { pm.getApplicationIcon(app.packageName).toBitmap(iconPx, iconPx).asImageBitmap() }.getOrNull()
                LoadedApp(app.packageName, app.label, icon)
            }
        }
    }

    fun refreshPermissions() {
        granted.value = Permissions.snapshot(context).count { it.value }
    }

    fun setAllowed(packageName: String, allowed: Boolean) {
        viewModelScope.launch { settings.setAllowed(packageName, allowed) }
    }

    fun setEmergency(packageName: String, enabled: Boolean) {
        viewModelScope.launch { settings.setEmergency(packageName, enabled) }
    }

    fun setDemoMode(on: Boolean) {
        viewModelScope.launch { settings.setDemoMode(on) }
    }

    companion object {
        fun factory(c: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { SettingsViewModel(c.appContext, c.settings, c.whitelist) }
        }
    }
}
