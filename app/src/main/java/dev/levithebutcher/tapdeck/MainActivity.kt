package dev.levithebutcher.tapdeck

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.ViewTreeObserver
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import dev.levithebutcher.tapdeck.bluetooth.BluetoothKeyboardManager
import dev.levithebutcher.tapdeck.bluetooth.BluetoothState
import dev.levithebutcher.tapdeck.sound.KeyboardSoundSynthesizer
import dev.levithebutcher.tapdeck.sound.migrateSoundPreferences
import dev.levithebutcher.tapdeck.data.migrateKeyboardCustomizationPreferences
import dev.levithebutcher.tapdeck.ui.theme.MyApplicationTheme
import dev.levithebutcher.tapdeck.ui.HomeScreen

interface RemoteVolumeKeyHost {
    fun setRemoteVolumeKeyHandler(handler: ((keyCode: Int, isPressed: Boolean) -> Unit)?)
}

class MainActivity : TapDeckActivity(), RemoteVolumeKeyHost {
    private lateinit var btManager: BluetoothKeyboardManager
    private lateinit var soundSynth: KeyboardSoundSynthesizer
    private var remoteVolumeKeyHandler: ((keyCode: Int, isPressed: Boolean) -> Unit)? = null
    private val pendingSharedText = androidx.compose.runtime.mutableStateOf<String?>(null)

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        if (!::btManager.isInitialized || isDestroyed) return@registerForActivityResult
        // Notify Bluetooth service to re-check status after user interaction
        btManager.checkBluetoothCapabilities()
        ensureBluetoothSessionService()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val sharedPrefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
        migrateSoundPreferences(sharedPrefs)
        migrateKeyboardCustomizationPreferences(sharedPrefs)
        if (!sharedPrefs.getBoolean("has_seen_onboarding", false)) {
            startActivity(android.content.Intent(this, OnboardingActivity::class.java))
            finish()
            return
        }

        btManager = (application as TapDeckApplication).bluetoothKeyboardManager
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                btManager.serviceState.collect { ensureBluetoothSessionService() }
            }
        }
        val contentView = findViewById<View>(android.R.id.content)
        contentView.viewTreeObserver.addOnPreDrawListener(
            object : ViewTreeObserver.OnPreDrawListener {
                private var terminalStateObserved = false

                override fun onPreDraw(): Boolean {
                    if (btManager.serviceState.value is BluetoothState.InitializingCapabilities) {
                        return false
                    }
                    if (!terminalStateObserved) {
                        terminalStateObserved = true
                        contentView.postInvalidateOnAnimation()
                        return false
                    }
                    if (contentView.viewTreeObserver.isAlive) {
                        contentView.viewTreeObserver.removeOnPreDrawListener(this)
                    }
                    return true
                }
            }
        )

        soundSynth = KeyboardSoundSynthesizer(applicationContext)
        captureSharedText(intent)

        // Request Bluetooth and Location permissions dynamically
        val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                android.Manifest.permission.BLUETOOTH_CONNECT,
                android.Manifest.permission.BLUETOOTH_ADVERTISE,
                android.Manifest.permission.BLUETOOTH_SCAN,
                android.Manifest.permission.ACCESS_FINE_LOCATION,
                android.Manifest.permission.ACCESS_COARSE_LOCATION
            )
        } else {
            arrayOf(
                android.Manifest.permission.ACCESS_FINE_LOCATION,
                android.Manifest.permission.ACCESS_COARSE_LOCATION
            )
        }
        permissionLauncher.launch(permissions)

        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                HomeScreen(
                    btManager = btManager,
                    soundSynth = soundSynth,
                    sharedText = pendingSharedText.value,
                    onClearSharedText = { pendingSharedText.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureSharedText(intent)
    }

    private fun captureSharedText(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
                ?: intent.getStringExtra(Intent.EXTRA_SUBJECT)
            if (!shared.isNullOrEmpty()) {
                pendingSharedText.value = shared
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (::btManager.isInitialized) {
            ensureBluetoothSessionService()
        }
    }

    override fun onStop() {
        if (::btManager.isInitialized) {
            btManager.releaseAllInputs()
            if (!btManager.isAppVisible() && btManager.connectedDevice.value == null && !btManager.hasPendingConnection.value) {
                stopService(android.content.Intent(this, BluetoothSessionService::class.java))
            }
        }
        super.onStop()
    }

    private fun ensureBluetoothSessionService() {
        if (!::btManager.isInitialized || !btManager.isAppVisible()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) return
        when (btManager.serviceState.value) {
            BluetoothState.BluetoothOff, BluetoothState.PermissionRequired,
            BluetoothState.Unsupported, BluetoothState.ProfileNotSupported -> return
            else -> Unit
        }
        try {
            androidx.core.content.ContextCompat.startForegroundService(
                this, android.content.Intent(this, BluetoothSessionService::class.java),
            )
        } catch (e: RuntimeException) {
            android.util.Log.w("BluetoothSession", "Could not start connection notification", e)
        }
    }

    override fun onResume() {
        super.onResume()
        if (::btManager.isInitialized) {
            btManager.checkBluetoothCapabilities()
            ensureBluetoothSessionService()
        }
        if (::soundSynth.isInitialized) {
            soundSynth.reloadSelectedSoundPack()
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val handler = remoteVolumeKeyHandler
        val isVolumeKey = keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
            keyCode == KeyEvent.KEYCODE_VOLUME_DOWN
        if (handler != null && isVolumeKey) {
            if (event.repeatCount == 0) {
                handler(keyCode, true)
            }
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        val handler = remoteVolumeKeyHandler
        val isVolumeKey = keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
            keyCode == KeyEvent.KEYCODE_VOLUME_DOWN
        if (handler != null && isVolumeKey) {
            handler(keyCode, false)
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    override fun setRemoteVolumeKeyHandler(
        handler: ((keyCode: Int, isPressed: Boolean) -> Unit)?,
    ) {
        remoteVolumeKeyHandler = handler
    }

    override fun onDestroy() {
        remoteVolumeKeyHandler = null
        super.onDestroy()
        if (::soundSynth.isInitialized) {
            soundSynth.release()
        }
    }
}
