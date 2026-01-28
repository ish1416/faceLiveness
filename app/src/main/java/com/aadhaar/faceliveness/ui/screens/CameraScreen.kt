package com.aadhaar.faceliveness.ui.screens

import android.Manifest
import android.graphics.RectF
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.viewinterop.AndroidView
import com.aadhaar.faceliveness.R
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aadhaar.faceliveness.core.LivenessPhase
import com.aadhaar.faceliveness.core.LivenessResult
import com.aadhaar.faceliveness.ui.theme.LivenessColors
import com.aadhaar.faceliveness.ui.theme.LivenessTypography
import com.aadhaar.faceliveness.viewmodel.CameraViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import kotlinx.coroutines.delay

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun CameraScreen(
    onResult: (LivenessResult) -> Unit,
    viewModel: CameraViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraPermissionState = rememberPermissionState(Manifest.permission.CAMERA)
    
    val livenessState by viewModel.livenessState.collectAsState()
    val blinkState by viewModel.blinkState.collectAsState()
    
    // Handle result navigation
    LaunchedEffect(livenessState.result) {
        livenessState.result?.let { result ->
            android.util.Log.i("LIVENESS", "Verification complete → navigating to Result screen (isLive: ${result.isLive}, score: ${result.confidence})")
            delay(500) // Brief delay to show completion
            onResult(result)
        }
    }
    
    if (cameraPermissionState.status.isGranted) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Camera Preview
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        viewModel.setupCamera(this, lifecycleOwner)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            
            // Overlay UI
            CameraOverlay(
                livenessState = livenessState,
                blinkState = blinkState,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        // Permission request screen
        PermissionRequestScreen(
            onRequestPermission = { cameraPermissionState.launchPermissionRequest() }
        )
    }
}

@Composable
private fun CameraOverlay(
    livenessState: com.aadhaar.faceliveness.core.LivenessState,
    blinkState: com.aadhaar.faceliveness.core.BlinkState,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        // Face guide frame
        FaceGuideFrame(
            isAligned = livenessState.isAligned,
            progress = livenessState.progress,
            phase = livenessState.phase,
            modifier = Modifier.align(Alignment.Center)
        )
        
        // Instruction text
        InstructionText(
            instruction = livenessState.instruction,
            phase = livenessState.phase,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 100.dp)
        )
        
        // Blink counter during CHALLENGE phase
        if (livenessState.phase == LivenessPhase.CHALLENGE) {
            Card(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 180.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.Black.copy(alpha = 0.8f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "👁️",
                        fontSize = 24.sp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Blinks: ${blinkState.validBlinks}/2",
                        color = if (blinkState.validBlinks > 0) Color(0xFFFFD000) else Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        
        // Progress indicator
        if (livenessState.phase == LivenessPhase.SCANNING || livenessState.phase == LivenessPhase.ANALYZING) {
            LinearProgressIndicator(
                progress = livenessState.progress,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 100.dp)
                    .fillMaxWidth(0.8f)
                    .clip(RoundedCornerShape(4.dp)),
                color = Color(0xFFFFD000),
                trackColor = Color.White.copy(alpha = 0.3f)
            )
        }
    }
}

@Composable
private fun FaceGuideFrame(
    isAligned: Boolean,
    progress: Float,
    phase: LivenessPhase,
    modifier: Modifier = Modifier
) {
    val frameColor = when {
        isAligned -> LivenessColors.Success
        phase == LivenessPhase.ALIGNMENT -> LivenessColors.Primary
        else -> LivenessColors.Error
    }
    
    // Animated progress ring
    val animatedProgress by animateFloatAsState(
        targetValue = if (phase == LivenessPhase.SCANNING) progress else 0f,
        animationSpec = tween(300)
    )
    
    Canvas(
        modifier = modifier.size(320.dp, 450.dp)
    ) {
        val strokeWidth = 8.dp.toPx()
        val topLeft = androidx.compose.ui.geometry.Offset(strokeWidth / 2, strokeWidth / 2)
        val ovalSize = androidx.compose.ui.geometry.Size(size.width - strokeWidth, size.height - strokeWidth)
        
        // Background oval
        drawOval(
            color = Color.White.copy(alpha = 0.3f),
            topLeft = topLeft,
            size = ovalSize,
            style = Stroke(width = strokeWidth)
        )
        
        // Progress arc
        if (animatedProgress > 0f) {
            drawArc(
                color = frameColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = topLeft,
                size = ovalSize,
                style = Stroke(width = strokeWidth)
            )
        } else {
            // Static frame
            drawOval(
                color = frameColor,
                topLeft = topLeft,
                size = ovalSize,
                style = Stroke(width = strokeWidth)
            )
        }
    }
}

@Composable
private fun InstructionText(
    instruction: String,
    phase: LivenessPhase,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.Black.copy(alpha = 0.7f)
        )
    ) {
        Text(
            text = instruction,
            style = LivenessTypography.titleMedium,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
        )
    }
}

@Composable
private fun PermissionRequestScreen(
    onRequestPermission: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LivenessColors.Background)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Camera Permission Required",
            style = LivenessTypography.headlineMedium,
            color = LivenessColors.OnBackground,
            textAlign = TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = "We need camera access to perform face liveness detection. Your privacy is protected - all processing happens on your device.",
            style = LivenessTypography.bodyLarge,
            color = LivenessColors.OnSurfaceVariant,
            textAlign = TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Button(
            onClick = onRequestPermission,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = LivenessColors.Primary
            )
        ) {
            Text(
                text = "Grant Camera Permission",
                style = LivenessTypography.titleMedium,
                color = Color.White
            )
        }
    }
}