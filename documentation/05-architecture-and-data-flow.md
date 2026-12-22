# 05 — Architecture & Data Flow

## 1. Local Persistence (Room / SQLite)
Table: `sheets`
- `dateEpochDay: Long` (**Primary Key**, `LocalDate.now().toEpochDay()`)
- `content: String` (max 3,000 characters)
- `createdAt: Long` (epoch millis)
- `updatedAt: Long` (epoch millis)
- `archivedToFolder: Boolean` (`false` while active, `true` once exported to the local folder)
- `themeMode: String` (`DAY`, `NIGHT`)

## 2. Same-Day Persistence & 12:00 Midnight Rollover
- Every keystroke updates `_activeContent` in memory and immediately upserts to Room. Closing and reopening the app any number of times during the same day restores the exact text as it was left.
- On app launch, resume, or at 12:00 midnight (`MidnightRolloverWorker`), `ensureTodaySheet()` checks `LocalDate.now().toEpochDay()`:
  - If today's row exists → loads it immediately with all prior text intact.
  - If it's a new day → exports any unarchived previous day's script to the local folder (`Documents/TypeDay/`), marks `archivedToFolder = true`, and inserts a fresh blank row for today.

## 3. 100% Offline Local Folder Archive (`Documents/TypeDay/`)
- **Zero Internet / Zero Cloud**: No `INTERNET` permission, no Supabase, no backend servers, and no accounts.
- **Easy-to-Navigate Storage**: Completed daily scripts are saved via Android `MediaStore` into `Documents/TypeDay/` (e.g., `2026-11-14.txt`) so the user can find and read them directly in any file manager.

## 4. Automatic End-of-Month Compilation
- **Scheduler**: `MonthEndWorker` runs locally via `WorkManager` (no network constraints), plus a catch-up check on app launch if the device was powered off at month-end.
- **Trigger Condition**: `today.dayOfMonth == currentMonth.lengthOfMonth()` — automatically handles **28, 29 (leap year), 30, and 31-day** months.
- **Compilation**: `MonthlyTranscriptCompiler` gathers all daily scripts in `[1st..lastDay]` of `YearMonth`, compiles them into a single space-saving file named **`Month YYYY`** (e.g., `November 2026.txt`) inside `Documents/TypeDay/` with clear date headers for each day, and removes the individual daily files for that month once compiled.
