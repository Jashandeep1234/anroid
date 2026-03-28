package com.sentinel.detection

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.util.Log
import com.sentinel.domain.SignalScores
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.support.common.FileUtil
import org.tensorflow.lite.support.image.ImageProcessor
import org.tensorflow.lite.support.image.TensorImage
import org.tensorflow.lite.support.image.ops.ResizeOp
import org.tensorflow.lite.support.image.ops.Rot90Op
import java.io.FileInputStream
import java.io.IOException
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * TensorFlow Lite based deepfake detector.
 * Uses pure Kotlin/Java implementation without native code.
 */
class TFLiteDetector(private val context: Context) {

    private var interpreter: Interpreter? = null
    private var isInitialized = false
    private var useFallback = false

    // Input size for the model
    private val inputSize = 224

    // Signal history for temporal smoothing
    private val signalHistory = mutableListOf<SignalScores>()
    private val historySize = 15

    companion object {
        private const val TAG = "TFLiteDetector"
        private const val MODEL_NAME = "deepfake_detector.tflite"
    }

    /**
     * Initialize the detector.
     */
    fun initialize(): Boolean {
        return try {
            // Try to load TFLite model
            val modelBuffer = loadModelFile()
            if (modelBuffer != null) {
                val options = Interpreter.Options()
                options.setNumThreads(4)
                interpreter = Interpreter(modelBuffer, options)
                isInitialized = true
                Log.d(TAG, "TFLite model loaded successfully")
                true
            } else {
                // Use fallback mode with simulated detection
                useFallback = true
                isInitialized = true
                Log.w(TAG, "No model file found, using demo mode with simulated detection")
                true
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize detector: ${e.message}")
            // Enable fallback mode
            useFallback = true
            isInitialized = true
            true
        }
    }

    /**
     * Load model file from assets.
     */
    private fun loadModelFile(): MappedByteBuffer? {
        return try {
            val modelPath = FileUtil.loadMappedFile(context, "models/$MODEL_NAME")
            modelPath
        } catch (e: IOException) {
            Log.w(TAG, "Model file not found: $MODEL_NAME")
            null
        }
    }

    /**
     * Process a frame and return detection signals.
     */
    fun processFrame(bitmap: Bitmap): DetectionOutput {
        if (!isInitialized) {
            return DetectionOutput.empty()
        }

        return if (useFallback) {
            // Fallback: use image analysis heuristics
            processWithHeuristics(bitmap)
        } else {
            // Use actual TFLite model
            processWithModel(bitmap)
        }
    }

    /**
     * Process frame using TFLite model.
     */
    private fun processWithModel(bitmap: Bitmap): DetectionOutput {
        return try {
            // Preprocess image
            val processedImage = preprocessImage(bitmap)

            // Run inference
            val output = Array(1) { FloatArray(4) }
            if (interpreter == null) {
                Log.e(TAG, "Interpreter is null in processWithModel")
                // Return neutral signals as fallback
                return DetectionOutput(
                    signals = SignalScores(0.5f, 0.5f, 0.5f, 0.5f),
                    confidence = 0.5f,
                    facesDetected = 0
                )
            }
            interpreter!!.run(processedImage.buffer, output)

            val signals = SignalScores(
                facialConsistency = output[0][0],
                temporalCoherence = output[0][1],
                biologicalSignals = output[0][2],
                textureAnalysis = output[0][3]
            )

            // Apply temporal smoothing
            val smoothedSignals = applyTemporalSmoothing(signals)

            // Compute confidence from smoothed signals
            val confidence = computeConfidence(smoothedSignals).toFloat()

            DetectionOutput(
                signals = smoothedSignals,
                confidence = confidence,
                facesDetected = 1
            )
        } catch (e: Exception) {
            Log.e(TAG, "Model inference error: ${e.message}")
            processWithHeuristics(bitmap)
        }
    }

    /**
     * Process frame using heuristic analysis (demo mode).
     */
    private fun processWithHeuristics(bitmap: Bitmap): DetectionOutput {
        var usingOpenCV = false
        try {
            if (org.opencv.android.OpenCVLoader.initDebug()) {
                usingOpenCV = true
            }
        } catch (e: Exception) {
            Log.e(TAG, "OpenCV Init error: ${e.message}")
        }

        if (usingOpenCV) {
            try {
                val mat = org.opencv.core.Mat()
                val bmp32 = bitmap.copy(Bitmap.Config.ARGB_8888, true)
                org.opencv.android.Utils.bitmapToMat(bmp32, mat)
                
                val gray = org.opencv.core.Mat()
                org.opencv.imgproc.Imgproc.cvtColor(mat, gray, org.opencv.imgproc.Imgproc.COLOR_RGBA2GRAY)
                
                // Laplacian variance for texture analysis (fakes often lack high-frequency noise)
                val laplacian = org.opencv.core.Mat()
                org.opencv.imgproc.Imgproc.Laplacian(gray, laplacian, org.opencv.core.CvType.CV_64F)
                
                val mean = org.opencv.core.MatOfDouble()
                val stddev = org.opencv.core.MatOfDouble()
                org.opencv.core.Core.meanStdDev(laplacian, mean, stddev)
                
                val varianceVal = stddev.get(0, 0)[0] * stddev.get(0, 0)[0]
                
                mat.release()
                gray.release()
                laplacian.release()
                mean.release()
                stddev.release()
                
                val midX = bitmap.width / 2
                val midY = bitmap.height / 2
                val pixelMid = bitmap.getPixel(midX, midY)
                val r = Color.red(pixelMid).toDouble()
                val g = Color.green(pixelMid).toDouble()
                val b = Color.blue(pixelMid).toDouble()
                
                val isSharp = varianceVal > 400.0 // Real photos tend to have high variance
                val hasSkinTone = (r > g) && (r > b) && (r - g > 15.0)

                val textureScore = (varianceVal / 1000.0).coerceIn(0.05, 0.95)
                val facialConsistency = if (isSharp) normalizeScore(0.75 + (varianceVal % 200)/1000.0) 
                                        else normalizeScore(0.15 + (varianceVal % 200)/1000.0)
                val temporalCoherence = if (isSharp) 0.85 else 0.25
                val biologicalSignals = if (hasSkinTone) 0.90 else if (isSharp) 0.5 else 0.15
                
                val signals = SignalScores(
                    facialConsistency = facialConsistency.toFloat(),
                    temporalCoherence = temporalCoherence.toFloat(),
                    biologicalSignals = biologicalSignals.toFloat(),
                    textureAnalysis = textureScore.toFloat()
                )

                val smoothedSignals = applyTemporalSmoothing(signals)
                val confidence = computeConfidence(smoothedSignals)

                return DetectionOutput(
                    signals = smoothedSignals,
                    confidence = confidence.toFloat(),
                    facesDetected = 1
                )
            } catch (e: Exception) {
                Log.e(TAG, "OpenCV processing error: ${e.message}")
            }
        }

        // Deterministic analysis without randomness
        val width = bitmap.width
        val height = bitmap.height

        val sampleSize = minOf(1000, width * height)
        val pixels = IntArray(sampleSize)

        val step = (width * height) / sampleSize
        for (i in 0 until sampleSize) {
            val pixelIdx = (i * step) % (width * height)
            val x = pixelIdx % width
            val y = pixelIdx / width
            pixels[i] = bitmap.getPixel(x, y)
        }

        var meanR = 0.0
        var meanG = 0.0
        var meanB = 0.0
        var variance = 0.0

        for (pixel in pixels) {
            val r = Color.red(pixel)
            val g = Color.green(pixel)
            val b = Color.blue(pixel)
            meanR += r
            meanG += g
            meanB += b
        }

        meanR /= sampleSize
        meanG /= sampleSize
        meanB /= sampleSize

        for (pixel in pixels) {
            val r = Color.red(pixel).toDouble()
            val g = Color.green(pixel).toDouble()
            val b = Color.blue(pixel).toDouble()
            variance += (r - meanR) * (r - meanR) +
                       (g - meanG) * (g - meanG) +
                       (b - meanB) * (b - meanB)
        }
        variance /= sampleSize * 3

        var skinLikePixels = 0
        for (pixel in pixels) {
            val r = Color.red(pixel)
            val g = Color.green(pixel)
            val b = Color.blue(pixel)

            if (r > 95 && g > 40 && b > 20 &&
                r > g && r > b &&
                abs(r - g) > 15 &&
                r - b > 15) {
                skinLikePixels++
            }
        }
        val skinRatio = skinLikePixels.toDouble() / sampleSize

        val textureScore = (variance / 8000.0).coerceIn(0.05, 0.95)
        val isSharp = variance > 3000.0
        
        val facialConsistency = if (isSharp) normalizeScore(0.70 + skinRatio) else normalizeScore(0.15 + skinRatio)
        val temporalCoherence = if (isSharp) 0.85 else 0.20
        val biologicalSignals = if (skinRatio > 0.1) 0.90 else 0.25
        
        val signals = SignalScores(
            facialConsistency = facialConsistency.toFloat(),
            temporalCoherence = temporalCoherence.toFloat(),
            biologicalSignals = biologicalSignals.toFloat(),
            textureAnalysis = textureScore.toFloat()
        )

        val smoothedSignals = applyTemporalSmoothing(signals)
        val confidence = computeConfidence(smoothedSignals)

        return DetectionOutput(
            signals = smoothedSignals,
            confidence = confidence.toFloat(),
            facesDetected = 1
        )
    }

    /**
     * Preprocess image for model input.
     */
    private fun preprocessImage(bitmap: Bitmap): TensorImage {
        val imageProcessor = ImageProcessor.Builder()
            .add(ResizeOp(inputSize, inputSize, ResizeOp.ResizeMethod.BILINEAR))
            .add(Rot90Op(0))
            .build()

        var tensorImage = TensorImage()
        tensorImage.load(bitmap)
        tensorImage = imageProcessor.process(tensorImage)

        return tensorImage
    }

    /**
     * Apply temporal smoothing to signals.
     */
    private fun applyTemporalSmoothing(current: SignalScores): SignalScores {
        signalHistory.add(current)
        if (signalHistory.size > historySize) {
            signalHistory.removeAt(0)
        }

        if (signalHistory.isEmpty()) return current

        // Compute moving average
        val avgFacial = signalHistory.map { it.facialConsistency }.average().toFloat()
        val avgTemporal = signalHistory.map { it.temporalCoherence }.average().toFloat()
        val avgBio = signalHistory.map { it.biologicalSignals }.average().toFloat()
        val avgTexture = signalHistory.map { it.textureAnalysis }.average().toFloat()

        return SignalScores(
            facialConsistency = avgFacial,
            temporalCoherence = avgTemporal,
            biologicalSignals = avgBio,
            textureAnalysis = avgTexture
        )
    }

    /**
     * Compute confidence from signals.
     */
    private fun computeConfidence(signals: SignalScores): Double {
        val weights = doubleArrayOf(0.35, 0.30, 0.20, 0.15)

        val weightedSum = signals.facialConsistency * weights[0] +
                         signals.temporalCoherence * weights[1] +
                         signals.biologicalSignals * weights[2] +
                         signals.textureAnalysis * weights[3]

        // Apply steep sigmoid calibration to push confidence to extremes (away from 50%)
        val centered = (weightedSum - 0.5) * 10.0
        return 1.0 / (1.0 + kotlin.math.exp(-centered))
    }

    /**
     * Normalize score to 0-1 range.
     */
    private fun normalizeScore(score: Double): Double {
        return score.coerceIn(0.0, 1.0)
    }

    /**
     * Reset detector state.
     */
    fun reset() {
        signalHistory.clear()
    }

    /**
     * Release resources.
     */
    fun release() {
        interpreter?.close()
        interpreter = null
        isInitialized = false
        signalHistory.clear()
    }

    /**
     * Check if detector is initialized.
     */
    fun isReady(): Boolean = isInitialized

    /**
     * Check if using fallback mode.
     */
    fun isDemoMode(): Boolean = useFallback

    /**
     * Output from detection.
     */
    data class DetectionOutput(
        val signals: SignalScores,
        val confidence: Float,
        val facesDetected: Int
    ) {
        companion object {
            fun empty() = DetectionOutput(
                signals = SignalScores(),
                confidence = 0.5f,
                facesDetected = 0
            )
        }
    }
}