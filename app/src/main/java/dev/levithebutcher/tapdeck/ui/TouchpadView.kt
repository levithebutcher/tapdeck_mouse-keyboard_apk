package dev.levithebutcher.tapdeck.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.content.Intent
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.levithebutcher.tapdeck.TouchpadSettingsActivity
import dev.levithebutcher.tapdeck.bluetooth.BluetoothKeyboardManager
import dev.levithebutcher.tapdeck.bluetooth.ConsumerControl
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.core.content.edit
import dev.levithebutcher.tapdeck.R
import dev.levithebutcher.tapdeck.QuickCycleActivity
import dev.levithebutcher.tapdeck.data.KeyboardThemeRepository
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class TrackpadButtonMode(val displayName: String) {
    CLICKPAD("Clickpad"),
    TWO_BUTTONS("2-Button L/R"),
    THREE_BUTTONS("3-Button L/M/R")
}

@SuppressLint("MissingPermission")
@OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
fun TouchpadView(
    btManager: BluetoothKeyboardManager,
    onClose: () -> Unit,
    launchMode: Int,
    onModeChange: (Int) -> Unit,
    sharedPrefs: SharedPreferences,
    caseBrush: Brush,
    isLandscape: Boolean = false,
    onToggleLandscape: () -> Unit = {},
) {
    val resourceContext = androidx.compose.ui.platform.LocalContext.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    // Preferences & Config States
    var buttonMode by remember { mutableStateOf(TrackpadButtonMode.CLICKPAD) }
    var showNumpadLed by rememberSaveable { mutableStateOf(false) }
    var isVibrationEnabled by remember {
        mutableStateOf(sharedPrefs.getBoolean("touchpad_vibration_enabled", true))
    }
    var sensitivity by remember {
        mutableFloatStateOf(sharedPrefs.getFloat("touchpad_sensitivity", 1.5f))
    }
    var scrollSensitivity by remember {
        mutableFloatStateOf(sharedPrefs.getFloat("touchpad_scroll_sensitivity", 1.0f))
    }
    var modifierPosition by remember {
        mutableStateOf(
            TouchpadModifierPosition.fromPreference(
                sharedPrefs.getString(TOUCHPAD_MODIFIER_POSITION_PREFERENCE, null),
            ),
        )
    }
    var touchpadConfig by remember {
        mutableStateOf(loadTouchpadConfig(sharedPrefs))
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, sharedPrefs) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                touchpadConfig = loadTouchpadConfig(sharedPrefs)
                isVibrationEnabled = sharedPrefs.getBoolean("touchpad_vibration_enabled", true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val keyboardTheme = remember(context) { KeyboardThemeRepository(context).selectedTheme() }
    // Haptic buzz function using Android's Vibrator
    @Suppress("DEPRECATION")
    val triggerVibration = { milliseconds: Long ->
        if (isVibrationEnabled) {
            try {
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                vibrator?.vibrate(VibrationEffect.createOneShot(milliseconds, VibrationEffect.DEFAULT_AMPLITUDE))
            } catch (_: Exception) {
                // Fail-safe catch for security/hardware vibration errors
            }
        }
    }

    // Capture standard top-row numeric inputs for keyboard emulation
    val simulateKeyPress = { keyCode: Int, isPress: Boolean ->
        scope.launch {
            if (isPress) {
                triggerVibration(15)
                btManager.sendKey(keyCode, true)
            } else {
                btManager.sendKey(keyCode, false)
            }
        }
        Unit
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(caseBrush)
            .systemBarsPadding()
            .testTag("touchpad_view_root")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            
            // 1. Unified PanelTopBar
            PanelTopBar(
                btManager = btManager,
                onClose = onClose,
                launchMode = launchMode,
                onModeChange = onModeChange,
                sharedPrefs = sharedPrefs,
                modeLabel = resourceContext.getString(R.string.ui_touchpad_mode),
                modeIcon = Icons.Default.Mouse,
                closeTestTag = "exit_touchpad_btn",
                modeButtonTestTag = "touchpad_mode_cycle_btn",
                middleContent = {
                    PanelTopBarPill(
                        onClick = {
                            context.startActivity(Intent(context, TouchpadSettingsActivity::class.java))
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Customize Touchpad",
                            tint = Color.White,
                            modifier = Modifier.size(12.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Gestures",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White.copy(alpha = 0.15f))
                            .clickable {
                                modifierPosition = modifierPosition.next()
                                sharedPrefs.edit {
                                    putString(
                                        TOUCHPAD_MODIFIER_POSITION_PREFERENCE,
                                        modifierPosition.preferenceValue,
                                    )
                                }
                                triggerVibration(15)
                            }
                            .padding(horizontal = 8.dp)
                            .testTag("touchpad_modifier_position"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Default.Keyboard, resourceContext.getString(R.string.ui_modifier_key_position), tint = Color.White, modifier = Modifier.size(12.dp))
                        Text(
                            modifierPosition.displayName,
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White.copy(alpha = 0.15f))
                            .clickable {
                                showNumpadLed = !showNumpadLed
                                triggerVibration(30)
                            }
                            .padding(horizontal = 8.dp)
                            .testTag("led_numpad_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (showNumpadLed) {
                            Icon(
                                imageVector = Icons.Default.Dialpad,
                                contentDescription = resourceContext.getString(R.string.ui_led_pad),
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                        } else {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_dialpad_off),
                                contentDescription = resourceContext.getString(R.string.ui_led_pad),
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Text(
                            text = resourceContext.getString(R.string.ui_numpad),
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Button Partition Mode selector
                    Row(
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White.copy(alpha = 0.15f))
                            .clickable {
                                val values = TrackpadButtonMode.entries
                                val nextMode = values[(buttonMode.ordinal + 1) % values.size]
                                buttonMode = nextMode
                                triggerVibration(15)
                            }
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mouse,
                            contentDescription = resourceContext.getString(R.string.ui_button_mode),
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = buttonMode.displayName,
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Mouse Sensitivity pill rotation (1.0x, 1.5x, 2.0x, 2.5x)
                    Row(
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White.copy(alpha = 0.15f))
                            .clickable {
                                val currentSens = nextTouchpadSpeed(sensitivity)
                                sensitivity = currentSens
                                sharedPrefs.edit { putFloat("touchpad_sensitivity", currentSens) }
                                triggerVibration(15)
                            }
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Speed,
                            contentDescription = resourceContext.getString(R.string.ui_sensitivity),
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "${sensitivity}x",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Scroll Speed pill rotation (1.0x, 1.5x, 2.0x, 2.5x)
                    Row(
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White.copy(alpha = 0.15f))
                            .clickable {
                                val currentScroll = nextTouchpadSpeed(scrollSensitivity)
                                scrollSensitivity = currentScroll
                                sharedPrefs.edit { putFloat("touchpad_scroll_sensitivity", currentScroll) }
                                triggerVibration(15)
                            }
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardDoubleArrowUp,
                            contentDescription = resourceContext.getString(R.string.ui_scroll_speed_title),
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "${scrollSensitivity}x",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                rightContent = {
                    // Pinned Orientation Toggle (Portrait / Landscape) - always visible on far right
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isLandscape) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.22f))
                            .clickable { onToggleLandscape() }
                            .testTag("touchpad_orientation_toggle"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isLandscape) Icons.Default.StayCurrentPortrait else Icons.Default.ScreenRotation,
                            contentDescription = if (isLandscape) "Switch to Portrait" else "Switch to Landscape",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                },
            )

            // 2. Portrait Upper-Space Shortcuts + Large Glass-like Centered Touchpad Surface
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                if (!isLandscape && touchpadConfig.portraitShortcuts.isNotEmpty()) {
                    PortraitShortcutsGrid(
                        shortcuts = TouchpadShortcut.entries.filter { it in touchpadConfig.portraitShortcuts },
                        onShortcutClick = { shortcut ->
                            triggerVibration(18)
                            executeTouchpadShortcut(
                                context = context,
                                scope = scope,
                                btManager = btManager,
                                shortcut = shortcut,
                            )
                        },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .fillMaxHeight(0.46f)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .then(if (isLandscape) Modifier.fillMaxHeight() else Modifier.fillMaxHeight(0.52f))
                        .padding(horizontal = if (isLandscape) 24.dp else 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                if (modifierPosition == TouchpadModifierPosition.LEFT) {
                    TouchpadModifierRail(
                        modifier = Modifier.width(72.dp).fillMaxHeight(),
                        rightHandKeys = false,
                        theme = keyboardTheme,
                        btManager = btManager,
                        triggerVibration = triggerVibration,
                    )
                }

                // Glass panel plate backing container with high-end polished styling
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .shadow(
                            elevation = 4.dp,
                            shape = RoundedCornerShape(10.dp),
                            spotColor = Color.Black.copy(alpha = 0.5f),
                            ambientColor = Color.Black
                        )
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF1E1E1E))
                        .border(1.5.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                        .testTag("glass_touch_surface")
                ) {
                    
                    // Gesture and move touch capture layer
                    TouchGestureLayer(
                        btManager = btManager,
                        sensitivity = sensitivity,
                        scrollSensitivity = scrollSensitivity,
                        buttonMode = buttonMode,
                        triggerVibration = triggerVibration,
                        showNumpadLed = showNumpadLed,
                        config = touchpadConfig,
                    )

                    // Asus-Style backlit LED number keyboard overlay (absolutely drawn over the trackpad background area)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showNumpadLed,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(if (buttonMode != TrackpadButtonMode.CLICKPAD) 0.82f else 1f)
                                    .padding(12.dp)
                            ) {
                                NumpadLedGrid(onKeyPress = simulateKeyPress)
                            }
                    }
                }

                if (modifierPosition == TouchpadModifierPosition.RIGHT) {
                    TouchpadModifierRail(
                        modifier = Modifier.width(72.dp).fillMaxHeight(),
                        rightHandKeys = true,
                        theme = keyboardTheme,
                        btManager = btManager,
                        triggerVibration = triggerVibration,
                    )
                }
            }
            }
        }
    }
}

@Composable
private fun TouchpadModifierRail(
    modifier: Modifier,
    rightHandKeys: Boolean,
    theme: KeyboardThemeDefinition,
    btManager: BluetoothKeyboardManager,
    triggerVibration: (Long) -> Unit,
) {
    val keys = if (rightHandKeys) {
        listOf("Ctrl" to 0xE4, "Shift" to 0xE5, "Alt" to 0xE6, "Meta" to 0xE7)
    } else {
        listOf("Ctrl" to 0xE0, "Shift" to 0xE1, "Alt" to 0xE2, "Meta" to 0xE3)
    }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        keys.forEach { (label, keyCode) ->
            MechanicalModifierKey(
                label = label,
                keyCode = keyCode,
                style = if (label == "Meta") theme.accentStyle else theme.modifierStyle,
                btManager = btManager,
                triggerVibration = triggerVibration,
            )
        }
    }
}

@Composable
private fun MechanicalModifierKey(
    label: String,
    keyCode: Int,
    style: KeyboardKeyStyle,
    btManager: BluetoothKeyboardManager,
    triggerVibration: (Long) -> Unit,
) {
    var isPressed by remember { mutableStateOf(false) }
    DisposableEffect(btManager, keyCode) {
        onDispose {
            if (isPressed) btManager.sendKey(keyCode, false)
        }
    }
    KeyCap(
        legend = label,
        shiftedLegend = "",
        width = 68.dp,
        height = 68.dp,
        isPressed = isPressed,
        keyBgColor = Color(style.backgroundArgb),
        legendColor = Color(style.legendArgb),
        legendScale = style.legendScale,
        baseUnitWidth = 68.dp,
        modifier = Modifier.pointerInput(keyCode) {
            detectTapGestures(
                onPress = {
                    isPressed = true
                    triggerVibration(12)
                    btManager.sendKey(keyCode, true)
                    try {
                        tryAwaitRelease()
                    } finally {
                        btManager.sendKey(keyCode, false)
                        isPressed = false
                    }
                },
            )
        },
    )
}

@Composable
fun NumpadLedGrid(onKeyPress: (Int, Boolean) -> Unit) {
    val getKeyCode: (String) -> Int = { char ->
        when (char) {
            "1" -> 0x1E
            "2" -> 0x1F
            "3" -> 0x20
            "4" -> 0x21
            "5" -> 0x22
            "6" -> 0x23
            "7" -> 0x24
            "8" -> 0x25
            "9" -> 0x26
            "0" -> 0x27
            "." -> 0x37
            "/" -> 0x38
            "*" -> 0x25
            "-" -> 0x2D
            "+" -> 0x2E
            "⌫" -> 0x2A
            "Enter" -> 0x28
            "%" -> 0x22
            "=" -> 0x2E
            else -> 0x2C
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp, vertical = 8.dp)
        ) {
            val cols = listOf(
                listOf("7", "4", "1", "0"),
                listOf("8", "5", "2", "."),
                listOf("9", "6", "3", "%"),
                listOf("/", "*", "-", "+")
            )
            
            cols.forEach { col ->
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    col.forEach { char ->
                        var isPressed by remember { mutableStateOf(false) }
                        val animatedAlpha by animateFloatAsState(
                            targetValue = if (isPressed) 0.2f else 0.0f,
                            animationSpec = tween(durationMillis = if (isPressed) 50 else 150),
                            label = "fill_anim"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = animatedAlpha))
                                .pointerInput(char) {
                                    detectTapGestures(
                                        onPress = {
                                            isPressed = true
                                            onKeyPress(getKeyCode(char), true)
                                            tryAwaitRelease()
                                            isPressed = false
                                            onKeyPress(getKeyCode(char), false)
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = char,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Light,
                                fontFamily = FontFamily.SansSerif
                            )
                        }
                    }
                }
            }
            
            // 5th Column (Backspace, Enter, =)
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                val keys5th = listOf(
                    "⌫" to 2f,
                    "Enter" to 1f,
                    "=" to 1f
                )
                keys5th.forEach { (char, weight) ->
                    var isPressed by remember { mutableStateOf(false) }
                    val animatedAlpha by animateFloatAsState(
                        targetValue = if (isPressed) 0.2f else 0.0f,
                        animationSpec = tween(durationMillis = if (isPressed) 50 else 150),
                        label = "fill_anim"
                    )
                    Box(
                        modifier = Modifier
                            .weight(weight)
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = animatedAlpha))
                            .pointerInput(char) {
                                detectTapGestures(
                                    onPress = {
                                        isPressed = true
                                        onKeyPress(getKeyCode(char), true)
                                        tryAwaitRelease()
                                        isPressed = false
                                        onKeyPress(getKeyCode(char), false)
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) { 
                        Text(
                            text = char,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            fontSize = if (char == "Enter") 12.sp else 16.sp,
                            fontWeight = FontWeight.Light,
                            fontFamily = FontFamily.SansSerif
                        )
                    }
                }
            }
        }

        val lineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.15f)
        // Draw intersecting background lines (grid)
        androidx.compose.foundation.Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp, vertical = 8.dp)
        ) {
            val strokeParams = 1.dp.toPx()
            
            // 4 vertical lines (1/5, 2/5, 3/5, 4/5)
            for (i in 1..4) {
                val x = size.width * (i / 5f)
                drawLine(
                    color = lineColor,
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = strokeParams
                )
            }
            // 3 horizontal lines (1/4, 2/4, 3/4)
            for (i in 1..3) {
                val y = size.height * (i / 4f)
                val endX = if (i == 1) size.width * (4f / 5f) else size.width
                drawLine(
                    color = lineColor,
                    start = Offset(0f, y),
                    end = Offset(endX, y),
                    strokeWidth = strokeParams
                )
            }
        }
    }
}

@Composable
fun TouchGestureLayer(
    btManager: BluetoothKeyboardManager,
    sensitivity: Float,
    scrollSensitivity: Float,
    buttonMode: TrackpadButtonMode,
    triggerVibration: (Long) -> Unit,
    showNumpadLed: Boolean,
    config: TouchpadConfig = TouchpadConfig(),
) {
    // Tracking points and states for reliable swipe gesture translation
    val scope = rememberCoroutineScope()
    var lastActivePointerId by remember { mutableStateOf<PointerId?>(null) }
    var accumulatedX by remember { mutableFloatStateOf(0f) }
    var accumulatedY by remember { mutableFloatStateOf(0f) }
    var lastPointX by remember { mutableFloatStateOf(0f) }
    var lastPointY by remember { mutableFloatStateOf(0f) }

    // Multi-touch tracking
    var isTwoFingerActive by remember { mutableStateOf(false) }
    var lastTwoFingerY by remember { mutableFloatStateOf(0f) }
    var lastTwoFingerDistance by remember { mutableFloatStateOf(0f) }
    var accumulatedScrollY by remember { mutableFloatStateOf(0f) }
    var accumulatedPinch by remember { mutableFloatStateOf(0f) }
    var isThreeFingerActive by remember { mutableStateOf(false) }
    var threeFingerStartX by remember { mutableFloatStateOf(0f) }
    var threeFingerStartY by remember { mutableFloatStateOf(0f) }
    var threeFingerSwipeHandled by remember { mutableStateOf(false) }
    var longPressDragJob by remember { mutableStateOf<Job?>(null) }
    var longPressDragActive by remember { mutableStateOf(false) }

    // Tap tracking
    val pointerDownInfo = remember { mutableMapOf<PointerId, Pair<Long, Offset>>() }
    var maxPointersInTap by remember { mutableIntStateOf(0) }
    val gestureScope = rememberCoroutineScope()
    val currentVibration by rememberUpdatedState(triggerVibration)
    val currentConfig by rememberUpdatedState(config)

    val executeTapAction: (TouchpadTapAction) -> Unit = remember(btManager, gestureScope) {
        { action ->
            when (action) {
                TouchpadTapAction.LEFT_CLICK -> gestureScope.launch {
                    btManager.sendMouseReport(1, 0, 0, 0)
                    delay(16L)
                    btManager.sendMouseReport(0, 0, 0, 0)
                }
                TouchpadTapAction.RIGHT_CLICK -> gestureScope.launch {
                    btManager.sendMouseReport(2, 0, 0, 0)
                    delay(16L)
                    btManager.sendMouseReport(0, 0, 0, 0)
                }
                TouchpadTapAction.DOUBLE_CLICK -> gestureScope.launch {
                    btManager.sendMouseReport(1, 0, 0, 0)
                    delay(16L)
                    btManager.sendMouseReport(0, 0, 0, 0)
                    delay(28L)
                    btManager.sendMouseReport(1, 0, 0, 0)
                    delay(16L)
                    btManager.sendMouseReport(0, 0, 0, 0)
                }
                TouchpadTapAction.MIDDLE_CLICK -> gestureScope.launch {
                    btManager.sendMouseReport(4, 0, 0, 0)
                    delay(16L)
                    btManager.sendMouseReport(0, 0, 0, 0)
                }
                TouchpadTapAction.DISABLE -> Unit
            }
        }
    }

    val tapDrag = remember(btManager, sensitivity, scrollSensitivity, buttonMode, showNumpadLed, config) {
        TouchpadTapDragGesture(
            gestureScope,
            sendButton = { btManager.sendMouseReport(it, 0, 0, 0) },
            vibrate = { currentVibration(it) },
            onSingleClick = { executeTapAction(currentConfig.singleTap) },
            onDoubleClick = { executeTapAction(currentConfig.doubleTap) },
        )
    }

    // Rate limiting to prevent Bluetooth L2CAP packet flooding
    var lastReportTime by remember { mutableLongStateOf(0L) }

    // Visual pointer (touchpad thumb) tracking states
    var isTouchActive by remember { mutableStateOf(false) }
    var activeTouchPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var touchCount by remember { mutableIntStateOf(0) }
    var activeMouseButton by remember { mutableStateOf<Byte>(0) }

    DisposableEffect(btManager, tapDrag) {
        onDispose {
            tapDrag.cancel()
            // Pointer cancellation (mode change, rotation, backgrounding) must never strand a host button down.
            btManager.sendMouseReport(0, 0, 0, 0)
        }
    }

    val density = androidx.compose.ui.platform.LocalDensity.current
    val thumbActiveAlpha by animateFloatAsState(
        targetValue = if (isTouchActive && !showNumpadLed) 0.85f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "thumbAlpha"
    )
    val thumbScale by animateFloatAsState(
        targetValue = if (touchCount >= 2) 0.78f else (if (isTouchActive) 0.88f else 1.0f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh),
        label = "thumbScale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(sensitivity, scrollSensitivity, buttonMode, showNumpadLed) {
                val tapSlopPx = TouchpadGesturePolicy.TAP_SLOP_DP.dp.toPx()
                try {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val changes = event.changes

                        if (showNumpadLed) {
                            isTouchActive = false
                            touchCount = 0
                            continue
                        }

                        // Determine active pointers
                        val pressedChanges = changes.filter { it.pressed }
                        val downCount = pressedChanges.size
                        touchCount = downCount
                        isTouchActive = downCount > 0
                        activeTouchPoints = pressedChanges.map { it.position }
                        if (downCount > maxPointersInTap) {
                            maxPointersInTap = downCount
                        }

                        // 1. Process Down Events for Taps
                        changes.forEach { change ->
                            if (change.pressed && !change.previousPressed) {
                                pointerDownInfo[change.id] = change.uptimeMillis to change.position
                                
                                if (pointerDownInfo.size == 1) {
                                    if (currentConfig.dragMode == TouchpadDragMode.DOUBLE_TAP_DRAG) {
                                        tapDrag.down(change.uptimeMillis, change.position.x, change.position.y)
                                    } else if (currentConfig.dragMode == TouchpadDragMode.LONG_PRESS_DRAG) {
                                        longPressDragJob?.cancel()
                                        val startPos = change.position
                                        longPressDragJob = gestureScope.launch {
                                            delay(400L)
                                            val currentInfo = pointerDownInfo[change.id]
                                            if (currentInfo != null && pointerDownInfo.size == 1) {
                                                longPressDragActive = true
                                                currentVibration(20)
                                                btManager.sendMouseReport(1, 0, 0, 0)
                                            }
                                        }
                                    }
                                } else {
                                    tapDrag.cancel()
                                    longPressDragJob?.cancel()
                                    if (longPressDragActive) {
                                        longPressDragActive = false
                                        btManager.sendMouseReport(0, 0, 0, 0)
                                    }
                                }
                            }
                        }

                        if (downCount == 1) {
                            isTwoFingerActive = false
                            isThreeFingerActive = false
                            accumulatedScrollY = 0f
                            val pointer = changes.first { it.pressed }
                            
                            if (lastActivePointerId != pointer.id || !pointer.previousPressed) {
                                lastActivePointerId = pointer.id
                                accumulatedX = 0f
                                accumulatedY = 0f
                                lastPointX = pointer.position.x
                                lastPointY = pointer.position.y
                            } else {
                                val startPos = pointerDownInfo[pointer.id]?.second
                                if (startPos != null) {
                                    val dx0 = pointer.position.x - startPos.x
                                    val dy0 = pointer.position.y - startPos.y
                                    if (!longPressDragActive && dx0 * dx0 + dy0 * dy0 > tapSlopPx * tapSlopPx) {
                                        longPressDragJob?.cancel()
                                    }
                                }
                                accumulatedX += (pointer.position.x - lastPointX) * sensitivity
                                accumulatedY += (pointer.position.y - lastPointY) * sensitivity

                                val now = System.currentTimeMillis()
                                if (now - lastReportTime >= 10L) {
                                    val sendX = accumulatedX.roundToInt().coerceIn(-127, 127)
                                    val sendY = accumulatedY.roundToInt().coerceIn(-127, 127)

                                    if (sendX != 0 || sendY != 0) {
                                        if (longPressDragActive || tapDrag.move()) {
                                            btManager.sendMouseReport(1, sendX.toByte(), sendY.toByte(), 0)
                                        } else {
                                            btManager.sendMouseReport(activeMouseButton, sendX.toByte(), sendY.toByte(), 0)
                                        }
                                        accumulatedX -= sendX
                                        accumulatedY -= sendY
                                        lastReportTime = now
                                    }
                                }

                                lastPointX = pointer.position.x
                                lastPointY = pointer.position.y
                            }

                            if (!pointer.previousPressed) {
                                val touchYVal = pointer.position.y
                                val touchXVal = pointer.position.x
                                val height = size.height
                                val width = size.width

                                if (buttonMode != TrackpadButtonMode.CLICKPAD && touchYVal > height * 0.82f && !tapDrag.isArmed) {
                                    triggerVibration(25)
                                    val btnMask = when (buttonMode) {
                                        TrackpadButtonMode.TWO_BUTTONS -> {
                                            if (touchXVal < width / 2f) 1 else 2
                                        }
                                        TrackpadButtonMode.THREE_BUTTONS -> {
                                            when {
                                                touchXVal < width * 0.35f -> 1
                                                touchXVal < width * 0.65f -> 4
                                                else -> 2
                                            }
                                        }
                                        TrackpadButtonMode.CLICKPAD -> 1
                                    }
                                    activeMouseButton = btnMask.toByte()
                                    btManager.sendMouseReport(btnMask.toByte(), 0, 0, 0)
                                }
                            }

                        } else if (downCount == 2) {
                            isThreeFingerActive = false
                            val pressedList = changes.filter { it.pressed }
                            if (pressedList.size == 2) {
                                val p0 = pressedList[0].position
                                val p1 = pressedList[1].position
                                val currentYAverage = (p0.y + p1.y) / 2f
                                val currentDistance = kotlin.math.hypot(p0.x - p1.x, p0.y - p1.y)
                                if (!isTwoFingerActive) {
                                    isTwoFingerActive = true
                                    accumulatedScrollY = 0f
                                    accumulatedPinch = 0f
                                    lastTwoFingerY = currentYAverage
                                    lastTwoFingerDistance = currentDistance
                                } else {
                                    val deltaDist = currentDistance - lastTwoFingerDistance
                                    lastTwoFingerDistance = currentDistance
                                    accumulatedPinch += deltaDist

                                    val pinchStep = 55f
                                    if (currentConfig.pinchToZoomEnabled && kotlin.math.abs(accumulatedPinch) >= pinchStep) {
                                        val zoomDir = if (accumulatedPinch > 0f) 1 else -1
                                        accumulatedPinch = 0f
                                        accumulatedScrollY = 0f
                                        scope.launch {
                                            btManager.sendKey(0xE0, true) // Left Ctrl
                                            btManager.sendMouseReport(0, 0, 0, zoomDir.toByte())
                                            delay(16L)
                                            btManager.sendKey(0xE0, false)
                                        }
                                    } else if (currentConfig.twoFingerScrollEnabled) {
                                        val scrollDir = if (currentConfig.naturalScroll) -1f else 1f
                                        accumulatedScrollY += (currentYAverage - lastTwoFingerY) * 0.06f * scrollSensitivity * scrollDir
                                        val now = System.currentTimeMillis()
                                        if (now - lastReportTime >= 10L) {
                                            val sendScroll = accumulatedScrollY.roundToInt().coerceIn(-127, 127)
                                            if (sendScroll != 0) {
                                                btManager.sendMouseReport(0, 0, 0, sendScroll.toByte())
                                                accumulatedScrollY -= sendScroll
                                                lastReportTime = now
                                            }
                                        }
                                    }
                                    lastTwoFingerY = currentYAverage
                                }
                            }
                        } else if (downCount >= 3) {
                            isTwoFingerActive = false
                            val pressedList = changes.filter { it.pressed }
                            val avgX = pressedList.map { it.position.x }.average().toFloat()
                            val avgY = pressedList.map { it.position.y }.average().toFloat()
                            if (!isThreeFingerActive) {
                                isThreeFingerActive = true
                                threeFingerStartX = avgX
                                threeFingerStartY = avgY
                                threeFingerSwipeHandled = false
                            } else if (!threeFingerSwipeHandled) {
                                val dx = avgX - threeFingerStartX
                                val dy = avgY - threeFingerStartY
                                val swipeThreshold = 48.dp.toPx()
                                if (kotlin.math.abs(dx) > swipeThreshold || kotlin.math.abs(dy) > swipeThreshold) {
                                    threeFingerSwipeHandled = true
                                    currentVibration(20)
                                    if (kotlin.math.abs(dx) >= kotlin.math.abs(dy)) {
                                        when (currentConfig.threeFingerSwipeH) {
                                            TouchpadThreeFingerSwipeAction.ALT_TAB -> scope.launch {
                                                sendKeyCombo(btManager, 0xE2, 0x2B) // Alt + Tab
                                            }
                                            TouchpadThreeFingerSwipeAction.BROWSER_NAV -> scope.launch {
                                                val arrow = if (dx > 0f) 0x4F else 0x50 // Alt + Right / Left
                                                sendKeyCombo(btManager, 0xE2, arrow)
                                            }
                                            else -> Unit
                                        }
                                    } else {
                                        if (currentConfig.threeFingerSwipeV == TouchpadThreeFingerSwipeAction.WINDOW_DESKTOP) {
                                            scope.launch {
                                                if (dy < 0f) {
                                                    sendKeyCombo(btManager, 0xE3, 0x2B) // Win + Tab
                                                } else {
                                                    sendKeyCombo(btManager, 0xE3, 0x07) // Win + D
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            isTwoFingerActive = false
                            isThreeFingerActive = false
                            lastActivePointerId = null
                            
                            val sendX = accumulatedX.roundToInt().coerceIn(-127, 127)
                            val sendY = accumulatedY.roundToInt().coerceIn(-127, 127)
                            if (sendX != 0 || sendY != 0) {
                                if (tapDrag.move()) {
                                    btManager.sendMouseReport(1, sendX.toByte(), sendY.toByte(), 0)
                                } else {
                                    btManager.sendMouseReport(activeMouseButton, sendX.toByte(), sendY.toByte(), 0)
                                }
                            }
                            val sendScroll = accumulatedScrollY.roundToInt().coerceIn(-127, 127)
                            if (sendScroll != 0) {
                                btManager.sendMouseReport(0, 0, 0, sendScroll.toByte())
                            }
                            accumulatedX = 0f
                            accumulatedY = 0f
                            accumulatedScrollY = 0f
                        }

                        // 3. Process Up Events for Taps (Clicks)
                        changes.forEach { change ->
                            if (change.changedToUp()) {
                                val downInfo = pointerDownInfo.remove(change.id)
                                longPressDragJob?.cancel()
                                if (longPressDragActive) {
                                    longPressDragActive = false
                                    btManager.sendMouseReport(0, 0, 0, 0)
                                    triggerVibration(15)
                                } else if (tapDrag.release()) {
                                    activeMouseButton = 0
                                } else if (downInfo != null) {
                                    val height = size.height
                                    val touchYStart = downInfo.second.y
                                    if (buttonMode != TrackpadButtonMode.CLICKPAD && touchYStart > height * 0.82f) {
                                        // Started in button partition, release button
                                        activeMouseButton = 0
                                        btManager.sendMouseReport(0, 0, 0, 0)
                                        triggerVibration(15)
                                    } else {
                                        val duration = change.uptimeMillis - downInfo.first
                                        val dx = change.position.x - downInfo.second.x
                                        val dy = change.position.y - downInfo.second.y
                                        val distanceSq = dx * dx + dy * dy
                                        
                                        if (TouchpadGesturePolicy.isTap(
                                            durationMillis = duration,
                                            distanceSquaredPx = distanceSq,
                                            tapSlopPx = tapSlopPx,
                                        )) {
                                            if (downCount == 0 && !threeFingerSwipeHandled) {
                                                triggerVibration(20)
                                                when {
                                                    maxPointersInTap >= 3 -> {
                                                        when (currentConfig.threeFingerTap) {
                                                            TouchpadThreeFingerTapAction.MIDDLE_CLICK -> executeTapAction(TouchpadTapAction.MIDDLE_CLICK)
                                                            TouchpadThreeFingerTapAction.PLAY_PAUSE -> scope.launch {
                                                                btManager.sendConsumerControl(ConsumerControl.PLAY_PAUSE)
                                                                delay(35L)
                                                                btManager.sendConsumerControl(null)
                                                            }
                                                            TouchpadThreeFingerTapAction.DISABLE -> Unit
                                                        }
                                                    }
                                                    maxPointersInTap == 2 -> {
                                                        executeTapAction(currentConfig.twoFingerTap)
                                                    }
                                                    else -> {
                                                        if (currentConfig.dragMode == TouchpadDragMode.DOUBLE_TAP_DRAG ||
                                                            currentConfig.doubleTap != TouchpadTapAction.DISABLE
                                                        ) {
                                                            tapDrag.queueClick(change.uptimeMillis, change.position.x, change.position.y)
                                                        } else {
                                                            executeTapAction(currentConfig.singleTap)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (downCount == 0) {
                            maxPointersInTap = 0
                            threeFingerSwipeHandled = false
                        }
                    }
                }
                } finally {
                    // A cancelled pointer handler may remain composed (for example after
                    // changing sensitivity). Never leave a delayed click or held button behind.
                    tapDrag.cancel()
                    btManager.sendMouseReport(0, 0, 0, 0)
                    activeMouseButton = 0
                    pointerDownInfo.clear()
                    lastActivePointerId = null
                    maxPointersInTap = 0
                    accumulatedX = 0f
                    accumulatedY = 0f
                    accumulatedScrollY = 0f
                    isTwoFingerActive = false
                    isTouchActive = false
                    touchCount = 0
                    activeTouchPoints = emptyList()
                }
            }
    ) {
        // Draw the bottom boundaries as subtle hints for clicking
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
            if (buttonMode != TrackpadButtonMode.CLICKPAD) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.18f)
                        .align(Alignment.BottomCenter)
                ) {
                    when (buttonMode) {
                        TrackpadButtonMode.TWO_BUTTONS -> {
                            Row(modifier = Modifier.fillMaxSize()) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    contentAlignment = Alignment.Center
                                ) {}
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .fillMaxHeight()
                                        .background(Color.White.copy(alpha = 0.15f))
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    contentAlignment = Alignment.Center
                                ) {}
                            }
                        }
                        TrackpadButtonMode.THREE_BUTTONS -> {
                            Row(modifier = Modifier.fillMaxSize()) {
                                Box(
                                    modifier = Modifier
                                        .weight(0.35f)
                                        .fillMaxHeight(),
                                    contentAlignment = Alignment.Center
                                ) {}
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .fillMaxHeight()
                                        .background(Color.White.copy(alpha = 0.15f))
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(0.3f)
                                        .fillMaxHeight(),
                                    contentAlignment = Alignment.Center
                                ) {}
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .fillMaxHeight()
                                        .background(Color.White.copy(alpha = 0.15f))
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(0.35f)
                                        .fillMaxHeight(),
                                    contentAlignment = Alignment.Center
                                ) {}
                            }
                        }
                        else -> {}
                    }
                }
            }
        }

        // Draw touchpad thumbs for all active finger coordinates (Themed slate/gradient style)
        val thumbSize = 28.dp
        if (thumbActiveAlpha > 0.01f && !showNumpadLed) {
            activeTouchPoints.forEach { point ->
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (point.x - with(density) { (thumbSize / 2).toPx() }).roundToInt(),
                                y = (point.y - with(density) { (thumbSize / 2).toPx() }).roundToInt()
                            )
                        }
                        .size(thumbSize)
                        .graphicsLayer {
                            scaleX = thumbScale
                            scaleY = thumbScale
                            alpha = thumbActiveAlpha
                        }
                        .shadow(
                            elevation = 4.dp,
                            shape = CircleShape,
                            clip = false,
                            ambientColor = Color.Black,
                            spotColor = Color.Black.copy(alpha = 0.5f)
                        )
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0xFF38383B), Color(0xFF232325))
                            ),
                            shape = CircleShape
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    // Subtle inner core
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.25f))
                    )
                }
            }
        }
    }
}

@Composable
private fun PortraitShortcutsGrid(
    shortcuts: List<TouchpadShortcut>,
    onShortcutClick: (TouchpadShortcut) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows = shortcuts.chunked(3)
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowItems.forEach { shortcut ->
                    Surface(
                        onClick = { onShortcutClick(shortcut) },
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.10f),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp)),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = shortcut.label,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }
                    }
                }
                repeat(3 - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

private fun executeTouchpadShortcut(
    context: Context,
    scope: kotlinx.coroutines.CoroutineScope,
    btManager: BluetoothKeyboardManager,
    shortcut: TouchpadShortcut,
) {
    scope.launch {
        when (shortcut) {
            TouchpadShortcut.PASTE -> {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                val text = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                if (!text.isNullOrEmpty()) {
                    typeTextOnHost(btManager, text)
                } else {
                    sendKeyCombo(btManager, 0xE0, 0x19) // Ctrl + V fallback
                }
            }
            TouchpadShortcut.COPY -> sendKeyCombo(btManager, 0xE0, 0x06)       // Ctrl + C
            TouchpadShortcut.CUT -> sendKeyCombo(btManager, 0xE0, 0x1B)        // Ctrl + X
            TouchpadShortcut.UNDO -> sendKeyCombo(btManager, 0xE0, 0x1D)       // Ctrl + Z
            TouchpadShortcut.SELECT_ALL -> sendKeyCombo(btManager, 0xE0, 0x04) // Ctrl + A
            TouchpadShortcut.ALT_TAB -> sendKeyCombo(btManager, 0xE2, 0x2B)    // Alt + Tab
            TouchpadShortcut.DESKTOP -> sendKeyCombo(btManager, 0xE3, 0x07)    // Win + D
            TouchpadShortcut.FIND -> sendKeyCombo(btManager, 0xE0, 0x09)       // Ctrl + F
            TouchpadShortcut.ESC -> {
                btManager.sendKey(0x29, true)
                delay(24L)
                btManager.sendKey(0x29, false)
            }
            TouchpadShortcut.LOCK_PC -> sendKeyCombo(btManager, 0xE3, 0x0F)    // Win + L
        }
    }
}

private suspend fun sendKeyCombo(
    btManager: BluetoothKeyboardManager,
    modifierKeyCode: Int,
    keyCode: Int,
) {
    btManager.sendKey(modifierKeyCode, true)
    delay(16L)
    btManager.sendKey(keyCode, true)
    delay(24L)
    btManager.sendKey(keyCode, false)
    delay(12L)
    btManager.sendKey(modifierKeyCode, false)
}

internal suspend fun typeTextOnHost(
    btManager: BluetoothKeyboardManager,
    text: String,
) {
    val queuedStrokes = mutableListOf<Pair<Int, Boolean>>()
    PhoneKeyboardBridge(
        hostLayout = { HostLayouts.byId(null) },
        unicodeMode = { UnicodeEntry.UnicodeEntryMode.entries.first() },
        modifiers = ModifierLatch(),
        emit = { strokes -> queuedStrokes.addAll(strokes) },
    ).typeText(text)
    for ((code, press) in queuedStrokes) {
        btManager.sendKey(code, press)
        delay(4L)
    }
}
