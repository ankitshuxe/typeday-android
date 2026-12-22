# 05 — Architecture & Data Flow

## 1. Local Persistence (Room / SQLite)
Table: `sheets`
- `dateEpochDay: Long` (**Primary Key**, `LocalDate.now().toEpochDay()`)
- `content: String` (max 3,000 characters)
- `createdAt: Long` (epoch millis)
- `updatedAt: Long` (epoch millis)
- `syncStatus: String` (`LOCAL_ONLY`, `PENDING`, `SYNCED`)
- `themeMode: String` (`DAY`, `NIGHT`)

## 2. Continuous Auto-Save & Midnight Rollover
- Every keystroke updates `_activeContent` in memory and immediately upserts to Room (`syncStatus = PENDING`).
- On app launch / `openTodaySheet()`, `ensureTodaySheet()` checks `LocalDate.now().toEpochDay()`:
  - If today's row exists → loads it immediately.
  - If it's a new day → inserts a fresh blank row for today and enqueues `SheetSyncWorker` to archive all previous `PENDING` sheets to Supabase.

## 3. Cloud Archive (Supabase)
- **Offline-First**: App never blocks on network.
- **Worker**: `SheetSyncWorker` (`WorkManager`, `NetworkType.CONNECTED`, exponential backoff 15m).
- **Table Schema**:
```sql
create table if not exists public.daily_sheets (
  device_id text not null,
  date_epoch_day bigint not null,
  content text not null default '',
  theme_mode text not null default 'DAY',
  created_at bigint not null,
  updated_at bigint not null,
  primary key (device_id, date_epoch_day)
);
```
- **Configuration**: `SUPABASE_URL` and `SUPABASE_ANON_KEY` read from `local.properties` into `BuildConfig`. If omitted, cloud sync cleanly no-ops and the app runs 100% locally.

## 4. End-of-Month PDF Compilation & Notification
- **Scheduler**: `MonthEndWorker` runs periodically every 12 hours via `WorkManager`.
- **Trigger Condition**: `today.dayOfMonth == currentMonth.lengthOfMonth()`.
- **Compilation**: `MonthlyPdfGenerator` queries all sheets in `[1st..lastDay]` of `YearMonth`, renders A4 ivory pages (`595 × 842 pt`) with `PdfDocument` using typewriter monospace and per-character ink variance, and saves to `filesDir/manuscripts/YYYY-MM.pdf`.
- **Notification**: Posts on channel `platen_monthly_manuscript` (*"Your [Month] manuscript is ready"*), deep-linking to the Folio Archive (`open_archive = true`).
