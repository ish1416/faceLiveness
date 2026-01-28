package com.aadhaar.faceliveness.core

/**
 * Liveness Configuration - Immutable Contract Implementation
 * All values must match ANDROID_CONTRACT.md exactly
 */
object LivenessConfig {
    // Tensor Specifications (IMMUTABLE)
    const val NUM_FRAMES = 16
    const val FRAME_HEIGHT = 112
    const val FRAME_WIDTH = 112
    const val CHANNELS = 3
    
    // Input tensor shape: (1, 16, 112, 112, 3)
    val INPUT_SHAPE = intArrayOf(1, NUM_FRAMES, FRAME_HEIGHT, FRAME_WIDTH, CHANNELS)
    
    // ImageNet Normalization (IMMUTABLE)
    val MEAN_RGB = floatArrayOf(0.485f, 0.456f, 0.406f)
    val STD_RGB = floatArrayOf(0.229f, 0.224f, 0.225f)
    
    // Decision Logic (IMMUTABLE)
    const val PASSIVE_THRESHOLD = 0.55f
    const val HIGH_CONFIDENCE_THRESHOLD = 0.75f
    const val MINIMUM_PASSIVE_THRESHOLD = 0.35f
    
    // Performance Requirements (IMMUTABLE)
    const val MAX_PROCESSING_TIME_MS = 5000L
    const val FRAME_PROCESSING_BUDGET_MS = 50L
    const val INFERENCE_BUDGET_MS = 30L
    
    // Face Detection
    const val MIN_FACE_DETECTION_RATE = 0.70f
    const val MIN_FACE_SIZE = 80
    const val FACE_PADDING = 20
    
    // Active Liveness - Human-calibrated for real blinks
    const val BLINKS_REQUIRED = 2
    const val ACTIVE_TIMEOUT_MS = 10000L
    const val BLINK_EAR_THRESHOLD = 0.20f  // Relaxed for real human blinks
    const val BLINK_CONSEC_FRAMES = 2
    const val MIN_BLINK_DURATION_MS = 50L   // Minimum blink duration
    const val MAX_BLINK_DURATION_MS = 1000L // Maximum blink duration
    
    // UI Timing
    const val SCAN_DURATION_MS = 2000L
    const val REQUIRED_STABLE_FRAMES = 10
}