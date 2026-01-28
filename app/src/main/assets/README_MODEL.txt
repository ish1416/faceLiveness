# TensorFlow Lite Model Placeholder
# 
# This file should be replaced with a real liveness.tflite model
# Generated from the backend using export_to_tflite.py
#
# Expected input: (1, 16, 112, 112, 3) - batch, frames, height, width, channels
# Expected output: (1, 1) - single liveness score [0, 1]
#
# To generate real model:
# 1. Train model using backend pipeline
# 2. Run: python export_to_tflite.py
# 3. Copy generated .tflite file here as "liveness.tflite"