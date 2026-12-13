package com.example.wifihelper.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.wifihelper.data.SignalSnapshot
import com.example.wifihelper.data.WifiUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class SignalUiState(
    val snapshot: SignalSnapshot = WifiUtils.DISCONNECTED,
    val bestRssi: Int? = null,
)

class SignalViewModel(app: Application) : AndroidViewModel(app) {

    private val _state = MutableStateFlow(SignalUiState())
    val state: StateFlow<SignalUiState> = _state.asStateFlow()

    fun refresh() {
        val snap = WifiUtils.snapshot(getApplication<Application>())
        _state.update { old ->
            val best = if (snap.connected) {
                maxOf(old.bestRssi ?: snap.rssi, snap.rssi)
            } else {
                old.bestRssi
            }
            old.copy(snapshot = snap, bestRssi = best)
        }
    }

    fun resetBest() {
        _state.update { it.copy(bestRssi = null) }
    }
}
