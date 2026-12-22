# 06 — User Flows & Screen Specifications

## 1. Navigation Map
*(No home dashboard, no splash screen, no onboarding, no authentication, and no profile.)*
```
[App Launch] ──► Today's Typewriter Script (Only Screen)
                      │
                      ├── (Tap ⚙ Settings, top-left) ──► Settings Bottom Sheet
                      └── (Tap ☾/☀ Dark/Light, top-right) ──► Toggle Day Paper / Night Lamp
```

## 2. Screen 1: Today's Typewriter Script
- **Top Chrome**: Settings gear (left), `count / 3 000` (monospace), Dark/Light toggle (right).
- **IME Keyboard Bridge**: A `1.dp` transparent `BasicTextField` receives native Android IME input (Gboard, SwiftKey, etc.). Tapping anywhere on the paper requests focus and opens the keyboard.
- **Empty State**: Ghosted `"Begin here."` rendered at the active baseline above the rail.
- **Night Mode Controls**: Tapping `LAMP` in the bottom-right reveals 3 inline sliders (`LIGHT`, `SPREAD`, `REACH`) without leaving the sheet.

## 3. Surface 2: Settings Bottom Sheet
- Typewriter Sound (Switch + Volume Slider)
- Mechanical Haptics (Switch)
- Default Paper (`[DAY]` / `NIGHT`)
- Capsule Skin (`[CREAM]` / `OLIVE`)
- Local Archive Folder (`Documents/TypeDay/`) + Manual Actions (*"Compile this month's transcripts →"*, *"Export all scripts →"*).

## 5. Edge Cases
- **3,000-Character Cap**: Soft-capped at 3,000 chars per daily script to preserve the tactile "single page" feel.
- **100% Offline Operation**: All typing, persistence, audio, haptics, midnight archiving, and monthly compilation run completely offline with zero network permissions.
- **Midnight Rollover (App Open or Closed)**: At 12:00 AM (or immediately on next launch if the app was closed), yesterday's script is saved to `Documents/TypeDay/` and a fresh script opens for today.
- **Variable Month Lengths (28 / 29 / 30 / 31)**: `MonthEndWorker` uses `YearMonth.lengthOfMonth()` so February (standard and leap years), 30-day, and 31-day months all compile accurately on their final day into a single `Month YYYY` file.
