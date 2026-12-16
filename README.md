# PoseFrame

A native Android pose-overlay camera app inspired by SOVS / Pose Camera — designed to frame portraits, street shots, and couple photos with clean translucent line-art guides.

> **Tested on hardware:** Built and verified on **Samsung Galaxy S24 Ultra** (multi-lens zoom, tap-to-focus, and S Pen pose sketching).

---

## Screenshots

<table>
  <tr>
    <td align="center"><b>Live Editorial Overlay</b></td>
    <td align="center"><b>Pose Packs Menu</b></td>
    <td align="center"><b>AI Vision Pose Advisor</b></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/camera-overlay.png" width="240" alt="Live Editorial Overlay on S24 Ultra" /></td>
    <td align="center"><img src="docs/screenshots/pose-packs.png" width="240" alt="Pose Packs Menu on S24 Ultra" /></td>
    <td align="center"><img src="docs/screenshots/ai-advisor.png" width="240" alt="AI Vision Pose Advisor on S24 Ultra" /></td>
  </tr>
</table>

---

## Features

- **Curated Editorial Pose Packs (`Packs`)** — Visual 2-column preview menu with live line-art previews and posing tips:
  - **Editorial**: Jawline Hand, Side Profile, Hair Tuck, Over Shoulder, Circle Guide
  - **Street**: Cafe Table, Candid Walk, Wall Lean, Steps Seated, Power Stance
  - **Couples**: Slow Dance, Back Hug, Hand Walk, Forehead
- **S Pen & Finger Draw Mode (`Draw`)** — Sketch custom pose outlines directly over the live camera viewfinder with Undo, Clear, and persistent local saving.
- **Ghost Photo Overlay (`+ Ghost`)** — Import any reference photo from your Gallery as a semi-transparent overlay with opacity control, mirror flip, and optional lock/unlock to drag & resize.
- **AI Vision Pose Advisor (`AI`)** — OpenAI-compatible vision client supporting **Gemini**, **OpenAI**, **OpenRouter**, or any custom endpoint (API Base URL, API Key, and **Fetch Models** list). Analyzes the live camera scene and suggests 3 matching poses with framing tips.
- **S24 Ultra Camera Controls**:
  - `0.6x / 1x / 3x / 5x` lens pills + smooth zoom slider + pinch-to-zoom
  - Static overlay by default so tapping the viewfinder triggers AF/AE focus & metering
  - Front/Back camera switch, Flash (`Off / On / Auto`), Timer (`3s / 10s`), Aspect Ratio (`4:3 / 16:9 / 1:1`)
  - Toggleable rule-of-thirds grid & accelerometer pitch/roll horizon level
  - Clean captures saved directly to `Pictures/PoseCamera` via Android `MediaStore` with corner thumbnail preview (Share / Delete)

---

## Install

### Option 1: GitHub Actions APK
Download the latest `PoseFrame-debug-apk` artifact directly from [GitHub Actions](https://github.com/SirCoolMind/AndroidPoseCamera/actions) (or from **Releases** on tagged builds) and sideload on your Android device.

### Option 2: Build & Install Locally
Requires JDK 17 and Android SDK (API 35):

```powershell
.\gradlew.bat assembleDebug
adb install -r .\app\build\outputs\apk\debug\app-debug.apk
```

---

## Tech Stack

- **Kotlin** & **Jetpack Compose** (Material 3)
- **AndroidX CameraX** (`camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view`)
- **Coil** (`coil-compose`) for Ghost photo & thumbnail loading
- **Android MediaStore** & **SensorManager**
- **GitHub Actions** (`ubuntu-latest`, JDK 17, Gradle cache)
