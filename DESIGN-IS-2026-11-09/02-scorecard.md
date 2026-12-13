# Source-based design scorecard

**12/30. Verdict: REDESIGN the interaction layer.** This is a conservative design review of the inspected surfaces, not a usability study, security rating or Android certification. Existing data/domain strengths are outside this visual/interaction score. Scores use the design-is rubric; worst representative cases determine each score.

1. **Good design is innovative — 2/3**
   Evidence: cross-category search, stock-aware quantities and cash/change presets improve a conventional native POS pattern ([E1](01-evidence.md#e1-primary-task-and-structure), [E2](01-evidence.md#e2-checkout-integrity-and-recovery)).
   Justification: meaningful improvements to an established interaction are present; novelty versus five or more peer products was not evaluated, so 3 is unsupported.

2. **Good design makes a product useful — 2/3**
   Evidence: the full sale is supported, but width constraints, catalog-to-cart switching and Back recovery add work ([E1](01-evidence.md#e1-primary-task-and-structure), [E2](01-evidence.md#e2-checkout-integrity-and-recovery), [E3](01-evidence.md#e3-space-typography-and-visual-system)).
   Justification: staff can complete the core task, but it is not demonstrated to use the fewest necessary steps.

3. **Good design is aesthetic — 1/3**
   Evidence: coherent palette, but oversized chrome, multiple corner scales, heavy repeated decoration and extreme shrink-to-fit type undermine the system ([E3](01-evidence.md#e3-space-typography-and-visual-system)).
   Justification: the text-size compromise is a substantial violation, beyond two minor inconsistencies.

4. **Good design makes a product understandable — 1/3**
   Evidence: Charge records a manual payment; Profit changes meaning across surfaces; X/Z and EB require interpretation ([E2](01-evidence.md#e2-checkout-integrity-and-recovery), [E5](01-evidence.md#e5-honesty-operations-and-missing-workflows)).
   Justification: multiple meaningful controls/measures require explanation; first-time comprehension was not tested.

5. **Good design is unobtrusive — 1/3**
   Evidence: at least 210dp of routine phone chrome before catalog tools, plus repeated borders and photo rings ([E3](01-evidence.md#e3-space-typography-and-visual-system)).
   Justification: branding and decoration compete with products and payment information, though they do not eliminate the task.

6. **Good design is honest — 0/3**
   Evidence: “Restore failed, nothing was changed” can be shown after deleting the live database; expected cash is also described as actual drawer contents ([E5](01-evidence.md#e5-honesty-operations-and-missing-workflows)).
   Justification: a consequential safety guarantee does not match the operation. This is a misleading recovery flow regardless of intent, and is a load-bearing failure under the rubric.

7. **Good design is long-lasting — 2/3**
   Evidence: standard Material controls and stable brand colors are present, with the large persistent drip as one strong decorative marker ([E3](01-evidence.md#e3-space-typography-and-visual-system)).
   Justification: the foundation is durable, but this visual treatment prevents the highest score; longevity is a design judgment rather than a measured fact.

8. **Good design is thorough down to the last detail — 2/3**
   Evidence: all six state categories have implementations/default support, but initial loading is blank and supporting form error recovery is rough ([E4](01-evidence.md#e4-accessibility-and-state-coverage), [E5](01-evidence.md#e5-honesty-operations-and-missing-workflows)).
   Justification: the key visibly unfinished state is loading; other categories exist but need task-level refinements. Runtime accessibility quality remains unverified, so 3 is unsupported.

9. **Good design is environmentally friendly — 0/3**
   Evidence: the theme ignores system dark preference ([E7](01-evidence.md#e7-native-weight-friction-and-verification)); source includes reduced-motion handling and no identified continuous primary-view idle loop.
   Justification: the skill's explicit “dark mode ignored” zero anchor applies. Web JavaScript-size thresholds are inapplicable to this native app; this score does not claim measured battery or startup failure.

10. **Good design is as little design as possible — 1/3**
    Evidence: separate logo band, drip, repeated photo rings and duplicate tile add controls can be simplified while retaining the sale task ([E1](01-evidence.md#e1-primary-task-and-structure), [E3](01-evidence.md#e3-space-typography-and-visual-system)).
    Justification: at least three recurring removable treatments compete with the essential task, while important content remains available.

Total: `2 + 2 + 1 + 1 + 1 + 0 + 2 + 2 + 0 + 1 = 12`.
