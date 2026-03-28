package com.sentinel

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sentinel.detection.DetectionEngine
import com.sentinel.ui.screens.CameraScreen
import com.sentinel.ui.theme.SentinelTheme

/**
 * Main activity for the Sentinel deepfake detection app.
 * Single-activity architecture using Jetpack Compose.
 */
class MainActivity : ComponentActivity() {

    private lateinit var detectionEngine: DetectionEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        detectionEngine = DetectionEngine(applicationContext)

        setContent {
            SentinelTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    CameraScreen(
                        detectionEngine = detectionEngine,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        detectionEngine.release()
    }
}