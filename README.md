# Face Liveness Detection - Android App & Backend Integration

This repository contains the complete Android application for Face Liveness Detection, including the integration pipeline for TensorFlow Lite models.

## 📌 Project Overview
This app performs on-device face liveness detection to distinguish between real human faces and spoof attempts (photos, screens, masks).

**Key Features:**
- **Passive Liveness:** Uses a temporal TFLite model to analyze 16-frame video sequences.
- **Active Liveness:** Detects user blinks and head movements (if enabled).
- **Face Detection:** Uses MediaPipe Face Detection (Short Range).
- **Privacy:** All processing happens on-device; no images are sent to a cloud server for inference.

---

## 🏗️ Architecture & Model Pipeline
The app does NOT use the raw Python backend code directly. Instead, it uses a **converted TFLite model**.

### 1. The Pipeline
1.  **Face Detection:** MediaPipe detects faces in the camera stream.
2.  **Preprocessing:**
    - The face is cropped and resized to **112x112 pixels**.
    - Frames are collected into a buffer of **16 frames**.
    - Pixels are normalized using ImageNet standards.
3.  **Inference:**
    - The `liveness.tflite` model receives the tensor `(1, 16, 112, 112, 3)`.
    - It outputs a score `[spoof_prob, live_prob]`.
4.  **Decision:**
    - If `live_prob > 0.55`, the user is considered "Live".

---

## �️ Backend to Android Conversion Guide
The backend team produces the model in Python (TensorFlow/Keras or PyTorch). This must be converted to `.tflite` for Android.

### 📝 Model Contract (Strict Requirements)
The Android app expects the model to strictly follow this contract:
- **Input Shape:** `(1, 16, 112, 112, 3)` (Batch=1, Frames=16, Height=112, Width=112, Channels=RGB)
- **Input Type:** `float32`
- **Normalization:** ImageNet (Mean: `[0.485, 0.456, 0.406]`, Std: `[0.229, 0.224, 0.225]`)
- **Output Shape:** `(1, 2)` (Probabilities for `[SPOOF, LIVE]`)

### 🔄 How to Convert (Python → TFLite)

#### Option A: Keras/TensorFlow (Recommended)
If your model is in Keras (`.h5` or SavedModel), use this script to convert it:

```python
import tensorflow as tf

# 1. Load the trained Keras model
model = tf.keras.models.load_model("path/to/your_model.h5")

# 2. Convert to TFLite
converter = tf.lite.TFLiteConverter.from_keras_model(model)

# 3. Apply Optimizations (Optional but recommended)
converter.optimizations = [tf.lite.Optimize.DEFAULT]

# 4. Convert and Save
tflite_model = converter.convert()

with open("liveness.tflite", "wb") as f:
    f.write(tflite_model)
print("Conversion successful: liveness.tflite")
```

#### Option B: PyTorch → ONNX → TFLite
If your model is in PyTorch:
1.  Export to ONNX:
    ```python
    import torch
    dummy_input = torch.randn(1, 16, 112, 112, 3) # Match the input shape!
    torch.onnx.export(model, dummy_input, "model.onnx", opset_version=13)
    ```
2.  Convert ONNX to TensorFlow (using `onnx-tf`).
3.  Convert TensorFlow to TFLite using the script above.

---

## 📂 Project Structure
- **`app/src/main/java/`**: Source code (Kotlin).
- **`app/src/main/assets/`**: Contains the `.tflite` models.
    - `liveness.tflite`: The converted backend model.
    - `face_detection_short_range.tflite`: MediaPipe detector.
- **`app/src/main/res/`**: UI layouts and resources.

## � How to Build
1.  Open this folder in **Android Studio**.
2.  Wait for Gradle Sync to complete.
3.  Connect a device or emulator.
4.  Click **Run**.
