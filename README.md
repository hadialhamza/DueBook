# DueBook

A lightweight, offline-first personal due ledger Android app built with Kotlin, Jetpack Compose, and Room — with automatic, private **Google Drive (`appDataFolder`) backup & restore**.

## Features

- **Offline-first speed:** All accounts and transactions are stored locally in Room SQLite for instant reads and writes.
- **Ledger accounts & categories:** Track shops, people, pharmacies, food, utilities, and custom notes/phone/address.
- **Built-in calculator:** Inline arithmetic expressions (`120 + 45 + 30`, `×`, `÷`, decimals, parentheses) with `BigDecimal` rounding and incomplete-expression protection.
- **One-tap "Paid All":** Quickly record full remaining balance repayments.
- **Timezone-safe date picker:** Proper local ↔ UTC midnight conversion so dates never shift by a day.
- **Shareable summaries:** Share clean account statements via any messaging app.
- **Private Google Drive auto-backup:** Changes automatically upload to the user's hidden Drive `appDataFolder` (`duebook_backup_v1.json`) with no external server, no database fees, and no Firebase dependency.
- **Safe restore:** Restores profile, accounts, and entries inside a single Room transaction with automatic total recalculation.
- **Customization:** Light / Dark / System theme, account sorting, compact card mode, and resized custom profile avatars.

## Tech Stack

- **Language & UI:** Kotlin 2.4, Jetpack Compose, Material 3, Navigation Compose
- **Local Storage:** Room 2.7 (SQLite) + Coroutines / Flow
- **Cloud Backup:** `play-services-auth` (`AuthorizationClient`) + Google Drive REST API v3 via built-in `HttpURLConnection`
- **Build & Shrinking:** AGP 9.1, Gradle 9.3, KSP, R8 full minification & resource shrinking

## Local Release APK Build (Windows)

No CI/CD required — release builds run fully locally:

1. Ensure JDK 17+ (`JAVA_HOME`) and Android SDK 37 (`ANDROID_HOME`) are configured.
2. Copy `keystore.properties.example` to `keystore.properties` (gitignored) and enter your `my-upload-key.jks` credentials. See [SIGNING_INFO.md](SIGNING_INFO.md) for key details and backup rules.
3. Run:
   ```powershell
   .\build-release.ps1
   ```
   For a clean rebuild:
   ```powershell
   .\build-release.ps1 -Clean
   ```
   Output APK is copied to `.\DueBook-release.apk` and automatically verified with `apksigner`.

## Running Unit Tests

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

## Documentation

- Architecture & AI coding agent guide: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)
- Release signing & SHA-1 reference: [SIGNING_INFO.md](SIGNING_INFO.md)
