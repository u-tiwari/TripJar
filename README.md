# TripJar

An offline-first, simple **Android trip budget & expense-splitting app** built with **Kotlin**, **Jetpack Compose**, and **Room**.

> **Status:** v1.0.0 — actively being iterated on.

## Features

- **100% Offline:** All trips, members, contributions, expenses, refunds, and settlements are stored locally in a Room database (`INTERNET` permission is not requested).
- **Group Expense Splitting:** Track shared expenses, individual contributions, refunds, and member balances.
- **Built-in Expression Calculator:** Enter quick math expressions (e.g., `1200 + 350 * 2`) directly when adding amounts (`CalculatorParser`).
- **Indian Rupee Formatting:** Formats amounts using the Indian numbering system (`₹1,00,000` style via `IndianCurrencyFormatter`).
- **PDF Reports:** Generate and share trip summary PDFs locally via Android `FileProvider` (`PdfReportGenerator`).
- **Pure-Kotlin Calculation Engine:** `com.tripwallet.app.engine` has zero Android dependencies, making core math independently unit-testable.
- **Receipt Attachments:** Optional camera permission for attaching receipt photos.

## Tech Stack

- **Language:** Kotlin 2.0.21 (JVM 17)
- **UI:** Jetpack Compose (Material 3, Compose BOM `2024.10.01`), Haze `1.3.1`
- **Local Storage:** Room `2.6.1` (with KSP and exported schema JSON)
- **Images & Serialization:** Coil `2.7.0`, KotlinX Serialization, Coroutines
- **Testing:** JUnit 4, `kotlin-test`
- **SDK:** `minSdk 26` (Android 8.0+), `targetSdk 35`, `compileSdk 35`

## Project Structure

```text
.
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   ├── schemas/                 # Exported Room database schema (v1)
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/tripwallet/app/
│       │   │   ├── data/        # Room entities, DAO, database, repository
│       │   │   ├── engine/      # Pure-Kotlin calculation, splitting, parser & PDF engine
│       │   │   └── ui/          # Compose screens, dialogs, bottom sheets, theme, ViewModel
│       │   └── res/             # Logos, strings, themes, FileProvider paths
│       └── test/
│           └── java/com/tripwallet/app/engine/EngineTests.kt
├── gradle/wrapper/
├── build.gradle.kts
├── gradle.properties
├── gradlew / gradlew.bat
└── settings.gradle.kts
```

## Build & Run

### Using Android Studio
1. Open the repository root in **Android Studio** (with JDK 17).
2. Let Gradle sync (Android Studio creates `local.properties` automatically).
3. Run the `app` configuration on an emulator or Android device running Android 8.0+ (API 26+).

### Using Gradle CLI
Ensure `ANDROID_HOME` (or `local.properties` with `sdk.dir=...`) is configured, then run:

```bash
# Linux / macOS
./gradlew testDebugUnitTest
./gradlew assembleDebug

# Windows
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebug
```

## Note on Package Name

The app display name is **TripJar** throughout the UI, while the Android package/namespace is `com.tripwallet.app` for v1 compatibility.

## Author

**Utkarsh Tiwari**
