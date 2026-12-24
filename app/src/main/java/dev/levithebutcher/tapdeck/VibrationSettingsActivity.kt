package dev.levithebutcher.tapdeck

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import dev.levithebutcher.tapdeck.ui.SettingsCardGroup
import dev.levithebutcher.tapdeck.ui.SettingsItemData
import dev.levithebutcher.tapdeck.ui.theme.MyApplicationTheme

class VibrationSettingsActivity : TapDeckActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val sharedPrefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
            MyApplicationTheme {
                var appHaptics by remember {
                    mutableStateOf(sharedPrefs.getBoolean("haptics_enabled", true))
                }
                var touchpadVibration by remember {
                    mutableStateOf(sharedPrefs.getBoolean("touchpad_vibration_enabled", true))
                }
                var phoneKeyboardVibration by remember {
                    mutableStateOf(
                        sharedPrefs.getBoolean("phone_keyboard_vibration_enabled", appHaptics),
                    )
                }
                var gamepadVibration by remember {
                    mutableStateOf(sharedPrefs.getBoolean("gamepad_vibration_enabled", true))
                }

                val scrollBehavior =
                    TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

                Scaffold(
                    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
                    topBar = {
                        LargeTopAppBar(
                            title = { Text("Vibration") },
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
                            title = "Panels & Controls",
                            items = listOf(
                                SettingsItemData(
                                    title = "App & General Haptics",
                                    subtitle = "Buttons, toggles, and general UI feedback",
                                    icon = {
                                        Icon(
                                            Icons.Default.Vibration,
                                            null,
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    },
                                    action = {
                                        Switch(
                                            checked = appHaptics,
                                            onCheckedChange = {
                                                appHaptics = it
                                                sharedPrefs.edit { putBoolean("haptics_enabled", it) }
                                            },
                                        )
                                    },
                                ),
                                SettingsItemData(
                                    title = "Touchpad & Multimedia",
                                    subtitle = "Clicks, scroll, and remote feedback",
                                    icon = {
                                        Icon(
                                            Icons.Default.Mouse,
                                            null,
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    },
                                    action = {
                                        Switch(
                                            checked = touchpadVibration,
                                            onCheckedChange = {
                                                touchpadVibration = it
                                                sharedPrefs.edit {
                                                    putBoolean("touchpad_vibration_enabled", it)
                                                }
                                            },
                                        )
                                    },
                                ),
                                SettingsItemData(
                                    title = "Phone Keyboard",
                                    subtitle = "Keypress vibration in Phone Keyboard mode",
                                    icon = {
                                        Icon(
                                            Icons.Default.Keyboard,
                                            null,
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    },
                                    action = {
                                        Switch(
                                            checked = phoneKeyboardVibration,
                                            onCheckedChange = {
                                                phoneKeyboardVibration = it
                                                sharedPrefs.edit {
                                                    putBoolean("phone_keyboard_vibration_enabled", it)
                                                }
                                            },
                                        )
                                    },
                                ),
                                SettingsItemData(
                                    title = "Gamepad",
                                    subtitle = "Controller button press vibration",
                                    icon = {
                                        Icon(
                                            Icons.Default.Gamepad,
                                            null,
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    },
                                    action = {
                                        Switch(
                                            checked = gamepadVibration,
                                            onCheckedChange = {
                                                gamepadVibration = it
                                                sharedPrefs.edit {
                                                    putBoolean("gamepad_vibration_enabled", it)
                                                }
                                            },
                                        )
                                    },
                                ),
                            ),
                        )
                        Spacer(Modifier.height(32.dp))
                    }
                }
            }
        }
    }
}
