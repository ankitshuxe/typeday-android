# 01 — Product Requirements Document (PRD): TypeDay

## 1. Vision & Philosophy
**TypeDay** is an ultra-minimal, **100% offline** daily journaling app for Android built around one unforgettable centerpiece: a **mechanically authentic, tactile typewriter**.

Everything outside the writing experience is stripped away. **No home screen, no authentication, no splash screen, no profile, no onboarding, no cloud, and no internet required.** You open the app, today's script is waiting for you, and you write with the weight, rhythm, and sound of a real mechanical machine.

---

## 2. Core Experience & Visual Direction
- **Day Mode (Warm Ivory)**: Soft cream paper (`#F5F1E8`) with subtle organic fiber flecks, curved top corners, and a Cream Ceramic print-head capsule resting on a brushed steel rail.
- **Night Mode (Desk Lamp)**: Matte charcoal paper (`#1A1A19`) with a Matte Olive capsule casting an interactive **warm volumetric spotlight** (`LIGHT`, `SPREAD`, `REACH` sliders) onto the active lines.
- **Typography (Image 3 Aesthetic)**: Monospace typewriter typography paired with a custom per-character renderer simulating **ink spilling into paper fibers** (ink-bleed halos on heavier strikes), **ink density variance** (`0.68–1.0` alpha), and **mechanical uncertainty** (sub-pixel jitter & micro-tilt).
- **Minimal Chrome**: Top bar with only Settings gear (left), `0 / 3 000` monospace counter (center), and Dark/Light theme toggle (right). Zero bottom nav bars, dashboards, or floating action buttons.

---

## 3. Typewriter Mechanics, Sound & Haptics
- **Spring-Damped Capsule & Steel Rail**: Print-head capsule glides smoothly along the rail to follow the active cursor column, with 3 status LEDs (Green = ready, Amber = near margin, Red = margin reached).
- **T-Shaped Striker Hammer**: Snaps upward from the capsule slot on every keystroke (`22ms` strike, high-stiffness spring return).
- **TypeDay Scroll & Margin Bell**: Enter triggers a smooth upward paper feed and damped carriage return; approaching the right margin rings a brass margin bell and wraps words cleanly.
- **Real Sound & Haptics (`SoundPool` + `VibrationEffect`)**:
  - **Letter / Number Key**: 6 randomized mechanical typebar strike samples (`0.96x–1.04x` pitch, `0.88x–1.00x` gain) + `EFFECT_TICK`.
  - **Spacebar**: Deeper hollow bar thud + `EFFECT_CLICK`.
  - **Backspace**: Double-click escapement ratchet + `EFFECT_TICK`.
  - **Margin Bell**: Crisp brass bell chime (`2480Hz` + overtones) + double-tap pulse.
  - **Carriage Return**: Rail zip + typeday ratchet ticks + heavy stop clunk + `EFFECT_HEAVY_CLICK`.
  - **Paper Load**: Paper-feed friction whoosh + typeday lock click.

---

## 4. Daily Script Lifecycle & Local File Archiving
1. **Direct Launch to Today's Script**: Opening **TypeDay** skips any splash, onboarding, login, or home screen and lands directly on today's active script.
2. **Same-Day Persistence**: Closing and reopening the app any number of times during the same day restores the exact text as it was left. Every keystroke is auto-saved locally in real time—zero "Save" button, zero drafts.
3. **12:00 Midnight Rollover & Local Folder Save**: At midnight (12:00 AM, when the calendar date changes), the app marks the transition to the new day, opens a fresh blank script for today, and saves the previous day's completed script locally as a readable transcript file in an easy-to-find, easy-to-navigate device folder (e.g., `Documents/TypeDay/`).
4. **Automatic End-of-Month Compilation**: On the last day of every month (automatically accounting for 28, 29, 30, or 31 days), the app compiles that month's daily transcript files into a **single consolidated file** named after the month and year (e.g., `November 2026`) to save storage space and keep the folder clean.
5. **100% Offline Operation**: No internet permission, no cloud backend, and no external sync. Everything—typing, persistence, midnight rollover, and monthly compilation—runs entirely on-device.

---

## 5. Minimal Surface Map (2 Surfaces Total)
1. **Today's Typewriter Script** *(Only Screen)*: Full-screen writing canvas, Settings gear (left), `0 / 3 000` counter, and Dark/Light toggle (right).
2. **Settings Bottom Sheet**: Sound on/off + volume, mechanical haptics on/off, default paper theme, capsule skin, and manual monthly compile / plain-text export.

---

## 6. Non-Goals
- **No home screen, splash screen, onboarding, login/authentication, or user profile.**
- **No internet, cloud sync, or backend servers** (no Supabase, no accounts, no network dependencies).
- No user-facing folders, tags, categories, or rich-text formatting inside the app.
- No streaks, badges, reminders, social feeds, AI assistants, or gamification.

---

## 7. Tech Stack (Android)
| Layer | Technology | Purpose |
| :--- | :--- | :--- |
| **Language** | Kotlin 2.0 | Primary application language |
| **UI & Graphics** | Jetpack Compose + Custom `Canvas` | Paper grain, volumetric spotlight, steel rail, spring capsule, T-hammer, and per-character ink-bleed rendering |
| **Design System** | Material 3 (minimal sheets & icons) | Bottom sheet, sliders, and system icons |
| **Audio Engine** | `android.media.SoundPool` + PCM WAV Synth | Zero-latency polyphonic (`12` streams) mechanical sound playback |
| **Haptics** | Android `Vibrator` / `VibrationEffect` | Synchronized tactile feedback (`EFFECT_TICK`, `EFFECT_CLICK`, `EFFECT_HEAVY_CLICK`) |
| **Local Database** | Room (SQLite) + KSP | Offline storage of active and recent daily scripts (`sheets` table) |
| **Local File Archive** | Android `MediaStore` / `Documents/TypeDay` | Saves daily transcripts and compiled monthly files (e.g., `November 2026`) to an easy-to-navigate local folder |
| **Preferences** | Jetpack DataStore (Preferences) | Sound, haptics, theme, capsule skin, Night Lamp sliders |
| **Background Jobs** | `WorkManager` (local only, no network) | Scheduled midnight rollover check & end-of-month compilation (`MonthEndWorker`) |
| **Monthly Compilation** | Local File Compiler (`November 2026`) | Combines daily transcripts on the last day of each month (28/29/30/31) into one space-saving file |
| **Keyboard (IME)** | `BasicTextField` IME Bridge | Native Android keyboard input driving the custom typewriter canvas |
| **SDK Targets** | Min SDK 26 (Android 8.0) / Target SDK 35 | Modern Android compatibility |
