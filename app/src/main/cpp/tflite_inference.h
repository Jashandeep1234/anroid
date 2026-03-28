#pragma once

#include <vector>
#include <cstdint>
#include <string>
#include <memory>

namespace sentinel {

/**
 * Raw output from the TensorFlow Lite model.
 */
struct ModelOutput {
    std::vector<float> logits;      // Raw model output
    std::vector<float> features;     // Intermediate features
    float inferenceTimeMs;          // Time taken for inference
};

/**
 * TensorFlow Lite inference engine for deepfake detection.
 * Supports INT8 quantized models with GPU acceleration via NNAPI.
 */
class TFLiteInference {
public:
    TFLiteInference();
    ~TFLiteInference();

    /**
     * Initialize the inference engine.
     * @param modelPath Path to the TFLite model file
     * @return true if initialization successful
     */
    bool initialize(const std::string& modelPath);

    /**
     * Release all resources.
     */
    void release();

    /**
     * Run inference on preprocessed frame.
     * @param input Preprocessed frame data
     * @return Model output containing detection signals
     */
    std::vector<float> run(const PreprocessedFrame& input);

    /**
     * Check if GPU acceleration is available.
     */
    bool isGpuAvailable() const;

    /**
     * Get the model input size.
     */
    int getInputSize() const;

    /**
     * Set number of threads for CPU inference.
     */
    void setNumThreads(int threads);

    /**
     * Enable/disable GPU acceleration.
     */
    void enableGpu(bool enable);

private:
    bool initialized_;
    bool gpuEnabled_;
    int inputSize_;
    int numThreads_;

    // Opaque pointers to TFLite structures
    // In production: TfLiteInterpreter* interpreter_;
    // In production: TfLiteModel* model_;
    void* interpreter_;
    void* model_;

    // Input/output tensor pointers
    float* inputTensor_;
    float* outputTensor_;
    int outputSize_;

    bool loadModel(const std::string& modelPath);
    bool createInterpreter();
    void configureDelegate();
};

} // namespace sentinel