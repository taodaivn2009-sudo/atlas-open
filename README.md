# Atlas Open — Minecraft Bedrock Client (No Premium, No Ads)

Clean-room, open-source rebuild of the Atlas Client architecture for Android (Minecraft Bedrock Edition):
- **100% Free**: All **74 mods**, HUD customization, color picker, watermark toggle, shader packs (`material.bin`), custom 4D skin geometry, and profile import/export are unlocked by default.
- **Zero Ads & Zero Trackers**: No AdMob, no AppLovin/MAE, no Play Billing, no Firebase/Crashlytics.
- **6 Languages Built-in**: Tiếng Việt (`vi`), English (`en`), Español (`es`), Bahasa Indonesia (`id`), Português (`pt`), Русский (`ru`).

## Project Architecture
- **Android Launcher (`app/src/main/java/com/atlasopen/client/`)**: Kotlin + Jetpack Compose + Material 3
  - `HomeScreen`: Detects installed `com.mojang.minecraftpe`, Safe Mode toggle, Play button.
  - `ModsScreen`: Search, category filters, grid/list layout, full settings modal for all 74 mods.
  - `HudEditorScreen`: Drag-and-drop 16:9 HUD canvas with snap guidelines, scale & opacity controls.
  - `ProfilesScreen`: Create, switch, delete, export/import profile JSON.
  - `ShadersAndSkinsScreen`: `material.bin` shader pack & 4D skin geometry pack management.
  - `SettingsScreen`: Language, UI scale, blur, watermark toggle, VSync, performance mode, gyro calibration.
- **Native C++20 Engine (`app/src/main/cpp/`)**:
  - `libatlas_open.so`: `ConfigManager`, `ModRegistry` (74 mods), `CoreMods`, `CommandManager`, `HookManager` (ARM64 pattern scanner + Safe Mode guard), `HudRenderer` (OpenGL ES 3.0), JNI bridge.
  - `libloader_open.so`: NativeActivity loader that loads `libminecraftpe.so` and attaches `libatlas_open.so`.

## Building the APK

### Option 1: GitHub Actions (Recommended — No local Android SDK needed)
1. Push `atlas-open/` to a GitHub repository.
2. Open the **Actions** tab → **Build Atlas Open APK** → **Run workflow** (or push to `main`).
3. Download `atlas-open-debug-apk` from the workflow **Artifacts**.

### Option 2: Android Studio
Open the `atlas-open/` folder in Android Studio (AGP 8.7.2, JDK 17, NDK 27.2.12479018, CMake 3.22.1) and click **Build → Build APK(s)**.
