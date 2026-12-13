# Verdict

**REDESIGN the cashier interaction and supporting form flows while preserving the native Compose/Room foundation: the source-based score is 12/30 and restore recovery has a load-bearing honesty failure.**

The redesign is justified by connected workflow failures, not by one unattractive screen. It does not require rewriting the database, adding a web layer, buying a UI kit or replacing the application architecture. The existing brand, transactionality, money arithmetic, role checks and audit trail are worth keeping.

## Five priority moves

1. **Principles #6 and #8 — Make restore recoverable and truthful.** Replace the unsupported “nothing was changed” guarantee with a verified recovery outcome, retain the safety backup and prove rollback/recovery under replacement failure. Evidence: `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:601`; `app/src/main/java/com/nutrice/pos/backup/BackupManager.kt:175-185`; [E5](01-evidence.md#e5-honesty-operations-and-missing-workflows).
2. **Principles #2 and #8 — Make checkout preserve the cashier's work.** Back must preserve the draft; saving must freeze mutations; an interrupted save must resolve the committed bill before retry; supporting forms must retain input on failure. Evidence: `app/src/main/java/com/nutrice/pos/ui/billing/BillingScreen.kt:198-202`; `BillingViewModel.kt:50-54,79-119` in the same directory; `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:108-110,210`; [E2](01-evidence.md#e2-checkout-integrity-and-recovery), [E5](01-evidence.md#e5-honesty-operations-and-missing-workflows).
3. **Principles #3, #5 and #10 — Give products and totals the space.** Replace the 138dp branded phone header with one compact task bar, remove persistent drip/photo-ring decoration, keep meaningful text readable, and size catalog/cart from actual available width. Evidence: `app/src/main/java/com/nutrice/pos/ui/AppShell.kt:258-277`; `app/src/main/java/com/nutrice/pos/ui/Common.kt:122-124`; `app/src/main/java/com/nutrice/pos/ui/billing/BillingScreen.kt:198-199,263-267,434-436`; [E3](01-evidence.md#e3-space-typography-and-visual-system).
4. **Principles #4 and #6 — Name money and actions precisely.** Use Sell, Opening cash, Expected cash, Today’s sales and Closed day summary; distinguish item margin, profit before other expenses and net profit; make manual digital-payment verification explicit. Evidence: `app/src/main/java/com/nutrice/pos/ui/billing/BillingScreen.kt:519-532`; `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:246`; `app/src/main/java/com/nutrice/pos/domain/Reports.kt:32,49-50`; `app/src/main/java/com/nutrice/pos/export/MonthExport.kt:68`; [E5](01-evidence.md#e5-honesty-operations-and-missing-workflows).
5. **Principles #2 and #8 — Complete everyday operations and prove the device experience.** Preserve closing-count input across recreation, expose safe expense detail before deletion, validate the stock/wastage policy, and verify keyboard, large fonts, touch bounds, TalkBack, short landscape and release signing. Evidence: `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:272-274`; `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:183-219`; `app/src/main/java/com/nutrice/pos/ui/stock/StockScreen.kt:97`; `app/build.gradle.kts:23-29`; [E4](01-evidence.md#e4-accessibility-and-state-coverage), [E7](01-evidence.md#e7-native-weight-friction-and-verification).

## Preserve

- Nutrice palette/logo: `app/src/main/java/com/nutrice/pos/ui/theme/Theme.kt:11-35`.
- Transactional saves/cancellations and retained audit trail: `app/src/main/java/com/nutrice/pos/data/BillRepository.kt:27-75`.
- Payment arithmetic, insufficient-cash checks and change handling: `app/src/main/java/com/nutrice/pos/domain/Billing.kt:21-33`; `app/src/main/java/com/nutrice/pos/ui/billing/BillingViewModel.kt:42-44`.
- Scoped owner approval: `app/src/main/java/com/nutrice/pos/ui/Access.kt:145-183`.
- Reconciliation, exports, backup validation and existing semantic controls: [E4](01-evidence.md#e4-accessibility-and-state-coverage), [E6](01-evidence.md#e6-existing-quality-to-preserve).

## Discard

- Back as an implicit Clear bill action — unexpected draft loss risk (#2/#8), `BillingScreen.kt:198-202`.
- Routine work screens dominated by a separate logo band and drip — consumes task space (#5/#10), `AppShell.kt:258-277`.
- Tiny shrink-to-fit money/navigation labels — sacrifices legibility (#3/#4), `Common.kt:122-124`; `AppShell.kt:220`.
- Immediate form dismissal before persistence — blocks recoverable errors (#8), `ExpensesScreen.kt:108-110,210`.

## Implementation order

Finish recovery and money-label corrections first. Then implement the shared visual system and one complete Sell-to-saved-bill flow, using it as the pattern for stock, expenses and closing. Gate each slice on its specific regression checks. Add conditional business features only after observing the need. The concrete screen/workflow plan is in [05-premium-plan.md](05-premium-plan.md).
