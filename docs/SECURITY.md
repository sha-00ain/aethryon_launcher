# Security notes

Review by code reading and CI tooling; no external penetration test.

**Exported components:** `MainActivity` (HOME/LAUNCHER, required), `PinShortcutActivity` (accepts only `CONFIRM_PIN_SHORTCUT`, validates through `LauncherApps.getPinItemRequest`), `AethryonNotificationService` (protected by `BIND_NOTIFICATION_LISTENER_SERVICE`). Nothing else is exported.
**Data:** `allowBackup=false`; local database and DataStore only; no cleartext traffic (HTTPS only); notification text never persisted.
**Backup import:** format, version, SHA-256 checksum and structure are validated before any write; encrypted backups use AES-256-GCM with PBKDF2-SHA256 (120k iterations) and fail closed on a wrong password or tampering; imported themes/profiles are clamped on load; imported fonts are test-loaded before use.
**Intents:** user-defined actions are explicit user choices (open app/URL/system setting); nothing is executed silently. The calculator is a hand-written parser, never an evaluator.
**Authentication:** optional biometric/device-credential gate for settings, backup and hidden apps; relocks when the activity stops.
**Dependencies:** Dependabot (Gradle and Actions, weekly), GitHub dependency graph submission and PR dependency review run from `.github/workflows/security.yml`. Results appear in the repository's Security tab; they have not been inspected by the author.
