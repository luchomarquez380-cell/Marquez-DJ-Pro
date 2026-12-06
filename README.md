# Marquez DJ Pro

**Marquez DJ Pro** is a landscape-first Android DJ companion app built with Kotlin and Jetpack Compose (`minSdk 21`, `targetSdk 36`). It connects to **VirtualDJ** on Windows or macOS over local Wi-Fi using VirtualDJ's official **Network Control Plugin** HTTP API and supports hardware mixing with **USB OTG** and **Bluetooth LE MIDI** DJ controllers.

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

Marquez DJ Pro communicates with VirtualDJ via the official **Network Control Plugin** (VDJScript over HTTP/1.1 Keep-Alive, targeting **< 50 ms** round-trip latency on local Wi-Fi):

1. Open **VirtualDJ** on your computer (Windows or macOS; VirtualDJ Pro license is required for Network Control).
2. Navigate to **Config → Extensions → Effects → Other** and install **Network Control**.
3. Activate **Network Control** in the **Master → Auto-Start Effects** slot and click its configuration cog to view or set:
   - **Port:** Default is `80` (if port `80` is occupied on Windows/macOS, configure `8090` or `8088`).
   - **Password / Bearer Token (optional):** If set, enter the same password in Marquez DJ Pro's **Bearer Password** field.
4. Connect your Android phone/tablet and VirtualDJ computer to the **same Wi-Fi network** (disable router AP/client isolation).
5. In **Marquez DJ Pro**, tap **Connect VDJ** in the top bar:
   - Tap **Scan LAN** to auto-discover VirtualDJ via Bonjour/mDNS (`_vdjremote8._tcp` / `_http._tcp`) and fast LAN HTTP probing.
   - Or enter the computer's local IP (e.g., `192.168.1.42`) and port manually, then tap **Connect**.

---

## Controller Support & JSON Mapping System

### Hardware Paths
- **USB OTG Host (`android.hardware.usb`, API 21+):** Plug in a DJ controller via a USB-C / Micro-USB OTG adapter. Marquez DJ Pro reads 4-byte USB-MIDI packets directly and handles runtime USB permission prompts cleanly.
- **Android MIDI & Bluetooth LE MIDI (`android.media.midi`, API 23+):** Automatically detects class-compliant USB MIDI and Bluetooth LE MIDI controllers (`03B80E5A-EDE8-4B33-A751-6CE34EC4C700`). On API 21–22, Marquez DJ Pro disables BLE MIDI and shows a clear notice while keeping USB OTG active.

### Built-in & Custom JSON Mappings
Built-in profiles stored in SQLite (`vdj_mobile.db`):
- **Pioneer DDJ-400 / DDJ-FLX4** (an example file is also bundled at `app/src/main/assets/mappings/pioneer_ddj_400_example.json`)
- **Numark Mixtrack Pro FX**
- **Hercules DJControl Inpulse 300**
- **Generic Class-Compliant 2-Deck MIDI**

To customize or add a controller:
1. Open **MIDI** from the top bar.
2. Use **Import JSON** (via the built-in **Marquez File Browser**, auto-scanning bundled `assets/mappings` and local `.json` files) / **Export JSON** (via Android Storage Access Framework).
3. Or use **MIDI Learn Mode**: choose a **Deck Target** (`Deck A`, `Deck B`, `Master / Global`), choose a **VDJ Action**, tap **Learn**, and move any fader, knob, jog wheel, or pad on your hardware controller.

---

## Performance & Pro DJ Features

- **Landscape-Only Zero-Scroll Dual-Deck Console (`sensorLandscape`):** Authentic side-by-side Deck A, Center Mixer, and Deck B layout with zero scrolling and zero portrait tab switching. Supports normal and reverse landscape so USB-C/OTG cables can exit on either side.
- **Custom In-App File Browser & Auto-Finder (VDJ / Serato Style):** Replaces the system file manager with a built-in two-pane DJ browser (`FILES` in the top bar, or deck `+ MP4` / library `+ AUDIO` / `CRATE`). Automatically scans `MediaStore`, `Music`, `Downloads`, `VirtualDJ` (`database.xml`, `.vdjfolder`), `_Serato_` (`.crate`), `.m3u`/`.m3u8`, bundled/local MIDI `.json` mappings, and mounted folder trees—with zero broad storage permissions.
- **Dedicated Real-Time MP4 Video Mix Studio (`VIDEO`):** Isolated from the center mixer knobs in its own stage overlay, enabling hardware-accelerated dual-deck MP4 video playback with sound, real-time crossfading, and **Blend**, **Wipe L/R**, **Split**, and **Zoom** transitions.
- **Dedicated Stems 2.0 Studio & Stem Button Library (`STEMS`):** Isolated, collision-free overlay separating real-time `VOX`, `INST`, `BASS`, and `DRUM` faders/mutes (`DUAL`, `DECK A`, `DECK B`) from a curated **Stem Button Library** (`ACAPELLA`, `INSTRUMENTAL`, `DRUMS + BASS`, `DROP / NO DRUM`, `VOX ECHO OUT`, `BASS SWAP A⇄B`, `A VOX + B INST`, `RESET DECK`).
- **Enlarged Vinyl JogWheels with Auto Song Artwork / Music Logo:** Maximized touch-sensitive vinyl platters featuring rotating embedded cover art (or an auto-rendered glowing vector music logo) inside the center hub, plus dedicated collision-free `PADS`, `TOOLS`, `STEMS`, `SAMPLER`, and `VIDEO` launchers with large, high-legibility Play Store-grade controls.
- **Focused Pro Center Mixer (`3-BAND EQ`, `FX PAD`, `X-OVR`):** Clean center knobs for Gain, 3-Band EQ + Kills, Filter, 2D XY FX with stem targeting, 3-Way Frequency Crossover, `PFL A / B` cue, `TAP BPM`, Master Volume, and Crossfader Curve—zero video or sampler clutter inside the knobs area.
- **Empty User-Assignable Custom Sampler Studio (`SAMPLER`):** 8 low-latency SoundPool audio pads that start completely empty (`EMPTY`) with zero pre-built SFX, letting you assign your own audio tracks per slot via the in-app File Browser.
- **Extensions Store:** Bundled controller mapping/macro packs and custom `https://` JSON mapping downloads inside **Settings → Extensions**.
- **Aesthetic Crate Vault with Swipe-to-Load Gestures:** Browse crates with Camelot Harmonic Match badges, auto-found VDJ/Serato crates, local MP4/audio import, and spring-animated **Swipe Left → Deck A / Swipe Right → Deck B** gestures.
- **Dual Parallel Stacked Waveforms & Phase Meter:** Full-width aligned scrolling Deck A and Deck B waveforms across the top of the console, with beatgrid ticks, live BPM delta (`BEAT LOCKED`), and harmonic key matching.
- **XY Touch FX Pad & Stem-Targeted FX:** Drag across the 2D XY pad to modulate FX rate and wet/dry depth simultaneously, and route FX exclusively to `ALL`, `VOX`, or `DRUM` stems.
- **Animated Startup Intro with Audio FX & Automatic Session Auto-Save:** Launches with an animated club stage intro + synchronized offline SoundPool FX sweep (tap to skip anytime), and automatically saves/restores your loaded decks, faders, stems, EQ, FX, video positions, and set timer whenever returning from the Home screen or background.
- **Slip Mode, Key Shift, Instant Doubles & Safe Exit:** Per-deck `SLIP`, semitone `KEY - / +`, `DBL`, one-tap **Auto-Fade**, Left-Handed layout mirroring, Booth Night/High-Contrast modes, Recording & Session Log, and `EXIT` confirmation controls across the console, Library, and Settings.
- **Accessibility:** All primary controls meet `48dp` minimum touch targets and expose TalkBack `contentDescription` labels.

---

## Building & Getting the APK for Device Testing

1. **AI Studio Export / APK Menu:** Export the project to GitHub or generate an APK directly from the AI Studio settings menu.
2. **Automated GitHub APK Release:** Once pushed to GitHub, `.github/workflows/android-apk.yml` automatically builds `Marquez-DJ-Pro-debug.apk` on every push (or manual workflow run), uploads it as a build artifact, and attaches it to a GitHub Release so you can download and install it directly on your Android phone or tablet.

