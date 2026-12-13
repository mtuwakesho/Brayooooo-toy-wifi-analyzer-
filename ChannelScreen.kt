package com.example.wifihelper.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.wifihelper.data.ChannelStat
import com.example.wifihelper.viewmodel.ChannelViewModel

private fun toBars(stats: List<ChannelStat>, best: Int?): List<Bar> =
    stats.map { Bar(it.channel.toString(), it.score, it.networks, it.channel == best) }

@Composable
fun ChannelScreen(vm: ChannelViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            "Scans nearby networks and shows which Wi-Fi channels are crowded. " +
                "Taller bars mean more interference.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Button(
            onClick = { vm.scan() },
            enabled = !state.scanning,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (state.scanning) "Scanning..." else "Scan nearby networks")
        }

        if (state.scanning) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        state.message?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }

        val report = state.report
        if (report != null) {
            Text(
                "Found ${report.total} networks. Numbers above bars = networks on that channel.",
                style = MaterialTheme.typography.bodySmall,
            )

            SectionCard(title = "2.4 GHz (longer range, more crowded)") {
                BarChart(bars = toBars(report.stats24, report.best24))
                if (report.best24 != null) {
                    Text(
                        "Recommended channel: ${report.best24}",
                        style = MaterialTheme.typography.titleSmall,
                    )
                } else {
                    Text("No 2.4 GHz networks seen.", style = MaterialTheme.typography.bodyMedium)
                }
            }

            SectionCard(title = "5 GHz (faster, shorter range)") {
                BarChart(bars = toBars(report.stats5, report.best5), barWidth = 28.dp)
                if (report.best5 != null) {
                    Text(
                        "Recommended channel: ${report.best5}",
                        style = MaterialTheme.typography.titleSmall,
                    )
                } else {
                    Text(
                        "No 5 GHz networks seen. Your phone or the area may only have 2.4 GHz.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            SectionCard(title = "How to use this") {
                Text(
                    "An app can't change your router's channel. Log in to your router " +
                        "(often 192.168.0.1 or 192.168.1.1), open the Wi-Fi settings, and set " +
                        "the channel to the recommended one. On 2.4 GHz, only channels 1, 6 and " +
                        "11 avoid overlapping each other.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        } else if (!state.scanning && state.message == null) {
            Text(
                "No scan yet. Tap the button above.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
