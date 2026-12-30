# Status

## Latest
The previous drop built successfully in CI (you reported only the dependency-review action failing). The UI/UX waves W1 and W2-part-1 in this drop are unbuilt: expect a few compile errors, send the Summary block.

## What is verified
- The `:core:*` modules compiled in GitHub Actions (CI log from the previous push). Nothing else has been compiled or run by the author: the `:features:*` modules and `:app` were last compiled before the module split and the fixes in this drop, so expect a few compile errors on the first run; paste the CI log and they get fixed.
- No unit test, instrumented test, device or emulator has been run by the author.

## Implemented
Milestones 1-4 as in the README, plus (this drop): Gradle modules for features (shared, home, drawer, settings-ui, onboarding), Navigation Compose for all settings screens, drag-to-move and drag-to-resize widgets, icon-pack `iconmask` support, TalkBack actions/labels/targets and a contrast checker, real Room migration 1->2 with schema export, signing helper script and a clearly labeled debug-signed release fallback, Dependabot/dependency-graph/dependency-review, emulator CI for API 26/29/33/34, instrumented tests (database, launch smoke, HOME registration).

## Still not done (cannot be done from the author's environment)
- Physical-device and OEM testing (Xiaomi, Samsung, Pixel, OnePlus, OPPO, Vivo, Realme), TalkBack walkthrough, measured performance numbers. The emulator workflow and the in-app Performance page exist to collect them.
- A properly signed release: needs *your* keystore (`scripts/make-keystore.sh`, `docs/SIGNING.md`).
- Reading the output of the dependency scans: they run on GitHub; results are in the Security tab.
- Migration test 1->2: needs the v1 schema JSON, which was never exported. The v2 schema will be exported on the first build; commit it for future migration tests.
- Known behavior limits: file search sees media only; app shortcuts need Aethryon as default launcher; widgets drag within one page; the notification-shade gesture uses a non-SDK call that some devices block.
