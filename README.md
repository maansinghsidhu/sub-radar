# SubRadar (`io.appfactory.subradar`)

![SubRadar Feature Graphic](fastlane/metadata/android/en-US/images/featureGraphic.png)

<!-- SCREENSHOTS:START -->
## Screenshots

| Radar Dashboard | Trial Cancellation Checklist | Bills Ledger | Pro Intelligence Lab |
| :---: | :---: | :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/01.png" width="210" alt="SubRadar Radar Dashboard" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/02.png" width="210" alt="SubRadar Trial Cancellation Checklist" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/03.png" width="210" alt="SubRadar Bills Ledger" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/04.png" width="210" alt="SubRadar Pro Intelligence Lab" /> |
<!-- SCREENSHOTS:END -->

**Zero-bank-login offline subscription, free-trial, and recurring bill radar with burn-rate analytics.**

[App Website](https://maansinghsidhu.github.io/northfield-software-ltd/apps/sub-radar.html) · [GitHub Releases (FOSS APK)](https://github.com/maansinghsidhu/sub-radar/releases)

> **Languages:** English | [Español](docs/i18n/README.es.md) | [Português (Brasil)](docs/i18n/README.pt-BR.md) | [Français](docs/i18n/README.fr.md) | [Deutsch](docs/i18n/README.de.md) | [Italiano](docs/i18n/README.it.md) | [日本語](docs/i18n/README.ja.md) | [한국어](docs/i18n/README.ko.md) | [简体中文](docs/i18n/README.zh-CN.md) | [हिन्दी](docs/i18n/README.hi.md) | [Bahasa Indonesia](docs/i18n/README.id.md) | [Türkçe](docs/i18n/README.tr.md) | [العربية](docs/i18n/README.ar.md)

SubRadar is an open-source, privacy-first Android subscription tracker and recurring bill manager engineered in Kotlin and Jetpack Compose with a crisp **Swiss Editorial Finance & Mint-Ink Ledger** interface. Track unlimited subscriptions, catch free trials before they convert, normalize foreign currencies offline, and inspect annual savings — all without connecting a bank account or uploading financial records.

---

## Privacy & Offline Guarantee

- **Zero Bank Logins**: Never asks for Plaid, banking credentials, or email inbox scraping.
- **Zero Internet Permission in FOSS**: The `foss` flavor operates 100% offline with zero analytics, zero crash trackers, and zero Google Play Services.
- **On-Device Persistence**: Subscriptions, price-hike history, payment logs, and household seat splits live locally in Room SQLite and DataStore Preferences.

---

## Free vs Pro Features

SubRadar includes a built-in **`Free ↔ Pro Preview Mode`** right in **Settings**, allowing you to explore and test all Pro intelligence capabilities instantly.

| Capability | Free Tier | Pro (via Preview Mode) |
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

| Flavor | Target Channels | Firebase / GMS / Cloud Sync | Reproducible Build |
| :--- | :--- | :--- | :--- |
| `foss` | F-Droid, IzzyOnDroid, GitHub Releases | None (100% open source & offline) | `dependenciesInfo` stripped |
| `play` | Google Play | Optional Google/Email Sign-In, Cloud Backup & Sync (connected to `maani-apps` Firebase project, `sub-radar-c4yr3` Identity Platform tenant, and `sub-radar` Firestore database), with local preview fallback when unconfigured | Release R8 minified |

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
