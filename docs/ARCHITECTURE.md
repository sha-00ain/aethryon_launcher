# Architecture

Layered, multi-module, unidirectional data flow (Room/DataStore -> Flow -> ViewModel -> Compose).

| Module | Contents |
|---|---|
| `:core:common` | Pure logic: calculator, fuzzy matching, gesture model, KV codec, AES-GCM crypto, backup envelope, recommendation scoring, weather parsing, contrast math |
| `:core:database` | Room entities/DAOs (schema v2 + migration 1->2, schemas exported), workspace placement rules, Hilt DB module |
| `:core:settings` | DataStore preferences, `LauncherSettings`, theme/icon/animation configs, presets |
| `:core:design` | Design tokens, Material 3 theme engine, animation specs |
| `:core:performance` | In-memory performance counters |
| `:core:platform` | App repository (LauncherApps), icon manager and ADW/Nova icon packs, widget host wrapper, notification store, calendar/battery/usage/weather sources |
| `:features:shared` | `MainViewModel`, managers (themes, icons, smart, productivity, profiles, backup), search engine, shared UI kit and components |
| `:features:home` | Classic/Minimal/Smart/Hybrid home, widgets and widget edit mode, dock, folders, quick panel, widget panel, home dialogs |
| `:features:drawer` | App drawer and search screens |
| `:features:settings-ui` | Settings hub, every settings screen, dashboard, privacy, backup, performance, advanced; Navigation Compose graph |
| `:features:onboarding` | First-launch flow |
| `:app` | Activities, notification service, pin-shortcut receiver, root composition, release configuration |

## Key decisions
- **One workspace model.** `home_items` holds apps, folders, shortcuts, widgets and stacks with cell spans; every layout reads it. Layout switching migrates only into empty targets and never deletes.
- **Navigation.** All settings screens are Navigation Compose destinations (route = `Overlay` name). Other screens (drawer, search, panels, dashboard) are overlays driven by `MainViewModel.overlay`, which keeps the Home button, back handling and the authentication gate in one place.
- **Config as text.** Themes, icon/animation configs and profiles are `key=value` text (`KV`): exportable, clamped on load, easy to migrate.
- **Local-first.** The only network use is optional weather. Notification text lives in memory only.
- **Safe restore.** Validate, checksum, one Room transaction plus one atomic DataStore edit, automatic pre-restore copy and rollback.
