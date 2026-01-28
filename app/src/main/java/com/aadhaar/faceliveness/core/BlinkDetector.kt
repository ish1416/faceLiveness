package com.aadhaar.faceliveness.core

import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarkerResult
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Blink Detector for Active Liveness
 * Implements Eye Aspect Ratio (EAR) based blink detection
 */
class BlinkDetector {
    
    private var blinkCount = 0
    private var validBlinks = 0
    private var closedFrames = 0
    private var blinkStartTime: Long? = null
    private var isClosed = false
    
    // MediaPipe face mesh eye landmark indices
    private val leftEyeIndices = listOf(362, 385, 387, 263, 373, 380)
    private val rightEyeIndices = listOf(33, 160, 158, 133, 153, 144)
    
    fun detectBlink(faceLandmarkerResult: FaceLandmarkerResult?): BlinkState {
        if (faceLandmarkerResult == null || faceLandmarkerResult.faceLandmarks().isEmpty()) {
            return BlinkState(blinkCount, validBlinks, 0f)
        }
        
        val landmarks = faceLandmarkerResult.faceLandmarks()[0]
        
        // Calculate EAR for both eyes
        val leftEAR = calculateEAR(landmarks, leftEyeIndices)
        val rightEAR = calculateEAR(landmarks, rightEyeIndices)
        val avgEAR = (leftEAR + rightEAR) / 2f
        
        val now = System.currentTimeMillis()
        
        // Human-calibrated blink detection logic
        if (avgEAR < LivenessConfig.BLINK_EAR_THRESHOLD) {
            // Eye is closing/closed
            if (!isClosed) {
                // Start of new blink
                blinkStartTime = now
                isClosed = true
                closedFrames = 0
            }
            closedFrames++
        } else {
            // Eye is open
            if (isClosed && closedFrames >= LivenessConfig.BLINK_CONSEC_FRAMES) {
                // Valid blink completed - check duration
                blinkStartTime?.let { startTime ->
                    val duration = now - startTime
                    if (duration in LivenessConfig.MIN_BLINK_DURATION_MS..LivenessConfig.MAX_BLINK_DURATION_MS) {
                        validBlinks++
                        android.util.Log.i("BLINK", "Valid blink #$validBlinks ($duration ms)")
                    } else {
                        android.util.Log.w("BLINK", "Rejected blink: duration=$duration ms")
                    }
                }
                blinkCount++
            }
            // Reset for next blink
            isClosed = false
            closedFrames = 0
        }
        
        android.util.Log.d("BLINK", "EAR=$avgEAR closedFrames=$closedFrames valid=$validBlinks isClosed=$isClosed")
        
        return BlinkState(blinkCount, validBlinks, avgEAR)
    }
    
    private fun calculateEAR(landmarks: List<com.google.mediapipe.tasks.components.containers.NormalizedLandmark>, eyeIndices: List<Int>): Float {
        if (landmarks.size <= eyeIndices.maxOrNull() ?: 0) return 0f
        
        // EAR = (||p2-p6|| + ||p3-p5||) / (2 * ||p1-p4||)
        // Using simplified calculation for available landmarks
        return try {
            val p1 = landmarks[eyeIndices[0]]
            val p2 = landmarks[eyeIndices[1]]
            val p3 = landmarks[eyeIndices[2]]
            val p4 = landmarks[eyeIndices[3]]
            val p5 = landmarks[eyeIndices[4]]
            val p6 = landmarks[eyeIndices[5]]
            
            // Calculate actual EAR using landmark coordinates
            val d1 = distance(p2.x(), p2.y(), p6.x(), p6.y())
            val d2 = distance(p3.x(), p3.y(), p5.x(), p5.y())
            val d3 = distance(p1.x(), p1.y(), p4.x(), p4.y())
            
            if (d3 > 0) (d1 + d2) / (2.0f * d3) else 0.25f
        } catch (e: Exception) {
            0.25f
        }
    }
    
    private fun distance(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        return sqrt((x1 - x2).pow(2) + (y1 - y2).pow(2))
    }
    
    fun isBlinkSequenceValid(): Boolean {
        return validBlinks >= LivenessConfig.BLINKS_REQUIRED
    }
    
    fun reset() {
        blinkCount = 0
        validBlinks = 0
        closedFrames = 0
        blinkStartTime = null
        isClosed = false
    }
}

data class BlinkState(
    val blinkCount: Int,
    val validBlinks: Int,
    val currentEAR: Float
)