# A premium Nutrice cashier experience

**Recommendation: redesign the selling workflow and shared screen system, retaining the existing native app and financial logic.** The current product has useful operations and tests; the biggest gains come from safer interactions, readable layouts and clearer money labels. A new framework, more decorative animation or a large feature list would not solve the observed problems.

This is an analysis and implementation plan. No app source was changed by this audit. Three subagents supplied four evidence lenses: structural/workflow, visual/accessibility, copy/operations and native weight/friction. The source-based Rams score is **12/30**; it is not a measured usability rating. See [evidence](01-evidence.md), [scorecard](02-scorecard.md) and [build verification](06-verification.md).

Device requirement: **phones and tablets have equal priority**, confirmed by the user during the audit. Specify and validate each layout independently against the actual counter devices before finalizing density.

## What needs attention first

| Priority | Current problem | Required outcome |
| --- | --- | --- |
| P0 | Restore can fail after replacing live data while claiming nothing changed. | Proven recovery/rollback and truthful error status. A backup alone is not proof of rollback. |
| P1 | Back clears an unfinished sale; edits during save can disappear; interrupted save is ambiguous. | Draft survives Back; save runs once against a frozen bill; process recovery resolves saved versus unsaved safely. |
| P1 | Forms close before save succeeds; day-close count resets on rotation. | Keep input until success; recover inline after errors; retain count during recreation. |
| P1 | At least 210dp of phone chrome; two product columns need 380dp; text can shrink to 6–11sp. | Compact task bar, deliberate responsive catalog, readable labels/money and keyboard-safe checkout. |
| P2 | Profit, drawer cash and digital-payment wording imply different things in different places. | Explicit financial definitions and payment-recording language across UI and export. |
| P2 | Stock UI prevents overselling while the repository/tests allow negative stock. | One intentional stock policy, applied at the commit boundary and explained to staff. |
| P2 | Expense row tap leads to deletion; stock lacks a dedicated wastage action. | Expense detail with explicit authorized deletion; validate whether reasoned wastage is part of daily work. |
| Release | Release uses a debug signing key; runtime quality remains unmeasured. | Planned production signing/upgrade path and checks on actual devices. |

Evidence for each row: [E2](01-evidence.md#e2-checkout-integrity-and-recovery), [E3](01-evidence.md#e3-space-typography-and-visual-system), [E5](01-evidence.md#e5-honesty-operations-and-missing-workflows), [E7](01-evidence.md#e7-native-weight-friction-and-verification).

## Recommended navigation

Keep five stable phone destinations:

| Destination | Purpose |
| --- | --- |
| **Sell** | Catalog, current bill and payment. Make this the staff default. |
| **Bills** | Find a sale, inspect payment/lines, owner-approved cancellation with reason. |
| **Stock** | Available quantities, low-stock filter, receive stock, correct count; wastage if validated. |
| **Day** | Opening cash, today's reconciliation, physical count and closed-day summary. |
| **More** | Expenses, owner Overview, Reports, Menu & prices, PINs, Backup and Settings. |

Use a rail for wider windows with the same primary destinations; avoid fitting all eight destinations into a short fixed rail. Keep role checks at the existing action/data boundaries. Owner Overview is a secondary destination; staff should open directly into selling.

This preserves familiar navigation while shortening labels. Android recommends three to five peer destinations and adapting the navigation pattern to available space: [official guidance](https://developer.android.com/design/ui/mobile/guides/layout-and-content/layout-and-nav-patterns).

## Cashier workflow

```mermaid
flowchart LR
  A[Unlock] --> B{Day open?}
  B -->|No| C[Enter opening cash]
  C --> D[Sell: search and add]
  B -->|Yes| D
  D --> E[Review bill and payment]
  E --> F[Save frozen bill once]
  F -->|Saved| G[Bill number and amount; next sale]
  G --> D
  F -->|Failed| E
```

1. **Unlock:** clear owner/staff identification and one PIN action; preserve scoped owner approval. A small first-run checklist should explain owner PIN, menu/prices, opening stock, payment details and backup. Do not introduce a long tutorial on every launch.
2. **Open day once:** show “Opening cash” with a plain explanation and zero as an intentional amount. Distinguish “not opened yet” from “closed for today.”
3. **Sell:** show search, readable categories, compact product rows/cards, price and availability. Keep a persistent bill count/total and **Review bill** action. Preserve draft when navigating or pressing Back.
4. **Review/payment:** one total, editable lines, Cash / GPay / Split, appropriate fields and a single save action. Cash shows amount received and change; split shows both components and the remaining cash. Staff must explicitly verify the external digital payment before recording it. Preserve the shop's GPay label unless broader UPI acceptance is confirmed.
5. **Save:** disable all bill mutation for the short write interval, including ViewModel entry points. On failure, keep the same bill and input. On success, show bill number, amount and payment method, with **View bill** as a snackbar action; the next sale is immediately ready.
6. **Interrupted save:** recover by a stable checkout identity and saved-bill lookup, rather than silently dropping/retrying the bill. If this requires a persisted request identifier, include the entity/DAO/schema migration and upgrade test as part of that focused change. Do not infer success from time or amount alone.

Current-to-target comparison:

| Step | Current | Target |
| --- | --- | --- |
| Catalog | Tall logo/title/drip + search/tabs | Compact title/status + search/tabs; more room for products |
| Back | Nonempty catalog clears bill | Preserve draft; explicit Clear bill retains Undo |
| Payment | Charge may imply provider payment | Save cash sale / Confirm payment and save; manual verification explicit |
| Saving | Only save button is guarded | Frozen inputs and one commit; recoverable retry |
| Success | Transient text, cart reset | Same immediate reset plus View bill action |
| Process loss during save | Draft discarded | Resolve actual saved result before next attempt |

## Low-fidelity screen specification

Phone Sell:

```text
[Nutrice] Sell                 [Day open] [Lock]
[Search flavours_____________________][Filter]
[Ice cream ₹25] [Kulfi ₹10] [More categories ->]
[Photo  Name / ₹price / stock] [Photo ...]
[Tap to add; readable quantity adjustment ...]
...
[3 items · ₹75                   Review bill]
[Sell] [Bills] [Stock] [Day] [More]
```

Phone review:

```text
[Back] Current bill                    [Clear]
[Mango       2 × ₹25        − 2 +         ₹50]
[Butterscotch 1 × ₹25       − 1 +         ₹25]
[Total                                   ₹75]
[Cash] [GPay] [Split]
[Amount received] [Exact / useful cash presets]
[Change                                  ₹25]
[Save cash sale · ₹75]
```

Payment content must scroll/reflow when the keyboard or large text reduces height; the focused field and save action must remain reachable. Do not shrink money to make it fit. Back returns to the same draft.

Tablet: treat simultaneous catalog and bill as a primary workflow, using actual available window space after navigation. Show catalog and a roughly 360–400dp bill pane together when each remains usable; narrow portrait/split windows use the focused review flow with the same preserved draft. Validate tablet portrait and short landscape separately rather than merely stretching phone cards. Validate two-column phone cards at 360dp/390dp; fall back to a compact list when names, text scaling or width require it. Do not force columns at the expense of legibility.

## Visual direction and tokens

Choose a restrained Nutrice counter interface: warm light surfaces, purple structure, mango for the primary action/selection, and strong readable money. Keep the logo small on working screens; larger branding belongs on lock/setup surfaces.

| Decision | Proposed rule |
| --- | --- |
| Brand | Preserve current purple `#6B2A8F`, mango `#F6A821`, cream `#FFF9F2`, plum `#2A0E3D`, ink `#24122F`. |
| Typography | Existing system font with centralized Material roles: body 16sp, supporting text 14sp, labels 12–14sp, section title 20–24sp, total 28–32sp. These are starting specs, to be tested at large system fonts. |
| Readability | Remove 6/8sp shrink-to-fit fallbacks. Wrap/reflow meaningful content and scale the layout with user text settings. |
| Spacing | Consolidate around 4/8/12/16/24/32dp; choose 16dp phone content padding unless component needs justify otherwise. |
| Touch | At least 48dp interactive regions with non-overlapping bounds; 56dp main save/review target as a design starting point. |
| Shapes | 12dp cards/fields, 16dp sheets, pills for category/segmented choice only. |
| Surfaces | One quiet border or elevation treatment; remove repetitive photo rings and the permanent drip from task screens. |
| Product images | Consistent small existing photos; no new image pack needed. Products remain identifiable by text and price. |
| States | Neutral content, red for real errors/out-of-stock, amber for low stock, green for confirmed saved/completed events. |
| Motion | Keep existing reduced-motion support. Short state transitions and quantity feedback only; saving must never wait for animation. |
| Dark mode | Add/test a corresponding dark scheme using semantic surface/text roles; do not invert logo/photos or change financial state meaning. |

Palette contrast in sampled current text pairs already passes; the main identified readability issue is geometry/type size. Keep these colors unless actual whole-screen testing finds a failure. Compose minimum hit-area behavior and semantic defaults help but do not replace testing custom controls: [API defaults](https://developer.android.com/develop/ui/compose/accessibility/api-defaults), [semantics](https://developer.android.com/develop/ui/compose/accessibility/semantics).

## Supporting workflows

- **Stock:** search -> select product -> Receive stock / Correct count -> inline validation -> save -> remain on the same filtered list. If staff routinely record melted, damaged or spoiled items, add Record wastage with quantity and reason rather than hiding it inside count corrections.
- **Expenses:** visible transaction date + expected drawer cash -> amount/category/note -> saving -> close only on success. Historical month browsing must not silently imply a historical entry date. Row opens detail; delete is explicit and owner approved.
- **Day close:** opening cash + cash sales - cash expenses -> expected cash -> denomination count -> discrepancy -> confirm -> immutable summary + backup status. Keep draft counts on rotation/process recreation. Preserve the distinction between blank count and deliberate zero.
- **Reports/Overview:** consistent Sales, Gross profit/item margin, Profit before other expenses, Other expenses and Net profit definitions. Apply the same vocabulary in XLSX; retain paise calculations and cost-history rules.
- **Backup:** show latest successful backup time, storage location and Share latest; retain destructive restore confirmation, input verification and safety backup. Recovery outcome must match what happened. Do not claim cloud protection merely because a local file exists.

## Implementation slices and affected scope

| Slice | Files/callers that must be considered | Focused proof |
| --- | --- | --- |
| 1. Restore safety | `backup/BackupManager.kt`, `ui/settings/SettingsScreen.kt`, `backup/BackupManagerTest.kt` | Inject failure during DB/WAL/photo replacement; verify prior records remain recoverable and status accurately describes it. Existing invalid/success cases still pass. |
| 2. Checkout integrity | `ui/billing/BillingScreen.kt`, `BillingViewModel.kt`, `data/BillRepository.kt`, cart tests; entity/DAO/database/schema only if durable checkout identity needs them | Back preserves draft; delayed save rejects mutations/double save; failure preserves lines/payment; process-loss replay creates one bill. Include migration preservation if schema changes. |
| 3. Shared UI + Sell | `ui/theme/Theme.kt`, `ui/Common.kt`, `ui/AppShell.kt`, `ui/billing/BillingScreen.kt`; shared-component callers across all screens | 360dp/390dp phones, tablet portrait/landscape, keyboard, large font, dark theme, TalkBack; preserve role and stock feedback. |
| 4. Forms + close | `ui/stock/StockScreen.kt`, `ui/expenses/ExpensesScreen.kt`, `ui/dayclose/DayCloseScreen.kt`, menu dialogs in `ui/settings/SettingsScreen.kt` | Values remain after failed persistence; repeat submission blocked; count survives recreation; closed-day restrictions explained before entry. |
| 5. Labels + release | `ui/profile/ProfileScreen.kt`, `ui/reports/ReportsScreen.kt`, `export/MonthExport.kt`, affected domain labels, `app/build.gradle.kts` and manifest only as needed | Calculations unchanged while labels agree; exports verified; production signing/upgrade plan; tests/lint/release build and device acceptance. |

Paths in this table are beneath `app/src/main/java/com/nutrice/pos/` or corresponding `app/src/test/java/com/nutrice/pos/`, except build config. Existing menu fixtures/cost histories must retain totals. Do not add test fixtures for a visual token change; do add focused tests for new recovery logic. Preserve the user's current working-tree edits when implementing.

## Acceptance before calling the APK premium

- Cashier can complete Cash, GPay and Split sales, find the saved bill and begin the next sale without losing input or duplicating payment records.
- An unsaved draft survives Back/navigation/recreation according to the documented policy; interrupted save is reconciled by identity.
- Sale/stock/expense failures retain input and explain the next step; restore failure is recoverable and truthful.
- No clipped totals, tiny auto-shrunk labels, unreachable payment fields or overlapping touch regions at the tested widths and font settings.
- TalkBack identifies each important action/value, selected method and error; external keyboard focus reaches primary controls.
- Day count survives rotation; blank versus zero, discrepancy confirmation and closed-day restrictions still work.
- Signed upgrades preserve existing records; backup/restore and schema migration tests cover the relevant failure and upgrade paths.
- Measure release startup, menu scrolling, repeated item taps and memory on the actual counter device. Establish timing baselines before promising a speed improvement. Existing test success does not substitute for these checks.

The Android quality floor supports this verification approach: [Core app quality](https://developer.android.com/docs/quality-guidelines/core-app-quality).

## What is missing versus what is optional

**Evidence-backed gaps:** checkout recovery, form retention, closing-count persistence, consistent money vocabulary, deliberate compact layouts, system dark handling, runtime accessibility/device proof, production signing. Wastage is a conditional operational gap. Existing reports, split payments, cancellation, export and backup should be improved rather than rebuilt.

**Validate before adding:** receipt printer/shareable receipt, hold/resume multiple bills, product favorites, Tamil/bilingual copy, staff-level accountability, tax/GST invoice requirements, online payment confirmation and multi-device sync. These depend on the actual shop workflow; absence alone does not justify implementation.

**Skip for this redesign:** loyalty programs, AI features, elaborate charts, custom icon/font packs, cloud architecture and decorative onboarding animations. None addresses the observed core failures.

Start implementation with the complete [handoff prompt](04-handoff-prompt.md). This audit does not claim that the current rebuilt APK includes the proposed redesign.
