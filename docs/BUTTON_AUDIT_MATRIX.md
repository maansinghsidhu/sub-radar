# SubRadar (`com.subradar` / `io.appfactory.subradar`) — Complete Button, Feature & Screen Audit Matrix

**Audit Scope**: Every screen, navigation tab, modal, bottom sheet, dialog, button, toggle, chip, slider, text input, and native Android superpower in `apps/sub-radar`.

---

## 1. Global App Shell (`AppRoot.kt` & `MainActivity.kt`)

| Screen / Component | Control / Element | `testTag` / ID | Expected Real Function | Code Status |
| :--- | :--- | :--- | :--- | :--- |
| TopAppBar | Tier Pill (`OFFLINE` / `PRO`) | — | Reflects live `EntitlementRepository.tier` state | **VERIFIED** |
| Bottom Navigation | Radar tab | `nav_radar` | Switches `activeTab` to `SubRadarDestination.RADAR` | **VERIFIED** |
| Bottom Navigation | Bills tab | `nav_bills` | Switches `activeTab` to `SubRadarDestination.BILLS` | **VERIFIED** |
| Bottom Navigation | Pro Lab tab | `nav_pro_lab` | Switches `activeTab` to `SubRadarDestination.PRO_LAB` | **VERIFIED** |
| Bottom Navigation | Settings tab | `nav_settings` | Switches `activeTab` to `SubRadarDestination.SETTINGS` | **VERIFIED** |
| Floating Action Button | Add FAB (Radar & Bills) | `fab_add_subscription` | Opens `AddEditSubscriptionSheet` with empty draft | **VERIFIED** |
| Native App Shortcuts | `Add Free Trial` / `Add Subscription` (`shortcuts.xml`) | `ACTION_ADD_TRIAL` / `ACTION_ADD_SUBSCRIPTION` | Launches `MainActivity` & opens editor pre-set as trial or subscription | **VERIFIED** |
| Native Glance Widget | `SubRadarWidget` | — | Displays 7-day burn rate, urgent trial badge, next 4 renewals; tap opens `MainActivity` | **VERIFIED** |
| Native Notifications | `RenewalNotificationHelper` + `RenewalActionReceiver` | `ACTION_MARK_PAID` / `ACTION_SNOOZE_24H` | Marks paid or snoozes 24h directly from notification shade & refreshes widget | **VERIFIED** |

---

## 2. Radar Screen (`RadarScreen.kt` & `RadarVisuals.kt`)

| Control / Element | `testTag` | Expected Real Function | Code Status |
| :--- | :--- | :--- | :--- |
| Burn Period Toggle Pill | `toggle_burn_period` | Switches KPI hero between Monthly Burn Ledger and Annualized Commitment | **VERIFIED** |
| Urgent Trial Alert Strip | `urgent_trial_banner` | Opens `SubscriptionDetailSheet` for the soonest expiring free trial | **VERIFIED** |
| 30-Day Calendar Day Tiles | `calendar_day_0` .. `calendar_day_29` | Filters upcoming renewals list to selected day; tapping again clears filter | **VERIFIED** |
| Calendar Filter Clear Pill | `radar_strip_filtered` | Clears active calendar day filter | **VERIFIED** |
| Window Filter Chips | `radar_filter_ALL_UPCOMING`, `radar_filter_TRIALS_ONLY`, `radar_filter_SEVEN_DAYS` | Filters upcoming renewal list by all/trials/7-day window | **VERIFIED** |
| Subscription Card (Tap) | `sub_card_<id>` | Opens `SubscriptionDetailSheet` for `<id>` | **VERIFIED** |
| Subscription Card (Swipe Start-to-End) | `sub_card_<id>` | Triggers haptic feedback (if enabled), logs payment, advances cycle, refreshes widget | **VERIFIED** |
| Card Snooze Action | `btn_snooze_<id>` | Snoozes due date by +1 day, updates DB & snackbar | **VERIFIED** |
| Card Paid Action | `btn_paid_<id>` | Logs payment in `payment_logs`, converts trial or advances cycle, updates DB & snackbar | **VERIFIED** |
| Empty State Add Button | `btn_empty_radar_add` | Opens `AddEditSubscriptionSheet` when no renewals match window | **VERIFIED** |

---

## 3. Bills Screen (`BillsScreen.kt`)

| Control / Element | `testTag` | Expected Real Function | Code Status |
| :--- | :--- | :--- | :--- |
| Search Input | `bills_search_input` | Live-filters subscriptions by name, notes, or localized/English category name | **FIXED** (previously searched English `.label` only; now searches localized `labelRes` too) |
| Status Filter Chips | `bills_status_ALL`, `bills_status_ACTIVE`, `bills_status_FREE_TRIAL`, `bills_status_PAUSED`, `bills_status_CANCELLED` | Filters bill ledger by subscription lifecycle status | **VERIFIED** |
| Category Filter Chips | `bills_cat_<CATEGORY>` | Toggles category filter on/off | **VERIFIED** |
| Quick-Pick Template Chips | `bills_quick_pick_<tpl_id>` | Opens `AddEditSubscriptionSheet` pre-populated with service template | **VERIFIED** |
| Empty State Add Button | `btn_empty_bills_add` | Opens `AddEditSubscriptionSheet` | **VERIFIED** |
| Bill Ledger Cards + Snooze / Paid | `sub_card_<id>`, `btn_snooze_<id>`, `btn_paid_<id>` | Opens detail / snoozes / marks paid | **VERIFIED** |

---

## 4. Add / Edit Subscription Sheet (`AddEditSubscriptionSheet.kt`)

| Control / Element | `testTag` | Expected Real Function | Code Status |
| :--- | :--- | :--- | :--- |
| Quick-Pick Presets | `editor_preset_<tpl_id>` | Fills name, amount, currency, category, cycle, annual price, seats, checklist | **VERIFIED** |
| Service Name Field | `input_sub_name` | Updates draft `name` | **VERIFIED** |
| Amount Field | `input_sub_amount` | Updates draft `amountText`; validates positive finite number on save | **VERIFIED** |
| Annual Price (Opt) Field | `input_sub_annual_amount` | Updates draft `annualDiscountAmountText` for Savings Simulator | **VERIFIED** |
| Currency Chips | `editor_currency_<CODE>` | Sets `draft.currencyCode` (`USD`, `EUR`, `GBP`, `CAD`, `AUD`, `JPY`, etc.) | **VERIFIED** |
| Category Chips | `editor_category_<CATEGORY>` | Sets `draft.category` | **VERIFIED** |
| Free Trial Switch | `switch_free_trial` | Toggles `isFreeTrial` & syncs `status` (`FREE_TRIAL` <-> `ACTIVE`) | **FIXED** (previously turning off on an existing trial left status as `FREE_TRIAL`) |
| Trial Days / Next Renewal Days | `input_trial_days` / `input_next_renewal_days` | Sets days until trial ends or next renewal | **VERIFIED** |
| Billing Cycle Chips | `editor_cycle_<CYCLE>` | Sets `WEEKLY`, `BIWEEKLY`, `MONTHLY`, `QUARTERLY`, `YEARLY`, or `CUSTOM_DAYS` | **VERIFIED** |
| Custom Interval Days Field | `input_custom_interval_days` | Shown for `CUSTOM_DAYS`; configures N-day recurrence | **VERIFIED** |
| Alert Lead Time Chips | `editor_reminder_1d`, `_3d`, `_7d` | Sets `reminderDaysBefore` (added `weight(1f)` on label to prevent clipping) | **VERIFIED** |
| Household Seats `-` / `+` | `btn_seats_minus`, `btn_seats_plus` | Decrements/increments `sharedSeats` clamped `1..20` | **VERIFIED** |
| Checklist Step Input & Add | `input_checklist_step`, `btn_add_checklist_step` | Appends cancellation checklist step | **VERIFIED** |
| Remove Checklist Step | `btn_remove_checklist_step_<idx>` | Removes step from `cancellationChecklist` | **VERIFIED** |
| Notes Field | `input_sub_notes` | Updates `draft.notes` | **VERIFIED** |
| Cancel / Save Buttons | `btn_cancel_subscription`, `btn_save_subscription` | Closes editor or validates & persists subscription + localized price-change note | **FIXED** (default price-change note is now localized) |

---

## 5. Subscription Detail Sheet (`SubscriptionDetailSheet.kt`)

| Control / Element | `testTag` | Expected Real Function | Code Status |
| :--- | :--- | :--- | :--- |
| Mark Paid / Convert & Mark Paid | `detail_mark_paid` | Logs payment (localized note), converts trial or advances cycle, closes sheet | **VERIFIED** |
| Snooze 24h | `detail_snooze` | Advances due date by +1 day, closes sheet, shows snackbar | **VERIFIED** |
| Pause / Resume | `detail_pause_resume` | Toggles `ACTIVE` <-> `PAUSED` in Room DB and shows status snackbar | **VERIFIED** |
| Edit | `detail_edit` | Closes detail sheet and opens `AddEditSubscriptionSheet` with existing record | **VERIFIED** |
| Delete | `detail_delete` | Deletes subscription from Room DB, closes sheet, refreshes widget | **VERIFIED** |
| Cancellation Checklist Checkboxes | `detail_checklist_cb_<idx>` | Interactive checklist step checkboxes | **VERIFIED** |
| Unlock Pro (Price-Hike Teaser) | `detail_unlock_pro` | Closes detail sheet and opens `PRO_LAB` -> `INFLATION` tab | **VERIFIED** |

---

## 6. Pro Lab Screen (`ProLabScreen.kt` & `ProLabTools.kt`)

| Control / Element | `testTag` | Expected Real Function | Code Status |
| :--- | :--- | :--- | :--- |
| Free Teaser CTAs (`View Pro` / `Explore Pro Plans` / `Manage Plan`) | `btn_unlock_pro_preview`, `btn_explore_pro_plans`, `btn_revert_free` | Opens `SubscriptionScreen` modal | **VERIFIED** |
| Pro Lab Sub-Tabs | `pro_tab_simulator`, `pro_tab_inflation`, `pro_tab_seats`, `pro_tab_reports` | Switches active Pro Lab tool (`SAVINGS`, `INFLATION`, `SEATS`, `VAULT`) | **VERIFIED** |
| Simulator: Reset Button | `btn_sim_reset` | Resets `SimulationScenario` to baseline | **VERIFIED** |
| Simulator: Assumed Discount Slider | `sim_discount_slider` | Adjusts annual discount % (`5%..45%`) and recomputes simulated savings | **VERIFIED** |
| Simulator: Cancel / Annual Checkboxes | `sim_cancel_<id>`, `sim_annual_<id>` | Simulates cancelling or switching to annual billing and updates KPIs | **VERIFIED** |
| Price Hikes: Service Cards | `hike_card_<id>` | Opens `SubscriptionDetailSheet` with full inflation timeline (localized currency) | **FIXED** (formatted currency amounts instead of raw doubles) |
| Seat Splitter: Plan Selector Chips | `seat_sub_chip_<id>` | Switches active shared subscription for seat splitting | **FIXED** (removed hardcoded English `"p"` suffix) |
| Seat Splitter: Settled/Owed Toggle | `seat_toggle_<alloc_id>` | Persists settled status for current cycle in Room DB | **VERIFIED** |
| Seat Splitter: Remove Member | `seat_remove_<alloc_id>` | Deletes `SeatAllocation` row from Room DB | **VERIFIED** |
| Seat Splitter: Add Member Form | `input_seat_member_name`, `input_seat_count`, `btn_add_seat_member` | Validates non-empty name & inserts `SeatAllocation` into Room DB | **VERIFIED** |
| Reports: Export CSV / Export PDF | `btn_reports_export_csv`, `btn_reports_export_pdf` | Writes real RFC-4180 CSV or Android `PdfDocument` PDF to `cache/exports/` & shares via `FileProvider` | **VERIFIED** |
| Vault: Password, Encrypt & Share, Load Preview, Pick File, Restore JSON, Decrypt & Restore | `input_vault_password`, `btn_encrypt_vault`, `btn_load_vault_preview`, `btn_pick_vault_file`, `input_vault_restore_json`, `btn_decrypt_restore_vault` | Encrypts/decrypts full DB backup with PBKDF2-HMAC-SHA256 + AES-256-GCM; localized error messages | **FIXED** (localized vault encryption/decryption error messages) |

---

## 7. Settings Screen & Dialogs (`SettingsScreen.kt` & `SettingsDialogs.kt`)

| Control / Element | `testTag` | Expected Real Function | Code Status |
| :--- | :--- | :--- | :--- |
| FOSS Card: Open Local Backup & Vault | `btn_open_local_vault` | Navigates to `PRO_LAB` -> `VAULT` tab | **VERIFIED** |
| Play Account Card (Signed Out) | `btn_open_auth` | Opens `AuthScreen` modal (Play flavor) | **VERIFIED** |
| Play Account Card (Signed In) | `btn_sync_now`, `btn_logout`, `btn_delete_account` | Syncs Firestore, opens `LogoutConfirmDialog`, or opens 2-step Delete Account flow | **VERIFIED** |
| Manage Plan & Compare Features | `btn_manage_subscription` | Opens `SubscriptionScreen` modal | **VERIFIED** |
| Base Currency Chips | `base_currency_<CODE>` | Sets `baseCurrencyCode` in DataStore & refreshes widget + all calculations | **VERIFIED** |
| Edit FX Rate Buttons & Dialog | `edit_fx_<CODE>`, `input_fx_rate`, `btn_save_fx_rate`, `btn_cancel_fx_rate` | Opens `EditFxRateDialog` and saves custom FX rate in Room | **VERIFIED** |
| Reset FX Button | `btn_reset_fx` | Resets all FX rates to offline defaults | **VERIFIED** |
| Pre-renewal Notifications Switch | `switch_notifications` | Enables/disables WorkManager daily alert checks | **VERIFIED** |
| Default Alert Lead Time Chips | `settings_reminder_1d`, `_3d`, `_7d` | Sets default lead days for new subscriptions | **VERIFIED** |
| Run Renewal Alert Check Now | `btn_run_alert_check` | Evaluates due alerts immediately (requests `POST_NOTIFICATIONS` on API 33+ if needed) | **VERIFIED** |
| Appearance: Dark Mode Chips | `dark_mode_SYSTEM`, `dark_mode_LIGHT`, `dark_mode_DARK` | Switches System / Light / Dark theme immediately and persists in DataStore | **VERIFIED** |
| Appearance: Dynamic Color & Haptics Switches | `switch_dynamic_color`, `switch_haptics` | Toggles Material You dynamic colors (API 31+) and swipe haptic feedback | **VERIFIED** |
| App Language Picker & Dialog | `card_app_language`, `dialog_language_picker`, `lang_option_<tag>`, `btn_cancel_language` | Opens 13-language picker and applies per-app locale via `LocaleManager` | **VERIFIED** |
| Data & Privacy: Export CSV | `btn_settings_export_csv` | Generates `subradar-subscriptions.csv` and opens share chooser | **VERIFIED** |
| Data & Privacy: Clear Cache / Reset Demo / Clear All | `btn_settings_clear_cache`, `btn_settings_reset_demo`, `btn_clear_all_subscriptions`, `btn_confirm_destructive`, `btn_cancel_destructive` | Opens confirmation dialog and executes cache clear / starter catalog restore / DB wipe | **VERIFIED** |
| Legal Links & Dialog | `btn_settings_privacy_local`, `btn_settings_privacy_web`, `btn_settings_terms_local`, `btn_legal_close`, `btn_online_privacy_policy` | Displays local Privacy Policy / Terms dialog or opens online privacy URL | **VERIFIED** |
| About & Support | `btn_rate_app` (Play), `btn_share_app`, `btn_send_feedback`, `btn_open_licenses` | Opens Play listing / share sheet / email intent / Open-Source Licenses dialog | **VERIFIED** |
| Developer & Preview Options | `developer_preview_toggle`, `pro_preview_switch` | Expands section and toggles `AppTier.FREE` <-> `AppTier.PRO` via `EntitlementRepository` | **VERIFIED** |

---

## 8. Subscription Plans & Auth Modals (`SubscriptionScreen.kt` & `AuthScreen.kt`)

| Control / Element | `testTag` | Expected Real Function | Code Status |
| :--- | :--- | :--- | :--- |
| Plans: Back IconButton | `btn_plans_back` | Closes `SUBSCRIPTION_PLANS` modal | **VERIFIED** |
| Plans: Monthly / Yearly / Lifetime Cards | `plan_option_MONTHLY`, `plan_option_YEARLY`, `plan_option_LIFETIME` | Selects billing plan option and updates CTA label | **VERIFIED** |
| Plans: Continue / Upgrade CTA & Preview Dialog | `btn_upgrade_plan`, `btn_preview_pro_now`, `btn_close_upgrade_dialog` | Shows preview dialog when billing is disabled and unlocks `PRO` preview on confirm | **VERIFIED** |
| Plans: Restore Purchases / Manage on Play | `btn_restore_purchases`, `btn_play_manage_sub` | Refreshes entitlements or opens Play Store subscriptions | **VERIFIED** |
| Plans: Terms / Privacy Links | `btn_plans_terms`, `btn_plans_privacy` | Opens `LegalDocumentDialog` for Terms or Privacy | **VERIFIED** |
| Auth: Back / Continue Offline | `btn_auth_back`, `btn_continue_offline` | Closes `AUTH` modal without requiring sign-in | **VERIFIED** |
| Auth (Play): Google Sign-In, Mode Switcher, Fields, Password Visibility, Forgot Password, Submit | `btn_google_sign_in`, `auth_mode_sign_in`, `auth_mode_sign_up`, `input_auth_name`, `input_auth_email`, `input_auth_password`, `btn_toggle_password_visibility`, `btn_forgot_password`, `btn_auth_submit` | Full Firebase Credential Manager Google Sign-In + Email/Password Sign-In/Sign-Up/Reset | **VERIFIED** |
