# DueBook

A lightweight, offline-first personal due ledger Android app built with Kotlin, Jetpack Compose, and Room — with automatic, private **Google Drive (`appDataFolder`) backup & restore**.

## Features

- **Offline-first speed:** All accounts and transactions are stored locally in Room SQLite (`version = 3`) for instant reads and writes.
- **Exact paisa-based math:** Monetary values are stored and calculated in integer minor units (`Long` paisa) with live SQL-aggregated ledger totals and overflow protection.
- **Ledger accounts & categories:** Track shops, people, pharmacies, food, utilities, and custom notes/phone/address (tap-to-dial & long-press-to-copy).
- **Built-in calculator:** Inline arithmetic expressions (`120 + 45 + 30`, `×`, `÷`, `−`, decimals, parentheses) backed by `BigDecimal` (`DECIMAL64`) with `HALF_UP` rounding, incomplete-expression protection, and standard calculator operator validation (replaces previous operator, blocks leading/duplicate operators and duplicate decimals).
- **Running balances:** Every timeline row shows its exact chronological running balance (`Bal:`/`Adv:`), with global top pill notifications for actions.
- **Segmented filter & inline search:** Equal-width segmented filter bar (`All` / `Due` / `Paid`) paired with a smooth same-row expanding search field.
- **One-tap "Paid All":** Quickly record full remaining balance repayments.
- **Timezone-safe date picker:** Proper local ↔ UTC midnight conversion so dates never shift by a day.
- **Statement image sharing:** One-tap branded PNG statement card (logo, account metadata, Total Due/Paid with last entry timestamps, Remaining Due or `PAID` stamp signature) shared directly via Android Sharesheet from temporary cache with auto-cleanup.
- **Private Google Drive auto-backup:** Changes automatically upload to the user's hidden Drive `appDataFolder` (`duebook_backup_v1.json`, `schemaVersion = 2`) with no external server, no database fees, and no Firebase dependency.
- **Safe restore:** Restores profile, accounts, and entries inside a single Room transaction with explicit confirmation before overwriting local data.
- **Customization:** Light / Dark / System theme, account sorting, and resized custom profile avatars.

## Tech Stack

- **Language & UI:** Kotlin 2.5, Jetpack Compose, **Compose Unstyled 2.11** (`UnstyledDrawer`), **Haze 2.3** (frosted-glass blur), **Phosphor Icons** (`Regular`/`Bold`/`Duotone`), Navigation Compose
- **Typography:** Official 4-weight `Plus Jakarta Sans` & `JetBrains Mono`
- **Local Storage:** Room 2.8 (SQLite) + Coroutines / Flow
- **Cloud Backup:** `play-services-auth` (`AuthorizationClient`) + Google Drive REST API v3 via built-in `HttpURLConnection`
- **Build & Shrinking:** AGP 9.5, Gradle 9.9, KSP, R8 full minification & resource shrinking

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
