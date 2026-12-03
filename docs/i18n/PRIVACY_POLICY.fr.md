# SubRadar — Politique de Confidentialité

**Dernière mise à jour :** 2026-12-03 · **ID du paquet :** `io.appfactory.subradar`

> **Langues :** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | **Français** | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Zéro Connexion Bancaire et Stockage Local d'Abord
SubRadar enregistre vos abonnements, alertes d'essai, journaux de paiement, taux de change et partages familiaux **100 % localement sur votre appareil** via Room SQLite et DataStore Preferences. SubRadar ne demande jamais d'identifiants bancaires, de jetons Plaid ou d'accès à votre messagerie.

## 2. Zéro Publicité et Zéro Traceur
SubRadar ne contient **aucun SDK publicitaire**, **aucune analytique comportementale** et **aucune bibliothèque de suivi tierce**.

## 3. Mode Hors Ligne Open Source (Variante `foss`)
La compilation open source `foss` (distribuée sur F-Droid, IzzyOnDroid et GitHub Releases) déclare **zéro permission `INTERNET`** et ne contient ni Google Play Services ni SDK Firebase. Votre registre et vos exports restent exclusivement sur votre appareil.

## 4. Synchronisation Cloud Optionnelle (Variante `play`)
La connexion est strictement optionnelle. Si vous choisissez de vous connecter avec Google ou E-mail/Mot de passe dans l'édition Google Play, votre sauvegarde et vos préférences sont synchronisées sous votre identifiant privé dans le tenant isolé SubRadar (`sub-radar-c4yr3`) et la base Firestore (`sub-radar`). Vous pouvez vous déconnecter en un clic ou supprimer définitivement votre compte cloud à tout moment depuis **Paramètres**.

## 5. Contrôle du Stockage Local et Portabilité
Vous gardez un contrôle total sur vos données à tout moment :
- Exportez vos abonnements ou bilans annuels en CSV, PDF imprimable ou **coffre chiffré AES-256-GCM** directement depuis l'application.
- Videz le cache d'exportation ou effacez tous les abonnements locaux en un geste.
- Supprimez définitivement votre compte cloud directement depuis **Paramètres**.

## 6. Estimations Financières à Titre Informatif
Les totaux de dépenses, conversions de devises hors ligne et simulations d'économies annuelles sont des estimations informatives basées sur les montants et taux que vous saisissez. Vous êtes responsable de la conservation des mots de passe et sauvegardes de vos fichiers chiffrés.
