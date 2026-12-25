# IntentOS (v0.1.0)

**IntentOS** is a native Android Launcher with a futuristic dark purple design and a built-in AI Assistant preview.

---

## Features in v0.1

- **Home Screen**: Live clock and date, dynamic greeting, smart search bar, quick app shortcuts, and a one-tap **Ask IntentOS AI** button.
- **App Drawer**: Lists all installed launchable apps with icons and names, real-time search, and one-tap launching.
- **Natural-Language Local Search**: Search by app name or intent (for example, `"take a photo"` matches Camera, `"listen to music"` matches Spotify/Music) — 100% offline, no paid APIs.
- **AI Assistant (Placeholder Preview)**: Futuristic chat UI with local app-matching replies and an interactive microphone button UI (full AI & voice recognition planned for v0.2).
- **Settings**: One-tap Default Launcher setup, ambient dark purple wallpaper presets (*Nebula Glow*, *Obsidian Void*, *Cyber Amethyst*), and app version info.

---

## How to Build & Download the APK on Your Phone (No Computer Needed)

1. Open this GitHub repository in your Android phone's browser (Chrome).
2. Tap the **Actions** tab at the top of the page (if you don't see it, tap the menu icon or switch to Desktop site).
3. Tap **Build IntentOS Android APK** in the workflows list.
4. Tap **Run workflow** → **Run workflow** (green button) and wait 2–4 minutes for it to finish.
5. Once it shows a green checkmark, tap the completed workflow run and scroll down to **Artifacts**.
6. Tap **IntentOS-v0.1.0-debug-apk** to download the `.zip` file.
7. Open your phone's **Files** app, extract the `.zip` file, and tap `app-debug.apk` to install it (allow "Install unknown apps" for your browser/Files app if Android asks).

---

## How to Set IntentOS as Your Default Launcher

1. Open **IntentOS**.
2. Tap the **Settings** tab at the bottom.
3. Tap **Set as Default Launcher** and choose **IntentOS**.

---

## Technical Details

- **Package**: `app.intentos.launcher`
- **Tech Stack**: Kotlin, Jetpack Compose, Material 3, Gradle Kotlin DSL
- **SDK**: `minSdk 26` (Android 8.0+), `compileSdk 36` / `targetSdk 36` (Android 16)