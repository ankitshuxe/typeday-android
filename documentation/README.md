# TypeDay — Design Engineering Documentation

Welcome to the design & engineering specification for **TypeDay**, a minimal daily journaling app for Android centered around a mechanically authentic typewriter.

## Document Index

| Document | Purpose |
| :--- | :--- |
| [01-product-prd.md](./01-product-prd.md) | Product vision, 100% offline daily script lifecycle, midnight local folder archiving, end-of-month compilation, and non-goals. |
| [02-design-system-and-tokens.md](./02-design-system-and-tokens.md) | Color tokens (Day & Night), paper grain, Image-3 ink-bleed & uncertainty math, capsule/rail dimensions, and LED states. |
| [03-motion-and-mechanics-spec.md](./03-motion-and-mechanics-spec.md) | Spring physics, T-hammer strike timing, typeday scroll, margin bell & wrap state machine, and volumetric spotlight geometry. |
| [04-audio-and-haptics-spec.md](./04-audio-and-haptics-spec.md) | `SoundPool` low-latency engine, mechanical WAV synthesis/sample specs, pitch/gain randomization, and `VibrationEffect` mapping. |
| [05-architecture-and-data-flow.md](./05-architecture-and-data-flow.md) | Room schema, same-day persistence, 12:00 midnight rollover to `Documents/TypeDay/`, and automatic end-of-month compilation. |
| [06-user-flows-and-screens.md](./06-user-flows-and-screens.md) | Zero-ceremony launch flow, 3-surface navigation map, keyboard IME bridge, and offline/rollover edge cases. |

## Core Design Principle
**Nothing superfluous.** Every pixel outside the paper, rail, and print-head capsule should disappear so the user feels like they are sitting at a quiet desk with a single sheet of cotton paper.
