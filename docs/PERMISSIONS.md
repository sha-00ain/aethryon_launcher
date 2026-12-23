# Permissions

None are required to use the launcher. Optional ones are requested only when you enable the feature.

| Permission | Why | When requested |
|---|---|---|
| Notification listener access (special) | Dots, counts, previews | You open Notifications settings and grant it. Never enabled automatically |
| `READ_CONTACTS` | Contact search | Enabling contact search |
| `READ_CALENDAR` | Upcoming events | Enabling calendar on the dashboard |
| `READ_MEDIA_*` / `READ_EXTERNAL_STORAGE` (<= API 32) | Media file search | Enabling file search |
| `PACKAGE_USAGE_STATS` (special) | Better suggestions | You grant Usage Access |
| `INTERNET` | Optional weather via open-meteo.com | Used only when weather is enabled |
| `EXPAND_STATUS_BAR` | Open the notification shade from a gesture | Install-time, normal permission |
| `USE_BIOMETRIC` | Protect settings/backup/hidden apps | Install-time, normal permission |

Aethryon never requests location. Hiding an app inside Aethryon does not hide it from Android settings or other launchers.
