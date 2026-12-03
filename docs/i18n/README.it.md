# SubRadar (`io.appfactory.subradar`)

**Radar offline per abbonamenti, prove gratuite e spese ricorrenti senza login bancari, con analisi del burn rate.**

> **Lingue:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | **Italiano** | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

SubRadar è un tracker di abbonamenti e spese ricorrenti per Android open source e orientato alla privacy, progettato in Kotlin e Jetpack Compose con un'interfaccia nitida **Swiss Editorial Finance & Mint-Ink Ledger**. Tieni traccia di abbonamenti illimitati, intercetta le prove gratuite prima della conversione, normalizza le valute estere offline e calcola il risparmio annuo — tutto senza collegare conti bancari o caricare dati finanziari.

---

## Garanzia di Privacy e Funzionamento Offline

- **Zero login bancari**: Non richiede mai credenziali bancarie, token Plaid o accesso alla casella email.
- **Zero permesso Internet in FOSS**: La variante `foss` opera al 100% offline, senza analitiche, senza crash tracker e senza Google Play Services.
- **Persistenza sul dispositivo**: Abbonamenti, storico rincari, registri pagamenti e divisione posti risiedono localmente in Room SQLite e DataStore Preferences.

---

## Funzioni Gratis vs Pro

SubRadar include una **`Modalità Anteprima Gratis ↔ Pro`** integrata nelle **Impostazioni**, per esplorare e testare subito tutte le funzionalità Pro.

| Funzionalità | Livello Gratis | Pro (via Anteprima) |
| :--- | :---: | :---: |
| Abbonamenti, bollette e prove gratuite illimitati offline | Sì | Sì |
| KPI di spesa mensile e annuale + barra di ripartizione per categoria | Sì | Sì |
| Fascia calendario 30 giorni + scorri per registrare il pagamento | Sì | Sì |
| Supporto multivaluta con tassi FX offline modificabili | Sì | Sì |
| Avvisi pre-rinnovo e prova (`Segna pagato`, `Posticipa 24h`, `Checklist`) | Sì | Sì |
| Widget Home Jetpack Glance e scorciatoie app | Sì | Sì |
| Esportazione CSV degli abbonamenti | Sì | Sì |
| **Simulatore di risparmio annuale What-If** (disdette + passaggio annuale) | Anteprima | **Completo** |
| **Tracker rincari** con badge di `%` inflazione cumulativa | Conteggio | **Completo** |
| **Divisore posti famiglia/condivisi** con tracciamento saldi del ciclo | — | **Completo** |
| **Cassaforte locale cifrata AES-256-GCM** + **Report annuali PDF e CSV** | — | **Completo** |

---

## Varianti di Distribuzione (`foss` vs `play`)

| Variante | Canali target | Firebase / GMS / Cloud | Build riproducibile |
| :--- | :--- | :--- | :--- |
| `foss` | F-Droid, IzzyOnDroid, GitHub Releases | Nessuno (100% open source e offline) | `dependenciesInfo` rimosso |
| `play` | Google Play | Accesso opzionale Google/E-mail, backup e sync cloud (progetto `maani-apps`, tenant `sub-radar-c4yr3`, database Firestore `sub-radar`), con fallback locale automatico | Release minificato R8 |

---

## Compilare dai Sorgenti

```bash
# Esegui formattazione, analisi statica e test unitari/Robolectric
./gradlew spotlessCheck detekt testFossDebugUnitTest

# Compila APK debug o release 100% open source
./gradlew assembleFossDebug
./gradlew assembleFossRelease

# Compila APK/AAB release per Google Play
./gradlew assemblePlayRelease
```

---

## Punti Salienti dell'Architettura

- **Motore di dominio in Kotlin puro** (`domain/engine/`): `RecurrenceEngine` (mantenimento del giorno di ancoraggio mensile senza slittamenti, intervalli personalizzati di N giorni), `CurrencyNormalizer`, `BurnRateAnalyzer`, `SavingsSimulatorEngine`, `PriceHikeAnalyzer`, `SeatSplitterEngine`, `RenewalAlertPlanner`, `VaultCryptoEngine` (`PBKDF2WithHmacSHA256` + `AES/GCM/NoPadding`) e `BackupReportFormatter`.
- **Funzionalità native Android**:
  - `SubRadarWidget` (Jetpack Glance per rinnovi a 7 giorni e avvisi prova)
  - `RenewalNotificationHelper` + `RenewalActionReceiver` (`Segna pagato` / `Posticipa 24h` / `Checklist di disdetta`)
  - Scorciatoie statiche (`shortcuts.xml`: **Aggiungi prova gratuita** e **Aggiungi abbonamento**)

Distribuito sotto licenza [Apache License 2.0](../../LICENSE).
