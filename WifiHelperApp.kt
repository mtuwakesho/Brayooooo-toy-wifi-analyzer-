package com.example.wifihelper.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

private data class TabItem(val label: String, val emoji: String)

private val Tabs = listOf(
    TabItem("Signal", "📶"),
    TabItem("Ping", "⏱️"),
    TabItem("Channels", "📊"),
    TabItem("Tools", "🛠️"),
)

private fun requiredPermissions(): Array<String> =
    if (Build.VERSION.SDK_INT >= 33) {
        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.NEARBY_WIFI_DEVICES)
    } else {
        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }

private fun hasRequiredPermissions(context: Context): Boolean =
    requiredPermissions().all {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WifiHelperRoot() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var granted by remember { mutableStateOf(hasRequiredPermissions(context)) }
    var permanentlyDenied by remember { mutableStateOf(false) }
    var skipped by rememberSaveable { mutableStateOf(false) }
    var showAbout by rememberSaveable { mutableStateOf(false) }
    var tab by rememberSaveable { mutableStateOf(0) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        granted = hasRequiredPermissions(context)
        val activity = context.findActivity()
        permanentlyDenied = !granted && activity != null && requiredPermissions().any {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED &&
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, it)
        }
    }

    // Re-check when the user comes back from the system settings screen.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                granted = hasRequiredPermissions(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (!granted && !skipped) {
        Surface(modifier = Modifier.fillMaxSize()) {
            PermissionScreen(
                permanentlyDenied = permanentlyDenied,
                onRequest = { launcher.launch(requiredPermissions()) },
                onOpenSettings = {
                    val intent = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null),
                    )
                    context.startActivity(intent)
                },
                onSkip = { skipped = true },
            )
        }
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("WiFi Helper") },
                actions = {
                    TextButton(onClick = { showAbout = true }) { Text("About") }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                Tabs.forEachIndexed { index, item ->
                    NavigationBarItem(
                        selected = tab == index,
                        onClick = { tab = index },
                        icon = { Text(item.emoji, fontSize = 20.sp) },
                        label = { Text(item.label) },
                    )
                }
            }
        },
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (tab) {
                0 -> SignalScreen()
                1 -> PingScreen()
                2 -> ChannelScreen()
                else -> ToolsScreen()
            }
        }
    }

    if (showAbout) {
        AboutDialog(onDismiss = { showAbout = false })
    }
}

@Composable
private fun PermissionScreen(
    permanentlyDenied: Boolean,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
    onSkip: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("📶", fontSize = 56.sp)
        Spacer(Modifier.height(16.dp))
        Text(
            "Let WiFi Helper see nearby Wi-Fi",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "Android treats Wi-Fi network names and scans as location information, so it " +
                "asks for the Location permission (and \"Nearby devices\" on Android 13+). " +
                "WiFi Helper uses it only to read your signal strength and scan for nearby " +
                "networks. Nothing is uploaded and your location is never collected.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
        if (permanentlyDenied) {
            Spacer(Modifier.height(12.dp))
            Text(
                "Permission was denied. You can turn it on in the app's settings.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = if (permanentlyDenied) onOpenSettings else onRequest,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (permanentlyDenied) "Open app settings" else "Grant permission")
        }
        TextButton(onClick = onSkip) {
            Text("Skip for now (Ping and speed test still work)")
        }
    }
}

@Composable
private fun AboutDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("OK") } },
        title = { Text("About WiFi Helper") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    "An honest note: this app cannot physically boost your Wi-Fi. Signal " +
                        "strength comes from your router's hardware, and no app can change that."
                )
                Text("What it does instead:")
                Text(
                    "• Signal: find the best spot in a room.\n" +
                        "• Ping: measure latency, jitter and packet loss, and tell a Wi-Fi " +
                        "problem from an internet-provider problem.\n" +
                        "• Channels: find the least crowded channel to set on your router.\n" +
                        "• Tools: speed test and quick links to Wi-Fi settings."
                )
                Text(
                    "Tip: placing the router in a central, raised spot away from walls and " +
                        "metal usually helps more than any app."
                )
            }
        },
    )
}
