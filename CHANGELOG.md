# Changelog

All notable changes to **DueBook** are documented in this file.

## [2.1] — 2026-12-27 (`versionCode = 4`)

### Added
- **App & Updates** card in Profile & Settings showing the current app version, a manual **Check for Updates** button linking to GitHub Releases, and a **Privacy Policy** link.
- Tag-triggered GitHub Actions workflow (`.github/workflows/release.yml`) and `release.ps1` script for automated testing, signed APK building, and GitHub Release publishing.

## [2.0] — 2026-12-27 (`versionCode = 3`)

### Added
- Exact paisa-based integer monetary math (`Long` paisa) with live SQL-aggregated ledger totals and overflow protection.
- Normalized Room SQLite schema (`version = 3`) with cascading foreign keys and composite timeline indexes.
- Built-in `BigDecimal`-backed calculator sheet with expression validation, parentheses, decimals, and one-tap **Paid All**.
- Equal-width segmented filter bar (`All` / `Due` / `Paid`) with smooth same-row expanding inline search.
- Branded PNG statement card sharing with account metadata, timestamps, remaining balance, and rotated **PAID** stamp.
- Global top Dynamic Pill notification bus with swipe-up and tap-to-dismiss.
- Light / Dark / System theme support using Obsidian Pine & Emerald-Gold brand tokens (42/42 WCAG AA pairs verified).
- Private Google Drive `appDataFolder` auto-backup (`schemaVersion = 2`) with explicit restore confirmation.
- Unit test suite covering money math, expression evaluation, ledger models, notifier, repository, share images, and ViewModels.

### Improved
- Upgraded dependencies to latest compatible versions (Kotlin 2.5, AGP 9.5, Gradle 9.9, Room 2.8, Compose Unstyled 2.11, Haze 2.3).
- Improved dialog transitions, calculator focus handling, and keyboard/system-bar inset behavior.
- Added R8 full minification, resource shrinking, PNG crunching, and V2 APK signing.
