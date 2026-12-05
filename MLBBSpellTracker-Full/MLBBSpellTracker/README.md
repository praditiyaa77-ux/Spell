# MLBB Spell Tracker (Android / Kotlin)

Project contains a floating cooldown HUD for the 12 listed Battle Spells and an **experimental, on-device screen-capture/template-matching pipeline**.

## Build

1. Open this folder in Android Studio (recent version with Android Gradle Plugin support).
2. Let Gradle sync.
3. Build > Build APK(s).
4. Install the debug APK on an Android 8.0+ device.

## Run

- Open the app and allow **Display over other apps**.
- Tap **AKTIFKAN FLOATING OVERLAY** for manual timers.
- Tap **AKTIFKAN DETEKSI OTOMATIS (BETA)** and approve Android's screen-capture prompt.
- Android displays its ongoing screen-capture notification while capture is active.
- Tap **MATIKAN OVERLAY & DETEKSI** to stop both services.

Screen frames are processed locally. The app does not read MLBB process memory, inject code, or send captured frames to a server.

## Important: automatic detection is a prototype, not production-ready

The capture pipeline is implemented, but the spell template dataset is **not included**. Therefore automatic detection will not identify spells until valid gameplay reference crops are added. Put PNG crops in:

`app/src/main/assets/spell_templates/`

Use these exact filenames:

`execute.png`, `retribution.png`, `inspire.png`, `sprint.png`, `revitalize.png`, `aegis.png`, `petrify.png`, `purify.png`, `flameshot.png`, `flicker.png`, `arrival.png`, `vengeance.png`.

Templates must show the *actual on-screen visual cue at the moment of spell use*, not just a static spell selection icon. The current beta matcher resizes each crop to 24x24 and searches for a close visual match in the captured frame. It uses a conservative similarity threshold and a per-spell debounce. It can miss events or produce false positives, and it does not yet distinguish enemy casts from allied casts. It is not a trained AI model or a guarantee of automatic detection.

For a useful dataset, collect multiple labelled examples per spell from real gameplay at different screen resolutions, positions, heroes, map scenes, and effects. A robust next version should use a labelled dataset and a trained object-detection/classification model, then validate precision/recall against held-out match recordings. Do not advertise reliable detection until that testing is done.

## Cooldown values

Cooldown values in `Spell.kt` are starter values and must be checked against the current MLBB patch. The talent reduction is configurable in the app; verify the exact Pull Yourself Together effect and any conditions for the current patch before using it for match timing.
