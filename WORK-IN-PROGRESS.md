# Kemas 2.0 — work in progress

Package `com.menu.my.todo` (Play app 4973013075971042442, AdMob app `~5688661080`).
Store name: **Kemas: House Chores & Cleaning** (was "ToDo"). Category House & Home (was Tools).

## Why the rework
ToDo was a generic to-do list in the most crowded search on Play ("to do list" = Microsoft, Google,
Todoist, TickTick). Last 28 days before 2.0: 229 store impressions, 14 listing visits, 2 install clicks,
2 monthly active users. AdMob 90 days: SGD 0.04; the banner had 7.7% CTR (normal is ~1–2%) because it sat
flush against a bottom nav with a FAB above it, so most clicks were accidental.

Chore/cleaning-schedule apps are a proven niche (Tody, Sweepy 1M+ each) and searches like "kemas rumah",
"家务", "cronograma de limpeza" return chore apps, so 2.0 turns the app into a house cleaning planner.

## State (2026-12-09)
- Code: commits 4f5dc99 (app) and 0148de4 (store screenshots). Not pushed: the user pushes via GitHub
  Desktop. PRIVACY.md changed, and the in-app privacy link points at GitHub main, so push soon.
- Play: listing in en-US, ms, zh-CN, pt-BR, es-419 (text, icon, feature graphic and 5 screenshots each),
  category House & Home, production release 7 (2.0, full rollout) with notes in all five languages.
  **Sent for review 2026-12-09** (12 changes). Managed publishing is off, so it goes live on approval.
- AdMob: app Ready, ad serving enabled, Play store linked; release uses banner /2403188045 and
  interstitial /1951958027 (test units only in debug builds).

## Testing done
- Unit tests: 26/26.
- Emulator (ToDo_Test, API 36): old 1.x tasks migrate into "My tasks" (finished one-off dropped, notice
  shown); release build (R8) starts, setup → plan → Today works, ticking a chore works, data survives
  a restart, UMP consent + ads request as a test device, no crashes.
- Release build, 2026-12-09: add chore → Save (0/9 → 0/11), no interstitial after 3 saves on install
  day, banner sits below a divider with nothing tappable next to it, share text correct, member added
  and kept, daily digest alarm scheduled (dumpsys alarm).

## Left / ideas
- Store contact details still show a phone number. The user approved clearing it, but the
  "Save and publish" click was blocked by Claude Code's permission check, so it was not saved. The user
  does it: Store settings → Store listing contact details → empty Phone → "Save and publish"
  (publishes immediately, no review).
- After approval: the AdMob app is still named "ToDo" (optional rename to Kemas).
- After 2.0 is live: watch store conversion per language for 4 weeks; consider id (Indonesia) next.
- Store text and graphics live in `store/` (`listing.md` is the source of truth).
