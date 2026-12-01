# Money Tracker (Native Android)

An offline-first personal finance and Thai bank slip tracking application built 100% natively in **Kotlin** and **Jetpack Compose (Material 3)** using the **Nothing OS Industrial Design System**.

## Tech Stack & Architecture

- **Language & Concurrency**: 100% Kotlin, Coroutines, `StateFlow`, `Flow`
- **UI**: Jetpack Compose (Material 3), custom Compose `Canvas` charts (Spline Area & Category Donut), Coil 3
- **Architecture**: Clean Architecture + MVVM (`UI -> @HiltViewModel -> UseCase -> Repository -> DataSource`)
- **DI & Navigation**: Hilt (Dagger), Jetpack Navigation Compose (Kotlin Serialization type-safe routes)
- **Local Persistence**: Room (`transactions`, `scheduled_payments`), Jetpack DataStore (`budget_plan`, settings, security), internal file storage (`slips/`), plus JSON v2.0.0 backup/restore and CSV export via Storage Access Framework
- **On-Device Security**: `PBKDF2WithHmacSHA256` 6-digit PIN + `androidx.biometric` + `ProcessLifecycleOwner` background auto-lock
- **100% On-Device Bank Slip Engine**:
  - **QR**: Google ML Kit Barcode Scanning + ZXing Core fallback (EMVCo PromptPay / BOT Slip Verify TLV & verification URLs)
  - **Dual OCR**: Tesseract4Android OpenMP (`tha.traineddata` + `eng.traineddata`) primary + Google ML Kit Text Recognition fallback
  - **Semantic Parser & Predictor**: 15+ Thai banks, 7-Eleven/retail receipts, BE/CE date scoring, SPayLater/installment extraction, duplicate detection, and multi-signal category prediction

## Project Structure

```text
app/src/
├── main/
│   ├── assets/tessdata/                  # Bundled tha.traineddata & eng.traineddata
│   ├── res/
│   │   ├── values/strings.xml            # English strings
│   │   └── values-th/strings.xml         # Thai strings
│   └── kotlin/com/phutthada/moneytracker/
│       ├── MoneyTrackerApp.kt
│       ├── MainActivity.kt
│       ├── core/
│       │   ├── designsystem/             # NothingColors, NothingTypography, NothingTheme, components
│       │   ├── navigation/               # Type-safe AppRoute & MoneyTrackerNavHost
│       │   ├── security/                 # PinHasher & BiometricAuthManager
│       │   ├── common/                   # CurrencyFormatter
│       │   └── di/                       # DatabaseModule & RepositoryModule
│       ├── domain/
│       │   ├── model/                    # Transaction, BudgetPlan, ScheduledPayment, WalletHealth, BankSlipData
│       │   ├── repository/               # Repository interfaces
│       │   └── usecase/                  # Metrics, WalletHealth, Calculator, Schedules, Backup, SlipScan
│       ├── data/
│       │   ├── local/                    # Room Entities/DAOs/DB, DataStore, SlipFileStorage
│       │   ├── backup/                   # JSON v2.0.0 Backup DTOs
│       │   ├── ocr/                      # PromptPayQrDecoder, BankOcrEngine, BankSlipParser, SlipCategoryPredictor
│       │   └── repository/               # OfflineFirst*RepositoryImpl
│       └── feature/                      # dashboard, quickadd, slipscanner, transactions, scheduled, budget, security, datamanagement, system
└── test/                                 # JUnit 4 + Coroutines Test suites
```

## Build & Verification

```powershell
# Run JVM unit tests and compile debug APK
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug --no-daemon

# Run unit tests only
.\gradlew.bat :app:testDebugUnitTest --no-daemon

# Android Lint check
.\gradlew.bat :app:lintDebug --no-daemon
```
