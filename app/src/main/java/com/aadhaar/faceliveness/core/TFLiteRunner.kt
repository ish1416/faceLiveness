package com.aadhaar.faceliveness.core

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.util.Log
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.channels.FileChannel

/**
 * TensorFlow Lite Model Runner
 * Handles model loading and inference
 */
class TFLiteRunner(private val context: Context) {
    
    companion object {
        private const val TAG = "TFLiteRunner"
    }
    
    private var interpreter: Interpreter? = null
    
    fun initialize(modelPath: String = "liveness.tflite"): Boolean {
        return try {
            Log.d(TAG, "TFLite: Loading model file: $modelPath")
            val modelBuffer = loadModelFile(modelPath)
            Log.d(TAG, "TFLite: Model file loaded, buffer size: ${modelBuffer.capacity()}")
            
            val options = Interpreter.Options()
            options.setNumThreads(4)
            
            Log.d(TAG, "TFLite: Creating interpreter (CPU mode)...")
            interpreter = Interpreter(modelBuffer, options)
            Log.d(TAG, "TFLite: Interpreter created successfully")
            
            // Log tensor shapes
            val inputShape = interpreter?.getInputTensor(0)?.shape()
            val outputShape = interpreter?.getOutputTensor(0)?.shape()
            Log.d(TAG, "TFLite: Input shape: ${inputShape?.contentToString()}")
            Log.d(TAG, "TFLite: Output shape: ${outputShape?.contentToString()}")
            
            true
        } catch (e: Exception) {
            Log.e(TAG, "TFLite: Model initialization failed", e)
            false
        }
    }
    
    private fun loadModelFile(filename: String): ByteBuffer {
        val assetFileDescriptor: AssetFileDescriptor = context.assets.openFd(filename)
        val inputStream = FileInputStream(assetFileDescriptor.fileDescriptor)
        val fileChannel = inputStream.channel
        val startOffset = assetFileDescriptor.startOffset
        val declaredLength = assetFileDescriptor.declaredLength
        return fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength)
    }
    
    fun runInference(input: ByteBuffer): Float {
        val interpreter = this.interpreter
            ?: throw IllegalStateException("TFLite model not loaded. Real ML is required.")
        
        try {
            Log.d(TAG, "TFLite: Starting inference...")
            
            // Validate input tensor size
            val expectedSize = 1 * 16 * 112 * 112 * 3 * 4 // 4 bytes per float
            if (input.capacity() != expectedSize) {
                throw IllegalArgumentException("Invalid input tensor size: ${input.capacity()}, expected: $expectedSize")
            }
            
            // Validate input tensor bounds
            if (input.position() != 0) {
                input.rewind()
            }
            
            // Output tensor: (1, 2) - two class probabilities [spoof, live]
            val output = Array(1) { FloatArray(2) }
            
            Log.d(TAG, "TFLite: Running interpreter...")
            interpreter.run(input, output)
            Log.d(TAG, "TFLite: Inference complete")
            
            // Extract liveness score (second element = live probability)
            val spoofProb = output[0][0]
            val liveProb = output[0][1]
            Log.d(TAG, "TFLite: Raw output - spoof: $spoofProb, live: $liveProb")
            
            // Return live probability as liveness score [0, 1]
            val score = liveProb.coerceIn(0f, 1f)
            Log.d(TAG, "TFLite: Final liveness score: $score")
            return score
            
        } catch (e: Exception) {
            Log.e(TAG, "TFLite inference failed", e)
            throw RuntimeException("ML inference failed: ${e.message}", e)
        }
    }

    
    fun getInputShape(): IntArray? {
        return interpreter?.getInputTensor(0)?.shape()
    }
    
    fun getOutputShape(): IntArray? {
        return interpreter?.getOutputTensor(0)?.shape()
    }
    
    fun close() {
        interpreter?.close()
        interpreter = null
    }
}