# Nutrice POS design audit scope

Date: 2026-11-09

## Request and deliverable

Analyze the existing Android app, use specialist subagents, identify UI/UX and workflow gaps, and recommend a focused path to a premium cashier and owner experience. Deliver an evidence-based audit, proposed workflows, priorities, and a self-contained implementation handoff. This pass produces analysis artifacts; application source changes and APK production are outside this audit.

## Product and primary users

- Repository: `D:/project/NUTRICE`, native Android app `com.nutrice.pos`.
- Primary user (inferred): a Nutrice counter staff member selling drinks/desserts quickly while keeping cash and stock accurate.
- Secondary user (inferred): the owner reviewing sales, inventory, expenses, backups, and daily reconciliation.
- Primary task: create an accurate bill, take cash/digital/split payment, save it once, and start the next sale.
- Adjacent tasks: unlock/open the business day; find/cancel a bill; record stock receipts, waste, and expenses; reconcile and close the day; back up and restore records.
- Device priority: **phones and tablets equally**, confirmed by the user during the audit. Give both equal acceptance coverage, including portrait, landscape and resizable windows.

## Evidence and constraints

- Read current working-tree source, including existing uncommitted changes in `AppShell.kt` and `BillingScreen.kt`.
- Examine checked-in screenshots and `design/` concepts; treat them as historical/reference images until matched against current source. Do not claim they prove current runtime behavior.
- Stack: Kotlin, Jetpack Compose Material 3, Room; Android API 26 minimum.
- Preserve offline operation, current persisted records, bill/payment integrity, role boundaries, and brand identity.
- Prefer existing components and dependencies. Recommend structural changes only where user tasks justify them.
- Evaluate accessibility, errors/empty states, performance evidence, and APK readiness. Web-specific metrics such as JS bytes and ARIA landmarks are not applicable; report native equivalents and mark unmeasured values explicitly.
- No `.codegraph/` directory exists; use direct source inspection without indexing.
- Existing screenshots/redesign files are user work and must not be overwritten.
- No competitor references supplied. External recommendations will be checked against official Android guidance; no peer-product novelty claims without evidence.

## Audit surfaces

App shell/navigation, lock and owner access, shared components/theme/motion, billing/cart/payment, bills/history, stock, expenses, reports, day close, profile/settings, backup/export/restore, relevant tests/build configuration.

## Method

Specialist subagents gather structural/workflow, visual/accessibility, copy/honesty, and weight/friction evidence. The primary agent verifies key findings, synthesizes Dieter Rams principle scores with citations, selects one verdict, and writes the implementation handoff. Facts, inference, historical screenshot observations, and untested behavior remain distinct.
