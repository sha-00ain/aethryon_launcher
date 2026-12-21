# Status

Written without a compiler/SDK in the authoring environment. The first CI runs will surface compile errors; paste the log and they get fixed.

## Milestone 1 (all five phases written)
Project/CI/DI/Room/DataStore, real HOME activity + default-launcher flow, app discovery/launch/icons/package callbacks,
classic home (pages, grid, dock, folders, drag/drop, undo/redo, lock), Minimal/Smart/Hybrid layouts, layout switching/migration/restore/reset, onboarding, basic settings.

## Milestone 2 (all five phases written)
- Phase 06 Drawer: grid, list, A-Z + fast scroller, categories, recent, frequent, favorites; sort (A-Z, Z-A, newest, custom order); hidden apps; rename; bulk actions; custom categories (create/rename/delete/order/multi-assign); local auto-categorizer with manual overrides and an off switch; icon-override hook for the icon milestone.
- Phase 07 Search: apps, contacts (phone/SMS/email), app shortcuts, settings, calculator, local files (MediaStore only), web, history, custom providers with keywords; fuzzy/typo matching; aliases; exclusions; provider priority; grouping/filters/appearance settings; suggestions on empty query; debounced async search.
- Phase 08 Gestures: tap, double tap, long press, 4 swipes, two-finger swipes, pinch in/out, item and folder swipe-up; actions include open app/folder/website/system setting/app shortcut, drawer, search, settings, quick panel, widget panel, notification panel (reflection, may fail on some devices), layout switch, page change; conflict detection, sensitivity, animation toggle, test button, restore defaults. Shortcuts: website, system, app shortcut, app action, and pinned shortcuts from other apps.
- Phase 09 Widgets: real AppWidgetHost; picker with real previews; system bind flow; configure activity; resize/move (step buttons, not drag); remove; panel sections (popup); stacks; per-widget spacing/background/corner/visibility; unavailable-provider placeholder with Rebind; host lifecycle tied to Activity start/stop.
- Phase 10 Notifications: NotificationListenerService (never auto-enabled), dots/counts, previews, dismissal, per-app switches, grouping by app, access status; quick panel with favorites/frequent/recent/shortcuts/launcher actions/device-settings shortcuts/notifications.

## Known limits (honest)
- Not compiled, not run on a device or emulator. Instrumentation tests: HOME registration only.
- Single `:app` Gradle module (layered packages) instead of many modules; to split after the build is green.
- No Navigation Compose; overlays are ViewModel state.
- Widgets: no drag-to-move for widgets; stacks cycle with buttons.
- Local-file search only sees MediaStore media on Android 10+.
- App shortcuts and pinned shortcuts only work while Aethryon is the default launcher.
- Notification panel gesture uses a non-SDK call and may not work on every device/OEM.
