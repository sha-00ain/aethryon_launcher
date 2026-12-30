# Changelog

## Unreleased (UI/UX upgrade waves)
- Modern tile-style settings, redesigned drawer, search pill, At a Glance, page effects, infinite scroll, folder covers/previews, badge styles, dock slots, 12x12 grid, night schedule, predictive back. See docs/REFERENCE_FEATURES.md.

## 1.0.0 (release candidate)
- Milestone 1: foundation, real HOME integration, home engine, Minimal layout, four layouts with migration.
- Milestone 2: drawer, universal search, gestures and shortcuts, widget hosting, notifications, quick panel.
- Milestone 3: theme engine, icon customization and packs, animation engine, local intelligence, productivity tools and profiles.
- Milestone 4: privacy dashboard and authentication, backup/restore, 23-category settings with search, performance page, onboarding, splash, release build and CI.

Database schema v2 with a real 1->2 migration (data from the pre-release test build is kept). Settings screens use Navigation Compose; features are Gradle modules; widgets can be moved and resized by dragging; icon pack masks are applied; accessibility pass; security scanning and emulator CI added.
