package dev.levithebutcher.tapdeck

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Pinch
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import dev.levithebutcher.tapdeck.ui.SettingsCardGroup
import dev.levithebutcher.tapdeck.ui.SettingsItemData
import dev.levithebutcher.tapdeck.ui.TouchpadDragMode
import dev.levithebutcher.tapdeck.ui.TouchpadShortcut
import dev.levithebutcher.tapdeck.ui.TouchpadTapAction
import dev.levithebutcher.tapdeck.ui.TouchpadThreeFingerSwipeAction
import dev.levithebutcher.tapdeck.ui.TouchpadThreeFingerTapAction
import dev.levithebutcher.tapdeck.ui.loadTouchpadConfig
import dev.levithebutcher.tapdeck.ui.saveTouchpadConfig
import dev.levithebutcher.tapdeck.ui.theme.MyApplicationTheme
import dev.levithebutcher.tapdeck.ui.updateOneFingerDoubleTap
import dev.levithebutcher.tapdeck.ui.updateOneFingerSingleTap

class TouchpadSettingsActivity : TapDeckActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val sharedPrefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
            MyApplicationTheme {
                var config by remember { mutableStateOf(loadTouchpadConfig(sharedPrefs)) }
                var activeDialog by remember { mutableStateOf<String?>(null) }
                val scrollBehavior =
                    TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

                Scaffold(
                    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
                    topBar = {
                        LargeTopAppBar(
                            title = { Text("Touchpad") },
                            navigationIcon = {
                                IconButton(onClick = { finish() }) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = getString(R.string.ui_back),
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.largeTopAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                titleContentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            scrollBehavior = scrollBehavior,
                        )
                    },
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        Spacer(Modifier.height(8.dp))

                        SettingsCardGroup(
                            title = "1-Finger Taps & Drag",
                            items = listOf(
                                SettingsItemData(
                                    title = "1-Finger Tap",
                                    subtitle = config.singleTap.label,
                                    icon = { Icon(Icons.Default.TouchApp, null, tint = MaterialTheme.colorScheme.primary) },
                                    onClick = { activeDialog = "single_tap" },
                                ),
                                SettingsItemData(
                                    title = "1-Finger Double-Tap",
                                    subtitle = config.doubleTap.label,
                                    icon = { Icon(Icons.Default.TouchApp, null, tint = MaterialTheme.colorScheme.primary) },
                                    onClick = { activeDialog = "double_tap" },
                                ),
                                SettingsItemData(
                                    title = "Drag & Select Mode",
                                    subtitle = config.dragMode.label,
                                    icon = { Icon(Icons.Default.PanTool, null, tint = MaterialTheme.colorScheme.primary) },
                                    onClick = { activeDialog = "drag_mode" },
                                ),
                            ),
                        )

                        SettingsCardGroup(
                            title = "2-Finger Gestures",
                            items = listOf(
                                SettingsItemData(
                                    title = "2-Finger Scroll",
                                    subtitle = "Drag with two fingers to scroll",
                                    icon = { Icon(Icons.Default.SwapVert, null, tint = MaterialTheme.colorScheme.primary) },
                                    action = {
                                        Switch(
                                            checked = config.twoFingerScrollEnabled,
                                            onCheckedChange = {
                                                config = config.copy(twoFingerScrollEnabled = it)
                                                saveTouchpadConfig(sharedPrefs, config)
                                            },
                                        )
                                    },
                                ),
                                SettingsItemData(
                                    title = "Natural Scroll Direction",
                                    subtitle = "Reverse scroll direction like macOS/mobile",
                                    icon = { Icon(Icons.Default.SwapVert, null, tint = MaterialTheme.colorScheme.primary) },
                                    action = {
                                        Switch(
                                            checked = config.naturalScroll,
                                            onCheckedChange = {
                                                config = config.copy(naturalScroll = it)
                                                saveTouchpadConfig(sharedPrefs, config)
                                            },
                                        )
                                    },
                                ),
                                SettingsItemData(
                                    title = "2-Finger Tap",
                                    subtitle = config.twoFingerTap.label,
                                    icon = { Icon(Icons.Default.Mouse, null, tint = MaterialTheme.colorScheme.primary) },
                                    onClick = { activeDialog = "two_finger_tap" },
                                ),
                                SettingsItemData(
                                    title = "Pinch-to-Zoom",
                                    subtitle = "Send Ctrl + Wheel on two-finger pinch",
                                    icon = { Icon(Icons.Default.Pinch, null, tint = MaterialTheme.colorScheme.primary) },
                                    action = {
                                        Switch(
                                            checked = config.pinchToZoomEnabled,
                                            onCheckedChange = {
                                                config = config.copy(pinchToZoomEnabled = it)
                                                saveTouchpadConfig(sharedPrefs, config)
                                            },
                                        )
                                    },
                                ),
                            ),
                        )

                        SettingsCardGroup(
                            title = "3-Finger Gestures",
                            items = listOf(
                                SettingsItemData(
                                    title = "3-Finger Tap",
                                    subtitle = config.threeFingerTap.label,
                                    icon = { Icon(Icons.Default.TouchApp, null, tint = MaterialTheme.colorScheme.primary) },
                                    onClick = { activeDialog = "three_finger_tap" },
                                ),
                                SettingsItemData(
                                    title = "3-Finger Swipe Left / Right",
                                    subtitle = config.threeFingerSwipeH.label,
                                    icon = { Icon(Icons.Default.Swipe, null, tint = MaterialTheme.colorScheme.primary) },
                                    onClick = { activeDialog = "three_finger_h" },
                                ),
                                SettingsItemData(
                                    title = "3-Finger Swipe Up / Down",
                                    subtitle = config.threeFingerSwipeV.label,
                                    icon = { Icon(Icons.Default.Swipe, null, tint = MaterialTheme.colorScheme.primary) },
                                    onClick = { activeDialog = "three_finger_v" },
                                ),
                            ),
                        )

                        SettingsCardGroup(
                            title = "Portrait Upper-Space Shortcuts",
                            items = TouchpadShortcut.entries.map { shortcut ->
                                val enabled = shortcut in config.portraitShortcuts
                                SettingsItemData(
                                    title = shortcut.label,
                                    subtitle = if (enabled) "Shown above Portrait touchpad" else "Hidden",
                                    action = {
                                        Checkbox(
                                            checked = enabled,
                                            onCheckedChange = { checked ->
                                                val next = if (checked) {
                                                    config.portraitShortcuts + shortcut
                                                } else {
                                                    config.portraitShortcuts - shortcut
                                                }
                                                config = config.copy(portraitShortcuts = next)
                                                saveTouchpadConfig(sharedPrefs, config)
                                            },
                                        )
                                    },
                                    onClick = {
                                        val next = if (enabled) {
                                            config.portraitShortcuts - shortcut
                                        } else {
                                            config.portraitShortcuts + shortcut
                                        }
                                        config = config.copy(portraitShortcuts = next)
                                        saveTouchpadConfig(sharedPrefs, config)
                                    },
                                )
                            },
                        )

                        Spacer(Modifier.height(32.dp))
                    }
                }

                when (activeDialog) {
                    "single_tap" -> OptionPickerDialog(
                        title = "1-Finger Tap",
                        options = TouchpadTapAction.entries,
                        selected = config.singleTap,
                        labelOf = { it.label },
                        onSelect = {
                            config = updateOneFingerSingleTap(sharedPrefs, it)
                            activeDialog = null
                        },
                        onDismiss = { activeDialog = null },
                    )
                    "double_tap" -> OptionPickerDialog(
                        title = "1-Finger Double-Tap",
                        options = TouchpadTapAction.entries,
                        selected = config.doubleTap,
                        labelOf = { it.label },
                        onSelect = {
                            config = updateOneFingerDoubleTap(sharedPrefs, it)
                            activeDialog = null
                        },
                        onDismiss = { activeDialog = null },
                    )
                    "drag_mode" -> OptionPickerDialog(
                        title = "Drag & Select Mode",
                        options = TouchpadDragMode.entries,
                        selected = config.dragMode,
                        labelOf = { it.label },
                        onSelect = {
                            config = config.copy(dragMode = it)
                            saveTouchpadConfig(sharedPrefs, config)
                            activeDialog = null
                        },
                        onDismiss = { activeDialog = null },
                    )
                    "two_finger_tap" -> OptionPickerDialog(
                        title = "2-Finger Tap",
                        options = TouchpadTapAction.entries,
                        selected = config.twoFingerTap,
                        labelOf = { it.label },
                        onSelect = {
                            config = config.copy(twoFingerTap = it)
                            saveTouchpadConfig(sharedPrefs, config)
                            activeDialog = null
                        },
                        onDismiss = { activeDialog = null },
                    )
                    "three_finger_tap" -> OptionPickerDialog(
                        title = "3-Finger Tap",
                        options = TouchpadThreeFingerTapAction.entries,
                        selected = config.threeFingerTap,
                        labelOf = { it.label },
                        onSelect = {
                            config = config.copy(threeFingerTap = it)
                            saveTouchpadConfig(sharedPrefs, config)
                            activeDialog = null
                        },
                        onDismiss = { activeDialog = null },
                    )
                    "three_finger_h" -> OptionPickerDialog(
                        title = "3-Finger Swipe Left / Right",
                        options = listOf(
                            TouchpadThreeFingerSwipeAction.ALT_TAB,
                            TouchpadThreeFingerSwipeAction.BROWSER_NAV,
                            TouchpadThreeFingerSwipeAction.DISABLE,
                        ),
                        selected = config.threeFingerSwipeH,
                        labelOf = { it.label },
                        onSelect = {
                            config = config.copy(threeFingerSwipeH = it)
                            saveTouchpadConfig(sharedPrefs, config)
                            activeDialog = null
                        },
                        onDismiss = { activeDialog = null },
                    )
                    "three_finger_v" -> OptionPickerDialog(
                        title = "3-Finger Swipe Up / Down",
                        options = listOf(
                            TouchpadThreeFingerSwipeAction.WINDOW_DESKTOP,
                            TouchpadThreeFingerSwipeAction.DISABLE,
                        ),
                        selected = config.threeFingerSwipeV,
                        labelOf = { it.label },
                        onSelect = {
                            config = config.copy(threeFingerSwipeV = it)
                            saveTouchpadConfig(sharedPrefs, config)
                            activeDialog = null
                        },
                        onDismiss = { activeDialog = null },
                    )
                }
            }
        }
    }
}

@Composable
private fun <T> OptionPickerDialog(
    title: String,
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                options.forEach { option ->
                    androidx.compose.foundation.layout.Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = option == selected,
                            onClick = { onSelect(option) },
                        )
                        TextButton(onClick = { onSelect(option) }) {
                            Text(labelOf(option))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}
