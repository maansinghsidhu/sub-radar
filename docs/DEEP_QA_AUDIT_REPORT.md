# SubRadar (`com.subradar` / `io.appfactory.subradar`) — Deep QA Button, Feature & 13-Language Visual Audit Report

**Audit Date**: 2026-12-07
**Branch**: `feat/deep-qa-button-i18n-audit`
**Pull Request**: https://github.com/maansinghsidhu/sub-radar/pull/8
**Final Verified Commit**: `0c278d5`
**Final Green GitHub Actions Run**: https://github.com/maansinghsidhu/sub-radar/actions/runs/47728914353
**Artifact Archive Verified**: `ci-review-artifacts-47728914353` (41 button screenshots, 26 i18n screenshots, `buttons_contact_sheet.png`, `i18n_contact_sheet.png`, `maestro-run.mp4`, FOSS & Play release APKs)

---

## 1. CI Verification Summary (100% Real Execution, Zero Stubs)

| Gate | Command / Job | Result | Duration |
| :--- | :--- | :--- | :--- |
| **i18n Static Validator** | `python scripts/validate_i18n.py sub-radar` | `[PASS]` (13/13 locales, 0 missing keys, 0 format errors, 0 English leftovers) | Local script |
| **Stage 1 — Static Analysis, Lint & Unit/Robolectric Tests** | `./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest --no-daemon` | **PASSED** | `3m 59s` |
| **Dual-Flavor R8 Release Build + FOSS APK Purity** | `assembleFossRelease assemblePlayRelease assembleFossDebug` + DEX/AAPT2 permission scan | **PASSED** (0 Firebase/GMS/Play Core classes, no `INTERNET` permission in FOSS APK) | Stage 2 |
| **KVM API 33 Emulator — Maestro E2E Flow 1** | `.maestro/launch-and-add-subscription.yaml` | **PASSED** (Screenshots `01`–`08`) | `2m 1s` |
| **KVM API 33 Emulator — Maestro E2E Flow 2** | `.maestro/pro-preview-and-savings-sim.yaml` | **PASSED** (Screenshots `20`–`32`) | `1m 19s` |
| **KVM API 33 Emulator — Maestro E2E Flow 3** | `.maestro/settings-and-plans-flow.yaml` | **PASSED** (Screenshots `33`–`41`) | `1m 50s` |
| **KVM API 33 Emulator — Maestro E2E Flow 4** | `.maestro/trial-countdown-and-calendar.yaml` | **PASSED** (Screenshots `09`–`19`) | `1m 15s` |
| **KVM API 33 Emulator — 13-Locale Sweep** | Per-app `cmd locale set-app-locales` + `.github/scripts/maestro-nav-settings.yaml` + `logcat` crash scan | **PASSED** (13/13 locales, 26/26 PNGs, 0 `FATAL EXCEPTION`s) | Stage 2 |

---

## 2. Visual Verification of Every Button & Flow (41 Real Emulator Screenshots + `buttons_contact_sheet.png`)

All controls listed in [BUTTON_AUDIT_MATRIX.md](./BUTTON_AUDIT_MATRIX.md) were executed against the compiled FOSS debug APK on the GitHub Actions KVM API 33 emulator and visually verified via screenshot inspection:

| Screenshot | Flow | Controls Exercised | Visually Verified Functional Result |
| :--- | :--- | :--- | :--- |
| `01_radar_home.png` | `launch-and-add-subscription` | Cold start (`clearState: true`), Radar HUD | Monthly burn `$158.91/mo`, category breakdown bar, `2 TRIALS EXPIRING SOON`, 30-day renewal strip, `Figma Professional` & `Spotify Family` cards rendered cleanly. |
| `02_radar_annual_burn.png` | `launch-and-add-subscription` | `toggle_burn_period` | KPI switched from `MONTHLY BURN LEDGER` to `ANNUALIZED COMMITMENT` (`$1,906.95/yr`) and toggled back cleanly. |
| `03_radar_filter_trials.png` | `launch-and-add-subscription` | `radar_filter_TRIALS_ONLY` | Filtered list to free-trial entries (`Figma Professional`, `Claude Pro`). |
| `04_radar_filter_7days.png` | `launch-and-add-subscription` | `radar_filter_SEVEN_DAYS` | Filtered upcoming renewals to 7-day window (`Figma Professional`, `Spotify Family`, `Claude Pro`, `Roastery Bean Drop`). |
| `05_editor_validation_error.png` | `launch-and-add-subscription` | `fab_add_subscription`, `btn_save_subscription` | Blank save blocked cleanly; red validation message `"Enter a valid service name and positive amount."` displayed above modal action bar. |
| `06_editor_preset_applied.png` | `launch-and-add-subscription` | Horizontal preset scroll, `editor_preset_tpl-chatgpt` | Populated `ChatGPT Plus`, amount `20.0`, category `Cloud`, cycle `Monthly`. |
| `07_editor_full_options.png` | `launch-and-add-subscription` | `editor_currency_EUR`, `editor_category_PRODUCTIVITY`, `switch_free_trial` toggle, `editor_cycle_CUSTOM_DAYS` / `MONTHLY`, `editor_reminder_7d`, `btn_seats_plus` / `minus`, `btn_add_checklist_step` | `EUR` & `Productivity` active, lead time `7d`, seats adjusted (`2 -> 1`), cancellation step `"1. Turn off auto-renew"` added cleanly. |
| `08_bills_search_added.png` | `launch-and-add-subscription` | `btn_save_subscription`, `nav_bills`, `bills_search_input` | `ChatGPT Plus` saved to Room DB (`€20.00/mo · ≈ $21.74/mo`) and matched immediately via Bills live search. |
| `09_radar_calendar_filtered.png` | `trial-countdown-and-calendar` | `calendar_day_2`, `radar_strip_filtered` | Day `9` selected in 30-day calendar strip (`FILTERED: DEC 9 · CLEAR`), scoping list to `Figma Professional`; clear pill restored full list. |
| `10_detail_trial_checklist.png` | `trial-countdown-and-calendar` | `urgent_trial_banner`, `detail_checklist_cb_0` | Urgent banner opened `Figma Professional` detail sheet; first cancellation checklist step checked cleanly. |
| `11_radar_after_snooze.png` | `trial-countdown-and-calendar` | `detail_snooze` | Snackbar `"Snoozed Figma Professional by 24h"` displayed and renewal date updated cleanly (`Dec 9` -> `Dec 10`). |
| `12_bills_status_trials.png` | `trial-countdown-and-calendar` | `nav_bills`, `bills_status_FREE_TRIAL` | Bills status filter scoped list to active trials (`Figma Professional`, `Claude Pro`). |
| `13_bills_category_streaming.png` | `trial-countdown-and-calendar` | `bills_status_ALL`, `bills_cat_STREAMING` | Category filter chip scoped list cleanly to Streaming subscriptions (`Spotify Family`, `Netflix Standard`). |
| `14_bills_quick_pick_sheet.png` | `trial-countdown-and-calendar` | `bills_quick_pick_tpl-youtube`, `btn_cancel_subscription` | Quick-pick template chip opened `Add Subscription or Trial` pre-populated with `YouTube Premium` (`13.99`, annual `139.99`). |
| `15_detail_netflix.png` | `trial-countdown-and-calendar` | `bills_search_input` (`"Netflix"`), `sub_card_*` | Opened `Netflix Standard` detail ledger card showing `$15.49/mo`, checklist, price-hike teaser, and payment log history. |
| `16_detail_paused.png` | `trial-countdown-and-calendar` | `detail_pause_resume` | Toggled status cleanly from `Active` to `Paused`, button updated to `Resume`. |
| `17_bills_edited_price.png` | `trial-countdown-and-calendar` | `detail_edit`, `input_sub_amount` (`17.99`), `btn_save_subscription` | SnackBar `"Saved Netflix Standard"` and card updated to `$17.99/mo`. |
| `18_bills_marked_paid.png` | `trial-countdown-and-calendar` | `btn_paid_*` | SnackBar `"Logged payment for Netflix Standard"`, due date advanced to next billing cycle (`Jan 16`). |
| `19_bills_deleted_sub.png` | `trial-countdown-and-calendar` | `sub_card_*`, `detail_delete` | SnackBar `"Subscription removed"` and empty search state (`No matching subscriptions`) rendered cleanly. |
| `20_pro_lab_free_teaser.png` | `pro-preview-and-savings-sim` | `nav_pro_lab` | Free-tier Pro Intelligence Lab teaser showed live computed annual savings quote (`$178.80/yr`) and `View Pro` / `Explore Pro Plans` CTAs. |
| `21_plans_modal.png` | `pro-preview-and-savings-sim` | `btn_explore_pro_plans` | `SubRadar Plans` modal displayed Free vs Pro comparison table and Monthly (`$2.99`), Annual (`$19.99`, Save 44%), Lifetime (`$39.99`) cards. |
| `22_plans_preview_dialog.png` | `pro-preview-and-savings-sim` | `plan_option_MONTHLY`, `btn_upgrade_plan` | Pre-billing `SubRadar Pro (Monthly Pro)` dialog opened cleanly with working `Preview Pro Now` button. |
| `23_plans_pro_active.png` | `pro-preview-and-savings-sim` | `btn_preview_pro_now` | `PRO` tier unlocked; top badge updated to `PRO`, snackbar `"Pro Preview enabled"`, plan badge updated to `PRO PLAN ACTIVE`. |
| `24_pro_simulator_cancelled.png` | `pro-preview-and-savings-sim` | `btn_plans_back`, `sim_cancel_*`, `sim_annual_*`, `sim_discount_slider` | Live what-if savings simulated cleanly across subscription rows with updated annualized breakdown. |
| `25_pro_simulator_reset.png` | `pro-preview-and-savings-sim` | `btn_sim_reset` | Simulated savings reset cleanly to baseline `$0.00/yr saved` and all checkboxes unchecked. |
| `26_pro_price_hikes.png` | `pro-preview-and-savings-sim` | `pro_tab_inflation` | Cumulative inflation tracker displayed `+29.10%` (`Netflix Standard`), `+17.66%` (`Spotify Family`), localized prices & dates. |
| `27_pro_hike_detail.png` | `pro-preview-and-savings-sim` | `hike_card_*` | Clicking inflation card opened full `SubscriptionDetailSheet` displaying timeline of historical price changes & payment logs. |
| `28_pro_seat_splitter.png` | `pro-preview-and-savings-sim` | `pro_tab_seats` | Shared-plan seat splitter displayed `$19.99/mo` split with settled/owed chips (`$10.00` owed) and member rows. |
| `29_pro_seat_added.png` | `pro-preview-and-savings-sim` | `input_seat_member_name`, `btn_add_seat_member`, `seat_toggle_*` | Added `Taylor` to Room DB (`Added Taylor to plan split`), recomputed shares to `25.0% · $5.00/cycle`, toggled settlement status (`$15.00` owed). |
| `30_pro_reports_vault.png` | `pro-preview-and-savings-sim` | `pro_tab_reports` | Annual Expense Report (`$1,906.95`, 4 logged payments `$113.60`), CSV/PDF export buttons, and AES-256-GCM Encrypted Vault form displayed cleanly. |
| `31_pro_vault_encrypted.png` | `pro-preview-and-savings-sim` | `input_vault_password`, `btn_encrypt_vault` | Encrypted database backup JSON generated with PBKDF2-HMAC-SHA256 + AES-256-GCM; IME cleared cleanly when returning from ShareSheet, revealing `Load Preview`. |
| `32_pro_vault_restored.png` | `pro-preview-and-savings-sim` | `btn_load_vault_preview`, `btn_decrypt_restore_vault` | Encrypted vault JSON loaded into preview box, decrypted with password, and restored (`"Restored 9 subscriptions from vault"`). |
| `33_settings_top.png` | `settings-and-plans-flow` | `nav_settings`, `btn_open_local_vault`, `btn_manage_subscription` | `100% OFFLINE LEDGER · FOSS`, `SUBSCRIPTION & PLAN`, and `BASE CURRENCY & OFFLINE FX` (`USD`, `EUR`, `GBP` prioritized first) rendered cleanly. |
| `34_settings_currency_eur.png` | `settings-and-plans-flow` | `base_currency_EUR` | Base currency chip switched cleanly to `EUR (€)`. |
| `35_settings_fx_edited.png` | `settings-and-plans-flow` | `edit_fx_EUR`, `input_fx_rate` (`0.95`), `btn_save_fx_rate` | Offline USD quote updated live to `EUR: 0.95` in UI & Room DB; `btn_reset_fx` later restored `EUR: 0.92`. |
| `36_settings_alerts.png` | `settings-and-plans-flow` | `settings_reminder_7d`, `switch_notifications`, `btn_run_alert_check` | Alert lead time switched to `7d`, notification switch toggled cleanly, immediate evaluation triggered without crash. |
| `37_settings_dark_mode.png` | `settings-and-plans-flow` | `dark_mode_DARK`, `dark_mode_LIGHT` | High-contrast Swiss Dark theme applied cleanly across all cards, chips, switches, and navigation bar. |
| `38_settings_language_picker.png` | `settings-and-plans-flow` | `card_app_language`, `btn_cancel_language` | 13-language modal dialog displayed native autonyms (`System Default`, `English` .. `العربية`) with clean scrolling and close handling. |
| `39_settings_privacy_dialog.png` | `settings-and-plans-flow` | `btn_settings_privacy_local`, `btn_open_licenses`, `btn_legal_close` | Zero-tracker FOSS + optional Play cloud policy rendered cleanly; Open-Source Licenses dialog also verified in flow. |
| `40_settings_pro_preview_on.png` | `settings-and-plans-flow` | `developer_preview_toggle`, `pro_preview_switch`, `switch_dynamic_color`, `switch_haptics` | Material You dynamic ocean palette and `PRO PREVIEW UNLOCKED` badge toggled live; top app pill updated to `PRO`. |
| `41_radar_empty_state.png` | `settings-and-plans-flow` | `btn_clear_all_subscriptions`, `btn_confirm_destructive`, `nav_radar` | All subscriptions wiped (`"All subscriptions cleared"`), burn ledger reset to `$0.00/mo` (`0 active paid`), empty state + CTA rendered cleanly. |

---

## 3. All 13 Target Languages Visually Audited (26 Screenshots + `i18n_contact_sheet.png`)

Every locale was applied dynamically on the real API 33 KVM emulator using `adb shell cmd locale set-app-locales io.appfactory.subradar --locales <locale>`, force-stopped, relaunched, and checked across both `Radar` (`*_01_home.png`) and `Settings` (`*_02_settings.png`):

| Locale | Native / Region | Screenshots | Visual, Layout, Font, RTL & Translation Verdict |
| :--- | :--- | :--- | :--- |
| `en` | English (Default) | `en_01_home.png`, `en_02_settings.png` | **PASS** — Crisp Swiss-ledger typography, pluralized `"2 TRIALS EXPIRING SOON"`, clean hierarchy. |
| `es` | Español | `es_01_home.png`, `es_02_settings.png` | **PASS** — Full Spanish UI, zero untranslated strings, clean long-chip layout (`Todas las próximas`, `Pruebas gratuitas`, `Próximos 7...`). |
| `pt-BR` | Português (Brasil) | `pt-BR_01_home.png`, `pt-BR_02_settings.png` | **PASS** — Accurate Brazilian Portuguese (`2 TESTES PRESTES A VENCER`, `Razão de gasto mensal`, `Ajustes`), zero overflow. |
| `fr` | Français | `fr_01_home.png`, `fr_02_settings.png` | **PASS** — Fixed KPI header from truncated `REGISTRE MENSUEL DES DÉPE...` to `DÉPENSES MENSUELLES`, plural `"2 ESSAIS EXPIRENT BIENTÔT"`, clean alignment. |
| `de` | Deutsch | `de_01_home.png`, `de_02_settings.png` | **PASS** — Fixed bottom-navSettings label orphan wrap (`Einstellunge\nn` -> `Optionen` + single-line constraint), `2 TESTABOS LAUFEN BALD AB`, zero clipping. |
| `it` | Italiano | `it_01_home.png`, `it_02_settings.png` | **PASS** — Full Italian UI (`2 PROVE IN SCADENZA`, `Impostazioni` single-line bottom tab, clean date formatting `dic 9`). |
| `ja` | 日本語 | `ja_01_home.png`, `ja_02_settings.png` | **PASS** — CJK glyph rendering sharp (`サブレーダー`), localized weekday/month headers (`今日 7`, `水`, `12月 9`), clean button density. |
| `ko` | 한국어 | `ko_01_home.png`, `ko_02_settings.png` | **PASS** — Hangul script crisp (`서브레이더`), balanced spacing across chips (`예정 전체`, `무료 체험`, `향후 7일`) and Settings cards. |
| `zh-CN` | 简体中文 | `zh-CN_01_home.png`, `zh-CN_02_settings.png` | **PASS** — Simplified Chinese clean (`订阅雷达`), compact hero metrics & date strip (`今天 7`, `12月 9`), zero truncation. |
| `hi` | हिन्दी | `hi_01_home.png`, `hi_02_settings.png` | **PASS** — Devanagari script clean (`सबरडार`), zero conjunct/matra clipping on buttons, pills, or bottom tabs (`रडार`, `बिल`, `Pro लैब`, `सेटिंग्स`). |
| `id` | Bahasa Indonesia (`values-in`) | `id_01_home.png`, `id_02_settings.png` | **PASS** — Resolved `values-in` English leftovers (`action_reset`, `action_edit`, `settings_reset_demo`, `dialog_reset_demo_confirm`); clean two-line `"HARI INI"` calendar header. |
| `tr` | Türkçe | `tr_01_home.png`, `tr_02_settings.png` | **PASS** — Turkish diacritics (`Ş`, `Ğ`, `İ`, `Ü`, `Ö`) rendered cleanly; section title `"ANA PARA BİRİMİ VE ÇEVRİMDIŞI KUR"` wraps cleanly beside `"Kurları Sıfırla"`. |
| `ar` | العربية (RTL) | `ar_01_home.png`, `ar_02_settings.png` | **PASS** — Full RTL mirroring (`صب رادار`), reversed bottom navigation order, FAB anchored to bottom-start (left), Arabic weekday/month formatting, localized numerals & bidi currency tokens, `٢ تجارب تنتهي قريبًا`. |

---

## 4. Bugs & Visual/i18n Defects Discovered & Fixed During This Audit

1. **Free-Trial Switch Off State Desync (`AddEditSubscriptionSheet.kt`)**: Turning off `Free Trial Tracker` on an existing `FREE_TRIAL` subscription previously left `status = FREE_TRIAL`; fixed so `status` synchronizes cleanly to `ACTIVE`.
2. **Localized Search & UI Strings (`BillsScreen.kt`, `SubRadarViewModel.kt`, `ProLabTools.kt`, `ProLabScreen.kt`, `VaultCryptoEngine.kt`)**:
   - Bills search now matches localized `category.labelRes` as well as `.label`.
   - Removed hardcoded `"p"` seat suffix, raw unformatted inflation doubles, and English-only price-hike / payment-log default notes and vault error strings (`VaultErrorReason` + 7 new keys localized across all 13 locales).
3. **Calendar Locale Awareness (`RadarVisuals.kt`, `RadarScreen.kt`)**: Switched month/day and weekday formatting from JVM default `Locale` to active per-app `ConfigurationCompat` locale so per-app language switching formats dates accurately.
4. **Indonesian Locale Leftovers (`values-in/strings.xml`)**: Translated 4 remaining English strings caught by i18n validation.
5. **Modal & Dialog Accessibility IDs (`SettingsDialogs.kt`, `AuthScreen.kt`, `SubscriptionScreen.kt`)**: Added `semantics { testTagsAsResourceId = true }` on overlay window containers so automated UI testing & accessibility services can target every dialog control deterministically.
6. **Vault Soft-Keyboard Focus Re-Opening (`ProLabTools.kt`)**: Cleared focus and hid IME on vault actions (`Encrypt & Share Vault`, `Load Preview`, `Decrypt & Restore Vault`, `ImeAction.Done`) so returning from the system ShareSheet does not pop the keyboard back up over action buttons, and converted `VaultEncryptAndPreviewRow` to `FlowRow`.
7. **Major Currency Discovery in Settings (`SettingsScreen.kt`)**: Ordered `USD`, `EUR`, and `GBP` first in `CurrencyAndFxCard` so the active currency chip and primary FX quotes are immediately visible without horizontal scrolling.
8. **Bottom Navigation & KPI Wrapping/Plural Polish (`AppRoot.kt`, `RadarVisuals.kt`, all 13 `strings.xml`)**:
   - Fixed German bottom-tab orphan letter wrap (`"Einstellunge\nn"` -> `"Optionen"` + `maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis`).
   - Fixed French hero header truncation (`"REGISTRE MENSUEL DES DÉPE..."` -> `"DÉPENSES MENSUELLES"` + `maxLines = 2`).
   - Added `urgent_trial_banner_title_plural` across all 13 locales so multi-trial warnings read grammatically (e.g., `"2 TRIALS EXPIRING SOON"`).
9. **CI Emulator Determinism & Purity Hardening (`.github/scripts/run-maestro-ci.sh`, `.github/workflows/ci.yml`)**:
   - Added deterministic System UI ANR dialog detection/dismissal via `uiautomator` + `hide_error_dialogs` before Maestro flows and per-locale sweeps.
   - Added FOSS release APK DEX & `aapt2` permission verification (`INTERNET`, Firebase, GMS, and Play Core absence checks) plus 13-locale emulator screenshot capture & Pillow contact sheets.
