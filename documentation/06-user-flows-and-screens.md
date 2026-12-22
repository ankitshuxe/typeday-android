# 06 — User Flows & Screen Specifications

## 1. Navigation Map
```
[App Launch] ──► Today's Typewriter Sheet (Default)
                      │
                      ├── (Tap ← Back) ──► Folio Archive
                      │                        ├── Tap "Continue today's page" ──► Today's Sheet
                      │                        ├── Tap past date ──► Past Sheet View
                      │                        ├── Tap Monthly PDF ──► System PDF Viewer / Share
                      │                        └── Tap Gear Icon ──► Settings Bottom Sheet
                      │
                      ├── (Tap Share) ──► Android Share Sheet (Plain Text)
                      └── (Tap Sun/Lamp) ──► Toggle Day Paper / Night Lamp
```

## 2. Screen 1: Today's Typewriter Sheet
- **Top Chrome**: `←` (Archive), `count / 3 000` (monospace), `Share` icon.
- **IME Keyboard Bridge**: A `1.dp` transparent `BasicTextField` receives native Android IME input (Gboard, SwiftKey, etc.). Tapping anywhere on the paper requests focus and opens the keyboard.
- **Empty State**: Ghosted `"Begin here."` rendered at the active baseline above the rail.
- **Night Mode Controls**: Tapping `LAMP` in the bottom-right reveals 3 inline sliders (`LIGHT`, `SPREAD`, `REACH`) without leaving the sheet.

## 3. Screen 2: Folio Archive
- Warm ivory editorial list (`#F5F1E8`).
- **Top Section**: `"TODAY — Continue today's page →"`.
- **Monthly Manuscripts**: Lists generated `YYYY-MM.pdf` booklets with tap-to-open and share icon.
- **Pages**: Reverse-chronological list of daily sheets showing `MMM dd · EEE`, character count, and 2-line monospace preview.

## 4. Screen 3: Settings Bottom Sheet
- Typewriter Sound (Switch + Volume Slider)
- Mechanical Haptics (Switch)
- Default Paper (`[DAY]` / `NIGHT`)
- Capsule Skin (`[CREAM]` / `OLIVE`)
- Cloud Archive status + Manual Actions (*"Compile this month's PDF manuscript →"*, *"Export all pages as plain text →"*).

## 5. Edge Cases
- **3,000-Character Cap**: Soft-capped at 3,000 chars per daily sheet to preserve the tactile "single page" feel.
- **Offline Usage**: All typing, audio, haptics, and monthly PDF generation work 100% offline; Supabase sync queues automatically until connectivity returns.
- **Android 13+ Notification Permission**: `MonthEndWorker` checks `POST_NOTIFICATIONS` before posting; PDF is still compiled and visible in Folio Archive even if notifications are denied.
