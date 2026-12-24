package dev.levithebutcher.tapdeck

import androidx.compose.ui.res.stringResource
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import dev.levithebutcher.tapdeck.ui.SettingsGroup
import dev.levithebutcher.tapdeck.ui.SettingsCardGroup
import dev.levithebutcher.tapdeck.ui.SettingsItemData
import dev.levithebutcher.tapdeck.ui.theme.MyApplicationTheme
import dev.levithebutcher.tapdeck.ui.theme.getCookieShape

class AboutActivity : TapDeckActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val versionName = try {
            val packageInfo = packageManager.getPackageInfo(packageName, 0)
            packageInfo.versionName ?: "1.0.1"
        } catch (_: Exception) {
            "1.0.1"
        }
        
        setContent {
            val resourceContext = androidx.compose.ui.platform.LocalContext.current
            MyApplicationTheme {
                val context = LocalContext.current
                fun openUrl(url: String) {
                    context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
                }
                
                val developerShape = getCookieShape(7)
                var showPrivacyDialog by remember { mutableStateOf(false) }
                var showPermissionsDialog by remember { mutableStateOf(false) }

                val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

                Scaffold(
                    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
                    topBar = {
                        LargeTopAppBar(
                            title = { Text(stringResource(R.string.ui_about)) },
                            navigationIcon = {
                                IconButton(onClick = { finish() }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = resourceContext.getString(R.string.ui_back))
                                }
                            },
                            colors = TopAppBarDefaults.largeTopAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                titleContentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            scrollBehavior = scrollBehavior
                        )
                    }
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF11151E),
                            modifier = Modifier.size(104.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                                contentDescription = resourceContext.getString(R.string.ui_app_logo),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        
                        Text(
                            text = getString(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        
                        Text(
                            text = resourceContext.getString(R.string.ui_version_s, versionName),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        // Staged chips below version number
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(bottom = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // GitHub Repository Link Chip
                            Surface(
                                onClick = { openUrl("https://github.com/levithebutcher/tapdeck_mouse-keyboard_apk") },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_github),
                                        contentDescription = resourceContext.getString(R.string.ui_github_repository),
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "GitHub",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontSize = 14.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            // Email Link Chip
                            Surface(
                                onClick = { openUrl("mailto:modernboy709@gmail.com") },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Email,
                                        contentDescription = resourceContext.getString(R.string.ui_contact_email),
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = resourceContext.getString(R.string.ui_email),
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }

                        // Developer Heading and Card content wrapped in SettingsGroup for visual consistency
                        SettingsGroup(title = resourceContext.getString(R.string.ui_developer)) {
                            Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                     Surface(
                                         shape = developerShape,
                                         color = MaterialTheme.colorScheme.primary,
                                         modifier = Modifier
                                             .padding(end = 16.dp)
                                             .size(44.dp)
                                     ) {
                                         Box(
                                             contentAlignment = Alignment.Center,
                                             modifier = Modifier.fillMaxSize()
                                         ) {
                                             Icon(
                                                 painter = painterResource(id = R.drawable.ic_github),
                                                 contentDescription = resourceContext.getString(R.string.ui_github_repository),
                                                 tint = MaterialTheme.colorScheme.onPrimary,
                                                 modifier = Modifier.size(24.dp)
                                             )
                                         }
                                     }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "levithebutcher",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "@levithebutcher",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                
                                Spacer(modifier = Modifier.height(16.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f))
                                Spacer(modifier = Modifier.height(16.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PlayfulSocialButton(
                                        onClick = { openUrl("https://github.com/levithebutcher") },
                                        label = "GitHub",
                                        icon = {
                                            Icon(
                                                painter = painterResource(id = R.drawable.ic_github),
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }

                        SettingsCardGroup(
                            title = resourceContext.getString(R.string.ui_app),
                            items = listOf(
                                SettingsItemData(
                                    title = "Privacy Policy",
                                    subtitle = "100% offline, no tracking or data collection",
                                    icon = { Icon(Icons.Default.Policy, null, tint = MaterialTheme.colorScheme.primary) },
                                    onClick = { showPrivacyDialog = true }
                                ),
                                SettingsItemData(
                                    title = "Permissions",
                                    subtitle = "View permissions used for Bluetooth HID & feedback",
                                    icon = { Icon(Icons.Default.Security, null, tint = MaterialTheme.colorScheme.primary) },
                                    onClick = { showPermissionsDialog = true }
                                ),
                                SettingsItemData(
                                    title = resourceContext.getString(R.string.ui_share),
                                    subtitle = "Share TapDeck with others",
                                    icon = { Icon(Icons.Default.Share, null, tint = MaterialTheme.colorScheme.primary) },
                                    onClick = {
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, getString(R.string.app_name))
                                            putExtra(
                                                Intent.EXTRA_TEXT,
                                                "Check out TapDeck — use your Android phone as a Bluetooth keyboard, mouse, and remote: https://github.com/levithebutcher/tapdeck_mouse-keyboard_apk"
                                            )
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "Share TapDeck"))
                                    }
                                )
                            )
                        )

                        Spacer(modifier = Modifier.height(32.dp))
                    }
                }

                if (showPrivacyDialog) {
                    AlertDialog(
                        onDismissRequest = { showPrivacyDialog = false },
                        title = { Text("Privacy Policy") },
                        text = {
                            Text(
                                "TapDeck works completely offline using Android's native Bluetooth HID profile.\n\n" +
                                    "• No analytics, ads, or telemetry.\n" +
                                    "• No data is sent to external servers.\n" +
                                    "• Settings, paired device history, and custom layouts/sounds stay strictly on your device."
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = { showPrivacyDialog = false }) {
                                Text(stringResource(R.string.ui_close))
                            }
                        }
                    )
                }

                if (showPermissionsDialog) {
                    AlertDialog(
                        onDismissRequest = { showPermissionsDialog = false },
                        title = { Text("App Permissions") },
                        text = {
                            Text(
                                "• Bluetooth (Connect / Scan / Advertise): Required to pair and send keyboard, mouse, and gamepad inputs.\n\n" +
                                    "• Foreground Service & Notifications: Keeps the Bluetooth HID session active when switching apps.\n\n" +
                                    "• Vibration: Provides optional haptic feedback for keys and touchpad."
                            )
                        },
                        dismissButton = {
                            TextButton(onClick = {
                                showPermissionsDialog = false
                                val intent = Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", packageName, null)
                                )
                                context.startActivity(intent)
                            }) {
                                Text("App Info")
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { showPermissionsDialog = false }) {
                                Text(stringResource(R.string.ui_close))
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun PlayfulSocialButton(
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    label: String,
    containerColor: Color,
    contentColor: Color
) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "scale"
    )

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        interactionSource = interactionSource,
        modifier = Modifier.graphicsLayer(scaleX = scale, scaleY = scale)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            icon()
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}
