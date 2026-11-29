# Zeni

**A calm, local-first view of your money.**

Zeni is an Android personal finance app built with Kotlin and Jetpack Compose. It keeps financial data on the device while providing clear tools for recording transactions, planning budgets, and understanding spending patterns.

## Features

- Dashboard with available balance, opening balance, monthly income and expenses, net savings, category breakdown, and recent activity.
- Transaction history with search, type/category/date filters, editing, deletion, and dedicated income-source selection.
- Monthly category budgets with progress, remaining amounts, and month-to-month navigation.
- Weekly, monthly, and trends reports with charts, category analysis, and budget-versus-actual comparisons.
- Day, Night, and System appearance modes.
- Local JSON backup and restore through the Android Storage Access Framework.

## Architecture

Zeni uses a layered architecture with reactive state:

- **Presentation:** Compose screens, reusable UI components, Material 3 theme, navigation, and ViewModels exposing `StateFlow`.
- **Domain:** Financial models, repository interfaces, and pure calculation use cases for balance, expenses, budgets, reports, and Safe to Spend.
- **Data:** Room database, DataStore preferences, local profile-image storage, and manual JSON backup/restore.
- **Dependency wiring:** A manual `AppContainer` connects repositories and use cases.

Core technologies: Kotlin, Jetpack Compose, Material 3, Navigation Compose, Room, DataStore, Kotlin Coroutines/Flow, and `kotlinx.serialization`.

## Setup

Requirements: Android Studio with Android SDK 36, JDK 17+, and an emulator or device running API 26 or newer.

1. Clone the repository.
2. Open the project root in Android Studio and allow Gradle sync.
3. Run the app on a connected device or emulator.

Command line:

```bash
# Debug build
./gradlew assembleDebug

# Install debug build
./gradlew installDebug
```

On Windows, use `gradlew.bat` instead of `./gradlew`.

## Release builds

Release signing credentials are never stored in the repository. Configure either:

- `ZENI_SIGNING_PROPERTIES` pointing to a local properties file, or
- the individual `ZENI_RELEASE_*` environment variables.

Then build with:

```bash
./gradlew assembleRelease
```

The signed APK is written to `app/build/outputs/apk/release/`.

## Testing

```bash
# JVM unit tests
./gradlew testDebugUnitTest

# Instrumented tests on a connected device or emulator
./gradlew connectedDebugAndroidTest
```

## Privacy

Zeni has no cloud sync, external APIs, or `INTERNET` permission. Transactions, categories, budgets, preferences, and profile images are stored locally. Backups are exported and restored only through user-initiated system file pickers, and app backup is disabled in the manifest.

## License

Zeni is licensed under the **Apache License 2.0**. See [LICENSE](LICENSE) for the full license text.

The bundled **DM Serif Display** font is licensed separately under the **SIL Open Font License 1.1** — see [app/src/main/assets/licenses/DMSerifDisplay-OFL.txt](app/src/main/assets/licenses/DMSerifDisplay-OFL.txt).
