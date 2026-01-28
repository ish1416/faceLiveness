package com.aadhaar.faceliveness.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aadhaar.faceliveness.ui.theme.LivenessColors
import com.aadhaar.faceliveness.ui.theme.LivenessTypography

@Composable
fun ModelMissingScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = "Error",
                modifier = Modifier.size(80.dp),
                tint = Color.Red
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Text(
                text = "Liveness Model Missing",
                style = LivenessTypography.headlineMedium,
                color = Color.Red,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
                text = "App cannot run without the real backend model.",
                style = LivenessTypography.bodyLarge,
                color = Color.Black,
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = "Required: liveness.tflite in assets/",
                style = LivenessTypography.bodyMedium,
                color = Color.Gray,
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3CD))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "This is a TRUE ML system:",
                        style = LivenessTypography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF856404)
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Text(
                        text = "• No mocks\n• No heuristics\n• No fallbacks\n• Real neural network required",
                        style = LivenessTypography.bodyMedium,
                        color = Color(0xFF856404)
                    )
                }
            }
        }
    }
}