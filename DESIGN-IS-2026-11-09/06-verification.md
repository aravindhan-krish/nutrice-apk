# Verification of current source

Date: 2026-11-09. No application-source edits were made during the audit. Existing uncommitted changes in `ui/AppShell.kt` and `ui/billing/BillingScreen.kt`, and the user's `design/` assets, were preserved.

## Fresh checks

Command (using the installed Android Studio JBR as JAVA_HOME):

```powershell
.\gradlew.bat --offline testDebugUnitTest lintDebug assembleRelease
```

Result: **BUILD SUCCESSFUL**, 3m 18s, 87 actionable tasks (20 executed, 67 up-to-date).

- **57 tests, 14 suites, 0 failures, 0 errors, 0 skipped**. Test XML timestamps are 2026-11-09; these are fresh results, not the older November 1 reports.
- **Android lint: 0 errors, 8 warnings**.
- **Release APK assembled:** `app/build/outputs/apk/release/app-release.apk`, **2,761,165 bytes (2.63 MiB)**. This packages the current implementation, not the redesign proposed in the audit.

## Existing test coverage

| Suite | Tests |
| --- | ---: |
| BackupManagerTest | 6 |
| BillRepositoryTest | 7 |
| DayRepositoryTest | 5 |
| MigrationTest | 1 |
| StockAndExpenseTest | 6 |
| BillingTest | 4 |
| MenuSeedTest | 4 |
| PinTest | 4 |
| ReportCalculatorTest | 8 |
| XlsxTest | 4 |
| CartRestoreTest | 3 |
| CartStateTest | 2 |
| ClearUndoTest | 2 |
| FlavourImagesTest | 1 |

Sources: `app/build/test-results/testDebugUnitTest/TEST-*.xml`.

Passing tests validate the cases they contain. In particular, current tests deliberately expect dropped mid-save drafts and negative stock in certain repository cases; passing does not resolve the design-policy gaps. The inspected backup tests do not inject replacement failure after live files are removed.

## Lint warnings

| Rule | Location | Relevance |
| --- | --- | --- |
| UnusedAttribute | `app/src/main/AndroidManifest.xml:12` | Predictive-back attribute ignored on older supported APIs; not a build failure. |
| VectorRaster | `app/src/main/res/drawable/drip.xml:4` | Large vector geometry; aligns with reviewing permanent drip decoration, not proof of slow frames. |
| VisibleForTests | `app/src/main/java/com/nutrice/pos/ui/billing/BillingViewModel.kt:60` | Default SavedStateHandle construction flagged for intended visibility. |
| ConfigurationScreenWidthHeight | `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:166` | Screen configuration size can differ from actual available window size. |
| ConfigurationScreenWidthHeight | `app/src/main/java/com/nutrice/pos/ui/stock/StockScreen.kt:158` | Same window-sizing issue. |
| ModifierFactoryExtensionFunction | `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:314` | Modifier factory convention. |
| DataExtractionRules | `app/src/main/AndroidManifest.xml:7` | Modern backup/device-transfer policy deserves explicit review. |
| ObsoleteSdkInt | `app/src/main/res/mipmap-anydpi-v26` | Resource qualifier unnecessary at minSdk 26; low priority. |

Full reports: `app/build/reports/lint-results-debug.html`, `.txt`, `.xml`, `.sarif`. Gradle also reported deprecated features that will need attention before Gradle 10. Robolectric emitted a native-access warning; the tests still passed.

## Unmeasured scope and release risk

No APK was installed or launched during this audit. No real payment, startup/frame trace, touch-bound inspection, TalkBack run, keyboard/large-font matrix or restore failure injection was performed. Layout findings are source-derived. Historical screenshots were explicitly separated from concepts/current source.

`app/build.gradle.kts:26-28` signs release with the debug key. Production distribution needs a controlled signing decision and data-preserving upgrade path; changing keys blindly can require uninstalling an existing installation. Do not label this artifact production-ready on the strength of assembly alone.
