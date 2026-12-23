package com.aethryon.launcher.domain

enum class GestureType(val title: String, val surface: String) {
    TAP("Single tap", "Empty home space"),
    DOUBLE_TAP("Double tap", "Empty home space"),
    LONG_PRESS("Long press", "Empty home space"),
    SWIPE_UP("Swipe up", "Home"),
    SWIPE_DOWN("Swipe down", "Home"),
    SWIPE_LEFT("Swipe left", "Home"),
    SWIPE_RIGHT("Swipe right", "Home"),
    TWO_FINGER_SWIPE_UP("Two-finger swipe up", "Home"),
    TWO_FINGER_SWIPE_DOWN("Two-finger swipe down", "Home"),
    PINCH_IN("Pinch in", "Home"),
    PINCH_OUT("Pinch out", "Home"),
    ITEM_SWIPE_UP("Swipe up on an app or shortcut", "Home items"),
    FOLDER_SWIPE_UP("Swipe up on a folder", "Home folders")
}

/** Gesture -> action mapping. Actions are plain strings so they persist easily. */
object GestureEngine {
    const val NONE = "NONE"

    val defaults: Map<GestureType, String> = mapOf(
        GestureType.TAP to NONE,
        GestureType.DOUBLE_TAP to NONE,
        GestureType.LONG_PRESS to "HOME_MENU",
        GestureType.SWIPE_UP to "OPEN_DRAWER",
        GestureType.SWIPE_DOWN to "OPEN_SEARCH",
        GestureType.SWIPE_LEFT to NONE,
        GestureType.SWIPE_RIGHT to NONE,
        GestureType.TWO_FINGER_SWIPE_UP to "OPEN_QUICK_PANEL",
        GestureType.TWO_FINGER_SWIPE_DOWN to "OPEN_NOTIFICATIONS",
        GestureType.PINCH_IN to "OPEN_LAYOUTS",
        GestureType.PINCH_OUT to NONE,
        GestureType.ITEM_SWIPE_UP to "ITEM_MENU",
        GestureType.FOLDER_SWIPE_UP to "OPEN_ITEM"
    )

    /** Actions without parameters, in display order. */
    val simpleActions: List<Pair<String, String>> = listOf(
        NONE to "Do nothing",
        "OPEN_DRAWER" to "Open app drawer",
        "OPEN_SEARCH" to "Open search",
        "OPEN_SETTINGS" to "Open Aethryon settings",
        "OPEN_QUICK_PANEL" to "Open quick panel",
        "OPEN_WIDGET_PANEL" to "Open widget panel",
        "OPEN_DASHBOARD" to "Open dashboard",
        "OPEN_NOTIFICATIONS" to "Open notification panel",
        "OPEN_LAYOUTS" to "Open layout picker",
        "HOME_MENU" to "Open home screen menu",
        "NEXT_PAGE" to "Next home page",
        "PREV_PAGE" to "Previous home page",
        "ITEM_MENU" to "Item menu (item gestures only)",
        "OPEN_ITEM" to "Open item (item gestures only)"
    )

    fun resolve(overrides: Map<String, String>): Map<GestureType, String> =
        GestureType.values().associateWith { overrides[it.name] ?: defaults.getValue(it) }

    fun encode(map: Map<String, String>): String =
        map.entries.joinToString("\n") { it.key + "\t" + it.value.replace("\n", " ").replace("\t", " ") }

    fun decode(s: String?): Map<String, String> {
        if (s.isNullOrBlank()) return emptyMap()
        val out = LinkedHashMap<String, String>()
        for (line in s.split("\n")) {
            val i = line.indexOf('\t')
            if (i > 0) out[line.substring(0, i)] = line.substring(i + 1)
        }
        return out
    }

    fun conflicts(resolved: Map<GestureType, String>): List<String> {
        val out = ArrayList<String>()
        val active = resolved.filter { it.value != NONE }
        active.entries.groupBy { it.value }
            .filter { (a, l) -> l.size > 1 && a != "ITEM_MENU" && a != "OPEN_ITEM" }
            .forEach { (_, l) -> out += "Same action on: " + l.joinToString(", ") { it.key.title } }
        if (resolved[GestureType.TAP] != NONE && resolved[GestureType.DOUBLE_TAP] != NONE)
            out += "Single tap waits for the double-tap timeout because both are assigned."
        listOf(GestureType.SWIPE_LEFT, GestureType.SWIPE_RIGHT).filter { resolved[it] != NONE }.forEach {
            out += "${it.title} is also used to change pages in the Classic layout; there the page swipe wins."
        }
        return out
    }

    fun parts(action: String): Pair<String, String> {
        val i = action.indexOf(':')
        return if (i < 0) action to "" else action.substring(0, i) to action.substring(i + 1)
    }

    fun describe(action: String, appLabel: (String) -> String?): String {
        val (kind, arg) = parts(action)
        return when (kind) {
            "APP" -> "Open app: " + (appLabel(arg) ?: "unavailable")
            "URL" -> "Open website: $arg"
            "SYS" -> "System setting: " + (SystemSettings.entries.firstOrNull { it.action == arg }?.name ?: arg)
            "SHORTCUT" -> "App shortcut"
            "LAYOUT" -> "Switch layout: $arg"
            "FOLDER" -> "Open folder"
            else -> simpleActions.firstOrNull { it.first == action }?.second ?: action
        }
    }
}
