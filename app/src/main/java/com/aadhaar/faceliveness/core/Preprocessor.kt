package com.aadhaar.faceliveness.core

import android.graphics.Bitmap
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Mobile Preprocessing - Exact Contract Implementation
 * Must match mobile_preprocess_spec.py exactly
 */
class Preprocessor {
    
    fun stackFrames(capturedFrames: List<Bitmap>): FloatArray {
        // 1. Uniform sampling to get exactly 16 frames (temporal order: oldest → newest)
        val indices = (0 until LivenessConfig.NUM_FRAMES).map { i ->
            (i * (capturedFrames.size - 1) / (LivenessConfig.NUM_FRAMES - 1.0)).toInt()
        }
        
        val sampledFrames = indices.map { capturedFrames[it] }
        
        // 2. Process each frame in [batch][frame][height][width][channel] layout
        val tensorData = FloatArray(
            1 * LivenessConfig.NUM_FRAMES * 
            LivenessConfig.FRAME_HEIGHT * LivenessConfig.FRAME_WIDTH * 
            LivenessConfig.CHANNELS
        )
        var offset = 0
        
        // Contract-compliant tensor packing: [batch][frame][height][width][channel]
        for (frameIdx in 0 until LivenessConfig.NUM_FRAMES) {
            val bitmap = sampledFrames[frameIdx]
            
            // Resize to 112x112
            val resized = Bitmap.createScaledBitmap(
                bitmap, 
                LivenessConfig.FRAME_WIDTH, 
                LivenessConfig.FRAME_HEIGHT, 
                true
            )
            
            // Extract RGB pixels (verify RGB order)
            val pixels = IntArray(LivenessConfig.FRAME_HEIGHT * LivenessConfig.FRAME_WIDTH)
            resized.getPixels(
                pixels, 0, LivenessConfig.FRAME_WIDTH, 
                0, 0, LivenessConfig.FRAME_WIDTH, LivenessConfig.FRAME_HEIGHT
            )
            
            // Pack in contract format: [frame][height][width][channel]
            for (h in 0 until LivenessConfig.FRAME_HEIGHT) {
                for (w in 0 until LivenessConfig.FRAME_WIDTH) {
                    val pixel = pixels[h * LivenessConfig.FRAME_WIDTH + w]
                    
                    // Explicit RGB channel extraction (not ARGB)
                    for (c in 0 until LivenessConfig.CHANNELS) {
                        val channelValue = when(c) {
                            0 -> ((pixel shr 16) and 0xFF) / 255.0f  // R
                            1 -> ((pixel shr 8) and 0xFF) / 255.0f   // G
                            2 -> (pixel and 0xFF) / 255.0f           // B
                            else -> 0f
                        }
                        
                        // Apply ImageNet normalization
                        val normalized = (channelValue - LivenessConfig.MEAN_RGB[c]) / LivenessConfig.STD_RGB[c]
                        tensorData[offset++] = normalized
                    }
                }
            }
        }
        
        return tensorData
    }
    
    fun createByteBuffer(tensorData: FloatArray): ByteBuffer {
        // Allocate direct ByteBuffer for TensorFlow Lite
        val inputBuffer = ByteBuffer.allocateDirect(
            1 * LivenessConfig.NUM_FRAMES * 
            LivenessConfig.FRAME_HEIGHT * LivenessConfig.FRAME_WIDTH * 
            LivenessConfig.CHANNELS * 4 // 4 bytes per float
        )
        inputBuffer.order(ByteOrder.nativeOrder())
        
        // Fill buffer with tensor data
        for (value in tensorData) {
            inputBuffer.putFloat(value)
        }
        
        inputBuffer.rewind()
        return inputBuffer
    }
    
    fun validateInput(frames: List<Bitmap>): Boolean {
        if (frames.isEmpty()) return false
        if (frames.size < LivenessConfig.NUM_FRAMES / 2) return false
        
        // Check frame dimensions are reasonable
        for (frame in frames) {
            if (frame.width < LivenessConfig.MIN_FACE_SIZE || 
                frame.height < LivenessConfig.MIN_FACE_SIZE) {
                return false
            }
        }
        
        return true
    }
}