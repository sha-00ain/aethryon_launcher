# Accessibility

Implemented: content descriptions and click/long-click labels on app icons and cells; home items expose TalkBack custom actions (open, actions menu, remove) so no drag is needed; switches are `toggleable` with the Switch role; interactive rows are at least 48dp tall; decorative page dots are hidden from TalkBack; text scale (80-140%) via density font scale; reduced-motion setting plus respect for the system animation scale; a contrast checker with one-tap fix in Themes; all gestures have non-gesture equivalents (buttons, menus).

To verify on a device (not done by the author): TalkBack walkthrough of onboarding, home, drawer, search and settings; Switch Access/keyboard traversal; largest system font size; high-contrast themes.
