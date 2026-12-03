# SubRadar (`io.appfactory.subradar`)

**Radar d'abonnements, d'essais gratuits et de factures récurrentes hors ligne, sans connexion bancaire et avec analytique des dépenses.**

> **Langues :** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | **Français** | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

SubRadar est un gestionnaire d'abonnements et de factures récurrentes open source pour Android axé sur la confidentialité, conçu en Kotlin et Jetpack Compose avec une interface **Swiss Editorial Finance & Mint-Ink Ledger**. Suivez un nombre illimité d'abonnements, repérez les essais gratuits avant leur conversion, normalisez les devises étrangères hors ligne et estimez vos économies annuelles — sans jamais connecter de compte bancaire ni envoyer de données financières.

---

## Garantie de Confidentialité et Hors Ligne

- **Zéro connexion bancaire** : Ne demande jamais d'identifiants bancaires, de jetons Plaid ou d'accès à votre boîte mail.
- **Zéro permission Internet en FOSS** : La variante `foss` fonctionne 100 % hors ligne, sans analytique, sans traceur et sans Google Play Services.
- **Stockage sur l'appareil** : Abonnements, historique des hausses de prix, journaux de paiements et répartitions familiales restent en local dans Room SQLite et DataStore Preferences.

---

## Gratuit vs Pro

SubRadar inclut un **`Mode Aperçu Gratuit ↔ Pro`** directement dans **Paramètres**, vous permettant de tester toutes les fonctionnalités avancées Pro instantanément.

| Fonctionnalité | Gratuit | Pro (via Mode Aperçu) |
| :--- | :---: | :---: |
| Abonnements, factures et essais gratuits illimités hors ligne | Oui | Oui |
| Indicateurs de dépenses mensuelles et annuelles + barre par catégorie | Oui | Oui |
| Frise calendrier de renouvellement sur 30 jours + glisser pour payer | Oui | Oui |
| Support multidevise avec taux de change modifiables hors ligne | Oui | Oui |
| Alertes avant renouvellement et essai (`Marquer payé`, `Reporter 24h`, `Liste`) | Oui | Oui |
| Widget d'accueil Jetpack Glance et raccourcis d'application | Oui | Oui |
| Export CSV des abonnements | Oui | Oui |
| **Simulateur d'économies annuelles What-If** (résiliations + passage à l'annuel) | Aperçu | **Complet** |
| **Suivi des hausses de prix** avec badges de `%` d'inflation cumulée | Résumé | **Complet** |
| **Partage de places familiales/communes** avec suivi des remboursements | — | **Complet** |
| **Coffre local chiffré AES-256-GCM** + **Rapports annuels PDF et CSV** | — | **Complet** |

---

## Variantes de Distribution (`foss` vs `play`)

| Variante | Canaux cibles | Firebase / GMS / Cloud | Compilation reproductible |
| :--- | :--- | :--- | :--- |
| `foss` | F-Droid, IzzyOnDroid, GitHub Releases | Aucun (100 % open source et hors ligne) | `dependenciesInfo` supprimé |
| `play` | Google Play | Connexion optionnelle Google/E-mail, sauvegarde et synchro cloud (projet `maani-apps`, tenant `sub-radar-c4yr3`, base Firestore `sub-radar`), avec repli local automatique si non configuré | Release minifié R8 |

---

## Compiler depuis les Sources

```bash
# Formatage, analyse statique et tests unitaires/Robolectric
./gradlew spotlessCheck detekt testFossDebugUnitTest

# Compiler l'APK debug ou release 100 % open source
./gradlew assembleFossDebug
./gradlew assembleFossRelease

# Compiler l'APK/AAB de sortie Google Play
./gradlew assemblePlayRelease
```

---

## Points Clés d'Architecture

- **Moteur métier pur Kotlin** (`domain/engine/`) : `RecurrenceEngine` (conservation du jour d'ancrage mensuel sans dérive, intervalles personnalisés de N jours), `CurrencyNormalizer`, `BurnRateAnalyzer`, `SavingsSimulatorEngine`, `PriceHikeAnalyzer`, `SeatSplitterEngine`, `RenewalAlertPlanner`, `VaultCryptoEngine` (`PBKDF2WithHmacSHA256` + `AES/GCM/NoPadding`) et `BackupReportFormatter`.
- **Atouts natifs Android** :
  - `SubRadarWidget` (Jetpack Glance 7 jours & alertes d'essai)
  - `RenewalNotificationHelper` + `RenewalActionReceiver` (`Marquer payé` / `Reporter 24h` / `Liste de résiliation`)
  - Raccourcis statiques (`shortcuts.xml` : **Ajouter un essai gratuit** et **Ajouter un abonnement**)

Sous licence [Apache License 2.0](../../LICENSE).
