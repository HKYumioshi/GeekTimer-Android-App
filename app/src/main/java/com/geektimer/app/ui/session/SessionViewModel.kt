package com.geektimer.app.ui.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.geektimer.app.AppContainer
import com.geektimer.app.engine.BreakReason
import com.geektimer.app.engine.ProbeAnswer
import com.geektimer.app.engine.SessionCommands
import com.geektimer.app.engine.SessionState
import kotlinx.coroutines.flow.StateFlow

/**
 * Посредник между экранами сессии и двигателем. Переживает поворот экрана.
 * Ничего не считает: передаёт табло экранам и нажатия двигателю.
 */
class SessionViewModel(
    private val engine: SessionCommands,
) : ViewModel() {

    val state: StateFlow<SessionState> = engine.state

    fun answer(answer: ProbeAnswer) = engine.answerProbe(answer)
    fun takeBreak(reason: BreakReason) = engine.takeBreak(reason)
    fun resume() = engine.resumeWork()
    fun finish() = engine.finish(emergency = false)

    companion object {
        fun factory(c: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { SessionViewModel(c.engine) }
        }
    }
}
