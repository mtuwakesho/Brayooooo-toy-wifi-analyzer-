package com.example.wifihelper.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import com.example.wifihelper.data.PingResult
import com.example.wifihelper.viewmodel.PingViewModel
import java.util.Locale

private fun fmtMs(v: Double?): String =
    if (v == null) "-" else String.format(Locale.US, "%.0f ms", v)

private fun fmtPercent(v: Double): String = String.format(Locale.US, "%.0f%%", v)

@Composable
fun PingScreen(vm: PingViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            "Measures how fast and how reliably data reaches your router and the internet " +
                "(10 quick probes each).",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Button(
            onClick = { if (state.running) vm.stop() else vm.start() },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (state.running) "Stop test" else "Start ping test")
        }

        state.notice?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }

        state.router?.let { ResultCard(it, running = state.running) }
        state.internet?.let { ResultCard(it, running = state.running) }

        state.diagnosis?.let {
            SectionCard(title = "Diagnosis") {
                Text(it, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun ResultCard(result: PingResult, running: Boolean) {
    SectionCard(title = result.label) {
        if (running && !result.finished) {
            LinearProgressIndicator(
                progress = { result.sent / result.planned.toFloat() },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            Stat("Average", fmtMs(result.avg), Modifier.weight(1f))
            Stat("Min", fmtMs(result.min), Modifier.weight(1f))
            Stat("Max", fmtMs(result.max), Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            Stat("Jitter", fmtMs(result.jitter), Modifier.weight(1f))
            Stat(
                "Packet loss",
                if (result.sent == 0) "-" else fmtPercent(result.lossPercent),
                Modifier.weight(1f),
            )
            Stat("Replies", "${result.received}/${result.sent}", Modifier.weight(1f))
        }
        LatencyChart(
            series = result.series,
            planned = result.planned,
            lineColor = MaterialTheme.colorScheme.primary,
        )
        Text(
            "Red ticks at the bottom are probes that got no reply.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
