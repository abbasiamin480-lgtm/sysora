# Sysora — Battery Health Analyzer & Lifespan Predictor

**Sysora** (`com.sysora.battery`) is a lightweight, non-root Android battery telemetry monitor, session logger, health estimator, and probabilistic lifespan predictor built with Jetpack Compose, Material 3, Room, and WorkManager.

---

## Key Features

- **Live Telemetry Dashboard**
  - Event-driven `ACTION_BATTERY_CHANGED` & `BatteryManager` observation (foreground-only high-frequency updates; zero background polling drain).
  - Normalizes OEM unit quirks (µA vs. mA current, mV/µV/V voltage, tenths-of-°C temperature, `CHARGE_COUNTER`, and Android 14+ `EXTRA_CYCLE_COUNT`).
  - Real-time charging/discharging wattage (`V × A`), charger speed classification (`Slow`, `Standard`, `Fast`, `Super Fast`), and **Dual-Cell Battery (2x)** scaling for Xiaomi/OnePlus/Oppo dual-cell devices.
  - Built-in **Demo / Mock Mode** with selectable scenarios (`Fast Charge 27W`, `Super Fast 65W`, `Normal Discharge`, `Thermal Stress 44°C`) and automatic emulator detection.
- **Zero-Drain Background Session History**
  - Manifest-registered `PowerConnectionReceiver` (`ACTION_POWER_CONNECTED`, `ACTION_POWER_DISCONNECTED`, `BOOT_COMPLETED`), process-lifetime `ScreenStateReceiver`, and 15-minute `WorkManager` periodic fallback.
  - Room v2 persistence (`charge_sessions`, `discharge_sessions`, `daily_battery_summaries`) with 35-day retention and Screen-On vs. Screen-Off weighted drain rates (`%/hr`).
- **Health Engine & 30-Day Lifespan Prediction**
  - Safe `PowerProfile` reflection + manual Factory Design Capacity editor.
  - Estimates actual battery capacity (mAh) and Health % from `≥20%` charge sessions with outlier rejection and a 5-stage Confidence Score.
  - 30-day Compose `Canvas` wear & temperature trend chart plus a probabilistic Remaining Lifespan & **"What-If" (<80% & cooler)** comparison.
- **Smart Alerts & Personalized Recommendations**
  - Android 13+ `POST_NOTIFICATIONS` support for **Charge Limit Alarm** (`75%–90%`) and **High-Temperature Alert** (`39°C–44°C`) with session latching & cooldowns.
  - Data-driven recommendations engine and 30-day **JSON Report Export** via `FileProvider` (no storage permissions required).
- **Bilingual & Theme-Adaptive UI**
  - Material 3 Dark & Light themes, Celsius/Fahrenheit toggle, and instant **English (LTR)** / **Persian (فارسی RTL)** switching.

---

## Architecture

Clean MVVM (`UI → ViewModel → Repository → Data Sources / Room`) with manual `AppContainer` dependency injection:

```text
com.sysora.battery
├── analytics/        # BatteryHealthEngine, RecommendationEngine
├── data/
│   ├── export/       # FileProvider JSON report exporter
│   ├── local/        # Room v2 Database, Entities, DAOs, MIGRATION_1_2
│   ├── model/        # Telemetry & UserPreferences domain models
│   ├── repository/   # BatteryRepository, HistoryRepository, SettingsRepository
│   └── source/       # SystemBatteryDataSource, MockBatteryDataSource, DesignCapacityDetector, DataStore
├── di/               # AppContainer
├── monitor/          # PowerConnectionReceiver, ScreenStateReceiver, BatteryMonitorWorker, BatteryAlertManager
└── ui/               # MainActivity, Theme, Splash, Dashboard, History, Analytics, Settings
```

---

## Downloading the APK from GitHub Actions

Every push to `main` or version tag (`v*`) automatically builds and uploads the APK on GitHub Actions:

1. Open the Actions tab: **[https://github.com/abbasiamin480-lgtm/sysora/actions](https://github.com/abbasiamin480-lgtm/sysora/actions)**
2. Click the latest **`Build Sysora Android APK`** workflow run with a green checkmark.
3. Scroll down to **Artifacts** and download **`Sysora-APK`** (contains `Sysora-v1.0.0-debug.apk`, and signed `Sysora-v*-release.apk` on tagged releases when signing secrets are configured).
4. Extract the `.zip` and install the `.apk` on your Android device (Android 8.0 / API 26+).

### Optional Signed Release Builds (`v*` Tags)
To enable signed release APKs on `v*` tag pushes, add these Repository Secrets in **Settings → Secrets and variables → Actions**:
- `KEYSTORE_BASE64`
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS`
- `KEY_PASSWORD`

---

## Local Build

```bash
./gradlew testDebugUnitTest assembleDebug lintDebug
```
