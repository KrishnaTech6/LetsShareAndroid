---

# LetsShare 📱🖥️

An Android application that allows devices to **register with a backend server** and **share their screens in real-time** over WebSocket.
Built using **Jetpack Compose**, **Dagger Hilt**, **Retrofit**, and **Android MediaProjection API**.

---

## 📑 Table of Contents

* [Introduction](#introduction)
* [Features](#features)
* [Architecture](#architecture)
* [Installation](#installation)
* [Configuration](#configuration)
* [Usage](#usage)
* [Dependencies](#dependencies)
* [Troubleshooting](#troubleshooting)
* [Contributors](#contributors)
* [License](#license)

---

## 🚀 Introduction

**LetsShare** is designed to enable device registration and **remote screen sharing**.

* Each device registers itself with the server using a **unique device ID** and **device name**.
* After registration, the app establishes a **WebSocket connection** to receive commands (`START_STREAM`, `STOP_STREAM`).
* The app captures screen frames, compresses them into JPEG, and streams them over WebSocket.

This is useful for **remote assistance, demos, or monitoring purposes**.

---

## ✨ Features

* 📡 **Device Registration** via REST API (`/api/register`)
* 🔄 **Real-time WebSocket Communication** for streaming commands
* 🖥️ **Screen Capture** using Android’s `MediaProjectionManager`
* 📷 **Frame Compression** (JPEG @ \~30% quality) before streaming
* 🔔 **Push Notification Permission Handling** (Android 13+)
* ⚡ **Foreground Service** for ongoing screen capture
* 🔄 **Auto-reconnect WebSocket** when disconnected

---

## 🏗️ Architecture

* **MVVM** pattern with `ViewModel` for state handling
* **Hilt DI** for dependency injection
* **Retrofit** for REST API calls
* **WebSocket (Java-WebSocket)** for real-time streaming
* **Service + MediaProjection** for screen capture
* **Jetpack Compose** for UI

---

## 🛠️ Installation

### Prerequisites

* Android Studio **Arctic Fox (2020.3.1)** or newer
* Android device/emulator running **Android 8.0 (API 26)+**
* Backend server with endpoints:

  * `POST /api/register` (for device registration)
  * `ws://<server-ip>:8080/ws/screen` (for WebSocket screen sharing)

### Steps

1. Clone the repo:

   ```bash
   git clone https://github.com/your-username/letsshare.git
   cd letsshare
   ```
2. Open in **Android Studio**.
3. Sync Gradle dependencies.
4. Update `AppModule.kt` → change `baseUrl` to your backend URL:

   ```kotlin
   .baseUrl("http://<your-ip>:8080/api/")
   ```
5. Run on a physical device or emulator.

---

## ⚙️ Configuration

* **Device Registration**

  ```kotlin
  DeviceRequest(
      deviceId = ANDROID_ID,
      deviceName = Build.MODEL
  )
  ```
* **WebSocket URL Format**

  ```
  ws://<server-ip>:8080/ws/screen?role=sender&deviceId=<deviceId>
  ```

---

## 📲 Usage

1. **Register Device**

   * Open the app and tap **Register Device**.
   * The device will send its ID & name to the backend.
   * On success, the WebSocket connection is established.

2. **Start Screen Sharing**

   * The server sends `"START_STREAM"`.
   * User is prompted to grant **screen capture permission**.
   * Streaming starts.

3. **Stop Screen Sharing**

   * The server sends `"STOP_STREAM"`.
   * The app pauses or stops streaming.

---

## 📦 Dependencies

* [Hilt](https://dagger.dev/hilt/) – Dependency Injection
* [Retrofit](https://square.github.io/retrofit/) – Networking
* [Gson Converter](https://github.com/square/retrofit/tree/master/retrofit-converters/gson) – JSON serialization
* [Java-WebSocket](https://github.com/TooTallNate/Java-WebSocket) – WebSocket client
* [Jetpack Compose](https://developer.android.com/jetpack/compose) – UI toolkit

---

## 🐛 Troubleshooting

* **WebSocket not connecting?**

  * Ensure emulator uses `10.0.2.2` for host machine loopback.
  * Replace with actual server IP if on physical device.

* **Streaming not starting?**

  * Ensure **notification permission** is granted (Android 13+).
  * Check server logs for `"START_STREAM"` commands.

* **App crashes when capturing screen?**

  * Verify **MediaProjection permission** is granted.

