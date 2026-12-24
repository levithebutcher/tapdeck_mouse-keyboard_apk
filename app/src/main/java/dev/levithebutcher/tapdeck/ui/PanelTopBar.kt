package dev.levithebutcher.tapdeck.ui

import android.content.Intent
import android.content.SharedPreferences
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.levithebutcher.tapdeck.QuickCycleActivity
import dev.levithebutcher.tapdeck.R
import dev.levithebutcher.tapdeck.bluetooth.BluetoothKeyboardManager

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PanelTopBar(
    btManager: BluetoothKeyboardManager?,
    onClose: () -> Unit,
    launchMode: Int,
    onModeChange: (Int) -> Unit,
    sharedPrefs: SharedPreferences,
    modeLabel: String,
    modeIcon: ImageVector,
    isConnectedOverride: Boolean = false,
    closeTestTag: String = "panel_close_btn",
    modeButtonTestTag: String = "panel_mode_cycle_btn",
    middleContent: @Composable RowScope.() -> Unit = {},
    rightContent: @Composable RowScope.() -> Unit = {},
) {
    val context = LocalContext.current
    val connectedDevState = btManager?.connectedDevice?.collectAsState()
    val isConnected = if (btManager != null) connectedDevState?.value != null else isConnectedOverride
    val statusDesc = if (isConnected) {
        context.getString(R.string.ui_host_connected)
    } else {
        context.getString(R.string.ui_host_offline)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(Color.Black.copy(alpha = 0.45f))
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Fixed Left Zone: Close, Mode Switcher, Status Dot, Reconnect
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .height(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .clickable(onClick = onClose)
                    .padding(horizontal = 8.dp)
                    .testTag(closeTestTag),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = context.getString(R.string.ui_close),
                    tint = Color.White,
                    modifier = Modifier.size(13.dp),
                )
            }

            Row(
                modifier = Modifier
                    .height(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .combinedClickable(
                        onClickLabel = context.getString(R.string.ui_next_input_mode),
                        onLongClickLabel = context.getString(R.string.ui_configure_input_mode_cycle),
                        onClick = {
                            val enabled = sharedPrefs.enabledInputModes().map(InputMode::id)
                            val index = enabled.indexOf(launchMode).coerceAtLeast(0)
                            onModeChange(enabled[(index + 1) % enabled.size])
                        },
                        onLongClick = {
                            context.startActivity(Intent(context, QuickCycleActivity::class.java))
                        },
                    )
                    .padding(horizontal = 8.dp)
                    .testTag(modeButtonTestTag),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = modeIcon,
                    contentDescription = context.getString(R.string.ui_switch_mode),
                    tint = Color.White,
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = modeLabel,
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }

            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (isConnected) Color(0xFF39FF14) else Color(0xFFFF9800))
                    .semantics { contentDescription = statusDesc },
            )

            if (btManager != null) {
                ReconnectHostButton(btManager, iconOnly = true)
            }
        }

        // Scrollable Middle Zone
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            middleContent()
        }

        // Pinned Right Zone
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            rightContent()
        }
    }
}

@Composable
fun PanelTopBarPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.White.copy(alpha = 0.14f),
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .height(28.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        content()
    }
}
