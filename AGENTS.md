# AGENTS.md - Guidelines & Development Rules for Money Tracker (Native Android)

> **Project**: Money Tracker  
> **Tech Stack**: 100% Kotlin, Jetpack Compose (Material 3), MVVM + Clean Architecture, Hilt, Room, DataStore, Navigation Compose, Nothing OS Design System  
> **Target Platform**: Native Android (`minSdk = 26`, `compileSdk = 35`, `targetSdk = 35`)

---

## 0. Agent Team Operating Contract (Stable Prefix)

### 0.1 Project & Environment
- **Repo**: `money_tracker` — Native Android (`com.phutthada.money_tracker`), Gradle Kotlin DSL + `gradle/libs.versions.toml`, Hilt DI, Room + Jetpack DataStore local persistence, 100% on-device Thai bank slip QR/OCR engine (`Tesseract4Android` + `ML Kit` + `ZXing`), EN/TH string resources (`values/` & `values-th/`), and Supabase offline-first sync blueprint.
- **Orchestrator & Thinking**:
  - `@coordinator`: Gemini 4 Neon (`high` for planning and review; `xhigh` only when stuck on a single deep bug).
  - Workers (`@slip-engine`, `@finance-core`, `@ui-i18n`): Gemini 4 Hydrogen.
  - `@verifier`: Runs on a **different model than the workers** (Gemini 4 Neon) and **never edits files**.
  - Never pass `thinking_budget`. Keep stable rules at the top of every prompt so implicit prefix caching kicks in.

### 0.2 Verification Commands (Exact)
- **Unit tests + Debug APK build**: `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug --no-daemon --console=plain` (must exit 0 with zero Kotlin warnings)
- **Scoped worker suites**:
  - `@slip-engine`: `.\gradlew.bat :app:testDebugUnitTest --tests "com.phutthada.moneytracker.data.ocr.*" --tests "com.phutthada.moneytracker.domain.usecase.calculator.*" --no-daemon`
  - `@finance-core`: `.\gradlew.bat :app:testDebugUnitTest --tests "com.phutthada.moneytracker.domain.usecase.dashboard.*" --tests "com.phutthada.moneytracker.domain.usecase.schedule.*" --tests "com.phutthada.moneytracker.data.backup.*" --no-daemon`
  - `@ui-i18n`: `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug --no-daemon --console=plain`
- **Optional Android Lint check (when explicitly requested)**: `.\gradlew.bat :app:lintDebug --no-daemon`

### 0.3 Agent Ownership Matrix
Every agent owns a strictly disjoint write scope. User talks only to `@coordinator`.

| Agent | OWNS (write scope) | MUST NOT TOUCH | DONE MEANS | REPORTS TO |
|---|---|---|---|---|
| `@slip-engine` | `app/src/main/kotlin/com/phutthada/moneytracker/domain/model/BankSlipData.kt`, `app/src/main/kotlin/com/phutthada/moneytracker/data/ocr/**`, `app/src/main/kotlin/com/phutthada/moneytracker/data/local/storage/SlipFileStorage.kt`, `app/src/main/kotlin/com/phutthada/moneytracker/domain/usecase/slip/**`, `app/src/main/kotlin/com/phutthada/moneytracker/domain/usecase/calculator/**`, `app/src/test/kotlin/com/phutthada/moneytracker/data/ocr/**`, `app/src/test/kotlin/com/phutthada/moneytracker/domain/usecase/calculator/**` | `local.properties`, `.env*`, `config.json`, `app/src/main/kotlin/com/phutthada/moneytracker/feature/**`, `app/src/main/kotlin/com/phutthada/moneytracker/core/designsystem/**`, `app/src/main/res/**`, `gradle/libs.versions.toml` | Scoped slip/calculator Gradle tests pass + `:app:assembleDebug` = 0 Kotlin warnings + every finding cites `path:line` | `@verifier` |
| `@finance-core` | `app/src/main/kotlin/com/phutthada/moneytracker/domain/model/{Transaction,BudgetPlan,ScheduledPayment,WalletHealth,AppSettings}.kt`, `app/src/main/kotlin/com/phutthada/moneytracker/domain/repository/**`, `app/src/main/kotlin/com/phutthada/moneytracker/domain/usecase/{dashboard,schedule,backup}/**`, `app/src/main/kotlin/com/phutthada/moneytracker/data/{local/db,local/datastore,backup,repository}/**`, `app/src/main/kotlin/com/phutthada/moneytracker/core/{di,security,common}/**`, `app/src/main/kotlin/com/phutthada/moneytracker/MoneyTrackerApp.kt`, `app/src/test/kotlin/com/phutthada/moneytracker/domain/usecase/{dashboard,schedule}/**`, `app/src/test/kotlin/com/phutthada/moneytracker/data/backup/**` | `local.properties`, `.env*`, `config.json`, `app/src/main/kotlin/com/phutthada/moneytracker/data/ocr/**`, `app/src/main/kotlin/com/phutthada/moneytracker/feature/**`, `app/src/main/kotlin/com/phutthada/moneytracker/core/designsystem/**`, `app/src/main/res/**`, `gradle/libs.versions.toml` | Scoped quota/rollback/backup Gradle tests pass + `:app:assembleDebug` = 0 Kotlin warnings + JSON v2.0.0 schema compatibility intact | `@verifier` |
| `@ui-i18n` | `app/src/main/kotlin/com/phutthada/moneytracker/core/designsystem/**`, `app/src/main/kotlin/com/phutthada/moneytracker/core/navigation/**`, `app/src/main/kotlin/com/phutthada/moneytracker/feature/**`, `app/src/main/kotlin/com/phutthada/moneytracker/MainActivity.kt`, `app/src/main/res/**` | `app/src/main/kotlin/com/phutthada/moneytracker/data/**`, `app/src/main/kotlin/com/phutthada/moneytracker/domain/**`, `app/src/main/kotlin/com/phutthada/moneytracker/core/{di,security,common}/**`, `gradle/libs.versions.toml`, `local.properties` | `:app:testDebugUnitTest :app:assembleDebug` passes with 0 Kotlin warnings + EN/TH `strings.xml` key parity + zero hardcoded strings/emojis + Nothing OS layout/overflow compliance | `@verifier` |
| `@verifier` | **None** (strictly read-only) | **All files** (never edits) | Opens every cited `path:line`, reruns `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug --no-daemon --console=plain`, checks EN/TH `strings.xml` parity, pastes exact **last 20 lines**, rejects any unbacked claim/number; **max 2 reject rounds** then escalates remaining failures to user via `@coordinator` | `@coordinator` |

### 0.4 Done Means (Global Ship Gate)
1. Every reported bug, audit item, or change cites exact `path:line` (1-based).
2. `@verifier` opens every cited file and reruns `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug --no-daemon --console=plain` itself, pasting the exact last 20 lines of output.
3. Any metric or count without a backing command output is automatically rejected.
4. After at most **2 reject rounds**, unresolved issues escalate directly to the user with exact failing files, lines, and outputs.

### 0.5 Never (Hard Red Lines)
- **Never** read, print, edit, or commit `.env*`, `config.json`, `*.jks`, `*.keystore`, or `local.properties` secrets.
- **Never** edit files outside your `OWNS` paths.
- **Never** hardcode user-facing strings in Compose UI or ViewModels (always use `stringResource(R.string.*)` with matching keys in `app/src/main/res/values/strings.xml` and `app/src/main/res/values-th/strings.xml`).
- **Never** add emojis anywhere in `app/src/` or `strings.xml` (Material Icons only; use `Icons.AutoMirrored.*` where mirrored icons exist).
- **Never** pretend a test or build ran; report exact failures and the next fix.
- **Never** install dependencies/binaries, `git push`, deploy, delete user data, or spend money without explicit user approval.
- **Never** ask for API keys or secrets in chat (use environment variables such as `GEMINI_API_KEY` only).
- **Never** send `thinking_budget`.

### 0.6 Tools — `gemini-api` CLI Block
The `gemini-api` Antigravity plugin (`gemini-api-cli` skill + `gemini-api-docs` MCP server) is installed. When using the `gemini-api` CLI (requires the `gemini-api` binary on `PATH` and `GEMINI_API_KEY` from the environment — ask the user before installing):
- **Deep Research (always background + poll)**:
  - `RUN_ID=$(gemini-api agent run "<prompt>" --agent deep-research-preview-04-2026 --background --jq '.id')`
  - `gemini-api agent status "$RUN_ID" --jq '.status'`
- **Images**: `gemini-api image "<prompt>" --aspect-ratio 16:9 --image-size 2K --out ./out.png`
- **Video**: `VID_ID=$(gemini-api video "<prompt>" -m gemini-omni-1.2-flash --aspect-ratio 16:9 --resolution 1080p --async)` then `gemini-api video --resume "$VID_ID" --out ./out.mp4`
- **Voice / TTS**: `gemini-api tts "<text>" -v Kore --out ./out.wav`
- **Media handling rule**: Keep all generated or inspected media inside tool results (returned file paths or `files/<id>` URIs) — **never** inject media back as a new user turn.

---

## 1. Core Architecture & Standards

- **100% Kotlin + Jetpack Compose (Material 3)** with **MVVM + Clean Architecture** (`Compose UI -> @HiltViewModel -> UseCase -> Repository -> Room / DataStore`).
- **Concurrency**: Kotlin Coroutines & `Flow` / `StateFlow` (`SharingStarted.WhileSubscribed(5_000)`).
- **Dependency Injection**: Hilt (`@HiltAndroidApp`, `@AndroidEntryPoint`, `@HiltViewModel`, `@Module`).
- **Navigation**: Jetpack Navigation Compose with `@Serializable` type-safe routes in `AppRoutes.kt`.
- **Build System**: Gradle Kotlin DSL (`build.gradle.kts`) + Version Catalog (`gradle/libs.versions.toml`).

---

## 2. Critical Rules & Zero-Tolerance Constraints

1. **No Hardcoded Strings**: All user-facing text must live in both `app/src/main/res/values/strings.xml` (EN) and `app/src/main/res/values-th/strings.xml` (TH) with 100% key parity.
2. **Zero Emojis**: Never use emoji characters in UI, strings, models, or tests. Use Material Icons exclusively (`Icons.AutoMirrored.Rounded.*` where applicable).
3. **Nothing OS Design System**:
   - `0.8.dp` hairline borders (`NothingCard`, `NothingBadgePill`).
   - Squircle radii: `28.dp` cards/dock, `20–22.dp` sheets/secondary cards, `12–14.dp` pills/chips.
   - Typography: `ShareTechMonoFontFamily` for numbers/balances, `SpaceGroteskFontFamily` for English UI, `PromptFontFamily` for Thai UI, always applying `NothingTypographyHelper.safeLetterSpacing` (`0.15.sp` guard for Thai diacritics).
   - Status & progress: `NothingLedIndicator` (`isPulsing` for critical/alert states) and `NothingSegmentedBar`.
   - Dual Theme (Light `#F4F4F6`/`#FFFFFF` + Dark `#000000`/`#121212`) and Overflow Safety (`Modifier.weight(1f)`, `maxLines`, `TextOverflow.Ellipsis`).
4. **Financial Math & Edge Case Safety**:
   - Pure Kotlin UseCases (`CalculatePeriodMetricsUseCase`, `CalculateWalletHealthUseCase`, `EvaluateExpressionUseCase`, `ScheduledPaymentUseCases`) are the Single Source of Truth; never duplicate financial formulas in Composables.
   - Always guard against division by zero, clamp ratios with `.coerceIn(...)`, and clamp month-end schedule dates with `YearMonth.lengthOfMonth()`.
   - Keep `FlutterBackupDtos` (`version = "2.0.0"`) compatible with historical Money Tracker JSON exports.

---

## 3. Cloud Synchronization Blueprint (Supabase PostgreSQL)

- **Offline-First Repository Boundary**: `OfflineFirstRepositories.kt` implements `domain/repository/Repositories.kt` over Room + DataStore today, allowing a future `SupabaseDataSource` (using RLS per `auth.uid()`, soft deletes `is_deleted`, and Last-Write-Wins via `updated_at`) to plug in without changing UseCases or ViewModels.
