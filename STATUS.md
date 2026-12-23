# Status

Written without a compiler, emulator or device. The CI build is the first real compile; paste any log back and it gets fixed.

## Milestones 1-2 (complete in code)
Foundation, HOME integration, app discovery, classic home (pages, grid, dock, folders, drag/drop, undo/redo, lock), Minimal/Smart/Hybrid layouts with migration, drawer, universal search (apps, contacts, shortcuts, settings, calculator, files, web, history; aliases, exclusions, priorities, custom providers), gesture engine, shortcuts, widget hosting (picker, bind/configure, resize/move, stacks, panel, styling, recovery), notifications, quick panel.

## Milestone 3 (complete in code)
Theme engine (modes, colors, gradient, transparency, fonts incl. import, scales, saved/imported/exported themes), icon engine (shape/scale/padding/background, ADW/Nova packs, per-app icons/labels), folder and dock styling, animation engine (speed/style/easing/reduced motion/haptics), local recommendation engine with Usage Access import, productivity (weather, calendar, clock/date, battery, alarms/timers, notes, contacts, action cards, dashboard), profiles (Default, Work, Study, Personal, Minimal, custom).

## Milestone 4 (complete in code)
Privacy dashboard, permission audit, data deletion, biometric/device-credential gate, encrypted backup/restore with validation, summary, rollback and undo, profile import/export, 23-category settings with search, per-section reset, configuration validation, diagnostics, performance page, onboarding (6 steps), splash, monochrome icon, release signing from env/keystore.properties, release workflow, documentation set.

## Not done / not verified (honest list)
- **Nothing has been compiled or run.** No unit test has been executed. No device/emulator testing on any Android version or OEM; `docs/COMPATIBILITY.md` lists expectations only.
- Gradle modules: six `core:*` modules exist; feature areas (home, drawer, settings, ...) are packages inside `:app`, not separate modules. No Navigation Compose (overlay state instead).
- Widgets move with step buttons, not drag. Icon-pack masks (`iconmask`) are not applied.
- Accessibility: content descriptions on icons and 48dp-ish targets were applied but no TalkBack audit was run. Security review was by reading only; no dependency vulnerability scan was run.
- Instrumentation tests: only HOME-registration. No UI/flow tests.
- No signed release exists: signing keys are not available to the author. See `docs/SIGNING.md`.
- Database v2 uses destructive migration from v1 (the earlier test build): launcher data resets once on upgrade.
