package com.aadhaar.faceliveness.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aadhaar.faceliveness.core.LivenessResult
import com.aadhaar.faceliveness.ui.theme.LivenessColors
import com.aadhaar.faceliveness.ui.theme.LivenessTypography
import kotlinx.coroutines.delay

@Composable
fun ResultScreen(
    result: LivenessResult,
    onContinue: () -> Unit,
    onRetry: () -> Unit
) {
    var startAnimation by remember { mutableStateOf(false) }
    
    // Icon animation
    val iconScale by animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        )
    )
    
    // Content animation
    val contentAlpha by animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0f,
        animationSpec = tween(
            durationMillis = 800,
            delayMillis = 300
        )
    )
    
    LaunchedEffect(Unit) {
        delay(200)
        startAnimation = true
    }
    
    val isSuccess = result.isLive
    val backgroundGradient = if (isSuccess) {
        Brush.verticalGradient(
            colors = listOf(
                LivenessColors.SuccessGradientStart,
                LivenessColors.SuccessGradientEnd,
                Color.White
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                LivenessColors.ErrorGradientStart,
                LivenessColors.ErrorGradientEnd,
                Color.White
            )
        )
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundGradient)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Result Icon
            Icon(
                imageVector = if (isSuccess) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = null,
                modifier = Modifier
                    .size(120.dp)
                    .scale(iconScale),
                tint = Color.White
            )
            
            Spacer(modifier = Modifier.height(32.dp))
            
            // Result Content
            Column(
                modifier = Modifier,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (isSuccess) "Face Verified" else "Verification Failed",
                    style = LivenessTypography.displayMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                
                Spacer(modifier = Modifier.height(12.dp))
                
                Text(
                    text = if (isSuccess) "You're Live" else result.reason ?: "Please try again",
                    style = LivenessTypography.bodyLarge,
                    color = Color.White.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Confidence score (for debugging - remove in production)
                if (result.confidence > 0f) {
                    Text(
                        text = "Confidence: ${String.format("%.1f%%", result.confidence * 100)}",
                        style = LivenessTypography.bodyMedium,
                        color = Color.White.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center
                    )
                }
                
                Spacer(modifier = Modifier.height(48.dp))
                
                // Action Button
                Button(
                    onClick = if (isSuccess) onContinue else onRetry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = if (isSuccess) LivenessColors.Success else LivenessColors.Error
                    )
                ) {
                    Text(
                        text = if (isSuccess) "Continue" else "Try Again",
                        style = LivenessTypography.titleMedium
                    )
                }
                
                if (!isSuccess) {
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    TextButton(
                        onClick = onContinue,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Skip Verification",
                            style = LivenessTypography.bodyMedium,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }
        
        // Method indicator
        if (result.method.isNotEmpty()) {
            Card(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.Black.copy(alpha = 0.3f)
                )
            ) {
                Text(
                    text = result.method.uppercase(),
                    style = LivenessTypography.labelMedium,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}