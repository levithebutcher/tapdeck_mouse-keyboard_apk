# TapDeck

**TapDeck** is an open-source, serverless Android application that transforms your smartphone into a low-latency **Bluetooth HID Keyboard, Touchpad, TV/Media Remote, and Gamepad** — with **zero companion software, drivers, or servers** required on your PC, laptop, Mac, tablet, or Smart TV.

Built natively in **Kotlin & Jetpack Compose**, TapDeck uses Android's `BluetoothHidDevice` API (Android 9 / API 28+) with low-latency QoS, anti-sniff-mode keep-alive, and mouse delta coalescing for smooth, responsive control.

---

## Screenshots

| Home & Pairing | Portrait Touchpad & Shortcuts | TV / Media Remote |
| :---: | :---: | :---: |
| <img src="assets/screenshots/home.jpg" width="240" alt="Home Screen" /> | <img src="assets/screenshots/touchpad.jpg" width="240" alt="Touchpad Mode" /> | <img src="assets/screenshots/remote.jpg" width="240" alt="Remote Mode" /> |

| Phone Keyboard Bridge | Touchpad Gestures (1- & 2-Finger) | Touchpad Gestures (3-Finger & Shortcuts) |
| :---: | :---: | :---: |
| <img src="assets/screenshots/phone_keyboard.jpg" width="240" alt="Phone Keyboard" /> | <img src="assets/screenshots/touchpad_settings_1.jpg" width="240" alt="Touchpad Settings 1" /> | <img src="assets/screenshots/touchpad_settings_2.jpg" width="240" alt="Touchpad Settings 2" /> |

| Settings | About | Mechanical Keyboard (Landscape) |
| :---: | :---: | :---: |
| <img src="assets/screenshots/settings.jpg" width="240" alt="Settings" /> | <img src="assets/screenshots/about.jpg" width="240" alt="About" /> | <img src="assets/screenshots/keyboard.jpg" width="380" alt="Mechanical Keyboard" /> |

---

## Key Features

- **Serverless Bluetooth HID:** Connects directly over Bluetooth Classic HID (`BluetoothHidDevice`) — no PC companion app or Wi-Fi server needed.
- **Unified `PanelTopBar`:** Consistent 44dp frosted header across Keyboard, Touchpad, Gamepad, Remote, and Phone Keyboard with quick mode cycling, live connection dot, one-tap reconnect, and horizontally scrollable controls.
- **Customizable Touchpad:**
  - Defaults to ergonomic **Portrait half-screen** with a pinned one-tap **Portrait ↔ Landscape** toggle.
  - **Smart Auto-Swap 1-Finger Tap & Double-Tap:** Assign `Left Click`, `Right Click`, `Double Click`, `Middle Click`, or `Disable` (setting Left/Right on one automatically pairs the opposite on the other).
  - **Drag Modes:** `Double-Tap & Drag`, `Long-Press & Drag`, or `Disable`.
  - **2-Finger & 3-Finger Gestures:** 2-finger scroll (with Natural/Reverse direction toggle), Pinch-to-Zoom (`Ctrl + Wheel`), 2-finger tap, 3-finger tap (`Middle Click` / `Play-Pause`), and 3-finger swipes (`Alt+Tab`, `Back/Forward`, `Task View / Desktop`).
  - **Portrait Upper-Space Shortcut Grid:** Customizable one-tap shortcuts (`Paste`, `Copy`, `Cut`, `Undo`, `Select All`, `Alt+Tab`, `Desktop`, `Find`, `Esc`, `Lock PC`).
- **TV / Media Remote:** Clean portrait remote with a Mini Touchpad, D-Pad + OK, Back, Home, Volume rocker, Play/Pause/Prev/Next, Mute, and quick switch to Phone Keyboard typing.
- **Mechanical Keyboard & Sound Packs:** Multiple keyboard geometries & layouts (Compact 75%, Full, QWERTY, AZERTY, etc.), Oblivion/custom themes, and built-in **Alpacas** & **Cherry MX Blues** switch sounds (plus custom Mechvibes pack import).
- **Phone Keyboard Bridge & Share-to-Type:** Type directly from your phone's IME (with `Esc`, `Tab`, `Ctrl`, `Alt`, `Shift`, and arrow keys), or use Android's **Share → TapDeck** from any app to type shared text/links onto your connected host.
- **Low-Latency & Windows Stability:**
  - Low-latency `BluetoothHidDeviceAppQosSettings`, mouse delta coalescing, and 350ms anti-sniff-mode keep-alive.
  - Proper `onGetReport` handling + **PC Compatibility Mode** (Keyboard + Mouse only descriptor toggle) and **Battery Optimization** shortcut in Settings.
  - **Per-Panel Vibration Settings:** Dedicated Vibration settings screen to toggle haptics per panel without cluttering the control bars.

---

## Requirements

- **Android 9.0 (API 28)** or higher with Bluetooth HID Device profile support
- **Java 17** & **Android SDK** (for building from source)

---

## Build from Source

```bash
git clone https://github.com/levithebutcher/tapdeck_mouse-keyboard_apk.git
cd tapdeck_mouse-keyboard_apk
./gradlew assembleDebug
```

Install the generated debug APK on a USB-connected Android device:

```bash
adb -d install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## Credits & Attribution

- **Original Project & Creator:** Based on **[Bluke](https://github.com/arnav-kr/Bluke)** created by **Arnav Kumar ([@arnav-kr](https://github.com/arnav-kr))**.
- **Maintained & Customized by:** **[@levithebutcher](https://github.com/levithebutcher)**
- **License:** Distributed under the **GNU Affero General Public License v3.0 (AGPL-3.0)**. See [LICENSE](LICENSE) for full terms.
