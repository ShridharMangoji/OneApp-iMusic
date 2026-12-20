# Google Play Store Listing — OneApp: iMusic

## App Identity
- **App Title (14 chars, limit 30):** OneApp: iMusic
- **Package Name:** `com.minutetoplay.allInOneApp`
- **Category:** Music & Audio
- **Content Rating:** Everyone
- **Price:** Free (Contains Ads)
- **Target Orientation:** Portrait

## Short Description (78 chars, limit 80)
Music player with live 2D, 3D, 4D & 8D spatial audio, equalizer and playlists.

## Full Description
Transform every song into a breathtaking sonic experience with **OneApp: iMusic** — a modern dark-neon Android music player engineered with a real-time 2D, 3D, 4D, and 8D binaural spatial audio engine.

### Real-Time Immersive Audio Studio
Switch seamlessly between four live audio modes while your song keeps playing — no restarts, no lost position, and zero harsh clicks:
- **2D Stereo:** Pure, faithful stereo playback with direct processing bypass, stereo balance, and precision EQ.
- **3D Spatial:** HRTF-based binaural soundstage widening with depth, virtual distance, early reflections, and optional sensor head tracking.
- **4D Immersive:** Dynamic surround movement powered by a bass-reactive envelope follower, 5 presets (Cinema, Concert, Club, Deep Bass, Immersive Surround), and optional synchronized haptic feedback.
- **8D Binaural:** Smooth automated 360° binaural trajectory (Clockwise, Counterclockwise, Left ↔ Right, Right ↔ Left, Front ↔ Back) with adjustable speed, intensity, depth, smoothness, bass enhancement, and stereo width.

### Pro 5-Band & 10-Band Equalizer
Fine-tune every frequency with real biquad peaking filters, 10 classic presets (Normal, Rock, Pop, Jazz, Classical, Dance, Hip-Hop, Electronic, Vocal, Acoustic), low-shelf Bass Boost, Treble clarity, Virtualizer width, soft-knee clipping protection, and custom saved presets.

### Complete Local Music Library & Background Playback
- Scans MP3, M4A, AAC, FLAC, WAV, OGG, and Opus via Android MediaStore plus safe Storage Access Framework importing.
- Browse by Songs, Albums, Artists, Playlists, Folders, Genres, Favorites, Recently Played, and Recently Added.
- Built on **AndroidX Media3 / ExoPlayer** with a persistent background `MediaSessionService`, lock-screen & notification controls, Bluetooth media support, audio focus handling, and automatic headphone-disconnect pause.
- Queue management, playlists with reordering, local LRC synchronized lyrics editor, Sleep Timer with gradual volume fade-out, instant search across your entire library, and a floating Share button.

### Beautiful Dark Neon Interface
Enjoy deep midnight aesthetics with glowing magenta, violet, and cyan accents, live audio-reactive spectrum bars, a real-time spatial radar visualizer, customizable accent themes, and Dark / Light / System mode support.

*Headphones are recommended to experience the full depth of 3D, 4D, and 8D binaural audio.*

---

## Release Notes (v1.0.0)
- Initial release of OneApp: iMusic.
- Live 2D, 3D, 4D, and 8D real-time DSP audio engine with smooth mid-song switching.
- 5-band & 10-band equalizer, bass boost, treble, virtualizer, and custom presets.
- Local MediaStore library scanner, SAF audio import, playlists, queue, LRC lyrics, and sleep timer.
- Integrated AdMob monetization and floating Share button.

## Keywords / Tags
music player, 8D audio, 3D spatial audio, 4D bass, binaural audio, equalizer, bass boost, offline music player, MP3 player, FLAC player, playlists, LRC lyrics, sleep timer, neon dark theme

## Data Safety & Permissions Summary
- **READ_MEDIA_AUDIO / READ_EXTERNAL_STORAGE (maxSdk 32):** Used strictly to discover and play user's local audio files on device.
- **POST_NOTIFICATIONS:** Shows foreground playback controls.
- **VIBRATE:** Powers optional synchronized bass haptic feedback in 4D mode.
- **INTERNET / ACCESS_NETWORK_STATE / AD_ID:** Required for Google AdMob advertising SDK.
- All playlists, favorites, history, lyrics, and audio presets remain strictly local on-device via Room & DataStore.

## AdMob Units Configured
- **App ID:** `ca-app-pub-6160291948538914~2057595586`
- **App Open Ad:** `ca-app-pub-6160291948538914/6053576219`
- **Banner Ad:** `ca-app-pub-6160291948538914/5123637923`
- **Interstitial Ad:** `ca-app-pub-6160291948538914/8871311244`
- **Native Advanced Ad:** `ca-app-pub-6160291948538914/5710282086`
- **Rewarded Ad:** `ca-app-pub-6160291948538914/1565179637`
- **Rewarded Interstitial Ad:** `ca-app-pub-6160291948538914/6245147908`

## Included Visual Assets in `/playstore_assets/`
- `icon_512.png` — 512×512 high-resolution Play Store launcher icon
- `feature_graphic_1024x500.png` — 1024×500 Play Store Feature Graphic
- `screenshot_1_home.png` — Phone showcase (1080×1920)
- `screenshot_2_player.png` — Now Playing showcase (1080×1920)
- `screenshot_3_studio.png` — Immersive Audio Studio showcase (1080×1920)
- `screenshot_4_equalizer.png` — Equalizer & Bass showcase (1080×1920)

## Build Instructions
```bash
# Debug APK
./gradlew :app:assembleDebug

# Unit tests
./gradlew :app:testDebugUnitTest

# Signed Release AAB (requires KEYSTORE_PATH, STORE_PASSWORD, KEY_PASSWORD env vars)
./gradlew :app:bundleRelease
```
