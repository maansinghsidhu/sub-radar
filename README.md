# SubRadar (`io.appfactory.subradar`)

**Zero-bank-login offline subscription, free-trial, and recurring bill radar with burn-rate analytics.**

SubRadar is an open-source, privacy-first Android subscription tracker and recurring bill manager engineered in Kotlin and Jetpack Compose with a crisp **Swiss Editorial Finance & Mint-Ink Ledger** interface. Track unlimited subscriptions, catch free trials before they convert, normalize foreign currencies offline, and inspect annual savings — all without connecting a bank account or uploading financial records.

---

## Privacy & Offline Guarantee

- **Zero Bank Logins**: Never asks for Plaid, banking credentials, or email inbox scraping.
- **Zero Internet Permission in FOSS**: The `foss` flavor operates 100% offline with zero analytics, zero crash trackers, and zero Google Play Services.
- **On-Device Persistence**: Subscriptions, price-hike history, payment logs, and household seat splits live locally in Room SQLite and DataStore Preferences.

---

## Free vs Pro Features

SubRadar includes a built-in **`Free ↔ Pro Preview`** toggle in **Settings** (`BuildConfig.BILLING_ENABLED = false`) so every Free and Pro capability can be explored and tested locally.

| Capability | Free Tier | Pro (via Preview Toggle) |
| :--- | :---: | :---: |
| Unlimited offline subscriptions, bills & free trials | Yes | Yes |
| Monthly & Annual normalized burn-rate KPIs + category allocation bar | Yes | Yes |
| Kinetic 30-day renewal calendar strip & swipe-to-log-payment | Yes | Yes |
| Multi-currency support with editable offline FX rates | Yes | Yes |
| Pre-renewal & trial alerts (`Mark Paid`, `Snooze 24h`, `Cancel Checklist`) | Yes | Yes |
| Jetpack Glance Home Screen Widget & App Shortcuts | Yes | Yes |
| CSV subscription export | Yes | Yes |
| **What-If Annual Savings Simulator** (cancel combos + annual switch math) | Preview teaser | **Full** |
| **Price-Hike History Tracker** with cumulative inflation `%` badges | Summary count | **Full** |
| **Household & Shared-Plan Seat Splitter** with cycle settlement tracking | — | **Full** |
| **AES-256-GCM Encrypted Local Vault** + **Annual Expense PDF & CSV Reports** | — | **Full** |

---

## Distribution Flavors (`foss` vs `play`)

| Flavor | Target Channels | Firebase / GMS | Reproducible Build |
| :--- | :--- | :--- | :--- |
| `foss` | F-Droid, IzzyOnDroid, GitHub Releases | None (100% open source) | `dependenciesInfo` stripped |
| `play` | Google Play | Strictly isolated under `src/play/` (with local preview fallback when unconfigured) | Release R8 minified |

---

## Build From Source

```bash
# Run formatting, static analysis, and unit/Robolectric tests
./gradlew spotlessCheck detekt testFossDebugUnitTest

# Build 100% open-source debug or release APK
./gradlew assembleFossDebug
./gradlew assembleFossRelease

# Build Google Play release APK/AAB
./gradlew assemblePlayRelease
```

---

## Architecture Highlights

- **Pure-Kotlin Domain Engine** (`domain/engine/`): `RecurrenceEngine` (calendar anchor day-of-month preservation without drift, custom N-day intervals), `CurrencyNormalizer`, `BurnRateAnalyzer`, `SavingsSimulatorEngine`, `PriceHikeAnalyzer`, `SeatSplitterEngine`, `RenewalAlertPlanner`, `VaultCryptoEngine` (`PBKDF2WithHmacSHA256` + `AES/GCM/NoPadding`), and `BackupReportFormatter`.
- **Native Android Superpowers**:
  - `SubRadarWidget` (Jetpack Glance 7-day renewals & trial alerts)
  - `RenewalNotificationHelper` + `RenewalActionReceiver` (`Mark Paid` / `Snooze 24h` / `Cancel Checklist`)
  - Static launcher shortcuts (`shortcuts.xml`: **Add Free Trial** and **Add Subscription**)

Licensed under the [Apache License 2.0](LICENSE).
