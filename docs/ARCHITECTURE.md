# DueBook Architecture & Engineering Guide

> This document is written for both human engineers and AI coding agents. Keep it updated whenever architecture, persistence schema, auth scopes, UI design system, or build configuration changes.

## 1. System Overview

DueBook (`com.duebook.app`, v2.0, `versionCode = 3`) is a **local-first, zero-backend Android app** designed for personal/private APK distribution.

- **Source of truth:** Room SQLite (`duebook_local.db`, `version = 3`) — UI reacts exclusively to local Flows.
- **Exact monetary math:** All monetary values are stored and calculated in integer minor units (`Long` paisa, where `৳ 1.00 = 100 paisa`) via `util/Money.kt` to avoid floating-point precision drift.
- **Normalized ledger totals:** `totalDueAddedPaisa` and `totalPaidPaisa` are not stored on `ledgers`; they are computed live via SQL `LEFT JOIN` + `SUM(CASE WHEN ...)` into the `LedgerWithTotals` projection.
- **Backup & recovery:** A single JSON snapshot (`duebook_backup_v1.json`, `schemaVersion = 2`) stored in the user's hidden, app-private **Google Drive `appDataFolder`**.
- **Custom non-Material UI stack:** Built with **Compose Unstyled (`2.11.0`, including `UnstyledDrawer`)**, **Haze (`2.3.0` frosted-glass blur with API 24–30 fallback)**, **45 curated Phosphor Icons (`Regular`/`Bold`/`Duotone`)** compiled directly in `AppIcons.kt`, and **official 4-weight static fonts** (`Plus Jakarta Sans` + `JetBrains Mono`).
- **No Firebase / No backend server / No Play Store requirement.**
- **No heavy networking/icon SDKs:** Uses Android's built-in `HttpURLConnection`, `org.json`, and local vector definitions (`AppIcons.kt`) instead of Retrofit, OkHttp, Drive SDK, or `material-icons-extended`.

```
Compose Screens (Home / LedgerDetail / Profile)
   └── Custom UI Kit (DueBookComponents: Compose Unstyled + Haze + Spring Motion)
        │  collectAsStateWithLifecycle()
        ▼
ViewModels (HomeViewModel / LedgerDetailViewModel / ProfileViewModel)
        │  suspend calls + Flow observation
        ▼
DueBookRepository (single source of truth & auto-backup orchestrator)
   ├── Room SQLite (DueBookDatabase / DueBookDao)      ← instant local R/W
   └── Backup Pipeline (on debounce + ON_START)
         ├── GoogleDriveAuthHelper (play-services-auth AuthorizationClient)
         ├── BackupSerializer (org.json, schemaVersion = 2)
         └── GoogleDriveBackupClient (HttpURLConnection → Drive REST v3)
```

## 2. Package & File Map (`app/src/main/java/com/duebook/app/`)

| Path | Responsibility |
|---|---|
| `MainActivity.kt` | Edge-to-edge `ComponentActivity` (`windowSoftInputMode="adjustResize"` in `AndroidManifest.xml`) hosting `DueBookApp()`. |
| `auth/GoogleDriveAuthHelper.kt` | `AuthorizationClient` wrapper for `drive.appdata`, `email`, and `profile` scopes. Handles interactive consent (`PendingIntent`), silent token refresh (using `setAccount`), and `oauth2/v3/userinfo` fallback. |
| `data/DueBookRepository.kt` | Singleton local-first repository. Enforces validation, runs Room transactions, handles atomic avatar resizing/saving (max `512px` JPEG), tracks `dataVersion`, debounces auto-backup (`4s`), and flushes pending backups on foreground (`ON_START`). |
| `data/local/DueBookDatabase.kt` | Room database definition (`version = 3`, `exportSchema = false`, `duebook_local.db`). |
| `data/local/DueBookDao.kt` | Reactive Flow queries with live SQL-aggregated totals (`LedgerWithTotals`), ledger/entry CRUD using safe `@Insert`/`@Upsert`/`UPDATE` (never `OnConflictStrategy.REPLACE` on parent tables), and targeted SQL updates for profile/backup metadata. |
| `data/local/LocalEntities.kt` | `LedgerEntity`, `LedgerWithTotals` projection, `LedgerEntryEntity` (FK `CASCADE` + composite index on `ledgerId, entryDateMillis, createdAtMillis`), and `ProfileEntity` (stores local preferences + Google connection metadata + `hasPendingBackup`). |
| `data/local/DueBookTypeConverters.kt` | Room `TypeConverter` mappings between enums (`LedgerCategory`, `EntryType`, `ThemeMode`, `SortOrder`) and `String`. |
| `data/backup/BackupSerializer.kt` | Versioned JSON serialization/deserialization (`CURRENT_SCHEMA_VERSION = 2`) using `Long` paisa fields (`openingDuePaisa`, `amountPaisa`). Drops orphaned/oversized entries and deduplicates IDs. |
| `data/backup/GoogleDriveBackupClient.kt` | Minimal Drive REST API v3 client (`findBackupFile`, `downloadBackup`, `uploadBackup` via multipart POST or media PATCH). Bounded timeouts (`10s` connect / `20s` read). |
| `model/LedgerModels.kt` | Domain models (`UserProfile`, `Ledger`, `LedgerSummary`, `LedgerEntry`, `DriveBackupSummary`), enums, `BackupDotStatus`, `BackupState`, `UiState`, plus `computeRunningBalances()` and `effectiveRemainingDueForEntry()`. |
| `ui/DueBookApp.kt` | Theme selection, `DialogHost` (Compose Unstyled portal), `LifecycleEventObserver(ON_START)` pending-backup flush & expired share-image cleanup, and `NavHost` with custom slide/fade transitions. |
| `ui/screens/HomeScreen.kt` | Haze frosted-glass header with Emerald-Gold logo & backup status dot, Emerald gradient hero card with gold accent & `AnimatedContent` total, equal-width segmented filter bar (`All`/`Due`/`Paid`), smooth same-row inline expanding search (`BasicTextField` with `TextFieldState` & deferred query clear), `LedgerCard` list, Phosphor `Duotone` watermark empty states, and custom gradient FAB. |
| `ui/screens/LedgerDetailScreen.kt` | Haze glass top & bottom action bars, balance breakdown card (`onDueContainer`/`onPaidContainer` WCAG AA contrast + tap-to-dial / long-press-to-copy phone), filter pills, date-grouped timeline with chronological running balances, `DueBookPopoverMenu`, and animated `DueBookDialog` (kept composed with `visible` toggled). |
| `ui/screens/ProfileScreen.kt` | Haze glass top bar, profile editor (`DueBookTextField` + avatar picker), theme/sort pills, Google Drive auto-backup card, manual backup/restore buttons, animated `DueBookDialog` restore confirmation (retaining summary during exit), and disconnect action. |
| `ui/components/DueBookComponents.kt` | Shared custom fintech UI kit: `pressBounceClickable`, `dueBookGlass`, `DueBookButton`, `DueBookIconButton`, `DueBookCard`, `DueBookFilterPill`, `DueBookTextField` (`TextFieldState` + optional `interactionSource`), `DueBookDialog` (`DueBookMotion.DIALOG_*` fade+scale), `DueBookBottomSheet` (`UnstyledDrawer` with `statusBars ∪ ime` on `Viewport` and `navigationBars − ime` inside `Panel`), `DueBookPopoverMenu`, `DueBookMenuItem`, and `DueBookWatermarkEmptyState`. |
| `ui/components/AppIcons.kt` | 45 curated Phosphor Icons (`Regular`, `Bold`, `Duotone`) compiled directly as `ImageVector`s (~24 KB total, replacing both Material Icons and `material-icons-extended`). |
| `ui/components/CalculatorAmountSheet.kt` | `DueBookBottomSheet` for adding/editing entries using a single `CalcActiveField` focus state (non-IME focusable Amount box with sibling toggle button + `allowNoteAutoFocus` guard so `Note` never steals focus on open/close), `Note` `PressInteraction` auto-hide, custom keypad routed through `ExpressionEvaluator.appendKey()`, `Paid All`, timezone-safe `DatePickerDialog`, and animated Delete `DueBookDialog`. |
| `ui/components/LedgerEditorSheet.kt` | `DueBookBottomSheet` for creating/editing ledger accounts using `DueBookTextField` and `DueBookFilterPill` with opening-due expression evaluation (keyboard/nav insets handled centrally by `DueBookBottomSheet`). |
| `ui/components/CategoryVisuals.kt` | Maps `LedgerCategory` → Phosphor `Duotone` icon vector. |
| `ui/components/DueBookNotification.kt` | App-wide top Dynamic Pill Bubble notification bus & host (`DueBookNotifier`, `DueBookNotificationHost`) rendered above navigation using centralized `DueBookMotion.NOTIF_*` enter/exit durations (`420ms` enter / `360ms` exit) and swipe-up/tap dismiss. |
| `ui/components/ProfileAvatar.kt` | Avatar priority: local custom photo → Google `photoUrl` → monogram initial. |
| `ui/theme/` | `Color.kt` (single source of all hex values), `Theme.kt` (`LocalFinanceColors`, explicit light/dark `errorContainer`/`onErrorContainer`), `DesignTokens.kt` (`DueBookDimens` & `DueBookMotion` including `NAV_*`, `SEARCH_*`, `NOTIF_*`, `DIALOG_*`), `Type.kt` (4-weight `Plus Jakarta Sans` + `JetBrains Mono`). |
| `ui/viewmodel/` | `HomeViewModel.kt` (including `setSearchExpanded(expanded, clearQuery)` for smooth search collapse), `LedgerDetailViewModel.kt`, `ProfileViewModel.kt`. |
| `util/Money.kt` | Single source of truth for integer minor-unit (`Long` paisa) math, `HALF_UP` rounding, overflow-safe `addExact`/`subtractExact`, limits, and BDT formatting. |
| `util/ExpressionEvaluator.kt` | Exact `BigDecimal`-backed recursive-descent arithmetic parser (`+ - * / × ÷ − ()`) using `MathContext.DECIMAL64` intermediates, `appendKey()` standard calculator input guard (blocks leading/duplicate operators & multi-dots, replaces last operator on new operator), consecutive-operator rejection, `isIncomplete` single-trailing-operator flag, and final conversion via `Money.toPaisaOrNull`. |
| `util/Formatters.kt` | Date/time formatting, local ↔ UTC midnight `DatePicker` helpers, relative sync labels, and plain-text summary formatter. |
| `util/ShareImageGenerator.kt` | Off-screen `Canvas` + `Bitmap` generator for one-time branded PNG statement cards (`Total Due`/`Total Paid` with last entry timestamps, `Remaining Due` or rotated `PAID` stamp signature, logo & metadata) shared via `FileProvider` from `cacheDir/shared/` with automatic cleanup. |

## 3. UI Design System & Visual Tokens

- **Brand Palette (derived from the new Emerald-Gold logo):**
  - **Primary (Emerald Teal):** Light `#0E5A4C` (hero gradient `#12705F → #07423A`) | Dark `#5BC8B4`
  - **Secondary / Warning (Burnished Gold):** Light `#9A6712` | Dark `#E3B54F` / `#F3D27A`
  - **Neutrals:** Light Warm Ivory (`#F7F5EF` / `#FFFFFF`) | Dark Obsidian Pine (`#081211` / `#0F1D1B`)
  - **Semantic Due (Crimson Rose):** Light `#BE123C` / `#FDECEF` / `#881337` | Dark `#FB7185` / `#2E161C` / `#FECDD3`
  - **Semantic Paid (True Leaf Green):** Light `#15803D` / `#E3F6EA` / `#14532D` | Dark `#4ADE80` / `#102B1C` / `#BBF7D0`
  - **Destructive / Error (explicit in both modes):** Solid action `#B42318` + `#FFFFFF`; Light container `#FEECEB`/`#7A1410`, Dark container `#2C1517`/`#FECACA`.
  - All 42 theme contrast pairs pass **WCAG AA (`>= 4.5:1`)**.
- **Tokens (`DesignTokens.kt`):**
  - Icons: `IconSmall = 16.dp`, `IconMedium = 18.dp`, `IconLarge = 22.dp`
  - Controls: `ChipHeight = 36.dp`, `ButtonHeight = 44.dp`, `TextFieldMinHeight = 50.dp`, `FabSize = 52.dp`
  - Radii: `10.dp` (small), `12.dp` (controls/inputs), `16.dp` (cards), `24.dp` (sheets/dialogs)
- **Typography (`Type.kt`):** Static 4-weight TTFs (`400/500/600/700`) for both `Plus Jakarta Sans` and `JetBrains Mono` in `app/src/main/res/font/`.
- **App Icons:** Adaptive launcher icons (`mipmap-*`) with Android 13+ Material You monochrome layer (`drawable/ic_launcher_monochrome.xml`) and compressed in-app logo (`drawable/img_duebook_logo.png`, 61 KB).

## 4. Core Engineering Invariants

1. **No blocking offline deadlocks:** All Drive HTTP calls use `HttpURLConnection` with `10s` connect / `20s` read timeouts inside `Dispatchers.IO`.
2. **No lost concurrent edits during backup:** `DueBookRepository` increments an `AtomicLong` `dataVersion` on every local mutation and re-schedules backup if mutated mid-flight.
3. **Targeted profile metadata updates:** Backup completion and Google account changes use targeted SQL `UPDATE` queries in `DueBookDao`.
4. **No accidental cascade wipes:** Never use `OnConflictStrategy.REPLACE` on parent tables (`ledgers`); use `@Insert`, `@Upsert`, or targeted `UPDATE`.
5. **Transaction-safe totals & limits:** All ledger/entry mutations and restores run inside `database.withTransaction` with live SQL aggregation and limit checks.
6. **Explicit restore confirmation:** Connecting Google Drive never silently overwrites local data.
7. **OS backup disabled:** `android:allowBackup="false"` in `AndroidManifest.xml`.
8. **Single permanent identity:** `applicationId = "com.duebook.app"` paired with `my-upload-key.jks` (`upload` alias). Details live in `SIGNING_INFO.md`.

## 5. Build, Signing, R8 & Testing

- **Local release build (Windows):** `.\build-release.ps1` (or `-Clean`). Output copied to `.\DueBook-release.apk` and verified with `apksigner`.
- **Release optimizations:** `isMinifyEnabled = true`, `isShrinkResources = true`, `isCrunchPngs = true`, `enableV1Signing = false`, `enableV2Signing = true`, `dependenciesInfo { includeInApk = false }`.
- **ProGuard (`app/proguard-rules.pro`):** Keeps `com.duebook.app.model.**`, `com.duebook.app.data.local.**`, and `RoomDatabase` constructors (`-dontrepackage` enabled for AGP 9.x compatibility).
- **Tests:** Run `.\gradlew.bat :app:testDebugUnitTest`.

## 6. Known Notes / Future Improvements

- `DueBookDatabase` currently uses `fallbackToDestructiveMigration(dropAllTables = true)` with `exportSchema = false` at `version = 3`. Before bumping schema to `version = 4`, add explicit Room `Migration` objects and consider setting `exportSchema = true`.
- `BackupSerializer.deserialize()` expects `schemaVersion = 2` integer paisa fields (`openingDuePaisa`, `amountPaisa`).
- `DueBookNotificationHost` sits inside the Activity `Box` above `NavHost` (above all screens, though modal `UnstyledDrawer`/`UnstyledDialog` windows draw above Activity content when open).

## 7. Rules for AI Coding Agents

- **Do not** re-introduce Firebase, `google-services`, `material-icons-extended`, or `Icons.Rounded.*` — add only needed Phosphor SVG vectors to `AppIcons.kt`.
- **Do not** hardcode `Color(0x...)` outside `Color.kt` or bypass `DueBookComponents` / `DueBookDimens` for UI controls.
- **Do not** commit `*.jks`, `keystore.properties`, `local.properties`, `oauth-client.json`, or `*.apk`.
- Keep all monetary math and formatting strictly in integer paisa via `util/Money.kt` (never `Double`/`Float`).
- Never use `OnConflictStrategy.REPLACE` on parent Room tables (`ledgers`); use `@Insert`, `@Upsert`, or targeted `UPDATE`.
- Any mutation affecting persisted user data must call `markPendingBackupIfConnectedLocked()` inside its Room transaction and `onLocalDataChanged()` immediately after.
- Keep `DueBookDialog` mounted and toggle its `visible` parameter (retain last displayed text/summary during exit) rather than wrapping it in `if (show) { DueBookDialog(visible = true, ...) }`, so open/close transitions always animate.
- Keep keyboard/system-bar inset handling centralized in `DueBookBottomSheet` (`Viewport` uses `WindowInsets.statusBars.union(WindowInsets.ime)` and inner content uses `WindowInsets.navigationBars.exclude(WindowInsets.ime)`). Never place `.imePadding()` inside `verticalScroll()`.
- Always verify changes with `.\gradlew.bat :app:testDebugUnitTest` and `.\gradlew.bat :app:minifyReleaseWithR8`.
