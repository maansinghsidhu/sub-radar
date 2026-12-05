# SubRadar — Privacy Policy

**Last Updated:** 2026-12-03 · **Package IDs:** `com.subradar` (Google Play) · `io.appfactory.subradar` (FOSS)

> **Languages:** English | [Español](docs/i18n/PRIVACY_POLICY.es.md) | [Português (Brasil)](docs/i18n/PRIVACY_POLICY.pt-BR.md) | [Français](docs/i18n/PRIVACY_POLICY.fr.md) | [Deutsch](docs/i18n/PRIVACY_POLICY.de.md) | [Italiano](docs/i18n/PRIVACY_POLICY.it.md) | [日本語](docs/i18n/PRIVACY_POLICY.ja.md) | [한국어](docs/i18n/PRIVACY_POLICY.ko.md) | [简体中文](docs/i18n/PRIVACY_POLICY.zh-CN.md) | [हिन्दी](docs/i18n/PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](docs/i18n/PRIVACY_POLICY.id.md) | [Türkçe](docs/i18n/PRIVACY_POLICY.tr.md) | [العربية](docs/i18n/PRIVACY_POLICY.ar.md)

## 1. Zero Bank Logins & On-Device Ledger First
SubRadar stores your subscriptions, trial alerts, payment logs, FX rates, and household seat splits **100% locally on your device** in Room SQLite and DataStore Preferences. SubRadar never asks for banking credentials, Plaid tokens, or email inbox scraping access.

## 2. Zero Ads & Zero Trackers
SubRadar contains **no advertising SDKs**, **no behavioral analytics**, and **no third-party tracking libraries**.

## 3. Open-Source Offline Mode (`foss` Flavor)
The open-source `foss` build (distributed on F-Droid, IzzyOnDroid, and GitHub Releases) declares **zero `INTERNET` permission** and contains zero Google Play Services or Firebase SDKs. Your ledger and exports stay exclusively on your device.

## 4. Optional Cloud Sync (`play` Flavor)
Account sign-in is strictly optional. If you choose to sign in with Google or Email/Password in the Google Play build, your ledger backup and preferences are synced under your private user ID inside SubRadar's isolated Firebase tenant (`sub-radar-c4yr3`) and named Firestore database (`sub-radar`). You can log out with one tap or permanently delete your cloud account and synced backups anytime from **Settings**.

## 5. Local Storage Control & Data Portability
You have full control over your data at all times:
- Export your subscriptions or annual expense summaries as CSV, printable PDF, or **AES-256-GCM encrypted vault** files directly from the app.
- Clear cached export files or wipe all local subscriptions with one tap.
- Permanently delete your cloud account directly inside **Settings**.

## 6. Informational Financial Estimates
Burn-rate totals, offline currency conversions, and What-If annual savings simulations are informational estimates based on the subscription amounts and exchange rates you configure. You are responsible for keeping passwords and backups for encrypted vault files.
