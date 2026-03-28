#pragma once

#include <vector>
#include <cstdint>
#include "face_detector.h"

namespace sentinel {

/**
 * Preprocessed frame data ready for inference.
 */
struct PreprocessedFrame {
    std::vector<float> data;    // Normalized float data
    int width;                  // Output width
    int height;                 // Output height
    int channels;               // Number of channels (usually 3)
};

/**
 * Frame preprocessor for deepfake detection.
 * Handles face extraction, resizing, and normalization.
 */
class FramePreprocessor {
public:
    FramePreprocessor();
    ~FramePreprocessor();

    bool initialize();
    void release();

    /**
     * Preprocess frame for inference.
     * @param frameData RGBA frame data
     * @param width Frame width
     * @param height Frame height
     * @param faces Detected faces to process
     * @return Preprocessed frame data
     */
    PreprocessedFrame preprocess(
        const uint8_t* frameData,
        int width,
        int height,
        const std::vector<Face>& faces
    );

    /**
     * Set output size for the model.
     */
    void setOutputSize(int width, int height);

    /**
     * Set normalization parameters.
     */
    void setNormalization(float mean, float std);

    /**
     * Enable augmentation for training.
     */
    void enableAugmentation(bool enable);

private:
    bool initialized_;
    int outputWidth_;
    int outputHeight_;
    int outputChannels_;
    float normalizeMean_;
    float normalizeStd_;
    bool augmentationEnabled_;

    // Extract face region from frame
    std::vector<uint8_t> extractFaceRegion(
        const uint8_t* frameData,
        int width,
        int height,
        const Face& face
    );

    // Resize image using bilinear interpolation
    std::vector<uint8_t> resizeImage(
        const uint8_t* input,
        int inputWidth,
        int inputHeight,
        int outputWidth,
        int outputHeight
    );

    // Normalize pixel values
    std::vector<float> normalize(
        const std::vector<uint8_t>& input
    );

    // Apply temporal smoothing
    void applyTemporalSmoothing(std::vector<float>& current, const std::vector<float>& previous);
};

} // namespace sentinel