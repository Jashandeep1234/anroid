#include "frame_preprocessor.h"
#include <android/log.h>
#include <algorithm>
#include <cmath>
#include <cstring>

#define LOG_TAG "FramePreprocessor"
#define LOGD(...) __android_log_print(ANDROID_LOG_DEBUG, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace sentinel {

FramePreprocessor::FramePreprocessor()
    : initialized_(false)
    , outputWidth_(224)
    , outputHeight_(224)
    , outputChannels_(3)
    , normalizeMean_(0.5f)
    , normalizeStd_(0.5f)
    , augmentationEnabled_(false) {
}

FramePreprocessor::~FramePreprocessor() {
    release();
}

bool FramePreprocessor::initialize() {
    if (initialized_) {
        return true;
    }

    initialized_ = true;
    LOGD("FramePreprocessor initialized with output size %dx%d", outputWidth_, outputHeight_);
    return true;
}

void FramePreprocessor::release() {
    initialized_ = false;
    LOGD("FramePreprocessor released");
}

PreprocessedFrame FramePreprocessor::preprocess(
    const uint8_t* frameData,
    int width,
    int height,
    const std::vector<Face>& faces) {

    PreprocessedFrame result;
    result.width = outputWidth_;
    result.height = outputHeight_;
    result.channels = outputChannels_;

    if (!initialized_) {
        LOGE("FramePreprocessor not initialized");
        result.data.resize(outputWidth_ * outputHeight_ * outputChannels_, 0.0f);
        return result;
    }

    try {
        std::vector<uint8_t> faceRegion;

        if (faces.empty()) {
            // No face detected - use center crop
            faceRegion = extractFaceRegion(frameData, width, height, Face{
                static_cast<float>(width / 4),
                static_cast<float>(height / 4),
                static_cast<float>(width / 2),
                static_cast<float>(height / 2),
                0.0f,
                {}
            });
        } else {
            // Use the largest/most confident face
            const Face& primaryFace = faces[0];
            faceRegion = extractFaceRegion(frameData, width, height, primaryFace);
        }

        // Resize to model input size
        auto resized = resizeImage(
            faceRegion.data(),
            static_cast<int>(std::sqrt(faceRegion.size() / 4)), // Assuming square
            static_cast<int>(std::sqrt(faceRegion.size() / 4)),
            outputWidth_,
            outputHeight_
        );

        // Normalize
        result.data = normalize(resized);

    } catch (const std::exception& e) {
        LOGE("Preprocessing error: %s", e.what());
        result.data.resize(outputWidth_ * outputHeight_ * outputChannels_, 0.0f);
    }

    return result;
}

void FramePreprocessor::setOutputSize(int width, int height) {
    outputWidth_ = width;
    outputHeight_ = height;
}

void FramePreprocessor::setNormalization(float mean, float std) {
    normalizeMean_ = mean;
    normalizeStd_ = std;
}

void FramePreprocessor::enableAugmentation(bool enable) {
    augmentationEnabled_ = enable;
}

std::vector<uint8_t> FramePreprocessor::extractFaceRegion(
    const uint8_t* frameData,
    int width,
    int height,
    const Face& face) {

    // Calculate face region with padding
    float padding = 0.2f; // 20% padding around face
    int faceWidth = static_cast<int>(face.width * (1.0f + padding));
    int faceHeight = static_cast<int>(face.height * (1.0f + padding));

    int startX = static_cast<int>(face.x - faceWidth * padding / 2);
    int startY = static_cast<int>(face.y - faceHeight * padding / 2);

    // Clamp to image bounds
    startX = std::max(0, std::min(startX, width - faceWidth));
    startY = std::max(0, std::min(startY, height - faceHeight));

    // Ensure we don't go out of bounds
    if (startX + faceWidth > width) faceWidth = width - startX;
    if (startY + faceHeight > height) faceHeight = height - startY;

    std::vector<uint8_t> region(faceWidth * faceHeight * 4); // RGBA

    for (int y = 0; y < faceHeight; ++y) {
        for (int x = 0; x < faceWidth; ++x) {
            int srcIdx = ((startY + y) * width + (startX + x)) * 4;
            int dstIdx = (y * faceWidth + x) * 4;

            region[dstIdx] = frameData[srcIdx];         // R
            region[dstIdx + 1] = frameData[srcIdx + 1]; // G
            region[dstIdx + 2] = frameData[srcIdx + 2]; // B
            region[dstIdx + 3] = frameData[srcIdx + 3]; // A
        }
    }

    return region;
}

std::vector<uint8_t> FramePreprocessor::resizeImage(
    const uint8_t* input,
    int inputWidth,
    int inputHeight,
    int outputWidth,
    int outputHeight) {

    std::vector<uint8_t> output(outputWidth * outputHeight * 4); // RGBA

    float scaleX = static_cast<float>(inputWidth) / outputWidth;
    float scaleY = static_cast<float>(inputHeight) / outputHeight;

    for (int y = 0; y < outputHeight; ++y) {
        for (int x = 0; x < outputWidth; ++x) {
            // Bilinear interpolation
            float srcX = x * scaleX;
            float srcY = y * scaleY;

            int x0 = static_cast<int>(srcX);
            int y0 = static_cast<int>(srcY);
            int x1 = std::min(x0 + 1, inputWidth - 1);
            int y1 = std::min(y0 + 1, inputHeight - 1);

            float dx = srcX - x0;
            float dy = srcY - y0;

            int dstIdx = (y * outputWidth + x) * 4;

            for (int c = 0; c < 4; ++c) {
                float v00 = input[(y0 * inputWidth + x0) * 4 + c];
                float v10 = input[(y0 * inputWidth + x1) * 4 + c];
                float v01 = input[(y1 * inputWidth + x0) * 4 + c];
                float v11 = input[(y1 * inputWidth + x1) * 4 + c];

                float value = v00 * (1 - dx) * (1 - dy) +
                             v10 * dx * (1 - dy) +
                             v01 * (1 - dx) * dy +
                             v11 * dx * dy;

                output[dstIdx + c] = static_cast<uint8_t>(std::min(255.0f, std::max(0.0f, value)));
            }
        }
    }

    return output;
}

std::vector<float> FramePreprocessor::normalize(const std::vector<uint8_t>& input) {
    std::vector<float> output(outputWidth_ * outputHeight_ * outputChannels_);

    int pixelCount = outputWidth_ * outputHeight_;

    for (int i = 0; i < pixelCount; ++i) {
        int inputIdx = i * 4; // RGBA

        // Convert to RGB and normalize
        for (int c = 0; c < outputChannels_; ++c) {
            float value = static_cast<float>(input[inputIdx + c]) / 255.0f;
            output[i * outputChannels_ + c] = (value - normalizeMean_) / normalizeStd_;
        }
    }

    return output;
}

void FramePreprocessor::applyTemporalSmoothing(
    std::vector<float>& current,
    const std::vector<float>& previous) {

    if (previous.empty() || current.size() != previous.size()) {
        return;
    }

    float smoothingFactor = 0.3f;
    for (size_t i = 0; i < current.size(); ++i) {
        current[i] = current[i] * (1.0f - smoothingFactor) + previous[i] * smoothingFactor;
    }
}

} // namespace sentinel