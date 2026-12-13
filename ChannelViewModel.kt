package com.example.wifihelper.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.wifihelper.data.AccessPoint
import com.example.wifihelper.data.ChannelAnalyzer
import com.example.wifihelper.data.ChannelReport
import com.example.wifihelper.data.WifiUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChannelUiState(
    val scanning: Boolean = false,
    val report: ChannelReport? = null,
    val message: String? = null,
)

class ChannelViewModel(app: Application) : AndroidViewModel(app) {

    private val _state = MutableStateFlow(ChannelUiState())
    val state: StateFlow<ChannelUiState> = _state.asStateFlow()

    init {
        // Show whatever Android already has cached, so the tab is not empty.
        val cached = WifiUtils.readScan(getApplication<Application>())
        if (!cached.isNullOrEmpty()) {
            _state.value = ChannelUiState(report = ChannelAnalyzer.analyze(cached))
        }
    }

    @Suppress("DEPRECATION")
    fun scan() {
        if (_state.value.scanning) return
        viewModelScope.launch {
            val app = getApplication<Application>()
            _state.update { it.copy(scanning = true, message = null) }

            var note: String? = null
            val wm = WifiUtils.manager(app)

            if (!WifiUtils.hasLocationPermission(app)) {
                _state.update {
                    it.copy(
                        scanning = false,
                        message = "Location permission is needed to scan for nearby networks.",
                    )
                }
                return@launch
            }

            if (!wm.isWifiEnabled) {
                note = "Wi-Fi is turned off. Turn it on to scan."
            } else {
                val started = try {
                    wm.startScan()
                } catch (e: SecurityException) {
                    false
                }
                if (started) {
                    delay(3000)
                } else {
                    // Android allows only a few scans every couple of minutes.
                    note = "Android limits how often apps can scan, so these results may be a " +
                        "little old. Try again in a minute for a fresh scan."
                    delay(300)
                }
            }

            val aps: List<AccessPoint>? = WifiUtils.readScan(app)
            if (aps.isNullOrEmpty()) {
                _state.update {
                    it.copy(
                        scanning = false,
                        message = note
                            ?: "No networks found. Make sure Location is switched on in your " +
                            "phone's quick settings (Android needs it for Wi-Fi scans).",
                    )
                }
            } else {
                _state.update {
                    it.copy(
                        scanning = false,
                        report = ChannelAnalyzer.analyze(aps),
                        message = note,
                    )
                }
            }
        }
    }
}
