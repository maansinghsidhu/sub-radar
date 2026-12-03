# SubRadar (`io.appfactory.subradar`)

**Offline-Radar für Abos, kostenlose Testphasen und wiederkehrende Rechnungen mit Burn-Rate-Analysen – ohne Bank-Login.**

> **Sprachen:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | **Deutsch** | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

SubRadar ist ein quelloffener, datenschutzorientierter Android-Abo-Tracker und Rechnungsmanager in Kotlin und Jetpack Compose im klaren **Swiss Editorial Finance & Mint-Ink Ledger**-Design. Verwalte unbegrenzt viele Abos, erkenne Testphasen vor der Umwandlung, rechne Fremdwährungen offline um und analysiere jährliche Einsparungen – ganz ohne Bankverbindung oder Upload von Finanzdaten.

---

## Datenschutz- & Offline-Garantie

- **Keine Bank-Logins**: Fragt niemals nach Bankzugangsdaten, Plaid-Tokens oder Postfach-Zugriff.
- **Keine Internetberechtigung in FOSS**: Der `foss`-Flavor läuft zu 100 % offline ohne Analysen, Crash-Tracker oder Google Play Services.
- **Lokale Speicherung**: Abos, Preissteigerungsverlauf, Zahlungsprotokolle und Haushaltsaufteilungen liegen lokal in Room SQLite und DataStore Preferences.

---

## Gratis vs. Pro-Funktionen

SubRadar enthält einen integrierten **`Gratis ↔ Pro Vorschau-Modus`** direkt in den **Einstellungen**, mit dem du alle Pro-Funktionen sofort testen kannst.

| Funktion | Gratis-Stufe | Pro (via Vorschau) |
| :--- | :---: | :---: |
| Unbegrenzte Offline-Abos, Rechnungen & Testabos | Ja | Ja |
| Monatliche & jährliche Burn-Rate-KPIs + Kategorieleiste | Ja | Ja |
| 30-Tage-Verlängerungskalender & Wischen zum Zahlungseintrag | Ja | Ja |
| Mehrwährungs-Unterstützung mit editierbaren Offline-Kursen | Ja | Ja |
| Alarme vor Verlängerung/Testende (`Bezahlt`, `24h schlummern`, `Checkliste`) | Ja | Ja |
| Jetpack Glance Startbildschirm-Widget & App-Shortcuts | Ja | Ja |
| CSV-Abo-Export | Ja | Ja |
| **What-If-Jahresspar-Simulator** (Kündigungen + Jahreswechsel) | Vorschau | **Voll** |
| **Preissteigerungs-Tracker** mit kumulativen Inflations-`%`-Badges | Anzahl | **Voll** |
| **Haushalts- & Familienplatz-Aufteiler** mit Zyklusabrechnung | — | **Voll** |
| **AES-256-GCM-verschlüsselter Tresor** + **Jährliche PDF- & CSV-Berichte** | — | **Voll** |

---

## Distributions-Flavors (`foss` vs `play`)

| Flavor | Zielkanäle | Firebase / GMS / Cloud-Sync | Reproduzierbar |
| :--- | :--- | :--- | :--- |
| `foss` | F-Droid, IzzyOnDroid, GitHub Releases | Keine (100 % Open Source & offline) | `dependenciesInfo` entfernt |
| `play` | Google Play | Optionales Google/E-Mail-Login, Cloud-Backup & Sync (`maani-apps`, Tenant `sub-radar-c4yr3`, Firestore `sub-radar`), automatischer Local-Preview-Fallback | R8 Release-minifiziert |

---

## Aus dem Quellcode bauen

```bash
# Formatierung, statische Analyse und Unit-/Robolectric-Tests ausführen
./gradlew spotlessCheck detekt testFossDebugUnitTest

# 100 % Open-Source Debug- oder Release-APK bauen
./gradlew assembleFossDebug
./gradlew assembleFossRelease

# Google Play Release APK/AAB bauen
./gradlew assemblePlayRelease
```

---

## Architektur-Highlights

- **Reine Kotlin-Domänen-Engine** (`domain/engine/`): `RecurrenceEngine` (Monatstag-Erhaltung ohne Drift, benutzerdefinierte N-Tage-Intervalle), `CurrencyNormalizer`, `BurnRateAnalyzer`, `SavingsSimulatorEngine`, `PriceHikeAnalyzer`, `SeatSplitterEngine`, `RenewalAlertPlanner`, `VaultCryptoEngine` (`PBKDF2WithHmacSHA256` + `AES/GCM/NoPadding`) und `BackupReportFormatter`.
- **Native Android-Stärken**:
  - `SubRadarWidget` (Jetpack Glance 7-Tage-Verlängerungen & Testabo-Alarme)
  - `RenewalNotificationHelper` + `RenewalActionReceiver` (`Bezahlt` / `24h schlummern` / `Kündigungs-Checkliste`)
  - Statische Launcher-Shortcuts (`shortcuts.xml`: **Gratis-Testabo hinzufügen** und **Abo hinzufügen**)

Lizenziert unter der [Apache License 2.0](../../LICENSE).
