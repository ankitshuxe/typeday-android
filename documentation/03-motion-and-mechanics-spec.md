# 03 — Motion & Mechanical Physics Spec

## 1. Capsule Horizontal Tracking (Carriage)
- **Target Position**: `horizontalPadding + cursorCol * charAdvance`, clamped within `[horizontalPadding, width - horizontalPadding]`.
- **Spring Spec**: `spring(dampingRatio = 0.78f, stiffness = 460f)`.
  - Produces crisp key-by-key stepping while giving a satisfying damped zip-and-settle when returning to column 0 on Enter.

## 2. TypeDay Vertical Paper Scroll
- **Active Baseline**: Fixed at `railY - 34.dp` so the user's eyes stay anchored right above the striker hammer.
- **Line Advance**: On Enter or automatic word wrap, `cursorLine` increments and all lines translate upward smoothly using `spring(dampingRatio = 0.85f, stiffness = 320f)`.

## 3. T-Shaped Striker Hammer Kinematics
Triggered on every character insertion (`strikeTrigger` increment):
1. **Snap Up**: `hammerAnim.animateTo(1f, tween(22ms))` — extends stem by `+14.dp` upward toward the active baseline.
2. **Spring Return**: `hammerAnim.animateTo(0f, spring(stiffness = Spring.StiffnessHigh))` — rebounds cleanly into the capsule slot.
- Total perceived strike cycle: ~50–65ms, fast enough to keep up with rapid thumb typing.

## 4. Margin Bell & Word Wrap State Machine
- `maxCols` is computed dynamically from `(canvasWidth - 56.dp) / charAdvance` (clamped `18..42`).
- **Warning Zone (`cursorCol >= maxCols - 5`)**:
  - Fires `playMarginBell()` once per line (`bellRungForCurrentLine = true`).
  - Illuminates the **Amber LED** on the capsule.
- **Margin Limit (`cursorCol >= maxCols - 1`)**:
  - Illuminates the **Red LED**.
  - Next word exceeding `maxCols` wraps cleanly at the last space boundary (or hard-wraps if a single word exceeds `maxCols / 3`).
- **Reset**: Pressing Enter or backspacing below `maxCols - 6` resets `bellRungForCurrentLine = false`.

## 5. Night Mode Volumetric Spotlight Geometry
- **Origin**: `(animatedCapsuleX, railY - 12.dp)` — moves dynamically with the capsule!
- **Cone Calculation**:
  - `beamHeight = canvasHeight * (0.38f + lampReach * 0.45f)`
  - `halfAngleRad = (28° + lampSpread * 52°) * PI / 180`
  - `halfTopWidth = tan(halfAngleRad) * beamHeight`
- **Character Illumination**: Each character's alpha is modulated by its distance from the capsule light origin (`falloff = 1 - dist / (width * 0.85)`), so text directly above the capsule glows brightest while outer edges fall off into warm shadow.
