<p align="center">
  <img src="docs/assets/logo.png" alt="DueBook Logo" width="96" />
</p>

<h1 align="center">DueBook</h1>

<p align="center">
  <strong>A calm, offline-first personal due ledger Android app with exact paisa math, built-in calculator, branded statement cards, and private Google Drive auto-backup.</strong>
</p>

<p align="center">
  <a href="https://github.com/hadialhamza/DueBook/releases/latest">
    <img src="https://img.shields.io/github/v/release/hadialhamza/DueBook?color=0e5a4c&label=release&style=flat-square" alt="Latest Release" />
  </a>
  <img src="https://img.shields.io/badge/platform-Android%207.0%2B-12705f?style=flat-square" alt="Platform Android 7.0+" />
  <img src="https://img.shields.io/badge/Kotlin-2.5%20%7C%20Compose-5bc8b4?style=flat-square" alt="Kotlin and Jetpack Compose" />
  <img src="https://img.shields.io/badge/backend-Zero--Backend-e3b54f?style=flat-square" alt="Zero Backend" />
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/license-MIT-4a5d59?style=flat-square" alt="MIT License" />
  </a>
</p>

<p align="center">
  <a href="https://hadialhamza.github.io/DueBook/"><strong>Website</strong></a> ·
  <a href="https://github.com/hadialhamza/DueBook/releases/latest"><strong>Download APK</strong></a> ·
  <a href="https://hadialhamza.github.io/DueBook/privacy.html"><strong>Privacy Policy</strong></a> ·
  <a href="CHANGELOG.md"><strong>Changelog</strong></a>
</p>

---

## Screenshots

<p align="center">
  <img src="docs/assets/screenshot-home.jpg" alt="DueBook Home Dashboard" width="240" />
  &nbsp;&nbsp;
  <img src="docs/assets/screenshot-detail.jpg" alt="DueBook Ledger Detail and Calculator" width="240" />
  &nbsp;&nbsp;
  <img src="docs/assets/screenshot-sync.jpg" alt="DueBook Profile and Google Drive Sync" width="240" />
</p>

<p align="center">
  <em>Home Dashboard &nbsp;&nbsp;•&nbsp;&nbsp; Ledger Detail &amp; Running Balance &nbsp;&nbsp;•&nbsp;&nbsp; Profile, Theme &amp; Drive Auto-Backup</em>
</p>

<p align="center">
  <img src="docs/assets/statement-card.jpg" alt="DueBook Branded Statement Card" width="320" />
</p>

<p align="center">
  <em>One-tap branded PNG statement card with rotated <strong>PAID</strong> stamp for instant sharing</em>
</p>

---

## Features

- **Offline-first speed:** All accounts and transactions are stored locally in Room SQLite (`version = 3`) for instant reads and writes.
- **Exact paisa-based math:** Monetary values are stored and calculated in integer minor units (`Long` paisa) with live SQL-aggregated ledger totals and overflow protection.
- **Ledger accounts & categories:** Track shops, people, pharmacies, food, utilities, and custom notes, phone numbers, and addresses (tap-to-dial & long-press-to-copy).
- **Built-in calculator:** Inline arithmetic expressions (`102+45+63+48`, `×`, `÷`, `−`, decimals, parentheses) backed by `BigDecimal` (`DECIMAL64`) with `HALF_UP` rounding and operator validation.
- **Running balances:** Every timeline row displays its exact chronological running balance (`Bal:` / `Adv:`), paired with global top pill notifications.
- **Segmented filter & inline search:** Equal-width filter bar (`All` / `Due` / `Paid`) paired with a smooth same-row expanding search field.
- **One-tap "Paid All":** Quickly record full remaining balance repayments.
- **Timezone-safe date picker:** Proper local ↔ UTC midnight conversion so dates never shift by a day.
- **Statement image sharing:** One-tap branded PNG statement card shared directly via Android Sharesheet from temporary cache with automatic cleanup.
- **Private Google Drive auto-backup:** Changes automatically upload to the user's hidden Drive `appDataFolder` (`duebook_backup_v1.json`, `schemaVersion = 2`) with no external server, no database fees, and no Firebase dependency.
- **Safe restore:** Restores profile, accounts, and entries inside a single Room transaction with explicit confirmation before overwriting local data.
- **Customization:** Light / Dark / System theme, account sorting, and resized custom profile avatars.

---

## Tech Stack

- **Language & UI:** Kotlin 2.5, Jetpack Compose, **Compose Unstyled 2.11** (`UnstyledDrawer`), **Haze 2.3** (frosted-glass blur), **Phosphor Icons** (`Regular` / `Bold` / `Duotone`), Navigation Compose
- **Typography:** Official 4-weight `Plus Jakarta Sans` & `JetBrains Mono`
- **Local Storage:** Room 2.8 (SQLite) + Coroutines / Flow
- **Cloud Backup:** `play-services-auth` (`AuthorizationClient`) + Google Drive REST API v3 via built-in `HttpURLConnection`
- **Build & Shrinking:** AGP 9.5, Gradle 9.9, KSP, R8 full minification & resource shrinking

---

## Privacy & Security

DueBook has **no backend server, no ads, and no analytics trackers**. Google Sign-In is optional and requests only non-sensitive scopes (`email`, `profile`, `drive.appdata`) to store your backup inside your own hidden Drive app folder. Read the full [Privacy Policy](https://hadialhamza.github.io/DueBook/privacy.html).

---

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
   The signed APK is copied to `.\DueBook-release.apk` and automatically verified with `apksigner`.

## Running Unit Tests

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

## Documentation

- Architecture & AI coding agent guide: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)
- Release signing & SHA-1 reference: [SIGNING_INFO.md](SIGNING_INFO.md)
- Version history: [CHANGELOG.md](CHANGELOG.md)
- Privacy Policy: [docs/privacy.html](docs/privacy.html)

## License

This project is licensed under the [MIT License](LICENSE).
