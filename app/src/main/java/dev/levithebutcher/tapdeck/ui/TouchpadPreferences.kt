package dev.levithebutcher.tapdeck.ui

import android.content.SharedPreferences
import androidx.core.content.edit

enum class TouchpadTapAction(val label: String) {
    LEFT_CLICK("Left Click"),
    RIGHT_CLICK("Right Click"),
    DOUBLE_CLICK("Double Click"),
    MIDDLE_CLICK("Middle Click"),
    DISABLE("Disable"),
}

enum class TouchpadDragMode(val label: String) {
    DOUBLE_TAP_DRAG("Double-Tap & Drag"),
    LONG_PRESS_DRAG("Long-Press & Drag"),
    DISABLE("Disable"),
}

enum class TouchpadThreeFingerTapAction(val label: String) {
    MIDDLE_CLICK("Middle Click"),
    PLAY_PAUSE("Play / Pause"),
    DISABLE("Disable"),
}

enum class TouchpadThreeFingerSwipeAction(val label: String) {
    ALT_TAB("Alt + Tab"),
    BROWSER_NAV("Back / Forward"),
    WINDOW_DESKTOP("Task View / Desktop"),
    DISABLE("Disable"),
}

enum class TouchpadShortcut(val label: String) {
    PASTE("Paste"),
    COPY("Copy"),
    CUT("Cut"),
    UNDO("Undo"),
    SELECT_ALL("Select All"),
    ALT_TAB("Alt+Tab"),
    DESKTOP("Desktop"),
    FIND("Find"),
    ESC("Esc"),
    LOCK_PC("Lock PC"),
}

data class TouchpadConfig(
    val singleTap: TouchpadTapAction = TouchpadTapAction.LEFT_CLICK,
    val doubleTap: TouchpadTapAction = TouchpadTapAction.RIGHT_CLICK,
    val dragMode: TouchpadDragMode = TouchpadDragMode.DOUBLE_TAP_DRAG,
    val twoFingerScrollEnabled: Boolean = true,
    val naturalScroll: Boolean = false,
    val twoFingerTap: TouchpadTapAction = TouchpadTapAction.RIGHT_CLICK,
    val pinchToZoomEnabled: Boolean = true,
    val threeFingerTap: TouchpadThreeFingerTapAction = TouchpadThreeFingerTapAction.MIDDLE_CLICK,
    val threeFingerSwipeH: TouchpadThreeFingerSwipeAction = TouchpadThreeFingerSwipeAction.ALT_TAB,
    val threeFingerSwipeV: TouchpadThreeFingerSwipeAction = TouchpadThreeFingerSwipeAction.WINDOW_DESKTOP,
    val portraitShortcuts: Set<TouchpadShortcut> = setOf(
        TouchpadShortcut.PASTE,
        TouchpadShortcut.COPY,
        TouchpadShortcut.UNDO,
        TouchpadShortcut.ALT_TAB,
        TouchpadShortcut.DESKTOP,
        TouchpadShortcut.ESC,
    ),
)

private const val PREF_SINGLE_TAP = "tp_single_tap"
private const val PREF_DOUBLE_TAP = "tp_double_tap"
private const val PREF_DRAG_MODE = "tp_drag_mode"
private const val PREF_TWO_FINGER_SCROLL = "tp_two_finger_scroll"
private const val PREF_NATURAL_SCROLL = "tp_natural_scroll"
private const val PREF_TWO_FINGER_TAP = "tp_two_finger_tap"
private const val PREF_PINCH_ZOOM = "tp_pinch_zoom"
private const val PREF_THREE_FINGER_TAP = "tp_three_finger_tap"
private const val PREF_THREE_FINGER_SWIPE_H = "tp_three_finger_swipe_h"
private const val PREF_THREE_FINGER_SWIPE_V = "tp_three_finger_swipe_v"
private const val PREF_PORTRAIT_SHORTCUTS = "tp_portrait_shortcuts"

fun loadTouchpadConfig(prefs: SharedPreferences): TouchpadConfig {
    val defaultConfig = TouchpadConfig()
    val shortcutsRaw = prefs.getStringSet(PREF_PORTRAIT_SHORTCUTS, null)
    val shortcuts = if (shortcutsRaw == null) {
        defaultConfig.portraitShortcuts
    } else {
        shortcutsRaw.mapNotNullTo(linkedSetOf()) { name ->
            TouchpadShortcut.entries.firstOrNull { it.name == name }
        }
    }
    return TouchpadConfig(
        singleTap = enumOrDefault(prefs.getString(PREF_SINGLE_TAP, null), defaultConfig.singleTap),
        doubleTap = enumOrDefault(prefs.getString(PREF_DOUBLE_TAP, null), defaultConfig.doubleTap),
        dragMode = enumOrDefault(prefs.getString(PREF_DRAG_MODE, null), defaultConfig.dragMode),
        twoFingerScrollEnabled = prefs.getBoolean(PREF_TWO_FINGER_SCROLL, defaultConfig.twoFingerScrollEnabled),
        naturalScroll = prefs.getBoolean(PREF_NATURAL_SCROLL, defaultConfig.naturalScroll),
        twoFingerTap = enumOrDefault(prefs.getString(PREF_TWO_FINGER_TAP, null), defaultConfig.twoFingerTap),
        pinchToZoomEnabled = prefs.getBoolean(PREF_PINCH_ZOOM, defaultConfig.pinchToZoomEnabled),
        threeFingerTap = enumOrDefault(prefs.getString(PREF_THREE_FINGER_TAP, null), defaultConfig.threeFingerTap),
        threeFingerSwipeH = enumOrDefault(prefs.getString(PREF_THREE_FINGER_SWIPE_H, null), defaultConfig.threeFingerSwipeH),
        threeFingerSwipeV = enumOrDefault(prefs.getString(PREF_THREE_FINGER_SWIPE_V, null), defaultConfig.threeFingerSwipeV),
        portraitShortcuts = shortcuts,
    )
}

fun updateOneFingerSingleTap(prefs: SharedPreferences, action: TouchpadTapAction): TouchpadConfig {
    val current = loadTouchpadConfig(prefs)
    val pairedDoubleTap = when (action) {
        TouchpadTapAction.LEFT_CLICK -> TouchpadTapAction.RIGHT_CLICK
        TouchpadTapAction.RIGHT_CLICK -> TouchpadTapAction.LEFT_CLICK
        else -> current.doubleTap
    }
    prefs.edit {
        putString(PREF_SINGLE_TAP, action.name)
        putString(PREF_DOUBLE_TAP, pairedDoubleTap.name)
    }
    return current.copy(singleTap = action, doubleTap = pairedDoubleTap)
}

fun updateOneFingerDoubleTap(prefs: SharedPreferences, action: TouchpadTapAction): TouchpadConfig {
    val current = loadTouchpadConfig(prefs)
    val pairedSingleTap = when (action) {
        TouchpadTapAction.LEFT_CLICK -> TouchpadTapAction.RIGHT_CLICK
        TouchpadTapAction.RIGHT_CLICK -> TouchpadTapAction.LEFT_CLICK
        else -> current.singleTap
    }
    prefs.edit {
        putString(PREF_SINGLE_TAP, pairedSingleTap.name)
        putString(PREF_DOUBLE_TAP, action.name)
    }
    return current.copy(singleTap = pairedSingleTap, doubleTap = action)
}

fun saveTouchpadConfig(prefs: SharedPreferences, config: TouchpadConfig) {
    prefs.edit {
        putString(PREF_SINGLE_TAP, config.singleTap.name)
        putString(PREF_DOUBLE_TAP, config.doubleTap.name)
        putString(PREF_DRAG_MODE, config.dragMode.name)
        putBoolean(PREF_TWO_FINGER_SCROLL, config.twoFingerScrollEnabled)
        putBoolean(PREF_NATURAL_SCROLL, config.naturalScroll)
        putString(PREF_TWO_FINGER_TAP, config.twoFingerTap.name)
        putBoolean(PREF_PINCH_ZOOM, config.pinchToZoomEnabled)
        putString(PREF_THREE_FINGER_TAP, config.threeFingerTap.name)
        putString(PREF_THREE_FINGER_SWIPE_H, config.threeFingerSwipeH.name)
        putString(PREF_THREE_FINGER_SWIPE_V, config.threeFingerSwipeV.name)
        putStringSet(PREF_PORTRAIT_SHORTCUTS, config.portraitShortcuts.mapTo(linkedSetOf()) { it.name })
    }
}

private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, fallback: T): T {
    if (raw == null) return fallback
    return enumValues<T>().firstOrNull { it.name == raw } ?: fallback
}
