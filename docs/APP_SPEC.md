# SubRadar (`io.appfactory.subradar`) — Product & Engineering Spec

- **Slug**: `sub-radar`
- **Cluster**: Privacy-First Personal Finance & Bill Tracking
- **Tagline**: Zero-bank-login offline subscription, free-trial & recurring bill radar with burn-rate analytics.
- **Primary ASO Keyword**: `subscription tracker offline no bank login`
- **Secondary ASO Keywords**: `free trial reminder app no ads`, `recurring bill manager offline`, `monthly subscription budget tracker`, `bobby alternative android open source`

## Design Archetype & Visual Identity
Swiss Editorial Finance & Mint-Ink Ledger — crisp alabaster (#F8FAFC) / obsidian ink (#0D1117) surfaces, electric cobalt (#2563EB), signal mint (#10B981) & trial-alert vermilion (#EF4444), bold tabular KPI typography, kinetic 30-day renewal calendar strip, and tactile swipe-to-log-payment.

## Native Android Superpower
Glance Widget ('Upcoming 7-Day Renewals & Trial Alerts') + Notification Actions ('Mark Paid' / 'Snooze 24h' / 'Cancel Checklist') + App Shortcuts ('Add Free Trial', 'Add Subscription').

## Core Hardware / Algorithmic Engine
Pure-Kotlin Recurrence Engine (weekly/biweekly/monthly/quarterly/yearly/custom N-day + free-trial expiry countdowns), offline multi-currency FX normalizer, WorkManager pre-renewal alert scheduler, Room DB with price-change history, and AES-256-GCM encrypted local backup.

## Free Tier Features (Generous, 100% Offline, Zero Ads)
- Unlimited offline subscriptions, recurring bills & free-trial trackers with zero bank logins and zero cloud accounts
- Smart Free-Trial Conversion Countdown badges & customizable pre-renewal alerts (1, 3, or 7 days ahead)
- Normalized Monthly & Annual Burn-Rate dashboard with category breakdown bars
- Multi-currency support with editable offline exchange rates
- Glance Home Screen Widget for upcoming renewals and urgent trial expirations

## Pro Tier Features (Local `Free <-> Pro Preview` Toggle via `EntitlementRepository`)
- 'What-If' Annual Savings Simulator (compare monthly vs. annual billing discounts & simulate cancelling combinations)
- Price-Hike History Tracker with cumulative inflation % badges per service
- Household & Shared-Plan Seat Splitter (track who owes what on family/duo plans)
- AES-256-GCM Password-Encrypted Local Vault Backup + Tax/Expense Annual Spend PDF & CSV Reports

## Required Maestro E2E Flows
- `.maestro/launch-and-add-subscription.yaml`
- `.maestro/trial-countdown-and-calendar.yaml`
- `.maestro/pro-preview-and-savings-sim.yaml`
