package com.aadhaar.faceliveness.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.aadhaar.faceliveness.R
import com.aadhaar.faceliveness.ui.theme.LivenessColors
import com.aadhaar.faceliveness.ui.theme.LivenessTypography

@Composable
fun LandingScreen(
    onStartVerification: () -> Unit
) {
    val scrollState = rememberScrollState()
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
    ) {
        // Hero Section
        HeroSection()
        
        Spacer(modifier = Modifier.height(32.dp))
        
        // Feature Cards
        FeatureCardsSection()
        
        Spacer(modifier = Modifier.height(32.dp))
        
        // FAQ Section
        FAQSection()
        
        Spacer(modifier = Modifier.height(40.dp))
        
        // CTA Button
        CTASection(onStartVerification = onStartVerification)
        
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
private fun HeroSection() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(400.dp)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        LivenessColors.GradientStart,
                        LivenessColors.GradientMiddle,
                        LivenessColors.GradientEnd
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // YellowSense Logo - Circular
            Image(
                painter = painterResource(id = R.drawable.yellowsense_logo),
                contentDescription = "YellowSense Logo",
                modifier = Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.1f), CircleShape)
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
                text = "YellowSense",
                style = LivenessTypography.headlineMedium,
                color = Color(0xFFFFD000),
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Text(
                text = "Secure Face Verification",
                style = LivenessTypography.displayLarge,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Text(
                text = "Fast. Private. On-device. Aadhaar-grade security.",
                style = LivenessTypography.bodyLarge,
                color = Color.White.copy(alpha = 0.9f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun FeatureCardsSection() {
    Column(
        modifier = Modifier.padding(horizontal = 24.dp)
    ) {
        Text(
            text = "Why Choose Our Verification?",
            style = LivenessTypography.headlineMedium,
            color = LivenessColors.OnBackground,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        
        val features = listOf(
            FeatureCard("100% On-Device Processing", "All processing happens locally on your device", Icons.Default.Phone),
            FeatureCard("No Photos Stored", "Your biometric data never leaves your device", Icons.Default.Lock),
            FeatureCard("Government-Grade Security", "Meets Aadhaar security standards", Icons.Default.Check),
            FeatureCard("Works Offline", "No internet connection required", Icons.Default.Star)
        )
        
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(horizontal = 4.dp)
        ) {
            items(features) { feature ->
                FeatureCardItem(feature)
            }
        }
    }
}

@Composable
private fun FeatureCardItem(feature: FeatureCard) {
    Card(
        modifier = Modifier
            .width(280.dp)
            .height(140.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = LivenessColors.Surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = feature.icon,
                contentDescription = null,
                modifier = Modifier.size(32.dp),
                tint = LivenessColors.Primary
            )
            
            Text(
                text = feature.title,
                style = LivenessTypography.titleMedium,
                color = LivenessColors.OnSurface
            )
            
            Text(
                text = feature.description,
                style = LivenessTypography.bodyMedium,
                color = LivenessColors.OnSurfaceVariant
            )
        }
    }
}

@Composable
private fun FAQSection() {
    Column(
        modifier = Modifier.padding(horizontal = 24.dp)
    ) {
        Text(
            text = "Frequently Asked Questions",
            style = LivenessTypography.headlineMedium,
            color = LivenessColors.OnBackground,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        
        val faqs = listOf(
            FAQ("What is face liveness?", "Face liveness detection ensures you're a real person, not a photo or video."),
            FAQ("Is my data stored?", "No. All processing happens on your device. No data is stored or transmitted."),
            FAQ("Does this work offline?", "Yes. The entire verification process works without internet connection."),
            FAQ("How accurate is this?", "Our system meets government-grade accuracy standards with 99%+ precision."),
            FAQ("What happens if it fails?", "You can retry immediately. The system adapts to different lighting conditions.")
        )
        
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            faqs.forEach { faq ->
                FAQItem(faq)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FAQItem(faq: FAQ) {
    var expanded by remember { mutableStateOf(false) }
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = LivenessColors.SurfaceVariant
        ),
        onClick = { expanded = !expanded }
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = faq.question,
                    style = LivenessTypography.titleMedium,
                    color = LivenessColors.OnSurface,
                    modifier = Modifier.weight(1f)
                )
                
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = LivenessColors.Primary
                )
            }
            
            if (expanded) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = faq.answer,
                    style = LivenessTypography.bodyMedium,
                    color = LivenessColors.OnSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CTASection(onStartVerification: () -> Unit) {
    var buttonPressed by remember { mutableStateOf(false) }
    
    val scale by animateFloatAsState(
        targetValue = if (buttonPressed) 0.95f else 1f,
        animationSpec = tween(100)
    )
    
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Button(
            onClick = {
                buttonPressed = true
                onStartVerification()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Transparent
            ),
            contentPadding = PaddingValues(0.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                LivenessColors.Primary,
                                LivenessColors.Accent
                            )
                        ),
                        shape = RoundedCornerShape(28.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Start Face Verification",
                    style = LivenessTypography.titleMedium,
                    color = Color.White
                )
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = "Secure • Private • Instant",
            style = LivenessTypography.bodyMedium,
            color = LivenessColors.OnSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

private data class FeatureCard(
    val title: String,
    val description: String,
    val icon: ImageVector
)

private data class FAQ(
    val question: String,
    val answer: String
)