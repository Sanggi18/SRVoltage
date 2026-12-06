<p align="center">
  <img src="logo.webp" height="128">
  <h1 align="center">SRVoltage</h1>
</p>

<p align="center">
  <a href="https://github.com/Sanggi18/SRVoltage/actions/workflows/android.yml">
    <img src="https://github.com/Sanggi18/SRVoltage/actions/workflows/android.yml/badge.svg">
  </a>
</p>

A lightweight, 100% offline Android real-time battery current, voltage, power, and device info monitor built with Kotlin and Material 3 (Jetpack Compose).

## Screenshots

![SRVoltage home screen](screenshots/home.webp)

## Features

- **Real-Time Power Monitor** — Live current (`mA`), power (`W`), voltage (`V`), temperature (`°C`), battery health, capacity, and estimated energy (`Wh`) with Min/Max tracking (tap Min/Max cards to reset).
- **Persistent Status Bar Notification** — Live current & temperature in a compact status bar summary, with expanded voltage + Screen On / Screen Off / Deep Sleep duration breakdown.
- **Optional SuperUser Mode** — Uses `su` to read kernel battery sysfs & voltage/current nodes directly for higher accuracy on supported rooted devices; works out of the box without root.
- **Hardware & System Info** — Reads SoC vendor/model, Android version, build ID, and kernel version offline without lookup tables or internet access.
- **Material 3 & Localization** — Dynamic wallpaper colors on Android 12+, Follow System / Light / Dark themes, and Follow System / Indonesian / English language switch.
- **Ultra-Lightweight & Private** — Sub-1 MB APK, zero internet permission, zero analytics, zero ads.

## Download

Get the latest APK from [Releases](../../releases):

| Build | Target Devices |
| :--- | :--- |
| `arm64-v8a` | Most modern Android phones (Recommended) |
| `armeabi-v7a` | Older 32-bit ARM devices |
| `universal` | Works on all supported ABIs |

**Requirements:** Android 7.0 (API 24) or higher.

## Build

Requires Android Studio, or JDK 21 + Android SDK 36 on the command line.

```sh
./gradlew assembleDebug
```

The debug APK lands in `build/outputs/apk/debug/`. Every push to `main` also builds it on GitHub Actions — download the APK from that run's Artifacts.

## License

Licensed under the [GNU General Public License v3.0](LICENSE).
