# Evidence: Nutrice POS

All source paths below are relative to the repository root. Evidence is from the current working tree, including the user's existing UI edits. Layout conclusions are source-inferred unless stated otherwise. Historical screenshots and concepts are not proof of the installed app. No live device, cashier interview, or screen-reader session was used.

## E1. Primary task and structure

The app already supports a complete local sale: unlock, open the day with opening cash, select products, review the cart, choose Cash/GPay/Split, calculate change, save, and start the next sale. Bills can be found and cancelled with owner approval and a reason. Supporting stock, expense, reporting, reconciliation, backup and export features exist.

Sources: `app/src/main/java/com/nutrice/pos/ui/AppShell.kt:103-179`; `app/src/main/java/com/nutrice/pos/ui/billing/BillingScreen.kt:151-299,516-532,612-683`; `app/src/main/java/com/nutrice/pos/ui/bills/BillsScreen.kt:90-160,249-291`.

Bounded authored-control counts, including disabled controls:

- Phone catalog, day open, blank search, empty cart, six seeded categories and one visible tile: **16** = five navigation destinations, search, stock toggle, six category controls, tile tap and two steppers. Each extra tile adds three; nonempty search adds one clear control; nonempty cart adds the review CTA. This is not a measured semantics-tree count.
- Phone checkout, one cash-paid line: **18** = five navigation destinations, Back, Clear, two line steppers, three payment choices, four cash presets, cash field and save.
- Maximum inspected source-expanded catalog container path: **16** authored containers, excluding Compose internals. This is a structural observation, not a performance diagnosis.
- Repeated add-one affordance: tile tap and tile `+`; wide checkout also offers cart `+`. Clear is available explicitly and through system Back.
- Unused-import/dead-prop counts: not established by this source review.

Count sources: `AppShell.kt:114,137-172,232,297-307`; `BillingScreen.kt:198-299,363-451,465-498,525-582,619-650`; `domain/Menu.kt:7-13`; `data/AppDatabase.kt:58-60`, all beneath `app/src/main/java/com/nutrice/pos/`.

## E2. Checkout integrity and recovery

1. **Save-time edits can disappear.** `charge()` captures a cart snapshot, sets `saving`, persists the snapshot and replaces the current cart on success. `change`, `clear`, payment and tender setters accept changes during that interval; only the save action itself is guarded. Source-supported race, not reproduced on a device. Sources: `app/src/main/java/com/nutrice/pos/ui/billing/BillingViewModel.kt:79-119`; `BillingScreen.kt:447-451,472,493-498` in the same directory.
2. **Back clears a draft on the catalog.** System Back invokes `vm.clear()` for a nonempty bill when the cart panel is closed. Undo is transient and adding a product replaces it. Sources: `app/src/main/java/com/nutrice/pos/ui/billing/BillingScreen.kt:198-202`; `BillingViewModel.kt:86-94`; `app/src/test/java/com/nutrice/pos/ui/billing/ClearUndoTest.kt:39-44`.
3. **Interrupted save is unresolved.** Restoring a state with `saving=true` drops the bill to avoid double charging; there is no saved/unsaved reconciliation in that restoration function. Sources: `app/src/main/java/com/nutrice/pos/ui/billing/BillingViewModel.kt:50-54`; `app/src/test/java/com/nutrice/pos/ui/billing/CartRestoreTest.kt:57-65`.
4. **Digital payment is recorded manually.** GPay instructions direct staff to verify an external payment; the local save action does not initiate or confirm a provider transaction. Use a label consistent with recording a payment. Sources: `app/src/main/java/com/nutrice/pos/ui/billing/BillingScreen.kt:519-532`; `app/src/main/java/com/nutrice/pos/data/BillRepository.kt:31-57`.
5. **Stock policy is inconsistent across layers.** UI blocks exhausted products, but the repository permits negative stock and existing tests expect it. A stale draft can bypass the visible restriction. Decide whether negative stock is permitted before changing behavior. Sources: `app/src/main/java/com/nutrice/pos/ui/billing/BillingScreen.kt:404-412,497-498`; `app/src/main/java/com/nutrice/pos/data/BillRepository.kt:31-56`; `app/src/test/java/com/nutrice/pos/data/BillRepositoryTest.kt:50-58`.

Preserve transactionality, payment validation, saved draft support outside interrupted saves, and failure retention: `BillRepository.kt:27-57`; `BillingViewModel.kt:42-44,67-72,111-119`; `app/src/test/java/com/nutrice/pos/ui/billing/CartStateTest.kt:13-25`.

## E3. Space, typography and visual system

- The brand is already defined: purple `#6B2A8F`, plum `#2A0E3D`, mango `#F6A821`, cream `#FFF9F2`, ink `#24122F`. `app/src/main/java/com/nutrice/pos/ui/theme/Theme.kt:11-35` declares **22 opaque colors**; Material mapping also uses white. Palette size is not the number of colors simultaneously displayed.
- Shared/catalog components reference 15 brand tokens, plus white/transparency; product fallback colors and photographs are excluded. Source scope: `ui/Common.kt`, `ui/AppShell.kt`, `ui/billing/BillingScreen.kt`.
- Observed spacing/padding/gaps: `[4,6,8,10,12,14,16,18,20,24] dp`. Type sizes/bounds: `[6,8,11,12,13,14,15,16,17,18,20,22,24,26,28,40] sp`. Sources: `Common.kt:50-135`; `AppShell.kt:185-277`; `BillingScreen.kt:224-285,378-451,485-559`.
- Phone chrome uses a 56dp logo band, 52dp title row, 30dp drip and at least 72dp bottom navigation: **at least 210dp**, before system insets, search, categories and bill review. Sources: `AppShell.kt:169-171,258-277`.
- Two catalog columns require `24 + 160 + 12 + 160 + 24 = 380dp` of available width. At 360dp, the adaptive grid becomes one column. Source: `BillingScreen.kt:263-267`. This is an inferred constraint, not a captured runtime viewport.
- Rail switches at 600dp overall width; billing splits only at 840dp remaining width. With an 88dp rail, simultaneous catalog/cart begins around 928dp overall. Sources: `AppShell.kt:137-150,185-188`; `BillingScreen.kt:198-199,294`.
- Rail has eight fixed 72dp destinations and no scrolling; short landscape windows need verification. Source: `AppShell.kt:185-202`.
- Shrink-to-fit bounds reach **6sp stat labels**, **8sp stat values/navigation**, and **11sp product names**. Sources: `Common.kt:122-124`; `AppShell.kt:220`; `BillingScreen.kt:434-436`.
- Shapes vary across 12/16/18/20dp and pills. The repeated photo rings, strong selection fills, borders, quantities and large branded header compete for attention. Sources: `Common.kt:59,116`; `AppShell.kt:245-277`; `BillingScreen.kt:378-451,554`.
- Theme uses a light scheme only and does not supply a consolidated typography specification. Source: `app/src/main/java/com/nutrice/pos/ui/theme/Theme.kt:38-58`.

## E4. Accessibility and state coverage

Calculated source-token contrast on sampled actual foreground/background pairs:

| Pair | Ratio |
| --- | ---: |
| Ink / white | 17.46:1 |
| White / Purple | 8.92:1 |
| Plum / Mango | 8.58:1 |
| Muted / white | 6.16:1 |
| Muted / Cream | 5.89:1 |
| Muted / MangoTint | **5.74:1** |
| OnWarning / Warning | 6.64:1 |
| OnSuccess / Success | 5.84:1 |
| OnPlum / Plum | 13.08:1 |

Method: standard sRGB relative luminance on explicit opaque token values. The lowest verified sampled pair is 5.74:1; all sampled normal-text pairs clear 4.5:1. This does not certify whole-app contrast, disabled alpha states, photographs or animation frames. Token values: `Theme.kt:11-35`; usages: `BillingScreen.kt:309-312,415,434-444,509-530,653`; `AppShell.kt:187-220,245-265`; `ui/stock/StockScreen.kt:168-173`.

| State | Evidence and gap |
| --- | --- |
| Empty | Cart, no search results and no-stock guidance exist (`BillingScreen.kt:256-261,304-314,476-482`); an entirely empty menu still has an empty grid. |
| Loading | Saving and PIN checking exist (`BillingScreen.kt:532`; `ui/Access.kt:97-128`); startup/day loading is visually blank (`AppShell.kt:123`; `BillingScreen.kt:151`). |
| Error | Underpayment, split validation, wrong PIN and save failure exist (`BillingScreen.kt:647-679`; `Access.kt:109-121`; `BillingViewModel.kt:117-119`). Supporting forms dismiss too early; see E5. |
| Success | Bill snackbar, haptic and search reset exist (`BillingScreen.kt:183-193`). No direct saved-bill action is supplied here. |
| Focus | Material controls supply defaults; tab changes clear focus (`AppShell.kt:294-296`). TalkBack order, external keyboard traversal and focus restoration are untested. |
| Disabled | Stock/zero quantities, invalid payment and PIN checking have disabled states (`BillingScreen.kt:412,447,451,498,527`; `Access.kt:124`). Save-time mutation remains a gap (E2). |

48dp quantity controls, descriptive product actions and selected/role semantics are strengths: `BillingScreen.kt:417-420,547-559,580`; `Common.kt:54,63`. Cash choice and bill filters specify 44dp visual height: `BillingScreen.kt:630`; `ui/bills/BillsScreen.kt:135`. Compose may expand actual hit bounds; measure bounds and overlap before declaring runtime failure. Expense month arrows have no descriptive labels at their callsites: `ui/expenses/ExpensesScreen.kt:139-142`.

The payment footer is not scrollable while cart rows use remaining height, so split/keyboard/large-font combinations need testing: `BillingScreen.kt:460-534,682`. ARIA landmarks and web skip links are not applicable to a native Compose app.

## E5. Honesty, operations and missing workflows

| Priority | Finding | Source |
| --- | --- | --- |
| Critical | Restore says **“nothing was changed”** on any failure. Replacement closes and deletes live database files before copying staged files, with no rollback in that code. A safety backup is made first, but cannot substantiate the unchanged guarantee. | `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:601`; `app/src/main/java/com/nutrice/pos/backup/BackupManager.kt:175-185` |
| High | Expense, stock and menu forms dismiss before asynchronous save completes, so values are unavailable for correction after failure. | `ui/expenses/ExpensesScreen.kt:108-110,210`; `ui/stock/StockScreen.kt:86-94,208-209`; `ui/settings/SettingsScreen.kt:127-128,279-280` |
| High | Cash denomination entry is remembered only in composition and resets on rotation, explicitly acknowledged in a source comment. | `ui/dayclose/DayCloseScreen.kt:272-274` |
| Medium | Cash described as **“in the drawer”** is calculated expected cash, not a physical count. | `ui/expenses/ExpensesScreen.kt:98-100,246`; `data/DayRepository.kt:12` |
| Medium | **Profit** has different bases: item margin in export, daily/weekly profit before other expenses, monthly net after other expenses. Existing calculations/explanations should be preserved while labels become explicit. | `ui/profile/ProfileScreen.kt:95,104,116,132`; `domain/Reports.kt:32,49-50`; `export/MonthExport.kt:68` |
| Medium | Ordinary expense row taps enter a deletion confirmation rather than opening detail. Owner checks remain present. | `ui/expenses/ExpensesScreen.kt:183-219` |
| Conditional gap | Current Stock actions are Stock in and Count. Dedicated reasoned wastage is absent, although an old WASTE type and historical screenshots exist. Add only if spoilage/damage is a real shop task. | `ui/stock/StockScreen.kt:97,195-209`; `data/StockRepository.kt:19-29`; `data/Entities.kt:86` |
| Medium | Adding from a historical expense month creates today's entry without showing that date in the dialog. | `ui/expenses/ExpensesScreen.kt:104-105,210,224-250`; `data/StockRepository.kt:51-60` |
| Medium | Closed-day expense rejection is surfaced after form entry. The no-day-yet case is allowed by the current guard; policy should be explicit. | `ui/expenses/ExpensesScreen.kt:175-180,254`; `data/StockRepository.kt:53-56`; `data/DayRepository.kt:64-66` |

Paths in shorter entries above are beneath `app/src/main/java/com/nutrice/pos/`. The full scoped copy inventory is in [copy-inventory.md](copy-inventory.md).

Useful label changes: Home -> Sell; My Nutrice -> Overview; Opening float -> Opening cash; X-report -> Today's sales; Z-report -> Closed day summary; EB -> Electricity; Count -> Correct stock count; Charge -> Save cash sale / Confirm payment and save. Validate local language preferences before changing Selavu, and use UPI instead of GPay only if the shop accepts other UPI apps. Sources: `ui/AppShell.kt:103-114`; `ui/dayclose/DayCloseScreen.kt:195-197,285,353`; `domain/Access.kt:34-42`; `ui/reports/ReportsScreen.kt:342,368`; `ui/stock/StockScreen.kt:97`; `ui/billing/BillingScreen.kt:519-532`.

No marketing superlatives, hidden charges or confirmshaming were identified in the scoped strings. The false restore guarantee is a behavior mismatch, not evidence of intentional manipulation.

## E6. Existing quality to preserve

- Bill + lines + inventory writes share a transaction; cancellation retains the bill and restores inventory (`data/BillRepository.kt:27-75`).
- Owner approval grants one action while keeping the staff session (`ui/Access.kt:145-183`).
- Closing distinguishes an unentered count from deliberate zero and shows discrepancy before confirmation (`ui/dayclose/DayCloseScreen.kt:277-278,292-326,356-399`).
- A backup failure after closing correctly states that the day was closed (`ui/dayclose/DayCloseScreen.kt:165-184`).
- Restore validates input/version and makes a safety backup; backup UI explains retention/location/off-phone risks (`backup/BackupManager.kt:158-177`; `ui/settings/SettingsScreen.kt:541-562,591-592`).
- XLSX export already includes Sales, Bills, Items sold and Expenses (`export/MonthExport.kt:23-75`).
- Lifecycle-aware collection and transition motion controls already exist (`ui/AppShell.kt:306-345`; `ui/theme/Motion.kt:30-55`).

## E7. Native weight, friction and verification

This is native Android: initial JS bytes, browser requests and ARIA counts are **not applicable**. Cold startup/interactive latency, peak image memory, runtime frame timing, focus order and live network traffic were **not measured**. Do not substitute source line counts for these metrics.

The manifest declares no INTERNET permission (`app/src/main/AndroidManifest.xml:1-44`), and repositories use local Room. The reviewed primary-view source contains no application network request; runtime network activity was not captured. The source uses image prewarming/caching (`app/src/main/java/com/nutrice/pos/NutriceApp.kt:63-64`; `ui/billing/FlavourImages.kt:23-50`).

The delegated weight pass identified zero authored notification badges or modal dialogs on ordinary initial load. Configured PINs present one full-screen lock gate; an unopened day presents one embedded Open day card, not a dialog. An all-zero-stock menu can show one warning banner; category counts are content badges. Sources: `ui/AppShell.kt:123-128`; `ui/Access.kt:113-129`; `ui/dayclose/DayCloseScreen.kt:190-204`; `ui/billing/BillingScreen.kt:306-314,363-394`.

Image warming covers 44 flavor assets and two logos, plus uploaded photos. Process-wide maps have no eviction policy (`ui/billing/FlavourImages.kt:23-38,48-76`); cache misses may decode synchronously while background warming races. The delegated image-header inspection found 1,032,855 compressed bytes for 46 bundled images; width × height × 4 yields approximately 12.19 MiB of ARGB pixel data. This is an estimate, not measured heap/GPU usage. Measure before adding cache infrastructure. Billing keeps the screen awake while its lifecycle is started (`ui/billing/BillingScreen.kt:133-137`), a purposeful counter behavior whose energy cost was not measured.

System dark preference is ignored by the sole light scheme (`ui/theme/Theme.kt:38-58`). Reduced motion is read once using `remember`, and shared transitions use it (`ui/theme/Motion.kt:30-55`); observing a setting change while running needs checking. No continuous idle-animation loop was found in the reviewed primary shell/catalog/motion source; finite transitions are not idle animation. Do not extrapolate to every OS effect.

Baseline profile declarations and a manual frame-timing script exist (`app/src/main/baseline-prof.txt:1-5`; `scripts/jank.ps1:1-9`), but their presence does not prove installed profile effectiveness or smoothness. Release currently uses the debug signing key (`app/build.gradle.kts:23-29`); stable production signing and a data-preserving upgrade plan are needed before distribution.

Fresh unit-test/lint/release-build results and package size are recorded in [06-verification.md](06-verification.md) once the run completes. Historical test XMLs dated 2026-11-01 were not treated as results for the current source.

## E8. Image evidence and external references

- `screenshots/20-phone-billing.png`: historical Billing view with price tabs, colored placeholders and drip; source now adds search, category labels, photos and quantity controls.
- `screenshots/redesign/01-home.png`: actually shows the PIN lock screen. Filename is not a reliable screen identifier.
- `design/frames/Home.png`: concept, not current implementation; rectangular imagery and white navigation differ from source. Large imagery should be tested for cashier throughput.
- `design/frames/Current bill.png`: concept with a clear monetary hierarchy; not proof of current keyboard-safe behavior.

Official references checked 2026-11-09:

- Android recommends familiar primary navigation, typically three to five same-level destinations, with a rail for larger screens: [Layouts and navigation patterns](https://developer.android.com/design/ui/mobile/guides/layout-and-content/layout-and-nav-patterns).
- Compose provides useful default semantics and minimum interactive regions, but small custom controls may have expanded bounds that still require checking for overlap: [API defaults](https://developer.android.com/develop/ui/compose/accessibility/api-defaults).
- Custom controls need appropriate accessibility semantics: [Semantics](https://developer.android.com/develop/ui/compose/accessibility/semantics).
- Runtime behavior, state restoration and familiar Android interaction are part of the quality floor: [Core app quality guidelines](https://developer.android.com/docs/quality-guidelines/core-app-quality).

## Subagent coverage and limits

Structural/workflow, visual/accessibility, copy/operations and weight/friction were separate delegated passes; the primary agent synthesized scores and verified the save race, Back behavior, restore replacement, theme, stock actions and cash-count persistence in source. No measured cashier throughput, peer-product comparison, hardware testing, live payment confirmation, fault injection or security certification was performed.
