# Design Identity — SubRadar (`io.appfactory.subradar`)

## 1. Visual Archetype
**Swiss Editorial Finance & Mint-Ink Ledger** — inspired by Swiss typographic grid posters and precision paper financial ledgers. High-contrast obsidian ink on crisp alabaster paper, hairline structural borders instead of heavy drop shadows, bold tabular KPI metrics, and deliberate semantic color coding so urgent trial deadlines pop immediately without visual noise.

## 2. Brand Mood
- **Calm Financial Precision**: Clarity first, zero fear-mongering clutter, zero bank-login anxiety.
- **Tactile & Intentional**: Every swipe-to-pay, trial countdown badge, and calendar bucket responds with crisp spring motion and subtle tactile haptics.
- **Anti-Slop Guarantee**: Distinct from generic Material templates — no purple defaults, no floating gradient blobs, no crowded rainbow pie charts.

## 3. Color System (`ui/theme/Color.kt`)
### Light Mode (Crisp Alabaster Ledger)
- `background` / `surface`: `#F8FAFC` (Alabaster Paper)
- `surfaceContainerLowest` / elevated card: `#FFFFFF` (Pure Sheet)
- `surfaceContainer`: `#EFF4F9` (Cool Slate Grid)
- `surfaceContainerHigh`: `#E2E8F0` (Ledger Divider)
- `onBackground` / `onSurface`: `#0D1117` (Obsidian Ink)
- `onSurfaceVariant`: `#475569` (Graphite Note)
- `primary`: `#2563EB` (Electric Cobalt) — `onPrimary`: `#FFFFFF`
- `primaryContainer`: `#DBEAFE` — `onPrimaryContainer`: `#1E3A8A`
- `secondary` (Signal Mint — savings, paid, active): `#10B981` — `onSecondary`: `#FFFFFF`
- `secondaryContainer`: `#D1FAE5` — `onSecondaryContainer`: `#065F46`
- `error` (Trial-Alert Vermilion — urgent expiry): `#EF4444` — `onError`: `#FFFFFF`
- `errorContainer`: `#FEE2E2` — `onErrorContainer`: `#991B1B`
- `outlineVariant`: `#CBD5E1` (1dp Swiss hairline borders)

### Dark Mode (Obsidian Ink Ledger)
- `background` / `surface`: `#0B0F17` (Deep Obsidian)
- `surfaceContainerLowest` / elevated card: `#131A26` (Carbon Sheet)
- `surfaceContainer`: `#1A2333` (Midnight Slate)
- `surfaceContainerHigh`: `#243044` (Slate Hairline)
- `onBackground` / `onSurface`: `#F1F5F9` (Crisp Chalk)
- `onSurfaceVariant`: `#94A3B8` (Steel Gray)
- `primary`: `#60A5FA` (Luminous Cobalt) — `onPrimary`: `#0A192F`
- `primaryContainer`: `#1E3A8A` — `onPrimaryContainer`: `#DBEAFE`
- `secondary`: `#34D399` (Neon Mint) — `onSecondary`: `#042F2E`
- `secondaryContainer`: `#064E3B` — `onSecondaryContainer`: `#A7F3D0`
- `error`: `#F87171` (Coral Vermilion) — `onError`: `#450A0A`
- `errorContainer`: `#7F1D1D` — `onErrorContainer`: `#FEE2E2`
- `outlineVariant`: `#263244`

### Material You Dynamic Color
- Supported via an explicit toggle in Settings (`dynamicColorEnabled`, defaulting to `false` so SubRadar's Swiss Editorial palette is immediately recognizable).

## 4. Typography Pairing (`ui/theme/Type.kt`)
- **Display & KPI Numerals**: Bold Sans-Serif geometric numerals with `fontFeatureSettings = "tnum"` (strict tabular alignment across currency lists, renewal countdowns, and simulator deltas) and tight `-0.03em` letter spacing on hero totals.
- **Section Micro-Labels**: Monospace uppercase ledger labels (`11.sp`, `FontWeight.SemiBold`, `letterSpacing = 1.0.sp`) for Swiss editorial framing (`MONTHLY BURN`, `30-DAY RADAR`, `TRIAL EXPIRATIONS`).
- **Body & Checklist Text**: Clean sans-serif (`14.sp–15.sp`) with generous line height (`20.sp–22.sp`).

## 5. Custom Visual Instrumentation & Haptics
1. **Canvas Category Allocation Strip**: Proportional horizontal segmented bar drawn on `Canvas` with crisp rounded caps + interactive category breakdown legend.
2. **Kinetic 30-Day Renewal Calendar Strip**: Custom `Canvas` intensity needles + scrollable day tiles showing upcoming renewals and pulsing vermilion alert dots for imminent free-trial conversions.
3. **Tactile Swipe-to-Log-Payment**: `SwipeToDismissBox` start-to-end swipe reveals Signal Mint `"Mark Paid"` action with `HapticFeedbackType.LongPress`, paired with explicit accessible action pills for tap/keyboard/Maestro use.
4. **Numeric Roll Animation**: `AnimatedContent` transition when switching Monthly <-> Annual burn period or toggling What-If Simulator switches.

## 6. Native Android Superpowers
1. **Jetpack Glance Home Screen Widget** (`SubRadarWidget`): Shows normalized monthly burn KPI, urgent trial count badge, and the next 4 upcoming renewals/trial expirations with tap-to-open.
2. **Rich Renewal Notification Actions** (`RenewalAlertNotifier` + `RenewalActionReceiver`): Local notifications triggered by WorkManager include inline `'Mark Paid'`, `'Snooze 24h'`, and `'Cancel Checklist'` actions.
3. **Static App Shortcuts** (`shortcuts.xml`): Launcher long-press shortcuts for `'Add Free Trial'` and `'Add Subscription'` launching directly into the pre-configured Add sheet.
