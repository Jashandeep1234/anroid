package com.sentinel.camera

import android.content.Context
import android.view.ViewGroup
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Manages CameraX camera operations for real-time frame capture.
 */
class CameraManager(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner,
    private val onFrameCaptured: (ImageProxy) -> Unit
) {
    private var cameraProvider: ProcessCameraProvider? = null
    private var cameraPreview: Preview? = null
    private var imageAnalysis: ImageAnalysis? = null
    private var cameraExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private var previewView: PreviewView? = null

    private var isRunning = false
    private var frameCount = 0
    private var lastFpsTime = System.currentTimeMillis()
    var currentFps: Float = 0f
        private set

    /**
     * Start camera preview.
     * @param previewView The PreviewView to display the camera feed
     * @param lensFacing Camera lens direction (front/back)
     */
    fun startCamera(
        previewView: PreviewView,
        lensFacing: Int = CameraSelector.LENS_FACING_BACK
    ) {
        this.previewView = previewView

        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)

        cameraProviderFuture.addListener({
            try {
                cameraProvider = cameraProviderFuture.get()

                // Unbind all use cases before rebinding
                cameraProvider?.unbindAll()

                // Preview use case
                cameraPreview = Preview.Builder()
                    .setTargetResolution(android.util.Size(1280, 720))
                    .build()
                    .also { preview ->
                        preview.setSurfaceProvider(previewView.surfaceProvider)
                    }

                // Image analysis use case
                imageAnalysis = ImageAnalysis.Builder()
                    .setTargetResolution(android.util.Size(1280, 720))
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { analysis ->
                        analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                            if (isRunning) {
                                processFrame(imageProxy)
                            } else {
                                imageProxy.close()
                            }
                        }
                    }

                // Select camera
                val cameraSelector = CameraSelector.Builder()
                    .requireLensFacing(lensFacing)
                    .build()

                // Bind use cases to camera
                cameraProvider?.bindToLifecycle(
                    lifecycleOwner,
                    cameraSelector,
                    cameraPreview,
                    imageAnalysis
                )

                isRunning = true

            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun processFrame(imageProxy: ImageProxy) {
        frameCount++

        // Calculate FPS every second
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastFpsTime >= 1000) {
            currentFps = frameCount * 1000f / (currentTime - lastFpsTime)
            frameCount = 0
            lastFpsTime = currentTime
        }

        onFrameCaptured(imageProxy)
    }

    /**
     * Stop camera preview.
     */
    fun stopCamera() {
        isRunning = false
        cameraProvider?.unbindAll()
    }

    /**
     * Resume camera preview.
     */
    fun resumeCamera() {
        isRunning = true
    }

    /**
     * Switch between front and back camera.
     */
    fun switchCamera() {
        previewView?.let { pv ->
            val currentLens = if (imageAnalysis?.camera?.cameraInfo?.lensFacing ==
                CameraSelector.LENS_FACING_FRONT) {
                CameraSelector.LENS_FACING_BACK
            } else {
                CameraSelector.LENS_FACING_FRONT
            }
            stopCamera()
            startCamera(pv, currentLens)
        }
    }

    /**
     * Release all camera resources.
     */
    fun release() {
        stopCamera()
        cameraExecutor.shutdown()
        cameraProvider = null
        cameraPreview = null
        imageAnalysis = null
        previewView = null
    }

    companion object {
        const val TAG = "CameraManager"
    }
}