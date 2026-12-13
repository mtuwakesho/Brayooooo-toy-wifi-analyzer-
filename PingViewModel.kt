package com.example.wifihelper.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.wifihelper.data.PingEngine
import com.example.wifihelper.data.PingResult
import com.example.wifihelper.data.WifiUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PingUiState(
    val running: Boolean = false,
    val router: PingResult? = null,
    val internet: PingResult? = null,
    val diagnosis: String? = null,
    val notice: String? = null,
)

class PingViewModel(app: Application) : AndroidViewModel(app) {

    private val _state = MutableStateFlow(PingUiState())
    val state: StateFlow<PingUiState> = _state.asStateFlow()

    private var job: Job? = null

    fun start() {
        if (job?.isActive == true) return
        job = viewModelScope.launch {
            val gateway = WifiUtils.gatewayIp(getApplication<Application>())
            _state.value = PingUiState(
                running = true,
                notice = if (gateway == null) {
                    "Couldn't find your router. Connect to Wi-Fi to test the router too."
                } else {
                    null
                },
            )

            var router: PingResult? = null
            var internet: PingResult? = null

            coroutineScope {
                if (gateway != null) {
                    launch {
                        router = PingEngine.run("Router ($gateway)", gateway, 53) { r ->
                            _state.update { it.copy(router = r) }
                        }
                    }
                }
                launch {
                    internet = PingEngine.run("Internet (8.8.8.8)", "8.8.8.8", 53) { r ->
                        _state.update { it.copy(internet = r) }
                    }
                }
            }

            _state.update {
                it.copy(running = false, diagnosis = PingEngine.diagnose(router, internet))
            }
        }
    }

    fun stop() {
        job?.cancel()
        _state.update { it.copy(running = false) }
    }
}
