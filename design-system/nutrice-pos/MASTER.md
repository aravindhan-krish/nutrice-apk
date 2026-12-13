# Nutrice POS interface

## Product and evidence

An offline Android counter app for staff selling ice cream and kulfi, with owner controls for reporting, products and backups. Phones and tablets have equal priority, as recorded in the existing November 9 audit.

This iteration uses current source, existing audit findings and historical image references. No interviews or customer usability sessions have been conducted. Source findings are not measured usability results.

UI/UX Pro Max searches returned web landing-page patterns for this native POS. Those patterns and replacement palettes were rejected. The fallback is the existing Nutrice brand, native Material behavior and the skill's accessibility, touch and performance guidance. No fonts, frameworks or dependencies are added.

## Visual decisions

- Preserve plum, purple and mango. Use a quiet warm background, semantic surfaces and explicit error/success labels in both themes.
- Use plum task headers, light/dark adaptive navigation surfaces and a distinct selected icon indicator.
- Keep five primary destinations: Sell, Bills, Stock, Day and More. Secondary tasks explain their purpose and identify owner access before selection.
- Use the platform font, tabular figures for body amounts, shared Material shapes and 4/8/12/16/24dp spacing.
- Keep all interactive targets at least 48dp. Let labels wrap and sections scroll instead of shrinking text.
- Product controls occupy a stable row. Adding a piece must not move the next tap target; removing the last available piece must remain possible.
- Normal text requires 4.5:1 contrast. Meaningful control outlines require 3:1. Decorative dividers may remain subtle.

## Task flows

1. Unlock, open the business day, find a flavour, adjust quantities, review the bill, verify external digital payment if needed, then save once.
2. A failed or unresolved save keeps the existing checkout identity. Checking that attempt remains available even after the verification checkbox resets.
3. Payment verification resets when bill lines, payment method or the digital portion change.
4. Stock search covers every product group. Low and out-of-stock filters combine with search; clearing filters gives a recovery path. Receiving stock and corrections keep existing authorization and validation.
5. Back preserves the draft. Financial records, migration behavior and backups retain their current boundaries.

## UX principles applied

- Fitts: 48dp targets and a prominent review/save action.
- Similarity: shared forms, surfaces, type roles and selection treatments.
- Proximity/common region: payment inputs, verification and their status remain grouped.
- Hick/choice overload: stable primary navigation and grouped stock options.
- Mental model: staff-facing tasks are Sell, Bills, Stock and Day; owner tools carry an access label.
- Visibility/error recovery: loading feedback, retained input, clear filters and a resolvable payment retry.
- Flow: stable product controls, preserved draft and immediate preparation for the next customer.

## Follow-up user research

Recruit five counter staff and one owner for individual 20-minute moderated sessions. Use representative test stock and fictional sales, never live customer records.

Tasks: open with zero cash, find a product in another price group, add/remove the last piece, record a split payment, recover from a failed save, receive low stock, find a bill and reconcile the day. Include phone and tablet users; include a session with large text and a screen-reader user if available.

Record task completion, wrong destination selections, corrective taps, lost input, stock mistakes and uncertainty about whether payment was collected or only recorded. Ask what the participant expected before explaining a control. Prioritize observed failures by severity and frequency; do not claim improvement percentages without a baseline.

## Verification

Automated checks cover financial behavior, migration/backup regressions, payment submission states, stock filtering and light/dark semantic contrast. Runtime checks should cover small phone, landscape, tablet, keyboard visibility, 200% text and reduced motion. A passing build does not establish TalkBack, Switch Access, real-device frame performance, localization or production signing readiness.
