# Private HAR: On-Device Human Activity Recognition

A modern, privacy-preserving Android application built with **Kotlin**, **Jetpack Compose**, and **Material 3**. It executes a 1D Convolutional Neural Network offline using **ONNX Runtime for Android** combined with a real-time **Sensor Calibration Layer** to classify human activities from motion sensors without sending data over the internet.

---

## 🔒 100% On-Device Privacy Architecture

- **Zero Internet Permissions**: The app does not declare `android.permission.INTERNET` in `AndroidManifest.xml`. By Android OS design, the app cannot transmit data outside the device.
- **Volatile In-Memory Processing**: Sensor readings are held only in a fixed 128-element rolling circular buffer in volatile RAM. No sensor logs or movement traces are written to disk.
- **Offline Machine Learning**: Powered by `com.microsoft.onnxruntime:onnxruntime-android`. The model runs entirely on the device's CPU via local inference.
- **Privacy-Safe Model Improvements**: Syncs model enhancements privately without sharing any personal movement data or sensor recordings.

---

## 📱 Navigation & Features

### Tab 1: Live Activity
- **Top Pill Badge**: `"100% On-Device • 0 MB Data Sent"`.
- **Hero Activity Card**: Large typography displaying current activity, dynamic vector icon, smooth confidence animation, and buffer progress.
- **Sensor Calibration Layer**:
  - Eliminates gravity axis shift and false "Lying Down" predictions when holding the phone in hand or carrying in a pocket.
  - Dynamically computes movement intensity ($\sigma_{mag}$) and normalized gravity vectors ($\hat{g}_y, \hat{g}_z$):
    - **Stationary Upright/Vertical**: Classified as **Standing**.
    - **Stationary Angled / Resting on Lap or Desk**: Classified as **Sitting**.
    - **Stationary Flat & Completely Still**: Classified as **Lying Down**.
    - **Moderate Rhythmic Step Motion**: Boosts **Walking** (or Upstairs/Downstairs) regardless of phone orientation.
    - **High-Impact Cadence**: Detects **Running** when acceleration spikes and rapid step cadence exceed the walking threshold.
- **Prediction Smoothing**: Averages calibrated probability vectors across the last 3 inference windows to prevent rapid label flickering.
- **Controls**: Interactive Start / Stop Detection button with real-time state feedback.
- **Activity Probabilities Breakdown**: Real-time distribution across all 7 activity classes.
- **Live Sensor Telemetry**: Live values for 3-axis accelerometer ($g$) and 3-axis gyroscope ($rad/s$), plus inference latency metrics.

### Tab 2: Privacy & Sync
- **Clean Privacy Status Card**:
  - **Offline Protection Active**
  - **0 MB Personal Data Shared**
- **Activity Summary Card**:
  - Live session tracker showing time spent in each of the 7 activities (Walking, Running, Walking Upstairs, Walking Downstairs, Sitting, Standing, Lying Down).
  - Clean "Reset" button to clear session metrics.
  - Simple note: `"Saved locally on this phone only."`
- **Sync Model Improvements**:
  - Interactive "Sync Model Improvements" button with a brief privacy-safe update animation.
  - Confirmation dialog: *"Your model was updated without sharing any personal movement data."*

---

## ⚙️ Technical Specifications

| Feature | Specification |
|---|---|
| **Model Format** | ONNX (`har_model.onnx` located in `app/src/main/assets/`) |
| **Input Tensor Name** | `sensor_window` |
| **Input Shape** | `[1, 6, 128]` (Float32) |
| **Channels Order** | `[acc_x, acc_y, acc_z, gyro_x, gyro_y, gyro_z]` |
| **Units** | Accelerometer in $g$ ($m/s^2 \div 9.81$), Gyroscope in $rad/s$ |
| **Sampling Rate** | 50 Hz (every 20 ms) |
| **Window Size** | 128 samples (~2.56 seconds sliding window) |
| **Inference Cadence** | Every 0.5 seconds (2 Hz) once the 128-sample window is primed |
| **Smoothing** | 3-window moving average over probability vectors |
| **Activities** | 7 Classes (Walking, Walking Upstairs, Walking Downstairs, Sitting, Standing, Lying Down, Running) |

### Activity Class Mapping (Indices 0–6)

| Index | Activity | Color | Description |
|---|---|---|---|
| **0** | **Walking** | Emerald Light | Regular continuous walking cadence |
| **1** | **Walking Upstairs** | Sky Blue | Incline & ascending stair cadence |
| **2** | **Walking Downstairs** | Indigo | Descent & stepping downward cadence |
| **3** | **Sitting** | Amber | Stationary seated resting posture |
| **4** | **Standing** | Emerald Primary | Upright stationary posture |
| **5** | **Lying Down** | Rose Red | Horizontal resting posture |
| **6** | **Running** | Vibrant Orange | High-cadence rhythmic running motion |

---

## 🛠️ Building & Running in Android Studio

1. Open **Android Studio**.
2. Select **Open** and choose `C:\PrivateHARApp` (or this folder).
3. Connect an Android phone (running Android 8.0 Oreo / API 26 or higher) with USB debugging enabled, or launch an Android Emulator.
4. Click **Run** (`Shift + F10`) to build and deploy the application.
