# SubRadar — Datenschutzerklärung

**Stand:** 2026-12-03 · **Paket-ID:** `io.appfactory.subradar`

> **Sprachen:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | **Deutsch** | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Keine Bank-Logins & Lokales Buch zuerst
SubRadar speichert deine Abos, Testabo-Alarme, Zahlungsprotokolle, Wechselkurse und Haushaltsaufteilungen **100 % lokal auf deinem Gerät** in Room SQLite und DataStore Preferences. SubRadar fragt niemals nach Bankzugangsdaten, Plaid-Tokens oder E-Mail-Postfach-Zugriff.

## 2. Keine Werbung & Keine Tracker
SubRadar enthält **keine Werbe-SDKs**, **keine Verhaltensanalysen** und **keine Tracking-Bibliotheken von Drittanbietern**.

## 3. Open-Source-Offline-Modus (`foss`-Flavor)
Der Open-Source-Build `foss` (über F-Droid, IzzyOnDroid und GitHub Releases) deklariert **keine `INTERNET`-Berechtigung** und enthält weder Google Play Services noch Firebase-SDKs. Dein Finanzbuch und alle Exporte verbleiben ausschließlich auf deinem Gerät.

## 4. Optionale Cloud-Synchronisierung (`play`-Flavor)
Die Anmeldung ist streng optional. Wenn du dich in der Google-Play-Version mit Google oder E-Mail/Passwort anmeldest, werden dein Backup und deine Einstellungen unter deiner privaten ID im isolierten SubRadar-Tenant (`sub-radar-c4yr3`) und der Firestore-Datenbank (`sub-radar`) gespeichert. Du kannst dich jederzeit mit einem Tippen abmelden oder dein Cloud-Konto samt Backups in den **Einstellungen** dauerhaft löschen.

## 5. Kontrolle über lokale Speicherung & Datenportabilität
Du behältst jederzeit volle Kontrolle über deine Daten:
- Exportiere Abos oder Jahresausgabenberichte als CSV, druckbares PDF oder **AES-256-GCM-verschlüsselten Tresor** direkt aus der App.
- Leere den Export-Cache oder lösche alle lokalen Abos mit einem Tippen.
- Lösche dein Cloud-Konto dauerhaft direkt in den **Einstellungen**.

## 6. Informative Finanzschätzungen
Burn-Rate-Summen, Offline-Währungsumrechnungen und What-If-Einsparsimulationen sind informative Schätzungen auf Basis der von dir eingegebenen Beträge und Kurse. Du bist selbst für die sichere Aufbewahrung von Passwörtern und Backups verschlüsselter Tresordateien verantwortlich.
