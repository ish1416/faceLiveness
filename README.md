# Face Liveness Detection - Android Application

**Aadhaar-Grade Biometric Authentication System**

This is a production-ready Android application implementing a sophisticated face liveness detection system. It operates entirely on-device using a combination of Google MediaPipe and custom TensorFlow Lite models to verify that a user is a live human being and not a spoof (photo, video, mask).

---

## 🏗️ Detailed Project Structure

The project follows a modern Android Architecture (MVVM) with Jetpack Compose for UI.

```
android/
├── app/
│   ├── src/
│   │   └── main/
│   │       ├── assets/                        # 🧠 ML Models & Configs
│   │       │   ├── liveness.tflite           # Custom Temporal Liveness Model (Core)
│   │       │   ├── face_detection_short_range.tflite  # MediaPipe Face Detector
│   │       │   ├── face_landmarker.task      # MediaPipe Face Mesh (for Blinks)
│   │       │   └── README_MODEL.txt          # Model metadata
│   │       │
│   │       ├── java/com/aadhaar/faceliveness/
│   │       │   ├── core/                      # ⚙️ Core Logic & ML Engines
│   │       │   │   ├── LivenessEngine.kt     # State machine (Idle -> Detecting -> Analyzing)
│   │       │   │   ├── TFLiteRunner.kt       # Interpreter for liveness.tflite
│   │       │   │   ├── Preprocessor.kt       # Tensor preparation (Crop, Resize, Normalize)
│   │       │   │   ├── BlinkDetector.kt      # EAR-based blink detection logic
│   │       │   │   └── LivenessConfig.kt     # Immutable system constants
│   │       │   │
│   │       │   ├── ui/                        # 🎨 Jetpack Compose UI
│   │       │   │   ├── screens/
│   │       │   │   │   ├── CameraScreen.kt   # CameraX preview + Overlays
│   │       │   │   │   ├── ResultScreen.kt   # Success/Failure animations
│   │       │   │   │   ├── LandingScreen.kt  # User instructions
│   │       │   │   │   └── SplashScreen.kt   # App initialization
│   │       │   │   └── theme/                # Material 3 Design System
│   │       │   │
│   │       │   └── viewmodel/                 # 🧠 State Management
│   │       │       └── CameraViewModel.kt    # Connects UI to Camera & ML Pipelines
│   │       │
│   │       └── res/                           # 🖼️ Static Resources
│   │           ├── drawable/                 # Images (app_logo.png, etc.)
│   │           └── values/                   # Strings, Colors, Themes
│   │
│   └── build.gradle                          # App-level build config
└── build.gradle                              # Project-level build config
```

---

## 🤖 On-Device Machine Learning Models

This application uses **three distinct ML models** working in concert to achieve liveness detection. All inference happens locally on the device (CPU/GPU) with zero network calls.

### 1. Face Detection Model (MediaPipe)
*   **File:** `face_detection_short_range.tflite`
*   **Source:** Google MediaPipe Tasks (`com.google.mediapipe:tasks-vision`)
*   **Purpose:** Locates the face in the camera frame.
*   **Usage:**
    *   **Input:** Live camera frame (YUV/Bitmap).
    *   **Output:** Bounding box coordinates (RectF) and confidence score.
    *   **Role:** Acts as the "gatekeeper." If no face is found, the pipeline stops. If a face is found, it provides the crop region for the next steps.

### 2. Face Landmarker Model (MediaPipe)
*   **File:** `face_landmarker.task` (Bundle containing model + metadata)
*   **Source:** Google MediaPipe Tasks
*   **Purpose:** Maps 468 3D points on the face surface.
*   **Usage in `BlinkDetector.kt`:**
    *   **Logic:** Calculates the **Eye Aspect Ratio (EAR)**.
    *   **Math:** Measures the distance between vertical eye landmarks vs. horizontal eye landmarks.
    *   **Decision:** If `EAR < 0.20` for ~50ms-1000ms, it registers a "Blink."
    *   **Role:** Used for **Active Liveness** (challenge-response) to ensure the subject is biologically active.

### 3. Liveness Detection Model (Custom TFLite)
*   **File:** `liveness.tflite`
*   **Type:** Temporal Convolutional Network (or similar temporal architecture)
*   **Purpose:** The "Brain" of the system. Determines if the face is real or a spoof.
*   **Usage in `TFLiteRunner.kt` & `Preprocessor.kt`:**
    *   **Input Tensor:** `(1, 16, 112, 112, 3)`
        *   `1`: Batch size
        *   `16`: **Frames** (It analyzes a video sequence, not just one photo)
        *   `112x112`: Resolution of the cropped face
        *   `3`: RGB Channels
    *   **Normalization:** ImageNet Standard
        *   Mean: `[0.485, 0.456, 0.406]`
        *   Std:  `[0.229, 0.224, 0.225]`
    *   **Output Tensor:** `(1, 2)` -> `[Spoof Probability, Live Probability]`
    *   **Decision:** If `Live Probability > 0.55`, the user passes **Passive Liveness**.

---

## 🔄 The Liveness Pipeline (Step-by-Step)

How a frame travels from the camera to a "Live" verdict:

1.  **Capture:** `CameraX` captures a frame at ~30 FPS.
2.  **Detection:** `FaceDetector` scans the frame.
    *   *No Face?* -> Show "Look at camera" prompt.
    *   *Face Found?* -> Proceed.
3.  **Landmarks:** `FaceLandmarker` checks for blinks.
    *   *Blinked?* -> Increment blink counter (Active Liveness).
4.  **Buffering:** `LivenessEngine` collects the cropped face image into a buffer.
    *   It waits until it has **16 frames** (approx. 0.5 - 1.0 seconds of data).
5.  **Preprocessing (`Preprocessor.kt`):**
    *   Takes the 16 frames.
    *   Resizes them to 112x112.
    *   Converts to Float32.
    *   Normalizes ( (pixel - mean) / std ).
    *   Packs them into a single `ByteBuffer`.
6.  **Inference (`TFLiteRunner.kt`):**
    *   The `ByteBuffer` is fed into `liveness.tflite`.
    *   The model runs (takes ~30ms).
7.  **Decision (`LivenessEngine.kt`):**
    *   The model returns a score (e.g., 0.98 Live).
    *   The engine checks: `Score > 0.55` AND `Blinks >= 2`.
    *   **Result:** ✅ Success or ❌ Spoof Detected.

---

## 🚀 Getting Started

### **Prerequisites**
- Android Studio Iguana or later
- Android SDK 34 (Android 14)
- Java 17 (Required for Gradle 8.0+)
- Gradle 8.0+

### **Setup Instructions**

1. **Clone and Open Project**
   ```bash
   # Open the 'android' folder in Android Studio
   cd android/
   ./gradlew build
   ```

2. **Configure JDK (Important)**
   - In Android Studio: **Settings → Build Tools → Gradle**
   - Set **Gradle JDK** to **"jbr-17"** or **"Embedded JDK (version 17)"**
   - This prevents Java version compatibility issues (Source Compatibility is set to JavaVersion.VERSION_17).

3. **Verify Assets**
   - **Logos**: Ensure `app_logo.png` and `yellowsense_logo.png` are present in `app/src/main/res/drawable/`.
   - **Models** (in `app/src/main/assets/`):
     - `liveness.tflite`
     - `face_detection_short_range.tflite`
     - `face_landmarker.task`

4. **Build and Run**
   ```bash
   ./gradlew assembleDebug
   adb install app/build/outputs/apk/debug/app-debug.apk
   ```
