package com.aadhaar.faceliveness.core

import android.graphics.Bitmap
import android.graphics.RectF
import android.os.Parcelable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.parcelize.Parcelize

/**
 * Liveness Engine - Main Orchestrator
 * Implements the state machine from core_pipeline.py
 */
class LivenessEngine {
    
    private val preprocessor = Preprocessor()
    private val blinkDetector = BlinkDetector()
    private var tfliteRunner: TFLiteRunner? = null
    
    // Session state
    private var sessionStart = System.currentTimeMillis()
    private var phase = LivenessPhase.ALIGNMENT
    private var phaseStart = System.currentTimeMillis()
    private var faceCrops = mutableListOf<Bitmap>()
    private var frameCount = 0
    private var lastPassiveScore = 0.0f
    private var alignmentStableFrames = 0
    private var challengeStart: Long? = null
    private var hasEmittedResult = false
    
    // State flows for UI
    private val _currentState = MutableStateFlow(
        LivenessState(
            phase = LivenessPhase.ALIGNMENT,
            instruction = "Position your face in the camera",
            progress = 0f,
            faceDetected = false,
            isAligned = false,
            result = null
        )
    )
    val currentState: StateFlow<LivenessState> = _currentState.asStateFlow()
    
    private val _blinkState = MutableStateFlow(BlinkState(0, 0, 0f))
    val blinkState: StateFlow<BlinkState> = _blinkState.asStateFlow()
    
    fun initialize(tfliteRunner: TFLiteRunner) {
        this.tfliteRunner = tfliteRunner
        resetSession()
    }
    
    fun processFrame(frame: Bitmap, faceBox: RectF?, faceLandmarkerResult: com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarkerResult? = null): FrameAnalysis {
        // Terminal guard - stop processing once result is emitted
        if (hasEmittedResult) {
            return FrameAnalysis(
                faceDetected = faceBox != null,
                faceBox = faceBox,
                isAligned = false,
                alignmentScore = 0f,
                phase = LivenessPhase.COMPLETE,
                instruction = "Complete",
                progress = 1f,
                result = _currentState.value.result
            )
        }
        
        frameCount++
        
        val faceDetected = faceBox != null
        var isAligned = false
        var alignmentScore = 0f
        
        if (faceDetected && faceBox != null) {
            val alignmentResult = checkFaceAlignment(faceBox, frame.width, frame.height)
            isAligned = alignmentResult.first
            alignmentScore = alignmentResult.second
            
            // Collect face crop for passive analysis
            if (isAligned && phase == LivenessPhase.SCANNING) {
                val crop = extractFaceCrop(frame, faceBox)
                crop?.let { 
                    faceCrops.add(it)
                    android.util.Log.d("LIVENESS", "Face crop added - total crops: ${faceCrops.size}")
                }
            }
        }
        
        // CRITICAL FIX: Handle CHALLENGE phase separately with strict logic
        when (phase) {
            LivenessPhase.CHALLENGE -> {
                if (faceLandmarkerResult != null) {
                    val blinkState = blinkDetector.detectBlink(faceLandmarkerResult)
                    _blinkState.value = blinkState
                    
                    // Update UI with current blink count
                    _currentState.value = _currentState.value.copy(
                        blinkCount = blinkState.validBlinks,
                        faceDetected = faceDetected,
                        isAligned = isAligned
                    )
                    
                    // ONLY two completion paths during CHALLENGE:
                    if (blinkState.validBlinks >= 2) {
                        // Blink challenge passed - boost confidence for successful active verification
                        val finalConfidence = if (lastPassiveScore >= LivenessConfig.MINIMUM_PASSIVE_THRESHOLD) {
                            // Boost confidence for successful blink challenge
                            (lastPassiveScore + 0.15f).coerceAtMost(0.95f)
                        } else {
                            // Even with blinks, low passive score means lower confidence
                            0.65f
                        }
                        
                        val result = LivenessResult(
                            isLive = true, // Blink challenge passed = LIVE
                            confidence = finalConfidence,
                            method = "passive+active",
                            reason = "Blink challenge passed"
                        )
                        emitResult(result)
                        return createCompleteAnalysis(faceDetected, faceBox, isAligned, alignmentScore, result)
                    }
                    
                    if (challengeTimedOut()) {
                        // Challenge timeout
                        val result = LivenessResult(
                            isLive = false,
                            confidence = lastPassiveScore,
                            method = "active",
                            reason = "Blink timeout"
                        )
                        emitResult(result)
                        return createCompleteAnalysis(faceDetected, faceBox, isAligned, alignmentScore, result)
                    }
                }
                
                // Continue challenge - show progress and instruction
                val elapsed = challengeStart?.let { System.currentTimeMillis() - it } ?: 0L
                val progress = (elapsed.toFloat() / LivenessConfig.ACTIVE_TIMEOUT_MS).coerceAtMost(1f)
                val instruction = when {
                    _blinkState.value.validBlinks == 0 -> "Blink slowly twice"
                    _blinkState.value.validBlinks == 1 -> "Good! Blink once more"
                    else -> "Processing..."
                }
                
                _currentState.value = LivenessState(
                    phase = phase,
                    instruction = instruction,
                    progress = progress,
                    faceDetected = faceDetected,
                    isAligned = isAligned,
                    result = null,
                    blinkCount = _blinkState.value.validBlinks
                )
                
                return FrameAnalysis(
                    faceDetected = faceDetected,
                    faceBox = faceBox,
                    isAligned = isAligned,
                    alignmentScore = alignmentScore,
                    phase = phase,
                    instruction = instruction,
                    progress = progress,
                    result = null
                )
            }
            
            else -> {
                // Handle other phases normally
                val (instruction, progress) = updatePhaseState(isAligned, faceDetected)
                val result = checkCompletion()
                
                // Terminal behavior - emit result once and stop
                if (phase == LivenessPhase.COMPLETE && result != null && !hasEmittedResult) {
                    emitResult(result)
                    return createCompleteAnalysis(faceDetected, faceBox, isAligned, alignmentScore, result)
                }
                
                // Update state flow
                _currentState.value = LivenessState(
                    phase = phase,
                    instruction = instruction,
                    progress = progress,
                    faceDetected = faceDetected,
                    isAligned = isAligned,
                    result = result,
                    blinkCount = _blinkState.value.validBlinks
                )
                
                return FrameAnalysis(
                    faceDetected = faceDetected,
                    faceBox = faceBox,
                    isAligned = isAligned,
                    alignmentScore = alignmentScore,
                    phase = phase,
                    instruction = instruction,
                    progress = progress,
                    result = result
                )
            }
        }
    }
    
    private fun challengeTimedOut(): Boolean {
        val elapsed = challengeStart?.let { System.currentTimeMillis() - it } ?: 0L
        return elapsed >= LivenessConfig.ACTIVE_TIMEOUT_MS
    }
    
    private fun emitResult(result: LivenessResult) {
        hasEmittedResult = true
        phase = LivenessPhase.COMPLETE
        android.util.Log.i("LIVENESS", "Verification complete → ${if (result.isLive) "LIVE" else "SPOOF"} (${result.method})")
    }
    
    private fun createCompleteAnalysis(
        faceDetected: Boolean,
        faceBox: RectF?,
        isAligned: Boolean,
        alignmentScore: Float,
        result: LivenessResult
    ): FrameAnalysis {
        _currentState.value = LivenessState(
            phase = LivenessPhase.COMPLETE,
            instruction = "Verification successful",
            progress = 1f,
            faceDetected = faceDetected,
            isAligned = isAligned,
            result = result
        )
        
        return FrameAnalysis(
            faceDetected = faceDetected,
            faceBox = faceBox,
            isAligned = isAligned,
            alignmentScore = alignmentScore,
            phase = LivenessPhase.COMPLETE,
            instruction = "Verification successful",
            progress = 1f,
            result = result
        )
    }
    
    private fun checkFaceAlignment(faceBox: RectF, frameWidth: Int, frameHeight: Int): Pair<Boolean, Float> {
        // Define ideal face region (center 40% of frame)
        val idealW = frameWidth * 0.4f
        val idealH = frameHeight * 0.5f
        val idealX = (frameWidth - idealW) / 2f
        val idealY = (frameHeight - idealH) / 2f + frameHeight * 0.1f
        
        // Calculate face center
        val faceCenterX = faceBox.centerX()
        val faceCenterY = faceBox.centerY()
        val idealCenterX = idealX + idealW / 2f
        val idealCenterY = idealY + idealH / 2f
        
        // Distance from ideal center (normalized)
        val distX = kotlin.math.abs(faceCenterX - idealCenterX) / idealW
        val distY = kotlin.math.abs(faceCenterY - idealCenterY) / idealH
        
        // Size ratio (face should fill 60-90% of ideal region)
        val sizeRatio = faceBox.height() / idealH
        
        // Alignment score (higher = better aligned)
        val positionScore = kotlin.math.max(0f, 1f - (distX + distY))
        val sizeScore = if (sizeRatio in 0.6f..0.9f) 1f else kotlin.math.max(0f, 1f - kotlin.math.abs(sizeRatio - 0.75f) * 2f)
        
        val alignmentScore = (positionScore + sizeScore) / 2f
        val isAligned = alignmentScore > 0.7f
        
        return Pair(isAligned, alignmentScore)
    }
    
    private fun extractFaceCrop(frame: Bitmap, faceBox: RectF): Bitmap? {
        return try {
            val padding = LivenessConfig.FACE_PADDING
            val left = (faceBox.left - padding).coerceAtLeast(0f).toInt()
            val top = (faceBox.top - padding).coerceAtLeast(0f).toInt()
            val right = (faceBox.right + padding).coerceAtMost(frame.width.toFloat()).toInt()
            val bottom = (faceBox.bottom + padding).coerceAtMost(frame.height.toFloat()).toInt()
            
            val width = right - left
            val height = bottom - top
            
            // Validate bounds before cropping
            if (left < 0 || top < 0 || right > frame.width || bottom > frame.height ||
                width <= 0 || height <= 0 || left >= right || top >= bottom) {
                return null
            }
            
            Bitmap.createBitmap(frame, left, top, width, height)
        } catch (e: Exception) {
            null
        }
    }
    
    private fun updatePhaseState(isAligned: Boolean, faceDetected: Boolean): Pair<String, Float> {
        val elapsed = System.currentTimeMillis() - phaseStart
        
        return when (phase) {
            LivenessPhase.ALIGNMENT -> {
                when {
                    !faceDetected -> "Align your face inside the frame" to 0f
                    !isAligned -> "Center your face in the guide box" to 0.2f
                    else -> {
                        alignmentStableFrames++
                        if (alignmentStableFrames >= LivenessConfig.REQUIRED_STABLE_FRAMES) {
                            phase = LivenessPhase.SCANNING
                            phaseStart = System.currentTimeMillis()
                            android.util.Log.i("LIVENESS", "Phase transition: ALIGNMENT → SCANNING (stable frames: $alignmentStableFrames)")
                            "Hold still…" to 0f
                        } else {
                            "Hold position..." to (alignmentStableFrames.toFloat() / LivenessConfig.REQUIRED_STABLE_FRAMES)
                        }
                    }
                }
            }
            
            LivenessPhase.SCANNING -> {
                if (!isAligned) {
                    // Reset if face moves out of alignment
                    phase = LivenessPhase.ALIGNMENT
                    phaseStart = System.currentTimeMillis()
                    faceCrops.clear()
                    alignmentStableFrames = 0
                    "Re-align your face" to 0f
                } else {
                    val progress = (elapsed.toFloat() / LivenessConfig.SCAN_DURATION_MS).coerceAtMost(1f)
                    if (elapsed >= LivenessConfig.SCAN_DURATION_MS) {
                        phase = LivenessPhase.ANALYZING
                        phaseStart = System.currentTimeMillis()
                        android.util.Log.i("LIVENESS", "Phase transition: SCANNING → ANALYZING (collected ${faceCrops.size} face crops)")
                    }
                    "Hold still…" to progress
                }
            }
            
            LivenessPhase.ANALYZING -> {
                "Analyzing your face…" to (elapsed.toFloat() / 1000f).coerceAtMost(1f)
            }
            
            LivenessPhase.CHALLENGE -> {
                val progress = (elapsed.toFloat() / LivenessConfig.ACTIVE_TIMEOUT_MS).coerceAtMost(1f)
                "Blink slowly twice" to progress
            }
            
            LivenessPhase.COMPLETE -> "Processing result…" to 1f
        }
    }
    
    private fun checkCompletion(): LivenessResult? {
        if (phase == LivenessPhase.ANALYZING) {
            // Run passive analysis
            if (faceCrops.isEmpty()) {
                // Clear any remaining data on error
                resetSession()
                android.util.Log.i("LIVENESS", "Verification complete → ERROR (no face data)")
                return LivenessResult(
                    isLive = false,
                    confidence = 0f,
                    method = "error",
                    reason = "No face data captured"
                )
            }
            
            // Process frames and get score
            val score = runPassiveInference()
            lastPassiveScore = score
            android.util.Log.d("LIVENESS", "Passive inference complete - score: $score")
            
            return when {
                score >= LivenessConfig.HIGH_CONFIDENCE_THRESHOLD -> {
                    phase = LivenessPhase.COMPLETE
                    clearBiometricData()
                    android.util.Log.i("LIVENESS", "Verification complete → LIVE (passive, score: $score)")
                    LivenessResult(
                        isLive = true,
                        confidence = score,
                        method = "passive"
                    )
                }
                else -> {
                    // All other scores go to active challenge
                    phase = LivenessPhase.CHALLENGE
                    phaseStart = System.currentTimeMillis()
                    challengeStart = System.currentTimeMillis()
                    blinkDetector.reset()
                    android.util.Log.d("LIVENESS", "Moving to active challenge (score: $score)")
                    null // Continue to active phase
                }
            }
        }
        
        // REMOVED: All CHALLENGE completion logic moved to processFrame()
        // CHALLENGE phase is now handled exclusively in processFrame() switch statement
        
        return null
    }
    
    private fun clearBiometricData() {
        faceCrops.forEach { bitmap ->
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
        faceCrops.clear()
        System.gc()
    }
    
    private fun runPassiveInference(): Float {
        return try {
            android.util.Log.d("LIVENESS", "Starting passive inference with ${faceCrops.size} face crops")
            
            if (!preprocessor.validateInput(faceCrops)) {
                android.util.Log.w("LIVENESS", "Input validation failed")
                return 0.45f // Low confidence for validation failure
            }
            
            val runner = tfliteRunner
            if (runner == null) {
                android.util.Log.e("LIVENESS", "TFLite runner is null")
                return 0.40f // Low confidence for missing ML
            }
            
            android.util.Log.d("LIVENESS", "Preprocessing frames...")
            val tensorData = preprocessor.stackFrames(faceCrops)
            val inputBuffer = preprocessor.createByteBuffer(tensorData)
            
            android.util.Log.d("LIVENESS", "Running TFLite inference...")
            val mlScore = runner.runInference(inputBuffer)
            android.util.Log.i("LIVENESS", "Raw ML score: $mlScore")
            
            // Return actual ML score - this should be the real confidence
            return mlScore.coerceIn(0.1f, 0.99f)
            
        } catch (e: Exception) {
            android.util.Log.e("LIVENESS", "ML inference failed: ${e.message}", e)
            return 0.35f // Low confidence for ML failure
        }
    }
    
    fun updateBlinkState(faceLandmarkerResult: com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarkerResult): BlinkState {
        return blinkDetector.detectBlink(faceLandmarkerResult)
    }
    
    fun resetSession() {
        // Clear biometric data immediately
        faceCrops.forEach { bitmap ->
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
        faceCrops.clear()
        System.gc() // Force garbage collection
        
        sessionStart = System.currentTimeMillis()
        phase = LivenessPhase.ALIGNMENT
        phaseStart = System.currentTimeMillis()
        frameCount = 0
        lastPassiveScore = 0f
        alignmentStableFrames = 0
        challengeStart = null
        hasEmittedResult = false
        blinkDetector.reset()
        
        _currentState.value = LivenessState(
            phase = LivenessPhase.ALIGNMENT,
            instruction = "Align your face inside the frame",
            progress = 0f,
            faceDetected = false,
            isAligned = false,
            result = null,
            blinkCount = 0
        )
        
        _blinkState.value = BlinkState(0, 0, 0f)
    }
}

enum class LivenessPhase {
    ALIGNMENT, SCANNING, ANALYZING, CHALLENGE, COMPLETE
}

@Parcelize
data class LivenessResult(
    val isLive: Boolean,
    val confidence: Float,
    val method: String,
    val reason: String? = null
) : Parcelable

data class FrameAnalysis(
    val faceDetected: Boolean,
    val faceBox: RectF?,
    val isAligned: Boolean,
    val alignmentScore: Float,
    val phase: LivenessPhase,
    val instruction: String,
    val progress: Float,
    val result: LivenessResult?
)

data class LivenessState(
    val phase: LivenessPhase,
    val instruction: String,
    val progress: Float,
    val faceDetected: Boolean,
    val isAligned: Boolean,
    val result: LivenessResult?,
    val blinkCount: Int = 0
)