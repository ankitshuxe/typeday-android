# 02 — Design System & Visual Tokens

## 1. Color Tokens

### Desk Backdrop (Outer Frame)
- `desk.background`: `#121212` (matte dark desk framing the rounded paper sheet)
- `chrome.icon.muted`: `#A8A39A`
- `chrome.counter.text`: `#8C877E`

### Day Mode (Warm Ivory Paper)
- `paper.day.surface`: `#F5F1E8`
- `paper.day.fleck`: `#185C5244` (subtle organic cotton-fiber grain)
- `ink.day.primary`: `#1F1D1A`
- `ink.day.ghostPrompt`: `#554A443C` (`"Begin here."`)
- `archive.day.divider`: `#E2DDD1`
- `archive.day.meta`: `#7D766A`

### Night Mode (Desk Lamp)
- `paper.night.surface`: `#1A1A19`
- `paper.night.fleck`: `#14FFFFFF`
- `ink.night.primary`: `#EBE5D8`
- `ink.night.ghostPrompt`: `#66EAE4D7`
- `lamp.beam.core`: `#FFE4B5` (warm tungsten-amber spotlight)

## 2. Typography & Image-3 Ink Physics
- **Font Family**: Monospace typewriter slab (bundled `Special Elite` or `Typeface.MONOSPACE` fallback).
- **Editor Size**: `18.sp`, line height `29.dp`, horizontal paper margin `28.dp`.
- **Deterministic Per-Character Ink Variance**:
  Each character at `(lineIndex, colIndex, char)` computes a deterministic hash so rendering never flickers across frames:
  - **Ink Density (Alpha)**: `0.68f` to `1.00f` (simulates uneven typebar strike force).
  - **Ink Bleed Halo**: Characters with `density > 0.82f` draw a secondary offset bleed pass (`±0.65.dp`, `0.22f * alpha`) simulating ink soaking into paper fibers.
  - **Mechanical Uncertainty**:
    - Vertical baseline jitter: `±0.45.dp`
    - Horizontal kerning jitter: `±0.22.dp`
    - Micro-tilt rotation: `±0.66°` around character center-baseline.

## 3. Hardware Component Geometry
- **Paper Top Corner Radius**: `28.dp` (top-left and top-right only; bottom edge runs flush).
- **TypeDay Rail (`railY`)**: Positioned at `70%` of sheet height (`h * 0.70f`); active typing baseline sits `34.dp` above `railY`.
- **Brushed Steel Rail**: `14.dp` height, vertical metallic gradient (`#4F5459` → `#70767D` → `#2B2F33` → `#17191C`), flanked by `14.dp × 20.dp` `#1C1D1F` rubberized end-caps.
- **Print-Head Capsule**: `84.dp × 38.dp` pill (`cornerRadius = 19.dp`), `4.dp` soft drop shadow.
  - **Cream Ceramic Skin**: `#FAF6EE` → `#EDE6D8` → `#D5CCB9`
  - **Matte Olive Skin**: `#565D45` → `#424835` → `#2C3124`
- **3 Status LEDs** (`3.2.dp` radius, spaced `10.dp` apart on left face of capsule):
  - **LED 1 (Green)**: `#4ADE80` (always lit when sheet is active)
  - **LED 2 (Amber)**: `#F59E0B` when `cursorCol >= maxCols - 6`, else `#4A3820`
  - **LED 3 (Red)**: `#EF4444` when `cursorCol >= maxCols - 1`, else `#522727`
- **T-Shaped Striker Hammer**:
  - Vertical stem: `4.dp` wide, `11.dp` resting height above capsule slot.
  - Horizontal striker head: `18.dp × 4.5.dp` metallic bar.
