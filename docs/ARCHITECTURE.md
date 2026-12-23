# Architecture

Layered, multi-module, unidirectional data flow (Room/DataStore -> Flow -> ViewModel -> Compose).

| Module | Contents |
|---|---|
| `:core:common` | Pure logic with no UI: calculator, fuzzy matching, gesture model, KV codec, AES-GCM crypto, backup envelope, recommendation scoring, weather parsing |
| `:core:database` | Room entities/DAOs/database (v2), workspace placement rules, Hilt DB module |
| `:core:settings` | DataStore preferences, `LauncherSettings`, theme/icon/animation configs and presets |
| `:core:design` | Design tokens, Material 3 theme engine, animation specs |
| `:core:performance` | In-memory performance counters |
| `:core:platform` | PackageManager/LauncherApps app repository, icon manager and icon packs, widget host wrapper, notification store, calendar/battery/usage/weather sources |
| `:app` | Features: home layouts, drawer, search, gestures, widgets UI, settings, onboarding, managers (themes, icons, smart, productivity, profiles, backup), ViewModel, activities, notification service |

Feature areas (home, layouts, drawer, folders, onboarding, settings) are packages inside `:app` rather than separate Gradle modules, because they all share one `MainViewModel`.

## Key decisions
- **One workspace model.** `home_items` holds apps, folders, shortcuts, widgets and widget stacks with cell spans; every layout reads the same data. Layout switching migrates only into empty targets and never deletes.
- **Overlay state instead of Navigation Compose.** Screens are overlays driven by `MainViewModel.overlay`; this keeps the Home button, back handling and the authentication gate in one place.
- **Config as text.** Themes, icon and animation configs, profiles are `key=value` text (`KV`), so they are exportable, clamped on load and easy to migrate.
- **Local-first.** The only network use is optional weather. Notification text lives in memory only.
- **Safety.** Backups are validated, checksummed, applied in one Room transaction plus one atomic DataStore edit, with an automatic pre-restore copy.
