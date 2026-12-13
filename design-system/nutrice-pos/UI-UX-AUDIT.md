# Nutrice UI/UX review

Date: 2026-11-13. Scope: the current working tree, including earlier user changes, the UI improvements in this session, automated checks and explicitly recorded emulator observations. This is a product review, not an accessibility or ISO certification.

## Important gaps and fixes

| Priority | Finding | Action or remaining work |
| --- | --- | --- |
| Fixed | Product controls appeared only after selection, moving the next tap target. A sold-out parent could also disable access to removal. | Stable quantity row; the add region and quantity buttons have independent enabled states. |
| Fixed | A digital-payment retry could be blocked by a reset verification checkbox. | A frozen checkout identity can be checked again; a new digital sale still requires verification. |
| Fixed | Payment verification depended only on total, so different bill lines with the same total could retain confirmation. | Verification now resets on bill-line changes, payment method or digital amount. |
| Fixed | Cancelling a bill dismissed the reason before the write succeeded. | Keep the dialog and reason until success, show an inline failure, disable repeated confirmation. Two ViewModel regression tests cover failure/retry and duplicate confirmation. |
| Fixed | Bill search/filter changes restarted day and line database observations. | Observe distinct day and selected bill IDs; text filtering remains in memory. |
| Fixed | Stock had no search or low/out filter; fixed header content competed with the list at large text sizes. | Search across categories, combine stock filters, clear filters and scroll the whole stock screen. |
| Fixed | Some action buttons used fixed heights; bill details reserved fixed header/footer space. | Growing minimum action heights and one virtualized bill-detail scroll surface. |
| Fixed | Switching between phone and rail layouts recreated screen composition paths, losing checkout position and payment confirmation. | One shared screen call site, hoisted confirmation state and a retained review preference. The emulator smoke test checks both directions of resizing. |
| Fixed | Search/category chrome could crowd products and the review action in a short window at 200% text. | Search, categories and products share one virtualized grid; the review action reserves its own space. Product reachability and target bounds are asserted in landscape. |
| Fixed | Bill-detail surfaces and some amount labels used light-only colors. | Semantic surfaces, error colors and adaptive primary text. Semantic light/dark contrast has automated coverage. |
| Fixed | Unspecified text colors inherited black even in dark mode, and selected controls used low-contrast brand fills. | A root Material surface supplies the correct default text color; selection fills, labels and borders use adaptive primary/on-primary colors. |
| Fixed | Selection, shapes and secondary destinations lacked a coherent shared treatment. | Semantic Material colors/shapes, adaptive navigation, descriptive task cards and explicit owner-access labels. |
| Remaining | Nearly all interface copy is hardcoded in Kotlin; `strings.xml` contains only the app name. | Extract strings before adding a chosen language; then test pseudolocales, long dates/numbers and RTL. No translation coverage is claimed. |
| Remaining | No representative cashier/owner study or task-time baseline. | Run the short research protocol in MASTER.md; measure mistakes, completion and uncertainty before claiming efficiency gains. |
| Remaining | Full TalkBack, Switch Access, hardware keyboard and predictive-back journeys are unverified. | Verify complete tasks, not just individual semantic labels. |
| Remaining | Actual-device startup, frame timing and rapid-input performance are unmeasured. | Profile an optimized build on the counter devices with representative stock and sales. Emulator timing is not a device benchmark. |
| Release | Release signing still uses the existing debug key. | Decide the production signing and data-preserving upgrade path before store distribution. No signing change was made. |

## Android checklist

| Area | Evidence and acceptance status |
| --- | --- |
| Touch | Custom quantity buttons and choice controls have 48dp minimums; navigation and primary actions are larger. A complete screen-reader and touch-bound audit remains open. |
| Contrast | Unit tests measure 4.5:1 for core light/dark text pairs and 3:1 for native control outlines. Decorative dividers are intentionally quieter. This does not certify every chart, image or composed state. |
| Text scaling | Text uses sp. Important action heights now grow; stock and bill details can scroll as a whole. Runtime screenshots are listed in VERIFICATION.md. |
| TalkBack/focus | Icon controls carry names, choices expose selected/checked states, shared headers expose headings. Quantity labels avoid duplicate text announcements. Full assistive-technology journeys remain open. |
| Gestures/motion | Existing motion tokens and the Android animator-scale observer are retained. Core tasks have visible buttons; no essential drag-only action was introduced. |
| Navigation | Five stable phone destinations, a width-adaptive rail, explicit Back routes, preserved cart and owner gates. Predictive-back gesture behavior still needs device validation. |
| Insets/adaptation | Available layout width drives adaptation; shell handles IME/navigation insets, task headers handle status bars, lock handles system bars. Recorded viewport coverage is in VERIFICATION.md. |
| Consistency | Shared Material typography/shapes, semantic colors, 4/8dp spacing rhythm, common numeric fields and task descriptions. Remaining legacy screens should be tested with real long data. |
| Forms/errors | Stock, expenses, menu and cancellation retain input through failure. Checkout uses a persisted identity and recovery lookup. No financial validation was removed. |
| Loading/empty/offline | Loading text, save feedback, searchable stock empty states and a direct add-stock action. Core Room operations stay offline; no network dependency was added. |
| Permissions | The manifest declares no runtime permissions. Keep system document pickers and existing storage boundaries; future protected features should request access only when invoked. |
| Localization | Partial: RTL is declared, but English copy is mostly outside resources. Pseudolocale and translated task testing remain open. |

## All 30 UX principles mapped to this app

These are specific design decisions or research questions. They do not require adding thirty features.

| # | Principle | Nutrice application |
| --- | --- | --- |
| 1 | Aesthetic-Usability Effect | Consistent task headers, quiet cards and readable money; validate task success separately from appearance. |
| 2 | Choice Overload | Price/product groups and five primary destinations organize the catalog and tools. |
| 3 | Chunking | Separate product lines, payment choice, cash details and external-payment verification. |
| 4 | Cognitive Bias | External-payment verification starts unchecked; saving explicitly records payment rather than claiming to collect it. Test whether the cash default fits staff practice. |
| 5 | Cognitive Load | Focused phone checkout; catalog and bill share wider windows when usable. |
| 6 | Doherty Threshold | Immediate native pressed feedback and explicit save states. Actual input latency remains unmeasured. |
| 7 | Fitts's Law | Stable 48dp quantity controls and a prominent review/save target. |
| 8 | Flow | Keep the draft, selected category and relevant context through navigation and interruptions. |
| 9 | Goal-Gradient Effect | Review and save identify the next task. No artificial progress meter is added to a short sale. |
| 10 | Hick's Law | Cash, GPay and Split have distinct names; receiving, correcting and wastage are separate stock actions. |
| 11 | Jakob's Law | Retain Android Back, native dialogs, text fields, selection roles and standard permission-free document pickers. |
| 12 | Common Region | Group payment inputs and verification; contain each stock/product and tool in its own surface. |
| 13 | Proximity | Show cancellation and form failures beside the input they affect. |
| 14 | Prägnanz | A clear task title, bounded sections and one emphasized primary action. |
| 15 | Similarity | Reuse typography, shapes, semantic colors, numeric fields and selection patterns. |
| 16 | Uniform Connectedness | Keep selected product quantities within the product card and connect payment details within one section. A wizard connector is unnecessary here. |
| 17 | Mental Model | Sell, Bills, Stock and Day match counter tasks; More identifies owner tools before opening them. |
| 18 | Miller's Law | Keep totals and payment breakdowns visible rather than asking staff to remember values. No fixed menu count is inferred from memory research. |
| 19 | Occam's Razor | Retain the native stack, repositories, offline data and existing components; add no new dependency. |
| 20 | Paradox of the Active User | Explain opening cash and empty stock at the point of use; avoid a blocking tutorial. |
| 21 | Pareto Principle | Prioritize selling and stock provisionally; confirm their actual importance through the proposed user study. |
| 22 | Parkinson's Law | Use cash presets, automatic totals and stock search to reduce routine entry. Do not auto-fill a physical count that staff have not made. |
| 23 | Peak-End Rule | Saved-sale feedback includes bill number, amount and View bill; failure keeps a specific recovery path. |
| 24 | Postel's Law | Trim search/entered names and normalize numeric text while preserving repository validation for stock and money. |
| 25 | Selective Attention | Mango marks the primary sale action; supporting content is quieter and errors remain explicit. |
| 26 | Serial Position Effect | Sell stays first; More stays last. Test discoverability rather than rearranging destinations frequently. |
| 27 | Tesler's Law | Calculate split cash, change, available stock and reconciliation totals in the app. |
| 28 | Von Restorff Effect | Distinguish the primary action and financial warnings without making every card an accent. |
| 29 | Working Memory | Carry bill lines, cash input and cancellation reason forward; show related totals beside decisions. |
| 30 | Zeigarnik Effect | Preserve unfinished cart/count drafts and allow unresolved checkout attempts to resume safely. |

## Nielsen journey review

| Heuristic | Current behavior and remaining validation |
| --- | --- |
| System status | Saving states, inline failures, saved bill information and stock status; verify announcements with TalkBack. |
| User language | Sell, opening cash, expected drawer cash and record-payment wording; validate local cashier terminology. |
| User control | Back, Cancel, Keep bill and Undo clear; destructive operations retain owner approval/confirmation. |
| Consistency | Shared native fields, selection styles, money formatting and semantic colors. |
| Error prevention | Positive quantities, available-stock checks, closed-day locks, duplicate-save identity and guarded cancellation. |
| Recognition | Visible product names/photos/prices, stock filters, cash presets and contextual tool descriptions. |
| Efficiency | Search, grouped categories, stable quantity controls, retained screens and distinct database subscriptions. No measured speed-up is claimed. |
| Focus | Compact task chrome and a distinct next action; large-text/short-window testing remains important. |
| Recovery | Preserve input, retry the same checkout, clear filters and keep failed cancellation reasons. |
| Contextual help | Opening-cash guidance, external-payment verification and owner-access descriptions; validate gaps with real users. |

## References

The mapping above is this project's application of the user's checklist, not a verbatim reproduction of source guidance. Android native accessibility uses the appropriate platform units and semantics.

- [Android accessibility defaults](https://developer.android.com/develop/ui/compose/accessibility/api-defaults)
- [Android navigation bars](https://developer.android.com/develop/ui/compose/components/navigation-bar)
- [Android large-font scaling](https://developer.android.com/about/versions/14/features#non-linear-font-scaling)
- [Compose performance practices](https://developer.android.com/develop/ui/compose/performance/bestpractices)
- [Laws of UX](https://lawsofux.com/)
- [Nielsen's heuristics](https://www.nngroup.com/articles/ten-usability-heuristics/)
- [WCAG2ICT guidance](https://www.w3.org/TR/wcag2ict/)
