# Nutrice POS

> Offline point-of-sale and daily accounts for a small shop, built for Android.

![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Version](https://img.shields.io/badge/POS-0.3.2-blue)

Nutrice POS runs the counter: billing, cash and GPay payments, stock, expenses and the end-of-day close.
Everything is stored on the device, so it works without internet.
A companion app, **Nutrice Sheets**, receives daily reports from POS and shows them as spreadsheet-style registers.

## Features

- **Billing**: photo tiles for each flavour, cart, and Cash, GPay or split payments. Bill numbers follow the date and the morning or evening shift.
- **Bills**: browse and review past bills by day.
- **Stock**: track stock levels and item cost, so reports can show margin.
- **Expenses**: record rent, electricity and other daily costs.
- **Day close**: count the drawer, compare it with sales, and close the business day.
- **Reports**: daily and monthly totals, margin and net profit.
- **Export**: download a real `.xlsx` workbook, or send dates straight to Nutrice Sheets.
- **Backup and restore**: full database backup to device storage.
- **Offline first**: no account, server or network needed.

## Apps in this repository

| Module | App | Purpose |
|---|---|---|
| `:app` | Nutrice POS (`com.nutrice.pos`) | The counter app. Source of truth for all sales data. |
| `:sheets` | Nutrice Sheets (`com.nutrice.sheets`) | Read-only report viewer. Imports daily statements sent from POS into its own database. |
| `:sheet-data` | Library | The report data format both apps share. |

POS hands a report to Sheets through an explicit Android activity launch with a temporary read-only content URI.
Sending the same day again refreshes the existing report.

```mermaid
flowchart LR
    A[POS: choose day or range] --> B[Open in Nutrice Sheets]
    B --> C[Private content URI]
    C --> D[Sheets validates and saves]
    D --> E[Dashboard opens on those dates]
    A --> F[Download Excel .xlsx]
```

## Tech stack

- Kotlin 2.2, Jetpack Compose with Material 3
- Room 2.8 (KSP) for local storage, with exported schemas for migration tests
- AndroidX Lifecycle and ViewModel
- JUnit 4, Robolectric and Room testing for unit tests
- Android Gradle Plugin 9.3, min SDK 26 (Android 8.0), target SDK 37

## Getting started

### Prerequisites

- Android Studio (recent stable) with Android SDK 37
- JDK 11 or newer
- An Android 8.0+ device or emulator

### Build and run

```powershell
git clone https://github.com/aravindhan-krish/nutrice-apk.git
cd nutrice-apk
.\gradlew installDebug
```

Install the Sheets companion app too:

```powershell
.\gradlew :sheets:installDebug
```

### Release build

```powershell
.\gradlew assembleRelease
```

The APK is written to `app/build/outputs/apk/release/`.
Release builds use R8 and baseline profiles, so they run much faster than debug builds.

> **Note:** release builds are currently signed with the debug key, so they install over an existing debug install without losing data.
> Set up a private signing key before publishing to any store.

### Tests

```powershell
.\gradlew test
```

## Project structure

```text
app/src/main/java/com/nutrice/pos/
├── data/        Room database, entities, DAOs, repositories
├── domain/      Billing, menu, reports and money logic
├── export/      .xlsx workbook writer and Sheets export
├── backup/      Database backup and restore
└── ui/          Compose screens: billing, bills, stock, expenses,
                 dayclose, reports, profile, settings, theme
sheets/          Nutrice Sheets companion app
sheet-data/      Shared report format
scripts/         Developer tools (jank.ps1 frame-timing check)
```

## Performance check

`scripts/jank.ps1` measures frame timing on a connected phone through `adb`.
Measure the release build only.

```powershell
.\scripts\jank.ps1
```

## Credits

Flavour tile photos come from Wikimedia Commons. Authors and licences are listed in [IMAGE_CREDITS.md](IMAGE_CREDITS.md).

## License

No license has been chosen yet, so all rights are reserved.
