# AGENTS.md — SubRadar (`io.appfactory.subradar`)

You are an autonomous Android engineering agent working on **SubRadar**, part of the **App Factory** open-source Android portfolio.

## 1. Non-Negotiable Architecture & Stack
- **Stack**: Native Kotlin, Jetpack Compose, Material 3, Coroutines/Flow, Room + KSP, DataStore Preferences, Glance AppWidgets, Navigation Compose.
- **SDK**: `compileSdk = 35`, `targetSdk = 35`, `minSdk = 26`, JDK 17, edge-to-edge enabled.
- **Dual Flavors (STRICT)**:
  - `foss`: 100% open-source, zero analytics, zero trackers, zero Firebase/Play Services, reproducible APK (`dependenciesInfo { includeInApk = false; includeInBundle = false }`).
  - `play`: All Google OAuth (Credential Manager + `googleid`), Firebase, and future Play Billing live strictly under `src/play/` behind `src/main/` interfaces. Never import `com.google.firebase.*` or `com.google.android.gms.*` inside `src/main/` or `src/foss/`.
- **Zero-Billing 2-Tier Monetization**:
  - Maintain `AppTier.FREE` and `AppTier.PRO` via `EntitlementRepository` (`BuildConfig.BILLING_ENABLED = false`) with a runtime `Free <-> Pro Preview` switcher in Settings so both tiers are 100% testable before Play Billing is enabled.
  - Both Free and Pro tiers must deliver real, high-craft value — never cripple the Free tier and never fake Pro features with empty dialogs.
- **Offline-First**: Core app functionality must work with zero internet, zero mandatory sign-up wall, and instant cold start.

## 2. Zero-Placeholder & Anti-Slop Policy
- Never leave `TODO`, `FIXME`, `NotImplementedError`, dummy `println`, or stub screens.
- Every button, tab, filter, export action, and Pro feature must be genuinely wired end-to-end.
- Follow `docs/DESIGN_IDENTITY.md` strictly for color tokens, typography, motion, haptics, and native Android superpowers (Glance Widget / Quick Settings Tile / App Shortcuts).
- Add stable `Modifier.testTag(...)` semantics on key navigation items, primary CTAs, inputs, and tier toggles so Maestro flows and Compose UI tests stay rock-solid.

## 3. Gradle, R8, Room & Robolectric Gotchas (Learned Across 18 Apps)
- **KSP + Room parallel race**: If using Room + KSP with `org.gradle.parallel=true`, add in `app/build.gradle.kts`:
  ```kotlin
  tasks.matching { it.name.startsWith("kspPlay") }.configureEach {
      mustRunAfter(tasks.matching { it.name.startsWith("kspFoss") })
  }
  ```
- **R8 minification**: Release builds run `isMinifyEnabled = true` and `isShrinkResources = true`. Keep all `@Serializable` models, Room entities/DAOs, and any reflection/JNI classes in `app/proguard-rules.pro`.
- **Play plugin isolation**: Only apply `com.google.gms.google-services` when `src/play/google-services.json` exists AND task names target `Play`; disable `*Foss*GoogleServices*` tasks.
- **Uncompressed ML/OCR assets**: If bundling `.tflite`, `.task`, or `.traineddata`, add `androidResources { noCompress += listOf("tflite", "task", "traineddata") }`.
- **Robolectric DataStore isolation**: Never share a global DataStore file across tests; create `PreferenceDataStoreFactory.create(scope = testScope) { File(Files.createTempDirectory("ds").toFile(), "prefs.preferences_pb") }`.
- **Compose test safety**: Never key `pointerInput` on mutable state (use `rememberUpdatedState`); key animated cards on stable IDs; keep unit tests fast and deterministic.

## 4. Remote Agent CI & PR Workflow (CRITICAL)
- **Do NOT run slow Android emulators or heavy dual-flavor R8 release builds inside the agent sandbox.**
- Run lightweight checks if fast (`./gradlew spotlessCheck compileFossDebugKotlin testFossDebugUnitTest --no-daemon`), then **commit cleanly and open/update a Pull Request to `main`**.
- **GitHub Actions 2-Stage KVM + Maestro CI (`.github/workflows/ci.yml`)** automatically runs on every PR for $0:
  1. `compile-check` (~1–2 min): Spotless, Detekt, `compileFossDebugKotlin`, `testFossDebugUnitTest`.
  2. `release-and-maestro` (~5–8 min): Dual-flavor `assembleFossRelease` + `assemblePlayRelease` (R8 verification), KVM Android Emulator + Maestro UI flows (`.maestro/*.yaml`), screenshot/video artifact upload, and PR summary comment.
- When fixing CI failures, inspect the exact failure from `gh run view <run-id> --log-failed`, fix the root cause (never weaken tests or silence linters), and push to the same PR branch.
