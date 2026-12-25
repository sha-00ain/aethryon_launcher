# Compatibility

**Status: expected behavior from code and public Android documentation. The author had no device. The emulator workflow (`instrumented.yml`, API 26/29/33/34) is set up to give real evidence; until it has run green and you have tried physical devices, treat this as expectation, not verification.**

| Android | Notes |
|---|---|
| 8 / 9 (API 26-28) | Minimum. Role-based default-launcher request unavailable: opens Home settings instead. No dynamic colors, no blur, no settings panels. |
| 10 / 11 | `RoleManager` default-launcher request. Scoped storage limits file search to MediaStore. Package visibility needs `<queries>` (declared). |
| 12 / 13 | Dynamic colors, blur option. Notification runtime permission applies to apps, not the listener. Media permissions (`READ_MEDIA_*`) on 13+. |
| 14 / 15+ | Foreground restrictions respected (no background services). Target SDK 35. |

**OEM areas to verify:** default-launcher selection flow, widget binding prompt (`ACTION_APPWIDGET_BIND`), notification-listener survival in the background, auto-start/battery restrictions, and the status-bar expand call (non-SDK; falls back with a message). Manufacturers to cover: Xiaomi/Redmi/POCO, Samsung, Pixel, OnePlus, OPPO, Vivo, Realme.
