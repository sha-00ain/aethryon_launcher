# Status

Code was written without a compiler available. Expect a few compile errors on the first CI run. Paste the CI log to fix them.

## Milestone 1
- Project, Hilt, Room, DataStore, CI: written (single `:app` module, layered packages: data/domain/ui/di).
- HOME activity + default launcher flow, app discovery (LauncherApps), icons, launch, app info, uninstall, package callbacks: written.
- Classic home: pages, grid, dock, folders, drag/drop, undo/redo, lock, website shortcuts, remove/info/uninstall drop zones: written.
- Minimal, Smart, Hybrid layouts, layout switcher with previews, migration, restore previous, per-layout reset: written.
- Onboarding + basic settings: written.

## Milestone 2
- Drawer (grid, list, A-Z with fast scroller, categories, recent, frequent, favorites), hidden apps, rename, bulk ops, custom categories + auto-categorizer: written.
- Universal search (apps, contacts, settings, calculator, web, history), fuzzy/typo matching, custom web provider: written.
- NOT yet written: gesture engine, widget hosting (AppWidgetHost), notification dots/listener, quick interaction panel, widget/gesture/notification settings screens.

## Known gaps / deviations
- Single Gradle module instead of many; split once the build is green.
- No Navigation Compose; overlay state in the ViewModel.
- Instrumentation tests: only HOME registration so far.
- Nothing has been run on a device or emulator.
