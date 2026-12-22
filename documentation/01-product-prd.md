# 01 — Product Requirements Document (PRD): TypeDay

## 1. Vision & Philosophy
**TypeDay** is an ultra-minimal, offline-first daily journaling app for Android built around one unforgettable centerpiece: a **mechanically authentic, tactile typewriter**.

Everything outside the writing experience is stripped away. No accounts, no social feeds, no mood trackers, no streaks, no AI assistants, no clutter. You open the app, today's sheet is waiting for you, and you write with the weight, rhythm, and sound of a real mechanical machine.

---

## 2. Core Experience & Visual Direction
- **Day Mode (Warm Ivory)**: Soft cream paper (`#F5F1E8`) with subtle organic fiber flecks, curved top corners, and a Cream Ceramic print-head capsule resting on a brushed steel rail.
- **Night Mode (Desk Lamp)**: Matte charcoal paper (`#1A1A19`) with a Matte Olive capsule casting an interactive **warm volumetric spotlight** (`LIGHT`, `SPREAD`, `REACH` sliders) onto the active lines.
- **Typography (Image 3 Aesthetic)**: Monospace typewriter typography paired with a custom per-character renderer simulating **ink spilling into paper fibers** (ink-bleed halos on heavier strikes), **ink density variance** (`0.68–1.0` alpha), and **mechanical uncertainty** (sub-pixel jitter & micro-tilt).
- **Minimal Chrome**: Top bar with only `←` (Folio Archive), `0 / 3 000` monospace counter, and `Share`. Zero bottom nav bars or floating action buttons.

---

## 3. Typewriter Mechanics, Sound & Haptics
- **Spring-Damped Capsule & Steel Rail**: Print-head capsule glides smoothly along the rail to follow the active cursor column, with 3 status LEDs (Green = ready, Amber = near margin, Red = margin reached).
- **T-Shaped Striker Hammer**: Snaps upward from the capsule slot on every keystroke (`22ms` strike, high-stiffness spring return).
- **Platen Scroll & Margin Bell**: Enter triggers a smooth upward paper feed and damped carriage return; approaching the right margin rings a brass margin bell and wraps words cleanly.
- **Real Sound & Haptics (`SoundPool` + `VibrationEffect`)**:
  - **Letter / Number Key**: 6 randomized mechanical typebar strike samples (`0.96x–1.04x` pitch, `0.88x–1.00x` gain) + `EFFECT_TICK`.
  - **Spacebar**: Deeper hollow bar thud + `EFFECT_CLICK`.
  - **Backspace**: Double-click escapement ratchet + `EFFECT_TICK`.
  - **Margin Bell**: Crisp brass bell chime (`2480Hz` + overtones) + double-tap pulse.
  - **Carriage Return**: Rail zip + platen ratchet ticks + heavy stop clunk + `EFFECT_HEAVY_CLICK`.
  - **Paper Load**: Paper-feed friction whoosh + platen lock click.

---

## 4. Daily Sheet Lifecycle & Cloud Sync
1. **Instant Launch to Today's Sheet**: Opening **TypeDay** any time of day lands directly on today's active sheet with everything written earlier that day intact.
2. **Continuous Local Auto-Save**: Every keystroke persists locally in real time (Room/SQLite)—zero "Save" button, zero drafts.
3. **Midnight Rollover**: When a new calendar day begins, a fresh blank sheet rolls in automatically, and yesterday's completed sheet is sealed into the archive.
4. **Silent Cloud Archive (Supabase)**: Completed daily sheets sync silently in the background to Supabase Postgres via `WorkManager` (offline-first with exponential backoff retry).
5. **End-of-Month Manuscript Notification**: On the last day of every month, a scheduled notification alerts the user (*"Your [Month] manuscript is ready"*), compiling that month's daily sheets into a typewriter-styled **PDF booklet**.

---

## 5. Minimal Surface Map (3 Surfaces Total)
1. **Today's Typewriter Sheet** *(Default Launch Screen)*: Full-screen writing canvas, `0 / 3 000` counter, Day/Night lamp toggle, and Share.
2. **Folio Archive**: Quiet date-ordered list of past daily sheets + compiled Monthly Manuscripts (PDFs).
3. **Settings Bottom Sheet**: Sound on/off + volume, mechanical haptics on/off, default paper theme, capsule skin, cloud sync status, and manual PDF compile / plain-text export.

---

## 6. Non-Goals
- No user-facing folders, tags, categories, or rich-text formatting.
- No streaks, badges, reminders, or gamification.
- No social feeds or public sharing.

---

## 7. Tech Stack (Android)
| Layer | Technology | Purpose |
| :--- | :--- | :--- |
| **Language** | Kotlin 2.0 | Primary application language |
| **UI & Graphics** | Jetpack Compose + Custom `Canvas` | Paper grain, volumetric spotlight, steel rail, spring capsule, T-hammer, and per-character ink-bleed rendering |
| **Design System** | Material 3 (minimal sheets & icons) | Bottom sheet, sliders, and system icons |
| **Audio Engine** | `android.media.SoundPool` + PCM WAV Synth | Zero-latency polyphonic (`12` streams) mechanical sound playback |
| **Haptics** | Android `Vibrator` / `VibrationEffect` | Synchronized tactile feedback (`EFFECT_TICK`, `EFFECT_CLICK`, `EFFECT_HEAVY_CLICK`) |
| **Local Database** | Room (SQLite) + KSP | Offline-first storage of daily sheets (`sheets` table) |
| **Preferences** | Jetpack DataStore (Preferences) | Sound, haptics, theme, capsule skin, Night Lamp sliders, device UUID |
| **Cloud Backend** | Supabase (`postgrest-kt`) + Ktor | Silent background archive sync (`daily_sheets` table) |
| **Background Jobs** | `WorkManager` | Network-constrained cloud sync (`SheetSyncWorker`) & month-end check (`MonthEndWorker`) |
| **PDF & Notifications** | `android.graphics.pdf.PdfDocument` + `NotificationCompat` + `FileProvider` | Monthly typewriter-styled PDF booklet compilation & notifications |
| **Keyboard (IME)** | `BasicTextField` IME Bridge | Native Android keyboard input driving the custom typewriter canvas |
| **SDK Targets** | Min SDK 26 (Android 8.0) / Target SDK 35 | Modern Android compatibility |
