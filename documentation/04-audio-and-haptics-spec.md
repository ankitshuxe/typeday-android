# 04 — Audio & Haptics Specification

## 1. Low-Latency Audio Engine (`SoundPool`)
- **Stream Limit**: `maxStreams = 12` (supports rapid polyphonic typing without clipping previous key decays).
- **Audio Attributes**: `USAGE_ASSISTANCE_SONIFICATION`, `CONTENT_TYPE_SONIFICATION`.
- **Format**: 44.1kHz, 16-bit signed PCM, Mono `.wav` files preloaded into memory.

## 2. Mechanical Sound Palette

| Event | Samples | Synthesis / Acoustic Profile | Randomization |
| :--- | :--- | :--- | :--- |
| **Key Strike** | 6 variants (`key_strike_1..6`) | 65ms: 3ms noise impact transient + high metallic typebar ping (`1680–2150Hz`) + low chassis thud (`195–245Hz`) | Random variant + pitch `0.96x–1.04x` + gain `0.88x–1.00x` |
| **Spacebar** | 1 sample (`spacebar`) | 85ms: deeper hollow bar thud (`135Hz`) + spring overtone (`420Hz`) + low-pass noise | Pitch `0.96x–1.04x` + gain `0.88x–1.00x` |
| **Backspace** | 1 sample (`backspace`) | 75ms: crisp double-click escapement ratchet (`0ms` and `22ms` impulses) + metallic ring (`2400Hz`) | Pitch `0.97x–1.03x` |
| **Margin Bell** | 1 sample (`margin_bell`) | 550ms: brass bell fundamental (`2480Hz`) + inharmonic partials (`4970Hz`, `6680Hz`) with long exponential decay | Fixed pitch (`1.0x`), priority `2` |
| **Carriage Return** | 1 sample (`carriage_return`) | 280ms: rail friction zip + 3 typeday ratchet ticks (`15ms, 45ms, 75ms`) + heavy stop clunk (`145Hz` at `160ms`) | Fixed pitch (`1.0x`), priority `2` |
| **Paper Load** | 1 sample (`paper_load`) | 240ms: high-pass paper-feed friction whoosh + typeday lock click (`260Hz` at `170ms`) | Fixed pitch (`1.0x`) |

## 3. Synchronized Haptics (`VibrationEffect`)
- **Letter / Number Key**: `VibrationEffect.EFFECT_TICK` (crisp, light mechanical detent).
- **Spacebar**: `VibrationEffect.EFFECT_CLICK` (slightly fuller bar press).
- **Backspace**: `VibrationEffect.EFFECT_TICK`.
- **Carriage Return**: `VibrationEffect.EFFECT_HEAVY_CLICK` (distinct return stop).
- **Margin Bell**: Waveform double-tap (`[0ms, 14ms, 35ms, 14ms]`).
- *Fallback for API < 29*: `10ms` one-shot vibration.
