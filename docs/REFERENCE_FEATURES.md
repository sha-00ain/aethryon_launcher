# Reference launcher inventory and Aethryon status

Goal: Aethryon holds the useful behavior of Niagara, Nova, Smart Launcher, Pixel Launcher, Action Launcher and Microsoft Launcher in one app, with its own original design and code.

**Method and limits.** Lists come from the launchers' public descriptions, reviews and release notes, and from general knowledge; items marked (?) are less certain and should be checked against the real app. Behavior and features are reimplemented from scratch. Aethryon does not copy anyone's source code, artwork, icons, wording, trademarks or paid assets, and it cannot use cloud services that belong to other companies (Bing/Google feeds, Microsoft account sync, Nova/Action cloud features). Where a feature depends on such a service, the entry says what local, account-free version Aethryon offers instead.

**Status codes.** DONE = already in Aethryon. W1 = added in this drop. W2/W3/W4/W5 = scheduled wave (see bottom). LIMIT = Android or legal limit; the alternative is written next to it.

## 1. Niagara Launcher (minimal, one-handed)
| Feature | Status |
|---|---|
| Single-column alphabetical app list | DONE (Minimal layout, A-Z drawer) |
| Fast alphabet slider along the edge, letter bubble, haptic ticks | W1 (drawer A-Z) |
| Favorites pinned at the bottom, big readable text | DONE |
| Everything reachable with the thumb (bottom-weighted layout) | DONE (Minimal), W2 (bottom-search/"reach" mode for all layouts) |
| Notification dots / counts / previews | DONE |
| Notification panel on home (swipe to dismiss, reply?) (?) | W2 (home notification card with swipe-dismiss; no inline reply: Android does not allow it without the listener's reply action, planned with `RemoteInput` when exposed) |
| Clock, date, weather on home | DONE (clock/date/info strip, At a Glance W1) |
| Media "now playing" controls on home | W3 (needs notification-access media sessions) |
| Hide apps, search apps and web | DONE |
| Gestures (double tap, swipes) incl. lock screen | DONE (gesture engine); lock-screen action W3 via an optional accessibility service (LIMIT: needs user-enabled service) |
| Icon packs, custom fonts, text size | DONE |
| Swipe actions on favorites (shortcuts/widgets per app) | W2 |
| Smooth, restrained animation | W1 (spring press feedback, animated lists), W2 (shared-element open) |

## 2. Nova Launcher (deep customization)
| Feature | Status |
|---|---|
| Desktop grid up to 12x12 (rows/columns), subgrid snapping | PARTIAL: 3-8 x 3-6 now; W2 raises limits and adds subgrid positioning |
| Icon size, label size, label lines, label color, icon layout padding | PARTIAL (size, label size, padding); W2 label lines/colors, width/height padding |
| Infinite scroll, scroll indicator styles | W1 infinite scroll; W2 indicator styles (dots, line, number, off) |
| Desktop transition effects | W1 (zoom, fade, stack, cube, flip); W2 (tablet, cube-inside, carousel) |
| Wallpaper scrolling toggle, fullscreen/immersive, status-bar and nav-bar styling | W2 |
| Dock: pages, icon count, transparency, background, size, swipe-up actions | PARTIAL (transparency, background, size, top dock); W2 dock pages and icons-per-page |
| Folders: preview styles (fan, grid, stack, none), backgrounds, sizes, animation, "cover" icon | PARTIAL (shapes, background); W1 cover folders; W2 preview styles and folder open animations |
| Drawer: grid size, styles, A-Z fast scroll, card background, tabs/groups, hide apps, search bar position, swipe-up/down open, scroll loop | PARTIAL; W1 tabs, suggestions; W2 card/background styles, groups editor (folders and tabs), search bar position, drawer open style (swipe, button, both) |
| Notification badges: dots, numeric, dynamic color, position, size | PARTIAL (dot/count); W2 style, position, size, color |
| Gestures and per-icon swipe actions (swipe up on icon, pinch, two-finger, double-tap) | DONE (engine) + W2 per-icon swipe action editor |
| Night mode / dark mode scheduling | W2 (follow system, schedule, sunrise/sunset needs location: LIMIT, manual times offered) |
| Backup/restore, import from other launchers | DONE (backup); W3 import of Nova-style layouts is not possible (proprietary format): LIMIT, offer "rebuild from installed apps" |
| Widget options (overlap, resize, padding), Sesame-style search | PARTIAL (resize, padding); W3 overlap |
| Icon themes/packs, adaptive icons, shape overrides | DONE |
| Hide apps, rename icons, per-icon edit | DONE |
| Lock desktop, undo/redo? (?) | DONE |
| Search bar styles (position, color, logo, shape) | W1 pill shape/position; W2 colors, logo-less, voice button |

## 3. Smart Launcher (auto categories, adaptive)
| Feature | Status |
|---|---|
| Automatic app categories as drawer tabs (and custom tabs) | W1 (Tabs drawer mode, auto + custom categories) |
| Adaptive theme from wallpaper (light/dark, accent) | PARTIAL (dynamic colors on 12+); W3 wallpaper-palette extraction below Android 12 |
| Home screen "clock + weather + date" widget block | DONE (info strip) + W1 At a Glance |
| Smart search bar (apps, contacts, web, calculator, unit conversions (?), shortcuts) | DONE; W3 unit/currency conversion (currency needs network: offered as optional) |
| "Today" page (news, calendar, tasks, notes (?)) | DONE (dashboard); W4 feed page left of the home pages |
| Dock with notification badges, adaptive icons, icon pack support | DONE |
| Tab/category editing (rename, hide, reorder), drawer card style | DONE (categories) ; W2 tab bar styling |
| Gestures (double tap to lock, swipe) | DONE; lock W3 |
| Hidden / protected apps, app locking (?) | DONE (hidden, optional biometric gate for hidden list); W3 per-app biometric lock inside Aethryon |
| Quick access "recent apps" and "frequent apps" | DONE (drawer views, quick panel, suggestions) |
| Pro: locked widgets, extra themes, icon shape change | DONE (all free) |

## 4. Pixel Launcher (stock Android feel)
| Feature | Status |
|---|---|
| At a Glance (date, weather, events, alerts) | W1 (date, weather, next event, low battery) |
| Pill search bar with voice/lens entry points | W1 pill; voice/lens are Google features: LIMIT (voice via system `ACTION_VOICE_SEARCH` planned W2) |
| Predicted apps row in the drawer and dock | W1 (drawer), W2 (dock suggestions row) |
| Swipe-up drawer with smooth, interactive open | PARTIAL; W2 interactive drag-to-open with follow-the-finger |
| Themed (monochrome) icons following wallpaper | W3 (uses apps' monochrome layers on Android 13+; fallback tint) |
| App shortcuts and widgets from a long-press menu | DONE |
| Notification dots and long-press notification preview | DONE |
| Private space / locked space for apps (Android 15+) (?) | LIMIT: Aethryon cannot create Android's private space; offers hidden + biometric-gated apps |
| Home grid options, icon size, search in apps, double-tap to sleep | PARTIAL; lock action W3 |
| Smooth gesture navigation integration, predictive back | W2 (`enableOnBackInvokedCallback`, predictive-back animation for overlays) |
| Recents integration | LIMIT: recents belongs to the system; Aethryon cannot replace it |

## 5. Action Launcher (Quick gestures, Material You)
| Feature | Status |
|---|---|
| Covers (folder-like icons: tap opens the app, swipe opens the folder) | W1 (folder covers) |
| Shutters (swipe up on an icon to show a widget) | W3 |
| Quickbar (top search bar with Google Now style cards and shortcuts) | PARTIAL (search pill); W3 Quickbar suggestions (recent contacts, apps) |
| Quickdrawer (alphabet sidebar drawer, scroll to a letter) | DONE with W1 improvements |
| Quickpage (swipe/hold on page dot to jump to a widget page) | W2 |
| Quicktheme (colors derived from wallpaper) | PARTIAL (dynamic colors); W3 |
| Adaptive icon shapes, icon-pack support | DONE |
| Quicksettings: pill/rounded dock, Quickbar and dock transparency | PARTIAL; W2 |
| Gestures on the dock and the home screen | DONE |
| Pixel-style At a Glance clone | W1 |

## 6. Microsoft Launcher (feed and productivity)
| Feature | Status |
|---|---|
| Feed page (news, calendar, tasks, notes, documents, weather) | PARTIAL: dashboard has calendar, notes, weather, contacts, usage; W4 swipeable feed page with RSS news (user-chosen sources, no account), local tasks, pinned documents |
| Bing wallpaper of the day | NO (Bing service). W4 local alternative: wallpaper rotation from a user-chosen folder or a free image source with attribution |
| Account sync of settings/notes/to-dos, "Continue on PC" | NO (Microsoft account). Local encrypted backup remains |
| Gestures, dock, hidden apps, grid and icon size, icon packs, backup | DONE |
| Themes: dark/light/auto, accent colors, wallpaper-based | DONE |
| Search (device, web) with recent searches | DONE |
| Quick notes / sticky notes, to-do | DONE (notes); W4 tasks with due dates and reminders |
| Digital wellbeing / screen-time cards | W4 (usage-access based, local) |
| Customizable feed card order and visibility | DONE (dashboard cards order/toggle) |
| Badges, notification counts | DONE |

## Cross-cutting UI/UX standards (applies to everything)
Spring-based motion that respects reduced-motion; consistent Material 3 tokens; tile-style settings with icons and search; 48dp targets; TalkBack actions; predictive back (W2); edge-to-edge; no jank on scroll (lazy lists with stable keys and item animations, W1).

## Waves
- **W1 (this drop):** modern tile-style settings with icons and pill search; drawer redesign (pill filter, suggestions row, tabs mode, alphabet slider with bubble and haptics, item animations); press feedback; search pill and At a Glance on home; desktop transition effects; infinite scroll; folder covers; page-dots semantics.
- **W2 (Nova depth, Pixel polish, Niagara reach):** grid up to 12x12 and subgrid, label lines/colors, indicator styles, dock pages, folder preview styles and animations, drawer card styles/groups/search position/open style, badge styles, per-icon swipe editor, night-mode schedule, predictive back, interactive drawer drag, notification card with swipe-dismiss, immersive/status-bar options, Quickpage.
- **W3 (Action, Smart, accessibility service):** optional accessibility service for lock screen, notification shade, quick settings, recents, screenshot, power menu; Shutters; Quickbar suggestions; media controls card; themed monochrome icons; widget overlap; conversions in search; per-app biometric lock.
- **W4 (Microsoft feed):** swipeable feed page, RSS reader, tasks with reminders, pinned documents, screen-time cards, wallpaper rotation.
- **W5:** performance pass using the measurements from real devices, test hardening from CI feedback.

## Progress log
**W1 (done in code, awaiting your build):** tile-style settings with icons and pill search; drawer pill filter, suggested row, Tabs mode, alphabet slider with bubble and haptics, animated lists; press feedback; search pill and At a Glance; desktop transitions (zoom, fade, stack, cube, flip); infinite scroll; folder covers.

**W2 part 1 (done in code, awaiting your build):** grid up to 12x12; dock slots 3-7; label lines 1-2; page indicator styles (dots, line, number, none) with tap-to-jump (Quickpage-style); notification badge style, position, size and color; night schedule (dark between chosen hours); predictive back (overlay shrinks while you drag back); swipe-to-dismiss for notifications in the quick panel; folder preview styles (grid, fan, stack, single); voice button on the search pill.

**W2 still to do:** subgrid snapping, label colors, dock pages, folder open animations, drawer card styles and groups editor, drawer search bar at bottom, drawer open style, per-icon swipe-action editor, interactive drag-to-open drawer, immersive/status-bar options, dock suggestions row, shared-element app open.
