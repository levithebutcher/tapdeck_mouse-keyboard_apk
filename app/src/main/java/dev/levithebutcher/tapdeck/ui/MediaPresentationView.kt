package dev.levithebutcher.tapdeck.ui

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.levithebutcher.tapdeck.QuickCycleActivity
import dev.levithebutcher.tapdeck.R
import dev.levithebutcher.tapdeck.bluetooth.BluetoothKeyboardManager
import dev.levithebutcher.tapdeck.bluetooth.ConsumerControl
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class MultimediaPosture {
    UPRIGHT,
    LANDSCAPE,
}

private val RemoteCanvasColor = Color(0xFF141218)
private val RemoteCardColor = Color(0xFF1E1C24)
private val RemoteButtonColor = Color(0xFF282630)
private val RemoteBorderColor = Color.White.copy(alpha = 0.12f)

private const val KEY_ENTER = 0x28
private const val KEY_ESC = 0x29
private const val KEY_RIGHT_ARROW = 0x4F
private const val KEY_LEFT_ARROW = 0x50
private const val KEY_DOWN_ARROW = 0x51
private const val KEY_UP_ARROW = 0x52

@Suppress("UNUSED_PARAMETER")
@Composable
internal fun MediaPresentationView(
    btManager: BluetoothKeyboardManager,
    onClose: () -> Unit,
    launchMode: Int,
    onModeChange: (Int) -> Unit,
    sharedPrefs: SharedPreferences,
    isConnected: Boolean,
    postureOverride: MultimediaPosture? = null,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var sensitivity by remember {
        mutableFloatStateOf(sharedPrefs.getFloat("touchpad_sensitivity", 1.5f))
    }
    var scrollSensitivity by remember {
        mutableFloatStateOf(sharedPrefs.getFloat("touchpad_scroll_sensitivity", 1.0f))
    }
    var isVibrationEnabled by remember {
        mutableStateOf(sharedPrefs.getBoolean("touchpad_vibration_enabled", true))
    }

    DisposableEffect(lifecycleOwner, sharedPrefs) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                sensitivity = sharedPrefs.getFloat("touchpad_sensitivity", 1.5f)
                scrollSensitivity = sharedPrefs.getFloat("touchpad_scroll_sensitivity", 1.0f)
                isVibrationEnabled = sharedPrefs.getBoolean("touchpad_vibration_enabled", true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun triggerVibration(durationMs: Long = 15L) {
        if (!isVibrationEnabled) return
        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(durationMs)
        }
    }

    fun sendHidKeyTap(keyCode: Int) {
        triggerVibration(18L)
        scope.launch {
            btManager.sendKey(keyCode, true)
            delay(28L)
            btManager.sendKey(keyCode, false)
        }
    }

    fun sendConsumerTap(control: ConsumerControl) {
        triggerVibration(18L)
        scope.launch {
            btManager.sendConsumerControl(control)
            delay(35L)
            btManager.sendConsumerControl(null)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RemoteCanvasColor)
            .systemBarsPadding()
            .testTag("media_presentation_view_root"),
    ) {
        PanelTopBar(
            btManager = btManager,
            onClose = onClose,
            launchMode = launchMode,
            onModeChange = onModeChange,
            sharedPrefs = sharedPrefs,
            modeLabel = "Remote",
            modeIcon = Icons.Default.Mouse,
            rightContent = {
                PanelTopBarPill(
                    onClick = { onModeChange(InputMode.PHONE_KEYBOARD.id) },
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                ) {
                    Icon(Icons.Default.Keyboard, contentDescription = "Type", tint = Color.White, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Type", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            },
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 1. Mini Touchpad
            RemoteMiniTouchpad(
                btManager = btManager,
                sensitivity = sensitivity,
                scrollSensitivity = scrollSensitivity,
                triggerVibration = ::triggerVibration,
                onTapClick = { btn ->
                    scope.launch {
                        btManager.sendMouseReport(btn.toByte(), 0, 0, 0)
                        delay(16L)
                        btManager.sendMouseReport(0, 0, 0, 0)
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )

            // 2. D-Pad + OK
            RemoteDPad(
                onUp = { sendHidKeyTap(KEY_UP_ARROW) },
                onDown = { sendHidKeyTap(KEY_DOWN_ARROW) },
                onLeft = { sendHidKeyTap(KEY_LEFT_ARROW) },
                onRight = { sendHidKeyTap(KEY_RIGHT_ARROW) },
                onOk = { sendHidKeyTap(KEY_ENTER) },
            )

            // 3. Back & Home Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RemoteActionPill(
                    label = "Back",
                    icon = {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    onClick = { sendHidKeyTap(KEY_ESC) },
                    modifier = Modifier.weight(1f),
                )
                RemoteActionPill(
                    label = "Home",
                    icon = {
                        Icon(
                            Icons.Default.Home,
                            contentDescription = "Home",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    onClick = { sendConsumerTap(ConsumerControl.AC_HOME) },
                    modifier = Modifier.weight(1f),
                )
            }

            // 4. Bottom Volume / Media / Mute Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Vertical Volume Rocker
                Column(
                    modifier = Modifier
                        .width(76.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(20.dp))
                        .background(RemoteCardColor)
                        .border(1.dp, RemoteBorderColor, RoundedCornerShape(20.dp)),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clickable { sendConsumerTap(ConsumerControl.VOLUME_UP) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Vol +",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(RemoteBorderColor),
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clickable { sendConsumerTap(ConsumerControl.VOLUME_DOWN) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Vol -",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                // Center Play/Pause + Prev/Next
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    RemoteSurfaceButton(
                        onClick = { sendConsumerTap(ConsumerControl.PLAY_PAUSE) },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = "Play or Pause",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        RemoteSurfaceButton(
                            onClick = { sendConsumerTap(ConsumerControl.PREVIOUS_TRACK) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        ) {
                            Icon(
                                Icons.Default.SkipPrevious,
                                contentDescription = "Previous",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        RemoteSurfaceButton(
                            onClick = { sendConsumerTap(ConsumerControl.NEXT_TRACK) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        ) {
                            Icon(
                                Icons.Default.SkipNext,
                                contentDescription = "Next",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }

                // Mute Button
                RemoteSurfaceButton(
                    onClick = { sendConsumerTap(ConsumerControl.MUTE) },
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .width(76.dp)
                        .fillMaxHeight(),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = "Mute",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = "Mute",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RemoteTopBar(
    btManager: BluetoothKeyboardManager,
    onClose: () -> Unit,
    launchMode: Int,
    onModeChange: (Int) -> Unit,
    sharedPrefs: SharedPreferences,
    isConnected: Boolean,
) {
    val context = LocalContext.current
    val hostStatusDescription = if (isConnected) "Host connected" else "Host offline"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(Color.Black.copy(alpha = 0.45f))
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .height(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .clickable(onClick = onClose)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(14.dp))
            }
            Box(
                modifier = Modifier
                    .height(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .combinedClickable(
                        onClick = {
                            val enabled = sharedPrefs.enabledInputModes()
                            val index = enabled.indexOfFirst { it.id == launchMode }.coerceAtLeast(0)
                            onModeChange(enabled[(index + 1) % enabled.size].id)
                        },
                        onLongClick = {
                            context.startActivity(Intent(context, QuickCycleActivity::class.java))
                        },
                    )
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Default.Mouse, contentDescription = "Switch mode", tint = Color.White, modifier = Modifier.size(12.dp))
                    Text("Remote", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (isConnected) Color(0xFF39FF14) else Color(0xFFFF9800))
                    .semantics { contentDescription = hostStatusDescription },
            )
            ReconnectHostButton(btManager, iconOnly = true)
        }

        Box(
            modifier = Modifier
                .height(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                .clickable { onModeChange(InputMode.PHONE_KEYBOARD.id) }
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(Icons.Default.Keyboard, contentDescription = "Type", tint = Color.White, modifier = Modifier.size(14.dp))
                Text("Type", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun RemoteMiniTouchpad(
    btManager: BluetoothKeyboardManager,
    sensitivity: Float,
    scrollSensitivity: Float,
    triggerVibration: (Long) -> Unit,
    onTapClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(RemoteCardColor)
            .border(1.dp, RemoteBorderColor, RoundedCornerShape(18.dp))
            .pointerInput(sensitivity, scrollSensitivity) {
                awaitEachGesture {
                    val firstDown = awaitFirstDown(requireUnconsumed = false)
                    val downTime = firstDown.uptimeMillis
                    var maxPointers = 1
                    var totalDrag = 0f
                    var lastPos = firstDown.position
                    var lastTwoY = firstDown.position.y
                    var wasTwoFinger = false
                    var accX = 0f
                    var accY = 0f
                    var accScroll = 0f
                    var lastReportTime = 0L

                    while (true) {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.isEmpty()) break
                        if (pressed.size > maxPointers) maxPointers = pressed.size

                        if (pressed.size == 1 && !wasTwoFinger) {
                            val p = pressed.first()
                            val dx = p.position.x - lastPos.x
                            val dy = p.position.y - lastPos.y
                            lastPos = p.position
                            totalDrag += kotlin.math.hypot(dx, dy)
                            accX += dx * sensitivity
                            accY += dy * sensitivity
                            val now = System.currentTimeMillis()
                            if (now - lastReportTime >= 10L) {
                                val sx = accX.roundToInt().coerceIn(-127, 127)
                                val sy = accY.roundToInt().coerceIn(-127, 127)
                                if (sx != 0 || sy != 0) {
                                    btManager.sendMouseReport(0, sx.toByte(), sy.toByte(), 0)
                                    accX -= sx
                                    accY -= sy
                                    lastReportTime = now
                                }
                            }
                        } else if (pressed.size >= 2) {
                            val avgY = pressed.map { it.position.y }.average().toFloat()
                            if (!wasTwoFinger) {
                                wasTwoFinger = true
                                lastTwoY = avgY
                            } else {
                                val dy = avgY - lastTwoY
                                lastTwoY = avgY
                                totalDrag += kotlin.math.abs(dy)
                                accScroll += dy * 0.06f * scrollSensitivity
                                val sScroll = accScroll.roundToInt().coerceIn(-127, 127)
                                if (sScroll != 0) {
                                    btManager.sendMouseReport(0, 0, 0, sScroll.toByte())
                                    accScroll -= sScroll
                                }
                            }
                        }
                        event.changes.forEach { it.consume() }
                    }

                    val elapsed = android.os.SystemClock.uptimeMillis() - downTime
                    if (totalDrag < 18f && elapsed < 350L) {
                        val btn = if (maxPointers >= 2) 2 else 1
                        triggerVibration(15L)
                        onTapClick(btn)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Touchpad",
                color = Color.White.copy(alpha = 0.45f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = "Swipe to move • Tap to click • 2-finger scroll",
                color = Color.White.copy(alpha = 0.25f),
                fontSize = 11.sp,
            )
        }
    }
}

@Composable
private fun RemoteDPad(
    onUp: () -> Unit,
    onDown: () -> Unit,
    onLeft: () -> Unit,
    onRight: () -> Unit,
    onOk: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        RemoteSurfaceButton(
            onClick = onUp,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.size(width = 76.dp, height = 52.dp),
        ) {
            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Up", tint = Color.White, modifier = Modifier.size(28.dp))
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RemoteSurfaceButton(
                onClick = onLeft,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.size(width = 68.dp, height = 64.dp),
            ) {
                Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "Left", tint = Color.White, modifier = Modifier.size(28.dp))
            }
            RemoteSurfaceButton(
                onClick = onOk,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                modifier = Modifier.size(68.dp),
            ) {
                Text("OK", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            RemoteSurfaceButton(
                onClick = onRight,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.size(width = 68.dp, height = 64.dp),
            ) {
                Icon(Icons.Default.KeyboardArrowRight, contentDescription = "Right", tint = Color.White, modifier = Modifier.size(28.dp))
            }
        }
        RemoteSurfaceButton(
            onClick = onDown,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.size(width = 76.dp, height = 52.dp),
        ) {
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Down", tint = Color.White, modifier = Modifier.size(28.dp))
        }
    }
}

@Composable
private fun RemoteActionPill(
    label: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RemoteSurfaceButton(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.height(48.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            icon()
            Text(text = label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun RemoteSurfaceButton(
    onClick: () -> Unit,
    shape: Shape,
    modifier: Modifier = Modifier,
    color: Color = RemoteButtonColor,
    content: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = shape,
        color = color,
        modifier = modifier.border(1.dp, RemoteBorderColor, shape),
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}
