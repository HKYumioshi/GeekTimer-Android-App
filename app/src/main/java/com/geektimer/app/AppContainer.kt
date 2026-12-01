package com.geektimer.app

import android.content.Context
import com.geektimer.app.data.AppDatabase
import com.geektimer.app.data.RoomSessionStore
import com.geektimer.app.engine.SessionEngine
import com.geektimer.app.engine.SessionService
import com.geektimer.app.engine.SessionStore
import com.geektimer.app.engine.SettingsStore
import com.geektimer.app.engine.Timings
import com.geektimer.app.engine.Whitelist
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * «Щиток в прихожей»: общие объекты создаются здесь один раз на всё приложение.
 * Экраны и сервис берут их отсюда, а не создают свои копии.
 */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext

    /** Живёт столько же, сколько процесс. Главный поток: двигатель меняет состояние по очереди. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val database: AppDatabase = AppDatabase.build(appContext)
    val store: SessionStore = RoomSessionStore(database.sessionDao())
    val settings = SettingsStore(appContext)
    val whitelist = Whitelist(appContext)

    val engine = SessionEngine(
        store = store,
        scope = scope,
        timings = { if (settings.current().demoMode) Timings.Demo else Timings.Normal },
    )

    init {
        // Если прошлую сессию оборвала система, помечаем её прерванной.
        scope.launch { store.closeInterrupted() }
        // Сессия началась — запускаем сервис. Останавливается он сам.
        scope.launch {
            engine.state
                .map { it.phase.isActive }
                .distinctUntilChanged()
                .collect { active -> if (active) SessionService.start(appContext) }
        }
    }
}
