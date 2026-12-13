package com.example.wifihelper.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.wifihelper.viewmodel.SignalViewModel
import kotlinx.coroutines.delay

private fun qualityWord(rssi: Int): String = when {
    rssi >= -50 -> "Excellent"
    rssi >= -60 -> "Good"
    rssi >= -70 -> "Fair"
    rssi >= -80 -> "Weak"
    else -> "Very weak"
}

private fun signalTip(rssi: Int): String = when {
    rssi >= -50 -> "Excellent signal. This is a great spot."
    rssi >= -60 -> "Good signal. Fine for streaming and video calls."
    rssi >= -70 -> "Fair signal. Browsing works, but video calls may stutter."
    rssi >= -80 -> "Weak signal. Try moving closer to the router."
    else -> "Very weak signal. Expect drops and slow speeds."
}

@Composable
fun SignalScreen(vm: SignalViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Refresh once per second, but only while the app is on screen.
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                vm.refresh()
                delay(1000)
            }
        }
    }

    val snap = state.snapshot

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (!snap.connected) {
            SectionCard(title = "Not connected to Wi-Fi") {
                Text(
                    "Turn on Wi-Fi and connect to a network to see live signal strength.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        } else {
            Text(
                text = snap.ssid,
                style = MaterialTheme.typography.titleLarge,
            )
            SignalGauge(percent = snap.percent, caption = qualityWord(snap.rssi))

            SectionCard(title = "Live details") {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Stat("Signal", "${snap.rssi} dBm", Modifier.weight(1f))
                    Stat("Link speed", "${snap.linkSpeedMbps} Mbps", Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth()) {
                    Stat("Band", snap.band, Modifier.weight(1f))
                    Stat(
                        "Channel",
                        if (snap.channel > 0) snap.channel.toString() else "-",
                        Modifier.weight(1f),
                    )
                }
            }

            SectionCard(title = "Tip") {
                Text(signalTip(snap.rssi), style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Walk around slowly and look for the highest dBm. The number closest " +
                        "to 0 is best (-45 beats -70).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val best = state.bestRssi
                if (best != null) {
                    Text(
                        "Best spot so far: $best dBm",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    OutlinedButton(onClick = { vm.resetBest() }) {
                        Text("Reset best")
                    }
                }
            }
        }
    }
}
