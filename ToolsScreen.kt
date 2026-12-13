package com.example.wifihelper.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.wifihelper.data.WifiUtils
import com.example.wifihelper.viewmodel.ToolsViewModel
import java.util.Locale

private fun startSafely(context: Context, intent: Intent): Boolean =
    try {
        context.startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        false
    }

private fun openInternetPanel(context: Context): Boolean {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
    } else {
        Intent(Settings.ACTION_WIFI_SETTINGS)
    }
    return startSafely(context, intent)
}

@Suppress("DEPRECATION")
private fun reconnectWifi(context: Context): String {
    return if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
        val wm = WifiUtils.manager(context)
        wm.disconnect()
        if (wm.reconnect()) {
            "Reconnecting to Wi-Fi..."
        } else {
            "Couldn't reconnect automatically. Try switching Wi-Fi off and on."
        }
    } else {
        // Android 10+ no longer lets apps disconnect or reconnect Wi-Fi.
        val intent = Intent(Settings.Panel.ACTION_WIFI)
        if (startSafely(context, intent)) {
            "Android 10+ doesn't let apps reconnect Wi-Fi. Switch Wi-Fi off and on in the " +
                "panel that just opened."
        } else {
            "Couldn't open the Wi-Fi panel. Switch Wi-Fi off and on from your quick settings."
        }
    }
}

private fun speedVerdict(mbps: Double): String = when {
    mbps >= 100 -> "Very fast. Great for 4K streaming and large downloads."
    mbps >= 25 -> "Fast. Fine for HD streaming, calls and gaming."
    mbps >= 5 -> "Okay for browsing and SD/HD video, but busy homes may feel slow."
    else -> "Slow. Try moving closer to the router, then test again."
}

@Composable
fun ToolsScreen(vm: ToolsViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var shortcutMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SectionCard(title = "Download speed test") {
            val shown = if (state.running) state.liveMbps else state.resultMbps
            Text(
                text = if (shown == null) "- Mbps" else String.format(Locale.US, "%.1f Mbps", shown),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
            )
            if (state.running) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(
                    String.format(Locale.US, "Downloaded %.1f MB...", state.megabytes),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            val result = state.resultMbps
            if (!state.running && result != null) {
                Text(speedVerdict(result), style = MaterialTheme.typography.bodyMedium)
            }
            state.error?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Button(
                onClick = { if (state.running) vm.stopSpeedTest() else vm.startSpeedTest() },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (state.running) "Stop" else "Start speed test")
            }
            Text(
                "Uses up to about 25 MB of data. Run it on Wi-Fi, not mobile data.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SectionCard(title = "Wi-Fi shortcuts") {
            OutlinedButton(
                onClick = {
                    shortcutMessage = if (openInternetPanel(context)) {
                        null
                    } else {
                        "Couldn't open the settings panel on this device."
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Open Wi-Fi settings panel")
            }
            OutlinedButton(
                onClick = { shortcutMessage = reconnectWifi(context) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Reconnect Wi-Fi")
            }
            shortcutMessage?.let {
                Text(it, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
