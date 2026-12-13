# WiFi Helper

An Android app (Kotlin + Jetpack Compose) that helps you get better Wi-Fi.
It cannot physically boost the signal. It helps you find the best spot, pick the best channel and diagnose problems.

- **Signal**: live dBm, a 0-100% gauge, link speed, band, channel, SSID
- **Ping**: TCP-based latency, jitter and packet loss to your router and 8.8.8.8, with a diagnosis
- **Channels**: scan nearby networks, bar charts for 2.4 GHz and 5 GHz, recommended channel
- **Tools**: download speed test, Wi-Fi settings panel, reconnect shortcut

## Get the APK from GitHub

1. Create a new GitHub repository.
2. Upload everything in this folder (keep the folder structure, including the hidden `.github` folder).
3. Open the **Actions** tab. The "Build APK" workflow runs on every push. You can also start it with **Run workflow**.
4. When it turns green, open the run and download **wifi-helper-apk** under *Artifacts*.
5. Unzip it and install `app-debug.apk` on your phone (allow "Install unknown apps" when asked).

## Build locally (optional)

Open the folder in Android Studio and press Run, or with Gradle 8.7 and JDK 17 installed:

```
gradle assembleDebug
```

The APK appears in `app/build/outputs/apk/debug/`.

## Versions

Gradle 8.7, Android Gradle Plugin 8.5.2, Kotlin 1.9.24, Compose compiler 1.5.14, Compose BOM 2024.06.00, minSdk 24, targetSdk 34.
