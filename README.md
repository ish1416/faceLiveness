# Face Liveness Detection - Android Application

**Aadhaar-Grade Biometric Authentication System**

A production-ready Android application for face liveness detection using on-device machine learning. Built following the immutable backend contract specifications.

---

## 🏗️ Architecture Overview

### **Core Components**
- **LivenessEngine.kt** - Main orchestrator implementing state machine logic
- **Preprocessor.kt** - Tensor preprocessing following exact contract specifications  
- **TFLiteRunner.kt** - TensorFlow Lite model inference
- **BlinkDetector.kt** - Active liveness detection using Eye Aspect Ratio (EAR)
- **LivenessConfig.kt** - Immutable configuration matching backend contract

### **UI Components**
- **SplashScreen** - Premium animated splash with logo
- **LandingScreen** - Trust-oriented onboarding with features and FAQ
- **CameraScreen** - Real-time liveness detection with CameraX
- **ResultScreen** - Success/failure states with smooth animations

---

## 📱 App Flow

```
Splash (1.5s) → Landing Page → Camera Detection → Result Screen
                     ↑              ↓
                     └── Retry ←────┘
```

### **Detection Pipeline**
```
CameraX → Frame → Face Detection (MediaPipe) → Preprocessor → TFLite Model
                                                      ↓
Result ← Active Liveness (Blink) ← Decision Logic ← Score
```

---

## 🔧 Technical Specifications

### **Contract Compliance**
- **Input Tensor**: `(1, 16, 112, 112, 3)` - Batch, Frames, Height, Width, Channels
- **Color Format**: RGB (not BGR)
- **Normalization**: ImageNet standard (mean=[0.485, 0.456, 0.406], std=[0.229, 0.224, 0.225])
- **Temporal Order**: frame[0] = oldest, frame[15] = newest
- **Decision Threshold**: score ≥ 0.55 → LIVE

### **Performance Requirements**
- **Frame Processing**: ≤ 50ms per frame
- **Model Inference**: ≤ 30ms
- **Memory Usage**: ≤ 100MB peak
- **UI Thread**: Never blocked (0ms tolerance)

### **Security Features**
- **100% On-Device**: No server calls for inference
- **No Data Persistence**: Biometric data never stored
- **Memory Clearing**: Automatic cleanup after processing
- **Anti-Tampering**: Input validation and bounds checking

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
   - **Models**:
     - `liveness.tflite`: The converted backend model (Must be in `app/src/main/assets/`).
     - `face_detection_short_range.tflite`: MediaPipe detector (Must be in `app/src/main/assets/`).
     - `face_landmarker.task`: MediaPipe task file (Must be in `app/src/main/assets/`).

4. **Build and Run**
   ```bash
   ./gradlew assembleDebug
   adb install app/build/outputs/apk/debug/app-debug.apk
   ```

### **Dependencies**
```gradle
// Core Android
implementation 'androidx.core:core-ktx:1.12.0'
implementation 'androidx.lifecycle:lifecycle-runtime-ktx:2.7.0'
implementation 'androidx.activity:activity-compose:1.8.2'

// Camera
implementation 'androidx.camera:camera-core:1.3.1'
implementation 'androidx.camera:camera-camera2:1.3.1'

// ML Pipeline
implementation "com.google.mediapipe:tasks-vision:0.10.14"
implementation 'org.tensorflow:tensorflow-lite:2.14.0'
implementation 'org.tensorflow:tensorflow-lite-gpu:2.14.0'
```
