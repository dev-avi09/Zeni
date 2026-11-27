# Zeni

**Your Money. Your Clarity.**

[![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.3.21-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Min SDK](https://img.shields.io/badge/Min%20SDK-26%20(Android%208.0)-blue)](https://developer.android.com/about/versions/oreo)
[![Target SDK](https://img.shields.io/badge/Target%20SDK-36-blue)](https://developer.android.com)
[![Version](https://img.shields.io/badge/Version-1.0.0--rc1-informational)](#)

Zeni is a local-first personal finance and expense-tracking Android application built with Kotlin and Jetpack Compose. It helps users record income and expenses, manage monthly category-wise budgets, explore spending patterns through reports, and keep full control over their financial data.

---

## Features

- **Dashboard & Balance Overview**: View your all-time available balance (with an optional opening balance), monthly income, monthly expenses, net savings, category spending breakdown, and recent transactions.
- **Income & Expense Tracking**: Add, edit, and delete transactions with category selection, payment methods, dates, optional descriptions, and a dedicated income-source picker.
- **Transaction History, Search & Filtering**: Browse transactions grouped by day, search by description or category, and filter by transaction type, category, and date range.
- **Category-Wise Budgets**: Set monthly spending limits per expense category and track real-time usage progress.
- **Weekly, Monthly & Trends Reports**: Analyze spending across weekly, monthly, and historical trend views, with optional income-source filtering.
- **Light & Dark Themes**: Switch between Day, Night, and System appearance modes using Zeni's Material 3 color palette.
- **Local JSON Backup & Restore**: Export and restore financial data manually as JSON files through Android's Storage Access Framework.

---

## Technology Stack

| Category | Technology / Library | Version |
| --- | --- | --- |
| **Language** | Kotlin (JVM 17) | `2.3.21` |
| **UI Toolkit** | Jetpack Compose (Compose BOM) & Material 3 | `2026.06.01` |
| **Navigation** | Navigation Compose | `2.9.8` |
| **Lifecycle** | AndroidX Lifecycle (`viewmodel-compose`, `viewmodel-ktx`, `runtime-compose`) | `2.9.4` |
| **Local Database** | Room (`room-runtime`, `room-ktx`, `room-compiler` via KSP) | `2.8.5` |
| **Preferences** | Jetpack DataStore Preferences | `1.3.0` |
| **Concurrency** | Kotlin Coroutines & Flow | `1.11.0` |
| **Serialization** | `kotlinx.serialization-json` | `1.8.1` |
| **Build Tools** | Android Gradle Plugin (`8.13.2`), Gradle (`8.14.3`), KSP (`2.3.14`) | — |
| **DI** | Manual dependency container (`AppContainer`) | — |

---

## Architecture

Zeni follows a layered architecture with reactive state flow:

- **Presentation Layer (`presentation/`)**: Jetpack Compose screens, reusable UI components, Material 3 theme, Navigation Compose routes, and `ViewModel`s that expose `StateFlow` UI state.
- **Domain Layer (`domain/`)**: Core domain models (`Transaction`, `Category`, `Budget`, `PaymentMethod`, `ThemeMode`), repository interfaces, and pure financial calculation use cases (`CalculateBalance`, `CalculateBudgetUsage`, `CalculateExpenses`, `FinancialCalculations`, `FinancialReports`, `GenerateReport`).
- **Data Layer (`data/`)**: Room database (`ZeniDatabase`), DAOs, entities, repository implementations, `DataStoreUserPreferencesRepository`, and `ProfileImageStorage`.
- **Core & Supporting Modules (`core/util/`, `backup/`, `di/`)**: Currency, percentage, and date formatters (`Formatters`), category icon mappings (`CategoryIcons`), manual JSON backup/restore (`BackupManager`, `RestoreManager`), and manual dependency wiring (`AppContainer`).

### Data Flow

UI screens observe `StateFlow` from their `ViewModel` and dispatch user actions. `ViewModel`s invoke domain use cases and repository interfaces, which are backed by Room DAOs and DataStore preferences. Database and preference updates emit reactively via Kotlin `Flow` back up to the UI.

```mermaid
flowchart LR
    UI["Compose UI Screens"] -->|User Events| VM["ViewModels"]
    VM -->|StateFlow| UI
    VM --> UC["Domain Use Cases"]
    VM --> REPO["Repository Interfaces"]
    REPO --> IMPL["Repository Implementations"]
    IMPL --> ROOM["Room Database (zeni.db)"]
    IMPL --> DS["DataStore Preferences"]
    ROOM -->|Flow Updates| IMPL
    DS -->|Flow Updates| IMPL
```

---

## Project Structure

```text
app/src/
├── main/
│   ├── AndroidManifest.xml
│   └── java/com/zeni/app/
│       ├── MainActivity.kt                  # Entry point & theme setup
│       ├── ZeniApplication.kt               # Application class holding AppContainer
│       ├── backup/                          # SAF file storage, JSON validation, backup & restore
│       ├── core/util/                       # Formatters (paise/INR, dates) & CategoryIcons
│       ├── data/
│       │   ├── local/
│       │   │   ├── converter/               # Room TypeConverters
│       │   │   ├── dao/                     # TransactionDao, CategoryDao, BudgetDao
│       │   │   ├── database/                # ZeniDatabase & DatabaseSeeder
│       │   │   └── entity/                  # Room entities & relations
│       │   ├── preferences/                 # DataStoreUserPreferencesRepository
│       │   ├── profile/                     # Local profile image storage
│       │   └── repository/                  # Repository implementations
│       ├── di/                              # Manual AppContainer
│       ├── domain/
│       │   ├── model/                       # Domain models & enums
│       │   ├── repository/                  # Repository interfaces
│       │   └── usecase/                     # Balance, expense, budget & report calculations
│       ├── preferences/                     # UserPreferences model
│       └── presentation/
│           ├── components/                  # Reusable Compose UI components & charts
│           ├── navigation/                  # Screen routes, bottom bar & ZeniNavigation
│           ├── screens/                     # Feature screens & ViewModels
│           └── theme/                       # Material 3 colors, typography & shapes
├── test/java/com/zeni/app/                  # JVM unit tests
└── androidTest/java/com/zeni/app/           # Instrumented Room, migration & restore tests
```

---

## Database Overview

Zeni uses a local Room database (`zeni.db`, version `2`) seeded on creation via `DatabaseSeeder` with default income and expense categories, and upgraded from version 1 to 2 via `MIGRATION_1_2`.

### Core Entities

- **Transactions (`transactions`)**: Records individual income and expense entries (`amount`, `type`, `categoryId`, `description`, `date`, `paymentMethod`, `createdAt`, `updatedAt`). Linked to `categories(id)` via a foreign key (`ON UPDATE CASCADE`, `ON DELETE RESTRICT`), with indices on `categoryId`, `date`, and `type`.
- **Categories (`categories`)**: Stores income and expense categories (`name`, `icon`, `type`, `isDefault`, `isArchived`) with a unique index on `(name, type)`. Archived categories are retained so historical transactions keep their original classification.
- **Budgets (`budgets`)**: Stores monthly category spending limits (`categoryId`, `amount`, `month`, `year`). Linked to `categories(id)` via a foreign key (`ON UPDATE CASCADE`, `ON DELETE CASCADE`), with a unique index on `(categoryId, month, year)` enforcing one budget per category per month and year.

### Integer-Paise Money Storage

All monetary amounts (`TransactionEntity.amount`, `BudgetEntity.amount`, and `openingBalancePaise`) are stored as `Long` integer paise (`1 INR = 100 paise`). Floating-point types are never used for money anywhere in Zeni.

---

## Installation and Setup

### Prerequisites

- **Android Studio** (with Android SDK and JDK 17+)
- **Android SDK**: Compile & Target SDK `36`, Min SDK `26`

### Setup Steps

1. **Clone the repository**

   ```bash
   git clone <repository-url>
   cd Zeni
   ```

2. **Open in Android Studio**
   - Launch Android Studio and select **Open**.
   - Choose the `Zeni` root directory and allow **Gradle sync** to complete.

3. **Run the application**
   - Select an Android emulator or connected device (API 26+) in Android Studio and click **Run**, or install from the command line:

   ```bash
   # macOS / Linux
   ./gradlew installDebug

   # Windows
   .\gradlew.bat installDebug
   ```

4. **Build the debug APK**

   ```bash
   # macOS / Linux
   ./gradlew assembleDebug

   # Windows
   .\gradlew.bat assembleDebug
   ```

   The generated debug APK will be located at `app/build/outputs/apk/debug/app-debug.apk`.

---

## Backup and Restore

Zeni provides manual JSON backup and restore (`formatVersion = 1`) through Android's **Storage Access Framework (SAF)** (`AndroidBackupFileStorage`), without requesting broad storage permissions.

- **Export (`BackupManager`)**: Serializes categories, budgets, transactions, and the opening balance preference into a structured JSON file at a user-selected URI.
- **Validation (`BackupJson`)**: Parses and validates backups element-by-element before any data is touched—verifying the format version, timestamps, non-negative opening balance, allowed payment methods, duplicate IDs/names, and foreign-key references.
- **Preview & Safe Restoration (`RestoreManager`)**: `preview()` reads and validates the backup file so the user can inspect a summary before confirming. `restore()` snapshots current data, replaces Room tables atomically inside `RestorationDestination`, and updates DataStore preferences—automatically rolling back to the previous snapshot if applying preferences fails.

---

## Privacy

- **Local-First Storage**: All financial records, categories, budgets, preferences, and profile images are stored locally on the device using Room and DataStore.
- **No Cloud Sync or External APIs**: Zeni contains no networking libraries, cloud synchronization, or external API integrations. `AndroidManifest.xml` declares no `INTERNET` permission and sets `android:allowBackup="false"`.
- **User-Controlled Backups**: Backups are exported and imported only when initiated by the user through the system file picker.

---

## Testing

The project includes both JVM unit tests and Android instrumented tests:

- **Unit Tests (`app/src/test/java/com/zeni/app/`)**: Test ViewModels, financial calculations, balance/budget/report use cases, payment methods, and backup/restore logic using JUnit 4, `kotlin-test`, and `kotlinx-coroutines-test`.
- **Instrumented Tests (`app/src/androidTest/java/com/zeni/app/`)**: Test Room database behavior, `MIGRATION_1_2` (`PocketMoneyMigrationTest`), and atomic database restore (`RestoreDatabaseTest`) using AndroidX Test and `room-testing`.

Run the test suites with Gradle:

```bash
# Run JVM unit tests (macOS / Linux)
./gradlew testDebugUnitTest

# Run JVM unit tests (Windows)
.\gradlew.bat testDebugUnitTest

# Run instrumented tests on a connected device or emulator
./gradlew connectedDebugAndroidTest
```

---

## License

No license has been specified for this repository.
