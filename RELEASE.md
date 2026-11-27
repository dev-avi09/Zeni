# Zeni release candidate

## Version

- Application ID: `com.zeni.app`
- Version name: `1.0.0-rc1`
- Version code: `2`
- Min SDK: 26
- Target SDK: 36

## Release notes

First release candidate. Includes the complete Milestone 1–9 feature set with no new
financial features or database schema changes.

- Dashboard, transaction history, add/edit/delete, budgets, reports, and settings.
- Manual JSON backup and restore with preview and validation.
- Light, dark, and system themes with an adaptive launcher icon and system splash screen.
- Release build uses R8 minification and resource shrinking.
- Debug build remains available and signed with the default debug key.

Known non-blocking issues are listed in the final release report.

## Signing

Release signing credentials are intentionally kept outside source control.

By default, Gradle reads `%USERPROFILE%\.gradle\zeni-release.properties`. To use another
location, set `ZENI_SIGNING_PROPERTIES` to the full path of that properties file. Write the
properties file as UTF-8 **without a BOM**; a BOM prevents the first key from being read.

Required properties (values are not stored in this repository):

```text
zeni.release.storeFile
zeni.release.storePassword
zeni.release.keyAlias
zeni.release.keyPassword
```

The equivalent environment variables are:

```text
ZENI_RELEASE_STORE_FILE
ZENI_RELEASE_STORE_PASSWORD
ZENI_RELEASE_KEY_ALIAS
ZENI_RELEASE_KEY_PASSWORD
```

The release keystore is a local PKCS#12 keystore stored outside the project directory.
Do not commit keystore files, passwords, or the signing properties file.

## Build

Use the bundled Gradle wrapper and Android Studio's bundled JDK:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
.\gradlew.bat clean testDebugUnitTest connectedDebugAndroidTest assembleRelease bundleRelease
```

Artifacts:

```text
app\build\outputs\apk\release\app-release.apk
app\build\outputs\bundle\release\app-release.aab
```

Build information for `1.0.0-rc1` (version code 2):

- APK: 2,076,643 bytes, signed with v2 and v3 schemes.
- AAB: 4,630,535 bytes, suitable for Google Play upload.
- Package: `com.zeni.app`; label `Zeni`; minSdk 26; targetSdk 36.
- The merged manifest contains only AndroidX's signature permission
  `com.zeni.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`; the release variant is not
  debuggable and declares no user-facing permissions.

Verify the APK signature:

```powershell
$apksigner = 'C:\Users\avian\AppData\Local\Android\Sdk\build-tools\36.1.0\apksigner.bat'
& $apksigner verify --print-certs --verbose 'app\build\outputs\apk\release\app-release.apk'
```

Replace the build-tools version with another installed version if 36.1.0 is unavailable.

## Install for verification

Because the release APK has a different signature from the debug APK, uninstall the
debug build first:

```powershell
$adb = 'C:\Users\avian\AppData\Local\Android\Sdk\platform-tools\adb.exe'
& $adb uninstall com.zeni.app
& $adb install 'app\build\outputs\apk\release\app-release.apk'
& $adb shell am start -n com.zeni.app/.MainActivity
```

No test or seeded financial data is included in the release artifacts. A clean install
starts with default categories and zero balances.

## Verification results

- Unit tests: 110 tests, 0 failures, 0 errors, 0 skipped.
- Instrumented tests: 10 tests, 0 failures, 0 skipped.
- Signed release APK verified with `apksigner`: v2 and v3 schemes valid, one signer,
  RSA 2048, certificate SHA-256 digest
  `caea95e44296702fb366871be051eaff59b27cf5c05550cc2c01dadff5b1a5b4`.
- Clean install launched successfully; all six destinations (Home, History, Budgets,
  Reports, Settings, Add), transaction add/edit, budgets, all three report tabs,
  backup/export and restore, light/dark/system theme rendering, and restart persistence
  were exercised on a Pixel 6 / API 36 emulator.
- A synthetic 2023-transaction backup was restored to exercise large-data paths. History
  scrolling and dashboard first data remained usable; no new defect or ANR was observed.
  Results are noisy between runs, so the Milestone 9 performance observations remain
  documented as non-blocking rather than treated as a release blocker.
- No test or seeded financial data is included in the artifacts. A fresh app data state
  shows zero balances and an explicit "no opening balance set" explanation.

## Remaining known issues (non-blocking)

- Transaction-list scroll and dashboard first-data metrics vary considerably between
  runs on large synthetic datasets. No functional regression was found, so no speculative
  calculation or performance changes were made.
- A SAF picker was rotated from portrait to landscape during export; the callback still
  completed and the backup was written. The Milestone 9 observation could not be
  reproduced on this release build.
- A backup with an empty category array is accepted by the strict JSON parser. Such a
  file cannot be produced by the app itself (categories are seeded and are not deletable
  from the UI), so this is not treated as a release blocker.
- Repository flows use terminal `catch` blocks that emit empty fallback values and
  surface an inline error; the previously observed "empty screen until ViewModel
  recreation" behaviour was not reproduced.

## Source control

The verified Milestone 9 baseline is commit `e148e90`. Release preparation changes are
committed after verification. No remote push is performed.
