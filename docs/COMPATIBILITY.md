# Compatibility

**Status: expected behavior from the code and public Android documentation. The author's environment had no emulator or device, so none of this has been verified on hardware. Verify before release.**

| Android | Notes |
|---|---|
| 8 / 9 (API 26-28) | Minimum. Role-based default-launcher request unavailable: opens Home settings instead. No dynamic colors, no blur, no settings panels. |
| 10 / 11 | `RoleManager` default-launcher request. Scoped storage limits file search to MediaStore. Package visibility needs `<queries>` (declared). |
| 12 / 13 | Dynamic colors, blur option. Notification runtime permission applies to apps, not the listener. Media permissions (`READ_MEDIA_*`) on 13+. |
| 14 / 15+ | Foreground restrictions respected (no background services). Target SDK 35. |

**OEM areas to verify:** default-launcher selection flow, widget binding prompt (`ACTION_APPWIDGET_BIND`), notification-listener survival in the background, auto-start/battery restrictions, and the status-bar expand call (non-SDK; falls back with a message). Manufacturers to cover: Xiaomi/Redmi/POCO, Samsung, Pixel, OnePlus, OPPO, Vivo, Realme.
