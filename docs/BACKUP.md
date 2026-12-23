# Backup and restore

Settings > Backup and restore. A backup is one file (`.json`, or `.aethbak` when encrypted with a password; AES-256-GCM, PBKDF2-SHA256).

Included: preferences, home pages, positions, folders, dock, gestures, search configuration, themes, icon settings and per-app icon metadata, categories, hidden apps, labels, aliases, profiles. Optional: notes and contact shortcuts. Not included: app data, custom icon image files, widget contents.

Restore shows a summary first (missing apps, widgets, icon packs) and can be cancelled. Validation (format, version, checksum, structure) happens before anything is written; the database is replaced in one transaction and preferences in one atomic edit. A pre-restore copy is kept so **Undo last restore** works. If applying fails, the previous setup is put back automatically.

Widgets cannot move between installs: restored widgets show "unavailable" with a **Rebind** button that re-adds the same widget provider.
