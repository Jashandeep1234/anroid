package com.sentinel.detection

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageFormat
import android.graphics.Rect
import android.graphics.YuvImage
import android.util.Log
import androidx.camera.core.ImageProxy
import com.sentinel.domain.AnalysisState
import com.sentinel.domain.DetectionResult
import com.sentinel.domain.PerformanceMetrics
import com.sentinel.domain.SignalScores
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.concurrent.atomic.AtomicInteger

/**
 * Main detection engine coordinating deepfake analysis.
 * Uses TFLiteDetector for inference (pure Kotlin implementation).
 */
class DetectionEngine(context: Context) {

    private val appContext = context.applicationContext
    private val tfliteDetector = TFLiteDetector(appContext)
    private val signalFusion = SignalFusion()

    private val _analysisState = MutableStateFlow<AnalysisState>(AnalysisState.Idle)
    val analysisState: StateFlow<AnalysisState> = _analysisState.asStateFlow()

    private val _latestResult = MutableStateFlow(DetectionResult.EMPTY)
    val latestResult: StateFlow<DetectionResult> = _latestResult.asStateFlow()

    private val _performanceMetrics = MutableStateFlow(PerformanceMetrics.EMPTY)
    val performanceMetrics: StateFlow<PerformanceMetrics> = _performanceMetrics.asStateFlow()

    private val frameCounter = AtomicInteger(0)
    private var totalProcessingTime = 0L
    private var framesWithFaces = 0
    private var startTime = 0L
    private var isInitialized = false

    companion object {
        private const val TAG = "DetectionEngine"
    }

    /**
     * Initialize the detection engine.
     */
    suspend fun initialize(): Boolean = withContext(Dispatchers.IO) {
        try {
            if (isInitialized) {
                Log.w(TAG, "Engine already initialized")
                return@withContext true
            }

            val success = tfliteDetector.initialize()
            if (success) {
                isInitialized = true
                startTime = System.currentTimeMillis()
                _analysisState.value = AnalysisState.Idle
                Log.d(TAG, "Detection engine initialized. Demo mode: ${tfliteDetector.isDemoMode()}")
            } else {
                Log.e(TAG, "Failed to initialize detector")
                _analysisState.value = AnalysisState.Error("Failed to initialize detection engine")
            }
            success
        } catch (e: Exception) {
            Log.e(TAG, "Initialization error: ${e.message}")
            _analysisState.value = AnalysisState.Error("Initialization error: ${e.message}")
            false
        }
    }

    /**
     * Process an image proxy frame.
     */
    suspend fun processImageProxy(imageProxy: ImageProxy): DetectionResult =
        withContext(Dispatchers.Default) {
            if (!isInitialized) {
                Log.w(TAG, "Engine not initialized")
                return@withContext DetectionResult.EMPTY
            }

            try {
                val startTimeMs = System.currentTimeMillis()

                // Convert ImageProxy to Bitmap
                val bitmap = imageProxyToBitmap(imageProxy)

                // Process with TFLite detector
                val output = tfliteDetector.processFrame(bitmap)

                val processingTime = System.currentTimeMillis() - startTimeMs
                val frameCount = frameCounter.incrementAndGet()

                totalProcessingTime += processingTime
                if (output.facesDetected > 0) {
                    framesWithFaces++
                }

                // Calculate FPS
                val elapsed = System.currentTimeMillis() - startTime
                val fps = if (elapsed > 0) frameCount * 1000f / elapsed else 0f

                // Update state
                _analysisState.value = AnalysisState.Processing(
                    frameCount = frameCount,
                    fps = fps
                )

                // Create detection result
                val result = DetectionResult(
                    confidenceScore = output.confidence,
                    isLikelyDeepfake = output.confidence < 0.5f,
                    authenticityLabel = getAuthenticityLabel(output.confidence),
                    uncertaintyReason = generateUncertaintyReason(output.confidence, output.signals, output.facesDetected),
                    signals = output.signals,
                    processingTimeMs = processingTime,
                    facesDetected = output.facesDetected
                )

                _latestResult.value = result

                // Update performance metrics
                updatePerformanceMetrics(frameCount, fps)

                result
            } catch (e: Exception) {
                Log.e(TAG, "Frame processing error: ${e.message}")
                DetectionResult.EMPTY
            }
        }

    /**
     * Process raw RGBA frame data.
     */
    suspend fun processFrame(frameData: ByteArray, width: Int, height: Int): DetectionResult =
        withContext(Dispatchers.Default) {
            if (!isInitialized) {
                return@withContext DetectionResult.EMPTY
            }

            try {
                val startTimeMs = System.currentTimeMillis()

                // Convert RGBA to Bitmap
                val bitmap = rgbaToBitmap(frameData, width, height)

                // Process with TFLite detector
                val output = tfliteDetector.processFrame(bitmap)

                val processingTime = System.currentTimeMillis() - startTimeMs
                val frameCount = frameCounter.incrementAndGet()

                totalProcessingTime += processingTime
                if (output.facesDetected > 0) {
                    framesWithFaces++
                }

                // Calculate FPS
                val elapsed = System.currentTimeMillis() - startTime
                val fps = if (elapsed > 0) frameCount * 1000f / elapsed else 0f

                _analysisState.value = AnalysisState.Processing(
                    frameCount = frameCount,
                    fps = fps
                )

                val result = DetectionResult(
                    confidenceScore = output.confidence,
                    isLikelyDeepfake = output.confidence < 0.5f,
                    authenticityLabel = getAuthenticityLabel(output.confidence),
                    uncertaintyReason = generateUncertaintyReason(output.confidence, output.signals, output.facesDetected),
                    signals = output.signals,
                    processingTimeMs = processingTime,
                    facesDetected = output.facesDetected
                )

                _latestResult.value = result
                updatePerformanceMetrics(frameCount, fps)

                result
            } catch (e: Exception) {
                Log.e(TAG, "Frame processing error: ${e.message}")
                DetectionResult.EMPTY
            }
        }

    /**
     * Process an image or video from album via URI.
     */
    suspend fun processMediaUri(uri: android.net.Uri): DetectionResult = withContext(Dispatchers.IO) {
        if (!isInitialized) return@withContext DetectionResult.EMPTY

        try {
            val contentResolver = appContext.contentResolver
            val mimeType = contentResolver.getType(uri)

            val bitmap = if (mimeType?.startsWith("video/") == true) {
                val retriever = android.media.MediaMetadataRetriever()
                retriever.setDataSource(appContext, uri)
                // Get frame near the middle
                val durationStr = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
                val durationMs = durationStr?.toLongOrNull() ?: 0L
                val timeUs = (durationMs / 2) * 1000
                val frame = retriever.getFrameAtTime(timeUs, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                retriever.release()
                frame?.copy(android.graphics.Bitmap.Config.ARGB_8888, true)
            } else {
                val inputStream = contentResolver.openInputStream(uri)
                val decoded = android.graphics.BitmapFactory.decodeStream(inputStream)
                inputStream?.close()
                decoded?.copy(android.graphics.Bitmap.Config.ARGB_8888, true)
            }

            if (bitmap != null) {
                val detectionResult = processBitmapInternal(bitmap)
                _analysisState.value = AnalysisState.Result(detectionResult)
                detectionResult
            } else {
                Log.e(TAG, "Failed to decode bitmap from URI")
                DetectionResult.EMPTY
            }
        } catch (e: Exception) {
            Log.e(TAG, "Media processing error: ${e.message}")
            DetectionResult.EMPTY
        }
    }

    private suspend fun processBitmapInternal(bitmap: Bitmap): DetectionResult = withContext(Dispatchers.Default) {
        val startTimeMs = System.currentTimeMillis()

        val output = tfliteDetector.processFrame(bitmap)

        val processingTime = System.currentTimeMillis() - startTimeMs
        val frameCount = frameCounter.incrementAndGet()

        totalProcessingTime += processingTime
        if (output.facesDetected > 0) {
            framesWithFaces++
        }

        val fps = 0f // Static image/video frame doesn't have an ongoing FPS

        _analysisState.value = AnalysisState.Processing(
            frameCount = frameCount,
            fps = fps
        )

        val result = DetectionResult(
            confidenceScore = output.confidence,
            isLikelyDeepfake = output.confidence < 0.5f,
            authenticityLabel = getAuthenticityLabel(output.confidence),
            uncertaintyReason = generateUncertaintyReason(output.confidence, output.signals, output.facesDetected),
            signals = output.signals,
            processingTimeMs = processingTime,
            facesDetected = output.facesDetected
        )

        _latestResult.value = result
        updatePerformanceMetrics(frameCount, fps)

        result
    }

    /**
     * Convert ImageProxy to Bitmap.
     */
    private fun imageProxyToBitmap(imageProxy: ImageProxy): Bitmap {
        return try {
            val yBuffer = imageProxy.planes[0].buffer
            val uBuffer = imageProxy.planes[1].buffer
            val vBuffer = imageProxy.planes[2].buffer

            val ySize = yBuffer.remaining()
            val uSize = uBuffer.remaining()
            val vSize = vBuffer.remaining()

            val nv21 = ByteArray(ySize + uSize + vSize)

            // Copy YUV planes to NV21 format
            yBuffer.get(nv21, 0, ySize)
            vBuffer.get(nv21, ySize, vSize)
            uBuffer.get(nv21, ySize + vSize, uSize)

            val yuvImage = YuvImage(nv21, ImageFormat.NV21, imageProxy.width, imageProxy.height, null)
            val out = ByteArrayOutputStream()
            yuvImage.compressToJpeg(Rect(0, 0, imageProxy.width, imageProxy.height), 100, out)
            val imageBytes = out.toByteArray()

            val bitmap = android.graphics.BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
            bitmap ?: createEmptyBitmap()
        } catch (e: Exception) {
            Log.e(TAG, "Image conversion error: ${e.message}")
            createEmptyBitmap()
        }
    }

    /**
     * Convert RGBA byte array to Bitmap.
     */
    private fun rgbaToBitmap(rgba: ByteArray, width: Int, height: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(width * height)

        for (i in 0 until width * height) {
            val r = rgba[i * 4].toInt() and 0xFF
            val g = rgba[i * 4 + 1].toInt() and 0xFF
            val b = rgba[i * 4 + 2].toInt() and 0xFF
            val a = rgba[i * 4 + 3].toInt() and 0xFF
            pixels[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
        }

        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        return bitmap
    }

    /**
     * Create an empty bitmap placeholder.
     */
    private fun createEmptyBitmap(): Bitmap {
        return Bitmap.createBitmap(224, 224, Bitmap.Config.ARGB_8888)
    }

    /**
     * Get authenticity label based on confidence.
     */
    private fun getAuthenticityLabel(confidence: Float): String {
        return when {
            confidence >= 0.75f -> "Likely Authentic"
            confidence >= 0.5f -> "Possibly Authentic"
            confidence >= 0.25f -> "Possibly Manipulated"
            else -> "Likely Manipulated"
        }
    }

    /**
     * Generate uncertainty explanation.
     */
    private fun generateUncertaintyReason(
        confidence: Float,
        signals: SignalScores,
        facesDetected: Int
    ): String {
        if (facesDetected == 0) {
            return "No face detected in frame. Point camera at a person's face or video containing faces."
        }

        val reasons = mutableListOf<String>()

        if (signals.facialConsistency < 0.4f) {
            reasons.add("Facial boundary artifacts detected")
        }
        if (signals.temporalCoherence < 0.4f) {
            reasons.add("Frame-to-frame inconsistencies observed")
        }
        if (signals.biologicalSignals < 0.4f) {
            reasons.add("Unnatural biological signals (blinking, movement)")
        }
        if (signals.textureAnalysis < 0.4f) {
            reasons.add("Texture anomalies in facial regions")
        }

        return when {
            reasons.isEmpty() && confidence >= 0.7f ->
                "High confidence in authenticity. All signals appear consistent."
            reasons.isEmpty() && confidence >= 0.5f ->
                "Moderate confidence. No strong manipulation indicators detected."
            reasons.isEmpty() ->
                "Content shows potential manipulation indicators."
            else -> reasons.joinToString("; ")
        }
    }

    /**
     * Update performance metrics.
     */
    private fun updatePerformanceMetrics(frameCount: Int, fps: Float) {
        val avgProcessingTime = if (frameCount > 0) totalProcessingTime / frameCount else 0L
        val faceRate = if (frameCount > 0) framesWithFaces.toFloat() / frameCount else 0f

        _performanceMetrics.value = PerformanceMetrics(
            averageFps = fps,
            averageProcessingTimeMs = avgProcessingTime,
            framesProcessed = frameCount,
            faceDetectionRate = faceRate,
            memoryUsageMb = getMemoryUsage()
        )
    }

    /**
     * Get memory usage in MB.
     */
    private fun getMemoryUsage(): Float {
        val runtime = Runtime.getRuntime()
        val usedMemory = runtime.totalMemory() - runtime.freeMemory()
        return usedMemory / (1024f * 1024f)
    }

    /**
     * Reset detection state.
     */
    fun reset() {
        frameCounter.set(0)
        totalProcessingTime = 0L
        framesWithFaces = 0
        startTime = System.currentTimeMillis()
        tfliteDetector.reset()
        signalFusion.reset()
        _analysisState.value = AnalysisState.Idle
        _latestResult.value = DetectionResult.EMPTY
    }

    /**
     * Release all resources.
     */
    fun release() {
        tfliteDetector.release()
        isInitialized = false
        _analysisState.value = AnalysisState.Idle
    }

    /**
     * Check if engine is ready.
     */
    fun isReady(): Boolean = isInitialized && tfliteDetector.isReady()

    /**
     * Check if running in demo mode.
     */
    fun isDemoMode(): Boolean = tfliteDetector.isDemoMode()
}
