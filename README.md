# 🪐 MediaSave

<p align="center">
  <img src="https://img.shields.io/badge/Kotlin-Native-7f52ff?style=for-the-badge&logo=kotlin" alt="Kotlin Badge"/>
  <img src="https://img.shields.io/badge/Jetpack_Compose-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Compose Badge"/>
  <img src="https://img.shields.io/badge/Material_3-7C4DFF?style=for-the-badge&logo=materialdesign&logoColor=white" alt="Material Design 3 Badge"/>
  <img src="https://img.shields.io/badge/Theme-Elegant_Dark-211F24?style=for-the-badge" alt="Theme Badge"/>
</p>

**MediaSave** is a premium, single-screen TikTok and YouTube instant media grabber. Designed natively with Kotlin and Jetpack Compose, the application allows users to parse and download high-definition (HD) video streams or extract high-fidelity MP3 audio directly to their device’s storage.

The interface is curated around the modern **"Elegant Dark"** aesthetic, emphasizing generous negative space, sleek lavender accent colors, high-contrast borders, and detailed real-time downloading cues.

---

## ✨ Key Features

- **⚡ Instant Link Extraction**: Simply paste your YouTube or TikTok URLs to capture video or audio feeds immediately.
- **📋 Smart Clipboard Paste**: Includes a safe one-touch clipboard detection system designed to grab URL chains instantly.
- **🎨 Elegant Dark Visuals**: A gorgeous palette crafted with Material 3 dynamic guidelines (`#1C1B1F` deep backdrop, `#2B2930` surface cards, and glowing `#D0BCFF` lavender accents).
- **🔊 Format Versatility**: Seamlessly toggle between full-resolution HD video formats and clean, audio-only MP3 extractions.
- **🗃️ Offline Persistence**: Features a built-in Room database to track, play, share, or delete historic downloads securely.
- **📊 Interactive Metrics**: Live stream-buffer indicators, progress percentages, and clean visual ripples that elevate user tactile feedback.

---

## 🎨 Visual Identity (Elegant Dark)

The visual scheme is hand-tailored to provide an ultra-modern luxury app experience:

| Element | Color Space Hex | Visual Purpose |
| :--- | :--- | :--- |
| **Deep Background** | `#1C1B1F` | Soft, dark-mode canvas to minimize eye strain. |
| **Surface Containers** | `#2B2930` | Raised cards, text fields, and panels. |
| **Active Highlight** | `#D0BCFF` | Secondary glowing lavender for primary buttons & active tracks. |
| **Glow Accent** | `#E8DFFF` | Subtle transitions and custom highlights. |
| **Primary Typography** | `#E6E1E5` | High-readability bone-white text weight. |
| **Subtitles / Borders** | `#49454F` | Crisp boundaries and elegant structural dividers. |

---

## 🛠️ Architecture & Tech Stack

This app follows professional Android architecture practices:
- **UI Framework**: Jetpack Compose using modern declarative design patterns.
- **Language**: 100% Kotlin with asynchronous Coroutines and clean StateFlow handlers.
- **State Architecture**: MVVM (Model-View-ViewModel) isolating view layouts from server callbacks and local database updates.
- **Database Engine**: Room SQLite repository for caching media link histories, status logs, and platform origins.
- **Network Module**: Type-safe REST clients integrating multi-instance backend workers designed for reliable API fetch pipelines.

---

## 📲 How to Run and Install on Your Device

Google AI Studio makes running and installing **MediaSave** incredibly simple! You can choose either of the two pathways below depending on your workflow:

### Pathway A: Direct APK Installation (Quickest)
1. In the **Google AI Studio Build** browser window, look at the **upper right-hand menu/bar**.
2. Click on the **Settings/Project Menu** (three dots/icon).
3. Select **Export / Build APK** (or "Generate APK").
4. Once compiled, send the resulting `.apk` file directly to your Android device via cloud storage, email, or a USB cable.
5. Tap the APK on your phone to install (make sure to enable *"Install from Unknown Sources"* if prompted). Enjoy MediaSave!

### Pathway B: Local Development via Android Studio
1. Export the source code from AI Studio as a **ZIP** file or push directly to **GitHub** using the top action buttons.
2. Unzip and launch **Android Studio** (Koala or newer recommended).
3. Select **Open An Existing Project** and navigate to the project root.
4. Let Gradle sync and resolve all dynamic Version Catalog dependencies.
5. Click **Run** (`Shift + F10`) to launch the app on your physical device or an emulator.

---

<p align="center">
  <i>Crafted with care by the AI Coding Assistant. Built inside Google AI Studio. 🌌</i>
</p>
