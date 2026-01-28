package com.aadhaar.faceliveness

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.aadhaar.faceliveness.core.LivenessResult
import com.aadhaar.faceliveness.ui.screens.*
import com.aadhaar.faceliveness.ui.theme.LivenessColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Add global crash handler for debugging
        Thread.setDefaultUncaughtExceptionHandler { _, e ->
            android.util.Log.e("FATAL", "Uncaught crash", e)
        }
        
        // Enable edge-to-edge display
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        
        setContent {
            LivenessTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    LivenessApp()
                }
            }
        }
    }
}

@Composable
fun LivenessApp() {
    val navController = rememberNavController()
    var modelExists by remember { mutableStateOf<Boolean?>(null) }
    
    // Check for model existence at startup
    LaunchedEffect(Unit) {
        modelExists = checkModelExists(navController.context)
    }
    
    when (modelExists) {
        null -> {
            // Loading state
            SplashScreen(onSplashComplete = {})
        }
        false -> {
            // Model missing - show error
            ModelMissingScreen()
        }
        true -> {
            // Model exists - proceed with normal flow
            NavHost(
                navController = navController,
                startDestination = "splash",
                enterTransition = {
                    slideInHorizontally(
                        initialOffsetX = { 1000 },
                        animationSpec = tween(300)
                    ) + fadeIn(animationSpec = tween(300))
                },
                exitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { -1000 },
                        animationSpec = tween(300)
                    ) + fadeOut(animationSpec = tween(300))
                }
            ) {
                composable("splash") {
                    SplashScreen(
                        onSplashComplete = {
                            navController.navigate("landing") {
                                popUpTo("splash") { inclusive = true }
                            }
                        }
                    )
                }
                
                composable("landing") {
                    LandingScreen(
                        onStartVerification = {
                            navController.navigate("camera")
                        }
                    )
                }
                
                composable("camera") {
                    CameraScreen(
                        onResult = { result ->
                            val isLive = if (result.isLive) "true" else "false"
                            val confidence = result.confidence.toString().replace(".", "_")
                            val method = result.method.replace("/", "_")
                            val reason = (result.reason ?: "none").replace("/", "_")
                            navController.navigate("result/$isLive/$confidence/$method/$reason") {
                                popUpTo("landing")
                            }
                        }
                    )
                }
                
                composable("result/{isLive}/{confidence}/{method}/{reason}") { backStackEntry ->
                    val isLive = backStackEntry.arguments?.getString("isLive") == "true"
                    val confidence = backStackEntry.arguments?.getString("confidence")?.replace("_", ".")?.toFloatOrNull() ?: 0f
                    val method = backStackEntry.arguments?.getString("method")?.replace("_", "/") ?: "timeout"
                    val reason = backStackEntry.arguments?.getString("reason")?.replace("_", "/")?.takeIf { it != "none" }
                    
                    val result = LivenessResult(
                        isLive = isLive,
                        confidence = confidence,
                        method = method,
                        reason = reason
                    )
                    
                    ResultScreen(
                        result = result,
                        onContinue = {
                            navController.navigate("landing") {
                                popUpTo("landing") { inclusive = true }
                            }
                        },
                        onRetry = {
                            navController.navigate("camera") {
                                popUpTo("camera") { inclusive = true }
                            }
                        }
                    )
                }
            }
        }
    }
}

suspend fun checkModelExists(context: Context): Boolean = withContext(Dispatchers.IO) {
    return@withContext try {
        context.assets.open("liveness.tflite").use { true }
    } catch (e: IOException) {
        false
    }
}

@Composable
fun LivenessTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = androidx.compose.material3.lightColorScheme(
            primary = LivenessColors.Primary,
            secondary = LivenessColors.Accent,
            background = LivenessColors.Background,
            surface = LivenessColors.Surface,
            onPrimary = LivenessColors.OnPrimary,
            onBackground = LivenessColors.OnBackground,
            onSurface = LivenessColors.OnSurface
        ),
        content = content
    )
}