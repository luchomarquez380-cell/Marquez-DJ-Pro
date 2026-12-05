# VDJ Mobile

**VDJ Mobile** is a landscape-first Android DJ companion app built with Kotlin and Jetpack Compose (`minSdk 21`, `targetSdk 36`). It connects to **VirtualDJ** on Windows or macOS over local Wi-Fi using VirtualDJ's official **Network Control Plugin** HTTP API and supports hardware mixing with **USB OTG** and **Bluetooth LE MIDI** DJ controllers.

---

## Supported Android Versions & Features per API Level

| Android Version | API Level | VirtualDJ Wi-Fi Control & Discovery | USB OTG DJ Controllers (`android.hardware.usb`) | Class-Compliant USB MIDI (`android.media.midi`) | Bluetooth LE MIDI | Phone WAV Recording |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| **Android 5.0 – 5.1** | 21 – 22 | Yes (NsdManager + LAN Probe) | **Yes (USB Host OTG)** | Fallback via USB Host OTG | Unavailable (notice shown) | Yes (`AudioRecord` WAV) |
| **Android 6.0 – 7.1** | 23 – 25 | Yes | Yes | **Yes** | **Yes** (`ACCESS_FINE_LOCATION` scan perm) | Yes |
| **Android 8.0 – 10** | 26 – 29 | Yes (`usesCleartextTraffic` for LAN HTTP) | Yes | Yes | Yes (`ACCESS_FINE_LOCATION` scan perm) | Yes |
| **Android 11** | 30 | Yes | Yes | Yes | Yes (`ACCESS_FINE_LOCATION` scan perm) | Yes |
| **Android 12 – 16** | 31 – 36 | Yes | Yes | Yes | Yes (`BLUETOOTH_SCAN` / `BLUETOOTH_CONNECT`) | Yes |

> **APK Footprint:** Built exclusively with AndroidX, Compose, OkHttp, `SQLiteOpenHelper`, and `SharedPreferences`—zero Google Play Services, Firebase, or Room/KSP overhead.

---

## How to Connect to VirtualDJ

VDJ Mobile communicates with VirtualDJ via the official **Network Control Plugin** (VDJScript over HTTP/1.1 Keep-Alive, targeting **< 50 ms** round-trip latency on local Wi-Fi):

1. Open **VirtualDJ** on your computer (Windows or macOS; VirtualDJ Pro license is required for Network Control).
2. Navigate to **Config → Extensions → Effects → Other** and install **Network Control**.
3. Activate **Network Control** in the **Master → Auto-Start Effects** slot and click its configuration cog to view or set:
   - **Port:** Default is `80` (if port `80` is occupied on Windows/macOS, configure `8090` or `8088`).
   - **Password / Bearer Token (optional):** If set, enter the same password in VDJ Mobile's **Bearer Password** field.
4. Connect your Android phone/tablet and VirtualDJ computer to the **same Wi-Fi network** (disable router AP/client isolation).
5. In **VDJ Mobile**, tap **Connect VDJ** in the top bar:
   - Tap **Scan LAN** to auto-discover VirtualDJ via Bonjour/mDNS (`_vdjremote8._tcp` / `_http._tcp`) and fast LAN HTTP probing.
   - Or enter the computer's local IP (e.g., `192.168.1.42`) and port manually, then tap **Connect**.

---

## Controller Support & JSON Mapping System

### Hardware Paths
- **USB OTG Host (`android.hardware.usb`, API 21+):** Plug in a DJ controller via a USB-C / Micro-USB OTG adapter. VDJ Mobile reads 4-byte USB-MIDI packets directly and handles runtime USB permission prompts cleanly.
- **Android MIDI & Bluetooth LE MIDI (`android.media.midi`, API 23+):** Automatically detects class-compliant USB MIDI and Bluetooth LE MIDI controllers (`03B80E5A-EDE8-4B33-A751-6CE34EC4C700`). On API 21–22, VDJ Mobile disables BLE MIDI and shows a clear notice while keeping USB OTG active.

### Built-in & Custom JSON Mappings
Built-in profiles stored in SQLite (`vdj_mobile.db`):
- **Pioneer DDJ-400 / DDJ-FLX4** (an example file is also bundled at `app/src/main/assets/mappings/pioneer_ddj_400_example.json`)
- **Numark Mixtrack Pro FX**
- **Hercules DJControl Inpulse 300**
- **Generic Class-Compliant 2-Deck MIDI**

To customize or add a controller:
1. Open **MIDI** from the top bar.
2. Use **Import JSON** / **Export JSON** (via Android Storage Access Framework, zero storage permissions needed).
3. Or use **MIDI Learn Mode**: choose a **Deck Target** (`Deck A`, `Deck B`, `Master / Global`), choose a **VDJ Action**, tap **Learn**, and move any fader, knob, jog wheel, or pad on your hardware controller.

---

## Performance & Pro DJ Features

- **Landscape-Only Dual-Deck Console (`sensorLandscape`):** Authentic side-by-side Deck A, Center Mixer, and Deck B layout with zero portrait tab switching. Supports normal and reverse landscape so USB-C/OTG cables can exit on either side.
- **Real-Time Stems 2.0 Separation:** Per-deck real-time **Vocal**, **Instruments**, **Bass**, and **Drums** isolation via VirtualDJ `stem`, `mute_stem`, and `stem_pad` VDJScript commands—accessible from the quick stem bar, the `STEMS` pad mode (including **Acapella**, **Instrumental**, and **Vocal Echo Out** macros), and the **Stems 2.0 ↔ 3-Band EQ** center mixer switcher.
- **Dual Parallel Stacked Waveforms & Phase Meter:** Full-width aligned scrolling Deck A and Deck B waveforms across the top of the console, with beatgrid ticks, live BPM delta (`BEAT LOCKED`), and a **Camelot Harmonic Key Match** indicator.
- **XY Touch FX Pad & Stem-Targeted FX:** Drag across the 2D XY pad to modulate FX rate and wet/dry depth simultaneously, and route FX exclusively to `ALL`, `VOX`, or `DRUM` stems.
- **Slip Mode, Key Shift & Instant Doubles:** Per-deck `SLIP` (`slip_mode`), semitone `KEY - / +` (`key_move`), `DBL` (`clone_deck`), and one-tap **Auto-Fade (`FADE A / FADE B`)** smooth crossfader blends.
- **Left-Handed Layout:** Mirrors Deck B to the left, Deck A to the right, parallel waveform lanes, channel strips, and crossfader direction.
- **Booth Modes:** Club Dark (default), Night Mode (red-shifted dark booth), High-Contrast Mode, and Keep Screen Awake (`FLAG_KEEP_SCREEN_ON`).
- **Recording & Session Log:** Record master audio locally on the phone as a 44.1 kHz 16-bit PCM `.wav` file (with SAF export) or trigger VirtualDJ's built-in computer recording (`record start` / `record stop`), alongside an automatic set timer and track session log.
- **Accessibility:** All primary controls meet `48dp` minimum touch targets and expose TalkBack `contentDescription` labels.
