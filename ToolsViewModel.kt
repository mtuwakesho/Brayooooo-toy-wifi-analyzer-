package com.example.wifihelper.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wifihelper.data.SpeedTest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SpeedUiState(
    val running: Boolean = false,
    val liveMbps: Double = 0.0,
    val megabytes: Double = 0.0,
    val resultMbps: Double? = null,
    val error: String? = null,
)

class ToolsViewModel : ViewModel() {

    private val _state = MutableStateFlow(SpeedUiState())
    val state: StateFlow<SpeedUiState> = _state.asStateFlow()

    private var job: Job? = null

    fun startSpeedTest() {
        if (job?.isActive == true) return
        job = viewModelScope.launch {
            _state.value = SpeedUiState(running = true)
            try {
                val avg = SpeedTest.download { mbps, mb ->
                    _state.update { it.copy(liveMbps = mbps, megabytes = mb) }
                }
                _state.update { it.copy(running = false, liveMbps = avg, resultMbps = avg) }
            } catch (e: CancellationException) {
                _state.update { it.copy(running = false) }
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        running = false,
                        error = "Speed test failed: ${e.message ?: "no internet connection"}",
                    )
                }
            }
        }
    }

    fun stopSpeedTest() {
        job?.cancel()
    }
}
