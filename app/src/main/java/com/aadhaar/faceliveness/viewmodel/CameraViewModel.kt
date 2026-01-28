package com.aadhaar.faceliveness.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.YuvImage
import android.util.Log
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aadhaar.faceliveness.core.*
import com.google.mediapipe.tasks.vision.facedetector.FaceDetector
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker
import com.google.mediapipe.framework.image.BitmapImageBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer

class CameraViewModel : ViewModel() {
    
    companion object {
        private const val TAG = "CameraViewModel"
    }
    
    private val livenessEngine = LivenessEngine()
    private var tfliteRunner: TFLiteRunner? = null
    private var imageAnalysis: ImageAnalysis? = null
    private var faceDetector: FaceDetector? = null
    private var faceLandmarker: FaceLandmarker? = null
    private var cameraProvider: ProcessCameraProvider? = null
    private var hasNavigated = false
    
    val livenessState: StateFlow<LivenessState> = livenessEngine.currentState
    val blinkState: StateFlow<BlinkState> = livenessEngine.blinkState
    
    fun setupCamera(previewView: PreviewView, lifecycleOwner: LifecycleOwner) {
        val context = previewView.context
        
        viewModelScope.launch {
            try {
                // Initialize components first - MANDATORY
                Log.d(TAG, "ML: Starting component initialization...")
                initializeComponents(context)
                Log.d(TAG, "ML: Component initialization complete")
                
                // Setup camera only after successful ML initialization
                Log.d(TAG, "Camera: Starting camera setup...")
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                cameraProviderFuture.addListener({
                    try {
                        cameraProvider = cameraProviderFuture.get()
                        bindCameraUseCases(cameraProvider!!, previewView, lifecycleOwner)
                        Log.d(TAG, "Camera: Setup complete")
                    } catch (e: Exception) {
                        Log.e(TAG, "Camera: Setup failed", e)
                    }
                }, ContextCompat.getMainExecutor(context))
            } catch (e: Exception) {
                Log.e(TAG, "FATAL: Cannot setup camera - ML initialization failed", e)
                // Don't proceed with camera if ML fails
            }
        }
    }
    
    private suspend fun initializeComponents(context: Context) {
        withContext(Dispatchers.IO) {
            try {
                Log.d(TAG, "ML: Starting TRUE ML initialization...")
                
                // Initialize MediaPipe Face Detector - MANDATORY
                Log.d(TAG, "ML: Before MediaPipe init")
                faceDetector = initFaceDetector(context)
                Log.d(TAG, "ML: After MediaPipe init - SUCCESS")
                
                // Initialize MediaPipe Face Landmarker - MANDATORY
                Log.d(TAG, "ML: Before FaceLandmarker init")
                faceLandmarker = initFaceLandmarker(context)
                Log.d(TAG, "ML: After FaceLandmarker init - SUCCESS")
                
                // Initialize TensorFlow Lite - MANDATORY
                Log.d(TAG, "ML: Before TFLite init")
                tfliteRunner = TFLiteRunner(context).apply {
                    Log.d(TAG, "ML: Before TFLite initialize()")
                    val modelLoaded = initialize()
                    Log.d(TAG, "ML: After TFLite initialize() - result: $modelLoaded")
                    if (!modelLoaded) {
                        throw IllegalStateException("TensorFlow Lite model failed to load. Real ML is required.")
                    }
                    Log.d(TAG, "✓ TensorFlow Lite model loaded (REAL ML)")
                }
                
                // Initialize liveness engine
                Log.d(TAG, "ML: Before LivenessEngine init")
                tfliteRunner?.let { runner ->
                    livenessEngine.initialize(runner)
                    Log.d(TAG, "✓ Liveness engine initialized (TRUE ML SYSTEM)")
                } ?: throw IllegalStateException("TFLite runner initialization failed")
                
                Log.d(TAG, "✓ TRUE ML system ready - MediaPipe + TFLite")
                
            } catch (e: Exception) {
                Log.e(TAG, "FATAL: TRUE ML system initialization failed", e)
                throw RuntimeException("Cannot initialize TRUE ML system: ${e.message}", e)
            }
        }
    }
    
    private fun initFaceDetector(context: Context): FaceDetector {
        Log.d(TAG, "ML: Creating MediaPipe FaceDetector from file: face_detection_short_range.tflite")
        return try {
            // Try direct asset access first
            val detector = FaceDetector.createFromFile(
                context,
                "face_detection_short_range.tflite"
            )
            Log.d(TAG, "ML: MediaPipe FaceDetector created successfully")
            detector
        } catch (e: Exception) {
            Log.e(TAG, "ML: Direct asset access failed, trying internal storage copy", e)
            
            // Fallback: Copy to internal storage and load from there
            try {
                val modelFile = copyAssetToInternalStorage(context, "face_detection_short_range.tflite")
                val detector = FaceDetector.createFromFile(context, modelFile.absolutePath)
                Log.d(TAG, "ML: MediaPipe FaceDetector created from internal storage")
                detector
            } catch (e2: Exception) {
                Log.e(TAG, "ML: MediaPipe FaceDetector creation completely failed", e2)
                throw e2
            }
        }
    }
    
    private fun initFaceLandmarker(context: Context): FaceLandmarker {
        Log.d(TAG, "ML: Creating MediaPipe FaceLandmarker")
        return try {
            val landmarker = FaceLandmarker.createFromFile(
                context,
                "face_landmarker.task"
            )
            Log.d(TAG, "ML: FaceLandmarker created successfully")
            landmarker
        } catch (e: Exception) {
            Log.e(TAG, "ML: FaceLandmarker creation failed", e)
            throw e
        }
    }
    

    private fun copyAssetToInternalStorage(context: Context, assetName: String): java.io.File {
        val file = java.io.File(context.filesDir, assetName)
        if (!file.exists()) {
            context.assets.open(assetName).use { input ->
                file.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
        }
        return file
    }
    
    private fun bindCameraUseCases(
        cameraProvider: ProcessCameraProvider,
        previewView: PreviewView,
        lifecycleOwner: LifecycleOwner
    ) {
        // Preview
        val preview = Preview.Builder()
            .setTargetResolution(android.util.Size(1280, 720))
            .build()
            .also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
        
        // Image Analysis
        imageAnalysis = ImageAnalysis.Builder()
            .setTargetResolution(android.util.Size(1280, 720))
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
            .also { analysis ->
                analysis.setAnalyzer(
                    java.util.concurrent.Executors.newSingleThreadExecutor()
                ) { imageProxy ->
                    processFrame(imageProxy)
                }
            }
        
        // Camera selector
        val cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA
        
        try {
            // Unbind use cases before rebinding
            cameraProvider.unbindAll()
            
            // Bind use cases to camera
            cameraProvider.bindToLifecycle(
                lifecycleOwner,
                cameraSelector,
                preview,
                imageAnalysis
            )
            
        } catch (exc: Exception) {
            // Handle camera binding failure
        }
    }
    
    private fun processFrame(imageProxy: ImageProxy) {
        // Early exit if result already emitted
        if (hasNavigated) {
            imageProxy.close()
            return
        }
        
        viewModelScope.launch(Dispatchers.Default) {
            try {
                Log.d(TAG, "ML: Processing frame ${imageProxy.format}")
                
                // Convert ImageProxy to Bitmap
                Log.d(TAG, "ML: Before imageProxyToBitmap")
                val bitmap = imageProxyToBitmap(imageProxy)
                Log.d(TAG, "ML: After imageProxyToBitmap - size: ${bitmap.width}x${bitmap.height}")
                
                // Face detection via MediaPipe
                Log.d(TAG, "ML: Before detectFace")
                val faceBox = detectFace(bitmap)
                Log.d(TAG, "ML: After detectFace - result: $faceBox")
                
                // Get face landmarks for blink detection if face is detected
                val faceLandmarkerResult = if (faceBox != null) {
                    getFaceLandmarks(bitmap)
                } else null
                
                // Process with liveness engine (includes blink detection internally)
                Log.d(TAG, "ML: Before livenessEngine.processFrame")
                val frameAnalysis = livenessEngine.processFrame(bitmap, faceBox, faceLandmarkerResult)
                Log.d(TAG, "ML: After livenessEngine.processFrame")
                
                // Stop camera when result is emitted
                if (frameAnalysis.result != null && !hasNavigated) {
                    hasNavigated = true
                    Log.i(TAG, "LIVENESS: navigating to Result screen")
                    stopCamera()
                }
                
            } catch (e: Exception) {
                Log.e(TAG, "ML: Frame processing failed", e)
            } finally {
                imageProxy.close()
            }
        }
    }
    
    private fun imageProxyToBitmap(imageProxy: ImageProxy): Bitmap {
        return when (imageProxy.format) {
            ImageFormat.YUV_420_888 -> {
                val yBuffer = imageProxy.planes[0].buffer
                val uBuffer = imageProxy.planes[1].buffer
                val vBuffer = imageProxy.planes[2].buffer
                
                val ySize = yBuffer.remaining()
                val uSize = uBuffer.remaining()
                val vSize = vBuffer.remaining()
                
                val nv21 = ByteArray(ySize + uSize + vSize)
                yBuffer.get(nv21, 0, ySize)
                vBuffer.get(nv21, ySize, vSize)
                uBuffer.get(nv21, ySize + vSize, uSize)
                
                val yuvImage = YuvImage(
                    nv21, ImageFormat.NV21, 
                    imageProxy.width, imageProxy.height, null
                )
                val out = ByteArrayOutputStream()
                yuvImage.compressToJpeg(
                    Rect(0, 0, imageProxy.width, imageProxy.height), 
                    100, out
                )
                val imageBytes = out.toByteArray()
                BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
            }
            else -> {
                val buffer = imageProxy.planes[0].buffer
                val bytes = ByteArray(buffer.remaining())
                buffer.get(bytes)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
        }
    }
    
    private suspend fun getFaceLandmarks(bitmap: Bitmap): com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarkerResult? {
        return withContext(Dispatchers.Default) {
            val landmarker = faceLandmarker ?: return@withContext null
            
            try {
                val mpImage = BitmapImageBuilder(bitmap).build()
                landmarker.detect(mpImage)
            } catch (e: Exception) {
                Log.e(TAG, "Face landmark detection failed", e)
                null
            }
        }
    }
    
    private suspend fun detectFace(bitmap: Bitmap): RectF? {
        return withContext(Dispatchers.Default) {
            val detector = faceDetector
                ?: throw IllegalStateException("MediaPipe face detector not initialized. Real ML is required.")
            
            try {
                Log.d(TAG, "ML: Before BitmapImageBuilder")
                val mpImage = BitmapImageBuilder(bitmap).build()
                Log.d(TAG, "ML: Before MediaPipe detect()")
                val result = detector.detect(mpImage)
                Log.d(TAG, "ML: After MediaPipe detect() - detections: ${result.detections().size}")
                
                if (result.detections().isEmpty()) {
                    Log.d(TAG, "No face detected by MediaPipe ML")
                    return@withContext null
                }
                
                val box = result.detections()[0].boundingBox()
                val faceRect = RectF(box.left, box.top, box.right, box.bottom)
                Log.d(TAG, "MediaPipe ML detected face: $faceRect")
                return@withContext faceRect
                
            } catch (e: Exception) {
                Log.e(TAG, "MediaPipe face detection failed", e)
                throw RuntimeException("ML face detection failed: ${e.message}", e)
            }
        }
    }
    
    fun resetSession() {
        livenessEngine.resetSession()
    }
    
    private fun stopCamera() {
        viewModelScope.launch {
            try {
                // CRITICAL: Camera operations must run on Main thread
                withContext(Dispatchers.Main) {
                    imageAnalysis?.clearAnalyzer()
                    cameraProvider?.unbindAll()
                    Log.i(TAG, "Camera stopped safely on main thread")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error stopping camera", e)
            }
        }
    }
    
    override fun onCleared() {
        super.onCleared()
        tfliteRunner?.close()
        faceDetector?.close()
        faceLandmarker?.close()
    }
}