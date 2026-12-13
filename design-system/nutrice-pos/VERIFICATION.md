# UI verification

Date: 2026-11-13. Results apply to the final working-tree implementation. Existing user edits were retained. No production phone data was modified.

## Build and regression checks

Using Android Studio's bundled JBR:

```powershell
$env:JAVA_HOME = 'C:/Program Files/Android/Android Studio/jbr'
.\gradlew.bat :app:assemble :app:check --offline --console=plain
```

Result: **BUILD SUCCESSFUL**, 2m 35s, 102 actionable tasks. Both debug and optimized release APKs assembled.

- **75 tests, 17 suites, zero failures, errors or skipped tests.**
- **Android lint: zero errors, seven warnings.** The remaining warnings are not suppressed by a new baseline.
- New coverage: digital-payment submission/retry states; stock search and threshold filtering; light/dark semantic contrast; cancellation failure/retry and duplicate confirmation.
- Existing billing, cart recovery, stock, expense, migration, reporting, export, PIN and backup tests still pass.
- Headroom's structural diff was run on the bill ViewModel. Runtime proxy/startup hooks and model routing were not reconfigured.

Artifacts:

- `app/build/outputs/apk/debug/app-debug.apk` — 14,118,966 bytes.
- `app/build/outputs/apk/release/app-release.apk` — 2,793,861 bytes.

The release APK retains the repository's existing debug signing configuration. This artifact is not evidence of store-release readiness.

## Emulator setup and observations

An existing Pixel_10a AVD was started headlessly with separate userdata under `build/ui-review`, 1536MB memory, and emulator serial `emulator-5554`. The connected physical phone was not used. Viewports were simulated on this one emulator at density 320; this is not separate phone/tablet hardware certification.

| Check | Result / evidence |
| --- | --- |
| 375 × 812dp phone, standard text | Opening cash, catalog, Stock and More inspected. See `phone-open.png`, `phone-sell.png`, `phone-stock.png`, `phone-more.png`. These earlier captures precede the final strengthened selection colors. |
| Opening cash and IME | Entered an intentional zero and opened the day from the keyboard-adjusted form. The follow-up UI hierarchy showed the field and enabled action above the keyboard. |
| Stock receipt | Received one fictional Black Currant piece; the dialog closed after success and the stock row updated. See `stock-saved.xml`. |
| Last available piece | Asserted Add becomes disabled while Remove stays enabled, and the quantity exposes one contextual announcement. See `last-piece.xml`. |
| 1280 × 800dp tablet-sized window, dark | Simultaneous catalog/bill layout inspected; readable default text and strong selected states. Final screenshot: `tablet-final.png`. |
| New digital-payment confirmation | Asserted save is disabled before verification and enabled after verification. See `digital-before-verification.xml`, `digital-verified.xml`. |
| 375 × 812dp, 200% text, dark | Asserted checkout, payment method and verification survive a tablet-to-phone resize. Save text wraps instead of clipping. See `phone-final-large.png`. |
| 812 × 375dp landscape, 200% text, dark | Asserted checkout survives resize and its enabled save control remains within the viewport and at least 48dp high. See `landscape-final-large.png`. |
| Short-window catalog | Returned to the catalog, asserted a fully available review target, scrolled to products, then reopened checkout with payment verification intact. See `landscape-catalog.png`, `checkout-resumed.xml`. |
| Reduced motion | Emulator animator duration scale was set to zero, exercising the existing app observer and snap transitions during the resize tests. This is not a full review of all system/dialog animations. |
| Sale completion | Saved one fictional GPay sale; asserted saved-bill feedback, cleared draft and next-sale readiness, then opened the saved bill with View bill. The saved item line was present. See `sale-saved.xml`, `view-saved.xml`. No external payment was collected or sent. |

Screenshots and fresh UI hierarchies are under `build/ui-review/` (an ignored build directory). The assert-based resize smoke test is `build/ui-review/checkout-smoke.ps1`; it expects this isolated fixture and is not a general-purpose device automation script.

The initial short-landscape test exposed a clipped review action and lost checkout position. Those issues were fixed and the final smoke assertions above passed. An occasional accessibility-dump startup failure was retried only with a fresh successful dump; no AndroidRuntime crash was recorded in the checked emulator log.

## Not established by these checks

- Full TalkBack, Switch Access, physical-keyboard and predictive-back gesture journeys.
- All screens, every long-data case, split-screen combinations or every supported Android version at 200% text.
- Translations, pseudolocales and RTL task completion. Most copy is still outside Android string resources.
- Real-device frame performance, thermal behavior, cold-start benchmarks or measured cashier efficiency.
- Representative user-study results, formal WCAG conformance or ISO certification.
- Production signing, Play publication or deployment to the connected phone.

The proposed user-study tasks and design rules are in `MASTER.md`; the prioritized gaps and complete 30-law/10-heuristic mapping are in `UI-UX-AUDIT.md`.
