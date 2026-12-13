# Nutrice Sheets master plan

## Access change — 15 November 2026

POS 0.3.1 and Sheets 1.0.1 remove app PINs, Lock buttons, and owner access gates at the user's request. Both apps open directly, including installations with old PIN settings. This supersedes the owner-credential requirements below. Closed-day accounting rules, signed POS-to-Sheets transfers, and confirmation before replacing an archive remain in place.

## Recommended dashboard priorities

These are proposed next steps, not features delivered by the access change:

1. Open on a monthly overview, with a clear Daily register / Monthly workbook / Import history navigation. Back from a day returns to its month.
2. Show an Excel-style daily register: date, paid bills, Cash, GPay, sales, item margin, rent, electricity, expenses, net profit, drawer difference, and import status. Keep the date column and header visible while scrolling; tap a date for its bill and expense detail.
3. Show when each date was last received, which dates are missing, and which days have no transactions. A saved zero-sales day must look different from a day never imported.
4. Add a foreground Close day → Update Sheets flow in POS, with success, failure, and retry states. Update the same daily record and retain older months. Until this is built, changes reach Sheets only when dates are exported again.
5. Add date-range totals, search and filters for bill number, flavour, payment method, and expense category. Keep POS as the source for corrections.
6. Export the displayed month or range as a real .xlsx workbook using the existing POS format, with a clear save/share result. Sheets currently stores report data; importing it does not maintain a live Excel file.
7. Add archive backup/restore and clear recovery guidance before treating Sheets as a long-term reporting archive.

## Primary goal

From Nutrice POS, send a daily statement or date range straight to **Nutrice Sheets**, a separately installed Android app. Sheets saves it on the same device, opens the report, and updates its dashboard automatically. Sending the same day again refreshes the existing report, even in airplane mode.

## Recommended design

Build `:sheets` as a second Android application in this Gradle project with display name **Nutrice Sheets** and proposed app ID `com.nutrice.sheets`. Keep POS as the source of truth and give Sheets its own private Room database. Send compact, versioned report data through an explicit Android activity launch with a temporary read-only content URI. Add **Open in Nutrice Sheets** as the primary action in POS's Statement dialog and keep **Download Excel** as a separate action for a real `.xlsx` copy.

“Automatically updated” means each tap sends, imports, and opens the selected dates in one flow. POS changes appear in Sheets after the owner sends those dates again. The apps need neither internet access nor a server or web API. Keep the companion read-only, with spreadsheet-style tables for Nutrice reports.

```mermaid
flowchart LR
    A[POS Overview → Export] --> B[Choose a business day or date range]
    B --> C[Open in Nutrice Sheets]
    C --> D[Android passes a private report URI]
    D --> E[Sheets validates and commits the report]
    E --> F[Dashboard opens on the imported dates]
    B --> G[Download Excel]
```

## Phase 0 — Confirm the data and deployment contracts

**How this serves the primary goal.** Reuse the existing report calculations and verify that the two APKs can be installed together on the POS device.

- Follow `settings.gradle.kts` and `app/build.gradle.kts` for module setup. POS currently uses `com.nutrice.pos`, Android 8.0 minimum, Kotlin, Compose, and Room. Its release build currently uses the debug signing configuration. Inspect the installed certificate and verify that an updated POS APK can install over the existing app while preserving its data. Pair the two APKs with the same certificate for a controlled pilot. If the deployed signer is a debug key, require a separately tested backup and restore path before migrating to a private production key. Verify the certificate on both APKs with `apksigner verify --print-certs`. [Android app signing](https://developer.android.com/studio/publish/app-signing)
- Start at `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:127` and `ui/reports/ExcelExport.kt:51` under the same package. POS already offers date selection, preview, and `CreateDocument` for a styled Excel statement. `ui/AppShell.kt:121` marks Overview as owner-only. Day Close currently shares a text report. The Excel export is the entry point for this plan.
- Reuse `export/MonthExport.kt:44`, where `statement(db, from, to)` reads a consistent snapshot with `RoomDatabase.withTransaction`, and `export/ReportWorkbook.kt` for the existing Excel writer. The five tables are Sales, Bills, Items sold, Expenses, and Bill Lines. The POS assigns an ISO business date, and that stored date is the reporting key. Use existing report calculations and exact monetary units. [Room transaction API](https://developer.android.com/reference/kotlin/androidx/room/package-summary)
- Use the AndroidX activity result launcher, explicit `Intent`, `FileProvider.getUriForFile`, `FLAG_GRANT_READ_URI_PERMISSION`, `Activity.getCallingPackage`, and `PackageManager.checkSignatures`. Use the existing POS `FileProvider` with a new dedicated cache path. Verify API 26 behavior during the first two-app smoke test. [Activity results](https://developer.android.com/training/basics/intents/result) · [FileProvider](https://developer.android.com/reference/androidx/core/content/FileProvider) · [Activity.getCallingPackage](https://developer.android.com/reference/android/app/Activity#getCallingPackage()) · [PackageManager signatures](https://developer.android.com/reference/android/content/pm/PackageManager#checkSignatures(java.lang.String,%20java.lang.String))
- No prior Sheets module was found in the checkout or reachable Git history. Implement the reporting module from the current statement data. Treat any later recovered layout or workbook as reference material.

**Exit check.** Record the installed POS signer, target device OS, and expected old-to-new APK upgrade path before packaging a pilot for live use.

## Phase 1 — Add the shared report format

**How this serves the primary goal.** The two apps agree on which dates and figures a send replaces.

- Add a small `:sheet-data` library for the transfer DTOs, schema version, MIME type, and intent contract. Keep the POS Room entities and Sheets UI out of the library. Encode typed JSON with a bounded stream and explicit limits for payload size, rows, and text. Keep money as integer paise in the transfer, using exact conversions for the source fields that currently use rupees.
- Include the source ID, transfer ID, monotonic source revision, selected date boundaries, and a complete report snapshot for each selected POS business date. Day rows include cash, GPay, paid bill count, margin, rent, electricity, expenses, net profit, and drawer figures where available. Include bill, line, and expense rows with IDs for display and drill-down. Use the POS calculation for paid-item totals so cancelled bills stay visible in the register without counting toward sales.
- Extend the export snapshot builder at `export/MonthExport.kt:44` to map the required typed data from the same transaction. Keep the legacy workbook output using `ReportWorkbook.write`. Build each send from a fresh snapshot, even when a POS preview is open. Carry dates explicitly, including a selected day with no transaction rows so a corrected report can remove old rows. Preserve POS fixed costs and drawer state for empty sales days when present.
- Persist the source ID and revision counter in private POS state outside its restorable Room database. Reserve revisions durably and serialize revision allocation with snapshot capture so a newer revision always corresponds to a later capture. Make the export timestamp display-only. For a first release, pair Sheets with one POS installation. A changed source ID after reinstall or clear-data requires explicit owner confirmation and a fresh archive rebuild; retain the old dashboard until that replacement import succeeds. Recover any older dates by sending them again from POS after restore.

**Exit check.** Compare the typed format and existing workbook for the same fixture, including paise, a cancelled bill, mixed cash/GPay, a corrected drawer count, an empty day, and a month boundary. Follow `app/src/test/java/com/nutrice/pos/export/ReportWorkbookTest.kt` for fixture patterns.

## Phase 2 — Connect the two APKs

**How this serves the primary goal.** One tap opens the companion without a file picker or a public Downloads copy.

- Add **Open in Nutrice Sheets** to the owner-only Statement dialog, reusing Today, Yesterday, and date ranges. Build the payload off the main thread in a POS private cache subdirectory. Expose just this directory in `app/src/main/res/xml/file_paths.xml`. Pass a unique `content://` URI with a read grant to the exact Sheets import activity. Put only small control fields in intent extras. Follow the registration and result pattern in `ui/reports/ExcelExport.kt` with `ActivityResultContracts.StartActivityForResult`. [FileProvider](https://developer.android.com/reference/androidx/core/content/FileProvider) · [Activity results](https://developer.android.com/training/basics/intents/result)
- On POS, look up the known Sheets package through a narrow `<queries>` entry and verify its signature before generating or granting access to the payload. Sheets checks the Android-reported calling package and matching signing certificate before reading the URI. Require the expected action, MIME type, POS provider authority, and supported schema. Keep the launcher as a separate entry point that cannot import. [Package visibility](https://developer.android.com/training/package-visibility/declaring) · [Android custom permissions](https://developer.android.com/privacy-and-security/risks/custom-permissions)
- Show actionable states for missing app, mismatched signing certificate, incompatible versions, expired or unreadable payload, and cancelled import. Leave the selected dates available for retry. Caps on date span and payload size must be verified using real report volumes, with smaller date ranges offered if needed. Return a small result with the transfer ID and import status after the Room commit. Show the imported dashboard inside the Sheets flow, with a path back to POS. Clean up the staged file after a result and remove expired handoffs on a later POS launch without touching an active transfer.

**Exit check.** On a device with both apps installed, verify the handoff in airplane mode, including after restarting one of the apps. Try a wrong-signer companion, an unauthorized caller, a missing companion, and an expired transfer. Confirm the merged Sheets manifest has no internet or broad storage permission.

## Phase 3 — Store and refresh the dashboard

**How this serves the primary goal.** A date shows up once and reflects the latest successful send, including corrections and overlapping ranges.

- In Sheets, use Room with one daily snapshot keyed by `(sourceId, businessDate)`. Store the imported revision on that day. Validate the full request before writing, then apply newer days in a single transaction. Replace each accepted day's entire set of detail rows, including any lists now empty. An exact retry makes no changes. A stale export skips dates that already have a newer revision. Apply revision checks inside the transaction and preserve dates outside the sent range. Store last import details for a clear confirmation and open the requested range with the current saved rows.
- Create a dashboard with latest imported business date, date picker and month filter, sales/cash/GPay, paid bills, expenses, net profit, and drawer status. Open a day into spreadsheet-style read-only tables with headers for Sales, Bills, Items Sold, Expenses, and Bill Lines. Build month totals from the stored days and show imported days alongside the selected period so missing dates are visible. Reuse Compose Material 3 and the POS visual patterns while keeping Sheets independently installable.
- Preserve the owner boundary when opening Sheets directly and after transfer. On a shared device, require a locally configured owner credential for the Sheets dashboard and lock it when the owner session expires. First-use setup must come from an authenticated POS handoff. Keep credential material local to Sheets. Store the imported reports in app-private storage and exclude them from cloud backup and device transfer where supported. Explain that uninstalling or clearing Sheets removes its local archive and that the owner can rebuild it by resending dates from POS. [Android backup rules](https://developer.android.com/identity/data/autobackup)

**Exit check.** Send Monday twice, then send Monday with a correction, and then send Monday through Wednesday. Monday appears once, the corrected values appear in daily and month views, and the other two dates appear once each. Verify stale and interrupted imports preserve the latest committed data. Reopen Sheets from its launcher in airplane mode and verify that owner access is enforced.

## Phase 4 — Verify and package both APKs

**How this serves the primary goal.** The installed pair works on the owner's device and preserves live POS data during upgrade.

- Run the existing POS export and backup/restore regression suite plus focused transfer contract, transactional replacement, and upgrade tests. Test a range that crosses months and a later resend containing deleted expense rows, revised drawer cash, or cancelled bills. Compare workbook and Sheets figures for the same POS data. Test rollback on malformed payload and process death, including a successful commit followed by a lost activity result and a retry.
- Test install order, APK upgrades, signature mismatch, old and new contract compatibility, cleared Sheets storage, and restored POS backup. Smoke test on API 26 or 28 and on a recent Android device, including the device used at the shop. Verify owner-only access, airplane mode, and a clean Downloads folder after repeated sends. Verify that explicit **Download Excel** still creates a usable workbook.
- Deliver the upgraded POS APK and the separate **Nutrice Sheets** APK together with their version numbers, signer fingerprints, and offline installation steps. Verify an in-place upgrade against a test copy of POS data before installing on the live device.

**Exit check.** With both tested APKs installed, the owner can export Today from POS, see it in Sheets, correct the day in POS where allowed, resend it, and see one updated daily record. Record the verified device and OS versions.
