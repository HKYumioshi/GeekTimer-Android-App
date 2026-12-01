package com.geektimer.app.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.geektimer.app.AppContainer
import com.geektimer.app.engine.HistoryItem
import com.geektimer.app.engine.SessionStore
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class HistoryViewModel(store: SessionStore) : ViewModel() {
    /** null — ещё грузим. Список обновляется сам, когда в базе появляется новая сессия. */
    val items: StateFlow<List<HistoryItem>?> = store.history()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    companion object {
        fun factory(c: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { HistoryViewModel(c.store) }
        }
    }
}
