```text
/make-plan Redesign Nutrice POS cashier and operational interactions. The source-based Dieter Rams audit is 12/30, with a load-bearing honesty failure (#6), unclear financial language (#4), and recovery/layout gaps (#2/#8).

Verdict paragraph (quoted from 03-verdict.md):
> REDESIGN the cashier interaction and supporting form flows while preserving the native Compose/Room foundation: the source-based score is 12/30 and restore recovery has a load-bearing honesty failure.

Why redesign and not refine: the total is below 20 and the restore failure flow guarantees unchanged data after a potentially destructive replacement. Connected layout, copy and recovery problems justify redesigning interactions while retaining architecture.

Product and constraints:
- Repository D:/project/NUTRICE; Kotlin, Jetpack Compose Material 3, Room, Android API 26+.
- Primary user: Nutrice counter staff. Primary task: create an accurate bill, record verified Cash/GPay/Split payment once, and begin the next sale quickly. Owner handles stock, expenses, reporting, close and backup.
- Phones and tablets have EQUAL PRIORITY, explicitly confirmed by the user. Specify focused phone checkout and simultaneous catalog/cart for usable tablet widths; test portrait, short landscape and resizable windows separately.
- Preserve offline operation, historical records, paise arithmetic, cost history, role checks and audit trail. Reuse components/images/dependencies. Preserve existing AppShell.kt/BillingScreen.kt edits and design/ assets; they are user work.
- Fresh verification: 57 tests pass, lint 0 errors / 8 warnings, release assembles. These checks do not establish live accessibility, throughput, mid-restore recovery or production signing.

Preserve from current design:
- Nutrice palette/logo: purple #6B2A8F, mango #F6A821, cream #FFF9F2, plum #2A0E3D, ink #24122F. Source: app/src/main/java/com/nutrice/pos/ui/theme/Theme.kt:11-35.
- Transactional bill/line/stock save and audited cancellation: app/src/main/java/com/nutrice/pos/data/BillRepository.kt:27-75.
- Payment validation and change: app/src/main/java/com/nutrice/pos/domain/Billing.kt:21-33; app/src/main/java/com/nutrice/pos/ui/billing/BillingViewModel.kt:42-44.
- One-action owner approval keeping the staff session: app/src/main/java/com/nutrice/pos/ui/Access.kt:145-183.
- Blank-versus-zero closing safeguards, XLSX, backup verification, semantic quantity controls and reduced-motion handling.

Discard:
- Back as implicit Clear bill: app/src/main/java/com/nutrice/pos/ui/billing/BillingScreen.kt:198-202; harms #2/#8.
- Separate 56dp logo band +52dp title +30dp drip: app/src/main/java/com/nutrice/pos/ui/AppShell.kt:258-277; harms #5/#10.
- Shrink-to-fit6sp labels/8sp values and navigation: app/src/main/java/com/nutrice/pos/ui/Common.kt:122-124; ui/AppShell.kt:220; harms #3/#4.
- Form dismissal before persistence: app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:108-110,210; harms #8.

Top five moves from the audit (verbatim):
1. **Principles #6 and #8 — Make restore recoverable and truthful.** Replace the unsupported “nothing was changed” guarantee with a verified recovery outcome, retain the safety backup and prove rollback/recovery under replacement failure. Evidence: `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:601`; `app/src/main/java/com/nutrice/pos/backup/BackupManager.kt:175-185`; [E5](01-evidence.md#e5-honesty-operations-and-missing-workflows).
2. **Principles #2 and #8 — Make checkout preserve the cashier's work.** Back must preserve the draft; saving must freeze mutations; an interrupted save must resolve the committed bill before retry; supporting forms must retain input on failure. Evidence: `app/src/main/java/com/nutrice/pos/ui/billing/BillingScreen.kt:198-202`; `BillingViewModel.kt:50-54,79-119` in the same directory; `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:108-110,210`; [E2](01-evidence.md#e2-checkout-integrity-and-recovery), [E5](01-evidence.md#e5-honesty-operations-and-missing-workflows).
3. **Principles #3, #5 and #10 — Give products and totals the space.** Replace the 138dp branded phone header with one compact task bar, remove persistent drip/photo-ring decoration, keep meaningful text readable, and size catalog/cart from actual available width. Evidence: `app/src/main/java/com/nutrice/pos/ui/AppShell.kt:258-277`; `app/src/main/java/com/nutrice/pos/ui/Common.kt:122-124`; `app/src/main/java/com/nutrice/pos/ui/billing/BillingScreen.kt:198-199,263-267,434-436`; [E3](01-evidence.md#e3-space-typography-and-visual-system).
4. **Principles #4 and #6 — Name money and actions precisely.** Use Sell, Opening cash, Expected cash, Today’s sales and Closed day summary; distinguish item margin, profit before other expenses and net profit; make manual digital-payment verification explicit. Evidence: `app/src/main/java/com/nutrice/pos/ui/billing/BillingScreen.kt:519-532`; `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:246`; `app/src/main/java/com/nutrice/pos/domain/Reports.kt:32,49-50`; `app/src/main/java/com/nutrice/pos/export/MonthExport.kt:68`; [E5](01-evidence.md#e5-honesty-operations-and-missing-workflows).
5. **Principles #2 and #8 — Complete everyday operations and prove the device experience.** Preserve closing-count input across recreation, expose safe expense detail before deletion, validate the stock/wastage policy, and verify keyboard, large fonts, touch bounds, TalkBack, short landscape and release signing. Evidence: `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:272-274`; `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:183-219`; `app/src/main/java/com/nutrice/pos/ui/stock/StockScreen.kt:97`; `app/build.gradle.kts:23-29`; [E4](01-evidence.md#e4-accessibility-and-state-coverage), [E7](01-evidence.md#e7-native-weight-friction-and-verification).

Facts and proposed interactions, self-contained:
- Restore verifies and backs up first, then closes/deletes live DB/WAL/SHM and copies staged files. No rollback is present at BackupManager.kt:175-185. Prove recovery under DB/WAL/photo copy failures and report actual recovery state; editing the error string alone is insufficient.
- Charge captures a snapshot; success replaces current cart. Mutation setters lack saving guards. Enforce freeze in both ViewModel and UI. Process restoration currently drops saving=true; resolve committed versus unsaved using a stable checkout identity. Include entity/DAO/schema/migration only if required to prove one bill per attempt. Do not identify a sale by amount/time alone.
- UI rejects exhausted stock but repository/tests permit negatives. Decide the business policy before changing it; if strict, validate within save transaction and preserve draft with item-level recovery.
- Two 160dp tiles +12dp gap +24dp side padding require 380dp. Rail begins at 600dp, takes 88dp, while billing splits at 840dp remaining (~928dp overall). Size from usable window width; prefer reflow/readable compact rows over tiny text.
- Payment footer is not scrollable; verify split+keyboard+large fonts. Staff manually verifies GPay externally; saving does not initiate/confirm a bank payment. Keep GPay label unless broader UPI acceptance is confirmed.
- Daily/week profit excludes other expenses, month net includes them, item export Profit is margin. Align labels before changing arithmetic. Expected drawer cash is calculated, not counted.
- Stock currently offers Stock in/Count, not reasoned wastage. Validate spoilage workflow before adding it. Expenses from historical month browsing still save today; show the date. Ordinary expense row taps currently lead to delete confirmation; use detail then explicit authorized delete.
- Cash-count input uses remember and resets on rotation. Use saved state with appropriate restoration; preserve blank versus deliberate zero and closing discrepancy confirmation.
- Release uses debug signing. Plan production-key handling and existing-installation upgrades without blind uninstall/data loss.

Navigation and primary flow:
- Five stable destinations: Sell, Bills, Stock, Day, More. More contains Expenses, owner Overview, Reports, Menu/prices, PINs, Backup and Settings. Use same primary destinations in usable adaptive navigation rather than all 8 fixed rail entries.
- Unlock -> opening cash once if needed -> search/select -> persistent bill count/total -> review/payment -> frozen single save -> bill number/amount + View bill action -> next sale immediately.
- Back preserves draft; explicit Clear retains Undo. On failure retain lines/payment and form inputs. Tablet catalog/bill coexist when both fit; narrow windows share the focused review flow without losing drafts.
- Closing: expected cash -> preserved denomination count -> discrepancy confirmation -> closed summary + truthful backup status.

Redesign principles in priority order:
1. Honest #6 and thorough #8: consequential status matches committed/recovered data and failure retains useful work.
2. Useful #2 and understandable #4: one clear next action, explicit money/payment meaning, fast repeated sales.
3. Unobtrusive #5 and less design #10: compact chrome, quiet surfaces, products and totals dominate.

Starting token specification:
- Preserve brand palette. Existing system font with centralized Material roles: body 16sp, support 14sp, labels 12-14sp, titles 20-24sp, total 28-32sp as testable starting values. Remove 6/8sp fallbacks; honor text scaling by reflowing.
- Spacing 4/8/12/16/24/32dp; phone padding 16dp; cards/fields 12dp corners, sheets 16dp; pills only for choices. Touch regions>=48dp and nonoverlapping, main checkout ~56dp. Consistent small existing photos, no repeating rings/drips.
- Semantic dark scheme and existing reduced-motion behavior; status colors tied to actual state.

Deliverables for the implementation plan:
- Information architecture, full screen/state map, low-fi Sell/payment/close flows compared side-by-side with current behavior described above; equally specified phone/tablet layouts.
- Empty/loading/error/success/focus/disabled checklist for each changed task; keyboard, long-label, big-money and large-font behavior.
- Prioritized slices with target files/callers/tests/fixtures/config/export; schema changes only where recovery demands them. Start restore/checkout correctness, then shared UI + complete Sell flow, then forms/closing, labels/release.
- Focused tests for duplicate/mid-save edits, process-loss replay, Back persistence, replacement failure, form retention and closing recreation. Keep existing arithmetic/role/cancellation/migration coverage. Recheck XLSX labels/totals when changed.
- Real-device acceptance: 360dp/390dp phones, tablet portrait and short landscape, resizable windows, keyboard, large fonts, TalkBack, dark theme and reduced motion. Measure release startup/scroll/repeated-tap/memory before claiming improvements.
- Migration path: preserve existing records, roles/cost/financial rules; no destructive schema recreation. Explicit signing/upgrade plan and a brief rename explanation for staff. Retire old layout when both device workflows and regression/device checks pass; avoid permanent dual-design flags.

Non-goals unless validated separately: loyalty, AI, cloud sync, receipt hardware, GST modes, payment gateway, multiple held bills, custom font packs and new image assets.

Anti-patterns:
- Same crowded flow under new colors; decorative hero imagery reducing product throughput.
- Rewriting Room/repositories or adding generalized abstractions without need.
- Fixing only copy while restore/retry behavior remains unsafe.
- Dropping existing arithmetic, audit history, scoped owner authorization or current user edits.
- Calling a rebuilt APK premium/production-ready without workflow and real-device proof.
```

