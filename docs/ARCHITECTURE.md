# DueBook Architecture & Engineering Guide

> This document is written for both human engineers and AI coding agents. Keep it updated whenever architecture, persistence schema, auth scopes, or build configuration changes.

## 1. System Overview

DueBook (`com.duebook.app`, v2.0) is a **local-first, zero-backend Android app** designed for personal/private APK distribution.

- **Source of truth:** Room SQLite (`duebook_local.db`) — UI reacts exclusively to local Flows.
- **Backup & recovery:** A single JSON snapshot (`duebook_backup_v1.json`) stored in the user's hidden, app-private **Google Drive `appDataFolder`**.
- **No Firebase / No backend server / No Play Store requirement.**
- **No heavy networking/icon SDKs:** Uses Android's built-in `HttpURLConnection`, `org.json`, and local vector definitions (`AppIcons.kt`) instead of Retrofit, OkHttp, Drive SDK, or `material-icons-extended`.

```
Compose Screens (Home / LedgerDetail / Profile)
        │  collectAsStateWithLifecycle()
        ▼
ViewModels (HomeViewModel / LedgerDetailViewModel / ProfileViewModel)
        │  suspend calls + Flow observation
        ▼
DueBookRepository (single source of truth & auto-backup orchestrator)
   ├── Room SQLite (DueBookDatabase / DueBookDao)      ← instant local R/W
   └── Backup Pipeline (on debounce + ON_START)
         ├── GoogleDriveAuthHelper (play-services-auth AuthorizationClient)
         ├── BackupSerializer (org.json + total recomputation)
         └── GoogleDriveBackupClient (HttpURLConnection → Drive REST v3)
```

## 2. Package & File Map (`app/src/main/java/com/duebook/app/`)

| Path | Responsibility |
|---|---|
| `MainActivity.kt` | Edge-to-edge `ComponentActivity` hosting `DueBookApp()`. |
| `auth/GoogleDriveAuthHelper.kt` | `AuthorizationClient` wrapper for `drive.appdata`, `email`, and `profile` scopes. Handles interactive consent (`PendingIntent`), silent token refresh (using `setAccount`), and `oauth2/v3/userinfo` fallback. |
| `data/DueBookRepository.kt` | Singleton local-first repository. Enforces validation, runs Room transactions, recalculates ledger totals, handles atomic avatar resizing/saving, tracks `dataVersion`, debounces auto-backup (`4s`), and flushes pending backups on foreground (`ON_START`). |
| `data/local/DueBookDatabase.kt` | Room database definition (`version = 1`, `duebook_local.db`). |
| `data/local/DueBookDao.kt` | Reactive Flow queries, ledger/entry CRUD, and targeted SQL updates for profile/backup metadata. |
| `data/local/LocalEntities.kt` | `LedgerEntity`, `LedgerEntryEntity` (FK `CASCADE`), and `ProfileEntity` (stores local preferences + Google connection metadata + `hasPendingBackup`). |
| `data/backup/BackupSerializer.kt` | Versioned JSON serialization/deserialization (`schemaVersion = 1`). Drops orphaned entries, deduplicates IDs, and always recomputes ledger totals from validated entries on restore. |
| `data/backup/GoogleDriveBackupClient.kt` | Minimal Drive REST API v3 client (`findBackupFile`, `downloadBackup`, `uploadBackup` via multipart POST or media PATCH). Bounded timeouts (`10s` connect / `20s` read). |
| `model/LedgerModels.kt` | Domain models (`UserProfile`, `Ledger`, `LedgerEntry`, `DriveBackupSummary`), enums, `BackupState`, and `UiState`. |
| `ui/DueBookApp.kt` | Theme selection, `LifecycleEventObserver(ON_START)` pending-backup flush, and `NavHost` (`home`, `profile`, `ledger/{ledgerId}` with `launchSingleTop`). |
| `ui/screens/HomeScreen.kt` | Summary hero card, filter chips, expandable search, account list, and create-account FAB. |
| `ui/screens/LedgerDetailScreen.kt` | Balance breakdown card, entry filter chips, date-grouped timeline, share summary action, and `Add Due` / `Add Payment` bar. |
| `ui/screens/ProfileScreen.kt` | Profile editor (name, bio, avatar picker), theme/sort/compact settings, Google Drive auto-backup card, manual backup/restore buttons, restore confirmation dialog, and disconnect action. |
| `ui/components/AppIcons.kt` | Local `ImageVector` definitions for the 28 icons originally pulled from `material-icons-extended` (replaces an 83.5 MB JAR / 11,400+ unused classes). |
| `ui/components/CalculatorAmountSheet.kt` | Bottom sheet for adding/editing entries with built-in keypad, `Paid All`, timezone-safe `DatePicker`, incomplete-expression guard, and delete confirmation dialog. |
| `ui/components/LedgerEditorSheet.kt` | Bottom sheet for creating/editing ledger accounts with opening-due expression evaluation and explicit error messages. |
| `ui/components/CategoryVisuals.kt` | Maps `LedgerCategory` → icon vector. |
| `ui/components/DueBookSnackbarHost.kt` | Branded snackbar styling. |
| `ui/components/ProfileAvatar.kt` | Avatar priority: local custom photo → Google photoUrl → monogram initial. |
| `ui/theme/` | `Color.kt`, `Theme.kt` (`LocalFinanceColors`), `Type.kt`. |
| `ui/viewmodel/` | `HomeViewModel.kt`, `LedgerDetailViewModel.kt`, `ProfileViewModel.kt`. |
| `util/ExpressionEvaluator.kt` | Recursive-descent arithmetic parser (`+ - * / × ÷ ()`), `isIncomplete` trailing-operator flag, and `BigDecimal` `HALF_UP` `roundToCents`. |
| `util/Formatters.kt` | `BigDecimal`-safe BDT formatting, local ↔ UTC midnight `DatePicker` helpers, relative sync labels, and shareable summary builder. |

## 3. Core Engineering Invariants

1. **No blocking offline deadlocks:** All Drive HTTP calls use `HttpURLConnection` with `10s` connect / `20s` read timeouts inside `Dispatchers.IO`. No SDK waits indefinitely for server ACK.
2. **No lost concurrent edits during backup:** `DueBookRepository` increments an `AtomicLong` `dataVersion` on every local mutation. `backupToDrive()` compares `dataVersion` before and after upload; if changed mid-flight, `hasPendingBackup` stays `true` and re-schedules another backup automatically.
3. **Targeted profile metadata updates:** Backup completion and Google account changes use targeted SQL `UPDATE` queries in `DueBookDao` rather than read-modify-write full-row upserts, preventing overwrites of concurrent theme/name/sort edits.
4. **Transaction-safe ledger totals:** `addEntry`, `updateEntry`, `deleteEntry`, and `restoreFromBackupJson` all run inside `database.withTransaction` and recompute `totalDueAdded` / `totalPaid` from actual entry rows. `recalculateAndSaveLedgerTotals` rejects values above `MAX_TOTAL_AMOUNT` rather than silently clamping.
5. **Explicit restore confirmation:** Connecting Google Drive never silently overwrites local data. If a backup exists in `appDataFolder`, the UI presents a confirmation dialog showing timestamp, account count, and entry count.
6. **OS backup disabled:** `android:allowBackup="false"` in `AndroidManifest.xml` prevents Android Auto Backup from conflicting with Google Drive `appDataFolder` backups.
7. **Single permanent identity:** `applicationId = "com.duebook.app"` paired with `my-upload-key.jks` (`upload` alias). Details live in `SIGNING_INFO.md` (no secrets in Git).

## 4. Google OAuth & Drive Setup Rules

- Uses **Google Play Services `AuthorizationClient`** (`com.google.android.gms:play-services-auth:21.1.1`) — requires **no `google-services.json`** and **no Web Client ID**.
- Only non-sensitive scopes are requested: `openid`, `email`, `profile`, `https://www.googleapis.com/auth/drive.appdata`.
- Only an **Android OAuth Client ID** (`package name = com.duebook.app` + SHA-1 from `SIGNING_INFO.md`) is needed in Google Cloud Console with **Google Drive API** enabled.
- While OAuth Consent Screen is in `Testing` mode, only listed test users can sign in (and tokens expire every 7 days). Switch to **`In production`** (requires Branding homepage & privacy policy URLs) when distributing the APK broadly.

## 5. Build, Signing, R8 & Testing

- **Local release build (Windows):** `.\build-release.ps1` (or `-Clean`). Reads signing credentials from env vars or gitignored `keystore.properties`, otherwise prompts securely. Copies output to `.\DueBook-release.apk` and prints verified `apksigner` SHA-1/SHA-256.
- **Release optimizations:** `isMinifyEnabled = true`, `isShrinkResources = true`, `isCrunchPngs = true`, `enableV1Signing = false`, `enableV2Signing = true`.
- **ProGuard (`app/proguard-rules.pro`):** Keeps `com.duebook.app.model.**`, `com.duebook.app.data.local.**`, and `RoomDatabase` constructors (`-dontrepackage` enabled for AGP 9.1 compatibility).
- **Gradle tuning (`gradle.properties`):** Uses persistent Kotlin daemon, parallel execution, build cache, configuration cache, and `-Xmx4g -XX:MaxMetaspaceSize=1g -XX:+UseParallelGC`.
- **Tests:** Run `.\gradlew.bat :app:testDebugUnitTest`. Robolectric tests are pinned to `sdk = 34` for JDK 17 compatibility.

## 6. Known Notes / Future Improvements

- `app/src/main/res/font/plus_jakarta_sans.ttf` and `jetbrains_mono.ttf` are currently static Regular (weight 400) font files mapped to multiple `FontWeight` entries in `Type.kt`. Adding true Medium/SemiBold/Bold weights (or variable fonts) will sharpen typography hierarchy.
- `DueBookDatabase` currently uses `fallbackToDestructiveMigration(dropAllTables = true)` at `version = 1`. Before bumping schema to `version = 2`, add explicit Room `Migration` objects and consider setting `exportSchema = true`.
- Monetary amounts are currently stored as `Double` rounded via `BigDecimal` (`RoundingMode.HALF_UP`). For future multi-currency or very high-volume ledgers, consider migrating storage to integer minor units (`Long` paisa/cents).

## 7. Rules for AI Coding Agents

- **Do not** re-introduce Firebase, `google-services`, or `material-icons-extended`.
- **Do not** commit `*.jks`, `keystore.properties`, `local.properties`, or `*.apk`.
- When adding a new Material icon, add only its vector definition to `AppIcons.kt` (or a small vector drawable) rather than adding `material-icons-extended`.
- Any mutation affecting persisted user data (`ledgers`, `ledger_entries`, or backed-up `profile` fields) must call `markPendingBackupIfConnectedLocked()` inside its Room transaction and `onLocalDataChanged()` immediately after.
- Keep `BackupSerializer` backwards-compatible when adding new fields (always use `opt*` defaults on deserialize).
- Always verify changes with `.\gradlew.bat :app:testDebugUnitTest` and `.\gradlew.bat :app:minifyReleaseWithR8`.
