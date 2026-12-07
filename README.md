# Life-OS (Android)

A native Kotlin & Jetpack Compose personal life archive Android application for tracking daily logs, habits, challenges, strategic planning charts, 6-month rolling wealth ledgers, memories, life checklists, rulebook directives, knowledge vault items, and notes.

## Key Architecture & Features
- **UI**: Jetpack Compose + Material 3 (`Obsidian Dark Studio` & `Warm Paper Light` themes), adaptive `NavigationBar` + `ModalNavigationDrawer` on compact screens and `NavigationRail` on wider screens.
- **Security Gate**: Optional Face Scan (`CameraX`) + 4-digit PIN lock (`2718`).
- **Modules**: Dashboard, Daily Log (with Kaizen Mountain & Zen Mode), Habit Tracker, Challenges, Planning Studio (8 formats + pan/zoom canvas), Wealth Ledger (strict 6-month rolling window + Canvas charts), Memories (Android Photo Picker + URL), Life Checklist, Rulebook, Knowledge Vault, and Notepad.
- **Persistence & Sync**: Bundled baseline JSON archives under `app/src/main/assets/data/` with local overrides, JSON import/export/clipboard sync, custom WorkManager notification scheduling, and GitHub Contents API auto-push.
