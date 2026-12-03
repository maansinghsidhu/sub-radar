# SubRadar — Informativa sulla Privacy

**Ultimo aggiornamento:** 2026-12-03 · **ID pacchetto:** `io.appfactory.subradar`

> **Lingue:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | **Italiano** | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Zero Login Bancari e Registro Locale Prima di Tutto
SubRadar memorizza abbonamenti, avvisi di prova, registri dei pagamenti, tassi di cambio e quote familiari **al 100% localmente sul tuo dispositivo** in Room SQLite e DataStore Preferences. SubRadar non richiede mai credenziali bancarie, token Plaid o accesso alla tua posta elettronica.

## 2. Zero Pubblicità e Zero Tracker
SubRadar non contiene **alcun SDK pubblicitario**, **alcuna analitica comportamentale** e **alcuna libreria di tracciamento di terze parti**.

## 3. Modalità Offline Open Source (Variante `foss`)
La build open source `foss` (distribuita su F-Droid, IzzyOnDroid e GitHub Releases) dichiara **zero permessi `INTERNET`** e non include Google Play Services né SDK Firebase. Il registro e i file esportati restano esclusivamente sul dispositivo.

## 4. Sincronizzazione Cloud Opzionale (Variante `play`)
L'accesso all'account è strettamente facoltativo. Se scegli di accedere con Google o E-mail/Password nella build Google Play, il backup del registro e le preferenze vengono sincronizzati sotto il tuo ID utente privato nel tenant Firebase isolato di SubRadar (`sub-radar-c4yr3`) e nel database Firestore (`sub-radar`). Puoi uscire con un tocco o eliminare definitivamente l'account cloud in qualsiasi momento dalle **Impostazioni**.

## 5. Controllo dell'Archiviazione Locale e Portabilità
Hai sempre il pieno controllo sui tuoi dati:
- Esporta abbonamenti o riepiloghi annuali delle spese in CSV, PDF stampabile o **cassaforte cifrata AES-256-GCM** direttamente dall'app.
- Svuota i file temporanei della cache di esportazione o cancella tutti gli abbonamenti locali con un tocco.
- Elimina definitivamente il tuo account cloud direttamente dalle **Impostazioni**.

## 6. Stime Finanziarie Informative
I totali di spesa, le conversioni valutarie offline e le simulazioni di risparmio annuale What-If sono stime informative basate sugli importi e sui tassi configurati da te. Sei responsabile della conservazione delle password e dei backup per i file cifrati della cassaforte.
