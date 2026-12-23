# TapDeck

**TapDeck** is an open-source Android application that turns your phone into a wireless **Bluetooth HID Keyboard, Touchpad, Gamepad, and Multimedia Remote** — with **no companion software or server** required on your PC, laptop, Mac, tablet, or TV.

---

## Features

- **Serverless Bluetooth HID:** Uses Android's native `BluetoothHidDevice` API (Android 9 / API 28+), so target devices recognize your phone as a standard Bluetooth keyboard, mouse, and controller.
- **Touchpad Mode:** Smooth cursor movement with delta coalescing, tap-to-click, two-finger tap for right-click, two-finger scroll, tap-and-drag, and adjustable pointer/scroll speed.
- **Mechanical Keyboard & Sound Packs:** Multiple keyboard layouts (QWERTY, AZERTY, QWERTZ, Dvorak, Colemak, etc.) with built-in mechanical switch sound profiles and custom sound pack support.
- **Phone Keyboard Bridge:** Type directly onto your connected host using your phone's own IME/keyboard.
- **Gamepad & Multimedia Remote:** Built-in controller mode and presentation/media controls.
- **Low-Latency Bluetooth QoS:** Configured with low-latency `BluetoothHidDeviceAppQosSettings` for responsive input.

---

## Requirements

- **Android 9.0 (API 28)** or higher (with Bluetooth HID Device profile support)
- **Java 17** & **Android SDK** (for building from source)

---

## Build from Source

```bash
git clone https://github.com/levithebutcher/tapdeck_mouse-keyboard_apk.git
cd tapdeck_mouse-keyboard_apk
./gradlew assembleDebug
```

Install the generated debug APK on a connected Android device:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## Credits & Attribution

- **Original Project & Creator:** Based on **[Bluke](https://github.com/arnav-kr/Bluke)** created by **Arnav Kumar ([@arnav-kr](https://github.com/arnav-kr))**.
- **License:** Distributed under the **GNU Affero General Public License v3.0 (AGPL-3.0)**. See [LICENSE](LICENSE) for full terms.
